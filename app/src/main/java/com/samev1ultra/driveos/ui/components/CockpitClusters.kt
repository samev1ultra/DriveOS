package com.samev1ultra.driveos.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.GpsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samev1ultra.driveos.core.settings.CockpitConfig
import com.samev1ultra.driveos.core.settings.CockpitConfigLogic
import com.samev1ultra.driveos.core.settings.CockpitGaugeMetric
import com.samev1ultra.driveos.core.settings.CockpitMetricReadout
import com.samev1ultra.driveos.core.settings.DriveOsSettings
import com.samev1ultra.driveos.core.settings.LuxuryCenterMode
import com.samev1ultra.driveos.core.settings.SpeedUnit
import com.samev1ultra.driveos.core.theme.EurostileFamily
import com.samev1ultra.driveos.core.theme.GaugeStyle
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.features.gps.DrivingTelemetryState
import com.samev1ultra.driveos.features.gps.DrivingTelemetryTracker
import com.samev1ultra.driveos.features.obd.ObdConnectionStatus
import com.samev1ultra.driveos.features.obd.ObdTelemetryState
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Unified, responsive instrument cluster renderer reused across both the Driving workspace
 * swipeable preview deck and immersive full-screen Cockpit Mode.
 * Strictly renders real GPS and OBD2 values (never fabricated data).
 */
@Composable
fun InstrumentClusterPanel(
    clusterStyle: GaugeStyle,
    settings: DriveOsSettings,
    telemetry: DrivingTelemetryState,
    obdState: ObdTelemetryState,
    fullScreen: Boolean,
    modifier: Modifier = Modifier
) {
    val cfg = settings.cockpitConfig
    val isMph = settings.speedUnit == SpeedUnit.MPH
    val rawSpeed = obdState.vehicleSpeedKmh?.toDouble() ?: telemetry.currentSpeedKmh
    val speedVal = DrivingTelemetryTracker.formatSpeed(rawSpeed, isMph)
    val avgVal = DrivingTelemetryTracker.formatSpeed(telemetry.avgSpeedKmh, isMph)
    val maxVal = DrivingTelemetryTracker.formatSpeed(telemetry.maxSpeedKmh, isMph)
    val maxScale = CockpitConfigLogic.speedScaleMax(settings.speedUnit, cfg.highSpeedScale)
    val tickStep = CockpitConfigLogic.speedTickStep(settings.speedUnit, cfg.highSpeedScale)
    val gpsReady = telemetry.hasLocationPermission && telemetry.isGpsEnabled
    val speedAvailable = gpsReady || obdState.vehicleSpeedKmh != null

    val auxReadouts = cfg.auxiliarySlots.map { metric ->
        CockpitConfigLogic.formatMetricReadout(metric, settings, telemetry, obdState)
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val wide = maxWidth >= 660.dp
        val largeTablet = maxWidth >= 960.dp

        when (clusterStyle) {
            GaugeStyle.LUXURY -> LuxuryCockpitCluster(
                wide = wide,
                largeTablet = largeTablet,
                fullScreen = fullScreen,
                availableHeight = maxHeight,
                availableWidth = maxWidth,
                speedVal = speedVal,
                maxScale = maxScale,
                tickStep = tickStep,
                unitLabel = settings.speedUnit.label,
                speedAvailable = speedAvailable,
                avgVal = avgVal,
                maxVal = maxVal,
                settings = settings,
                cfg = cfg,
                auxReadouts = auxReadouts,
                telemetry = telemetry,
                obdState = obdState
            )

            GaugeStyle.SPORT -> SportCockpitCluster(
                wide = wide,
                largeTablet = largeTablet,
                fullScreen = fullScreen,
                availableHeight = maxHeight,
                availableWidth = maxWidth,
                speedVal = speedVal,
                maxScale = maxScale,
                tickStep = tickStep,
                unitLabel = settings.speedUnit.label,
                speedAvailable = speedAvailable,
                settings = settings,
                cfg = cfg,
                auxReadouts = auxReadouts,
                telemetry = telemetry,
                obdState = obdState
            )

            GaugeStyle.MINIMAL -> MinimalCockpitCluster(
                fullScreen = fullScreen,
                availableHeight = maxHeight,
                availableWidth = maxWidth,
                speedVal = speedVal,
                maxScale = maxScale,
                unitLabel = settings.speedUnit.label,
                speedAvailable = speedAvailable,
                settings = settings,
                cfg = cfg,
                auxReadouts = auxReadouts,
                telemetry = telemetry,
                obdState = obdState
            )

            GaugeStyle.EXECUTIVE -> ExecutiveCockpitCluster(
                wide = wide,
                largeTablet = largeTablet,
                fullScreen = fullScreen,
                availableHeight = maxHeight,
                availableWidth = maxWidth,
                speedVal = speedVal,
                maxScale = maxScale,
                tickStep = tickStep,
                unitLabel = settings.speedUnit.label,
                speedAvailable = speedAvailable,
                settings = settings,
                cfg = cfg,
                auxReadouts = auxReadouts,
                telemetry = telemetry,
                obdState = obdState
            )
        }
    }
}

