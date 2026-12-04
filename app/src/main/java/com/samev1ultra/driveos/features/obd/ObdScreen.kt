package com.samev1ultra.driveos.features.obd

import android.Manifest
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.samev1ultra.driveos.core.theme.EurostileFamily
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.ui.components.AutomotiveSpeedDial
import com.samev1ultra.driveos.ui.components.AutomotiveTachometerDial
import com.samev1ultra.driveos.ui.components.HmiHairlineHorizontal
import com.samev1ultra.driveos.ui.components.HmiSectionTitle
import com.samev1ultra.driveos.ui.components.HmiSurface
import com.samev1ultra.driveos.R
import java.util.Locale

@Composable
fun ObdScreen(
    obdState: ObdTelemetryState,
    showClearDtcDialog: Boolean,
    dtcActionMessage: String?,
    onRefreshAdapters: () -> Unit,
    onConnectAdapter: (String, String) -> Unit,
    onDisconnect: () -> Unit,
    onRequestClearDtcs: () -> Unit,
    onDismissClearDtcs: () -> Unit,
    onConfirmClearDtcs: () -> Unit,
    onClearActionMessage: () -> Unit,
    onOpenBluetoothSettings: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current

    val btPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN)
    } else {
        arrayOf(Manifest.permission.BLUETOOTH, Manifest.permission.BLUETOOTH_ADMIN)
    }

    val btLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onRefreshAdapters()
    }

    LaunchedEffect(Unit) {
        onRefreshAdapters()
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isTablet = maxWidth >= 760.dp
        val dialSize = when {
            maxWidth >= 840.dp -> 220.dp
            maxWidth >= 600.dp -> 196.dp
            else -> 168.dp
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1040.dp),
            contentPadding = PaddingValues(
                horizontal = if (isTablet) 28.dp else 20.dp,
                vertical = if (isTablet) 18.dp else 14.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        item {
            HmiSurface(elevated = obdState.status == ObdConnectionStatus.CONNECTED) {
                HmiSectionTitle(
                    title = "ELM327 Bluetooth Adapter",
                    subtitle = "${obdState.status.label} · ${obdState.statusMessage}",
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (obdState.status == ObdConnectionStatus.CONNECTED ||
                                obdState.status == ObdConnectionStatus.CONNECTING
                            ) {
                                OutlinedButton(onClick = onDisconnect) { Text("Disconnect") }
                            }
                            IconButton(onClick = onRefreshAdapters) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh adapters", tint = t.textPrimary)
                            }
                        }
                    }
                )

                if (!obdState.isBluetoothSupported) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Bluetooth hardware is unavailable on this device. Core DriveOS features continue normally.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = t.warning
                    )
                } else if (!obdState.hasBluetoothPermission || !obdState.isBluetoothEnabled) {
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!obdState.hasBluetoothPermission) {
                            Button(
                                onClick = { btLauncher.launch(btPermissions) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = t.accent,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("obd_grant_bt_btn")
                            ) {
                                Icon(Icons.Outlined.Bluetooth, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Grant Bluetooth")
                            }
                        }
                        OutlinedButton(onClick = { onOpenBluetoothSettings(Settings.ACTION_BLUETOOTH_SETTINGS) }) {
                            Text("Bluetooth Settings")
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                AutomotiveTachometerDial(
                    rpm = obdState.rpm,
                    secondaryValue = obdState.rpm?.toString() ?: "—",
                    secondaryUnit = "RPM",
                    size = dialSize
                )
                AutomotiveSpeedDial(
                    speedValue = (obdState.vehicleSpeedKmh ?: 0).toFloat(),
                    maxScale = 240f,
                    unitLabel = "ECU KM/H",
                    centerDisplay = obdState.vehicleSpeedKmh?.toString() ?: "—",
                    statusSubtitle = if (obdState.vehicleSpeedKmh == null) "Unavailable" else "ECU",
                    size = dialSize,
                    isUnavailable = obdState.vehicleSpeedKmh == null
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ObdMetric("Coolant", obdState.coolantTempC?.let { "$it °C" } ?: "Unavailable")
                ObdMetric("Load", obdState.engineLoadPct?.let { "$it%" } ?: "Unavailable")
                ObdMetric("Throttle", obdState.throttlePositionPct?.let { "$it%" } ?: "Unavailable")
                ObdMetric("Intake", obdState.intakeTempC?.let { "$it °C" } ?: "Unavailable")
                ObdMetric("Voltage", obdState.batteryVoltage?.let { String.format(Locale.US, "%.1f V", it) } ?: "Unavailable")
            }
        }

        item { HmiHairlineHorizontal() }

        item {
            HmiSectionTitle(
                title = "Diagnostic Trouble Codes",
                subtitle = if (obdState.troubleCodes.isEmpty()) "No active ECU fault codes"
                else "${obdState.troubleCodes.size} active code(s)",
                trailing = {
                    if (obdState.status == ObdConnectionStatus.CONNECTED) {
                        OutlinedButton(onClick = onRequestClearDtcs) {
                            Text("Clear Codes", color = t.critical)
                        }
                    }
                }
            )
            if (obdState.troubleCodes.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                obdState.troubleCodes.forEach { code ->
                    Row(
                        modifier = Modifier.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Warning, contentDescription = null, tint = t.warning, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(code, style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
                    }
                }
            }
            if (!dtcActionMessage.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(dtcActionMessage, style = MaterialTheme.typography.bodyMedium, color = t.accent)
            }
        }

        item { HmiHairlineHorizontal() }

        item {
            HmiSectionTitle(
                title = "Paired Bluetooth Adapters",
                subtitle = "Pair your ELM327 in Android Bluetooth Settings (PIN 1234 or 0000), then connect below.",
                trailing = {
                    TextButton(onClick = { onOpenBluetoothSettings(Settings.ACTION_BLUETOOTH_SETTINGS) }) {
                        Text("Pair Device")
                    }
                }
            )
        }

        if (obdState.pairedDevices.isEmpty()) {
            item {
                Text(
                    text = "No paired adapters found. Unavailable PIDs on clone adapters are marked Unavailable rather than 0.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = t.textSecondary
                )
            }
        } else if (isTablet) {
            val devicePairs = obdState.pairedDevices.chunked(2)
            items(devicePairs, key = { pair -> pair.first().address }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { dev ->
                        val isConnected = obdState.connectedDeviceAddress == dev.address &&
                            obdState.status == ObdConnectionStatus.CONNECTED
                        PairedAdapterCard(
                            dev = dev,
                            isConnected = isConnected,
                            onConnect = { onConnectAdapter(dev.address, dev.name) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(obdState.pairedDevices, key = { it.address }) { dev ->
                val isConnected = obdState.connectedDeviceAddress == dev.address &&
                    obdState.status == ObdConnectionStatus.CONNECTED
                PairedAdapterCard(
                    dev = dev,
                    isConnected = isConnected,
                    onConnect = { onConnectAdapter(dev.address, dev.name) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        }
    }

    if (showClearDtcDialog) {
        AlertDialog(
            onDismissRequest = onDismissClearDtcs,
            containerColor = t.surfaceElevated,
            titleContentColor = t.textPrimary,
            textContentColor = t.textSecondary,
            title = { Text("Confirm Clear Trouble Codes") },
            text = { Text(stringResource(R.string.obd_clear_warning)) },
            confirmButton = {
                Button(
                    onClick = onConfirmClearDtcs,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = t.critical,
                        contentColor = androidx.compose.ui.graphics.Color.White
                    )
                ) {
                    Text("Clear Codes")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissClearDtcs) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PairedAdapterCard(
    dev: PairedObdAdapter,
    isConnected: Boolean,
    onConnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    Surface(
        onClick = onConnect,
        shape = RoundedCornerShape(10.dp),
        color = if (isConnected) t.surfaceElevated else t.surfaceRaised,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.Build, contentDescription = null, tint = t.accent)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(dev.name, style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
                    Text(dev.address, style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
                }
            }
            Text(
                text = if (isConnected) "Connected" else "Connect",
                style = MaterialTheme.typography.labelLarge,
                color = t.accent
            )
        }
    }
}

@Composable
private fun ObdMetric(label: String, value: String) {
    val t = LocalDriveOsColors.current
    Column {
        Text(
            text = value,
            fontFamily = EurostileFamily,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = t.textPrimary
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = t.textMuted)
    }
}
