package com.samev1ultra.driveos.ui

import android.app.UiModeManager
import android.content.res.Configuration
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.samev1ultra.driveos.DriveOsApplication
import com.samev1ultra.driveos.core.navigation.DriveOsRoutes
import com.samev1ultra.driveos.core.theme.DriveOsTheme
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.core.theme.resolveEffectiveDisplayMode
import com.samev1ultra.driveos.features.controlcenter.QuickControlCenterDialog
import com.samev1ultra.driveos.features.customization.PersonalizationScreen
import com.samev1ultra.driveos.features.diagnostics.DiagnosticsScreen
import com.samev1ultra.driveos.features.gps.CockpitModeScreen
import com.samev1ultra.driveos.features.gps.DrivingScreen
import com.samev1ultra.driveos.features.media.MediaScreen
import com.samev1ultra.driveos.core.device.LocationDiagnosticsHelper
import com.samev1ultra.driveos.features.obd.ObdScreen
import com.samev1ultra.driveos.features.obd.ObdViewModel
import com.samev1ultra.driveos.features.onboarding.OnboardingScreen
import com.samev1ultra.driveos.features.settings.InstrumentDisplaySettingsScreen
import com.samev1ultra.driveos.features.settings.LocationMapsSettingsScreen
import com.samev1ultra.driveos.features.settings.QuickAccessSettingsScreen
import com.samev1ultra.driveos.features.settings.SettingsScreen
import com.samev1ultra.driveos.features.vehicle.VehicleScreen
import com.samev1ultra.driveos.features.vehicle.VehicleViewModel
import com.samev1ultra.driveos.features.weather.WeatherScreen
import com.samev1ultra.driveos.launcher.appdrawer.AppDrawerScreen
import com.samev1ultra.driveos.launcher.dashboard.HomeDashboardScreen
import com.samev1ultra.driveos.ui.components.AmbientWallpaperBackground
import com.samev1ultra.driveos.ui.components.DriveOsBottomBar
import com.samev1ultra.driveos.ui.components.DriveOsNavRail
import com.samev1ultra.driveos.ui.components.DriveOsTopNavItems
import com.samev1ultra.driveos.ui.components.DriveOsWindowBreakpoints
import com.samev1ultra.driveos.ui.components.HmiHairlineHorizontal

