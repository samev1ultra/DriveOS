package com.samev1ultra.driveos.features.gps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.samev1ultra.driveos.core.settings.CockpitConfig
import com.samev1ultra.driveos.core.settings.CockpitConfigLogic
import com.samev1ultra.driveos.core.settings.CockpitGaugeMetric
import com.samev1ultra.driveos.core.settings.DriveOsSettings
import com.samev1ultra.driveos.core.settings.LuxuryCenterMode
import com.samev1ultra.driveos.core.settings.SpeedUnit
import com.samev1ultra.driveos.core.settings.TempUnit
import com.samev1ultra.driveos.core.theme.GaugeStyle
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.ui.components.HmiHairlineHorizontal
import com.samev1ultra.driveos.ui.components.HmiSurface

private enum class CustomizerSectionTab(val label: String) {
    CLUSTER_GAUGES("Cluster & Gauges"),
    DISPLAY_UNITS("Display & Units")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CockpitCustomizationPanel(
    settings: DriveOsSettings,
    activeCluster: GaugeStyle,
    onSelectCluster: (GaugeStyle) -> Unit,
    onToggleClusterInDeck: (GaugeStyle) -> Unit,
    onUpdateCockpitConfig: ((CockpitConfig) -> CockpitConfig) -> Unit,
    onAssignAuxiliarySlot: (Int, CockpitGaugeMetric) -> Unit,
    onMoveAuxiliarySlot: (Int, Int) -> Unit,
    onSetSpeedUnit: (SpeedUnit) -> Unit,
    onSetTempUnit: (TempUnit) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSaveConfig: () -> Unit,
    onResetConfig: () -> Unit,
    modifier: Modifier = Modifier,
    compactMode: Boolean = false
) {
    val t = LocalDriveOsColors.current
    val cfg = settings.cockpitConfig
    var selectedTab by remember { mutableStateOf(CustomizerSectionTab.CLUSTER_GAUGES) }
    var editingSlotIndex by remember { mutableIntStateOf(-1) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Section Tab Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CustomizerSectionTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                Surface(
                    onClick = { selectedTab = tab },
                    shape = RoundedCornerShape(t.buttonCornerRadius),
                    color = if (selected) t.accentSoft else t.surfaceRaised,
                    border = BorderStroke(1.dp, if (selected) t.accent else t.divider),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("cockpit_tab_${tab.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) t.accent else t.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (selectedTab == CustomizerSectionTab.CLUSTER_GAUGES) {
            // 1. Active Cluster + Cluster-Specific Controls
            HmiSurface(elevated = false, contentPadding = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${activeCluster.displayName} Cluster Setup",
                        style = MaterialTheme.typography.titleMedium,
                        color = t.textPrimary
                    )
                    Text(
                        text = activeCluster.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = t.textSecondary
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GaugeStyle.entries.forEach { style ->
                            val isActive = activeCluster == style
                            FilterChip(
                                selected = isActive,
                                onClick = { onSelectCluster(style) },
                                label = { Text(style.displayName) },
                                leadingIcon = if (isActive) {
                                    { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = t.accentSoft,
                                    selectedLabelColor = t.accent,
                                    selectedLeadingIconColor = t.accent
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("cockpit_pick_cluster_${style.name.lowercase()}")
                            )
                        }
                    }

                    HmiHairlineHorizontal()

                    // Cluster-Specific Options
                    when (activeCluster) {
                        GaugeStyle.LUXURY -> {
                            CockpitSwitchRow(
                                title = "Swap Speed & RPM Dials",
                                subtitle = "Place tachometer on left and speedometer on right",
                                checked = cfg.swapPrimaryDials,
                                onCheckedChange = { checked ->
                                    onUpdateCockpitConfig { it.copy(swapPrimaryDials = checked) }
                                }
                            )
                            Text("Center Telemetry Display", style = MaterialTheme.typography.labelLarge, color = t.textPrimary)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LuxuryCenterMode.entries.forEach { mode ->
                                    val selected = cfg.luxuryCenterMode == mode
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            onUpdateCockpitConfig { it.copy(luxuryCenterMode = mode) }
                                        },
                                        label = { Text(mode.displayName) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = t.accentSoft,
                                            selectedLabelColor = t.accent
                                        ),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }

                        GaugeStyle.SPORT -> {
                            Text("Shift Redline Threshold", style = MaterialTheme.typography.labelLarge, color = t.textPrimary)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CockpitConfigLogic.REDLINE_OPTIONS.forEach { rpmVal ->
                                    val selected = cfg.sportRedlineRpm == rpmVal
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            onUpdateCockpitConfig { it.copy(sportRedlineRpm = rpmVal) }
                                        },
                                        label = { Text("$rpmVal RPM") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = t.accentSoft,
                                            selectedLabelColor = t.accent
                                        ),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }

                        GaugeStyle.MINIMAL -> {
                            CockpitSwitchRow(
                                title = "Speed Scale Ruler",
                                subtitle = "Show graduated horizon speed track under digits",
                                checked = cfg.minimalShowScaleBar,
                                onCheckedChange = { checked ->
                                    onUpdateCockpitConfig { it.copy(minimalShowScaleBar = checked) }
                                }
                            )
                            CockpitSwitchRow(
                                title = "Secondary Telemetry Footer",
                                subtitle = "Display heading, trip distance, and auxiliary stats",
                                checked = cfg.minimalShowExtraTelemetry,
                                onCheckedChange = { checked ->
                                    onUpdateCockpitConfig { it.copy(minimalShowExtraTelemetry = checked) }
                                }
                            )
                        }

                        GaugeStyle.EXECUTIVE -> {
                            CockpitSwitchRow(
                                title = "Swap Speed & RPM Dials",
                                subtitle = "Place tachometer on left and speedometer on right",
                                checked = cfg.swapPrimaryDials,
                                onCheckedChange = { checked ->
                                    onUpdateCockpitConfig { it.copy(swapPrimaryDials = checked) }
                                }
                            )
                            CockpitSwitchRow(
                                title = "GNSS Coordinates & Satellites",
                                subtitle = "Display precision coordinates, satellites, and accuracy",
                                checked = cfg.execShowGnssMatrix,
                                onCheckedChange = { checked ->
                                    onUpdateCockpitConfig { it.copy(execShowGnssMatrix = checked) }
                                }
                            )
                            CockpitSwitchRow(
                                title = "Auxiliary ECU Matrix",
                                subtitle = "Display the 4 configured gauge metrics below the dials",
                                checked = cfg.execShowEcuMatrix,
                                onCheckedChange = { checked ->
                                    onUpdateCockpitConfig { it.copy(execShowEcuMatrix = checked) }
                                }
                            )
                        }
                    }
                }
            }

            // 2. Auxiliary Gauge Slots Arrangement
            HmiSurface(elevated = false, contentPadding = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Gauge Slots & Arrangement", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
                            Text(
                                "Assign and reorder live GPS & OBD2 gauges across bar and matrix slots.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = t.textSecondary
                            )
                        }
                        if (activeCluster == GaugeStyle.LUXURY || activeCluster == GaugeStyle.EXECUTIVE) {
                            IconButton(
                                onClick = {
                                    onUpdateCockpitConfig { it.copy(swapPrimaryDials = !it.swapPrimaryDials) }
                                }
                            ) {
                                Icon(Icons.Outlined.SwapHoriz, contentDescription = "Swap primary dials", tint = t.accent)
                            }
                        }
                    }

                    cfg.auxiliarySlots.forEachIndexed { index, metric ->
                        Surface(
                            onClick = { editingSlotIndex = index },
                            shape = RoundedCornerShape(t.buttonCornerRadius),
                            color = t.bgSecondary,
                            border = BorderStroke(1.dp, t.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("cockpit_aux_slot_$index")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Slot ${index + 1} · ${metric.displayName}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = t.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (metric.requiresObd) "OBD2 Live ECU · Tap to change" else "GPS / Vehicle Sensor · Tap to change",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = t.textMuted
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onMoveAuxiliarySlot(index, -1) },
                                        enabled = index > 0
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                            contentDescription = "Move slot earlier",
                                            tint = if (index > 0) t.textPrimary else t.textMuted
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveAuxiliarySlot(index, +1) },
                                        enabled = index < cfg.auxiliarySlots.lastIndex
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                            contentDescription = "Move slot later",
                                            tint = if (index < cfg.auxiliarySlots.lastIndex) t.textPrimary else t.textMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // TAB 2: Display, Driving Info Visibility & Units
            HmiSurface(elevated = false, contentPadding = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Visible Gauges & Driving Information", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
                    CockpitSwitchRow(
                        title = "RPM / Tachometer Gauge",
                        subtitle = "Show live OBD2 engine RPM dial & readout",
                        checked = cfg.showRpmGauge,
                        onCheckedChange = { checked -> onUpdateCockpitConfig { it.copy(showRpmGauge = checked) } }
                    )
                    CockpitSwitchRow(
                        title = "Temperature Gauges",
                        subtitle = "Show coolant and intake temperature metrics",
                        checked = cfg.showTempGauge,
                        onCheckedChange = { checked -> onUpdateCockpitConfig { it.copy(showTempGauge = checked) } }
                    )
                    CockpitSwitchRow(
                        title = "Compass & Heading",
                        subtitle = "Show cardinal bearing and degrees",
                        checked = cfg.showCompass,
                        onCheckedChange = { checked -> onUpdateCockpitConfig { it.copy(showCompass = checked) } }
                    )
                    CockpitSwitchRow(
                        title = "Trip Telemetry Strip",
                        subtitle = "Display live trip distance, duration, average, and peak speed",
                        checked = cfg.showTripBar,
                        onCheckedChange = { checked -> onUpdateCockpitConfig { it.copy(showTripBar = checked) } }
                    )
                    CockpitSwitchRow(
                        title = "GNSS & Satellite Lock",
                        subtitle = "Show GPS lock status and accuracy",
                        checked = cfg.showGnssStatus,
                        onCheckedChange = { checked -> onUpdateCockpitConfig { it.copy(showGnssStatus = checked) } }
                    )
                    CockpitSwitchRow(
                        title = "Cockpit Clock",
                        subtitle = "Show discreet digital clock in full-screen Cockpit Mode",
                        checked = cfg.showClock,
                        onCheckedChange = { checked -> onUpdateCockpitConfig { it.copy(showClock = checked) } }
                    )
                }
            }

            HmiSurface(elevated = false, contentPadding = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Units & Scale Preferences", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)

                    Text("Speed Unit", style = MaterialTheme.typography.labelLarge, color = t.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SpeedUnit.entries.forEach { unit ->
                            val selected = settings.speedUnit == unit
                            FilterChip(
                                selected = selected,
                                onClick = { onSetSpeedUnit(unit) },
                                label = { Text(unit.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = t.accentSoft,
                                    selectedLabelColor = t.accent
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    Text("Temperature Unit", style = MaterialTheme.typography.labelLarge, color = t.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TempUnit.entries.forEach { unit ->
                            val selected = settings.tempUnit == unit
                            FilterChip(
                                selected = selected,
                                onClick = { onSetTempUnit(unit) },
                                label = { Text(unit.symbol) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = t.accentSoft,
                                    selectedLabelColor = t.accent
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    Text("Speedometer Dial Range", style = MaterialTheme.typography.labelLarge, color = t.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val stdLabel = if (settings.speedUnit == SpeedUnit.MPH) "0–160 MPH" else "0–240 KM/H"
                        val highLabel = if (settings.speedUnit == SpeedUnit.MPH) "0–200 MPH" else "0–300 KM/H"
                        FilterChip(
                            selected = !cfg.highSpeedScale,
                            onClick = { onUpdateCockpitConfig { it.copy(highSpeedScale = false) } },
                            label = { Text(stdLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = t.accentSoft,
                                selectedLabelColor = t.accent
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                        FilterChip(
                            selected = cfg.highSpeedScale,
                            onClick = { onUpdateCockpitConfig { it.copy(highSpeedScale = true) } },
                            label = { Text(highLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = t.accentSoft,
                                selectedLabelColor = t.accent
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }

                    HmiHairlineHorizontal()

                    Text("Cockpit Swipe Deck Layouts", style = MaterialTheme.typography.labelLarge, color = t.textPrimary)
                    Text(
                        "Choose which clusters appear when swiping horizontally in Cockpit Mode.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = t.textSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GaugeStyle.entries.forEach { cluster ->
                            val enabled = cluster in cfg.enabledClusters
                            FilterChip(
                                selected = enabled,
                                onClick = { onToggleClusterInDeck(cluster) },
                                label = { Text(cluster.displayName) },
                                leadingIcon = if (enabled) {
                                    { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = t.accentSoft,
                                    selectedLabelColor = t.accent,
                                    selectedLeadingIconColor = t.accent
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    if (!compactMode) {
                        HmiHairlineHorizontal()
                        CockpitSwitchRow(
                            title = "Keep Screen Awake",
                            subtitle = "Prevent headunit display sleep during active driving",
                            checked = settings.keepScreenOn,
                            onCheckedChange = onSetKeepScreenOn
                        )
                    }
                }
            }
        }

        // Save & Reset Footer Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onResetConfig,
                shape = RoundedCornerShape(t.buttonCornerRadius),
                border = BorderStroke(1.dp, t.divider),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("cockpit_reset_config_btn")
            ) {
                Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset Defaults", maxLines = 1)
            }

            Button(
                onClick = onSaveConfig,
                shape = RoundedCornerShape(t.buttonCornerRadius),
                colors = ButtonDefaults.buttonColors(
                    containerColor = t.accent,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("cockpit_save_config_btn")
            ) {
                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Configuration", maxLines = 1)
            }
        }
    }

    if (editingSlotIndex in cfg.auxiliarySlots.indices) {
        val currentMetric = cfg.auxiliarySlots[editingSlotIndex]
        AlertDialog(
            onDismissRequest = { editingSlotIndex = -1 },
            containerColor = t.surfaceElevated,
            titleContentColor = t.textPrimary,
            textContentColor = t.textSecondary,
            title = { Text("Select Gauge for Slot ${editingSlotIndex + 1}") },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CockpitGaugeMetric.entries.forEach { metric ->
                        val selected = metric == currentMetric
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onAssignAuxiliarySlot(editingSlotIndex, metric)
                                editingSlotIndex = -1
                            },
                            label = { Text(metric.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = t.accentSoft,
                                selectedLabelColor = t.accent
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { editingSlotIndex = -1 }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun CockpitSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val t = LocalDriveOsColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = t.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
