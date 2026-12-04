package com.samev1ultra.driveos.features.settings

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BluetoothConnected
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.samev1ultra.driveos.core.device.DeviceCapabilitiesSnapshot
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.features.media.ActiveMediaState
import com.samev1ultra.driveos.features.obd.ObdConnectionStatus
import com.samev1ultra.driveos.features.obd.ObdTelemetryState
import com.samev1ultra.driveos.ui.components.HmiHairlineHorizontal
import com.samev1ultra.driveos.ui.components.HmiSectionTitle
import com.samev1ultra.driveos.ui.components.HmiSurface

@Composable
fun WifiSettingsContent(
    capabilities: DeviceCapabilitiesSnapshot,
    onRefresh: () -> Unit,
    onOpenWifiPanel: () -> Unit,
    onOpenSystemWifiSettings: () -> Unit,
    onOpenHotspotSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        HmiSectionTitle(
            title = "Headunit Wi-Fi & Network",
            subtitle = "Connect to a mobile hotspot or garage Wi-Fi for weather and live map tiles",
            trailing = {
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("wifi_refresh_btn")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh Wi-Fi status", tint = t.textPrimary)
                }
            }
        )

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val wideSplit = maxWidth >= 620.dp
            if (wideSplit) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    WifiStatusCard(
                        capabilities = capabilities,
                        modifier = Modifier.weight(1f)
                    )
                    WifiActionsCard(
                        capabilities = capabilities,
                        onOpenWifiPanel = onOpenWifiPanel,
                        onOpenSystemWifiSettings = onOpenSystemWifiSettings,
                        onOpenHotspotSettings = onOpenHotspotSettings,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    WifiStatusCard(capabilities = capabilities, modifier = Modifier.fillMaxWidth())
                    WifiActionsCard(
                        capabilities = capabilities,
                        onOpenWifiPanel = onOpenWifiPanel,
                        onOpenSystemWifiSettings = onOpenSystemWifiSettings,
                        onOpenHotspotSettings = onOpenHotspotSettings,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun WifiStatusCard(
    capabilities: DeviceCapabilitiesSnapshot,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    HmiSurface(elevated = false, modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Wifi,
                    contentDescription = "Wi-Fi",
                    tint = if (capabilities.isWifiConnected) t.accent else t.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Text("Connection Status", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
            }
            HmiHairlineHorizontal()
            ConnectivityStatusRow(
                label = "Wi-Fi Hardware",
                value = if (capabilities.hasWifiHardware) "Supported" else "Unavailable",
                isHealthy = capabilities.hasWifiHardware
            )
            ConnectivityStatusRow(
                label = "Wi-Fi Radio",
                value = if (capabilities.isWifiEnabled) "Enabled" else "Off",
                isHealthy = capabilities.isWifiEnabled
            )
            ConnectivityStatusRow(
                label = "Network State",
                value = when {
                    !capabilities.isWifiEnabled -> "Disabled"
                    capabilities.isWifiConnected && !capabilities.wifiSsidLabel.isNullOrBlank() ->
                        capabilities.wifiSsidLabel
                    capabilities.isWifiConnected -> "Connected (Active)"
                    else -> "Not Connected"
                },
                isHealthy = capabilities.isWifiConnected
            )
            if (capabilities.isWifiConnected && capabilities.wifiLinkSpeedMbps != null) {
                ConnectivityStatusRow(
                    label = "Link Speed",
                    value = "${capabilities.wifiLinkSpeedMbps} Mbps",
                    isHealthy = true
                )
            }
        }
    }
}

@Composable
private fun WifiActionsCard(
    capabilities: DeviceCapabilitiesSnapshot,
    onOpenWifiPanel: () -> Unit,
    onOpenSystemWifiSettings: () -> Unit,
    onOpenHotspotSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    HmiSurface(elevated = false, modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Wi-Fi Controls", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
            Text(
                text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    "Use the Android Wi-Fi quick panel to toggle Wi-Fi or join your phone hotspot without leaving the cockpit."
                } else {
                    "Open Android Wi-Fi Settings to toggle Wi-Fi and connect to nearby networks."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = t.textSecondary
            )

            Button(
                onClick = onOpenWifiPanel,
                enabled = capabilities.hasWifiHardware,
                colors = ButtonDefaults.buttonColors(
                    containerColor = t.accent,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("settings_wifi_panel_btn")
            ) {
                Icon(Icons.Outlined.Wifi, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) "Open Wi-Fi Quick Panel" else "Manage Wi-Fi Networks")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenSystemWifiSettings,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("settings_wifi_system_btn")
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Wi-Fi Settings")
                }

                OutlinedButton(
                    onClick = onOpenHotspotSettings,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("settings_hotspot_btn")
                ) {
                    Icon(Icons.Outlined.Router, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Network")
                }
            }
        }
    }
}

