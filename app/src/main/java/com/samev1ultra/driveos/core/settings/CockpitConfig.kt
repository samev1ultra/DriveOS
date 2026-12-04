package com.samev1ultra.driveos.core.settings

import com.samev1ultra.driveos.core.theme.GaugeStyle
import com.samev1ultra.driveos.features.gps.DrivingTelemetryState
import com.samev1ultra.driveos.features.gps.DrivingTelemetryTracker
import com.samev1ultra.driveos.features.obd.ObdTelemetryState
import java.util.Locale
import kotlin.math.roundToInt

enum class CockpitGaugeMetric(
    val displayName: String,
    val shortLabel: String,
    val requiresObd: Boolean
) {
    RPM("Engine RPM", "RPM", requiresObd = true),
    COOLANT_TEMP("Coolant Temp", "COOLANT", requiresObd = true),
    ENGINE_LOAD("Engine Load", "LOAD", requiresObd = true),
    THROTTLE("Throttle", "THROTTLE", requiresObd = true),
    BATTERY_VOLTAGE("Battery Voltage", "BATTERY", requiresObd = true),
    INTAKE_TEMP("Intake Air Temp", "INTAKE", requiresObd = true),
    HEADING("Compass Heading", "HEADING", requiresObd = false),
    ALTITUDE("Altitude", "ALTITUDE", requiresObd = false),
    TRIP_DISTANCE("Trip Distance", "TRIP", requiresObd = false),
    AVG_MAX_SPEED("Avg / Max Speed", "AVG/MAX", requiresObd = false),
    GNSS_PRECISION("GNSS Precision", "GNSS", requiresObd = false)
}

enum class LuxuryCenterMode(val displayName: String) {
    AUTO_BRIDGE("Telemetry Bridge"),
    CUSTOM_METRICS("Custom Slots"),
    COMPACT("Minimal Heading")
}

data class CockpitConfig(
    val enabledClusters: List<GaugeStyle> = GaugeStyle.entries,
    val auxiliarySlots: List<CockpitGaugeMetric> = CockpitConfigLogic.DEFAULT_AUXILIARY_SLOTS,
    val showRpmGauge: Boolean = true,
    val showTempGauge: Boolean = true,
    val showTripBar: Boolean = true,
    val showCompass: Boolean = true,
    val showGnssStatus: Boolean = true,
    val showClock: Boolean = true,
    val swapPrimaryDials: Boolean = false,
    val highSpeedScale: Boolean = false,
    val sportRedlineRpm: Int = 6500,
    val minimalShowScaleBar: Boolean = true,
    val minimalShowExtraTelemetry: Boolean = true,
    val luxuryCenterMode: LuxuryCenterMode = LuxuryCenterMode.AUTO_BRIDGE,
    val execShowGnssMatrix: Boolean = true,
    val execShowEcuMatrix: Boolean = true
)

data class CockpitMetricReadout(
    val metric: CockpitGaugeMetric,
    val label: String,
    val valueText: String,
    val fraction: Float,
    val isAlert: Boolean = false,
    val isAvailable: Boolean = false
)

object CockpitConfigLogic {
    val DEFAULT_AUXILIARY_SLOTS = listOf(
        CockpitGaugeMetric.ENGINE_LOAD,
        CockpitGaugeMetric.THROTTLE,
        CockpitGaugeMetric.COOLANT_TEMP,
        CockpitGaugeMetric.BATTERY_VOLTAGE
    )

    val REDLINE_OPTIONS = listOf(6000, 6500, 7000, 7500)

    fun parseEnabledClusters(raw: String?): List<GaugeStyle> {
        if (raw.isNullOrBlank()) return GaugeStyle.entries
        val parsed = raw.split(",")
            .mapNotNull { token ->
                GaugeStyle.entries.firstOrNull { it.name.equals(token.trim(), ignoreCase = true) }
            }
            .distinct()
        return parsed.ifEmpty { GaugeStyle.entries }
    }

    fun serializeEnabledClusters(clusters: List<GaugeStyle>): String {
        val normalized = clusters.distinct().ifEmpty { GaugeStyle.entries }
        return normalized.joinToString(",") { it.name }
    }

    fun toggleClusterInDeck(
        current: List<GaugeStyle>,
        target: GaugeStyle,
        activeCluster: GaugeStyle
    ): List<GaugeStyle> {
        val existing = current.distinct().ifEmpty { GaugeStyle.entries }
        return if (target in existing) {
            if (existing.size <= 1) {
                existing
            } else {
                val next = existing.filterNot { it == target }
                if (activeCluster !in next && next.isEmpty()) existing else next
            }
        } else {
            GaugeStyle.entries.filter { it in existing || it == target }
        }
    }

    fun ensureActiveClusterInDeck(
        deck: List<GaugeStyle>,
        activeCluster: GaugeStyle
    ): List<GaugeStyle> {
        val distinct = deck.distinct()
        return if (activeCluster in distinct) distinct else GaugeStyle.entries.filter { it in distinct || it == activeCluster }
    }

