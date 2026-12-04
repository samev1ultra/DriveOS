package com.samev1ultra.driveos.features.settings

import android.app.role.RoleManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.samev1ultra.driveos.core.device.DeviceCapabilitiesSnapshot
import com.samev1ultra.driveos.core.settings.DriveOsSettings
import com.samev1ultra.driveos.core.settings.SpeedUnit
import com.samev1ultra.driveos.core.settings.TempUnit
import com.samev1ultra.driveos.core.theme.AmbientColor
import com.samev1ultra.driveos.core.theme.AppearanceMode
import com.samev1ultra.driveos.core.theme.DashboardLayoutStyle
import com.samev1ultra.driveos.core.theme.DriveOsVisualTheme
import com.samev1ultra.driveos.core.theme.EffectiveDisplayMode
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.features.customization.AppearanceSettingsContent
import com.samev1ultra.driveos.features.gps.DrivingTelemetryState
import com.samev1ultra.driveos.features.media.ActiveMediaState
import com.samev1ultra.driveos.features.obd.ObdConnectionStatus
import com.samev1ultra.driveos.features.obd.ObdTelemetryState
import com.samev1ultra.driveos.ui.components.HmiHairlineHorizontal
import com.samev1ultra.driveos.ui.components.HmiHairlineVertical
import com.samev1ultra.driveos.ui.components.HmiSurface

private enum class SettingsCategory(val title: String, val icon: ImageVector) {
    GENERAL("General", Icons.Outlined.Settings),
    WIFI("Wi-Fi", Icons.Outlined.Wifi),
    BLUETOOTH("Bluetooth", Icons.Outlined.Bluetooth),
    APPEARANCE("Appearance", Icons.Outlined.Palette),
    HOME_SCREEN("Home Screen", Icons.Outlined.Dashboard),
    LOCATION_MAPS("Location & Navigation", Icons.Outlined.MyLocation),
    NAVIGATION("Navigation", Icons.Outlined.Navigation),
    WEATHER("Weather", Icons.Outlined.Cloud),
    GPS_DRIVING("GPS & Driving", Icons.Outlined.GpsFixed),
    MEDIA("Media", Icons.Outlined.MusicNote),
    OBD2("OBD2", Icons.Outlined.Build),
    VEHICLE("Vehicle", Icons.Outlined.DirectionsCar),
    PRIVACY("Privacy", Icons.Outlined.Lock),
    ABOUT("About", Icons.Outlined.Info)
}

