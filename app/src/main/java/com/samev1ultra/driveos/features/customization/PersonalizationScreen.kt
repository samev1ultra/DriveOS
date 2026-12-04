package com.samev1ultra.driveos.features.customization

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samev1ultra.driveos.core.settings.DriveOsSettings
import com.samev1ultra.driveos.core.theme.AmbientColor
import com.samev1ultra.driveos.core.theme.AppearanceMode
import com.samev1ultra.driveos.core.theme.DriveOsVisualTheme
import com.samev1ultra.driveos.core.theme.EffectiveDisplayMode
import com.samev1ultra.driveos.core.theme.EurostileFamily
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.core.theme.buildDriveOsTokens
import com.samev1ultra.driveos.ui.components.HmiHairlineHorizontal
import com.samev1ultra.driveos.ui.components.HmiSectionTitle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PersonalizationScreen(
    settings: DriveOsSettings,
    effectiveDisplayMode: EffectiveDisplayMode,
    onSelectAppearance: (AppearanceMode) -> Unit,
    onSelectTheme: (DriveOsVisualTheme) -> Unit,
    onSelectAccentOverride: (AmbientColor?) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isTablet = maxWidth >= 760.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = if (isTablet) 28.dp else 20.dp,
                    vertical = if (isTablet) 20.dp else 16.dp
                )
        ) {
            AppearanceSettingsContent(
                settings = settings,
                effectiveDisplayMode = effectiveDisplayMode,
                onSelectAppearance = onSelectAppearance,
                onSelectTheme = onSelectTheme,
                onSelectAccentOverride = onSelectAccentOverride,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceSettingsContent(
    settings: DriveOsSettings,
    effectiveDisplayMode: EffectiveDisplayMode,
    onSelectAppearance: (AppearanceMode) -> Unit,
    onSelectTheme: (DriveOsVisualTheme) -> Unit,
    onSelectAccentOverride: (AmbientColor?) -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // 1. DISPLAY MODE
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HmiSectionTitle(
                title = "Display Mode",
                subtitle = if (settings.appearanceMode == AppearanceMode.AUTOMATIC) {
                    "Automatic is currently using ${effectiveDisplayMode.displayName} mode"
                } else {
                    "Switch between Light, Dark, reduced-glare Night, or Automatic"
                }
            )

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val fourColumn = maxWidth >= 540.dp
                if (fourColumn) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppearanceMode.entries.forEach { mode ->
                            DisplayModeOptionCard(
                                mode = mode,
                                selected = settings.appearanceMode == mode,
                                effectiveMode = effectiveDisplayMode,
                                onClick = { onSelectAppearance(mode) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppearanceMode.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { mode ->
                                    DisplayModeOptionCard(
                                        mode = mode,
                                        selected = settings.appearanceMode == mode,
                                        effectiveMode = effectiveDisplayMode,
                                        onClick = { onSelectAppearance(mode) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        HmiHairlineHorizontal()

        // 2. VISUAL STYLE
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HmiSectionTitle(
                title = "Visual Style",
                subtitle = "Preset cockpit theme, surface finish, typography, and gauge character"
            )

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val twoColumns = maxWidth >= 460.dp
                if (twoColumns) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DriveOsVisualTheme.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { style ->
                                    VisualStylePresetCard(
                                        style = style,
                                        selected = settings.visualTheme == style,
                                        effectiveDisplayMode = effectiveDisplayMode,
                                        accentOverride = settings.accentOverride,
                                        onClick = { onSelectTheme(style) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DriveOsVisualTheme.entries.forEach { style ->
                            VisualStylePresetCard(
                                style = style,
                                selected = settings.visualTheme == style,
                                effectiveDisplayMode = effectiveDisplayMode,
                                accentOverride = settings.accentOverride,
                                onClick = { onSelectTheme(style) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        HmiHairlineHorizontal()

        // 3. ACCENT COLOR
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HmiSectionTitle(
                title = "Accent Color",
                subtitle = if (settings.accentOverride == null) {
                    "Using ${settings.visualTheme.displayName} preset default (${settings.visualTheme.defaultAccent.displayName})"
                } else {
                    "Custom override: ${settings.accentOverride.displayName}"
                }
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PresetDefaultAccentPill(
                    defaultAccent = settings.visualTheme.defaultAccent,
                    effectiveDisplayMode = effectiveDisplayMode,
                    selected = settings.accentOverride == null,
                    onClick = { onSelectAccentOverride(null) }
                )

                AmbientColor.entries.forEach { accentColor ->
                    AccentColorSwatchChip(
                        accentColor = accentColor,
                        effectiveDisplayMode = effectiveDisplayMode,
                        selected = settings.accentOverride == accentColor,
                        onClick = {
                            if (settings.accentOverride == accentColor) {
                                onSelectAccentOverride(null)
                            } else {
                                onSelectAccentOverride(accentColor)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DisplayModeOptionCard(
    mode: AppearanceMode,
    selected: Boolean,
    effectiveMode: EffectiveDisplayMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    val shape = RoundedCornerShape(t.cardCornerRadius)
    val icon: ImageVector = when (mode) {
        AppearanceMode.LIGHT -> Icons.Outlined.WbSunny
        AppearanceMode.DARK -> Icons.Outlined.DarkMode
        AppearanceMode.NIGHT -> Icons.Outlined.Bedtime
        AppearanceMode.AUTOMATIC -> Icons.Outlined.BrightnessAuto
    }
    val subLabel = when (mode) {
        AppearanceMode.LIGHT -> "Daytime"
        AppearanceMode.DARK -> "Cockpit dark"
        AppearanceMode.NIGHT -> "Low glare"
        AppearanceMode.AUTOMATIC -> if (selected) "Now: ${effectiveMode.displayName}" else "Auto signal"
    }

    Surface(
        onClick = onClick,
        shape = shape,
        color = if (selected) t.surfaceElevated else t.surfaceRaised,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) t.accent else t.divider
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("appearance_mode_${mode.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = mode.displayName,
                    tint = if (selected) t.accent else t.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = "Selected",
                        tint = t.accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = mode.displayName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = t.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) t.accent else t.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun VisualStylePresetCard(
    style: DriveOsVisualTheme,
    selected: Boolean,
    effectiveDisplayMode: EffectiveDisplayMode,
    accentOverride: AmbientColor?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    val shape = RoundedCornerShape(t.cardCornerRadius)

    Surface(
        onClick = onClick,
        shape = shape,
        color = if (selected) t.surfaceElevated else t.surfaceRaised,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) t.accent else t.divider
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("visual_style_${style.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VisualStyleMiniPreview(
                style = style,
                effectiveDisplayMode = effectiveDisplayMode,
                accentOverride = accentOverride
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = style.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = t.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val defaultColor = style.defaultAccent.accentFor(effectiveDisplayMode)
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(defaultColor)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = style.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = t.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (selected) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = "Selected",
                        tint = t.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun VisualStyleMiniPreview(
    style: DriveOsVisualTheme,
    effectiveDisplayMode: EffectiveDisplayMode,
    accentOverride: AmbientColor?
) {
    val previewTokens = remember(style, effectiveDisplayMode, accentOverride) {
        buildDriveOsTokens(
            visualTheme = style,
            effectiveMode = effectiveDisplayMode,
            accentOverride = accentOverride
        )
    }
    val previewShape = RoundedCornerShape(previewTokens.cardCornerRadius)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp)
            .clip(previewShape)
            .background(
                Brush.horizontalGradient(
                    listOf(previewTokens.bgObsidian, previewTokens.bgSecondary)
                )
            )
            .border(1.dp, previewTokens.divider, previewShape)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Miniature automotive dial reflecting style bezel, accent, and redline character
            Box(
                modifier = Modifier.size(58.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension * 0.45f

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(previewTokens.dialFaceCenter, previewTokens.dialFaceEdge),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )

                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(previewTokens.dialBezelHighlight, previewTokens.dialBezelShadow),
                            start = Offset(center.x - radius, center.y - radius),
                            end = Offset(center.x + radius, center.y + radius)
                        ),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )

                    val arcR = radius * 0.78f
                    drawArc(
                        color = previewTokens.divider.copy(alpha = 0.65f),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = Offset(center.x - arcR, center.y - arcR),
                        size = Size(arcR * 2f, arcR * 2f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                    val sweepFrac = when (style) {
                        DriveOsVisualTheme.SPORT -> 0.72f
                        DriveOsVisualTheme.LUXURY -> 0.54f
                        DriveOsVisualTheme.CLASSIC -> 0.58f
                        DriveOsVisualTheme.MODERN -> 0.64f
                    }
                    drawArc(
                        color = previewTokens.accent,
                        startAngle = 135f,
                        sweepAngle = 270f * sweepFrac,
                        useCenter = false,
                        topLeft = Offset(center.x - arcR, center.y - arcR),
                        size = Size(arcR * 2f, arcR * 2f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Style tick detail & redline accent
                    for (i in 0..8) {
                        val f = i / 8f
                        val rad = (135f + 270f * f) * (PI / 180.0)
                        val tickColor = if (f >= 0.80f) {
                            previewTokens.dialRedlineColor
                        } else {
                            previewTokens.dialNumeralColor.copy(alpha = 0.75f)
                        }
                        drawLine(
                            color = tickColor,
                            start = Offset(
                                center.x + (cos(rad) * radius * 0.64f).toFloat(),
                                center.y + (sin(rad) * radius * 0.64f).toFloat()
                            ),
                            end = Offset(
                                center.x + (cos(rad) * radius * 0.88f).toFloat(),
                                center.y + (sin(rad) * radius * 0.88f).toFloat()
                            ),
                            strokeWidth = if (style == DriveOsVisualTheme.MODERN) 1.dp.toPx() else 1.4.dp.toPx()
                        )
                    }

                    // Needle for Classic & Sport; crisp arc dot for Modern/Luxury
                    if (style == DriveOsVisualTheme.SPORT || style == DriveOsVisualTheme.CLASSIC) {
                        val needleRad = (135f + 270f * sweepFrac) * (PI / 180.0)
                        drawLine(
                            color = previewTokens.needleCoreColor,
                            start = center,
                            end = Offset(
                                center.x + (cos(needleRad) * radius * 0.76f).toFloat(),
                                center.y + (sin(needleRad) * radius * 0.76f).toFloat()
                            ),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = previewTokens.dialNumeralColor,
                            radius = 3.dp.toPx(),
                            center = center
                        )
                    }
                }
                if (style == DriveOsVisualTheme.LUXURY || style == DriveOsVisualTheme.MODERN) {
                    Text(
                        text = if (style == DriveOsVisualTheme.LUXURY) "88" else "96",
                        fontFamily = EurostileFamily,
                        fontSize = 11.sp,
                        color = previewTokens.textPrimary,
                        maxLines = 1
                    )
                }
            }

            // Miniature cockpit surface preview strip
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = style.displayName.uppercase(),
                        fontFamily = EurostileFamily,
                        fontSize = 9.sp,
                        color = previewTokens.accent,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(previewTokens.accentSoft)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (effectiveDisplayMode == EffectiveDisplayMode.NIGHT) "NIGHT" else if (effectiveDisplayMode == EffectiveDisplayMode.LIGHT) "DAY" else "DARK",
                            fontSize = 8.sp,
                            color = previewTokens.textPrimary,
                            maxLines = 1
                        )
                    }
                }

                // Mini card bar showing surfaceRaised & accent bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(RoundedCornerShape((previewTokens.cardCornerRadius.value * 0.55f).dp))
                        .background(previewTokens.surfaceRaised)
                        .border(
                            0.8.dp,
                            previewTokens.divider,
                            RoundedCornerShape((previewTokens.cardCornerRadius.value * 0.55f).dp)
                        )
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(previewTokens.accent)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(previewTokens.divider)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.65f)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(previewTokens.accent)
                            )
                        }
                    }
                }

                // Subtle secondary surface detail line
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(previewTokens.textMuted.copy(alpha = 0.45f))
                )
            }
        }
    }
}

@Composable
private fun PresetDefaultAccentPill(
    defaultAccent: AmbientColor,
    effectiveDisplayMode: EffectiveDisplayMode,
    selected: Boolean,
    onClick: () -> Unit
) {
    val t = LocalDriveOsColors.current
    val shape = RoundedCornerShape(t.buttonCornerRadius)
    val swatchColor = defaultAccent.accentFor(effectiveDisplayMode)

    Surface(
        onClick = onClick,
        shape = shape,
        color = if (selected) t.surfaceElevated else t.surfaceRaised,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) t.accent else t.divider
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("accent_preset_default")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(1.5.dp, t.textPrimary.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = defaultAccent.onAccentFor(effectiveDisplayMode),
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = "Preset Default",
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) t.accent else t.textPrimary,
                maxLines = 1
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = "Selected",
                    tint = t.accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun AccentColorSwatchChip(
    accentColor: AmbientColor,
    effectiveDisplayMode: EffectiveDisplayMode,
    selected: Boolean,
    onClick: () -> Unit
) {
    val t = LocalDriveOsColors.current
    val shape = RoundedCornerShape(t.buttonCornerRadius)
    val swatch = accentColor.accentFor(effectiveDisplayMode)
    val onSwatch = accentColor.onAccentFor(effectiveDisplayMode)

    Surface(
        onClick = onClick,
        shape = shape,
        color = if (selected) t.surfaceElevated else t.surfaceRaised,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) swatch else t.divider
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("accent_color_${accentColor.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(swatch)
                    .then(
                        if (selected) Modifier.border(1.5.dp, t.textPrimary, CircleShape)
                        else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = accentColor.displayName,
                        tint = onSwatch,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Text(
                text = accentColor.displayName,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) swatch else t.textPrimary,
                maxLines = 1
            )
        }
    }
}
