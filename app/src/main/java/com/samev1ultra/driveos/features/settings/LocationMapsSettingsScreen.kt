package com.samev1ultra.driveos.features.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.samev1ultra.driveos.core.device.DeviceCapabilitiesSnapshot
import com.samev1ultra.driveos.core.device.GoogleMapsLocationState
import com.samev1ultra.driveos.core.device.LocationDiagnosticsHelper
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.features.gps.DrivingTelemetryState
import com.samev1ultra.driveos.features.gps.GpsSignalStatus
import com.samev1ultra.driveos.ui.components.HmiHairlineHorizontal
import com.samev1ultra.driveos.ui.components.HmiSectionTitle
import com.samev1ultra.driveos.ui.components.HmiSurface
import kotlin.math.roundToInt

@Composable
fun LocationMapsSettingsScreen(
    telemetry: DrivingTelemetryState,
    capabilities: DeviceCapabilitiesSnapshot,
    onOpenGoogleMaps: () -> Unit,
    onPermissionRequested: () -> Unit,
    onPermissionsGranted: () -> Unit,
    onOpenSystemLocationSettings: () -> Unit,
    onOpenDriveOsPermissions: () -> Unit,
    onOpenGoogleMapsPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            LocationMapsSettingsContent(
                telemetry = telemetry,
                capabilities = capabilities,
                onOpenGoogleMaps = onOpenGoogleMaps,
                onPermissionRequested = onPermissionRequested,
                onPermissionsGranted = onPermissionsGranted,
                onOpenSystemLocationSettings = onOpenSystemLocationSettings,
                onOpenDriveOsPermissions = onOpenDriveOsPermissions,
                onOpenGoogleMapsPermissions = onOpenGoogleMapsPermissions
            )
        }
    }
}

