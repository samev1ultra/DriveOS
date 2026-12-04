package com.samev1ultra.driveos.ui

import android.appwidget.AppWidgetProviderInfo
import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.samev1ultra.driveos.DriveOsContainer
import com.samev1ultra.driveos.core.database.TripRecordEntity
import com.samev1ultra.driveos.core.device.DeviceCapabilitiesSnapshot
import com.samev1ultra.driveos.core.settings.CockpitConfig
import com.samev1ultra.driveos.core.settings.CockpitConfigLogic
import com.samev1ultra.driveos.core.settings.CockpitGaugeMetric
import com.samev1ultra.driveos.core.settings.DriveOsSettings
import com.samev1ultra.driveos.core.settings.SpeedUnit
import com.samev1ultra.driveos.core.settings.TempUnit
import com.samev1ultra.driveos.core.theme.AmbientColor
import com.samev1ultra.driveos.core.theme.AppearanceMode
import com.samev1ultra.driveos.core.theme.ClockStyle
import com.samev1ultra.driveos.core.theme.DashboardLayoutStyle
import com.samev1ultra.driveos.core.theme.DashboardWallpaper
import com.samev1ultra.driveos.core.theme.DriveOsVisualTheme
import com.samev1ultra.driveos.core.theme.GaugeStyle
import com.samev1ultra.driveos.core.theme.HomeInstrumentStyle
import com.samev1ultra.driveos.core.widgets.AvailableWidgetAppGroup
import com.samev1ultra.driveos.core.widgets.DriveOsAppWidgetController
import com.samev1ultra.driveos.core.widgets.HomeWidgetPlacement
import com.samev1ultra.driveos.core.widgets.HomeWidgetStorage
import com.samev1ultra.driveos.data.remote.GeocodingResultDto
import com.samev1ultra.driveos.data.repository.InstalledApp
import com.samev1ultra.driveos.data.repository.WeatherState
import com.samev1ultra.driveos.data.repository.toState
import com.samev1ultra.driveos.features.gps.DrivingTelemetryState
import com.samev1ultra.driveos.features.media.ActiveMediaState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ClockSnapshot(
    val timeText: String = "00:00",
    val amPmText: String = "",
    val dateText: String = "",
    val isNightHour: Boolean = true
)

