package com.samev1ultra.driveos.launcher.dashboard

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samev1ultra.driveos.core.settings.BuiltInShortcut
import com.samev1ultra.driveos.core.settings.DriveOsSettings
import com.samev1ultra.driveos.core.settings.QuickAccessLogic
import com.samev1ultra.driveos.core.settings.SpeedUnit
import com.samev1ultra.driveos.core.settings.TempUnit
import com.samev1ultra.driveos.core.theme.ClockStyle
import com.samev1ultra.driveos.core.theme.DashboardLayoutStyle
import com.samev1ultra.driveos.core.theme.EurostileFamily
import com.samev1ultra.driveos.core.theme.HomeInstrumentStyle
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import android.appwidget.AppWidgetProviderInfo
import com.samev1ultra.driveos.core.widgets.AvailableWidgetAppGroup
import com.samev1ultra.driveos.core.widgets.DriveOsAppWidgetController
import com.samev1ultra.driveos.core.widgets.HomeWidgetPlacement
import com.samev1ultra.driveos.data.repository.AppRepository
import com.samev1ultra.driveos.data.repository.InstalledApp
import com.samev1ultra.driveos.data.repository.WeatherState
import com.samev1ultra.driveos.features.gps.DrivingTelemetryState
import com.samev1ultra.driveos.features.gps.DrivingTelemetryTracker
import com.samev1ultra.driveos.features.media.ActiveMediaState
import com.samev1ultra.driveos.features.settings.builtInShortcutIcon
import com.samev1ultra.driveos.ui.ClockSnapshot
import com.samev1ultra.driveos.ui.components.AutomotiveSpeedDial
import com.samev1ultra.driveos.ui.components.DriveOsWindowBreakpoints
import com.samev1ultra.driveos.ui.components.HmiHairlineHorizontal
import com.samev1ultra.driveos.ui.components.HmiHairlineVertical
import com.samev1ultra.driveos.ui.components.HomeAppWidgetsArea
import com.samev1ultra.driveos.ui.components.InstalledAppIcon
import com.samev1ultra.driveos.ui.components.MinimalHomeSpeedGauge
import com.samev1ultra.driveos.ui.components.SportBarHomeSpeedGauge
import com.samev1ultra.driveos.ui.components.weatherConditionIcon
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomeDashboardScreen(
    settings: DriveOsSettings,
    clock: ClockSnapshot,
    telemetry: DrivingTelemetryState,
    weather: WeatherState,
    weatherLoading: Boolean,
    weatherError: String?,
    media: ActiveMediaState,
    installedApps: List<InstalledApp>,
    appRepository: AppRepository,
    appWidgetController: DriveOsAppWidgetController,
    availableWidgetGroups: List<AvailableWidgetAppGroup>,
    resolvedWidgetInfos: Map<Int, AppWidgetProviderInfo>,
    widgetCatalogLoaded: Boolean,
    isLoadingWidgets: Boolean,
    onRefreshAvailableWidgets: () -> Unit,
    onAddWidgetPlacement: (HomeWidgetPlacement, AppWidgetProviderInfo?) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onMoveWidget: (Int, Int) -> Unit,
    onReorderWidget: (Int, Int) -> Unit,
    onResizeWidget: (Int, Int, Int) -> Unit,
    onShowWidgetMessage: (String) -> Unit,
    onLaunchApp: (String) -> Unit,
    onLaunchNav: (String?) -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaSeek: (Long) -> Unit,
    onOpenMediaAccessSettings: () -> Unit,
    onOpenMedia: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenVehicle: () -> Unit,
    onOpenObd2: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenDriving: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isLandscapeCockpit = DriveOsWindowBreakpoints.isLandscapeCockpit(maxWidth.value, maxHeight.value)

        if (isLandscapeCockpit) {
            LandscapeHomeCockpit(
                settings = settings,
                clock = clock,
                telemetry = telemetry,
                weather = weather,
                weatherLoading = weatherLoading,
                weatherError = weatherError,
                media = media,
                installedApps = installedApps,
                appRepository = appRepository,
                appWidgetController = appWidgetController,
                availableWidgetGroups = availableWidgetGroups,
                resolvedWidgetInfos = resolvedWidgetInfos,
                widgetCatalogLoaded = widgetCatalogLoaded,
                isLoadingWidgets = isLoadingWidgets,
                onRefreshAvailableWidgets = onRefreshAvailableWidgets,
                onAddWidgetPlacement = onAddWidgetPlacement,
                onRemoveWidget = onRemoveWidget,
                onMoveWidget = onMoveWidget,
                onReorderWidget = onReorderWidget,
                onResizeWidget = onResizeWidget,
                onShowWidgetMessage = onShowWidgetMessage,
                onLaunchApp = onLaunchApp,
                onLaunchNav = onLaunchNav,
                onMediaPlayPause = onMediaPlayPause,
                onMediaNext = onMediaNext,
                onMediaPrev = onMediaPrev,
                onMediaSeek = onMediaSeek,
                onOpenMediaAccessSettings = onOpenMediaAccessSettings,
                onOpenMedia = onOpenMedia,
                onOpenWeather = onOpenWeather,
                onOpenVehicle = onOpenVehicle,
                onOpenObd2 = onOpenObd2,
                onOpenDiagnostics = onOpenDiagnostics,
                onOpenControlCenter = onOpenControlCenter,
                onOpenDriving = onOpenDriving
            )
        } else {
            PortraitHomeCockpit(
                settings = settings,
                clock = clock,
                telemetry = telemetry,
                weather = weather,
                weatherLoading = weatherLoading,
                weatherError = weatherError,
                media = media,
                installedApps = installedApps,
                appRepository = appRepository,
                appWidgetController = appWidgetController,
                availableWidgetGroups = availableWidgetGroups,
                resolvedWidgetInfos = resolvedWidgetInfos,
                widgetCatalogLoaded = widgetCatalogLoaded,
                isLoadingWidgets = isLoadingWidgets,
                onRefreshAvailableWidgets = onRefreshAvailableWidgets,
                onAddWidgetPlacement = onAddWidgetPlacement,
                onRemoveWidget = onRemoveWidget,
                onMoveWidget = onMoveWidget,
                onReorderWidget = onReorderWidget,
                onResizeWidget = onResizeWidget,
                onShowWidgetMessage = onShowWidgetMessage,
                onLaunchApp = onLaunchApp,
                onLaunchNav = onLaunchNav,
                onMediaPlayPause = onMediaPlayPause,
                onMediaNext = onMediaNext,
                onMediaPrev = onMediaPrev,
                onMediaSeek = onMediaSeek,
                onOpenMediaAccessSettings = onOpenMediaAccessSettings,
                onOpenMedia = onOpenMedia,
                onOpenWeather = onOpenWeather,
                onOpenVehicle = onOpenVehicle,
                onOpenObd2 = onOpenObd2,
                onOpenDiagnostics = onOpenDiagnostics,
                onOpenControlCenter = onOpenControlCenter,
                onOpenDriving = onOpenDriving
            )
        }
    }
}

