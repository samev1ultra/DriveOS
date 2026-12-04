package com.samev1ultra.driveos.core.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.samev1ultra.driveos.core.theme.AmbientColor
import com.samev1ultra.driveos.core.theme.AppearanceMode
import com.samev1ultra.driveos.core.theme.ClockStyle
import com.samev1ultra.driveos.core.theme.DashboardLayoutStyle
import com.samev1ultra.driveos.core.theme.DashboardWallpaper
import com.samev1ultra.driveos.core.theme.DriveOsVisualTheme
import com.samev1ultra.driveos.core.theme.GaugeStyle
import com.samev1ultra.driveos.core.theme.HomeInstrumentStyle
import com.samev1ultra.driveos.core.widgets.HomeWidgetPlacement
import com.samev1ultra.driveos.core.widgets.HomeWidgetStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "driveos_settings")

enum class SpeedUnit(val label: String) {
    KMH("KM/H"),
    MPH("MPH")
}

enum class TempUnit(val symbol: String) {
    CELSIUS("°C"),
    FAHRENHEIT("°F")
}

data class DriveOsSettings(
    val onboardingCompleted: Boolean = false,
    val use24HourClock: Boolean = true,
    val speedUnit: SpeedUnit = SpeedUnit.KMH,
    val tempUnit: TempUnit = TempUnit.CELSIUS,
    val visualTheme: DriveOsVisualTheme = DriveOsVisualTheme.CLASSIC,
    val accentOverride: AmbientColor? = null,
    val appearanceMode: AppearanceMode = AppearanceMode.DARK,
    val wallpaper: DashboardWallpaper = DashboardWallpaper.MBUX_COCKPIT,
    val clockStyle: ClockStyle = ClockStyle.DIGITAL_LUXURY,
    val gaugeStyle: GaugeStyle = GaugeStyle.LUXURY,
    val homeInstrumentStyle: HomeInstrumentStyle = HomeInstrumentStyle.CLASSIC_CIRCULAR,
    val layoutStyle: DashboardLayoutStyle = DashboardLayoutStyle.WIDESCREEN_COCKPIT,
    val showNavWidget: Boolean = true,
    val showMediaWidget: Boolean = true,
    val showWeatherWidget: Boolean = true,
    val showSpeedWidget: Boolean = true,
    val showCompassWidget: Boolean = true,
    val showTripWidget: Boolean = true,
    val showShortcutsWidget: Boolean = true,
    val weatherUseGps: Boolean = true,
    val weatherManualCity: String = "Stuttgart",
    val weatherManualLat: Double = 48.7758,
    val weatherManualLon: Double = 9.1829,
    val pinnedShortcutPackages: List<String> = emptyList(),
    val quickAccessSlots: List<String> = QuickAccessLogic.DEFAULT_SLOTS,
    val favoriteAppPackages: Set<String> = emptySet(),
    val recentAppPackages: List<String> = emptyList(),
    val activeVehicleId: Long = 1L,
    val keepScreenOn: Boolean = true,
    val premiumUnlocked: Boolean = false,
    val lastObdDeviceAddress: String = "",
    val lastObdDeviceName: String = "",
    val locationPermissionRequested: Boolean = false,
    val overrideCurrentLauncher: Boolean = false,
    val homeWidgets: List<HomeWidgetPlacement> = emptyList(),
    val cockpitConfig: CockpitConfig = CockpitConfig()
) {
    val effectiveAccent: AmbientColor
        get() = accentOverride ?: visualTheme.defaultAccent
}

class DriveOsPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val USE_24H_CLOCK = booleanPreferencesKey("use_24h_clock")
        val SPEED_UNIT = stringPreferencesKey("speed_unit")
        val TEMP_UNIT = stringPreferencesKey("temp_unit")
        val VISUAL_THEME = stringPreferencesKey("visual_theme")
        val AMBIENT_COLOR = stringPreferencesKey("ambient_color")
        val APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
        val WALLPAPER = stringPreferencesKey("wallpaper")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val GAUGE_STYLE = stringPreferencesKey("gauge_style")
        val HOME_INSTRUMENT_STYLE = stringPreferencesKey("home_instrument_style")
        val LAYOUT_STYLE = stringPreferencesKey("layout_style")
        val SHOW_NAV_WIDGET = booleanPreferencesKey("show_nav_widget")
        val SHOW_MEDIA_WIDGET = booleanPreferencesKey("show_media_widget")
        val SHOW_WEATHER_WIDGET = booleanPreferencesKey("show_weather_widget")
        val SHOW_SPEED_WIDGET = booleanPreferencesKey("show_speed_widget")
        val SHOW_COMPASS_WIDGET = booleanPreferencesKey("show_compass_widget")
        val SHOW_TRIP_WIDGET = booleanPreferencesKey("show_trip_widget")
        val SHOW_SHORTCUTS_WIDGET = booleanPreferencesKey("show_shortcuts_widget")
        val WEATHER_USE_GPS = booleanPreferencesKey("weather_use_gps")
        val WEATHER_MANUAL_CITY = stringPreferencesKey("weather_manual_city")
        val WEATHER_MANUAL_LAT = stringPreferencesKey("weather_manual_lat")
        val WEATHER_MANUAL_LON = stringPreferencesKey("weather_manual_lon")
        val PINNED_SHORTCUTS = stringPreferencesKey("pinned_shortcuts")
        val QUICK_ACCESS_SLOTS = stringPreferencesKey("quick_access_slots")
        val FAVORITE_APPS = stringPreferencesKey("favorite_apps")
        val RECENT_APPS = stringPreferencesKey("recent_apps")
        val ACTIVE_VEHICLE_ID = longPreferencesKey("active_vehicle_id")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val LAST_OBD_ADDRESS = stringPreferencesKey("last_obd_address")
        val LAST_OBD_NAME = stringPreferencesKey("last_obd_name")
        val LOCATION_PERM_REQUESTED = booleanPreferencesKey("location_perm_requested")
        val OVERRIDE_CURRENT_LAUNCHER = booleanPreferencesKey("override_current_launcher")
        val HOME_WIDGETS = stringPreferencesKey("home_widgets")
        val COCKPIT_ENABLED_CLUSTERS = stringPreferencesKey("cockpit_enabled_clusters")
        val COCKPIT_AUX_SLOTS = stringPreferencesKey("cockpit_aux_slots")
        val COCKPIT_SHOW_RPM = booleanPreferencesKey("cockpit_show_rpm")
        val COCKPIT_SHOW_TEMP = booleanPreferencesKey("cockpit_show_temp")
        val COCKPIT_SHOW_TRIP = booleanPreferencesKey("cockpit_show_trip")
        val COCKPIT_SHOW_COMPASS = booleanPreferencesKey("cockpit_show_compass")
        val COCKPIT_SHOW_GNSS = booleanPreferencesKey("cockpit_show_gnss")
        val COCKPIT_SHOW_CLOCK = booleanPreferencesKey("cockpit_show_clock")
        val COCKPIT_SWAP_DIALS = booleanPreferencesKey("cockpit_swap_dials")
        val COCKPIT_HIGH_SPEED_SCALE = booleanPreferencesKey("cockpit_high_speed_scale")
        val COCKPIT_SPORT_REDLINE_RPM = intPreferencesKey("cockpit_sport_redline_rpm")
        val COCKPIT_MINIMAL_SCALE_BAR = booleanPreferencesKey("cockpit_minimal_scale_bar")
        val COCKPIT_MINIMAL_EXTRA = booleanPreferencesKey("cockpit_minimal_extra")
        val COCKPIT_LUXURY_CENTER_MODE = stringPreferencesKey("cockpit_luxury_center_mode")
        val COCKPIT_EXEC_GNSS = booleanPreferencesKey("cockpit_exec_gnss")
        val COCKPIT_EXEC_ECU = booleanPreferencesKey("cockpit_exec_ecu")
        val SCHEMA_VER = intPreferencesKey("schema_ver")
    }

    val settingsFlow: Flow<DriveOsSettings> = context.dataStore.data.map { prefs ->
        DriveOsSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            use24HourClock = prefs[Keys.USE_24H_CLOCK] ?: true,
            speedUnit = enumOrDefault(prefs[Keys.SPEED_UNIT], SpeedUnit.KMH),
            tempUnit = enumOrDefault(prefs[Keys.TEMP_UNIT], TempUnit.CELSIUS),
            visualTheme = DriveOsVisualTheme.fromStored(prefs[Keys.VISUAL_THEME], DriveOsVisualTheme.CLASSIC),
            accentOverride = AmbientColor.fromStoredOverride(prefs[Keys.AMBIENT_COLOR]),
            appearanceMode = AppearanceMode.fromStored(prefs[Keys.APPEARANCE_MODE], AppearanceMode.DARK),
            wallpaper = enumOrDefault(prefs[Keys.WALLPAPER], DashboardWallpaper.MBUX_COCKPIT),
            clockStyle = enumOrDefault(prefs[Keys.CLOCK_STYLE], ClockStyle.DIGITAL_LUXURY),
            gaugeStyle = enumOrDefault(prefs[Keys.GAUGE_STYLE], GaugeStyle.LUXURY),
            homeInstrumentStyle = enumOrDefault(
                prefs[Keys.HOME_INSTRUMENT_STYLE],
                HomeInstrumentStyle.CLASSIC_CIRCULAR
            ),
            layoutStyle = enumOrDefault(prefs[Keys.LAYOUT_STYLE], DashboardLayoutStyle.WIDESCREEN_COCKPIT),
            showNavWidget = prefs[Keys.SHOW_NAV_WIDGET] ?: true,
            showMediaWidget = prefs[Keys.SHOW_MEDIA_WIDGET] ?: true,
            showWeatherWidget = prefs[Keys.SHOW_WEATHER_WIDGET] ?: true,
            showSpeedWidget = prefs[Keys.SHOW_SPEED_WIDGET] ?: true,
            showCompassWidget = prefs[Keys.SHOW_COMPASS_WIDGET] ?: true,
            showTripWidget = prefs[Keys.SHOW_TRIP_WIDGET] ?: true,
            showShortcutsWidget = prefs[Keys.SHOW_SHORTCUTS_WIDGET] ?: true,
            weatherUseGps = prefs[Keys.WEATHER_USE_GPS] ?: true,
            weatherManualCity = prefs[Keys.WEATHER_MANUAL_CITY] ?: "Stuttgart",
            weatherManualLat = prefs[Keys.WEATHER_MANUAL_LAT]?.toDoubleOrNull() ?: 48.7758,
            weatherManualLon = prefs[Keys.WEATHER_MANUAL_LON]?.toDoubleOrNull() ?: 9.1829,
            pinnedShortcutPackages = prefs[Keys.PINNED_SHORTCUTS]?.split(",")?.filter { it.isNotBlank() } ?: emptyList(),
            quickAccessSlots = QuickAccessLogic.parseSlots(prefs[Keys.QUICK_ACCESS_SLOTS]),
            favoriteAppPackages = prefs[Keys.FAVORITE_APPS]?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet(),
            recentAppPackages = prefs[Keys.RECENT_APPS]?.split(",")?.filter { it.isNotBlank() } ?: emptyList(),
            activeVehicleId = prefs[Keys.ACTIVE_VEHICLE_ID] ?: 1L,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            lastObdDeviceAddress = prefs[Keys.LAST_OBD_ADDRESS] ?: "",
            lastObdDeviceName = prefs[Keys.LAST_OBD_NAME] ?: "",
            locationPermissionRequested = prefs[Keys.LOCATION_PERM_REQUESTED] ?: false,
            overrideCurrentLauncher = prefs[Keys.OVERRIDE_CURRENT_LAUNCHER] ?: false,
            homeWidgets = HomeWidgetStorage.parsePlacements(prefs[Keys.HOME_WIDGETS]),
            cockpitConfig = CockpitConfig(
                enabledClusters = CockpitConfigLogic.parseEnabledClusters(prefs[Keys.COCKPIT_ENABLED_CLUSTERS]),
                auxiliarySlots = CockpitConfigLogic.parseAuxiliarySlots(prefs[Keys.COCKPIT_AUX_SLOTS]),
                showRpmGauge = prefs[Keys.COCKPIT_SHOW_RPM] ?: true,
                showTempGauge = prefs[Keys.COCKPIT_SHOW_TEMP] ?: true,
                showTripBar = prefs[Keys.COCKPIT_SHOW_TRIP] ?: true,
                showCompass = prefs[Keys.COCKPIT_SHOW_COMPASS] ?: true,
                showGnssStatus = prefs[Keys.COCKPIT_SHOW_GNSS] ?: true,
                showClock = prefs[Keys.COCKPIT_SHOW_CLOCK] ?: true,
                swapPrimaryDials = prefs[Keys.COCKPIT_SWAP_DIALS] ?: false,
                highSpeedScale = prefs[Keys.COCKPIT_HIGH_SPEED_SCALE] ?: false,
                sportRedlineRpm = (prefs[Keys.COCKPIT_SPORT_REDLINE_RPM] ?: 6500).coerceIn(5500, 7500),
                minimalShowScaleBar = prefs[Keys.COCKPIT_MINIMAL_SCALE_BAR] ?: true,
                minimalShowExtraTelemetry = prefs[Keys.COCKPIT_MINIMAL_EXTRA] ?: true,
                luxuryCenterMode = enumOrDefault(prefs[Keys.COCKPIT_LUXURY_CENTER_MODE], LuxuryCenterMode.AUTO_BRIDGE),
                execShowGnssMatrix = prefs[Keys.COCKPIT_EXEC_GNSS] ?: true,
                execShowEcuMatrix = prefs[Keys.COCKPIT_EXEC_ECU] ?: true
            )
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun set24HourClock(use24h: Boolean) {
        context.dataStore.edit { it[Keys.USE_24H_CLOCK] = use24h }
    }

    suspend fun setSpeedUnit(unit: SpeedUnit) {
        context.dataStore.edit { it[Keys.SPEED_UNIT] = unit.name }
    }

    suspend fun setTempUnit(unit: TempUnit) {
        context.dataStore.edit { it[Keys.TEMP_UNIT] = unit.name }
    }

    suspend fun setVisualTheme(theme: DriveOsVisualTheme) {
        context.dataStore.edit { it[Keys.VISUAL_THEME] = theme.name }
    }

    suspend fun setAccentOverride(color: AmbientColor?) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AMBIENT_COLOR] = color?.name ?: AmbientColor.PRESET_DEFAULT_TOKEN
        }
    }

    suspend fun setAppearanceMode(mode: AppearanceMode) {
        context.dataStore.edit { it[Keys.APPEARANCE_MODE] = mode.name }
    }

    suspend fun setWallpaper(wallpaper: DashboardWallpaper) {
        context.dataStore.edit { it[Keys.WALLPAPER] = wallpaper.name }
    }

    suspend fun setClockStyle(style: ClockStyle) {
        context.dataStore.edit { it[Keys.CLOCK_STYLE] = style.name }
    }

    suspend fun setGaugeStyle(style: GaugeStyle) {
        context.dataStore.edit { it[Keys.GAUGE_STYLE] = style.name }
    }

    suspend fun setHomeInstrumentStyle(style: HomeInstrumentStyle) {
        context.dataStore.edit { it[Keys.HOME_INSTRUMENT_STYLE] = style.name }
    }

    suspend fun setLayoutStyle(style: DashboardLayoutStyle) {
        context.dataStore.edit { it[Keys.LAYOUT_STYLE] = style.name }
    }

    suspend fun setWidgetVisibility(
        nav: Boolean? = null,
        media: Boolean? = null,
        weather: Boolean? = null,
        speed: Boolean? = null,
        compass: Boolean? = null,
        trip: Boolean? = null,
        shortcuts: Boolean? = null
    ) {
        context.dataStore.edit { prefs ->
            nav?.let { prefs[Keys.SHOW_NAV_WIDGET] = it }
            media?.let { prefs[Keys.SHOW_MEDIA_WIDGET] = it }
            weather?.let { prefs[Keys.SHOW_WEATHER_WIDGET] = it }
            speed?.let { prefs[Keys.SHOW_SPEED_WIDGET] = it }
            compass?.let { prefs[Keys.SHOW_COMPASS_WIDGET] = it }
            trip?.let { prefs[Keys.SHOW_TRIP_WIDGET] = it }
            shortcuts?.let { prefs[Keys.SHOW_SHORTCUTS_WIDGET] = it }
        }
    }

    suspend fun setWeatherLocation(useGps: Boolean, city: String, lat: Double, lon: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WEATHER_USE_GPS] = useGps
            prefs[Keys.WEATHER_MANUAL_CITY] = city
            prefs[Keys.WEATHER_MANUAL_LAT] = lat.toString()
            prefs[Keys.WEATHER_MANUAL_LON] = lon.toString()
        }
    }

    suspend fun toggleFavoriteApp(packageName: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_APPS]?.split(",")?.filter { it.isNotBlank() }?.toMutableSet() ?: mutableSetOf()
            if (current.contains(packageName)) current.remove(packageName) else current.add(packageName)
            prefs[Keys.FAVORITE_APPS] = current.joinToString(",")
        }
    }

    suspend fun togglePinnedShortcut(packageName: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_SHORTCUTS]?.split(",")?.filter { it.isNotBlank() }?.toMutableList() ?: mutableListOf()
            if (current.contains(packageName)) {
                current.remove(packageName)
            } else {
                if (current.size >= 8) current.removeAt(current.lastIndex)
                current.add(packageName)
            }
            prefs[Keys.PINNED_SHORTCUTS] = current.joinToString(",")
        }
    }

    suspend fun movePinnedShortcut(packageName: String, moveLeft: Boolean) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_SHORTCUTS]?.split(",")?.filter { it.isNotBlank() }?.toMutableList() ?: return@edit
            val idx = current.indexOf(packageName)
            if (idx == -1) return@edit
            val targetIdx = if (moveLeft) idx - 1 else idx + 1
            if (targetIdx in current.indices) {
                current.removeAt(idx)
                current.add(targetIdx, packageName)
                prefs[Keys.PINNED_SHORTCUTS] = current.joinToString(",")
            }
        }
    }

    suspend fun assignQuickAccessSlot(slotIndex: Int, targetId: String) {
        context.dataStore.edit { prefs ->
            val current = QuickAccessLogic.parseSlots(prefs[Keys.QUICK_ACCESS_SLOTS])
            val updated = QuickAccessLogic.assignSlot(current, slotIndex, targetId)
            prefs[Keys.QUICK_ACCESS_SLOTS] = QuickAccessLogic.serializeSlots(updated)
        }
    }

    suspend fun removeQuickAccessSlot(slotIndex: Int) {
        context.dataStore.edit { prefs ->
            val current = QuickAccessLogic.parseSlots(prefs[Keys.QUICK_ACCESS_SLOTS])
            val updated = QuickAccessLogic.removeSlot(current, slotIndex)
            prefs[Keys.QUICK_ACCESS_SLOTS] = QuickAccessLogic.serializeSlots(updated)
        }
    }

    suspend fun resetQuickAccessDefaults() {
        context.dataStore.edit { prefs ->
            prefs[Keys.QUICK_ACCESS_SLOTS] = QuickAccessLogic.serializeSlots(QuickAccessLogic.resetDefaults())
        }
    }

    suspend fun recordRecentApp(packageName: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_APPS]?.split(",")?.filter { it.isNotBlank() }?.toMutableList() ?: mutableListOf()
            current.remove(packageName)
            current.add(0, packageName)
            prefs[Keys.RECENT_APPS] = current.take(10).joinToString(",")
        }
    }

    suspend fun setActiveVehicleId(id: Long) {
        context.dataStore.edit { it[Keys.ACTIVE_VEHICLE_ID] = id }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setLastObdDevice(name: String, address: String) {
        context.dataStore.edit {
            it[Keys.LAST_OBD_NAME] = name
            it[Keys.LAST_OBD_ADDRESS] = address
        }
    }

    suspend fun markLocationPermissionRequested() {
        context.dataStore.edit { it[Keys.LOCATION_PERM_REQUESTED] = true }
    }

    suspend fun setOverrideCurrentLauncher(enabled: Boolean) {
        context.dataStore.edit { it[Keys.OVERRIDE_CURRENT_LAUNCHER] = enabled }
    }

    suspend fun saveHomeWidgets(placements: List<HomeWidgetPlacement>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HOME_WIDGETS] = HomeWidgetStorage.serializePlacements(placements)
        }
    }

    suspend fun addHomeWidget(placement: HomeWidgetPlacement) {
        context.dataStore.edit { prefs ->
            val current = HomeWidgetStorage.parsePlacements(prefs[Keys.HOME_WIDGETS])
            val updated = HomeWidgetStorage.addOrUpdatePlacement(current, placement)
            prefs[Keys.HOME_WIDGETS] = HomeWidgetStorage.serializePlacements(updated)
        }
    }

    suspend fun removeHomeWidget(appWidgetId: Int) {
        context.dataStore.edit { prefs ->
            val current = HomeWidgetStorage.parsePlacements(prefs[Keys.HOME_WIDGETS])
            val updated = HomeWidgetStorage.removePlacement(current, appWidgetId)
            prefs[Keys.HOME_WIDGETS] = HomeWidgetStorage.serializePlacements(updated)
        }
    }

    suspend fun moveHomeWidget(appWidgetId: Int, delta: Int) {
        context.dataStore.edit { prefs ->
            val current = HomeWidgetStorage.parsePlacements(prefs[Keys.HOME_WIDGETS])
            val updated = HomeWidgetStorage.movePlacement(current, appWidgetId, delta)
            prefs[Keys.HOME_WIDGETS] = HomeWidgetStorage.serializePlacements(updated)
        }
    }

    suspend fun reorderHomeWidget(appWidgetId: Int, targetIndex: Int) {
        context.dataStore.edit { prefs ->
            val current = HomeWidgetStorage.parsePlacements(prefs[Keys.HOME_WIDGETS])
            val updated = HomeWidgetStorage.movePlacementToIndex(current, appWidgetId, targetIndex)
            prefs[Keys.HOME_WIDGETS] = HomeWidgetStorage.serializePlacements(updated)
        }
    }

    suspend fun resizeHomeWidget(appWidgetId: Int, colSpan: Int, rowSpan: Int) {
        context.dataStore.edit { prefs ->
            val current = HomeWidgetStorage.parsePlacements(prefs[Keys.HOME_WIDGETS])
            val updated = HomeWidgetStorage.resizePlacement(current, appWidgetId, colSpan, rowSpan)
            prefs[Keys.HOME_WIDGETS] = HomeWidgetStorage.serializePlacements(updated)
        }
    }

    suspend fun saveCockpitConfig(config: CockpitConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.COCKPIT_ENABLED_CLUSTERS] = CockpitConfigLogic.serializeEnabledClusters(config.enabledClusters)
            prefs[Keys.COCKPIT_AUX_SLOTS] = CockpitConfigLogic.serializeAuxiliarySlots(config.auxiliarySlots)
            prefs[Keys.COCKPIT_SHOW_RPM] = config.showRpmGauge
            prefs[Keys.COCKPIT_SHOW_TEMP] = config.showTempGauge
            prefs[Keys.COCKPIT_SHOW_TRIP] = config.showTripBar
            prefs[Keys.COCKPIT_SHOW_COMPASS] = config.showCompass
            prefs[Keys.COCKPIT_SHOW_GNSS] = config.showGnssStatus
            prefs[Keys.COCKPIT_SHOW_CLOCK] = config.showClock
            prefs[Keys.COCKPIT_SWAP_DIALS] = config.swapPrimaryDials
            prefs[Keys.COCKPIT_HIGH_SPEED_SCALE] = config.highSpeedScale
            prefs[Keys.COCKPIT_SPORT_REDLINE_RPM] = config.sportRedlineRpm
            prefs[Keys.COCKPIT_MINIMAL_SCALE_BAR] = config.minimalShowScaleBar
            prefs[Keys.COCKPIT_MINIMAL_EXTRA] = config.minimalShowExtraTelemetry
            prefs[Keys.COCKPIT_LUXURY_CENTER_MODE] = config.luxuryCenterMode.name
            prefs[Keys.COCKPIT_EXEC_GNSS] = config.execShowGnssMatrix
            prefs[Keys.COCKPIT_EXEC_ECU] = config.execShowEcuMatrix
        }
    }

    suspend fun resetCockpitConfig() {
        context.dataStore.edit { prefs ->
            prefs[Keys.GAUGE_STYLE] = GaugeStyle.LUXURY.name
        }
        saveCockpitConfig(CockpitConfig())
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