@Composable
private fun LuxuryCockpitCluster(
    wide: Boolean,
    largeTablet: Boolean,
    fullScreen: Boolean,
    availableHeight: Dp,
    availableWidth: Dp,
    speedVal: Int,
    maxScale: Float,
    tickStep: Int,
    unitLabel: String,
    speedAvailable: Boolean,
    avgVal: Int,
    maxVal: Int,
    settings: DriveOsSettings,
    cfg: CockpitConfig,
    auxReadouts: List<CockpitMetricReadout>,
    telemetry: DrivingTelemetryState,
    obdState: ObdTelemetryState
) {
    val dialSize = if (fullScreen) {
        if (wide) {
            val hCap = if (availableHeight.value.isFinite() && availableHeight > 120.dp) availableHeight * 0.64f else 320.dp
            val wFrac = if (cfg.showRpmGauge) 0.30f else 0.40f
            minOf(hCap, availableWidth * wFrac).coerceIn(186.dp, 340.dp)
        } else {
            minOf(availableWidth * 0.62f, 260.dp)
        }
    } else {
        if (largeTablet) 232.dp else if (wide) 198.dp else 188.dp
    }

    val headingSub = if (cfg.showCompass) {
        "${telemetry.cardinalDirection} · ${telemetry.headingDegrees.roundToInt()}°"
    } else {
        if (speedAvailable) unitLabel else "STANDBY"
    }

    OemClusterBinnacle(modifier = if (fullScreen && wide) Modifier.fillMaxHeight() else Modifier) {
        CockpitBinnacleHeader(
            modeLabel = "GRAND TOURER",
            showGnssStatus = cfg.showGnssStatus,
            telemetry = telemetry,
            obdState = obdState
        )
        Spacer(Modifier.height(if (fullScreen) 14.dp else 8.dp))

        if (wide) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (fullScreen) Modifier.weight(1f) else Modifier)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                val speedDial: @Composable () -> Unit = {
                    AutomotiveSpeedDial(
                        speedValue = speedVal.toFloat(),
                        maxScale = maxScale,
                        unitLabel = unitLabel,
                        centerDisplay = if (speedAvailable) "$speedVal" else "—",
                        statusSubtitle = headingSub,
                        size = dialSize,
                        tickStep = tickStep,
                        isUnavailable = !speedAvailable
                    )
                }

                val tachDial: @Composable () -> Unit = {
                    AutomotiveTachometerDial(
                        rpm = obdState.rpm,
                        secondaryValue = obdState.rpm?.toString() ?: "—",
                        secondaryUnit = "RPM",
                        size = dialSize,
                        redlineRpm = cfg.sportRedlineRpm
                    )
                }

                val centerBridge: @Composable () -> Unit = {
                    LuxuryCenterTelemetryBridge(
                        mode = cfg.luxuryCenterMode,
                        showCompass = cfg.showCompass,
                        showTemp = cfg.showTempGauge,
                        showGnss = cfg.showGnssStatus,
                        headingText = "${telemetry.cardinalDirection} ${telemetry.headingDegrees.roundToInt()}°",
                        gpsText = if (telemetry.hasGpsFix) "Locked (±${telemetry.accuracyMeters?.roundToInt() ?: 0}m)" else "Standby",
                        altitudeText = telemetry.altitudeMeters?.let {
                            if (settings.speedUnit == SpeedUnit.MPH) "${(it * 3.28084).roundToInt()} ft" else "${it.roundToInt()} m"
                        } ?: "—",
                        avgMaxText = "$avgVal / $maxVal $unitLabel",
                        coolantText = CockpitConfigLogic.formatTemperature(obdState.coolantTempC, settings.tempUnit),
                        voltageText = obdState.batteryVoltage?.let { String.format(Locale.US, "%.1f V", it) } ?: "—",
                        auxReadouts = auxReadouts,
                        modifier = Modifier.width(if (fullScreen && largeTablet) 264.dp else if (largeTablet) 224.dp else 196.dp)
                    )
                }

                if (cfg.showRpmGauge) {
                    if (cfg.swapPrimaryDials) {
                        tachDial()
                        centerBridge()
                        speedDial()
                    } else {
                        speedDial()
                        centerBridge()
                        tachDial()
                    }
                } else {
                    speedDial()
                    centerBridge()
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AutomotiveSpeedDial(
                    speedValue = speedVal.toFloat(),
                    maxScale = maxScale,
                    unitLabel = unitLabel,
                    centerDisplay = if (speedAvailable) "$speedVal" else "—",
                    statusSubtitle = headingSub,
                    size = dialSize,
                    tickStep = tickStep,
                    isUnavailable = !speedAvailable
                )
                HmiHairlineHorizontal()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    if (cfg.showRpmGauge) {
                        CockpitMetricCell("RPM", obdState.rpm?.toString() ?: "—")
                    }
                    if (cfg.showTempGauge) {
                        CockpitMetricCell(
                            "Coolant",
                            CockpitConfigLogic.formatTemperature(obdState.coolantTempC, settings.tempUnit)
                        )
                    }
                    auxReadouts.take(2).forEach { item ->
                        CockpitMetricCell(item.label, item.valueText)
                    }
                }
            }
        }

        if (cfg.showTripBar && fullScreen) {
            Spacer(Modifier.height(10.dp))
            HmiHairlineHorizontal()
            Spacer(Modifier.height(8.dp))
            CockpitFooterTripStrip(
                settings = settings,
                telemetry = telemetry,
                avgVal = avgVal,
                maxVal = maxVal
            )
        }
    }
}

