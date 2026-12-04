package com.samev1ultra.driveos.features.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.samev1ultra.driveos.core.settings.DriveOsSettings
import com.samev1ultra.driveos.core.settings.SpeedUnit
import com.samev1ultra.driveos.core.theme.HomeInstrumentStyle
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.ui.components.AutomotiveSpeedDial
import com.samev1ultra.driveos.ui.components.HmiSectionTitle
import com.samev1ultra.driveos.ui.components.MinimalHomeSpeedGauge
import com.samev1ultra.driveos.ui.components.SportBarHomeSpeedGauge

@Composable
fun InstrumentDisplaySettingsScreen(
    settings: DriveOsSettings,
    onSelectStyle: (HomeInstrumentStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val isMph = settings.speedUnit == SpeedUnit.MPH
    val previewSpeed = if (isMph) 52f else 84f
    val previewMaxScale = if (isMph) 160f else 240f
    val previewCenterText = if (isMph) "52" else "84"
    val previewUnit = settings.speedUnit.label
    val previewCompass = "NW · 315°"

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wideThreeColumn = maxWidth >= 820.dp

        if (wideThreeColumn) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    HmiSectionTitle(
                        title = "Home Instrument Display",
                        subtitle = "Choose the speedometer design shown on the Home cockpit"
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        HomeInstrumentStyle.entries.forEach { style ->
                            InstrumentStyleOptionCard(
                                style = style,
                                isSelected = settings.homeInstrumentStyle == style,
                                previewSpeed = previewSpeed,
                                previewMaxScale = previewMaxScale,
                                previewUnit = previewUnit,
                                previewCenterText = previewCenterText,
                                previewCompass = previewCompass,
                                compactCard = true,
                                onClick = { onSelectStyle(style) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    HmiSectionTitle(
                        title = "Home Instrument Display",
                        subtitle = "Choose the speedometer design shown on the Home cockpit"
                    )
                }
                items(HomeInstrumentStyle.entries, key = { it.name }) { style ->
                    InstrumentStyleOptionCard(
                        style = style,
                        isSelected = settings.homeInstrumentStyle == style,
                        previewSpeed = previewSpeed,
                        previewMaxScale = previewMaxScale,
                        previewUnit = previewUnit,
                        previewCenterText = previewCenterText,
                        previewCompass = previewCompass,
                        compactCard = false,
                        onClick = { onSelectStyle(style) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun InstrumentStyleOptionCard(
    style: HomeInstrumentStyle,
    isSelected: Boolean,
    previewSpeed: Float,
    previewMaxScale: Float,
    previewUnit: String,
    previewCenterText: String,
    previewCompass: String,
    compactCard: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    val shape = RoundedCornerShape(t.cardCornerRadius)

    Surface(
        onClick = onClick,
        shape = shape,
        color = if (isSelected) t.surfaceElevated else t.surfaceRaised,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) t.accent else t.divider
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("instrument_style_${style.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = style.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = t.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (style == HomeInstrumentStyle.CLASSIC_CIRCULAR) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(t.bgSecondary)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Default",
                                style = MaterialTheme.typography.labelSmall,
                                color = t.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (isSelected) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = "Selected",
                            tint = t.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Active",
                            style = MaterialTheme.typography.labelLarge,
                            color = t.accent
                        )
                    }
                }
            }

            // Live visual preview of the selected cluster style
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compactCard) 196.dp else 190.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(t.bgObsidian.copy(alpha = 0.85f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                when (style) {
                    HomeInstrumentStyle.MINIMAL -> MinimalHomeSpeedGauge(
                        speedValue = previewSpeed,
                        maxScale = previewMaxScale,
                        unitLabel = previewUnit,
                        centerDisplay = previewCenterText,
                        statusSubtitle = previewCompass,
                        size = 166.dp
                    )
                    HomeInstrumentStyle.CLASSIC_CIRCULAR -> AutomotiveSpeedDial(
                        speedValue = previewSpeed,
                        maxScale = previewMaxScale,
                        unitLabel = previewUnit,
                        centerDisplay = previewCenterText,
                        statusSubtitle = previewCompass,
                        size = 166.dp
                    )
                    HomeInstrumentStyle.SPORT_BAR -> SportBarHomeSpeedGauge(
                        speedValue = previewSpeed,
                        maxScale = previewMaxScale,
                        unitLabel = previewUnit,
                        centerDisplay = previewCenterText,
                        statusSubtitle = previewCompass,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 320.dp)
                            .height(148.dp)
                    )
                }
            }

            Text(
                text = style.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = t.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