@Composable
fun BluetoothSettingsContent(
    capabilities: DeviceCapabilitiesSnapshot,
    media: ActiveMediaState,
    obdState: ObdTelemetryState,
    onRefresh: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onConnectObdAdapter: (String, String) -> Unit,
    onOpenObd2: () -> Unit,
    onOpenMedia: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current

    val btPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN)
    } else {
        arrayOf(Manifest.permission.BLUETOOTH, Manifest.permission.BLUETOOTH_ADMIN)
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onRefresh()
    }

    val btEnableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRefresh()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        HmiSectionTitle(
            title = "Bluetooth Audio, Phone & OBD2",
            subtitle = "Manage headunit Bluetooth status, paired adapters, and audio links",
            trailing = {
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("bt_refresh_btn")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh Bluetooth status", tint = t.textPrimary)
                }
            }
        )

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val wideSplit = maxWidth >= 620.dp
            if (wideSplit) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    BluetoothStatusCard(
                        capabilities = capabilities,
                        media = media,
                        obdState = obdState,
                        modifier = Modifier.weight(1f)
                    )
                    BluetoothActionsCard(
                        capabilities = capabilities,
                        onGrantPermission = { btPermissionLauncher.launch(btPermissions) },
                        onRequestEnableBt = {
                            val enableIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
                            runCatching { btEnableLauncher.launch(enableIntent) }
                                .onFailure { onOpenBluetoothSettings() }
                        },
                        onOpenBluetoothSettings = onOpenBluetoothSettings,
                        onOpenObd2 = onOpenObd2,
                        onOpenMedia = onOpenMedia,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    BluetoothStatusCard(
                        capabilities = capabilities,
                        media = media,
                        obdState = obdState,
                        modifier = Modifier.fillMaxWidth()
                    )
                    BluetoothActionsCard(
                        capabilities = capabilities,
                        onGrantPermission = { btPermissionLauncher.launch(btPermissions) },
                        onRequestEnableBt = {
                            val enableIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
                            runCatching { btEnableLauncher.launch(enableIntent) }
                                .onFailure { onOpenBluetoothSettings() }
                        },
                        onOpenBluetoothSettings = onOpenBluetoothSettings,
                        onOpenObd2 = onOpenObd2,
                        onOpenMedia = onOpenMedia,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        HmiHairlineHorizontal()

        HmiSectionTitle(
            title = "Paired Bluetooth Devices",
            subtitle = if (capabilities.hasBluetoothConnectPermission) {
                "Tap an ELM327 / OBD2 adapter to connect directly, or pair phones in Android Bluetooth Settings"
            } else {
                "Grant Bluetooth permission above to inspect paired devices directly inside DriveOS"
            }
        )

        if (!capabilities.hasBluetoothConnectPermission || !capabilities.isBluetoothEnabled) {
            Text(
                text = if (!capabilities.hasBluetoothConnectPermission) {
                    "Bluetooth permission is required on Android 12+ to list paired headunit adapters."
                } else {
                    "Turn Bluetooth on to view and connect paired devices."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = t.textSecondary
            )
        } else if (obdState.pairedDevices.isEmpty()) {
            Text(
                text = "No paired classic Bluetooth devices reported. Open Bluetooth Settings to pair a phone or OBD2 adapter.",
                style = MaterialTheme.typography.bodyMedium,
                color = t.textSecondary
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                obdState.pairedDevices.forEach { dev ->
                    val isObdConnected = obdState.connectedDeviceAddress == dev.address &&
                        obdState.status == ObdConnectionStatus.CONNECTED
                    Surface(
                        onClick = { onConnectObdAdapter(dev.address, dev.name) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isObdConnected) t.surfaceElevated else t.surfaceRaised,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isObdConnected) Icons.Outlined.BluetoothConnected else Icons.Outlined.Bluetooth,
                                    contentDescription = null,
                                    tint = if (isObdConnected) t.success else t.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(dev.name, style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
                                    Text(dev.address, style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
                                }
                            }
                            Text(
                                text = if (isObdConnected) "ECU Connected" else "Connect OBD2",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isObdConnected) t.success else t.accent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BluetoothStatusCard(
    capabilities: DeviceCapabilitiesSnapshot,
    media: ActiveMediaState,
    obdState: ObdTelemetryState,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    HmiSurface(elevated = false, modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (capabilities.isBluetoothEnabled) Icons.Outlined.BluetoothConnected else Icons.Outlined.Bluetooth,
                    contentDescription = "Bluetooth",
                    tint = if (capabilities.isBluetoothEnabled) t.accent else t.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Text("Radio & Links", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
            }
            HmiHairlineHorizontal()
            ConnectivityStatusRow(
                label = "Bluetooth Stack",
                value = if (capabilities.hasBluetoothHardware) "Available" else "Unavailable",
                isHealthy = capabilities.hasBluetoothHardware
            )
            ConnectivityStatusRow(
                label = "Bluetooth Radio",
                value = if (capabilities.isBluetoothEnabled) "Enabled" else "Off",
                isHealthy = capabilities.isBluetoothEnabled
            )
            ConnectivityStatusRow(
                label = "Permission",
                value = if (capabilities.hasBluetoothConnectPermission) "Granted" else "Needed",
                isHealthy = capabilities.hasBluetoothConnectPermission
            )
            ConnectivityStatusRow(
                label = "BT Audio / A2DP",
                value = when {
                    media.isBluetoothConnected && media.bluetoothDeviceName.isNotBlank() -> media.bluetoothDeviceName
                    media.isBluetoothConnected -> "Audio Connected"
                    else -> "Standby"
                },
                isHealthy = media.isBluetoothConnected
            )
            ConnectivityStatusRow(
                label = "ECU / OBD2 Link",
                value = if (obdState.status == ObdConnectionStatus.CONNECTED) {
                    obdState.connectedDeviceName.ifBlank { "Connected" }
                } else {
                    obdState.status.label
                },
                isHealthy = obdState.status == ObdConnectionStatus.CONNECTED
            )
        }
    }
}

@Composable
private fun BluetoothActionsCard(
    capabilities: DeviceCapabilitiesSnapshot,
    onGrantPermission: () -> Unit,
    onRequestEnableBt: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenObd2: () -> Unit,
    onOpenMedia: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    HmiSurface(elevated = false, modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Bluetooth Actions", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
            Text(
                text = "Pair phones for A2DP music & AVRCP steering controls, or pair ELM327 adapters for live OBD2 ECU gauges.",
                style = MaterialTheme.typography.bodyMedium,
                color = t.textSecondary
            )

            if (!capabilities.hasBluetoothConnectPermission && capabilities.hasBluetoothHardware) {
                Button(
                    onClick = onGrantPermission,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = t.accent,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("settings_bt_grant_btn")
                ) {
                    Icon(Icons.Outlined.Bluetooth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Grant Bluetooth Permission")
                }
            } else if (!capabilities.isBluetoothEnabled && capabilities.hasBluetoothHardware) {
                Button(
                    onClick = onRequestEnableBt,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = t.accent,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("settings_bt_enable_btn")
                ) {
                    Icon(Icons.Outlined.Bluetooth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Turn On Bluetooth")
                }
            }

            OutlinedButton(
                onClick = onOpenBluetoothSettings,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("settings_bt_system_btn")
            ) {
                Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Pair & Manage in Android Settings")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenObd2,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Outlined.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("OBD2 ECU")
                }
                OutlinedButton(
                    onClick = onOpenMedia,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Outlined.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("BT Media")
                }
            }
        }
    }
}

@Composable
private fun ConnectivityStatusRow(
    label: String,
    value: String,
    isHealthy: Boolean
) {
    val t = LocalDriveOsColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = t.textSecondary,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isHealthy) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = if (isHealthy) t.success else t.textMuted,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = if (isHealthy) t.textPrimary else t.textSecondary
            )
        }
    }
}