@Composable
private fun SportCockpitCluster(
    wide: Boolean,
    largeTablet: Boolean,
    fullScreen: Boolean,
    availableHeight: Dp,
    availableWidth: Dp,
    speedVal: Int,
    maxScale: Float,
    tickStep: Int,
    unitLabel: String,
    speedAvailable: Boolean,
    settings: DriveOsSettings,
    cfg: CockpitConfig,
    auxReadouts: List<CockpitMetricReadout>,
    telemetry: DrivingTelemetryState,
    obdState: ObdTelemetryState
) {
    val t = LocalDriveOsColors.current
    val shiftZoneActive = obdState.rpm != null && obdState.rpm >= cfg.sportRedlineRpm
    val dialSize = if (fullScreen) {
        if (wide) {
            val hCap = if (availableHeight.value.isFinite() && availableHeight > 120.dp) availableHeight * 0.66f else 330.dp
            minOf(hCap, availableWidth * 0.34f).coerceIn(196.dp, 352.dp)
        } else {
            minOf(availableWidth * 0.64f, 260.dp)
        }
    } else {
        if (largeTablet) 246.dp else if (wide) 216.dp else 198.dp
    }

    val filteredBars = auxReadouts.filter { cfg.showTempGauge || (it.metric != CockpitGaugeMetric.COOLANT_TEMP && it.metric != CockpitGaugeMetric.INTAKE_TEMP) }
    val leftBars = filteredBars.take(2)
    val rightBars = filteredBars.drop(2).take(2)

    OemClusterBinnacle(modifier = if (fullScreen && wide) Modifier.fillMaxHeight() else Modifier) {
        CockpitBinnacleHeader(
            modeLabel = if (shiftZoneActive) "SPORT CHRONO · SHIFT" else "SPORT CHRONO",
            showGnssStatus = cfg.showGnssStatus,
            telemetry = telemetry,
            obdState = obdState,
            alertActive = shiftZoneActive
        )
        Spacer(Modifier.height(if (fullScreen) 14.dp else 8.dp))

        val centerDial: @Composable () -> Unit = {
            if (cfg.showRpmGauge) {
                AutomotiveTachometerDial(
                    rpm = obdState.rpm,
                    secondaryValue = if (speedAvailable) "$speedVal" else "—",
                    secondaryUnit = unitLabel,
                    size = dialSize,
                    redlineRpm = cfg.sportRedlineRpm
                )
            } else {
                AutomotiveSpeedDial(
                    speedValue = speedVal.toFloat(),
                    maxScale = maxScale,
                    unitLabel = unitLabel,
                    centerDisplay = if (speedAvailable) "$speedVal" else "—",
                    statusSubtitle = if (cfg.showCompass) "${telemetry.cardinalDirection} ${telemetry.headingDegrees.roundToInt()}°" else "",
                    size = dialSize,
                    tickStep = tickStep,
                    isUnavailable = !speedAvailable
                )
            }
        }

        if (wide) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (fullScreen) Modifier.weight(1f) else Modifier)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    leftBars.forEach { readout ->
                        OemSegmentedBarGauge(
                            label = readout.label,
                            valueText = readout.valueText,
                            fraction = if (readout.isAvailable) readout.fraction else 0f,
                            barColor = if (readout.isAlert) t.critical else t.accent
                        )
                    }
                    if (cfg.showTempGauge && leftBars.none { it.metric == CockpitGaugeMetric.INTAKE_TEMP }) {
                        HmiHairlineHorizontal()
                        CockpitTelemetryLine(
                            "Intake Air",
                            CockpitConfigLogic.formatTemperature(obdState.intakeTempC, settings.tempUnit)
                        )
                    }
                }

                centerDial()

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    rightBars.forEach { readout ->
                        OemSegmentedBarGauge(
                            label = readout.label,
                            valueText = readout.valueText,
                            fraction = if (readout.isAvailable) readout.fraction else 0f,
                            barColor = if (readout.isAlert) t.critical else t.accent
                        )
                    }
                    HmiHairlineHorizontal()
                    if (cfg.showCompass) {
                        CockpitTelemetryLine(
                            "Heading",
                            "${telemetry.cardinalDirection} ${telemetry.headingDegrees.roundToInt()}°"
                        )
                    }
                    CockpitTelemetryLine(
                        "Redline",
                        "${cfg.sportRedlineRpm} RPM"
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                centerDial()
                filteredBars.take(2).forEach { readout ->
                    OemSegmentedBarGauge(
                        label = readout.label,
                        valueText = readout.valueText,
                        fraction = if (readout.isAvailable) readout.fraction else 0f,
                        barColor = if (readout.isAlert) t.critical else t.accent
                    )
                }
                HmiHairlineHorizontal()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    filteredBars.drop(2).take(2).forEach { readout ->
                        CockpitMetricCell(readout.label, readout.valueText)
                    }
                    if (cfg.showCompass) {
                        CockpitMetricCell("Heading", "${telemetry.cardinalDirection} ${telemetry.headingDegrees.roundToInt()}°")
                    }
                }
            }
        }

        if (cfg.showTripBar && fullScreen) {
            Spacer(Modifier.height(10.dp))
            HmiHairlineHorizontal()
            Spacer(Modifier.height(8.dp))
            CockpitFooterTripStrip(
                settings = settings,
                telemetry = telemetry,
                avgVal = DrivingTelemetryTracker.formatSpeed(telemetry.avgSpeedKmh, settings.speedUnit == SpeedUnit.MPH),
                maxVal = DrivingTelemetryTracker.formatSpeed(telemetry.maxSpeedKmh, settings.speedUnit == SpeedUnit.MPH)
            )
        }
    }
}