@Composable
fun SettingsScreen(
    settings: DriveOsSettings,
    effectiveDisplayMode: EffectiveDisplayMode,
    telemetry: DrivingTelemetryState,
    capabilities: DeviceCapabilitiesSnapshot,
    media: ActiveMediaState,
    obdState: ObdTelemetryState,
    isLauncherMode: Boolean,
    onSet24HourClock: (Boolean) -> Unit,
    onSetSpeedUnit: (SpeedUnit) -> Unit,
    onSetTempUnit: (TempUnit) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSetOverrideCurrentLauncher: (Boolean) -> Unit,
    onSelectAppearanceMode: (AppearanceMode) -> Unit,
    onSelectVisualTheme: (DriveOsVisualTheme) -> Unit,
    onSelectAccentOverride: (AmbientColor?) -> Unit,
    onSelectLayoutStyle: (DashboardLayoutStyle) -> Unit,
    onRefreshCapabilities: () -> Unit,
    onOpenWifiPanel: () -> Unit,
    onOpenSystemWifiSettings: () -> Unit,
    onOpenHotspotSettings: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onConnectObdAdapter: (String, String) -> Unit,
    onOpenGoogleMaps: () -> Unit,
    onLocationPermissionRequested: () -> Unit,
    onLocationPermissionsGranted: () -> Unit,
    onOpenSystemLocationSettings: () -> Unit,
    onOpenGoogleMapsPermissions: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    onOpenHomeWidgets: () -> Unit,
    onOpenQuickAccess: () -> Unit,
    onOpenInstrumentDisplay: () -> Unit,
    onOpenLocationMaps: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenDriving: () -> Unit,
    onOpenMedia: () -> Unit,
    onOpenMediaAccessSettings: () -> Unit,
    onOpenObd2: () -> Unit,
    onOpenVehicle: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenAppPermissions: () -> Unit,
    onLaunchNavigationSettingsOrApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    var selectedCategoryName by rememberSaveable { mutableStateOf(SettingsCategory.GENERAL.name) }
    val selectedCategory = SettingsCategory.entries.firstOrNull { it.name == selectedCategoryName }
        ?: SettingsCategory.GENERAL

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        val leftPaneWidth = if (maxWidth >= 960.dp) 256.dp else 220.dp
        val detailHPadding = if (maxWidth >= 960.dp) 32.dp else 24.dp

        if (wide) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Left Category Pane
                LazyColumn(
                    modifier = Modifier
                        .width(leftPaneWidth)
                        .fillMaxHeight()
                        .background(t.bgSecondary.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    items(SettingsCategory.entries) { cat ->
                        val active = cat == selectedCategory
                        val statusBadge: String? = when (cat) {
                            SettingsCategory.WIFI -> when {
                                capabilities.isWifiConnected -> "On"
                                capabilities.isWifiEnabled -> "Ready"
                                else -> "Off"
                            }
                            SettingsCategory.BLUETOOTH -> when {
                                obdState.status == ObdConnectionStatus.CONNECTED -> "ECU"
                                media.isBluetoothConnected -> "Audio"
                                capabilities.isBluetoothEnabled -> "On"
                                else -> "Off"
                            }
                            else -> null
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .clickable { selectedCategoryName = cat.name }
                                .background(if (active) t.surfaceRaised else Color.Transparent)
                                .padding(horizontal = 16.dp)
                                .testTag("settings_cat_${cat.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (active) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(22.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(t.accent)
                                )
                                Spacer(Modifier.width(10.dp))
                            }
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = cat.title,
                                tint = if (active) t.accent else t.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = cat.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (active) t.textPrimary else t.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (statusBadge != null) {
                                Text(
                                    text = statusBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) t.accent else t.textMuted
                                )
                            }
                        }
                    }
                }
                HmiHairlineVertical()
                // Right Detail Pane
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = PaddingValues(horizontal = detailHPadding, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            SettingsCategoryDetail(
                                category = selectedCategory,
                                settings = settings,
                                effectiveDisplayMode = effectiveDisplayMode,
                                telemetry = telemetry,
                                capabilities = capabilities,
                                media = media,
                                obdState = obdState,
                                isLauncherMode = isLauncherMode,
                                onSet24HourClock = onSet24HourClock,
                                onSetSpeedUnit = onSetSpeedUnit,
                                onSetTempUnit = onSetTempUnit,
                                onSetKeepScreenOn = onSetKeepScreenOn,
                                onSetOverrideCurrentLauncher = onSetOverrideCurrentLauncher,
                                onSelectAppearanceMode = onSelectAppearanceMode,
                                onSelectVisualTheme = onSelectVisualTheme,
                                onSelectAccentOverride = onSelectAccentOverride,
                                onSelectLayoutStyle = onSelectLayoutStyle,
                                onRefreshCapabilities = onRefreshCapabilities,
                                onOpenWifiPanel = onOpenWifiPanel,
                                onOpenSystemWifiSettings = onOpenSystemWifiSettings,
                                onOpenHotspotSettings = onOpenHotspotSettings,
                                onOpenBluetoothSettings = onOpenBluetoothSettings,
                                onConnectObdAdapter = onConnectObdAdapter,
                                onOpenGoogleMaps = onOpenGoogleMaps,
                                onLocationPermissionRequested = onLocationPermissionRequested,
                                onLocationPermissionsGranted = onLocationPermissionsGranted,
                                onOpenSystemLocationSettings = onOpenSystemLocationSettings,
                                onOpenGoogleMapsPermissions = onOpenGoogleMapsPermissions,
                                onOpenDefaultLauncherSettings = onOpenDefaultLauncherSettings,
                                onOpenHomeWidgets = onOpenHomeWidgets,
                                onOpenQuickAccess = onOpenQuickAccess,
                                onOpenInstrumentDisplay = onOpenInstrumentDisplay,
                                onOpenLocationMaps = onOpenLocationMaps,
                                onOpenWeather = onOpenWeather,
                                onOpenDriving = onOpenDriving,
                                onOpenMedia = onOpenMedia,
                                onOpenMediaAccessSettings = onOpenMediaAccessSettings,
                                onOpenObd2 = onOpenObd2,
                                onOpenVehicle = onOpenVehicle,
                                onOpenDiagnostics = onOpenDiagnostics,
                                onOpenAppPermissions = onOpenAppPermissions,
                                onLaunchNavigationSettingsOrApp = onLaunchNavigationSettingsOrApp,
                                modifier = Modifier.widthIn(max = 880.dp)
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                items(SettingsCategory.entries) { category ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsCategoryDetail(
                            category = category,
                            settings = settings,
                            effectiveDisplayMode = effectiveDisplayMode,
                            telemetry = telemetry,
                            capabilities = capabilities,
                            media = media,
                            obdState = obdState,
                            isLauncherMode = isLauncherMode,
                            onSet24HourClock = onSet24HourClock,
                            onSetSpeedUnit = onSetSpeedUnit,
                            onSetTempUnit = onSetTempUnit,
                            onSetKeepScreenOn = onSetKeepScreenOn,
                            onSetOverrideCurrentLauncher = onSetOverrideCurrentLauncher,
                            onSelectAppearanceMode = onSelectAppearanceMode,
                            onSelectVisualTheme = onSelectVisualTheme,
                            onSelectAccentOverride = onSelectAccentOverride,
                            onSelectLayoutStyle = onSelectLayoutStyle,
                            onRefreshCapabilities = onRefreshCapabilities,
                            onOpenWifiPanel = onOpenWifiPanel,
                            onOpenSystemWifiSettings = onOpenSystemWifiSettings,
                            onOpenHotspotSettings = onOpenHotspotSettings,
                            onOpenBluetoothSettings = onOpenBluetoothSettings,
                            onConnectObdAdapter = onConnectObdAdapter,
                            onOpenGoogleMaps = onOpenGoogleMaps,
                            onLocationPermissionRequested = onLocationPermissionRequested,
                            onLocationPermissionsGranted = onLocationPermissionsGranted,
                            onOpenSystemLocationSettings = onOpenSystemLocationSettings,
                            onOpenGoogleMapsPermissions = onOpenGoogleMapsPermissions,
                            onOpenDefaultLauncherSettings = onOpenDefaultLauncherSettings,
                            onOpenHomeWidgets = onOpenHomeWidgets,
                            onOpenQuickAccess = onOpenQuickAccess,
                            onOpenInstrumentDisplay = onOpenInstrumentDisplay,
                            onOpenLocationMaps = onOpenLocationMaps,
                            onOpenWeather = onOpenWeather,
                            onOpenDriving = onOpenDriving,
                            onOpenMedia = onOpenMedia,
                            onOpenMediaAccessSettings = onOpenMediaAccessSettings,
                            onOpenObd2 = onOpenObd2,
                            onOpenVehicle = onOpenVehicle,
                            onOpenDiagnostics = onOpenDiagnostics,
                            onOpenAppPermissions = onOpenAppPermissions,
                            onLaunchNavigationSettingsOrApp = onLaunchNavigationSettingsOrApp
                        )
                        HmiHairlineHorizontal()
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCategoryDetail(
    category: SettingsCategory,
    settings: DriveOsSettings,
    effectiveDisplayMode: EffectiveDisplayMode,
    telemetry: DrivingTelemetryState,
    capabilities: DeviceCapabilitiesSnapshot,
    media: ActiveMediaState,
    obdState: ObdTelemetryState,
    isLauncherMode: Boolean,
    onSet24HourClock: (Boolean) -> Unit,
    onSetSpeedUnit: (SpeedUnit) -> Unit,
    onSetTempUnit: (TempUnit) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSetOverrideCurrentLauncher: (Boolean) -> Unit,
    onSelectAppearanceMode: (AppearanceMode) -> Unit,
    onSelectVisualTheme: (DriveOsVisualTheme) -> Unit,
    onSelectAccentOverride: (AmbientColor?) -> Unit,
    onSelectLayoutStyle: (DashboardLayoutStyle) -> Unit,
    onRefreshCapabilities: () -> Unit,
    onOpenWifiPanel: () -> Unit,
    onOpenSystemWifiSettings: () -> Unit,
    onOpenHotspotSettings: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onConnectObdAdapter: (String, String) -> Unit,
    onOpenGoogleMaps: () -> Unit,
    onLocationPermissionRequested: () -> Unit,
    onLocationPermissionsGranted: () -> Unit,
    onOpenSystemLocationSettings: () -> Unit,
    onOpenGoogleMapsPermissions: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    onOpenHomeWidgets: () -> Unit,
    onOpenQuickAccess: () -> Unit,
    onOpenInstrumentDisplay: () -> Unit,
    onOpenLocationMaps: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenDriving: () -> Unit,
    onOpenMedia: () -> Unit,
    onOpenMediaAccessSettings: () -> Unit,
    onOpenObd2: () -> Unit,
    onOpenVehicle: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenAppPermissions: () -> Unit,
    onLaunchNavigationSettingsOrApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    val context = LocalContext.current

    val homeRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRefreshCapabilities()
    }

    fun requestDefaultLauncherOverride() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                val roleIntent = roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                val started = runCatching { homeRoleLauncher.launch(roleIntent) }.isSuccess
                if (started) return
            }
        }
        onOpenDefaultLauncherSettings()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(category.title, style = MaterialTheme.typography.headlineMedium, color = t.textPrimary)

        when (category) {
            SettingsCategory.GENERAL -> {
                val currentLauncherDisplay = when {
                    capabilities.isDefaultHomeLauncher -> "DriveOS (System Default Home)"
                    !capabilities.currentDefaultLauncherLabel.isNullOrBlank() ->
                        "${capabilities.currentDefaultLauncherLabel} (${capabilities.currentDefaultLauncherPackage ?: "Stock"})"
                    !capabilities.currentDefaultLauncherPackage.isNullOrBlank() ->
                        capabilities.currentDefaultLauncherPackage
                    else -> "Stock Android Launcher"
                }

                HmiSurface(elevated = false) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Launcher & Home Override",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = t.textPrimary
                                )
                                Text(
                                    text = if (capabilities.isDefaultHomeLauncher) {
                                        "DriveOS is your Android HOME launcher"
                                    } else if (isLauncherMode) {
                                        "Override active (Fullscreen Cockpit Launcher Mode)"
                                    } else {
                                        "Companion Mode · Active Home: $currentLauncherDisplay"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isLauncherMode) t.accent else t.textSecondary
                                )
                            }
                            if (capabilities.isDefaultHomeLauncher) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Default Home Active",
                                    tint = t.success,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        HmiHairlineHorizontal()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Override Current Launcher",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = t.textPrimary
                                )
                                Text(
                                    text = "Run DriveOS as an immersive full-screen launcher, hide the Companion bar, and lock Home back-exit",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = t.textSecondary
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Switch(
                                checked = settings.overrideCurrentLauncher,
                                onCheckedChange = { enabled ->
                                    onSetOverrideCurrentLauncher(enabled)
                                    if (enabled && !capabilities.isDefaultHomeLauncher) {
                                        requestDefaultLauncherOverride()
                                    }
                                },
                                modifier = Modifier.testTag("settings_override_launcher_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    onSetOverrideCurrentLauncher(true)
                                    requestDefaultLauncherOverride()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = t.accent,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_default_home_btn")
                            ) {
                                Icon(Icons.Outlined.Home, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (capabilities.isDefaultHomeLauncher) "Default Home Active" else "Set as Default Launcher",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = onOpenDefaultLauncherSettings,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_switch_launcher_btn")
                            ) {
                                Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Switch / Restore Home",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                HmiSurface(elevated = false) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsToggleRow("24-Hour Digital Clock", settings.use24HourClock, onSet24HourClock)
                        HmiHairlineHorizontal()
                        SettingsToggleRow("Keep Screen Awake While Active", settings.keepScreenOn, onSetKeepScreenOn)
                        HmiHairlineHorizontal()

                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            if (maxWidth >= 520.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Speed Unit", style = MaterialTheme.typography.labelSmall, color = t.textSecondary)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            SpeedUnit.entries.forEach { unit ->
                                                FilterChip(
                                                    selected = settings.speedUnit == unit,
                                                    onClick = { onSetSpeedUnit(unit) },
                                                    label = { Text(unit.label) }
                                                )
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Temperature Unit", style = MaterialTheme.typography.labelSmall, color = t.textSecondary)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TempUnit.entries.forEach { unit ->
                                                FilterChip(
                                                    selected = settings.tempUnit == unit,
                                                    onClick = { onSetTempUnit(unit) },
                                                    label = { Text(unit.symbol) }
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Speed Unit", style = MaterialTheme.typography.labelSmall, color = t.textSecondary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        SpeedUnit.entries.forEach { unit ->
                                            FilterChip(
                                                selected = settings.speedUnit == unit,
                                                onClick = { onSetSpeedUnit(unit) },
                                                label = { Text(unit.label) }
                                            )
                                        }
                                    }
                                    Text("Temperature Unit", style = MaterialTheme.typography.labelSmall, color = t.textSecondary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TempUnit.entries.forEach { unit ->
                                            FilterChip(
                                                selected = settings.tempUnit == unit,
                                                onClick = { onSetTempUnit(unit) },
                                                label = { Text(unit.symbol) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            SettingsCategory.WIFI -> {
                WifiSettingsContent(
                    capabilities = capabilities,
                    onRefresh = onRefreshCapabilities,
                    onOpenWifiPanel = onOpenWifiPanel,
                    onOpenSystemWifiSettings = onOpenSystemWifiSettings,
                    onOpenHotspotSettings = onOpenHotspotSettings
                )
            }
            SettingsCategory.BLUETOOTH -> {
                BluetoothSettingsContent(
                    capabilities = capabilities,
                    media = media,
                    obdState = obdState,
                    onRefresh = onRefreshCapabilities,
                    onOpenBluetoothSettings = onOpenBluetoothSettings,
                    onConnectObdAdapter = onConnectObdAdapter,
                    onOpenObd2 = onOpenObd2,
                    onOpenMedia = onOpenMedia
                )
            }
            SettingsCategory.APPEARANCE -> {
                AppearanceSettingsContent(
                    settings = settings,
                    effectiveDisplayMode = effectiveDisplayMode,
                    onSelectAppearance = onSelectAppearanceMode,
                    onSelectTheme = onSelectVisualTheme,
                    onSelectAccentOverride = onSelectAccentOverride
                )
            }
            SettingsCategory.HOME_SCREEN -> {
                SettingsActionRow(
                    title = "Home App Widgets",
                    subtitle = "${settings.homeWidgets.size} widget${if (settings.homeWidgets.size == 1) "" else "s"} configured · Add, resize, or reorder on Home",
                    onClick = onOpenHomeWidgets,
                    modifier = Modifier.testTag("settings_home_widgets_row")
                )
                HmiHairlineHorizontal()
                SettingsActionRow(
                    title = "Instrument Display",
                    subtitle = "${settings.homeInstrumentStyle.displayName} · Home speedometer design",
                    onClick = onOpenInstrumentDisplay,
                    modifier = Modifier.testTag("settings_instrument_display_row")
                )
                HmiHairlineHorizontal()
                SettingsActionRow(
                    title = "Quick Access",
                    subtitle = "Customize the 4 shortcut icons on the Home screen",
                    onClick = onOpenQuickAccess,
                    modifier = Modifier.testTag("settings_quick_access_row")
                )
                HmiHairlineHorizontal()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Cockpit Layout Balance",
                        style = MaterialTheme.typography.titleMedium,
                        color = t.textPrimary
                    )
                    Text(
                        text = "Adjust column proportions on landscape headunit displays",
                        style = MaterialTheme.typography.bodyMedium,
                        color = t.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DashboardLayoutStyle.entries.forEach { layout ->
                            FilterChip(
                                selected = settings.layoutStyle == layout,
                                onClick = { onSelectLayoutStyle(layout) },
                                label = { Text(layout.displayName, maxLines = 1) }
                            )
                        }
                    }
                }
            }
            SettingsCategory.LOCATION_MAPS -> {
                LocationMapsSettingsContent(
                    telemetry = telemetry,
                    capabilities = capabilities,
                    onOpenGoogleMaps = onOpenGoogleMaps,
                    onPermissionRequested = onLocationPermissionRequested,
                    onPermissionsGranted = onLocationPermissionsGranted,
                    onOpenSystemLocationSettings = onOpenSystemLocationSettings,
                    onOpenDriveOsPermissions = onOpenAppPermissions,
                    onOpenGoogleMapsPermissions = onOpenGoogleMapsPermissions
                )
            }
            SettingsCategory.NAVIGATION -> {
                SettingsActionRow(
                    title = "Location & GPS Diagnostics",
                    subtitle = if (telemetry.hasPreciseLocation) "Precise GPS active · Navigation handoff ready" else "Check GPS permissions & Location Services",
                    onClick = onOpenLocationMaps
                )
                HmiHairlineHorizontal()
                SettingsActionRow(
                    title = "Navigation Applications",
                    subtitle = "Launch Google Maps or installed navigation apps with live coordinates",
                    onClick = onLaunchNavigationSettingsOrApp
                )
            }
            SettingsCategory.WEATHER -> {
                SettingsActionRow(
                    title = "Weather Source & City Selection",
                    subtitle = if (settings.weatherUseGps) "Automatic GPS location (Open-Meteo)" else "Manual city: ${settings.weatherManualCity}",
                    onClick = onOpenWeather
                )
            }
            SettingsCategory.GPS_DRIVING -> {
                SettingsActionRow(
                    title = "GPS Speedometer, Compass & Trip Logs",
                    subtitle = if (capabilities.hasLocationPermission) "Location permission active" else "Location permission needed",
                    onClick = onOpenDriving
                )
            }
            SettingsCategory.MEDIA -> {
                SettingsActionRow(
                    title = "Media Session Bridge",
                    subtitle = if (capabilities.isMediaListenerEnabled) "Notification listener active" else "Notification listener optional",
                    onClick = onOpenMedia
                )
                HmiHairlineHorizontal()
                SettingsActionRow(
                    title = "Android Notification Access",
                    subtitle = "Configure system permission for external media artwork and metadata",
                    onClick = onOpenMediaAccessSettings
                )
            }
            SettingsCategory.OBD2 -> {
                SettingsActionRow(
                    title = "ELM327 Bluetooth Adapter & Trouble Codes",
                    subtitle = if (capabilities.hasBluetoothHardware) "Bluetooth Classic SPP Diagnostics" else "Bluetooth hardware unavailable",
                    onClick = onOpenObd2
                )
            }
            SettingsCategory.VEHICLE -> {
                SettingsActionRow(
                    title = "Vehicle Profiles, Fuel & Service Reminders",
                    subtitle = "Manage vehicles, maintenance logs, and JSON backups",
                    onClick = onOpenVehicle
                )
            }
            SettingsCategory.PRIVACY -> {
                Text(
                    text = "All trip logs, vehicle records, maintenance history, and settings are stored strictly locally via Room and DataStore. DriveOS has zero ads, zero tracking, and no account sign-in requirement.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = t.textSecondary
                )
                HmiHairlineHorizontal()
                SettingsActionRow(
                    title = "Android Application Permissions",
                    subtitle = "Inspect or revoke location and Bluetooth permissions in Android Settings",
                    onClick = onOpenAppPermissions
                )
            }
            SettingsCategory.ABOUT -> {
                Text(
                    text = "DriveOS ${capabilities.appVersionName} · Free Automotive HMI",
                    style = MaterialTheme.typography.titleMedium,
                    color = t.textPrimary
                )
                Text(
                    text = "All themes, instrument clusters, and features are unlocked at zero cost with no subscriptions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = t.textSecondary
                )
                HmiHairlineHorizontal()
                SettingsActionRow(
                    title = "Headunit Information & Hardware Diagnostics",
                    subtitle = "${capabilities.manufacturer} ${capabilities.model} · Android ${capabilities.androidVersion}",
                    onClick = onOpenDiagnostics
                )
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val t = LocalDriveOsColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = t.textPrimary, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
            .minimumInteractiveComponentSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = t.textMuted)
    }
}
