package com.samev1ultra.driveos.features.gps

import android.Manifest
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.GpsOff
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samev1ultra.driveos.core.database.TripRecordEntity
import com.samev1ultra.driveos.core.settings.CockpitConfig
import com.samev1ultra.driveos.core.settings.CockpitConfigLogic
import com.samev1ultra.driveos.core.settings.CockpitGaugeMetric
import com.samev1ultra.driveos.core.settings.DriveOsSettings
import com.samev1ultra.driveos.core.settings.SpeedUnit
import com.samev1ultra.driveos.core.settings.TempUnit
import com.samev1ultra.driveos.core.theme.EurostileFamily
import com.samev1ultra.driveos.core.theme.GaugeStyle
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.features.obd.ObdConnectionStatus
import com.samev1ultra.driveos.features.obd.ObdTelemetryState
import com.samev1ultra.driveos.ui.components.CockpitMetricCell
import com.samev1ultra.driveos.ui.components.HmiHairlineHorizontal
import com.samev1ultra.driveos.ui.components.HmiSurface
import com.samev1ultra.driveos.ui.components.InstrumentClusterPanel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DrivingScreen(
    settings: DriveOsSettings,
    telemetry: DrivingTelemetryState,
    obdState: ObdTelemetryState,
    tripHistory: List<TripRecordEntity>,
    onEnterCockpit: () -> Unit,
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
    onDeleteTrip: (Long) -> Unit,
    onPermissionsGranted: () -> Unit,
    onOpenLocationSettings: (String) -> Unit,
    onOpenObd2: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    val clusters = GaugeStyle.entries
    val initialIndex = clusters.indexOf(settings.gaugeStyle).coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { clusters.size })
    val scope = rememberCoroutineScope()

    LaunchedEffect(settings.gaugeStyle) {
        val targetIdx = clusters.indexOf(settings.gaugeStyle).coerceAtLeast(0)
        if (pagerState.currentPage != targetIdx && !pagerState.isScrollInProgress) {
            pagerState.animateScrollToPage(targetIdx)
        }
    }

    LaunchedEffect(pagerState.settledPage) {
        val settledStyle = clusters[pagerState.settledPage]
        if (settledStyle != settings.gaugeStyle) {
            onSelectClusterStyle(settledStyle)
        }
    }

    val isMph = settings.speedUnit == SpeedUnit.MPH
    val avgVal = DrivingTelemetryTracker.formatSpeed(telemetry.avgSpeedKmh, isMph)
    val maxVal = DrivingTelemetryTracker.formatSpeed(telemetry.maxSpeedKmh, isMph)

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onPermissionsGranted()
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWideWorkspace = maxWidth >= 880.dp
        val isTablet = maxWidth >= 700.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1320.dp),
            contentPadding = PaddingValues(
                horizontal = if (isTablet) 24.dp else 16.dp,
                vertical = if (isTablet) 18.dp else 14.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Driving Workspace Hero Header with Prominent ENTER COCKPIT CTA
            item {
                DrivingWorkspaceHeader(
                    activeCluster = settings.gaugeStyle,
                    telemetry = telemetry,
                    obdState = obdState,
                    isCompact = maxWidth < 620.dp,
                    onEnterCockpit = onEnterCockpit,
                    onOpenObd2 = onOpenObd2
                )
            }

            // 2. Discreet GPS Action Banner only when permission missing or provider off
            if (!telemetry.hasLocationPermission || !telemetry.isGpsEnabled) {
                item {
                    HmiSurface(elevated = false, contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.GpsOff, contentDescription = null, tint = t.warning, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = if (!telemetry.hasLocationPermission) "GPS permission needed for live speed & trips"
                                        else "Device location services are disabled",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = t.textPrimary
                                    )
                                    Text(
                                        text = "OBD2 adapter telemetry remains available independently.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = t.textSecondary
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Button(
                                onClick = {
                                    if (!telemetry.hasLocationPermission) {
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    } else {
                                        onOpenLocationSettings(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = t.accent,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                shape = RoundedCornerShape(t.buttonCornerRadius),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("driving_enable_gps_btn")
                            ) {
                                Text(if (!telemetry.hasLocationPermission) "Grant GPS" else "Location Settings")
                            }
                        }
                    }
                }
            }

            // 3. Responsive Driving Workspace: Swipeable Cluster Previews + Customization Studio
            item {
                val previewShowcase: @Composable (Modifier) -> Unit = { colModifier ->
                    Column(
                        modifier = colModifier,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SwipeableClusterShowcase(
                            clusters = clusters,
                            pagerState = pagerState,
                            settings = settings,
                            telemetry = telemetry,
                            obdState = obdState,
                            onSelectCluster = { style ->
                                onSelectClusterStyle(style)
                                val idx = clusters.indexOf(style)
                                if (idx >= 0) {
                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                }
                            }
                        )

                        // Live Trip Computer Strip
                        HmiSurface(elevated = false, contentPadding = 14.dp) {
                            DrivingTripBar(
                                settings = settings,
                                telemetry = telemetry,
                                avgVal = avgVal,
                                maxVal = maxVal,
                                onToggleTrip = onToggleTrip
                            )
                        }
                    }
                }

                val customizationStudio: @Composable (Modifier) -> Unit = { colModifier ->
                    CockpitCustomizationPanel(
                        settings = settings,
                        activeCluster = clusters[pagerState.currentPage],
                        onSelectCluster = { style ->
                            onSelectClusterStyle(style)
                            val idx = clusters.indexOf(style)
                            if (idx >= 0) {
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            }
                        },
                        onToggleClusterInDeck = onToggleClusterInDeck,
                        onUpdateCockpitConfig = onUpdateCockpitConfig,
                        onAssignAuxiliarySlot = onAssignAuxiliarySlot,
                        onMoveAuxiliarySlot = onMoveAuxiliarySlot,
                        onSetSpeedUnit = onSetSpeedUnit,
                        onSetTempUnit = onSetTempUnit,
                        onSetKeepScreenOn = onSetKeepScreenOn,
                        onSaveConfig = onSaveCockpitConfig,
                        onResetConfig = onResetCockpitConfig,
                        modifier = colModifier
                    )
                }

                if (isWideWorkspace) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        previewShowcase(Modifier.weight(1.18f))
                        customizationStudio(Modifier.weight(0.82f))
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        previewShowcase(Modifier.fillMaxWidth())
                        customizationStudio(Modifier.fillMaxWidth())
                    }
                }
            }

            item { HmiHairlineHorizontal() }

            // 4. Saved Trip History
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Saved Trip History", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
                    Text(
                        text = "${tripHistory.size} recorded",
                        style = MaterialTheme.typography.labelSmall,
                        color = t.textMuted
                    )
                }
            }

            if (tripHistory.isEmpty()) {
                item {
                    Text(
                        text = "No trips recorded yet. Start a trip from the Driving workspace or inside Cockpit Mode.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = t.textSecondary
                    )
                }
            } else if (isTablet) {
                val pairedTrips = tripHistory.chunked(2)
                items(pairedTrips, key = { pair -> pair.first().id }) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        pair.forEach { trip ->
                            TripHistoryCard(
                                trip = trip,
                                isMph = isMph,
                                speedUnitLabel = settings.speedUnit.label,
                                onDeleteTrip = onDeleteTrip,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(tripHistory, key = { it.id }) { trip ->
                    TripHistoryCard(
                        trip = trip,
                        isMph = isMph,
                        speedUnitLabel = settings.speedUnit.label,
                        onDeleteTrip = onDeleteTrip,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun DrivingWorkspaceHeader(
    activeCluster: GaugeStyle,
    telemetry: DrivingTelemetryState,
    obdState: ObdTelemetryState,
    isCompact: Boolean,
    onEnterCockpit: () -> Unit,
    onOpenObd2: () -> Unit
) {
    val t = LocalDriveOsColors.current
    HmiSurface(elevated = true, contentPadding = 16.dp) {
        if (isCompact) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                WorkspaceTitleAndPills(
                    activeCluster = activeCluster,
                    telemetry = telemetry,
                    obdState = obdState,
                    onOpenObd2 = onOpenObd2
                )
                EnterCockpitHeroButton(
                    onClick = onEnterCockpit,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                WorkspaceTitleAndPills(
                    activeCluster = activeCluster,
                    telemetry = telemetry,
                    obdState = obdState,
                    onOpenObd2 = onOpenObd2,
                    modifier = Modifier.weight(1f).padding(end = 16.dp)
                )
                EnterCockpitHeroButton(onClick = onEnterCockpit)
            }
        }
    }
}

@Composable
private fun WorkspaceTitleAndPills(
    activeCluster: GaugeStyle,
    telemetry: DrivingTelemetryState,
    obdState: ObdTelemetryState,
    onOpenObd2: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Outlined.Speed, contentDescription = null, tint = t.accent, modifier = Modifier.size(20.dp))
            Text(
                text = "Driving Cockpit Studio",
                style = MaterialTheme.typography.titleLarge,
                color = t.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = "Swipe to preview instrument clusters, customize gauges, or launch full-screen Cockpit Mode.",
            style = MaterialTheme.typography.bodyMedium,
            color = t.textSecondary
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = t.accentSoft,
                border = BorderStroke(1.dp, t.accent.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "Active: ${activeCluster.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = t.accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = t.bgSecondary,
                border = BorderStroke(1.dp, t.divider)
            ) {
                Text(
                    text = if (telemetry.hasGpsFix) "GPS Locked" else telemetry.signalStatus.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (telemetry.hasGpsFix) t.accent else t.textSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            Surface(
                onClick = onOpenObd2,
                shape = RoundedCornerShape(8.dp),
                color = t.bgSecondary,
                border = BorderStroke(1.dp, t.divider),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.Build,
                        contentDescription = "OBD2",
                        tint = if (obdState.status == ObdConnectionStatus.CONNECTED) t.accent else t.textMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = when (obdState.status) {
                            ObdConnectionStatus.CONNECTED -> "ECU Live"
                            ObdConnectionStatus.CONNECTING, ObdConnectionStatus.INITIALIZING -> "OBD Connecting"
                            ObdConnectionStatus.ERROR -> "OBD Error"
                            ObdConnectionStatus.DISCONNECTED -> "OBD2 Setup"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (obdState.status == ObdConnectionStatus.CONNECTED) t.accent else t.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun EnterCockpitHeroButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(t.buttonCornerRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = t.accent,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 15.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("enter_cockpit_button")
    ) {
        Icon(Icons.Outlined.Fullscreen, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = "ENTER COCKPIT",
            fontFamily = EurostileFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun SwipeableClusterShowcase(
    clusters: List<GaugeStyle>,
    pagerState: androidx.compose.foundation.pager.PagerState,
    settings: DriveOsSettings,
    telemetry: DrivingTelemetryState,
    obdState: ObdTelemetryState,
    onSelectCluster: (GaugeStyle) -> Unit
) {
    val t = LocalDriveOsColors.current
    val previewedStyle = clusters[pagerState.currentPage]
    val inDeck = previewedStyle in settings.cockpitConfig.enabledClusters

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Cluster selector strip + active cockpit indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                clusters.forEachIndexed { idx, style ->
                    val selected = pagerState.currentPage == idx
                    Surface(
                        onClick = { onSelectCluster(style) },
                        shape = RoundedCornerShape(t.buttonCornerRadius),
                        color = if (selected) t.accentSoft else t.surfaceRaised,
                        border = BorderStroke(1.dp, if (selected) t.accent else t.divider),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("driving_cluster_tab_${style.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = t.accent,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = style.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) t.accent else t.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Horizontally Swipeable Large Instrument Cluster Previews
        HorizontalPager(
            state = pagerState,
            pageSpacing = 14.dp,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("driving_cluster_pager")
        ) { page ->
            val style = clusters[page]
            InstrumentClusterPanel(
                clusterStyle = style,
                settings = settings,
                telemetry = telemetry,
                obdState = obdState,
                fullScreen = false,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Subtle Page Indicators + Preview Metadata Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Swipe horizontally to switch clusters · ${previewedStyle.displayName}${if (inDeck) "" else " (Hidden in Cockpit Deck)"}",
                style = MaterialTheme.typography.labelSmall,
                color = t.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                clusters.forEachIndexed { idx, style ->
                    val isCurrent = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(if (isCurrent) 22.dp else 7.dp)
                            .clip(CircleShape)
                            .background(if (isCurrent) t.accent else t.divider)
                            .clickable { onSelectCluster(style) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DrivingTripBar(
    settings: DriveOsSettings,
    telemetry: DrivingTelemetryState,
    avgVal: Int,
    maxVal: Int,
    onToggleTrip: () -> Unit
) {
    val distText = CockpitConfigLogic.formatDistance(telemetry.tripDistanceMeters, settings.speedUnit)
    val durationText = CockpitConfigLogic.formatDuration(telemetry.tripDurationSeconds)
    val unitLabel = settings.speedUnit.label

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val wideTrip = maxWidth >= 520.dp
        if (wideTrip) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    CockpitMetricCell("Trip Distance", distText)
                    CockpitMetricCell("Duration", durationText)
                    CockpitMetricCell("Average", "$avgVal $unitLabel")
                    CockpitMetricCell("Maximum", "$maxVal $unitLabel")
                }
                TripToggleButton(
                    isTripActive = telemetry.isTripActive,
                    onToggleTrip = onToggleTrip
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CockpitMetricCell("Distance", distText, Modifier.weight(1f))
                    CockpitMetricCell("Duration", durationText, Modifier.weight(1f))
                    CockpitMetricCell("Avg", "$avgVal $unitLabel", Modifier.weight(1f))
                    CockpitMetricCell("Max", "$maxVal $unitLabel", Modifier.weight(1f))
                }
                TripToggleButton(
                    isTripActive = telemetry.isTripActive,
                    onToggleTrip = onToggleTrip,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun TripHistoryCard(
    trip: TripRecordEntity,
    isMph: Boolean,
    speedUnitLabel: String,
    onDeleteTrip: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    val dist = if (isMph) trip.distanceMeters / 1609.34 else trip.distanceMeters / 1000.0
    val distUnit = if (isMph) "mi" else "km"
    val avg = DrivingTelemetryTracker.formatSpeed(trip.avgSpeedKmh, isMph)
    val max = DrivingTelemetryTracker.formatSpeed(trip.maxSpeedKmh, isMph)
    val dateLabel = SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(Date(trip.startTimeMs))
    val mins = trip.durationSeconds / 60
    val secs = trip.durationSeconds % 60

    HmiSurface(modifier = modifier, contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(dateLabel, style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = String.format(
                        Locale.US,
                        "%.2f %s · %02d:%02d · Avg %d %s · Max %d %s",
                        dist, distUnit, mins, secs, avg, speedUnitLabel, max, speedUnitLabel
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = t.textSecondary
                )
            }
            IconButton(onClick = { onDeleteTrip(trip.id) }) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete trip", tint = t.textMuted)
            }
        }
    }
}

@Composable
private fun TripToggleButton(
    isTripActive: Boolean,
    onToggleTrip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    Surface(
        onClick = onToggleTrip,
        shape = RoundedCornerShape(t.buttonCornerRadius),
        color = if (isTripActive) t.critical.copy(alpha = 0.16f) else t.bgSecondary,
        border = BorderStroke(1.dp, if (isTripActive) t.critical.copy(alpha = 0.6f) else t.divider),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("driving_trip_toggle_btn")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isTripActive) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                contentDescription = null,
                tint = if (isTripActive) t.critical else t.accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (isTripActive) "Stop & Save" else "Start Trip",
                style = MaterialTheme.typography.labelLarge,
                color = if (isTripActive) t.critical else t.textPrimary
            )
        }
    }
}