@Composable
private fun MinimalCockpitCluster(
    fullScreen: Boolean,
    availableHeight: Dp,
    availableWidth: Dp,
    speedVal: Int,
    maxScale: Float,
    unitLabel: String,
    speedAvailable: Boolean,
    settings: DriveOsSettings,
    cfg: CockpitConfig,
    auxReadouts: List<CockpitMetricReadout>,
    telemetry: DrivingTelemetryState,
    obdState: ObdTelemetryState
) {
    val t = LocalDriveOsColors.current
    val distText = CockpitConfigLogic.formatDistance(telemetry.tripDistanceMeters, settings.speedUnit)
    val heroFontSize = if (fullScreen) {
        val hVal = if (availableHeight.value.isFinite()) availableHeight.value else 700f
        (minOf(availableWidth.value * 0.22f, hVal * 0.26f)).coerceIn(72f, 136f).sp
    } else {
        68.sp
    }

    OemClusterBinnacle(modifier = if (fullScreen) Modifier.fillMaxHeight() else Modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (fullScreen) Modifier.weight(1f) else Modifier.padding(vertical = 12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "NIGHT PANEL",
                    style = MaterialTheme.typography.labelSmall,
                    color = t.textMuted
                )
                Spacer(Modifier.height(if (fullScreen) 14.dp else 8.dp))
                Text(
                    text = if (speedAvailable) "$speedVal" else "—",
                    fontFamily = EurostileFamily,
                    fontSize = heroFontSize,
                    lineHeight = (heroFontSize.value * 1.05f).sp,
                    color = if (speedAvailable) t.textPrimary else t.textMuted,
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
                )
                Text(
                    text = unitLabel.uppercase(),
                    fontFamily = EurostileFamily,
                    style = MaterialTheme.typography.titleMedium,
                    color = t.accent
                )

                if (cfg.minimalShowScaleBar) {
                    Spacer(Modifier.height(if (fullScreen) 24.dp else 14.dp))
                    OemMinimalSpeedScale(
                        fraction = if (speedAvailable) (speedVal / maxScale) else 0f,
                        isUnavailable = !speedAvailable,
                        modifier = Modifier.fillMaxWidth(if (fullScreen) 0.72f else 0.80f)
                    )
                }

                if (cfg.minimalShowExtraTelemetry) {
                    Spacer(Modifier.height(if (fullScreen) 24.dp else 14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (cfg.showCompass) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Explore, contentDescription = null, tint = t.textSecondary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${telemetry.cardinalDirection} ${telemetry.headingDegrees.roundToInt()}°",
                                    fontFamily = EurostileFamily,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                                    color = t.textSecondary
                                )
                            }
                        }
                        if (cfg.showTripBar) {
                            Text(
                                text = distText,
                                fontFamily = EurostileFamily,
                                style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                                color = t.textSecondary
                            )
                        }
                        if (cfg.showRpmGauge && obdState.rpm != null) {
                            Text(
                                text = "${obdState.rpm} RPM",
                                fontFamily = EurostileFamily,
                                style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                                color = t.textSecondary
                            )
                        }
                        if (cfg.showTempGauge && obdState.coolantTempC != null) {
                            Text(
                                text = CockpitConfigLogic.formatTemperature(obdState.coolantTempC, settings.tempUnit),
                                fontFamily = EurostileFamily,
                                style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                                color = t.textSecondary
                            )
                        }
                    }
                    if (fullScreen && auxReadouts.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(24.dp)
                        ) {
                            auxReadouts.take(3).forEach { r ->
                                CockpitMetricCell(r.label, r.valueText)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExecutiveCockpitCluster(
    wide: Boolean,
    largeTablet: Boolean,
    fullScreen: Boolean,
    availableHeight: Dp,
    availableWidth: Dp,
    speedVal: Int,
    maxScale: Float,
    tickStep: Int,
    unitLabel: String,
    speedAvailable: Boolean,
    settings: DriveOsSettings,
    cfg: CockpitConfig,
    auxReadouts: List<CockpitMetricReadout>,
    telemetry: DrivingTelemetryState,
    obdState: ObdTelemetryState
) {
    val execDialSize = if (fullScreen) {
        if (wide) {
            val hCap = if (availableHeight.value.isFinite() && availableHeight > 120.dp) availableHeight * 0.48f else 280.dp
            minOf(hCap, availableWidth * 0.28f).coerceIn(170.dp, 290.dp)
        } else {
            minOf(availableWidth * 0.39f, 184.dp)
        }
    } else {
        if (largeTablet) 210.dp else if (wide) 182.dp else 148.dp
    }

    OemClusterBinnacle(modifier = if (fullScreen && wide) Modifier.fillMaxHeight() else Modifier) {
        CockpitBinnacleHeader(
            modeLabel = "EXECUTIVE COCKPIT",
            showGnssStatus = cfg.showGnssStatus,
            telemetry = telemetry,
            obdState = obdState
        )
        Spacer(Modifier.height(if (fullScreen) 14.dp else 10.dp))

        Column(
            modifier = if (fullScreen) Modifier.weight(1f) else Modifier,
            verticalArrangement = if (fullScreen) Arrangement.SpaceEvenly else Arrangement.spacedBy(14.dp)
        ) {
            val speedDial: @Composable () -> Unit = {
                AutomotiveSpeedDial(
                    speedValue = speedVal.toFloat(),
                    maxScale = maxScale,
                    unitLabel = unitLabel,
                    centerDisplay = if (speedAvailable) "$speedVal" else "—",
                    statusSubtitle = if (cfg.showCompass) "${telemetry.cardinalDirection} ${telemetry.headingDegrees.roundToInt()}°" else "",
                    size = execDialSize,
                    tickStep = tickStep,
                    isUnavailable = !speedAvailable
                )
            }
            val tachDial: @Composable () -> Unit = {
                AutomotiveTachometerDial(
                    rpm = obdState.rpm,
                    secondaryValue = obdState.rpm?.toString() ?: "—",
                    secondaryUnit = "RPM",
                    size = execDialSize,
                    redlineRpm = cfg.sportRedlineRpm
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                if (cfg.showRpmGauge) {
                    if (cfg.swapPrimaryDials) {
                        tachDial()
                        speedDial()
                    } else {
                        speedDial()
                        tachDial()
                    }
                } else {
                    speedDial()
                }
            }

            if (cfg.execShowGnssMatrix && cfg.showGnssStatus) {
                HmiHairlineHorizontal()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CockpitMetricCell("Latitude", telemetry.latitude?.let { String.format(Locale.US, "%.4f°", it) } ?: "—", Modifier.weight(1f))
                    CockpitMetricCell("Longitude", telemetry.longitude?.let { String.format(Locale.US, "%.4f°", it) } ?: "—", Modifier.weight(1f))
                    CockpitMetricCell("Satellites", telemetry.satelliteCount?.let { "${telemetry.satellitesUsed ?: 0}/$it" } ?: "—", Modifier.weight(1f))
                    CockpitMetricCell("Accuracy", telemetry.accuracyMeters?.let { "±${it.roundToInt()} m" } ?: "—", Modifier.weight(1f))
                }
            }

            if (cfg.execShowEcuMatrix) {
                HmiHairlineHorizontal()
                val visibleSlots = auxReadouts.filter {
                    cfg.showTempGauge || (it.metric != CockpitGaugeMetric.COOLANT_TEMP && it.metric != CockpitGaugeMetric.INTAKE_TEMP)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    visibleSlots.forEach { readout ->
                        CockpitMetricCell(readout.label, readout.valueText, Modifier.weight(1f))
                    }
                }
            }
        }

        if (cfg.showTripBar && fullScreen) {
            Spacer(Modifier.height(10.dp))
            HmiHairlineHorizontal()
            Spacer(Modifier.height(8.dp))
            CockpitFooterTripStrip(
                settings = settings,
                telemetry = telemetry,
                avgVal = DrivingTelemetryTracker.formatSpeed(telemetry.avgSpeedKmh, settings.speedUnit == SpeedUnit.MPH),
                maxVal = DrivingTelemetryTracker.formatSpeed(telemetry.maxSpeedKmh, settings.speedUnit == SpeedUnit.MPH)
            )
        }
    }
}

@Composable
private fun CockpitBinnacleHeader(
    modeLabel: String,
    showGnssStatus: Boolean,
    telemetry: DrivingTelemetryState,
    obdState: ObdTelemetryState,
    alertActive: Boolean = false
) {
    val t = LocalDriveOsColors.current
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = modeLabel,
                fontFamily = EurostileFamily,
                fontSize = 10.5.sp,
                color = if (alertActive) t.critical else t.accent,
                maxLines = 1
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showGnssStatus) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (telemetry.hasGpsFix) Icons.Outlined.GpsFixed else Icons.Outlined.GpsOff,
                            contentDescription = null,
                            tint = if (telemetry.hasGpsFix) t.accent else t.textMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (telemetry.hasGpsFix) "GNSS LOCKED" else "GNSS STANDBY",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (telemetry.hasGpsFix) t.textSecondary else t.textMuted
                        )
                    }
                }
                Text(
                    text = if (obdState.status == ObdConnectionStatus.CONNECTED) "ECU ONLINE" else "ECU OFFLINE",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (obdState.status == ObdConnectionStatus.CONNECTED) t.accent else t.textMuted
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        HmiHairlineHorizontal()
    }
}