    fun parseAuxiliarySlots(raw: String?): List<CockpitGaugeMetric> {
        if (raw.isNullOrBlank()) return DEFAULT_AUXILIARY_SLOTS
        val parsed = raw.split(",")
            .mapNotNull { token ->
                CockpitGaugeMetric.entries.firstOrNull { it.name.equals(token.trim(), ignoreCase = true) }
            }
            .distinct()
            .toMutableList()

        for (fallback in CockpitGaugeMetric.entries) {
            if (parsed.size >= 4) break
            if (fallback !in parsed) parsed.add(fallback)
        }
        return parsed.take(4)
    }

    fun serializeAuxiliarySlots(slots: List<CockpitGaugeMetric>): String {
        return normalizeAuxiliarySlots(slots).joinToString(",") { it.name }
    }

    fun normalizeAuxiliarySlots(slots: List<CockpitGaugeMetric>): List<CockpitGaugeMetric> {
        val result = slots.distinct().toMutableList()
        for (fallback in DEFAULT_AUXILIARY_SLOTS + CockpitGaugeMetric.entries) {
            if (result.size >= 4) break
            if (fallback !in result) result.add(fallback)
        }
        return result.take(4)
    }

    fun assignAuxiliarySlot(
        current: List<CockpitGaugeMetric>,
        slotIndex: Int,
        metric: CockpitGaugeMetric
    ): List<CockpitGaugeMetric> {
        val list = normalizeAuxiliarySlots(current).toMutableList()
        if (slotIndex !in list.indices) return list
        val existingIndex = list.indexOf(metric)
        if (existingIndex == slotIndex) return list
        if (existingIndex >= 0) {
            val displaced = list[slotIndex]
            list[slotIndex] = metric
            list[existingIndex] = displaced
        } else {
            list[slotIndex] = metric
        }
        return list
    }

    fun moveAuxiliarySlot(
        current: List<CockpitGaugeMetric>,
        slotIndex: Int,
        delta: Int
    ): List<CockpitGaugeMetric> {
        val list = normalizeAuxiliarySlots(current).toMutableList()
        val targetIndex = slotIndex + delta
        if (slotIndex !in list.indices || targetIndex !in list.indices) return list
        val item = list[slotIndex]
        list[slotIndex] = list[targetIndex]
        list[targetIndex] = item
        return list
    }

    fun speedScaleMax(speedUnit: SpeedUnit, highSpeedScale: Boolean): Float = when {
        speedUnit == SpeedUnit.MPH && highSpeedScale -> 200f
        speedUnit == SpeedUnit.MPH -> 160f
        highSpeedScale -> 300f
        else -> 240f
    }

    fun speedTickStep(speedUnit: SpeedUnit, highSpeedScale: Boolean): Int = when {
        speedUnit == SpeedUnit.KMH && highSpeedScale -> 30
        else -> 20
    }

    fun formatTemperature(celsius: Int?, unit: TempUnit): String {
        if (celsius == null) return "—"
        return when (unit) {
            TempUnit.CELSIUS -> "$celsius °C"
            TempUnit.FAHRENHEIT -> "${((celsius * 9f / 5f) + 32f).roundToInt()} °F"
        }
    }

    fun formatDistance(distanceMeters: Double, speedUnit: SpeedUnit): String {
        val isMph = speedUnit == SpeedUnit.MPH
        val value = if (isMph) distanceMeters / 1609.34 else distanceMeters / 1000.0
        val unitLabel = if (isMph) "mi" else "km"
        return String.format(Locale.US, "%.2f %s", value, unitLabel)
    }

