package com.samev1ultra.driveos.features.diagnostics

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.samev1ultra.driveos.core.device.DeviceCapabilitiesSnapshot
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.ui.components.HmiHairlineHorizontal
import com.samev1ultra.driveos.ui.components.HmiSectionTitle
import com.samev1ultra.driveos.ui.components.HorizontalTelemetryBar
import java.util.Locale

@Composable
fun DiagnosticsScreen(
    capabilities: DeviceCapabilitiesSnapshot,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    val usedRamMb = (capabilities.totalRamMb - capabilities.availableRamMb).coerceAtLeast(0L)
    val ramFraction = if (capabilities.totalRamMb > 0L) usedRamMb.toFloat() / capabilities.totalRamMb.toFloat() else 0f
    val usedStorageGb = (capabilities.totalStorageGb - capabilities.availableStorageGb).coerceAtLeast(0.0)
    val storageFraction = if (capabilities.totalStorageGb > 0.0) (usedStorageGb / capabilities.totalStorageGb).toFloat() else 0f

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isTablet = maxWidth >= 780.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1120.dp),
            contentPadding = PaddingValues(
                horizontal = if (isTablet) 28.dp else 20.dp,
                vertical = if (isTablet) 18.dp else 14.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isTablet) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            DiagnosticsHardwareSection(capabilities = capabilities, onRefresh = onRefresh)
                            HmiHairlineHorizontal()
                            DiagnosticsMemorySection(
                                capabilities = capabilities,
                                usedRamMb = usedRamMb,
                                ramFraction = ramFraction,
                                usedStorageGb = usedStorageGb,
                                storageFraction = storageFraction
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            DiagnosticsCapabilitiesSection(capabilities = capabilities)
                        }
                    }
                }
            } else {
                item { DiagnosticsHardwareSection(capabilities = capabilities, onRefresh = onRefresh) }
                item { HmiHairlineHorizontal() }
                item {
                    DiagnosticsMemorySection(
                        capabilities = capabilities,
                        usedRamMb = usedRamMb,
                        ramFraction = ramFraction,
                        usedStorageGb = usedStorageGb,
                        storageFraction = storageFraction
                    )
                }
                item { HmiHairlineHorizontal() }
                item { DiagnosticsCapabilitiesSection(capabilities = capabilities) }
            }

            item { HmiHairlineHorizontal() }

            item {
                Text(
                    text = "DriveOS reads only documented Android APIs. Unexposed MCU temperatures or proprietary CANBUS firmware parameters are never fabricated.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = t.textMuted
                )
            }
        }
    }
}

@Composable
private fun DiagnosticsHardwareSection(
    capabilities: DeviceCapabilitiesSnapshot,
    onRefresh: () -> Unit
) {
    val t = LocalDriveOsColors.current
    Column {
        HmiSectionTitle(
            title = "Headunit Hardware & System",
            subtitle = "${capabilities.manufacturer} ${capabilities.model}",
            trailing = {
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh diagnostics", tint = t.textPrimary)
                }
            }
        )
        Spacer(Modifier.height(8.dp))
        DiagRow("Android Version", "Android ${capabilities.androidVersion} (API ${capabilities.sdkInt})")
        DiagRow("Manufacturer / Model", "${capabilities.manufacturer} ${capabilities.model}")
        DiagRow("Platform / Board", capabilities.deviceBoard)
        DiagRow("Processor ABI", capabilities.hardwareAbi)
        DiagRow("Display", "${capabilities.screenWidthPx} × ${capabilities.screenHeightPx} px (${capabilities.densityDpi} dpi)")
        DiagRow(
            "Power / Battery",
            capabilities.batteryPercent?.let { "$it%" + if (capabilities.isCharging == true) " (Charging)" else "" }
                ?: "Not exposed by headunit"
        )
        DiagRow("DriveOS Version", capabilities.appVersionName)
    }
}

@Composable
private fun DiagnosticsMemorySection(
    capabilities: DeviceCapabilitiesSnapshot,
    usedRamMb: Long,
    ramFraction: Float,
    usedStorageGb: Double,
    storageFraction: Float
) {
    Column {
        HmiSectionTitle(title = "Memory & Storage", subtitle = "Read-only system overview")
        Spacer(Modifier.height(10.dp))
        HorizontalTelemetryBar(
            label = "RAM USAGE",
            valueText = "${usedRamMb} MB / ${capabilities.totalRamMb} MB",
            fraction = ramFraction
        )
        Spacer(Modifier.height(14.dp))
        HorizontalTelemetryBar(
            label = "INTERNAL STORAGE",
            valueText = String.format(Locale.US, "%.1f GB / %.1f GB", usedStorageGb, capabilities.totalStorageGb),
            fraction = storageFraction
        )
    }
}

@Composable
private fun DiagnosticsCapabilitiesSection(
    capabilities: DeviceCapabilitiesSnapshot
) {
    Column {
        HmiSectionTitle(title = "Capability Detection")
        Spacer(Modifier.height(8.dp))
        CapabilityRow("GPS Hardware Feature", capabilities.hasGpsHardware)
        CapabilityRow("Location Permission Granted", capabilities.hasLocationPermission)
        CapabilityRow("Precise Location (GPS) Granted", capabilities.hasFineLocationPermission)
        CapabilityRow("Android Location Services Enabled", capabilities.isLocationServicesEnabled)
        CapabilityRow("GPS / Network Provider Enabled", capabilities.isGpsProviderEnabled)
        CapabilityRow("Google Play Services Available", capabilities.isPlayServicesAvailable)
        CapabilityRow(
            "Google Maps Location Access",
            capabilities.googleMapsLocationState == com.samev1ultra.driveos.core.device.GoogleMapsLocationState.PRECISE_GRANTED
        )
        CapabilityRow("Compass / Rotation Sensors", capabilities.hasCompassSensors)
        CapabilityRow("Wi-Fi Hardware Stack", capabilities.hasWifiHardware)
        CapabilityRow("Wi-Fi Radio Enabled", capabilities.isWifiEnabled)
        CapabilityRow("Wi-Fi Connected", capabilities.isWifiConnected)
        CapabilityRow("Bluetooth Hardware Stack", capabilities.hasBluetoothHardware)
        CapabilityRow("Bluetooth Radio Enabled", capabilities.isBluetoothEnabled)
        CapabilityRow("Media Session Listener Access", capabilities.isMediaListenerEnabled)
        CapabilityRow("Default HOME Launcher Active", capabilities.isDefaultHomeLauncher)
    }
}

@Composable
private fun DiagRow(label: String, value: String) {
    val t = LocalDriveOsColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = t.textPrimary)
    }
}

@Composable
private fun CapabilityRow(label: String, available: Boolean) {
    val t = LocalDriveOsColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = t.textPrimary)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (available) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = if (available) t.success else t.textMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (available) "Available" else "Unavailable",
                style = MaterialTheme.typography.labelSmall,
                color = if (available) t.success else t.textMuted
            )
        }
    }
}
