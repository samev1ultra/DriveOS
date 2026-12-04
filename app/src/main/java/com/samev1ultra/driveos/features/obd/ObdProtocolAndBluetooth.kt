package com.samev1ultra.driveos.features.obd

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

data class PairedObdAdapter(
    val name: String,
    val address: String
)

enum class ObdConnectionStatus(val label: String) {
    DISCONNECTED("Disconnected"),
    CONNECTING("Connecting to Adapter..."),
    INITIALIZING("Initializing ELM327 Protocol..."),
    CONNECTED("Live ECU Connected"),
    ERROR("Connection Failed")
}

/**
 * All telemetry values are nullable to strictly distinguish unavailable/unsupported PIDs from 0.
 */
data class ObdTelemetryState(
    val isBluetoothSupported: Boolean = false,
    val isBluetoothEnabled: Boolean = false,
    val hasBluetoothPermission: Boolean = false,
    val status: ObdConnectionStatus = ObdConnectionStatus.DISCONNECTED,
    val statusMessage: String = "Select a paired ELM327 Bluetooth adapter to begin.",
    val connectedDeviceName: String = "",
    val connectedDeviceAddress: String = "",
    val pairedDevices: List<PairedObdAdapter> = emptyList(),
    val rpm: Int? = null,
    val vehicleSpeedKmh: Int? = null,
    val coolantTempC: Int? = null,
    val engineLoadPct: Int? = null,
    val throttlePositionPct: Int? = null,
    val intakeTempC: Int? = null,
    val batteryVoltage: Double? = null,
    val troubleCodes: List<String> = emptyList(),
    val unsupportedPids: Set<String> = emptySet()
)

object ObdPidParser {
    private fun extractDataBytes(raw: String, modeHex: String, pidHex: String? = null): List<Int>? {
        val cleaned = raw.replace("\r", " ")
            .replace("\n", " ")
            .replace(">", "")
            .trim()
            .uppercase()
        if (cleaned.contains("NO DATA") || cleaned.contains("UNABLE TO CONNECT") ||
            cleaned.contains("ERROR") || cleaned.contains("?") || cleaned.contains("STOPPED")
        ) {
            return null
        }
        val hexTokens = cleaned.split(Regex("\\s+"))
            .filter { it.matches(Regex("[0-9A-F]{2}")) }
            .map { it.toInt(16) }

        val targetMode = modeHex.toInt(16)
        val idx = hexTokens.indexOf(targetMode)
        if (idx == -1) return null

        return if (pidHex != null) {
            val targetPid = pidHex.toInt(16)
            if (idx + 1 < hexTokens.size && hexTokens[idx + 1] == targetPid) {
                hexTokens.drop(idx + 2)
            } else null
        } else {
            hexTokens.drop(idx + 1)
        }
    }

    fun parseRpm(raw: String): Int? {
        val bytes = extractDataBytes(raw, "41", "0C") ?: return null
        if (bytes.size < 2) return null
        return ((bytes[0] * 256) + bytes[1]) / 4
    }

    fun parseSpeedKmh(raw: String): Int? {
        val bytes = extractDataBytes(raw, "41", "0D") ?: return null
        return bytes.firstOrNull()
    }

    fun parseCoolantTempC(raw: String): Int? {
        val bytes = extractDataBytes(raw, "41", "05") ?: return null
        return bytes.firstOrNull()?.minus(40)
    }

    fun parseEngineLoadPct(raw: String): Int? {
        val bytes = extractDataBytes(raw, "41", "04") ?: return null
        val a = bytes.firstOrNull() ?: return null
        return (a * 100) / 255
    }

    fun parseThrottlePct(raw: String): Int? {
        val bytes = extractDataBytes(raw, "41", "11") ?: return null
        val a = bytes.firstOrNull() ?: return null
        return (a * 100) / 255
    }

    fun parseIntakeTempC(raw: String): Int? {
        val bytes = extractDataBytes(raw, "41", "0F") ?: return null
        return bytes.firstOrNull()?.minus(40)
    }