@Composable
private fun LandscapeHomeCockpit(
    settings: DriveOsSettings,
    clock: ClockSnapshot,
    telemetry: DrivingTelemetryState,
    weather: WeatherState,
    weatherLoading: Boolean,
    weatherError: String?,
    media: ActiveMediaState,
    installedApps: List<InstalledApp>,
    appRepository: AppRepository,
    appWidgetController: DriveOsAppWidgetController,
    availableWidgetGroups: List<AvailableWidgetAppGroup>,
    resolvedWidgetInfos: Map<Int, AppWidgetProviderInfo>,
    widgetCatalogLoaded: Boolean,
    isLoadingWidgets: Boolean,
    onRefreshAvailableWidgets: () -> Unit,
    onAddWidgetPlacement: (HomeWidgetPlacement, AppWidgetProviderInfo?) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onMoveWidget: (Int, Int) -> Unit,
    onReorderWidget: (Int, Int) -> Unit,
    onResizeWidget: (Int, Int, Int) -> Unit,
    onShowWidgetMessage: (String) -> Unit,
    onLaunchApp: (String) -> Unit,
    onLaunchNav: (String?) -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaSeek: (Long) -> Unit,
    onOpenMediaAccessSettings: () -> Unit,
    onOpenMedia: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenVehicle: () -> Unit,
    onOpenObd2: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenDriving: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compactHeight = maxHeight < 460.dp
        val largeTablet = maxWidth >= 960.dp && maxHeight >= 540.dp
        val vPad = when {
            compactHeight -> 12.dp
            largeTablet -> 22.dp
            else -> 18.dp
        }
        val hPad = when {
            compactHeight -> 16.dp
            largeTablet -> 28.dp
            else -> 22.dp
        }

        val (leftWeight, centerWeight, rightWeight) = when (settings.layoutStyle) {
            DashboardLayoutStyle.WIDESCREEN_COCKPIT -> Triple(0.96f, 1.24f, 1.00f)
            DashboardLayoutStyle.DRIVER_FOCUS -> Triple(0.88f, 1.40f, 0.92f)
            DashboardLayoutStyle.MEDIA_NAV_SPLIT -> Triple(1.06f, 1.06f, 1.10f)
        }

        Row(modifier = Modifier.fillMaxSize()) {
            // LEFT ZONE: Responsive Android App Widgets Area + Navigate Action
            Column(
                modifier = Modifier
                    .weight(leftWeight)
                    .fillMaxHeight()
                    .padding(horizontal = hPad, vertical = vPad),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                HomeAppWidgetsArea(
                    settings = settings,
                    appWidgetController = appWidgetController,
                    availableWidgetGroups = availableWidgetGroups,
                    resolvedWidgetInfos = resolvedWidgetInfos,
                    widgetCatalogLoaded = widgetCatalogLoaded,
                    isLoadingWidgets = isLoadingWidgets,
                    onRefreshAvailableWidgets = onRefreshAvailableWidgets,
                    onAddWidgetPlacement = onAddWidgetPlacement,
                    onRemoveWidget = onRemoveWidget,
                    onMoveWidget = onMoveWidget,
                    onReorderWidget = onReorderWidget,
                    onResizeWidget = onResizeWidget,
                    onShowMessage = onShowWidgetMessage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )

                Spacer(Modifier.height(if (compactHeight) 10.dp else 14.dp))

                NavigatePrimaryButton(
                    onClick = { onLaunchNav(null) },
                    largeTablet = largeTablet,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            HmiHairlineVertical(modifier = Modifier.padding(vertical = 20.dp))

            // CENTER ZONE: Circular GPS Speedometer + Integrated Compass + 3-Metric Trip Bar
            Column(
                modifier = Modifier
                    .weight(centerWeight)
                    .fillMaxHeight()
                    .padding(horizontal = if (largeTablet) 20.dp else 16.dp, vertical = vPad),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val dialSize = minOf(maxWidth * 0.94f, maxHeight * 0.90f)
                        .coerceIn(184.dp, if (largeTablet) 348.dp else 310.dp)
                    GpsSpeedometerHero(
                        settings = settings,
                        telemetry = telemetry,
                        dialSize = dialSize,
                        largeTablet = largeTablet
                    )
                }

                Spacer(Modifier.height(if (compactHeight) 8.dp else 14.dp))

                TripSummaryBar(
                    telemetry = telemetry,
                    speedUnit = settings.speedUnit
                )
            }

            HmiHairlineVertical(modifier = Modifier.padding(vertical = 20.dp))

            // RIGHT ZONE: Upper-Right Status (Location · Temp · Clock) + Media + Weather + 4 Icon Quick Access
            Column(
                modifier = Modifier
                    .weight(rightWeight)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = hPad, vertical = vPad),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                TopRightStatusStrip(
                    clock = clock,
                    clockStyle = settings.clockStyle,
                    weather = weather,
                    weatherLoading = weatherLoading,
                    tempUnit = settings.tempUnit,
                    onOpenWeather = onOpenWeather
                )

                Column(verticalArrangement = Arrangement.spacedBy(if (compactHeight) 10.dp else 14.dp)) {
                    HmiHairlineHorizontal()

                    HomeMediaSection(
                        media = media,
                        compact = compactHeight,
                        largeTablet = largeTablet,
                        onMediaPlayPause = onMediaPlayPause,
                        onMediaNext = onMediaNext,
                        onMediaPrev = onMediaPrev,
                        onMediaSeek = onMediaSeek,
                        onOpenMedia = onOpenMedia,
                        onOpenMediaAccessSettings = onOpenMediaAccessSettings
                    )

                    HmiHairlineHorizontal()

                    HomeWeatherRow(
                        weather = weather,
                        weatherLoading = weatherLoading,
                        weatherError = weatherError,
                        tempUnit = settings.tempUnit,
                        onClick = onOpenWeather
                    )
                }

                Column {
                    HmiHairlineHorizontal()
                    Spacer(Modifier.height(if (compactHeight) 8.dp else 12.dp))
                    QuickAccessRow(
                        quickAccessSlots = settings.quickAccessSlots,
                        installedApps = installedApps,
                        appRepository = appRepository,
                        largeTablet = largeTablet,
                        onLaunchApp = onLaunchApp,
                        onOpenObd2 = onOpenObd2,
                        onOpenVehicle = onOpenVehicle,
                        onOpenControlCenter = onOpenControlCenter,
                        onOpenDiagnostics = onOpenDiagnostics,
                        onOpenDriving = onOpenDriving,
                        onOpenWeather = onOpenWeather
                    )
                }
            }
        }
    }
}