    fun formatDuration(durationSeconds: Long): String {
        val hours = durationSeconds / 3600
        val mins = (durationSeconds % 3600) / 60
        val secs = durationSeconds % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun formatMetricReadout(
        metric: CockpitGaugeMetric,
        settings: DriveOsSettings,
        telemetry: DrivingTelemetryState,
        obdState: ObdTelemetryState
    ): CockpitMetricReadout {
        val isMph = settings.speedUnit == SpeedUnit.MPH
        return when (metric) {
            CockpitGaugeMetric.RPM -> {
                val rpm = obdState.rpm
                val redline = settings.cockpitConfig.sportRedlineRpm
                CockpitMetricReadout(
                    metric = metric,
                    label = metric.shortLabel,
                    valueText = rpm?.let { String.format(Locale.US, "%,d", it) } ?: "—",
                    fraction = ((rpm ?: 0) / 8000f).coerceIn(0f, 1f),
                    isAlert = rpm != null && rpm >= redline,
                    isAvailable = rpm != null
                )
            }
            CockpitGaugeMetric.COOLANT_TEMP -> {
                val temp = obdState.coolantTempC
                CockpitMetricReadout(
                    metric = metric,
                    label = metric.shortLabel,
                    valueText = formatTemperature(temp, settings.tempUnit),
                    fraction = ((temp ?: 0) / 130f).coerceIn(0f, 1f),
                    isAlert = temp != null && temp > 105,
                    isAvailable = temp != null
                )
            }
            CockpitGaugeMetric.ENGINE_LOAD -> {
                val load = obdState.engineLoadPct
                CockpitMetricReadout(
                    metric = metric,
                    label = metric.shortLabel,
                    valueText = load?.let { "$it%" } ?: "—",
                    fraction = ((load ?: 0) / 100f).coerceIn(0f, 1f),
                    isAlert = load != null && load >= 90,
                    isAvailable = load != null
                )
            }
            CockpitGaugeMetric.THROTTLE -> {
                val throttle = obdState.throttlePositionPct
                CockpitMetricReadout(
                    metric = metric,
                    label = metric.shortLabel,
                    valueText = throttle?.let { "$it%" } ?: "—",
                    fraction = ((throttle ?: 0) / 100f).coerceIn(0f, 1f),
                    isAlert = false,
                    isAvailable = throttle != null
                )
            }
            CockpitGaugeMetric.BATTERY_VOLTAGE -> {
                val volts = obdState.batteryVoltage
                val lowOrHigh = volts != null && (volts < 11.8 || volts > 15.0)
                CockpitMetricReadout(
                    metric = metric,
                    label = metric.shortLabel,
                    valueText = volts?.let { String.format(Locale.US, "%.1f V", it) } ?: "—",
                    fraction = (((volts ?: 10.0) - 10.0) / 5.5).toFloat().coerceIn(0f, 1f),
                    isAlert = lowOrHigh,
                    isAvailable = volts != null
                )
            }
            CockpitGaugeMetric.INTAKE_TEMP -> {
                val intake = obdState.intakeTempC
                CockpitMetricReadout(
                    metric = metric,
                    label = metric.shortLabel,
                    valueText = formatTemperature(intake, settings.tempUnit),
                    fraction = (((intake ?: 0) + 20) / 100f).coerceIn(0f, 1f),
                    isAlert = intake != null && intake > 65,
                    isAvailable = intake != null
                )
            }
            CockpitGaugeMetric.HEADING -> {
                val hasHeading = telemetry.hasReliableHeading || telemetry.cardinalDirection != "—"
                CockpitMetricReadout(
                    metric = metric,
                    label = metric.shortLabel,
                    valueText = if (hasHeading) "${telemetry.cardinalDirection} ${telemetry.headingDegrees.roundToInt()}°" else "—",
                    fraction = (telemetry.headingDegrees / 360f).coerceIn(0f, 1f),
                    isAvailable = hasHeading
                )
            }
            CockpitGaugeMetric.ALTITUDE -> {
                val alt = telemetry.altitudeMeters
                CockpitMetricReadout(
                    metric = metric,
                    label = metric.shortLabel,
                    valueText = alt?.let {
                        if (isMph) "${(it * 3.28084).roundToInt()} ft" else "${it.roundToInt()} m"
                    } ?: "—",
                    fraction = ((alt ?: 0.0) / 2500.0).toFloat().coerceIn(0f, 1f),
                    isAvailable = alt != null
                )
            }
            CockpitGaugeMetric.TRIP_DISTANCE -> {
                CockpitMetricReadout(
                    metric = metric,
                    label = metric.shortLabel,
                    valueText = formatDistance(telemetry.tripDistanceMeters, settings.speedUnit),
                    fraction = (telemetry.tripDistanceMeters / 100_000.0).toFloat().coerceIn(0f, 1f),
                    isAvailable = true
                )
            }
            CockpitGaugeMetric.AVG_MAX_SPEED -> {
                val avg = DrivingTelemetryTracker.formatSpeed(telemetry.avgSpeedKmh, isMph)
                val max = DrivingTelemetryTracker.formatSpeed(telemetry.maxSpeedKmh, isMph)
                CockpitMetricReadout(
                    metric = metric,
                    label = metric.shortLabel,
                    valueText = "$avg / $max ${settings.speedUnit.label}",
                    fraction = (max / speedScaleMax(settings.speedUnit, settings.cockpitConfig.highSpeedScale)).coerceIn(0f, 1f),
                    isAvailable = telemetry.hasGpsFix || telemetry.maxSpeedKmh > 0.0
                )
            }
            CockpitGaugeMetric.GNSS_PRECISION -> {
                val acc = telemetry.accuracyMeters?.let { "±${it.roundToInt()}m" }
                val sats = telemetry.satelliteCount?.let { "${telemetry.satellitesUsed ?: 0}/$it" }
                val text = when {
                    acc != null && sats != null -> "$acc · $sats"
                    acc != null -> acc
                    sats != null -> "$sats sats"
                    else -> "—"
                }
                val qualityFrac = telemetry.accuracyMeters?.let { (1f - (it / 50f)).coerceIn(0.15f, 1f) } ?: 0f
                CockpitMetricReadout(
                    metric = metric,
                    label = metric.shortLabel,
                    valueText = text,
                    fraction = qualityFrac,
                    isAvailable = acc != null || sats != null
                )
            }
        }
    }
}
