package com.samev1ultra.driveos.features.gps

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloseFullscreen
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.samev1ultra.driveos.core.settings.CockpitConfig
import com.samev1ultra.driveos.core.settings.CockpitConfigLogic
import com.samev1ultra.driveos.core.settings.CockpitGaugeMetric
import com.samev1ultra.driveos.core.settings.DriveOsSettings
import com.samev1ultra.driveos.core.settings.SpeedUnit
import com.samev1ultra.driveos.core.settings.TempUnit
import com.samev1ultra.driveos.core.theme.EurostileFamily
import com.samev1ultra.driveos.core.theme.GaugeStyle
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.features.obd.ObdTelemetryState
import com.samev1ultra.driveos.ui.ClockSnapshot
import com.samev1ultra.driveos.ui.components.HmiHairlineHorizontal
import com.samev1ultra.driveos.ui.components.InstrumentClusterPanel
import kotlinx.coroutines.launch

@Composable
fun CockpitModeScreen(
    settings: DriveOsSettings,
    clock: ClockSnapshot,
    telemetry: DrivingTelemetryState,
    obdState: ObdTelemetryState,
    isLauncherMode: Boolean,
    onExitCockpit: () -> Unit,
    onSelectClusterStyle: (GaugeStyle) -> Unit,
    onToggleClusterInDeck: (GaugeStyle) -> Unit,
    onUpdateCockpitConfig: ((CockpitConfig) -> CockpitConfig) -> Unit,
    onAssignAuxiliarySlot: (Int, CockpitGaugeMetric) -> Unit,
    onMoveAuxiliarySlot: (Int, Int) -> Unit,
    onSetSpeedUnit: (SpeedUnit) -> Unit,
    onSetTempUnit: (TempUnit) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSaveCockpitConfig: () -> Unit,
    onResetCockpitConfig: () -> Unit,
    onToggleTrip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    val context = LocalContext.current
    val view = LocalView.current
    val cfg = settings.cockpitConfig

    val activeDeck = remember(cfg.enabledClusters, settings.gaugeStyle) {
        CockpitConfigLogic.ensureActiveClusterInDeck(cfg.enabledClusters, settings.gaugeStyle)
    }
    val initialPage = activeDeck.indexOf(settings.gaugeStyle).coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { activeDeck.size })
    val scope = rememberCoroutineScope()
    var showCockpitSettings by remember { mutableStateOf(false) }

    // Keep system bars immersive while inside Cockpit Mode and restore cleanly on exit
    DisposableEffect(context, view, isLauncherMode) {
        val activity = context.findActivity()
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                if (isLauncherMode) {
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.show(WindowInsetsCompat.Type.navigationBars())
                    controller.hide(WindowInsetsCompat.Type.statusBars())
                } else {
                    controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
                    controller.show(WindowInsetsCompat.Type.systemBars())
                }
            }
        }
    }

    LaunchedEffect(settings.gaugeStyle, activeDeck) {
        val targetIndex = activeDeck.indexOf(settings.gaugeStyle).coerceAtLeast(0)
        if (pagerState.currentPage != targetIndex && !pagerState.isScrollInProgress) {
            pagerState.animateScrollToPage(targetIndex)
        }
    }

    LaunchedEffect(pagerState.settledPage, activeDeck) {
        val settledStyle = activeDeck.getOrNull(pagerState.settledPage)
        if (settledStyle != null && settledStyle != settings.gaugeStyle) {
            onSelectClusterStyle(settledStyle)
        }
    }

    BackHandler(enabled = showCockpitSettings) {
        showCockpitSettings = false
    }

    val currentCluster = activeDeck.getOrElse(pagerState.currentPage) { settings.gaugeStyle }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(t.bgObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isWideViewport = maxWidth >= 660.dp
        val needVerticalScroll = maxHeight < 520.dp && !isWideViewport

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isWideViewport) 22.dp else 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Minimal, driving-safe top cockpit utility bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    onClick = onExitCockpit,
                    shape = RoundedCornerShape(t.buttonCornerRadius),
                    color = t.surfaceRaised.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, t.divider),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("exit_cockpit_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Outlined.CloseFullscreen,
                            contentDescription = "Exit Cockpit",
                            tint = t.textPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "EXIT COCKPIT",
                            fontFamily = EurostileFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = t.textPrimary,
                            maxLines = 1
                        )
                    }
                }

                // Discreet center cluster & clock readout
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = currentCluster.displayName.uppercase(),
                        fontFamily = EurostileFamily,
                        fontSize = 11.sp,
                        color = t.accent,
                        maxLines = 1
                    )
                    if (cfg.showClock) {
                        Text(
                            text = if (clock.amPmText.isNotBlank()) "${clock.timeText} ${clock.amPmText}" else clock.timeText,
                            fontFamily = EurostileFamily,
                            fontSize = 13.sp,
                            color = t.textSecondary,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum")
                        )
                    }
                }

                // Quick Trip button + Cockpit Settings gear
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (cfg.showTripBar) {
                        Surface(
                            onClick = onToggleTrip,
                            shape = RoundedCornerShape(t.buttonCornerRadius),
                            color = if (telemetry.isTripActive) t.critical.copy(alpha = 0.16f) else t.surfaceRaised.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, if (telemetry.isTripActive) t.critical.copy(alpha = 0.6f) else t.divider),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("cockpit_trip_toggle_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (telemetry.isTripActive) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                                    contentDescription = if (telemetry.isTripActive) "Stop Trip" else "Start Trip",
                                    tint = if (telemetry.isTripActive) t.critical else t.accent,
                                    modifier = Modifier.size(17.dp)
                                )
                                if (isWideViewport) {
                                    Text(
                                        text = if (telemetry.isTripActive) "STOP TRIP" else "START TRIP",
                                        fontFamily = EurostileFamily,
                                        fontSize = 10.5.sp,
                                        color = if (telemetry.isTripActive) t.critical else t.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = { showCockpitSettings = true },
                        shape = RoundedCornerShape(t.buttonCornerRadius),
                        color = t.surfaceRaised.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, t.divider),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("cockpit_settings_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Tune,
                                contentDescription = "Cockpit Settings",
                                tint = t.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            if (isWideViewport) {
                                Text(
                                    text = "CONFIGURE",
                                    fontFamily = EurostileFamily,
                                    fontSize = 10.5.sp,
                                    color = t.textPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Full-Screen Swipeable Instrument Cluster Area
            HorizontalPager(
                state = pagerState,
                pageSpacing = 18.dp,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("cockpit_cluster_pager")
            ) { page ->
                val style = activeDeck[page]
                val panelContent: @Composable () -> Unit = {
                    InstrumentClusterPanel(
                        clusterStyle = style,
                        settings = settings,
                        telemetry = telemetry,
                        obdState = obdState,
                        fullScreen = !needVerticalScroll,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (needVerticalScroll) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Center
                    ) {
                        panelContent()
                    }
                } else {
                    panelContent()
                }
            }

            // Subtle Page Indicators & Quick Cluster Switcher Dots
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(t.surfaceRaised.copy(alpha = 0.72f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    activeDeck.forEachIndexed { idx, cluster ->
                        val selected = pagerState.currentPage == idx
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    onSelectClusterStyle(cluster)
                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                }
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                .testTag("cockpit_page_dot_${cluster.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(7.dp)
                                    .width(if (selected) 24.dp else 7.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) t.accent else t.textMuted.copy(alpha = 0.45f))
                            )
                            if (isWideViewport || selected) {
                                Text(
                                    text = cluster.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) t.textPrimary else t.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Dimmed Scrim when In-Cockpit Settings Drawer is open
        AnimatedVisibility(
            visible = showCockpitSettings,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showCockpitSettings = false }
            )
        }

        // Slide-in In-Cockpit Settings Overlay (side drawer on landscape/tablet, bottom sheet on portrait)
        if (isWideViewport) {
            AnimatedVisibility(
                visible = showCockpitSettings,
                enter = slideInHorizontally(initialOffsetX = { it }),
                exit = slideOutHorizontally(targetOffsetX = { it }),
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
                    color = t.bgSecondary,
                    border = BorderStroke(1.dp, t.divider),
                    modifier = Modifier
                        .widthIn(min = 380.dp, max = 460.dp)
                        .fillMaxHeight()
                        .testTag("cockpit_settings_overlay")
                ) {
                    CockpitSettingsSheetContent(
                        settings = settings,
                        activeCluster = currentCluster,
                        onClose = { showCockpitSettings = false },
                        onSelectCluster = { style ->
                            onSelectClusterStyle(style)
                            val targetIdx = activeDeck.indexOf(style)
                            if (targetIdx >= 0) {
                                scope.launch { pagerState.animateScrollToPage(targetIdx) }
                            }
                        },
                        onToggleClusterInDeck = onToggleClusterInDeck,
                        onUpdateCockpitConfig = onUpdateCockpitConfig,
                        onAssignAuxiliarySlot = onAssignAuxiliarySlot,
                        onMoveAuxiliarySlot = onMoveAuxiliarySlot,
                        onSetSpeedUnit = onSetSpeedUnit,
                        onSetTempUnit = onSetTempUnit,
                        onSetKeepScreenOn = onSetKeepScreenOn,
                        onSaveCockpitConfig = onSaveCockpitConfig,
                        onResetCockpitConfig = onResetCockpitConfig
                    )
                }
            }
        } else {
            AnimatedVisibility(
                visible = showCockpitSettings,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it }),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    color = t.bgSecondary,
                    border = BorderStroke(1.dp, t.divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.82f)
                        .testTag("cockpit_settings_overlay")
                ) {
                    CockpitSettingsSheetContent(
                        settings = settings,
                        activeCluster = currentCluster,
                        onClose = { showCockpitSettings = false },
                        onSelectCluster = { style ->
                            onSelectClusterStyle(style)
                            val targetIdx = activeDeck.indexOf(style)
                            if (targetIdx >= 0) {
                                scope.launch { pagerState.animateScrollToPage(targetIdx) }
                            }
                        },
                        onToggleClusterInDeck = onToggleClusterInDeck,
                        onUpdateCockpitConfig = onUpdateCockpitConfig,
                        onAssignAuxiliarySlot = onAssignAuxiliarySlot,
                        onMoveAuxiliarySlot = onMoveAuxiliarySlot,
                        onSetSpeedUnit = onSetSpeedUnit,
                        onSetTempUnit = onSetTempUnit,
                        onSetKeepScreenOn = onSetKeepScreenOn,
                        onSaveCockpitConfig = onSaveCockpitConfig,
                        onResetCockpitConfig = onResetCockpitConfig
                    )
                }
            }
        }
    }
}