@Composable
private fun PortraitHomeCockpit(
    settings: DriveOsSettings,
    clock: ClockSnapshot,
    telemetry: DrivingTelemetryState,
    weather: WeatherState,
    weatherLoading: Boolean,
    weatherError: String?,
    media: ActiveMediaState,
    installedApps: List<InstalledApp>,
    appRepository: AppRepository,
    appWidgetController: DriveOsAppWidgetController,
    availableWidgetGroups: List<AvailableWidgetAppGroup>,
    resolvedWidgetInfos: Map<Int, AppWidgetProviderInfo>,
    widgetCatalogLoaded: Boolean,
    isLoadingWidgets: Boolean,
    onRefreshAvailableWidgets: () -> Unit,
    onAddWidgetPlacement: (HomeWidgetPlacement, AppWidgetProviderInfo?) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onMoveWidget: (Int, Int) -> Unit,
    onReorderWidget: (Int, Int) -> Unit,
    onResizeWidget: (Int, Int, Int) -> Unit,
    onShowWidgetMessage: (String) -> Unit,
    onLaunchApp: (String) -> Unit,
    onLaunchNav: (String?) -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaSeek: (Long) -> Unit,
    onOpenMediaAccessSettings: () -> Unit,
    onOpenMedia: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenVehicle: () -> Unit,
    onOpenObd2: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenDriving: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val containerMaxHeight = maxHeight
        val compactPortrait = containerMaxHeight < 660.dp
        val isPortraitTablet = DriveOsWindowBreakpoints.isPortraitTabletCockpit(maxWidth.value, containerMaxHeight.value)
        val largeTablet = maxWidth >= 760.dp
        val dialSize = if (isPortraitTablet) {
            minOf(maxWidth * 0.42f, containerMaxHeight * 0.30f).coerceIn(220.dp, 290.dp)
        } else {
            minOf(maxWidth * 0.62f, containerMaxHeight * 0.34f).coerceIn(176.dp, 240.dp)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = if (isPortraitTablet) 24.dp else 20.dp,
                    vertical = when {
                        compactPortrait -> 10.dp
                        isPortraitTablet -> 18.dp
                        else -> 16.dp
                    }
                ),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Integrated Top Strip: Location + Temp + Clock (no wrapping, no header bar)
            TopRightStatusStrip(
                clock = clock,
                clockStyle = settings.clockStyle,
                weather = weather,
                weatherLoading = weatherLoading,
                tempUnit = settings.tempUnit,
                onOpenWeather = onOpenWeather
            )

            Spacer(Modifier.height(if (compactPortrait) 8.dp else 14.dp))

            // 2. Central GPS Speedometer + 3-Metric Trip Bar
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GpsSpeedometerHero(
                    settings = settings,
                    telemetry = telemetry,
                    dialSize = dialSize,
                    largeTablet = largeTablet
                )

                Spacer(Modifier.height(10.dp))

                TripSummaryBar(
                    telemetry = telemetry,
                    speedUnit = settings.speedUnit
                )
            }

            Spacer(Modifier.height(if (compactPortrait) 10.dp else 16.dp))
            HmiHairlineHorizontal()
            Spacer(Modifier.height(if (compactPortrait) 10.dp else 14.dp))

            if (isPortraitTablet) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HomeAppWidgetsArea(
                            settings = settings,
                            appWidgetController = appWidgetController,
                            availableWidgetGroups = availableWidgetGroups,
                            resolvedWidgetInfos = resolvedWidgetInfos,
                            widgetCatalogLoaded = widgetCatalogLoaded,
                            isLoadingWidgets = isLoadingWidgets,
                            onRefreshAvailableWidgets = onRefreshAvailableWidgets,
                            onAddWidgetPlacement = onAddWidgetPlacement,
                            onRemoveWidget = onRemoveWidget,
                            onMoveWidget = onMoveWidget,
                            onReorderWidget = onReorderWidget,
                            onResizeWidget = onResizeWidget,
                            onShowMessage = onShowWidgetMessage,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((containerMaxHeight * 0.32f).coerceIn(220.dp, 340.dp))
                        )

                        NavigatePrimaryButton(
                            onClick = { onLaunchNav(null) },
                            largeTablet = largeTablet,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HomeMediaSection(
                            media = media,
                            compact = false,
                            largeTablet = largeTablet,
                            onMediaPlayPause = onMediaPlayPause,
                            onMediaNext = onMediaNext,
                            onMediaPrev = onMediaPrev,
                            onMediaSeek = onMediaSeek,
                            onOpenMedia = onOpenMedia,
                            onOpenMediaAccessSettings = onOpenMediaAccessSettings
                        )

                        HmiHairlineHorizontal()

                        HomeWeatherRow(
                            weather = weather,
                            weatherLoading = weatherLoading,
                            weatherError = weatherError,
                            tempUnit = settings.tempUnit,
                            onClick = onOpenWeather
                        )

                        HmiHairlineHorizontal()

                        QuickAccessRow(
                            quickAccessSlots = settings.quickAccessSlots,
                            installedApps = installedApps,
                            appRepository = appRepository,
                            largeTablet = largeTablet,
                            onLaunchApp = onLaunchApp,
                            onOpenObd2 = onOpenObd2,
                            onOpenVehicle = onOpenVehicle,
                            onOpenControlCenter = onOpenControlCenter,
                            onOpenDiagnostics = onOpenDiagnostics,
                            onOpenDriving = onOpenDriving,
                            onOpenWeather = onOpenWeather
                        )
                    }
                }
            } else {
                // 3. Portrait App Widgets Area + Navigate Button
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HomeAppWidgetsArea(
                        settings = settings,
                        appWidgetController = appWidgetController,
                        availableWidgetGroups = availableWidgetGroups,
                        resolvedWidgetInfos = resolvedWidgetInfos,
                        widgetCatalogLoaded = widgetCatalogLoaded,
                        isLoadingWidgets = isLoadingWidgets,
                        onRefreshAvailableWidgets = onRefreshAvailableWidgets,
                        onAddWidgetPlacement = onAddWidgetPlacement,
                        onRemoveWidget = onRemoveWidget,
                        onMoveWidget = onMoveWidget,
                        onReorderWidget = onReorderWidget,
                        onResizeWidget = onResizeWidget,
                        onShowMessage = onShowWidgetMessage,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (compactPortrait) 186.dp else 224.dp)
                    )

                    NavigatePrimaryButton(
                        onClick = { onLaunchNav(null) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(if (compactPortrait) 10.dp else 14.dp))
                HmiHairlineHorizontal()
                Spacer(Modifier.height(if (compactPortrait) 10.dp else 12.dp))

                // 4. Media & Weather Section
                HomeMediaSection(
                    media = media,
                    compact = true,
                    onMediaPlayPause = onMediaPlayPause,
                    onMediaNext = onMediaNext,
                    onMediaPrev = onMediaPrev,
                    onMediaSeek = onMediaSeek,
                    onOpenMedia = onOpenMedia,
                    onOpenMediaAccessSettings = onOpenMediaAccessSettings
                )

                Spacer(Modifier.height(10.dp))
                HmiHairlineHorizontal()
                Spacer(Modifier.height(10.dp))

                HomeWeatherRow(
                    weather = weather,
                    weatherLoading = weatherLoading,
                    weatherError = weatherError,
                    tempUnit = settings.tempUnit,
                    onClick = onOpenWeather
                )

                Spacer(Modifier.height(10.dp))
                HmiHairlineHorizontal()
                Spacer(Modifier.height(8.dp))

                // 5. Four Icon-Only Quick Access Shortcuts
                QuickAccessRow(
                    quickAccessSlots = settings.quickAccessSlots,
                    installedApps = installedApps,
                    appRepository = appRepository,
                    onLaunchApp = onLaunchApp,
                    onOpenObd2 = onOpenObd2,
                    onOpenVehicle = onOpenVehicle,
                    onOpenControlCenter = onOpenControlCenter,
                    onOpenDiagnostics = onOpenDiagnostics,
                    onOpenDriving = onOpenDriving,
                    onOpenWeather = onOpenWeather
                )
            }
        }
    }
}