class DriveOsMainViewModel(
    private val context: Context,
    private val container: DriveOsContainer
) : ViewModel() {

    val settings: StateFlow<DriveOsSettings> = container.preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DriveOsSettings())

    val telemetry: StateFlow<DrivingTelemetryState> = container.drivingTracker.state
    val mediaState: StateFlow<ActiveMediaState> = container.mediaBridge.mediaState

    val tripHistory: StateFlow<List<TripRecordEntity>> = container.tripRepository.trips
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _clock = MutableStateFlow(ClockSnapshot())
    val clock: StateFlow<ClockSnapshot> = _clock.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val installedApps: StateFlow<List<InstalledApp>> = _installedApps.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(true)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    private val _weatherLoading = MutableStateFlow(false)
    val weatherLoading: StateFlow<Boolean> = _weatherLoading.asStateFlow()

    private val _weatherError = MutableStateFlow<String?>(null)
    val weatherError: StateFlow<String?> = _weatherError.asStateFlow()

    private val _citySearchResults = MutableStateFlow<List<GeocodingResultDto>>(emptyList())
    val citySearchResults: StateFlow<List<GeocodingResultDto>> = _citySearchResults.asStateFlow()

    private val _capabilities = MutableStateFlow(container.capabilityDetector.inspect())
    val capabilities: StateFlow<DeviceCapabilitiesSnapshot> = _capabilities.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    val appWidgetController: DriveOsAppWidgetController
        get() = container.appWidgetController

    private val _availableWidgetGroups = MutableStateFlow<List<AvailableWidgetAppGroup>>(emptyList())
    val availableWidgetGroups: StateFlow<List<AvailableWidgetAppGroup>> = _availableWidgetGroups.asStateFlow()

    private val _verifiedProvidersByComponent = MutableStateFlow<Map<String, AppWidgetProviderInfo>>(emptyMap())

    private val _loadingWidgets = MutableStateFlow(false)
    val loadingWidgets: StateFlow<Boolean> = _loadingWidgets.asStateFlow()

    private val _widgetCatalogLoaded = MutableStateFlow(false)
    val widgetCatalogLoaded: StateFlow<Boolean> = _widgetCatalogLoaded.asStateFlow()

    private val widgetRefreshMutex = Mutex()

    val resolvedWidgetInfos: StateFlow<Map<Int, AppWidgetProviderInfo>> = combine(
        settings.map { it.homeWidgets }.distinctUntilChanged(),
        _availableWidgetGroups,
        _verifiedProvidersByComponent,
        _widgetCatalogLoaded
    ) { placements, groups, verifiedProviders, loaded ->
        if (placements.isEmpty()) {
            emptyMap()
        } else if (!loaded && verifiedProviders.isEmpty()) {
            emptyMap()
        } else {
            val providersByComponent = HashMap<String, AppWidgetProviderInfo>().apply {
                putAll(verifiedProviders)
                putAll(buildProviderComponentMap(groups))
            }
            val hostedIds = container.appWidgetController.getHostedAppWidgetIds()
            buildMap {
                for (placement in placements) {
                    val info = container.appWidgetController.resolveBoundWidgetInfo(
                        placement = placement,
                        providersByComponent = providersByComponent,
                        hostedIds = hostedIds
                    )
                    if (info != null) {
                        put(placement.appWidgetId, info)
                    }
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val weatherState: StateFlow<WeatherState> = container.weatherRepository.cachedWeather
        .map { cached -> cached?.toState(isCached = true) ?: WeatherState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WeatherState())

    val navigationApps: StateFlow<List<InstalledApp>> = _installedApps
        .map { list -> list.filter { it.isNavigationApp } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pinnedApps: StateFlow<List<InstalledApp>> = combine(_installedApps, settings) { apps, s ->
        val appMap = apps.associateBy { it.packageName }
        val pinned = s.pinnedShortcutPackages.mapNotNull { appMap[it] }
        if (pinned.isNotEmpty()) pinned else apps.take(4)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val packageChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            refreshInstalledApps()
            refreshCapabilities()
        }
    }
    private var packageReceiverRegistered = false

    private val connectivityStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            _capabilities.value = container.capabilityDetector.inspect()
        }
    }
    private var connectivityReceiverRegistered = false

    init {
        startClockTicker()
        registerPackageMonitor()
        observeAppWidgetEvents()
        refreshInstalledApps()
        refreshInstalledWidgets()
        refreshWeather()
    }

    private fun observeAppWidgetEvents() {
        viewModelScope.launch {
            container.appWidgetController.providersChangedTick.collect {
                refreshInstalledWidgets()
            }
        }
        viewModelScope.launch {
            container.appWidgetController.configureResult.collect { success ->
                val pending = container.appWidgetController.consumePendingConfigure() ?: return@collect
                if (success) {
                    if (!pending.isReconfigure) {
                        var addedSuccessfully = false
                        widgetRefreshMutex.withLock {
                            if (container.appWidgetController.isWidgetBoundToProvider(pending.appWidgetId, pending.info)) {
                                val component = pending.info.provider
                                cacheVerifiedProvider(pending.info)
                                container.appWidgetController.cacheBoundWidgetInfo(pending.appWidgetId, pending.info)
                                container.preferences.addHomeWidget(
                                    HomeWidgetPlacement(
                                        appWidgetId = pending.appWidgetId,
                                        providerPackage = component.packageName,
                                        providerClass = component.className,
                                        colSpan = pending.requestedColSpan,
                                        rowSpan = pending.requestedRowSpan
                                    )
                                )
                                container.appWidgetController.markTransactionCompleted(pending.appWidgetId)
                                addedSuccessfully = true
                            } else {
                                container.appWidgetController.deleteAppWidgetId(pending.appWidgetId)
                            }
                        }
                        if (addedSuccessfully) {
                            _toastMessage.emit("Widget added to Home")
                        } else {
                            _toastMessage.emit("Widget binding could not be verified.")
                        }
                    } else {
                        _toastMessage.emit("Widget updated")
                    }
                } else {
                    if (!pending.isReconfigure) {
                        container.appWidgetController.deleteAppWidgetId(pending.appWidgetId)
                    }
                }
            }
        }
    }

    private fun registerPackageMonitor() {
        if (packageReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(packageChangeReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                context.registerReceiver(packageChangeReceiver, filter)
            }
            packageReceiverRegistered = true
        }
    }

    private fun registerConnectivityMonitor() {
        if (connectivityReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            @Suppress("DEPRECATION")
            addAction(ConnectivityManager.CONNECTIVITY_ACTION)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(connectivityStateReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                context.registerReceiver(connectivityStateReceiver, filter)
            }
            connectivityReceiverRegistered = true
        }
    }

    private fun unregisterConnectivityMonitor() {
        if (connectivityReceiverRegistered) {
            runCatching { context.unregisterReceiver(connectivityStateReceiver) }
            connectivityReceiverRegistered = false
        }
    }

    override fun onCleared() {
        super.onCleared()
        if (packageReceiverRegistered) {
            runCatching { context.unregisterReceiver(packageChangeReceiver) }
            packageReceiverRegistered = false
        }
        unregisterConnectivityMonitor()
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (true) {
                val use24h = settings.value.use24HourClock
                val now = Date()
                val timeFmt = SimpleDateFormat(if (use24h) "HH:mm" else "h:mm", Locale.getDefault())
                val amPmFmt = SimpleDateFormat("a", Locale.getDefault())
                val dateFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
                val hourFmt = SimpleDateFormat("H", Locale.US)
                val hour = hourFmt.format(now).toIntOrNull() ?: 12
                _clock.value = ClockSnapshot(
                    timeText = timeFmt.format(now),
                    amPmText = if (use24h) "" else amPmFmt.format(now),
                    dateText = dateFmt.format(now),
                    isNightHour = hour < 6 || hour >= 19
                )
                delay(1000L)
            }
        }
    }

    fun onForegroundResumed() {
        _capabilities.value = container.capabilityDetector.inspect()
        registerConnectivityMonitor()
        container.drivingTracker.startTracking()
        container.mediaBridge.startObserving()
        refreshInstalledApps()
        refreshInstalledWidgets()
    }

    fun onBackgroundPaused() {
        unregisterConnectivityMonitor()
        container.drivingTracker.stopTracking()
        container.mediaBridge.stopObserving()
    }

    fun refreshCapabilities() {
        _capabilities.value = container.capabilityDetector.inspect()
        container.drivingTracker.refreshHardwareStatus()
        container.mediaBridge.refreshSessions()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            _installedApps.value = container.appRepository.loadLaunchableApps()
            _isLoadingApps.value = false
        }
    }

    fun launchApp(packageName: String) {
        viewModelScope.launch {
            container.appRepository.launchApp(packageName)
                .onSuccess { container.preferences.recordRecentApp(packageName) }
                .onFailure {
                    _toastMessage.emit(it.message ?: "Unable to launch application")
                    refreshInstalledApps()
                }
        }
    }

    fun launchQuickNavigation(query: String? = null) {
        viewModelScope.launch {
            val telem = telemetry.value
            val zoom = 16.0f
            val cap = container.capabilityDetector.inspect()
            _capabilities.value = cap

            if (cap.isGoogleMapsInstalled) {
                container.appRepository.launchGoogleMaps(
                    query = query,
                    latitude = telem.latitude,
                    longitude = telem.longitude,
                    zoomLevel = zoom
                ).onFailure {
                    _toastMessage.emit(it.message ?: "Unable to open Google Maps")
                }
            } else if (!query.isNullOrBlank()) {
                container.appRepository.launchNavigationGeoUri(
                    query = query,
                    latitude = telem.latitude,
                    longitude = telem.longitude
                ).onFailure { _toastMessage.emit(it.message ?: "No navigation app found") }
            } else {
                val preferredNav = navigationApps.value.firstOrNull()
                if (preferredNav != null) {
                    launchApp(preferredNav.packageName)
                } else {
                    _toastMessage.emit("No navigation app installed on this headunit.")
                }
            }
        }
    }

    fun openGoogleMapsDirect() {
        launchQuickNavigation(null)
    }

    fun refreshWeather() {
        viewModelScope.launch {
            _weatherLoading.value = true
            _weatherError.value = null
            val currentSettings = container.preferences.settingsFlow.first()
            val telem = telemetry.value
            val useGpsCoords = currentSettings.weatherUseGps &&
                telem.latitude != null && telem.longitude != null
            val lat = if (useGpsCoords) telem.latitude!! else currentSettings.weatherManualLat
            val lon = if (useGpsCoords) telem.longitude!! else currentSettings.weatherManualLon
            val label = if (useGpsCoords) null else currentSettings.weatherManualCity

            container.weatherRepository.refreshWeather(lat, lon, label)
                .onFailure { err ->
                    _weatherError.value = err.message ?: "Unable to update weather (showing cached data)"
                }
            _weatherLoading.value = false
        }
    }

    fun searchWeatherCity(query: String) {
        viewModelScope.launch {
            container.weatherRepository.searchCities(query)
                .onSuccess { _citySearchResults.value = it }
                .onFailure { _citySearchResults.value = emptyList() }
        }
    }

    fun selectManualWeatherCity(city: GeocodingResultDto) {
        viewModelScope.launch {
            val label = listOfNotNull(city.name, city.country).joinToString(", ")
            container.preferences.setWeatherLocation(
                useGps = false,
                city = label,
                lat = city.latitude,
                lon = city.longitude
            )
            _citySearchResults.value = emptyList()
            refreshWeather()
        }
    }

    fun useGpsForWeather() {
        viewModelScope.launch {
            val s = settings.value
            container.preferences.setWeatherLocation(
                useGps = true,
                city = s.weatherManualCity,
                lat = s.weatherManualLat,
                lon = s.weatherManualLon
            )
            refreshWeather()
        }
    }

    fun toggleTrip() {
        if (telemetry.value.isTripActive) {
            container.drivingTracker.stopAndSaveTrip()
            viewModelScope.launch { _toastMessage.emit("Trip saved to local history") }
        } else {
            container.drivingTracker.startTrip()
        }
    }

    fun deleteTrip(id: Long) {
        viewModelScope.launch { container.tripRepository.deleteTrip(id) }
    }

    fun mediaPlayPause() = container.mediaBridge.playPause()
    fun mediaNext() = container.mediaBridge.next()
    fun mediaPrevious() = container.mediaBridge.previous()
    fun mediaSeekTo(positionMs: Long) = container.mediaBridge.seekTo(positionMs)
    fun openMediaAccessSettings() = container.mediaBridge.openNotificationListenerSettings()
    fun launchActiveMediaApp() = container.mediaBridge.launchActiveMediaApp()

    fun toggleFavoriteApp(pkg: String) {
        viewModelScope.launch { container.preferences.toggleFavoriteApp(pkg) }
    }

    fun togglePinnedShortcut(pkg: String) {
        viewModelScope.launch { container.preferences.togglePinnedShortcut(pkg) }
    }

    fun movePinnedShortcut(pkg: String, moveLeft: Boolean) {
        viewModelScope.launch { container.preferences.movePinnedShortcut(pkg, moveLeft) }
    }

    fun assignQuickAccessSlot(slotIndex: Int, targetId: String) {
        viewModelScope.launch { container.preferences.assignQuickAccessSlot(slotIndex, targetId) }
    }

    fun removeQuickAccessSlot(slotIndex: Int) {
        viewModelScope.launch { container.preferences.removeQuickAccessSlot(slotIndex) }
    }

    fun resetQuickAccessDefaults() {
        viewModelScope.launch { container.preferences.resetQuickAccessDefaults() }
    }

    fun setOnboardingCompleted() {
        viewModelScope.launch { container.preferences.setOnboardingCompleted(true) }
    }

    fun set24HourClock(use24h: Boolean) {
        viewModelScope.launch { container.preferences.set24HourClock(use24h) }
    }

    fun setSpeedUnit(unit: SpeedUnit) {
        viewModelScope.launch { container.preferences.setSpeedUnit(unit) }
    }

    fun setTempUnit(unit: TempUnit) {
        viewModelScope.launch { container.preferences.setTempUnit(unit) }
    }

    fun setVisualTheme(theme: DriveOsVisualTheme) {
        viewModelScope.launch { container.preferences.setVisualTheme(theme) }
    }

    fun setAccentOverride(color: AmbientColor?) {
        viewModelScope.launch { container.preferences.setAccentOverride(color) }
    }

    fun setAppearanceMode(mode: AppearanceMode) {
        viewModelScope.launch { container.preferences.setAppearanceMode(mode) }
    }

    fun setWallpaper(wallpaper: DashboardWallpaper) {
        viewModelScope.launch { container.preferences.setWallpaper(wallpaper) }
    }

    fun setClockStyle(style: ClockStyle) {
        viewModelScope.launch { container.preferences.setClockStyle(style) }
    }

    fun setGaugeStyle(style: GaugeStyle) {
        viewModelScope.launch {
            container.preferences.setGaugeStyle(style)
            val current = settings.value.cockpitConfig
            if (style !in current.enabledClusters) {
                container.preferences.saveCockpitConfig(
                    current.copy(
                        enabledClusters = CockpitConfigLogic.ensureActiveClusterInDeck(
                            current.enabledClusters,
                            style
                        )
                    )
                )
            }
        }
    }

    fun updateCockpitConfig(transform: (CockpitConfig) -> CockpitConfig) {
        viewModelScope.launch {
            val next = transform(settings.value.cockpitConfig)
            val activeCluster = settings.value.gaugeStyle
            val normalizedDeck = CockpitConfigLogic.ensureActiveClusterInDeck(next.enabledClusters, activeCluster)
            container.preferences.saveCockpitConfig(next.copy(enabledClusters = normalizedDeck))
        }
    }

    fun toggleCockpitClusterInDeck(cluster: GaugeStyle) {
        viewModelScope.launch {
            val current = settings.value.cockpitConfig
            val updatedDeck = CockpitConfigLogic.toggleClusterInDeck(
                current = current.enabledClusters,
                target = cluster,
                activeCluster = settings.value.gaugeStyle
            )
            if (cluster !in updatedDeck && settings.value.gaugeStyle == cluster) {
                val fallback = updatedDeck.first()
                container.preferences.setGaugeStyle(fallback)
            }
            container.preferences.saveCockpitConfig(current.copy(enabledClusters = updatedDeck))
        }
    }

    fun assignCockpitAuxiliarySlot(slotIndex: Int, metric: CockpitGaugeMetric) {
        updateCockpitConfig { cfg ->
            cfg.copy(auxiliarySlots = CockpitConfigLogic.assignAuxiliarySlot(cfg.auxiliarySlots, slotIndex, metric))
        }
    }

    fun moveCockpitAuxiliarySlot(slotIndex: Int, delta: Int) {
        updateCockpitConfig { cfg ->
            cfg.copy(auxiliarySlots = CockpitConfigLogic.moveAuxiliarySlot(cfg.auxiliarySlots, slotIndex, delta))
        }
    }

    fun saveCurrentCockpitPreset() {
        viewModelScope.launch {
            container.preferences.saveCockpitConfig(settings.value.cockpitConfig)
            _toastMessage.emit("Cockpit configuration saved")
        }
    }

    fun resetCockpitConfig() {
        viewModelScope.launch {
            container.preferences.resetCockpitConfig()
            _toastMessage.emit("Cockpit configuration reset to defaults")
        }
    }

    fun setHomeInstrumentStyle(style: HomeInstrumentStyle) {
        viewModelScope.launch { container.preferences.setHomeInstrumentStyle(style) }
    }

    private fun cacheVerifiedProvider(info: AppWidgetProviderInfo) {
        val component = info.provider ?: return
        val key = "${component.packageName}/${component.className}"
        _verifiedProvidersByComponent.value = _verifiedProvidersByComponent.value + (key to info)
    }

    private fun buildProviderComponentMap(
        groups: List<AvailableWidgetAppGroup>
    ): Map<String, AppWidgetProviderInfo> {
        val map = HashMap<String, AppWidgetProviderInfo>()
        for (group in groups) {
            for (option in group.widgets) {
                map["${option.packageName}/${option.className}"] = option.info
            }
        }
        return map
    }

    fun refreshInstalledWidgets() {
        viewModelScope.launch {
            widgetRefreshMutex.withLock {
                _loadingWidgets.value = true
                val groups = container.appWidgetController.loadInstalledWidgetGroups()
                val catalogProviders = buildProviderComponentMap(groups)
                val combinedProviders = HashMap<String, AppWidgetProviderInfo>().apply {
                    putAll(_verifiedProvidersByComponent.value)
                    putAll(catalogProviders)
                }
                reconcileStoredWidgets(combinedProviders)
                if (catalogProviders.isNotEmpty()) {
                    _verifiedProvidersByComponent.value = _verifiedProvidersByComponent.value + catalogProviders
                }
                _availableWidgetGroups.value = groups
                _widgetCatalogLoaded.value = true
                _loadingWidgets.value = false
            }
        }
    }

    private suspend fun reconcileStoredWidgets(providersByComponent: Map<String, AppWidgetProviderInfo>) {
        val current = container.preferences.settingsFlow.first().homeWidgets
        val hostedIds = container.appWidgetController.getHostedAppWidgetIds()

        val valid = HomeWidgetStorage.pruneInvalidPlacements(current) { item ->
            val info = container.appWidgetController.resolveBoundWidgetInfo(
                placement = item,
                providersByComponent = providersByComponent,
                hostedIds = hostedIds
            )
            if (info == null) {
                container.appWidgetController.deleteAppWidgetId(item.appWidgetId)
                false
            } else {
                true
            }
        }

        if (valid != current) {
            container.preferences.saveHomeWidgets(valid)
        }
        container.appWidgetController.pruneOrphanedHostWidgetIds(valid.map { it.appWidgetId }.toSet())
    }

    fun addHomeWidgetPlacement(
        placement: HomeWidgetPlacement,
        providerInfo: AppWidgetProviderInfo? = null
    ) {
        viewModelScope.launch {
            widgetRefreshMutex.withLock {
                if (providerInfo != null) {
                    cacheVerifiedProvider(providerInfo)
                    container.appWidgetController.cacheBoundWidgetInfo(placement.appWidgetId, providerInfo)
                }
                container.preferences.addHomeWidget(placement)
                container.appWidgetController.markTransactionCompleted(placement.appWidgetId)
            }
            _toastMessage.emit("Widget added to Home")
        }
    }

    fun removeHomeWidget(appWidgetId: Int) {
        viewModelScope.launch {
            widgetRefreshMutex.withLock {
                container.appWidgetController.deleteAppWidgetId(appWidgetId)
                container.preferences.removeHomeWidget(appWidgetId)
            }
        }
    }

    fun moveHomeWidget(appWidgetId: Int, delta: Int) {
        viewModelScope.launch {
            widgetRefreshMutex.withLock {
                container.preferences.moveHomeWidget(appWidgetId, delta)
            }
        }
    }

    fun reorderHomeWidget(appWidgetId: Int, targetIndex: Int) {
        viewModelScope.launch {
            widgetRefreshMutex.withLock {
                container.preferences.reorderHomeWidget(appWidgetId, targetIndex)
            }
        }
    }

    fun resizeHomeWidget(appWidgetId: Int, newColSpan: Int, newRowSpan: Int) {
        viewModelScope.launch {
            widgetRefreshMutex.withLock {
                container.preferences.resizeHomeWidget(appWidgetId, newColSpan, newRowSpan)
            }
        }
    }

    fun showWidgetToast(message: String) {
        viewModelScope.launch { _toastMessage.emit(message) }
    }

    fun markLocationPermissionRequested() {
        viewModelScope.launch { container.preferences.markLocationPermissionRequested() }
    }

    fun setLayoutStyle(style: DashboardLayoutStyle) {
        viewModelScope.launch { container.preferences.setLayoutStyle(style) }
    }

    fun updateWidgetVisibility(
        nav: Boolean? = null,
        media: Boolean? = null,
        weather: Boolean? = null,
        speed: Boolean? = null,
        compass: Boolean? = null,
        trip: Boolean? = null,
        shortcuts: Boolean? = null
    ) {
        viewModelScope.launch {
            container.preferences.setWidgetVisibility(nav, media, weather, speed, compass, trip, shortcuts)
        }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { container.preferences.setKeepScreenOn(enabled) }
    }

    fun setOverrideCurrentLauncher(enabled: Boolean) {
        viewModelScope.launch { container.preferences.setOverrideCurrentLauncher(enabled) }
    }

    fun openSystemAction(action: String) {
        val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent(Settings.ACTION_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            runCatching { context.startActivity(fallback) }
        }
    }

    fun openWifiPanelOrSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val panelIntent = Intent(Settings.Panel.ACTION_WIFI).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (panelIntent.resolveActivity(context.packageManager) != null) {
                val started = runCatching { context.startActivity(panelIntent) }.isSuccess
                if (started) return
            }
        }
        openSystemAction(Settings.ACTION_WIFI_SETTINGS)
    }

    fun openBluetoothSettings() {
        openSystemAction(Settings.ACTION_BLUETOOTH_SETTINGS)
    }

    fun openDefaultLauncherSettings() {
        val homeSettings = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (homeSettings.resolveActivity(context.packageManager) != null &&
            runCatching { context.startActivity(homeSettings) }.isSuccess
        ) {
            return
        }
        // Fallback for headunit firmware without ACTION_HOME_SETTINGS: open HOME chooser
        val homeChooser = Intent.createChooser(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
            "Select Default Launcher"
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(homeChooser) }.onFailure {
            openSystemAction(Settings.ACTION_SETTINGS)
        }
    }

    fun openAppDetailsSettings(packageName: String = context.packageName) {
        container.appRepository.openAppDetailsSettings(packageName)
            .onFailure { openSystemAction(Settings.ACTION_SETTINGS) }
    }

    class Factory(
        private val context: Context,
        private val container: DriveOsContainer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DriveOsMainViewModel(context.applicationContext, container) as T
        }
    }
}