@Composable
private fun CockpitSettingsSheetContent(
    settings: DriveOsSettings,
    activeCluster: GaugeStyle,
    onClose: () -> Unit,
    onSelectCluster: (GaugeStyle) -> Unit,
    onToggleClusterInDeck: (GaugeStyle) -> Unit,
    onUpdateCockpitConfig: ((CockpitConfig) -> CockpitConfig) -> Unit,
    onAssignAuxiliarySlot: (Int, CockpitGaugeMetric) -> Unit,
    onMoveAuxiliarySlot: (Int, Int) -> Unit,
    onSetSpeedUnit: (SpeedUnit) -> Unit,
    onSetTempUnit: (TempUnit) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSaveCockpitConfig: () -> Unit,
    onResetCockpitConfig: () -> Unit
) {
    val t = LocalDriveOsColors.current
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Cockpit Configuration", style = MaterialTheme.typography.titleLarge, color = t.textPrimary)
                Text(
                    "Changes apply live without leaving Cockpit Mode.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = t.textSecondary
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("close_cockpit_settings_btn")
            ) {
                Icon(Icons.Outlined.Close, contentDescription = "Close cockpit settings", tint = t.textPrimary)
            }
        }
        HmiHairlineHorizontal()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            CockpitCustomizationPanel(
                settings = settings,
                activeCluster = activeCluster,
                onSelectCluster = onSelectCluster,
                onToggleClusterInDeck = onToggleClusterInDeck,
                onUpdateCockpitConfig = onUpdateCockpitConfig,
                onAssignAuxiliarySlot = onAssignAuxiliarySlot,
                onMoveAuxiliarySlot = onMoveAuxiliarySlot,
                onSetSpeedUnit = onSetSpeedUnit,
                onSetTempUnit = onSetTempUnit,
                onSetKeepScreenOn = onSetKeepScreenOn,
                onSaveConfig = onSaveCockpitConfig,
                onResetConfig = onResetCockpitConfig
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