@Composable
private fun TopRightStatusStrip(
    clock: ClockSnapshot,
    clockStyle: ClockStyle,
    weather: WeatherState,
    weatherLoading: Boolean,
    tempUnit: TempUnit,
    onOpenWeather: () -> Unit
) {
    val t = LocalDriveOsColors.current
    val tempVal = if (tempUnit == TempUnit.CELSIUS) {
        weather.temperatureC
    } else {
        weather.temperatureC * 9.0 / 5.0 + 32.0
    }
    val locationLabel = when {
        weather.hasData -> weather.locationName
        weatherLoading -> "Updating..."
        else -> "Set location"
    }
    val tempLabel = if (weather.hasData) "${tempVal.roundToInt()}${tempUnit.symbol}" else "—"

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onOpenWeather)
                .padding(vertical = 4.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = tempLabel,
                fontFamily = EurostileFamily,
                fontSize = 14.sp,
                color = t.textPrimary,
                maxLines = 1,
                softWrap = false,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
            )
            Text(
                text = "·",
                style = MaterialTheme.typography.bodyMedium,
                color = t.textMuted
            )
            Text(
                text = locationLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = t.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.width(12.dp))

        // Clock must never wrap vertically
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.End
        ) {
            Text(
                text = clock.timeText,
                fontFamily = EurostileFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 21.sp,
                color = t.textPrimary,
                maxLines = 1,
                softWrap = false,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum")
            )
            if (clock.amPmText.isNotBlank() && clockStyle != ClockStyle.MINIMAL_CLEAN) {
                Spacer(Modifier.width(4.dp))
                Text(
                    text = clock.amPmText,
                    style = MaterialTheme.typography.labelSmall,
                    color = t.accent,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun GpsSpeedometerHero(
    settings: DriveOsSettings,
    telemetry: DrivingTelemetryState,
    dialSize: androidx.compose.ui.unit.Dp,
    largeTablet: Boolean = false
) {
    val isMph = settings.speedUnit == SpeedUnit.MPH
    val gpsReady = telemetry.hasLocationPermission && telemetry.isGpsEnabled
    val hasValidReading = gpsReady && telemetry.hasGpsFix
    val gpsSpeed = DrivingTelemetryTracker.formatSpeed(telemetry.currentSpeedKmh, isMph)

    val centerText = if (hasValidReading) gpsSpeed.toString() else "—"
    val statusSubtitle = when {
        !telemetry.hasLocationPermission -> "GPS Access Off"
        !telemetry.isGpsEnabled -> "Location Off"
        !telemetry.hasGpsFix && telemetry.latitude != null -> "GPS Signal Lost"
        !telemetry.hasGpsFix -> "Acquiring GPS"
        !telemetry.hasReliableHeading -> "GPS Locked · Stationary"
        else -> "${telemetry.cardinalDirection} · ${telemetry.headingDegrees.roundToInt()}°"
    }

    val maxScale = if (isMph) 160f else 240f
    val speedVal = if (hasValidReading) gpsSpeed.toFloat() else 0f

    when (settings.homeInstrumentStyle) {
        HomeInstrumentStyle.MINIMAL -> MinimalHomeSpeedGauge(
            speedValue = speedVal,
            maxScale = maxScale,
            unitLabel = settings.speedUnit.label,
            centerDisplay = centerText,
            statusSubtitle = statusSubtitle,
            size = dialSize,
            isUnavailable = !hasValidReading,
            modifier = Modifier.testTag("dash_speed_card")
        )
        HomeInstrumentStyle.CLASSIC_CIRCULAR -> AutomotiveSpeedDial(
            speedValue = speedVal,
            maxScale = maxScale,
            unitLabel = settings.speedUnit.label,
            centerDisplay = centerText,
            statusSubtitle = statusSubtitle,
            size = dialSize,
            isUnavailable = !hasValidReading,
            modifier = Modifier.testTag("dash_speed_card")
        )
        HomeInstrumentStyle.SPORT_BAR -> Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            SportBarHomeSpeedGauge(
                speedValue = speedVal,
                maxScale = maxScale,
                unitLabel = settings.speedUnit.label,
                centerDisplay = centerText,
                statusSubtitle = statusSubtitle,
                isUnavailable = !hasValidReading,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = if (largeTablet) 440.dp else 376.dp)
                    .height((dialSize * 0.84f).coerceIn(158.dp, if (largeTablet) 250.dp else 224.dp))
                    .testTag("dash_speed_card")
            )
        }
    }
}

@Composable
private fun TripSummaryBar(
    telemetry: DrivingTelemetryState,
    speedUnit: SpeedUnit
) {
    val t = LocalDriveOsColors.current
    val isMph = speedUnit == SpeedUnit.MPH
    val gpsAvailable = telemetry.hasLocationPermission && telemetry.isGpsEnabled
    val hasTripData = gpsAvailable || telemetry.tripDistanceMeters > 0.0 || telemetry.tripDurationSeconds > 0L

    val distValue = if (hasTripData) {
        val dist = if (isMph) telemetry.tripDistanceMeters / 1609.34 else telemetry.tripDistanceMeters / 1000.0
        val distUnit = if (isMph) "mi" else "km"
        String.format(Locale.US, "%.1f %s", dist, distUnit)
    } else {
        "—"
    }

    val durationValue = if (hasTripData) {
        val mins = telemetry.tripDurationSeconds / 60
        val secs = telemetry.tripDurationSeconds % 60
        String.format(Locale.US, "%02d:%02d", mins, secs)
    } else {
        "—"
    }

    val avgValue = if (hasTripData) {
        val avg = DrivingTelemetryTracker.formatSpeed(telemetry.avgSpeedKmh, isMph)
        "$avg ${speedUnit.label}"
    } else {
        "—"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        TripMetricCell(label = "DISTANCE", value = distValue, modifier = Modifier.weight(1f))
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(26.dp)
                .background(t.divider)
        )
        TripMetricCell(
            label = if (telemetry.isTripActive) "DURATION · REC" else "DURATION",
            value = durationValue,
            highlightLabel = telemetry.isTripActive,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(26.dp)
                .background(t.divider)
        )
        TripMetricCell(label = "AVERAGE", value = avgValue, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun TripMetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlightLabel: Boolean = false
) {
    val t = LocalDriveOsColors.current
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontFamily = EurostileFamily,
            fontSize = 14.sp,
            color = t.textPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlightLabel) t.accent else t.textMuted,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun NavigatePrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    largeTablet: Boolean = false
) {
    val t = LocalDriveOsColors.current
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = t.surfaceElevated,
            contentColor = t.textPrimary
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .height(if (largeTablet) 54.dp else 50.dp)
            .minimumInteractiveComponentSize()
            .testTag("dash_launch_nav_btn")
    ) {
        Icon(
            imageVector = Icons.Outlined.Navigation,
            contentDescription = null,
            tint = t.accent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Navigate",
            style = MaterialTheme.typography.labelLarge,
            color = t.textPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun HomeMediaSection(
    media: ActiveMediaState,
    compact: Boolean,
    largeTablet: Boolean = false,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaSeek: (Long) -> Unit,
    onOpenMedia: () -> Unit,
    onOpenMediaAccessSettings: () -> Unit
) {
    val t = LocalDriveOsColors.current
    val artSize = when {
        compact -> 52.dp
        largeTablet -> 72.dp
        else -> 62.dp
    }

    val durationMs = media.durationMs.coerceAtLeast(0L)
    val trackKey = Triple(media.sourceAppPackage, media.title, durationMs)
    var isDragging by remember(trackKey) { mutableStateOf(false) }
    var dragFraction by remember(trackKey) { mutableFloatStateOf(0f) }

    val liveFraction = if (media.hasActiveSession && durationMs > 0L) {
        (media.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val displayedFraction = if (isDragging) dragFraction else liveFraction
    val displayedPositionMs = if (isDragging && durationMs > 0L) {
        (dragFraction * durationMs).toLong().coerceIn(0L, durationMs)
    } else {
        media.positionMs.coerceIn(0L, durationMs.coerceAtLeast(0L))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dash_media_card")
    ) {
        // Clickable track metadata header opens Media screen; separated from Slider & transport controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(
                    onClick = if (!media.hasPermission && !media.hasActiveSession) {
                        onOpenMediaAccessSettings
                    } else {
                        onOpenMedia
                    }
                )
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(artSize)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(t.surfaceRaised),
                contentAlignment = Alignment.Center
            ) {
                if (media.albumArt != null) {
                    Image(
                        bitmap = media.albumArt,
                        contentDescription = "Album artwork",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.MusicNote,
                        contentDescription = null,
                        tint = t.textMuted,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        media.hasActiveSession && media.title.isNotBlank() -> media.title
                        media.hasActiveSession && media.isBluetoothAudioSource -> "Bluetooth Audio"
                        media.isBluetoothConnected && media.bluetoothDeviceName.isNotBlank() -> media.bluetoothDeviceName
                        media.isBluetoothConnected -> "Bluetooth Connected"
                        else -> "No Active Media"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = t.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (media.isBluetoothAudioSource || media.isBluetoothConnected) {
                        Icon(
                            imageVector = Icons.Outlined.Bluetooth,
                            contentDescription = "Bluetooth audio",
                            tint = t.accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = when {
                            media.hasActiveSession && media.artist.isNotBlank() -> media.artist
                            media.hasActiveSession && media.sourceAppName.isNotBlank() -> media.sourceAppName
                            !media.hasPermission && media.isBluetoothConnected -> "Grant access for BT track info"
                            !media.hasPermission -> "Connect media access"
                            media.isBluetoothConnected -> "Ready for Bluetooth playback"
                            else -> "Audio ready"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (!media.hasPermission && !media.hasActiveSession) t.accent else t.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (media.hasActiveSession && durationMs > 0L) {
            Spacer(Modifier.height(6.dp))
            Slider(
                value = displayedFraction,
                onValueChange = { value ->
                    if (media.canSeek) {
                        isDragging = true
                        dragFraction = value.coerceIn(0f, 1f)
                    }
                },
                onValueChangeFinished = {
                    if (media.canSeek) {
                        val targetMs = (dragFraction * durationMs).toLong().coerceIn(0L, durationMs)
                        isDragging = false
                        onMediaSeek(targetMs)
                    } else {
                        isDragging = false
                    }
                },
                enabled = media.canSeek,
                colors = SliderDefaults.colors(
                    thumbColor = t.accent,
                    activeTrackColor = t.accent,
                    inactiveTrackColor = t.divider,
                    disabledThumbColor = t.textMuted,
                    disabledActiveTrackColor = t.accent,
                    disabledInactiveTrackColor = t.divider
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .testTag("dash_media_seek_slider")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatMediaDuration(displayedPositionMs),
                    fontFamily = EurostileFamily,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = t.textSecondary
                )
                Text(
                    text = formatMediaDuration(durationMs),
                    fontFamily = EurostileFamily,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = t.textMuted
                )
            }
        }

        Spacer(Modifier.height(if (compact) 6.dp else 10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onMediaPrev,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("dash_media_prev")
            ) {
                Icon(
                    imageVector = Icons.Outlined.SkipPrevious,
                    contentDescription = "Previous track",
                    tint = t.textSecondary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Surface(
                onClick = onMediaPlayPause,
                shape = CircleShape,
                color = t.surfaceElevated,
                contentColor = t.accent,
                modifier = Modifier
                    .size(if (largeTablet) 52.dp else 48.dp)
                    .testTag("dash_media_play_pause")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (media.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = if (media.isPlaying) "Pause" else "Play",
                        tint = t.accent,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            IconButton(
                onClick = onMediaNext,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("dash_media_next")
            ) {
                Icon(
                    imageVector = Icons.Outlined.SkipNext,
                    contentDescription = "Next track",
                    tint = t.textSecondary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

private fun formatMediaDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

@Composable
private fun HomeWeatherRow(
    weather: WeatherState,
    weatherLoading: Boolean,
    weatherError: String?,
    tempUnit: TempUnit,
    onClick: () -> Unit
) {
    val t = LocalDriveOsColors.current
    val tempVal = if (tempUnit == TempUnit.CELSIUS) {
        weather.temperatureC
    } else {
        weather.temperatureC * 9.0 / 5.0 + 32.0
    }
    val description = when {
        weatherLoading && !weather.hasData -> "Loading weather..."
        weather.hasData -> weather.conditionLabel
        weatherError != null -> "Weather unavailable"
        else -> "Weather unavailable"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp)
            .testTag("dash_weather_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = weatherConditionIcon(weather.weatherCode, weather.isDay),
                contentDescription = description,
                tint = if (weather.hasData) t.accent else t.textMuted,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyLarge,
                color = if (weather.hasData) t.textPrimary else t.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.width(12.dp))

        Text(
            text = if (weather.hasData) "${tempVal.roundToInt()}${tempUnit.symbol}" else "—",
            fontFamily = EurostileFamily,
            fontSize = 18.sp,
            color = if (weather.hasData) t.textPrimary else t.textMuted,
            maxLines = 1,
            softWrap = false,
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum")
        )
    }
}

@Composable
private fun QuickAccessRow(
    quickAccessSlots: List<String>,
    installedApps: List<InstalledApp>,
    appRepository: AppRepository,
    largeTablet: Boolean = false,
    onLaunchApp: (String) -> Unit,
    onOpenObd2: () -> Unit,
    onOpenVehicle: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenDriving: () -> Unit,
    onOpenWeather: () -> Unit
) {
    val slots = remember(quickAccessSlots) { QuickAccessLogic.normalize(quickAccessSlots) }
    val appMap = remember(installedApps) { installedApps.associateBy { it.packageName } }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_quick_access_row"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (index in 0 until QuickAccessLogic.SLOT_COUNT) {
            val slotId = slots[index]
            val builtIn = QuickAccessLogic.resolveBuiltIn(slotId)
            val pkg = QuickAccessLogic.extractAppPackage(slotId)
            val app = pkg?.let { appMap[it] }

            when {
                builtIn != null -> {
                    val onClick = when (builtIn) {
                        BuiltInShortcut.OBD2 -> onOpenObd2
                        BuiltInShortcut.VEHICLE -> onOpenVehicle
                        BuiltInShortcut.CONTROLS -> onOpenControlCenter
                        BuiltInShortcut.DIAGNOSTICS -> onOpenDiagnostics
                        BuiltInShortcut.DRIVING -> onOpenDriving
                        BuiltInShortcut.WEATHER -> onOpenWeather
                    }
                    val slotTag = when (builtIn) {
                        BuiltInShortcut.OBD2 -> "mod_obd2"
                        BuiltInShortcut.VEHICLE -> "mod_vehicle"
                        BuiltInShortcut.CONTROLS -> "mod_controls"
                        BuiltInShortcut.DIAGNOSTICS -> "mod_diag"
                        BuiltInShortcut.DRIVING, BuiltInShortcut.WEATHER -> "quick_access_slot_$index"
                    }
                    QuickAccessIconButton(
                        icon = builtInShortcutIcon(builtIn),
                        contentDescription = builtIn.label,
                        onClick = onClick,
                        testTag = slotTag,
                        largeTablet = largeTablet,
                        modifier = Modifier.weight(1f)
                    )
                }
                app != null -> {
                    QuickAccessAppButton(
                        app = app,
                        appRepository = appRepository,
                        onClick = { onLaunchApp(app.packageName) },
                        testTag = "quick_access_slot_$index",
                        largeTablet = largeTablet,
                        modifier = Modifier.weight(1f)
                    )
                }
                else -> {
                    Spacer(
                        modifier = Modifier
                            .weight(1f)
                            .height(if (largeTablet) 56.dp else 50.dp)
                            .testTag("quick_access_empty_$index")
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickAccessIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    largeTablet: Boolean = false,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    Box(
        modifier = modifier
            .height(if (largeTablet) 56.dp else 50.dp)
            .clip(RoundedCornerShape(10.dp))
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = t.textSecondary,
            modifier = Modifier.size(if (largeTablet) 24.dp else 22.dp)
        )
    }
}

@Composable
private fun QuickAccessAppButton(
    app: InstalledApp,
    appRepository: AppRepository,
    onClick: () -> Unit,
    testTag: String,
    largeTablet: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(if (largeTablet) 56.dp else 50.dp)
            .clip(RoundedCornerShape(10.dp))
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        InstalledAppIcon(
            packageName = app.packageName,
            appName = app.label,
            appRepository = appRepository,
            modifier = Modifier
                .size(if (largeTablet) 32.dp else 28.dp)
                .clip(RoundedCornerShape(7.dp))
        )
    }
}