@Composable
fun DriveOsApp(
    mainViewModel: DriveOsMainViewModel,
    isLauncherIntentSession: Boolean,
    onExitCompanionToStockLauncher: () -> Unit
) {
    val context = LocalContext.current
    val container = (context.applicationContext as DriveOsApplication).container
    val vehicleViewModel: VehicleViewModel = viewModel(factory = VehicleViewModel.Factory(container))
    val obdViewModel: ObdViewModel = viewModel(factory = ObdViewModel.Factory(container))

    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    val clock by mainViewModel.clock.collectAsStateWithLifecycle()
    val telemetry by mainViewModel.telemetry.collectAsStateWithLifecycle()
    val media by mainViewModel.mediaState.collectAsStateWithLifecycle()
    val weather by mainViewModel.weatherState.collectAsStateWithLifecycle()
    val weatherLoading by mainViewModel.weatherLoading.collectAsStateWithLifecycle()
    val weatherError by mainViewModel.weatherError.collectAsStateWithLifecycle()
    val cityResults by mainViewModel.citySearchResults.collectAsStateWithLifecycle()
    val installedApps by mainViewModel.installedApps.collectAsStateWithLifecycle()
    val isLoadingApps by mainViewModel.isLoadingApps.collectAsStateWithLifecycle()
    val tripHistory by mainViewModel.tripHistory.collectAsStateWithLifecycle()
    val capabilities by mainViewModel.capabilities.collectAsStateWithLifecycle()
    val availableWidgetGroups by mainViewModel.availableWidgetGroups.collectAsStateWithLifecycle()
    val resolvedWidgetInfos by mainViewModel.resolvedWidgetInfos.collectAsStateWithLifecycle()
    val widgetCatalogLoaded by mainViewModel.widgetCatalogLoaded.collectAsStateWithLifecycle()
    val loadingWidgets by mainViewModel.loadingWidgets.collectAsStateWithLifecycle()

    val vehicles by vehicleViewModel.vehicles.collectAsStateWithLifecycle()
    val activeVehicle by vehicleViewModel.activeVehicle.collectAsStateWithLifecycle()
    val maintenance by vehicleViewModel.maintenanceRecords.collectAsStateWithLifecycle()
    val fuelRefills by vehicleViewModel.fuelRefills.collectAsStateWithLifecycle()
    val exportedJson by vehicleViewModel.exportedJson.collectAsStateWithLifecycle()

    val obdState by obdViewModel.obdState.collectAsStateWithLifecycle()
    val showClearDtc by obdViewModel.showClearDtcDialog.collectAsStateWithLifecycle()
    val dtcMessage by obdViewModel.dtcActionMessage.collectAsStateWithLifecycle()

    val configuration = LocalConfiguration.current
    val systemInDark = isSystemInDarkTheme()
    val uiModeManager = remember(context) { context.getSystemService(UiModeManager::class.java) }
    val isCarModeActive = remember(configuration, uiModeManager) {
        (configuration.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_CAR ||
            runCatching { uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_CAR }.getOrDefault(false)
    }
    val systemNightSignal: Boolean? = remember(configuration, uiModeManager) {
        val uiNightMask = configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val managerNight = runCatching { uiModeManager?.nightMode }.getOrNull()
        when {
            uiNightMask == Configuration.UI_MODE_NIGHT_YES -> true
            uiNightMask == Configuration.UI_MODE_NIGHT_NO -> false
            managerNight == UiModeManager.MODE_NIGHT_YES -> true
            managerNight == UiModeManager.MODE_NIGHT_NO -> false
            else -> null
        }
    }
    val effectiveDisplayMode = resolveEffectiveDisplayMode(
        selectedMode = settings.appearanceMode,
        isCarModeActive = isCarModeActive,
        systemNightSignal = systemNightSignal,
        systemInDarkTheme = systemInDark,
        isNightHour = clock.isNightHour
    )

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        mainViewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    DriveOsTheme(
        visualTheme = settings.visualTheme,
        accentOverride = settings.accentOverride,
        effectiveDisplayMode = effectiveDisplayMode
    ) {
        val t = LocalDriveOsColors.current
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: DriveOsRoutes.HOME
        var showControlCenter by remember { mutableStateOf(false) }

        val topLevelRoutes = remember { DriveOsTopNavItems.map { it.route }.toSet() }
        val isCockpitMode = currentRoute == DriveOsRoutes.COCKPIT
        val isSubScreen = currentRoute !in topLevelRoutes &&
            currentRoute != DriveOsRoutes.ONBOARDING &&
            !isCockpitMode
        val isLauncherMode = isLauncherIntentSession ||
            capabilities.isDefaultHomeLauncher ||
            settings.overrideCurrentLauncher

        BackHandler(enabled = isLauncherMode && currentRoute == DriveOsRoutes.HOME) {
            // Stay locked to DriveOS Home cockpit when operating in Launcher / Override Mode
        }

        val navigateToTopLevel: (String) -> Unit = { targetRoute ->
            if (targetRoute == DriveOsRoutes.HOME) {
                if (currentRoute != DriveOsRoutes.HOME) {
                    val popped = navController.popBackStack(DriveOsRoutes.HOME, inclusive = false)
                    if (!popped) {
                        navController.navigate(DriveOsRoutes.HOME) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                inclusive = true
                            }
                            launchSingleTop = true
                        }
                    }
                }
            } else {
                navController.navigate(targetRoute) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = false
                    }
                    launchSingleTop = true
                    restoreState = false
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            AmbientWallpaperBackground(wallpaper = settings.wallpaper)

            if (!settings.onboardingCompleted) {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentColor = t.textPrimary,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    OnboardingScreen(
                        settings = settings,
                        hasLocationPermission = telemetry.hasLocationPermission,
                        onSelectAmbient = mainViewModel::setAccentOverride,
                        onSelectSpeedUnit = mainViewModel::setSpeedUnit,
                        onLocationPermissionResult = {
                            mainViewModel.refreshCapabilities()
                            mainViewModel.onForegroundResumed()
                        },
                        onOpenDefaultLauncherSettings = mainViewModel::openDefaultLauncherSettings,
                        onFinishOnboarding = mainViewModel::setOnboardingCompleted,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = DriveOsWindowBreakpoints.shouldUseNavRail(maxWidth.value)
                    val isLargeTablet = DriveOsWindowBreakpoints.isLargeTablet(maxWidth.value)

                    Scaffold(
                        containerColor = Color.Transparent,
                        contentColor = t.textPrimary,
                        contentWindowInsets = if (isCockpitMode) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            if (!useRail && !isCockpitMode) {
                                DriveOsBottomBar(
                                    currentRoute = currentRoute,
                                    onNavigate = navigateToTopLevel
                                )
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail && !isCockpitMode) {
                                DriveOsNavRail(
                                    currentRoute = currentRoute,
                                    onNavigate = navigateToTopLevel,
                                    isLargeTablet = isLargeTablet
                                )
                            }

                            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                // LAUNCHER MODE: ZERO custom top app header on all primary screens!
                                // Only sub-screens get a clean back bar; Companion Mode gets a discreet exit strip on non-Home screens or minimal top utility.
                                if (isSubScreen) {
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(onClick = { navController.popBackStack() }) {
                                                    Icon(
                                                        Icons.AutoMirrored.Outlined.ArrowBack,
                                                        contentDescription = "Back",
                                                        tint = t.textPrimary
                                                    )
                                                }
                                                Text(
                                                    text = when (currentRoute) {
                                                        DriveOsRoutes.WEATHER -> "Weather"
                                                        DriveOsRoutes.VEHICLE -> "Vehicle Profiles & Maintenance"
                                                        DriveOsRoutes.DIAGNOSTICS -> "Headunit Information & Diagnostics"
                                                        DriveOsRoutes.OBD2 -> "OBD2 Diagnostics"
                                                        DriveOsRoutes.PERSONALIZATION -> "Appearance"
                                                        DriveOsRoutes.QUICK_ACCESS -> "Quick Access"
                                                        DriveOsRoutes.INSTRUMENT_DISPLAY -> "Instrument Display"
                                                        DriveOsRoutes.LOCATION_MAPS -> "Location & Navigation"
                                                        else -> "DriveOS"
                                                    },
                                                    style = MaterialTheme.typography.titleLarge,
                                                    color = t.textPrimary
                                                )
                                            }
                                            IconButton(onClick = { showControlCenter = true }) {
                                                Icon(Icons.Outlined.Tune, contentDescription = "System Controls", tint = t.textSecondary)
                                            }
                                        }
                                        HmiHairlineHorizontal()
                                    }
                                } else if (!isLauncherMode && !isCockpitMode) {
                                    // Companion Mode minimal utility bar (never rendered in Launcher Mode!)
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(40.dp)
                                                .background(t.bgSecondary.copy(alpha = 0.65f))
                                                .padding(horizontal = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "DriveOS Companion",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = t.textSecondary
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .clickable { showControlCenter = true }
                                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                                        .testTag("header_control_center_btn"),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Outlined.Tune, contentDescription = "Controls", tint = t.textSecondary, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Controls", style = MaterialTheme.typography.labelSmall, color = t.textSecondary)
                                                }
                                                Row(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .clickable(onClick = onExitCompanionToStockLauncher)
                                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                                        .testTag("companion_exit_btn"),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.AutoMirrored.Outlined.ExitToApp, contentDescription = "Return to launcher", tint = t.accent, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Stock Home", style = MaterialTheme.typography.labelSmall, color = t.accent)
                                                }
                                            }
                                        }
                                        HmiHairlineHorizontal()
                                    }
                                }

                                NavHost(
                                    navController = navController,
                                    startDestination = DriveOsRoutes.HOME,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    composable(DriveOsRoutes.HOME) {
                                        HomeDashboardScreen(
                                            settings = settings,
                                            clock = clock,
                                            telemetry = telemetry,
                                            weather = weather,
                                            weatherLoading = weatherLoading,
                                            weatherError = weatherError,
                                            media = media,
                                            installedApps = installedApps,
                                            appRepository = container.appRepository,
                                            appWidgetController = mainViewModel.appWidgetController,
                                            availableWidgetGroups = availableWidgetGroups,
                                            resolvedWidgetInfos = resolvedWidgetInfos,
                                            widgetCatalogLoaded = widgetCatalogLoaded,
                                            isLoadingWidgets = loadingWidgets,
                                            onRefreshAvailableWidgets = mainViewModel::refreshInstalledWidgets,
                                            onAddWidgetPlacement = mainViewModel::addHomeWidgetPlacement,
                                            onRemoveWidget = mainViewModel::removeHomeWidget,
                                            onMoveWidget = mainViewModel::moveHomeWidget,
                                            onReorderWidget = mainViewModel::reorderHomeWidget,
                                            onResizeWidget = mainViewModel::resizeHomeWidget,
                                            onShowWidgetMessage = mainViewModel::showWidgetToast,
                                            onLaunchApp = mainViewModel::launchApp,
                                            onLaunchNav = mainViewModel::launchQuickNavigation,
                                            onMediaPlayPause = mainViewModel::mediaPlayPause,
                                            onMediaNext = mainViewModel::mediaNext,
                                            onMediaPrev = mainViewModel::mediaPrevious,
                                            onMediaSeek = mainViewModel::mediaSeekTo,
                                            onOpenMediaAccessSettings = mainViewModel::openMediaAccessSettings,
                                            onOpenMedia = { navigateToTopLevel(DriveOsRoutes.MEDIA) },
                                            onOpenWeather = { navController.navigate(DriveOsRoutes.WEATHER) },
                                            onOpenVehicle = { navController.navigate(DriveOsRoutes.VEHICLE) },
                                            onOpenObd2 = { navController.navigate(DriveOsRoutes.OBD2) },
                                            onOpenDiagnostics = { navController.navigate(DriveOsRoutes.DIAGNOSTICS) },
                                            onOpenControlCenter = { showControlCenter = true },
                                            onOpenDriving = { navigateToTopLevel(DriveOsRoutes.DRIVING) }
                                        )
                                    }
                                    composable(DriveOsRoutes.APPS) {
                                        AppDrawerScreen(
                                            apps = installedApps,
                                            isLoading = isLoadingApps,
                                            settings = settings,
                                            appRepository = container.appRepository,
                                            onLaunchApp = mainViewModel::launchApp,
                                            onToggleFavorite = mainViewModel::toggleFavoriteApp,
                                            onTogglePinnedShortcut = mainViewModel::togglePinnedShortcut,
                                            onRefreshApps = mainViewModel::refreshInstalledApps
                                        )
                                    }
                                    composable(DriveOsRoutes.DRIVING) {
                                        DrivingScreen(
                                            settings = settings,
                                            telemetry = telemetry,
                                            obdState = obdState,
                                            tripHistory = tripHistory,
                                            onEnterCockpit = {
                                                navController.navigate(DriveOsRoutes.COCKPIT) {
                                                    launchSingleTop = true
                                                }
                                            },
                                            onSelectClusterStyle = mainViewModel::setGaugeStyle,
                                            onToggleClusterInDeck = mainViewModel::toggleCockpitClusterInDeck,
                                            onUpdateCockpitConfig = mainViewModel::updateCockpitConfig,
                                            onAssignAuxiliarySlot = mainViewModel::assignCockpitAuxiliarySlot,
                                            onMoveAuxiliarySlot = mainViewModel::moveCockpitAuxiliarySlot,
                                            onSetSpeedUnit = mainViewModel::setSpeedUnit,
                                            onSetTempUnit = mainViewModel::setTempUnit,
                                            onSetKeepScreenOn = mainViewModel::setKeepScreenOn,
                                            onSaveCockpitConfig = mainViewModel::saveCurrentCockpitPreset,
                                            onResetCockpitConfig = mainViewModel::resetCockpitConfig,
                                            onToggleTrip = mainViewModel::toggleTrip,
                                            onDeleteTrip = mainViewModel::deleteTrip,
                                            onPermissionsGranted = { mainViewModel.onForegroundResumed() },
                                            onOpenLocationSettings = mainViewModel::openSystemAction,
                                            onOpenObd2 = { navController.navigate(DriveOsRoutes.OBD2) }
                                        )
                                    }
                                    composable(DriveOsRoutes.COCKPIT) {
                                        CockpitModeScreen(
                                            settings = settings,
                                            clock = clock,
                                            telemetry = telemetry,
                                            obdState = obdState,
                                            isLauncherMode = isLauncherMode,
                                            onExitCockpit = {
                                                val popped = navController.popBackStack()
                                                if (!popped) {
                                                    navigateToTopLevel(DriveOsRoutes.DRIVING)
                                                }
                                            },
                                            onSelectClusterStyle = mainViewModel::setGaugeStyle,
                                            onToggleClusterInDeck = mainViewModel::toggleCockpitClusterInDeck,
                                            onUpdateCockpitConfig = mainViewModel::updateCockpitConfig,
                                            onAssignAuxiliarySlot = mainViewModel::assignCockpitAuxiliarySlot,
                                            onMoveAuxiliarySlot = mainViewModel::moveCockpitAuxiliarySlot,
                                            onSetSpeedUnit = mainViewModel::setSpeedUnit,
                                            onSetTempUnit = mainViewModel::setTempUnit,
                                            onSetKeepScreenOn = mainViewModel::setKeepScreenOn,
                                            onSaveCockpitConfig = mainViewModel::saveCurrentCockpitPreset,
                                            onResetCockpitConfig = mainViewModel::resetCockpitConfig,
                                            onToggleTrip = mainViewModel::toggleTrip
                                        )
                                    }
                                    composable(DriveOsRoutes.MEDIA) {
                                        MediaScreen(
                                            media = media,
                                            onPlayPause = mainViewModel::mediaPlayPause,
                                            onNext = mainViewModel::mediaNext,
                                            onPrevious = mainViewModel::mediaPrevious,
                                            onSeek = mainViewModel::mediaSeekTo,
                                            onRefresh = mainViewModel::refreshCapabilities,
                                            onOpenMediaAccessSettings = mainViewModel::openMediaAccessSettings,
                                            onLaunchSourceApp = mainViewModel::launchActiveMediaApp
                                        )
                                    }
                                    composable(DriveOsRoutes.SETTINGS) {
                                        SettingsScreen(
                                            settings = settings,
                                            effectiveDisplayMode = effectiveDisplayMode,
                                            telemetry = telemetry,
                                            capabilities = capabilities,
                                            media = media,
                                            obdState = obdState,
                                            isLauncherMode = isLauncherMode,
                                            onSet24HourClock = mainViewModel::set24HourClock,
                                            onSetSpeedUnit = mainViewModel::setSpeedUnit,
                                            onSetTempUnit = mainViewModel::setTempUnit,
                                            onSetKeepScreenOn = mainViewModel::setKeepScreenOn,
                                            onSetOverrideCurrentLauncher = mainViewModel::setOverrideCurrentLauncher,
                                            onSelectAppearanceMode = mainViewModel::setAppearanceMode,
                                            onSelectVisualTheme = mainViewModel::setVisualTheme,
                                            onSelectAccentOverride = mainViewModel::setAccentOverride,
                                            onSelectLayoutStyle = mainViewModel::setLayoutStyle,
                                            onRefreshCapabilities = mainViewModel::refreshCapabilities,
                                            onOpenWifiPanel = mainViewModel::openWifiPanelOrSettings,
                                            onOpenSystemWifiSettings = {
                                                mainViewModel.openSystemAction(Settings.ACTION_WIFI_SETTINGS)
                                            },
                                            onOpenHotspotSettings = {
                                                mainViewModel.openSystemAction(Settings.ACTION_WIRELESS_SETTINGS)
                                            },
                                            onOpenBluetoothSettings = mainViewModel::openBluetoothSettings,
                                            onConnectObdAdapter = { addr, name ->
                                                obdViewModel.connectAdapter(addr, name)
                                                navController.navigate(DriveOsRoutes.OBD2)
                                            },
                                            onOpenGoogleMaps = mainViewModel::openGoogleMapsDirect,
                                            onLocationPermissionRequested = mainViewModel::markLocationPermissionRequested,
                                            onLocationPermissionsGranted = {
                                                mainViewModel.refreshCapabilities()
                                                mainViewModel.onForegroundResumed()
                                            },
                                            onOpenSystemLocationSettings = {
                                                mainViewModel.openSystemAction(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                                            },
                                            onOpenGoogleMapsPermissions = {
                                                mainViewModel.openAppDetailsSettings(LocationDiagnosticsHelper.GOOGLE_MAPS_PACKAGE)
                                            },
                                            onOpenDefaultLauncherSettings = mainViewModel::openDefaultLauncherSettings,
                                            onOpenHomeWidgets = { navigateToTopLevel(DriveOsRoutes.HOME) },
                                            onOpenQuickAccess = { navController.navigate(DriveOsRoutes.QUICK_ACCESS) },
                                            onOpenInstrumentDisplay = { navController.navigate(DriveOsRoutes.INSTRUMENT_DISPLAY) },
                                            onOpenLocationMaps = { navController.navigate(DriveOsRoutes.LOCATION_MAPS) },
                                            onOpenWeather = { navController.navigate(DriveOsRoutes.WEATHER) },
                                            onOpenDriving = { navigateToTopLevel(DriveOsRoutes.DRIVING) },
                                            onOpenMedia = { navigateToTopLevel(DriveOsRoutes.MEDIA) },
                                            onOpenMediaAccessSettings = mainViewModel::openMediaAccessSettings,
                                            onOpenObd2 = { navController.navigate(DriveOsRoutes.OBD2) },
                                            onOpenVehicle = { navController.navigate(DriveOsRoutes.VEHICLE) },
                                            onOpenDiagnostics = { navController.navigate(DriveOsRoutes.DIAGNOSTICS) },
                                            onOpenAppPermissions = { mainViewModel.openAppDetailsSettings() },
                                            onLaunchNavigationSettingsOrApp = { mainViewModel.launchQuickNavigation(null) }
                                        )
                                    }
                                    composable(DriveOsRoutes.WEATHER) {
                                        WeatherScreen(
                                            settings = settings,
                                            weather = weather,
                                            isLoading = weatherLoading,
                                            errorMessage = weatherError,
                                            searchResults = cityResults,
                                            onRefresh = mainViewModel::refreshWeather,
                                            onSearchCity = mainViewModel::searchWeatherCity,
                                            onSelectCity = mainViewModel::selectManualWeatherCity,
                                            onUseGpsLocation = mainViewModel::useGpsForWeather
                                        )
                                    }
                                    composable(DriveOsRoutes.VEHICLE) {
                                        VehicleScreen(
                                            vehicles = vehicles,
                                            activeVehicle = activeVehicle,
                                            maintenance = maintenance,
                                            fuelRefills = fuelRefills,
                                            exportedJson = exportedJson,
                                            onSelectVehicle = vehicleViewModel::selectVehicle,
                                            onAddOrUpdateVehicle = vehicleViewModel::addOrUpdateVehicle,
                                            onDeleteVehicle = vehicleViewModel::deleteVehicle,
                                            onAddMaintenance = vehicleViewModel::addMaintenanceRecord,
                                            onDeleteMaintenance = vehicleViewModel::deleteMaintenanceRecord,
                                            onAddFuelRefill = vehicleViewModel::addFuelRefill,
                                            onDeleteFuelRefill = vehicleViewModel::deleteFuelRefill,
                                            onRequestExport = vehicleViewModel::generateBackupExport,
                                            onDismissExport = vehicleViewModel::dismissBackupExport
                                        )
                                    }
                                    composable(DriveOsRoutes.DIAGNOSTICS) {
                                        DiagnosticsScreen(
                                            capabilities = capabilities,
                                            onRefresh = mainViewModel::refreshCapabilities
                                        )
                                    }
                                    composable(DriveOsRoutes.OBD2) {
                                        ObdScreen(
                                            obdState = obdState,
                                            showClearDtcDialog = showClearDtc,
                                            dtcActionMessage = dtcMessage,
                                            onRefreshAdapters = obdViewModel::refreshAdapters,
                                            onConnectAdapter = obdViewModel::connectAdapter,
                                            onDisconnect = obdViewModel::disconnect,
                                            onRequestClearDtcs = obdViewModel::requestClearDtcs,
                                            onDismissClearDtcs = obdViewModel::dismissClearDtcs,
                                            onConfirmClearDtcs = obdViewModel::confirmClearDtcs,
                                            onClearActionMessage = obdViewModel::clearActionMessage,
                                            onOpenBluetoothSettings = mainViewModel::openSystemAction
                                        )
                                    }
                                    composable(DriveOsRoutes.PERSONALIZATION) {
                                        PersonalizationScreen(
                                            settings = settings,
                                            effectiveDisplayMode = effectiveDisplayMode,
                                            onSelectAppearance = mainViewModel::setAppearanceMode,
                                            onSelectTheme = mainViewModel::setVisualTheme,
                                            onSelectAccentOverride = mainViewModel::setAccentOverride
                                        )
                                    }
                                    composable(DriveOsRoutes.QUICK_ACCESS) {
                                        QuickAccessSettingsScreen(
                                            settings = settings,
                                            installedApps = installedApps,
                                            appRepository = container.appRepository,
                                            onAssignSlot = mainViewModel::assignQuickAccessSlot,
                                            onRemoveSlot = mainViewModel::removeQuickAccessSlot,
                                            onResetDefaults = mainViewModel::resetQuickAccessDefaults,
                                            onRefreshApps = mainViewModel::refreshInstalledApps
                                        )
                                    }
                                    composable(DriveOsRoutes.INSTRUMENT_DISPLAY) {
                                        InstrumentDisplaySettingsScreen(
                                            settings = settings,
                                            onSelectStyle = mainViewModel::setHomeInstrumentStyle
                                        )
                                    }
                                    composable(DriveOsRoutes.LOCATION_MAPS) {
                                        LocationMapsSettingsScreen(
                                            telemetry = telemetry,
                                            capabilities = capabilities,
                                            onOpenGoogleMaps = mainViewModel::openGoogleMapsDirect,
                                            onPermissionRequested = mainViewModel::markLocationPermissionRequested,
                                            onPermissionsGranted = {
                                                mainViewModel.refreshCapabilities()
                                                mainViewModel.onForegroundResumed()
                                            },
                                            onOpenSystemLocationSettings = {
                                                mainViewModel.openSystemAction(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                                            },
                                            onOpenDriveOsPermissions = { mainViewModel.openAppDetailsSettings() },
                                            onOpenGoogleMapsPermissions = {
                                                mainViewModel.openAppDetailsSettings(LocationDiagnosticsHelper.GOOGLE_MAPS_PACKAGE)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showControlCenter) {
            QuickControlCenterDialog(
                onDismiss = { showControlCenter = false },
                onOpenWifi = mainViewModel::openWifiPanelOrSettings,
                onOpenDefaultLauncher = mainViewModel::openDefaultLauncherSettings,
                onOpenSystemAction = mainViewModel::openSystemAction,
                onOpenDriveOsSettings = { navigateToTopLevel(DriveOsRoutes.SETTINGS) },
                onOpenPersonalization = { navController.navigate(DriveOsRoutes.PERSONALIZATION) }
            )
        }
    }
}