@Composable
fun LocationMapsSettingsContent(
    telemetry: DrivingTelemetryState,
    capabilities: DeviceCapabilitiesSnapshot,
    onOpenGoogleMaps: () -> Unit,
    onPermissionRequested: () -> Unit,
    onPermissionsGranted: () -> Unit,
    onOpenSystemLocationSettings: () -> Unit,
    onOpenDriveOsPermissions: () -> Unit,
    onOpenGoogleMapsPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onPermissionsGranted()
    }

    val googleMapsDiagnosis = LocationDiagnosticsHelper.diagnoseGoogleMapsReason(capabilities)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Live GPS & Permission Diagnostics
        HmiSectionTitle(
            title = "Location Status & GPS Diagnostics",
            subtitle = "Real-time headunit location permissions, providers, and fix accuracy"
        )

        HmiSurface(elevated = false) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StatusDiagnosticRow(
                    label = "DriveOS Permission",
                    value = when {
                        telemetry.hasPreciseLocation -> "Precise Granted"
                        telemetry.hasLocationPermission -> "Approximate Only"
                        else -> "Denied / Not Granted"
                    },
                    isHealthy = telemetry.hasPreciseLocation
                )
                StatusDiagnosticRow(
                    label = "Device Location Services",
                    value = if (telemetry.isGpsEnabled) "Enabled" else "Disabled",
                    isHealthy = telemetry.isGpsEnabled
                )
                StatusDiagnosticRow(
                    label = "GPS Fix & Status",
                    value = when (telemetry.signalStatus) {
                        GpsSignalStatus.FIX_ACTIVE -> {
                            val acc = telemetry.accuracyMeters?.let { " · ±${it.roundToInt()} m" } ?: ""
                            "${telemetry.providerSource.label}$acc"
                        }
                        GpsSignalStatus.SIGNAL_LOST -> "Signal Lost (showing last fix)"
                        else -> telemetry.signalStatus.label
                    },
                    isHealthy = telemetry.signalStatus == GpsSignalStatus.FIX_ACTIVE
                )
                StatusDiagnosticRow(
                    label = "Satellites",
                    value = telemetry.satelliteCount?.let { total ->
                        "${telemetry.satellitesUsed ?: 0} used / $total visible"
                    } ?: "Not reported",
                    isHealthy = (telemetry.satellitesUsed ?: 0) > 0
                )
                StatusDiagnosticRow(
                    label = "Vehicle Heading Source",
                    value = when {
                        !telemetry.hasReliableHeading -> "Stationary (Neutral)"
                        telemetry.isHeadingFromGps -> "GPS Bearing (${telemetry.cardinalDirection} · ${telemetry.headingDegrees.roundToInt()}°)"
                        else -> "Compass Sensor (${telemetry.cardinalDirection} · ${telemetry.headingDegrees.roundToInt()}°)"
                    },
                    isHealthy = telemetry.hasReliableHeading
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!telemetry.hasPreciseLocation) {
                        Button(
                            onClick = {
                                if (!telemetry.hasLocationPermission) {
                                    onPermissionRequested()
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                } else {
                                    onOpenDriveOsPermissions()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = t.accent,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("loc_grant_precise_btn")
                        ) {
                            Icon(Icons.Outlined.GpsFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (!telemetry.hasLocationPermission) "Grant Location" else "Enable Precise")
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenSystemLocationSettings,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("loc_system_settings_btn")
                    ) {
                        Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Android Location")
                    }
                }
            }
        }

        HmiHairlineHorizontal()

        // 2. Google Maps Independent Permissions & Launch Handoff
        HmiSectionTitle(
            title = "Google Maps Integration",
            subtitle = "Google Maps uses its own Android permissions and Play Services stack"
        )

        HmiSurface(elevated = false) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StatusDiagnosticRow(
                    label = "Google Maps Installed",
                    value = if (capabilities.isGoogleMapsInstalled) "Installed" else "Not Installed",
                    isHealthy = capabilities.isGoogleMapsInstalled
                )
                StatusDiagnosticRow(
                    label = "Google Maps Location Permission",
                    value = when (capabilities.googleMapsLocationState) {
                        GoogleMapsLocationState.PRECISE_GRANTED -> "Precise Granted"
                        GoogleMapsLocationState.APPROXIMATE_ONLY -> "Approximate Only"
                        GoogleMapsLocationState.DENIED_OR_UNAVAILABLE -> "Denied / Missing"
                        GoogleMapsLocationState.NOT_INSTALLED -> "Not Installed"
                    },
                    isHealthy = capabilities.googleMapsLocationState == GoogleMapsLocationState.PRECISE_GRANTED
                )
                StatusDiagnosticRow(
                    label = "Google Play Services",
                    value = if (capabilities.isPlayServicesAvailable) "Available" else "Missing / Outdated",
                    isHealthy = capabilities.isPlayServicesAvailable
                )

                Text(
                    text = googleMapsDiagnosis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (capabilities.googleMapsLocationState == GoogleMapsLocationState.PRECISE_GRANTED &&
                        capabilities.isLocationServicesEnabled &&
                        capabilities.isPlayServicesAvailable
                    ) t.textSecondary else t.warning
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (capabilities.isGoogleMapsInstalled &&
                        capabilities.googleMapsLocationState != GoogleMapsLocationState.PRECISE_GRANTED
                    ) {
                        OutlinedButton(
                            onClick = onOpenGoogleMapsPermissions,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("gmaps_permissions_btn")
                        ) {
                            Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Google Maps Permissions")
                        }
                    }

                    Button(
                        onClick = onOpenGoogleMaps,
                        enabled = capabilities.isGoogleMapsInstalled,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = t.accent,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("open_google_maps_btn")
                    ) {
                        Icon(Icons.Outlined.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Google Maps")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusDiagnosticRow(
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
                tint = if (isHealthy) t.success else t.warning,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = if (isHealthy) t.textPrimary else t.warning
            )
        }
    }
}