@Composable
private fun LuxuryCenterTelemetryBridge(
    mode: LuxuryCenterMode,
    showCompass: Boolean,
    showTemp: Boolean,
    showGnss: Boolean,
    headingText: String,
    gpsText: String,
    altitudeText: String,
    avgMaxText: String,
    coolantText: String,
    voltageText: String,
    auxReadouts: List<CockpitMetricReadout>,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(t.cardCornerRadius))
            .background(t.bgSecondary.copy(alpha = 0.65f))
            .border(1.dp, t.divider.copy(alpha = 0.6f), RoundedCornerShape(t.cardCornerRadius))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showCompass) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("COMPASS HEADING", style = MaterialTheme.typography.labelSmall, color = t.textMuted)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = headingText,
                    fontFamily = EurostileFamily,
                    fontSize = 17.sp,
                    color = t.accent,
                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum")
                )
            }
        }

        when (mode) {
            LuxuryCenterMode.COMPACT -> {
                if (showTemp) {
                    HmiHairlineHorizontal()
                    CockpitTelemetryLine("Coolant", coolantText)
                }
                if (showGnss) {
                    CockpitTelemetryLine("GPS", gpsText)
                }
            }

            LuxuryCenterMode.CUSTOM_METRICS -> {
                HmiHairlineHorizontal()
                auxReadouts.filter {
                    showTemp || (it.metric != CockpitGaugeMetric.COOLANT_TEMP && it.metric != CockpitGaugeMetric.INTAKE_TEMP)
                }.forEach { item ->
                    CockpitTelemetryLine(item.label, item.valueText)
                }
            }

            LuxuryCenterMode.AUTO_BRIDGE -> {
                HmiHairlineHorizontal()
                if (showGnss) CockpitTelemetryLine("GPS", gpsText)
                CockpitTelemetryLine("Altitude", altitudeText)
                CockpitTelemetryLine("Avg / Max", avgMaxText)
                if (showTemp) CockpitTelemetryLine("Coolant", coolantText)
                CockpitTelemetryLine("ECU Volt", voltageText)
            }
        }
    }
}