    fun parseVoltage(raw: String): Double? {
        val match = Regex("(\\d+\\.\\d+)").find(raw) ?: return null
        return match.groupValues[1].toDoubleOrNull()
    }

    fun parseTroubleCodes(raw: String): List<String> {
        val bytes = extractDataBytes(raw, "43", null) ?: return emptyList()
        val codes = mutableListOf<String>()
        var i = 0
        while (i + 1 < bytes.size) {
            val b1 = bytes[i]
            val b2 = bytes[i + 1]
            if (b1 == 0 && b2 == 0) {
                i += 2
                continue
            }
            val prefix = when ((b1 and 0xC0) shr 6) {
                0 -> "P"
                1 -> "C"
                2 -> "B"
                else -> "U"
            }
            val d1 = (b1 and 0x30) shr 4
            val d2 = b1 and 0x0F
            val d3 = (b2 and 0xF0) shr 4
            val d4 = b2 and 0x0F
            codes.add(String.format("%s%X%X%X%X", prefix, d1, d2, d3, d4))
            i += 2
        }
        return codes.distinct()
    }
}

class Elm327BluetoothManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val sppUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val _state = MutableStateFlow(ObdTelemetryState())
    val state: StateFlow<ObdTelemetryState> = _state.asStateFlow()

    private var socket: BluetoothSocket? = null
    private var pollingJob: Job? = null

    fun hasBluetoothPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshPairedDevices() {
        val supported = context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH) &&
            bluetoothAdapter != null
        val enabled = runCatching { bluetoothAdapter?.isEnabled == true }.getOrDefault(false)
        val permitted = hasBluetoothPermissions()

        val devices = if (supported && enabled && permitted) {
            runCatching {
                bluetoothAdapter?.bondedDevices.orEmpty()
                    .map { PairedObdAdapter(name = it.name ?: "Bluetooth Device", address = it.address) }
                    .sortedByDescending { it.name.contains("OBD", ignoreCase = true) || it.name.contains("ELM", ignoreCase = true) }
            }.getOrDefault(emptyList())
        } else emptyList()

        _state.value = _state.value.copy(
            isBluetoothSupported = supported,
            isBluetoothEnabled = enabled,
            hasBluetoothPermission = permitted,
            pairedDevices = devices
        )
    }

    @SuppressLint("MissingPermission")
    fun connect(deviceAddress: String, deviceName: String) {
        if (!hasBluetoothPermissions() || bluetoothAdapter == null || !bluetoothAdapter.isEnabled) {
            _state.value = _state.value.copy(
                status = ObdConnectionStatus.ERROR,
                statusMessage = "Bluetooth permission or adapter unavailable."
            )
            return
        }

        disconnect()
        pollingJob = scope.launch(Dispatchers.IO) {
            _state.value = _state.value.copy(
                status = ObdConnectionStatus.CONNECTING,
                statusMessage = "Connecting to $deviceName...",
                connectedDeviceName = deviceName,
                connectedDeviceAddress = deviceAddress,
                unsupportedPids = emptySet()
            )
            try {
                val device: BluetoothDevice = bluetoothAdapter.getRemoteDevice(deviceAddress)
                val rfcomm = device.createRfcommSocketToServiceRecord(sppUuid)
                runCatching { bluetoothAdapter.cancelDiscovery() }
                rfcomm.connect()
                socket = rfcomm

                val input = rfcomm.inputStream
                val output = rfcomm.outputStream

                _state.value = _state.value.copy(
                    status = ObdConnectionStatus.INITIALIZING,
                    statusMessage = "Initializing ELM327 AT protocol..."
                )

                val resetResp = sendCommand(input, output, "ATZ")
                if (resetResp.isBlank()) {
                    throw IllegalStateException("Adapter did not respond to ATZ reset.")
                }
                sendCommand(input, output, "ATE0")
                sendCommand(input, output, "ATL0")
                sendCommand(input, output, "ATS0")
                sendCommand(input, output, "ATSP0")

                _state.value = _state.value.copy(
                    status = ObdConnectionStatus.CONNECTED,
                    statusMessage = "Connected to $deviceName"
                )

                val unsupported = mutableSetOf<String>()
                var cycle = 0
                while (isActive && rfcomm.isConnected) {
                    val rpmRaw = sendCommand(input, output, "010C")
                    val rpmVal = ObdPidParser.parseRpm(rpmRaw)
                    if (rpmVal == null && rpmRaw.contains("NO DATA", true)) unsupported.add("010C")

                    val spdRaw = sendCommand(input, output, "010D")
                    val spdVal = ObdPidParser.parseSpeedKmh(spdRaw)
                    if (spdVal == null && spdRaw.contains("NO DATA", true)) unsupported.add("010D")

                    val coolantRaw = sendCommand(input, output, "0105")
                    val coolantVal = ObdPidParser.parseCoolantTempC(coolantRaw)
                    if (coolantVal == null && coolantRaw.contains("NO DATA", true)) unsupported.add("0105")

                    val loadRaw = sendCommand(input, output, "0104")
                    val loadVal = ObdPidParser.parseEngineLoadPct(loadRaw)

                    val throttleRaw = sendCommand(input, output, "0111")
                    val throttleVal = ObdPidParser.parseThrottlePct(throttleRaw)

                    val intakeRaw = sendCommand(input, output, "010F")
                    val intakeVal = ObdPidParser.parseIntakeTempC(intakeRaw)

                    val voltRaw = sendCommand(input, output, "ATRV")
                    val voltVal = ObdPidParser.parseVoltage(voltRaw)

                    val dtcs = if (cycle % 10 == 0) {
                        val dtcRaw = sendCommand(input, output, "03")
                        ObdPidParser.parseTroubleCodes(dtcRaw)
                    } else {
                        _state.value.troubleCodes
                    }

                    _state.value = _state.value.copy(
                        rpm = rpmVal,
                        vehicleSpeedKmh = spdVal,
                        coolantTempC = coolantVal,
                        engineLoadPct = loadVal,
                        throttlePositionPct = throttleVal,
                        intakeTempC = intakeVal,
                        batteryVoltage = voltVal,
                        troubleCodes = dtcs,
                        unsupportedPids = unsupported.toSet()
                    )
                    cycle++
                    delay(450L)
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    status = ObdConnectionStatus.ERROR,
                    statusMessage = e.message ?: "OBD2 adapter connection interrupted.",
                    rpm = null,
                    vehicleSpeedKmh = null,
                    coolantTempC = null,
                    engineLoadPct = null,
                    throttlePositionPct = null,
                    intakeTempC = null,
                    batteryVoltage = null
                )
            }
        }
    }

    suspend fun clearTroubleCodes(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val activeSocket = socket ?: error("Not connected to OBD2 adapter")
            if (!activeSocket.isConnected) error("Adapter connection closed")
            sendCommand(activeSocket.inputStream, activeSocket.outputStream, "04")
            val recheck = sendCommand(activeSocket.inputStream, activeSocket.outputStream, "03")
            _state.value = _state.value.copy(troubleCodes = ObdPidParser.parseTroubleCodes(recheck))
        }
    }

    fun disconnect() {
        pollingJob?.cancel()
        pollingJob = null
        runCatching { socket?.close() }
        socket = null
        _state.value = _state.value.copy(
            status = ObdConnectionStatus.DISCONNECTED,
            statusMessage = "Disconnected from OBD2 adapter.",
            rpm = null,
            vehicleSpeedKmh = null,
            coolantTempC = null,
            engineLoadPct = null,
            throttlePositionPct = null,
            intakeTempC = null,
            batteryVoltage = null,
            troubleCodes = emptyList()
        )
    }

    private fun sendCommand(input: InputStream, output: OutputStream, command: String): String {
        output.write("$command\r".toByteArray(Charsets.US_ASCII))
        output.flush()
        val sb = StringBuilder()
        val start = System.currentTimeMillis()
        while (System.currentTimeMillis() - start < 1500L) {
            if (input.available() > 0) {
                val b = input.read()
                if (b == -1) break
                val ch = b.toChar()
                if (ch == '>') break
                sb.append(ch)
            } else {
                Thread.sleep(25L)
            }
        }
        return sb.toString().trim()
    }
}