@Composable
private fun CockpitFooterTripStrip(
    settings: DriveOsSettings,
    telemetry: DrivingTelemetryState,
    avgVal: Int,
    maxVal: Int
) {
    val distText = CockpitConfigLogic.formatDistance(telemetry.tripDistanceMeters, settings.speedUnit)
    val durationText = CockpitConfigLogic.formatDuration(telemetry.tripDurationSeconds)
    val unitLabel = settings.speedUnit.label
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        CockpitMetricCell("Trip", distText)
        CockpitMetricCell("Time", durationText)
        CockpitMetricCell("Avg", "$avgVal $unitLabel")
        CockpitMetricCell("Peak", "$maxVal $unitLabel")
    }
}

@Composable
fun CockpitMetricCell(label: String, value: String, modifier: Modifier = Modifier) {
    val t = LocalDriveOsColors.current
    Column(modifier = modifier, horizontalAlignment = Alignment.Start) {
        Text(
            text = value,
            fontFamily = EurostileFamily,
            fontSize = 13.5.sp,
            color = t.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = t.textMuted, maxLines = 1)
    }
}

@Composable
fun CockpitTelemetryLine(label: String, value: String) {
    val t = LocalDriveOsColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
        Text(
            text = value,
            fontFamily = EurostileFamily,
            fontSize = 13.sp,
            color = t.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
        )
    }
}
