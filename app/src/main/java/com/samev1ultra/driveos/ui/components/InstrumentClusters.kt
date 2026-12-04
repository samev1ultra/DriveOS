package com.samev1ultra.driveos.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.samev1ultra.driveos.core.theme.EurostileFamily
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val SpeedNeedleSpringSpec = spring<Float>(
    dampingRatio = 0.82f,
    stiffness = 115f,
    visibilityThreshold = 0.0005f
)

private val TachNeedleSpringSpec = spring<Float>(
    dampingRatio = 0.80f,
    stiffness = 150f,
    visibilityThreshold = 0.0005f
)

private val NeedleEdgeWhite = Color(0xFFF3F6FA)

/**
 * Factory-grade OEM speedometer dial with 3-layer CNC machined metallic bezel,
 * balanced 270-degree sweep (135° to 405°), Eurostile perimeter speed numerals,
 * crimson high-speed zone, double inner concentric ladder track, recessed center TFT core,
 * and white-rimmed illuminated red needle sweeping around the center core.
 * Zero logos, horses, icons, or images inside the dial.
 */
@Composable
fun AutomotiveSpeedDial(
    speedValue: Float,
    maxScale: Float,
    unitLabel: String,
    centerDisplay: String,
    statusSubtitle: String,
    modifier: Modifier = Modifier,
    size: Dp = 230.dp,
    tickStep: Int = 20,
    isUnavailable: Boolean = false
) {
    val t = LocalDriveOsColors.current
    val context = LocalContext.current
    val targetProgress = if (isUnavailable) 0f else (speedValue / maxScale.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val needleAnim = remember { Animatable(targetProgress) }
    val needleOuterPath = remember { Path() }
    val needleCorePath = remember { Path() }
    val needleCollarPath = remember { Path() }

    LaunchedEffect(targetProgress) {
        needleAnim.animateTo(
            targetValue = targetProgress,
            animationSpec = SpeedNeedleSpringSpec
        )
    }

    val eurostileTypeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.michroma)
            ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    val primaryNumeralColor = t.dialNumeralColor
    val redlineColor = t.dialRedlineColor
    val labelPaint = remember(primaryNumeralColor, eurostileTypeface) {
        Paint().apply {
            isAntiAlias = true
            color = primaryNumeralColor.toArgb()
            textAlign = Paint.Align.CENTER
            typeface = eurostileTypeface
            isFakeBoldText = true
        }
    }

    val redNumeralPaint = remember(redlineColor, eurostileTypeface) {
        Paint().apply {
            isAntiAlias = true
            color = redlineColor.toArgb()
            textAlign = Paint.Align.CENTER
            typeface = eurostileTypeface
            isFakeBoldText = true
        }
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val animProgress = needleAnim.value.coerceIn(0f, 1f)
            val dim = this.size.minDimension
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerRadius = dim * 0.484f
            val bezelStepRadius = dim * 0.462f
            val tickOuterRadius = dim * 0.452f
            val tickMajorInnerRadius = dim * 0.400f
            val tickMidInnerRadius = dim * 0.418f
            val tickMinorInnerRadius = dim * 0.432f
            val activeTrackRadius = dim * 0.414f
            val numeralRadius = dim * 0.340f
            val ladderOuterRadius = dim * 0.264f
            val ladderInnerRadius = dim * 0.248f
            val tftCoreRadius = dim * 0.236f

            drawOemBezelAndFace(
                center = center,
                outerRadius = outerRadius,
                bezelStepRadius = bezelStepRadius,
                isDark = t.isDark,
                faceCenter = t.dialFaceCenter,
                faceEdge = t.dialFaceEdge,
                bezelHighlight = t.dialBezelHighlight,
                bezelShadow = t.dialBezelShadow,
                innerLip = t.divider
            )

            // Subtle OEM active sweep track hugging inside the tick marks
            if (!isUnavailable && animProgress > 0.004f) {
                val trackColor = if (animProgress >= 0.80f) redlineColor else t.accent
                drawArc(
                    color = trackColor.copy(alpha = 0.16f),
                    startAngle = 135f,
                    sweepAngle = 270f * animProgress,
                    useCenter = false,
                    topLeft = Offset(center.x - activeTrackRadius, center.y - activeTrackRadius),
                    size = Size(activeTrackRadius * 2f, activeTrackRadius * 2f),
                    style = Stroke(width = (dim * 0.032f).coerceAtLeast(4f), cap = StrokeCap.Butt)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to trackColor.copy(alpha = 0.25f),
                        0.75f to trackColor.copy(alpha = 0.90f),
                        1.0f to trackColor
                    ),
                    startAngle = 135f,
                    sweepAngle = 270f * animProgress,
                    useCenter = false,
                    topLeft = Offset(center.x - tickOuterRadius, center.y - tickOuterRadius),
                    size = Size(tickOuterRadius * 2f, tickOuterRadius * 2f),
                    style = Stroke(width = (dim * 0.008f).coerceAtLeast(1.8f), cap = StrokeCap.Butt)
                )
            }

            // Inner concentric double-arc ladder track framing the central TFT core
            drawOemInnerLadderTrack(
                center = center,
                ladderOuterRadius = ladderOuterRadius,
                ladderInnerRadius = ladderInnerRadius,
                startAngleDeg = 135f,
                sweepAngleDeg = 270f,
                lineColor = primaryNumeralColor.copy(alpha = 0.60f)
            )

            // Graduated speed scale ticks & Eurostile numerals (135° to 405°)
            val majorCount = (maxScale / tickStep).toInt().coerceAtLeast(4)
            val subdivisions = 4
            val totalSteps = majorCount * subdivisions
            val numeralScale = if (maxScale > 180f) 0.039f else 0.046f
            labelPaint.textSize = dim * numeralScale
            redNumeralPaint.textSize = dim * numeralScale

            for (i in 0..totalSteps) {
                val frac = i.toFloat() / totalSteps.toFloat()
                val angleDeg = 135f + 270f * frac
                val rad = angleDeg * (PI / 180.0)
                val isMajor = i % subdivisions == 0
                val isMid = !isMajor && i % 2 == 0
                val isRedZone = frac >= 0.80f
                val passedByNeedle = !isUnavailable && frac <= animProgress + 0.003f

                val rInner = when {
                    isMajor -> tickMajorInnerRadius
                    isMid -> tickMidInnerRadius
                    else -> tickMinorInnerRadius
                }

                val tickColor = when {
                    isRedZone && isMajor -> redlineColor
                    isRedZone -> redlineColor.copy(alpha = 0.82f)
                    passedByNeedle && isMajor -> primaryNumeralColor
                    isMajor -> primaryNumeralColor.copy(alpha = 0.88f)
                    isMid -> primaryNumeralColor.copy(alpha = 0.56f)
                    else -> primaryNumeralColor.copy(alpha = 0.30f)
                }

                drawLine(
                    color = tickColor,
                    start = Offset(
                        center.x + (cos(rad) * rInner).toFloat(),
                        center.y + (sin(rad) * rInner).toFloat()
                    ),
                    end = Offset(
                        center.x + (cos(rad) * tickOuterRadius).toFloat(),
                        center.y + (sin(rad) * tickOuterRadius).toFloat()
                    ),
                    strokeWidth = when {
                        isMajor -> (dim * 0.0085f).coerceAtLeast(2.2f)
                        isMid -> (dim * 0.0050f).coerceAtLeast(1.4f)
                        else -> (dim * 0.0035f).coerceAtLeast(1.0f)
                    }
                )

                if (isMajor) {
                    val valueLabel = ((frac * maxScale).toInt()).toString()
                    val tx = center.x + (cos(rad) * numeralRadius).toFloat()
                    val ty = center.y + (sin(rad) * numeralRadius).toFloat() + (labelPaint.textSize * 0.35f)
                    drawContext.canvas.nativeCanvas.drawText(
                        valueLabel,
                        tx,
                        ty,
                        if (isRedZone) redNumeralPaint else labelPaint
                    )
                }
            }

            // Recessed central TFT glass core (cleanly isolates digital readout from sweeping needle)
            drawOemCenterTftCore(
                center = center,
                tftCoreRadius = tftCoreRadius,
                isDark = t.isDark,
                accentColor = t.accent,
                coreCenter = t.dialFaceCenter,
                coreEdge = t.dialFaceEdge,
                rimHighlight = t.dialBezelHighlight,
                rimShadow = t.dialBezelShadow
            )

            // Reference-inspired white-rimmed illuminated red needle sweeping outside the TFT collar
            drawOemCollarNeedle(
                needleOuterPath = needleOuterPath,
                needleCorePath = needleCorePath,
                needleCollarPath = needleCollarPath,
                center = center,
                dim = dim,
                collarInnerRadius = tftCoreRadius * 0.94f,
                bladeStartRadius = tftCoreRadius * 1.03f,
                tipRadius = tickOuterRadius - dim * 0.010f,
                angleDeg = 135f + 270f * animProgress,
                needleCoreColor = t.needleCoreColor,
                needleEdgeColor = if (t.isDark) NeedleEdgeWhite else t.surfaceRaised,
                collarColor = if (t.isDark) t.surfaceElevated else t.dialBezelShadow
            )
        }

        // Hero digital Eurostile speed readout centered inside the recessed TFT glass core
        Column(
            modifier = Modifier.size(size * 0.43f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = unitLabel.uppercase(),
                fontFamily = EurostileFamily,
                fontSize = (size.value * 0.042f).coerceIn(7.5f, 11.5f).sp,
                color = t.accent,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = centerDisplay,
                fontFamily = EurostileFamily,
                fontSize = (size.value * 0.145f).coerceIn(22f, 44f).sp,
                lineHeight = (size.value * 0.155f).coerceIn(24f, 46f).sp,
                color = if (isUnavailable) t.textMuted else t.textPrimary,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
            )
        }

        // Clean OEM bottom status bridge centered in the open 45°..135° arc
        if (statusSubtitle.isNotBlank()) {
            Box(
                modifier = Modifier
                    .offset(y = size * 0.365f)
                    .clip(RoundedCornerShape(50))
                    .background(t.surfaceRaised.copy(alpha = 0.94f))
                    .border(
                        width = 0.8.dp,
                        color = t.divider.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(50)
                    )
                    .padding(horizontal = (size.value * 0.045f).dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = statusSubtitle,
                    fontFamily = EurostileFamily,
                    fontSize = (size.value * 0.036f).coerceIn(7.5f, 10.5f).sp,
                    color = if (isUnavailable) t.textMuted else t.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

internal fun computeSpeedGaugeProgress(
    speedValue: Float,
    maxScale: Float,
    isUnavailable: Boolean
): Float {
    if (isUnavailable || maxScale <= 0f) return 0f
    return (speedValue / maxScale).coerceIn(0f, 1f)
}

internal fun sportBarMajorTicks(maxScale: Float): List<Int> {
    val maxInt = maxScale.roundToInt().coerceAtLeast(40)
    val step = if (maxInt > 180) 40 else 20
    return (0..maxInt step step).toList()
}

/**
 * Minimalist Home speedometer with large Eurostile digital speed, restrained 270-degree
 * progress arc, subtle perimeter ticks, and compact compass status.
 */
@Composable
fun MinimalHomeSpeedGauge(
    speedValue: Float,
    maxScale: Float,
    unitLabel: String,
    centerDisplay: String,
    statusSubtitle: String,
    modifier: Modifier = Modifier,
    size: Dp = 230.dp,
    isUnavailable: Boolean = false
) {
    val t = LocalDriveOsColors.current
    val targetProgress = computeSpeedGaugeProgress(speedValue, maxScale, isUnavailable)
    val arcAnim = remember { Animatable(targetProgress) }

    LaunchedEffect(targetProgress) {
        arcAnim.animateTo(
            targetValue = targetProgress,
            animationSpec = SpeedNeedleSpringSpec
        )
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val animProgress = arcAnim.value.coerceIn(0f, 1f)
            val dim = this.size.minDimension
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerRingRadius = dim * 0.455f
            val arcRadius = dim * 0.415f
            val tickOuter = dim * 0.452f
            val tickInner = dim * 0.436f
            val arcStroke = (dim * 0.026f).coerceAtLeast(4f)

            // Quiet radial backdrop
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (t.isDark) {
                        listOf(
                            t.dialFaceCenter.copy(alpha = 0.72f),
                            t.dialFaceEdge.copy(alpha = 0.34f),
                            Color.Transparent
                        )
                    } else {
                        listOf(
                            t.surfaceRaised.copy(alpha = 0.78f),
                            Color.Transparent
                        )
                    },
                    center = center,
                    radius = outerRingRadius
                ),
                radius = outerRingRadius,
                center = center
            )

            // Subtle perimeter hairline circle
            drawCircle(
                color = t.divider.copy(alpha = if (t.isDark) 0.50f else 0.70f),
                radius = outerRingRadius,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Subtle 270-degree background arc track
            drawArc(
                color = t.divider.copy(alpha = if (t.isDark) 0.38f else 0.55f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                size = Size(arcRadius * 2f, arcRadius * 2f),
                style = Stroke(width = arcStroke, cap = StrokeCap.Round)
            )

            // Subtle high-speed zone whisper on last 20% of arc
            drawArc(
                color = t.dialRedlineColor.copy(alpha = 0.22f),
                startAngle = 135f + 270f * 0.80f,
                sweepAngle = 270f * 0.20f,
                useCenter = false,
                topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                size = Size(arcRadius * 2f, arcRadius * 2f),
                style = Stroke(width = arcStroke, cap = StrokeCap.Round)
            )

            // Very subtle perimeter tick marks (every 22.5°)
            val subtleSteps = 12
            for (i in 0..subtleSteps) {
                val frac = i.toFloat() / subtleSteps.toFloat()
                val rad = (135f + 270f * frac) * (PI / 180.0)
                val isMajor = i % 3 == 0
                val isRed = frac >= 0.80f
                drawLine(
                    color = when {
                        isRed -> t.dialRedlineColor.copy(alpha = if (isMajor) 0.65f else 0.32f)
                        isMajor -> t.textSecondary.copy(alpha = 0.46f)
                        else -> t.textMuted.copy(alpha = 0.24f)
                    },
                    start = Offset(
                        center.x + (cos(rad) * tickInner).toFloat(),
                        center.y + (sin(rad) * tickInner).toFloat()
                    ),
                    end = Offset(
                        center.x + (cos(rad) * tickOuter).toFloat(),
                        center.y + (sin(rad) * tickOuter).toFloat()
                    ),
                    strokeWidth = if (isMajor) 1.8.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Active minimal progress arc + crisp tip indicator
            if (!isUnavailable && animProgress > 0.004f) {
                val activeColor = if (animProgress >= 0.80f) t.dialRedlineColor else t.accent
                drawArc(
                    color = activeColor.copy(alpha = 0.20f),
                    startAngle = 135f,
                    sweepAngle = 270f * animProgress,
                    useCenter = false,
                    topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                    size = Size(arcRadius * 2f, arcRadius * 2f),
                    style = Stroke(width = arcStroke * 1.9f, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to activeColor.copy(alpha = 0.45f),
                        0.75f to activeColor.copy(alpha = 0.92f),
                        1.0f to activeColor
                    ),
                    startAngle = 135f,
                    sweepAngle = 270f * animProgress,
                    useCenter = false,
                    topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                    size = Size(arcRadius * 2f, arcRadius * 2f),
                    style = Stroke(width = arcStroke, cap = StrokeCap.Round)
                )

                val tipRad = (135f + 270f * animProgress) * (PI / 180.0)
                val tipCenter = Offset(
                    center.x + (cos(tipRad) * arcRadius).toFloat(),
                    center.y + (sin(tipRad) * arcRadius).toFloat()
                )
                drawCircle(
                    color = if (t.isDark) NeedleEdgeWhite else t.textPrimary,
                    radius = arcStroke * 0.56f,
                    center = tipCenter
                )
            }
        }

        // Large centered digital speed readout
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = centerDisplay,
                fontFamily = EurostileFamily,
                fontSize = (size.value * 0.235f).coerceIn(28f, 64f).sp,
                lineHeight = (size.value * 0.250f).coerceIn(30f, 68f).sp,
                color = if (isUnavailable) t.textMuted else t.textPrimary,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = unitLabel.uppercase(),
                fontFamily = EurostileFamily,
                fontSize = (size.value * 0.048f).coerceIn(8.5f, 12.5f).sp,
                color = t.accent,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center
            )
        }

        // Compact compass direction / status in the bottom open arc
        if (statusSubtitle.isNotBlank()) {
            Text(
                text = statusSubtitle,
                fontFamily = EurostileFamily,
                fontSize = (size.value * 0.040f).coerceIn(8f, 11.5f).sp,
                color = if (isUnavailable) t.textMuted else t.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
                textAlign = TextAlign.Center,
                modifier = Modifier.offset(y = size * 0.34f)
            )
        }
    }
}

/**
 * Original sporty digital instrument display inspired by the Honda S2000 horizontal bar gauge:
 * rising horizontal segmented speed bar with calibrated graduations, cyan/blue illumination,
 * restrained red high-speed accents, large Eurostile digital speed, and discreet compass readout.
 * Contains zero third-party logos or proprietary artwork.
 */
@Composable
fun SportBarHomeSpeedGauge(
    speedValue: Float,
    maxScale: Float,
    unitLabel: String,
    centerDisplay: String,
    statusSubtitle: String,
    modifier: Modifier = Modifier,
    isUnavailable: Boolean = false
) {
    val t = LocalDriveOsColors.current
    val context = LocalContext.current
    val targetProgress = computeSpeedGaugeProgress(speedValue, maxScale, isUnavailable)
    val barAnim = remember { Animatable(targetProgress) }

    LaunchedEffect(targetProgress) {
        barAnim.animateTo(
            targetValue = targetProgress,
            animationSpec = SpeedNeedleSpringSpec
        )
    }

    val eurostileTypeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.michroma)
            ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    val graduationColor = t.textSecondary
    val gradPaint = remember(graduationColor, eurostileTypeface) {
        Paint().apply {
            isAntiAlias = true
            color = graduationColor.toArgb()
            textAlign = Paint.Align.CENTER
            typeface = eurostileTypeface
            isFakeBoldText = false
        }
    }
    val redGradPaint = remember(t.dialRedlineColor, eurostileTypeface) {
        Paint().apply {
            isAntiAlias = true
            color = t.dialRedlineColor.toArgb()
            textAlign = Paint.Align.CENTER
            typeface = eurostileTypeface
            isFakeBoldText = true
        }
    }

    val majorTicks = remember(maxScale) { sportBarMajorTicks(maxScale) }
    val housingShape = RoundedCornerShape(t.cardCornerRadius)
    val housingBg = if (t.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                t.dialFaceCenter,
                t.dialFaceEdge,
                t.bgObsidian
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(t.surfaceElevated, t.surfaceRaised)
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .clip(housingShape)
            .background(housingBg)
            .border(
                width = 1.dp,
                color = t.divider.copy(alpha = if (t.isDark) 0.90f else 0.75f),
                shape = housingShape
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        val compact = maxHeight < 170.dp || maxWidth < 260.dp
        val speedFontSize = (minOf(maxWidth.value * 0.165f, maxHeight.value * 0.34f)).coerceIn(28f, 58f).sp
        val unitFontSize = (speedFontSize.value * 0.24f).coerceIn(9.5f, 13f).sp
        val compassFontSize = (speedFontSize.value * 0.22f).coerceIn(9f, 12f).sp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top zone: Wide segmented horizontal speed bar + graduated speed scale
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val animProgress = barAnim.value.coerceIn(0f, 1f)
                val w = this.size.width
                val h = this.size.height

                val labelTextSize = (w * 0.028f).coerceIn(7.5.sp.toPx(), 10.sp.toPx())
                gradPaint.textSize = labelTextSize
                redGradPaint.textSize = labelTextSize
                gradPaint.textAlign = Paint.Align.CENTER
                redGradPaint.textAlign = Paint.Align.CENTER

                val firstLabelHalf = gradPaint.measureText(majorTicks.first().toString()) * 0.5f
                val lastLabelHalf = redGradPaint.measureText(majorTicks.last().toString()) * 0.5f
                val sideInset = maxOf(8.dp.toPx(), firstLabelHalf, lastLabelHalf)
                val usableW = (w - sideInset * 2f).coerceAtLeast(40f)

                val baselineY = h - labelTextSize - 8.dp.toPx()
                val barBottom = baselineY - 5.dp.toPx()
                val maxBarHeight = (barBottom - 4.dp.toPx()).coerceAtLeast(18f)

                val segmentCount = 34
                val gap = 2.6.dp.toPx()
                val segWidth = ((usableW - gap * (segmentCount - 1)) / segmentCount).coerceAtLeast(2f)

                // Segmented S2000-inspired rising contour digital bar
                val exactLit = animProgress * segmentCount
                val fullLitCount = exactLit.toInt()
                val activeTipIndex = if (!isUnavailable && animProgress > 0.005f) {
                    (exactLit - 0.001f).toInt().coerceIn(0, segmentCount - 1)
                } else {
                    -1
                }

                for (i in 0 until segmentCount) {
                    val segProgress = (i + 1).toFloat() / segmentCount.toFloat()
                    // Gentle rising arc profile across the horizontal strip (44% -> 100% height)
                    val contourRatio = 0.44f + 0.56f * (segProgress * 0.72f + segProgress * segProgress * 0.28f)
                    val segHeight = (maxBarHeight * contourRatio).coerceAtLeast(8f)
                    val segX = sideInset + i * (segWidth + gap)
                    val segTop = barBottom - segHeight
                    val isRedZone = segProgress >= 0.80f
                    val isLit = !isUnavailable && i <= activeTipIndex
                    val isLeadingCap = !isUnavailable && i == fullLitCount.coerceAtMost(segmentCount - 1) && animProgress > 0.005f

                    val segColor = when {
                        isLit && isRedZone -> t.dialRedlineColor
                        isLit -> t.accent
                        isRedZone -> t.dialRedlineColor.copy(alpha = if (t.isDark) 0.20f else 0.16f)
                        else -> t.divider.copy(alpha = if (t.isDark) 0.42f else 0.58f)
                    }

                    // Soft ambient bloom behind lit segments
                    if (isLit) {
                        drawRoundRect(
                            color = segColor.copy(alpha = 0.18f),
                            topLeft = Offset(segX - 1f, segTop - 2f),
                            size = Size(segWidth + 2f, segHeight + 4f),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }

                    drawRoundRect(
                        color = segColor,
                        topLeft = Offset(segX, segTop),
                        size = Size(segWidth, segHeight),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    )

                    // Crisp white/dark leading edge accent on active speed segment
                    if (isLeadingCap) {
                        drawRoundRect(
                            color = if (t.isDark) NeedleEdgeWhite.copy(alpha = 0.92f) else t.textPrimary.copy(alpha = 0.85f),
                            topLeft = Offset(segX + segWidth * 0.18f, segTop),
                            size = Size((segWidth * 0.64f).coerceAtLeast(1.5f), segHeight),
                            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                        )
                    }
                }

                // Calibrated baseline rule beneath segments
                val redStartX = sideInset + usableW * 0.80f
                drawLine(
                    color = t.divider.copy(alpha = 0.85f),
                    start = Offset(sideInset, baselineY),
                    end = Offset(redStartX, baselineY),
                    strokeWidth = 1.2.dp.toPx()
                )
                drawLine(
                    color = t.dialRedlineColor.copy(alpha = 0.80f),
                    start = Offset(redStartX, baselineY),
                    end = Offset(sideInset + usableW, baselineY),
                    strokeWidth = 1.4.dp.toPx()
                )

                // Speed graduations & minor intermediate ticks
                val totalMinorSteps = (majorTicks.size - 1).coerceAtLeast(1) * 2
                for (m in 0..totalMinorSteps) {
                    val f = m.toFloat() / totalMinorSteps.toFloat()
                    val x = sideInset + usableW * f
                    val isMajor = m % 2 == 0
                    val isRed = f >= 0.80f
                    val tickH = if (isMajor) 4.5.dp.toPx() else 2.5.dp.toPx()
                    drawLine(
                        color = when {
                            isRed -> t.dialRedlineColor.copy(alpha = if (isMajor) 0.92f else 0.55f)
                            !isUnavailable && f <= animProgress -> t.accent
                            isMajor -> t.textSecondary.copy(alpha = 0.72f)
                            else -> t.textMuted.copy(alpha = 0.40f)
                        },
                        start = Offset(x, baselineY),
                        end = Offset(x, baselineY + tickH),
                        strokeWidth = if (isMajor) 1.5.dp.toPx() else 1.dp.toPx()
                    )
                }

                // Speed scale numerals centered symmetrically under each major tick
                val labelBaselineY = h - 1.dp.toPx()
                majorTicks.forEach { tickValue ->
                    val frac = (tickValue.toFloat() / maxScale.coerceAtLeast(1f)).coerceIn(0f, 1f)
                    val x = sideInset + usableW * frac
                    val isRed = frac >= 0.80f
                    val paint = if (isRed) redGradPaint else gradPaint
                    drawContext.canvas.nativeCanvas.drawText(
                        tickValue.toString(),
                        x,
                        labelBaselineY,
                        paint
                    )
                }
            }

            Spacer(Modifier.height(if (compact) 6.dp else 10.dp))

            // Bottom zone: Large digital GPS speed + unit + discreet compass direction
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = centerDisplay,
                        fontFamily = EurostileFamily,
                        fontSize = speedFontSize,
                        lineHeight = (speedFontSize.value * 1.04f).sp,
                        color = if (isUnavailable) t.textMuted else t.textPrimary,
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
                    )
                    Text(
                        text = unitLabel.uppercase(),
                        fontFamily = EurostileFamily,
                        fontSize = unitFontSize,
                        color = t.accent,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(bottom = if (compact) 5.dp else 8.dp)
                    )
                }

                if (statusSubtitle.isNotBlank()) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.padding(bottom = if (compact) 4.dp else 6.dp)
                    ) {
                        Text(
                            text = if (isUnavailable) "GPS STATUS" else "HEADING",
                            style = MaterialTheme.typography.labelSmall,
                            color = t.textMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = statusSubtitle,
                            fontFamily = EurostileFamily,
                            fontSize = compassFontSize,
                            color = if (isUnavailable) t.textMuted else t.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }
    }
}

/**
 * Factory-grade OEM tachometer dial (0..8 x1000 RPM) matching the speedometer aesthetic,
 * featuring 6.5..8 redline zone, double inner concentric ladder track, recessed center TFT core,
 * and white-rimmed illuminated red needle.
 */
@Composable
fun AutomotiveTachometerDial(
    rpm: Int?,
    secondaryValue: String,
    secondaryUnit: String,
    modifier: Modifier = Modifier,
    size: Dp = 230.dp,
    redlineRpm: Int = 6500
) {
    val t = LocalDriveOsColors.current
    val context = LocalContext.current
    val maxRpm = 8000f
    val clampedRedlineRpm = redlineRpm.coerceIn(5500, 7500)
    val redlineFraction = clampedRedlineRpm / maxRpm
    val isAvailable = rpm != null
    val targetProgress = ((rpm ?: 0) / maxRpm).coerceIn(0f, 1f)
    val tachAnim = remember { Animatable(targetProgress) }
    val needleOuterPath = remember { Path() }
    val needleCorePath = remember { Path() }
    val needleCollarPath = remember { Path() }

    LaunchedEffect(targetProgress) {
        tachAnim.animateTo(
            targetValue = targetProgress,
            animationSpec = TachNeedleSpringSpec
        )
    }

    val eurostileTypeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.michroma)
            ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    val primaryNumeralColor = t.dialNumeralColor
    val redlineColor = t.dialRedlineColor
    val labelPaint = remember(primaryNumeralColor, eurostileTypeface) {
        Paint().apply {
            isAntiAlias = true
            color = primaryNumeralColor.toArgb()
            textAlign = Paint.Align.CENTER
            typeface = eurostileTypeface
            isFakeBoldText = true
        }
    }

    val redNumeralPaint = remember(redlineColor, eurostileTypeface) {
        Paint().apply {
            isAntiAlias = true
            color = redlineColor.toArgb()
            textAlign = Paint.Align.CENTER
            typeface = eurostileTypeface
            isFakeBoldText = true
        }
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val animProgress = tachAnim.value.coerceIn(0f, 1f)
            val dim = this.size.minDimension
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerRadius = dim * 0.484f
            val bezelStepRadius = dim * 0.462f
            val tickOuterRadius = dim * 0.452f
            val tickMajorInnerRadius = dim * 0.398f
            val tickMinorInnerRadius = dim * 0.426f
            val activeTrackRadius = dim * 0.414f
            val numeralRadius = dim * 0.338f
            val ladderOuterRadius = dim * 0.264f
            val ladderInnerRadius = dim * 0.248f
            val tftCoreRadius = dim * 0.236f

            drawOemBezelAndFace(
                center = center,
                outerRadius = outerRadius,
                bezelStepRadius = bezelStepRadius,
                isDark = t.isDark,
                faceCenter = t.dialFaceCenter,
                faceEdge = t.dialFaceEdge,
                bezelHighlight = t.dialBezelHighlight,
                bezelShadow = t.dialBezelShadow,
                innerLip = t.divider
            )

            // Configurable Redline zone accent arc
            val redlineStartAngle = 135f + 270f * redlineFraction
            val redlineSweepAngle = (405f - redlineStartAngle).coerceAtLeast(10f)
            drawArc(
                color = redlineColor.copy(alpha = 0.28f),
                startAngle = redlineStartAngle,
                sweepAngle = redlineSweepAngle,
                useCenter = false,
                topLeft = Offset(center.x - activeTrackRadius, center.y - activeTrackRadius),
                size = Size(activeTrackRadius * 2f, activeTrackRadius * 2f),
                style = Stroke(width = (dim * 0.030f).coerceAtLeast(4f), cap = StrokeCap.Butt)
            )

            if (isAvailable && animProgress > 0.004f) {
                val trackColor = if (animProgress >= redlineFraction) redlineColor else t.accent
                drawArc(
                    color = trackColor.copy(alpha = 0.18f),
                    startAngle = 135f,
                    sweepAngle = 270f * animProgress,
                    useCenter = false,
                    topLeft = Offset(center.x - activeTrackRadius, center.y - activeTrackRadius),
                    size = Size(activeTrackRadius * 2f, activeTrackRadius * 2f),
                    style = Stroke(width = (dim * 0.030f).coerceAtLeast(4f), cap = StrokeCap.Butt)
                )
            }

            drawOemInnerLadderTrack(
                center = center,
                ladderOuterRadius = ladderOuterRadius,
                ladderInnerRadius = ladderInnerRadius,
                startAngleDeg = 135f,
                sweepAngleDeg = 270f,
                lineColor = primaryNumeralColor.copy(alpha = 0.60f)
            )

            val totalSteps = 32
            labelPaint.textSize = dim * 0.056f
            redNumeralPaint.textSize = dim * 0.056f

            for (i in 0..totalSteps) {
                val frac = i / totalSteps.toFloat()
                val angleDeg = 135f + 270f * frac
                val rad = angleDeg * (PI / 180.0)
                val isMajor = i % 4 == 0
                val isRed = frac >= redlineFraction - 0.001f
                val rInner = if (isMajor) tickMajorInnerRadius else tickMinorInnerRadius

                drawLine(
                    color = when {
                        isRed && isMajor -> redlineColor
                        isRed -> redlineColor.copy(alpha = 0.84f)
                        isMajor -> primaryNumeralColor.copy(alpha = 0.90f)
                        else -> primaryNumeralColor.copy(alpha = 0.36f)
                    },
                    start = Offset(
                        center.x + (cos(rad) * rInner).toFloat(),
                        center.y + (sin(rad) * rInner).toFloat()
                    ),
                    end = Offset(
                        center.x + (cos(rad) * tickOuterRadius).toFloat(),
                        center.y + (sin(rad) * tickOuterRadius).toFloat()
                    ),
                    strokeWidth = if (isMajor) (dim * 0.009f).coerceAtLeast(2.2f) else (dim * 0.004f).coerceAtLeast(1.1f)
                )

                if (isMajor) {
                    val tx = center.x + (cos(rad) * numeralRadius).toFloat()
                    val ty = center.y + (sin(rad) * numeralRadius).toFloat() + (labelPaint.textSize * 0.35f)
                    drawContext.canvas.nativeCanvas.drawText(
                        (i / 4).toString(),
                        tx,
                        ty,
                        if (isRed) redNumeralPaint else labelPaint
                    )
                }
            }

            drawOemCenterTftCore(
                center = center,
                tftCoreRadius = tftCoreRadius,
                isDark = t.isDark,
                accentColor = t.accent,
                coreCenter = t.dialFaceCenter,
                coreEdge = t.dialFaceEdge,
                rimHighlight = t.dialBezelHighlight,
                rimShadow = t.dialBezelShadow
            )

            drawOemCollarNeedle(
                needleOuterPath = needleOuterPath,
                needleCorePath = needleCorePath,
                needleCollarPath = needleCollarPath,
                center = center,
                dim = dim,
                collarInnerRadius = tftCoreRadius * 0.94f,
                bladeStartRadius = tftCoreRadius * 1.03f,
                tipRadius = tickOuterRadius - dim * 0.010f,
                angleDeg = 135f + 270f * animProgress,
                needleCoreColor = t.needleCoreColor,
                needleEdgeColor = if (t.isDark) NeedleEdgeWhite else t.surfaceRaised,
                collarColor = if (t.isDark) t.surfaceElevated else t.dialBezelShadow
            )
        }

        Column(
            modifier = Modifier.size(size * 0.43f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = secondaryUnit.uppercase(),
                fontFamily = EurostileFamily,
                fontSize = (size.value * 0.042f).coerceIn(7.5f, 11.5f).sp,
                color = t.accent,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = secondaryValue,
                fontFamily = EurostileFamily,
                fontSize = (size.value * 0.130f).coerceIn(19f, 38f).sp,
                lineHeight = (size.value * 0.140f).coerceIn(21f, 40f).sp,
                color = if (isAvailable || secondaryUnit != "RPM") t.textPrimary else t.textMuted,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum")
            )
        }

        Box(
            modifier = Modifier
                .offset(y = size * 0.365f)
                .clip(RoundedCornerShape(50))
                .background(t.surfaceRaised.copy(alpha = 0.94f))
                .border(
                    width = 0.8.dp,
                    color = t.divider.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(50)
                )
                .padding(horizontal = (size.value * 0.045f).dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (rpm != null) "$rpm RPM" else "x1000 RPM",
                fontFamily = EurostileFamily,
                fontSize = (size.value * 0.036f).coerceIn(7.5f, 10.5f).sp,
                color = if (rpm != null) t.textSecondary else t.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Factory OEM sculpted binnacle frame that encloses instrument clusters as one unified hardware housing.
 */
@Composable
fun OemClusterBinnacle(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val t = LocalDriveOsColors.current
    val shape = RoundedCornerShape(t.cardCornerRadius + 4.dp)
    val binnacleBrush = if (t.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                t.surfaceRaised,
                t.bgSecondary,
                t.dialFaceEdge
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                t.surfaceElevated,
                t.bgSecondary
            )
        )
    }
    val borderBrush = Brush.verticalGradient(
        colors = if (t.isDark) {
            listOf(
                t.dialBezelHighlight.copy(alpha = 0.35f),
                t.divider,
                t.dialBezelShadow.copy(alpha = 0.55f)
            )
        } else {
            listOf(t.divider, t.divider.copy(alpha = 0.6f))
        }
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(binnacleBrush)
            .border(width = 1.2.dp, brush = borderBrush, shape = shape)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        content = content
    )
}

/**
 * Factory stepped segmented performance bar gauge with Eurostile numeric value.
 */
@Composable
fun OemSegmentedBarGauge(
    label: String,
    valueText: String,
    fraction: Float,
    modifier: Modifier = Modifier,
    segmentCount: Int = 14,
    highAlertThreshold: Float = 0.80f,
    barColor: Color? = null
) {
    val t = LocalDriveOsColors.current
    val anim by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "oem_seg_bar"
    )
    val activeColor = barColor ?: t.accent

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = t.textSecondary,
                maxLines = 1
            )
            Text(
                text = valueText,
                fontFamily = EurostileFamily,
                fontSize = 13.5.sp,
                color = t.textPrimary,
                maxLines = 1,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
            )
        }
        Spacer(Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        ) {
            val gap = 3.dp.toPx()
            val totalGap = gap * (segmentCount - 1)
            val segW = ((size.width - totalGap) / segmentCount).coerceAtLeast(2f)
            val litCount = (anim * segmentCount).roundToInt()

            for (i in 0 until segmentCount) {
                val segFrac = (i + 1).toFloat() / segmentCount.toFloat()
                val segColor = when {
                    i >= litCount -> t.divider.copy(alpha = if (t.isDark) 0.45f else 0.7f)
                    segFrac >= highAlertThreshold -> t.dialRedlineColor
                    else -> activeColor
                }
                drawRoundRect(
                    color = segColor,
                    topLeft = Offset(i * (segW + gap), 0f),
                    size = Size(segW, size.height),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }
        }
    }
}

/**
 * Calibrated OEM horizontal speed ruler for Minimal Night-Panel cluster.
 */
@Composable
fun OemMinimalSpeedScale(
    fraction: Float,
    isUnavailable: Boolean,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    val anim by animateFloatAsState(
        targetValue = if (isUnavailable) 0f else fraction.coerceIn(0f, 1f),
        animationSpec = SpeedNeedleSpringSpec,
        label = "oem_minimal_scale"
    )
    Canvas(modifier = modifier.height(22.dp)) {
        val barY = size.height * 0.45f
        val tickCount = 24
        for (i in 0..tickCount) {
            val f = i.toFloat() / tickCount.toFloat()
            val x = size.width * f
            val isMajor = i % 4 == 0
            val tickH = if (isMajor) 8.dp.toPx() else 4.dp.toPx()
            val isRed = f >= 0.80f
            val color = when {
                isRed -> t.dialRedlineColor.copy(alpha = if (isMajor) 0.9f else 0.45f)
                !isUnavailable && f <= anim -> t.accent
                isMajor -> t.textSecondary.copy(alpha = 0.6f)
                else -> t.textMuted.copy(alpha = 0.35f)
            }
            drawLine(
                color = color,
                start = Offset(x, barY - tickH),
                end = Offset(x, barY),
                strokeWidth = if (isMajor) 2.2f else 1.2f
            )
        }

        drawRoundRect(
            color = t.divider.copy(alpha = 0.65f),
            topLeft = Offset(0f, barY + 3.dp.toPx()),
            size = Size(size.width, 4.dp.toPx()),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )

        if (!isUnavailable && anim > 0.005f) {
            val activeW = size.width * anim
            val barColor = if (anim >= 0.80f) t.dialRedlineColor else t.accent
            drawRoundRect(
                color = barColor,
                topLeft = Offset(0f, barY + 3.dp.toPx()),
                size = Size(activeW, 4.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            // Illuminated needle cursor pip
            drawRoundRect(
                color = if (t.isDark) NeedleEdgeWhite else t.textPrimary,
                topLeft = Offset((activeW - 2.dp.toPx()).coerceIn(0f, size.width - 4.dp.toPx()), barY - 2.dp.toPx()),
                size = Size(4.dp.toPx(), 10.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }
    }
}

private fun DrawScope.drawOemBezelAndFace(
    center: Offset,
    outerRadius: Float,
    bezelStepRadius: Float,
    isDark: Boolean,
    faceCenter: Color,
    faceEdge: Color,
    bezelHighlight: Color,
    bezelShadow: Color,
    innerLip: Color
) {
    // Deep matte dial plate with machined center depth
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(faceCenter, faceEdge),
            center = center,
            radius = outerRadius
        ),
        radius = outerRadius,
        center = center
    )

    // Outer recessed shadow halo
    drawCircle(
        color = Color.Black.copy(alpha = if (isDark) 0.55f else 0.14f),
        radius = outerRadius + 1.5f,
        center = center,
        style = Stroke(width = (outerRadius * 0.025f).coerceAtLeast(3f))
    )

    // CNC brushed-metallic multi-angle chamfer bezel adapting to preset
    drawCircle(
        brush = Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    bezelHighlight,
                    bezelShadow,
                    bezelHighlight.copy(alpha = 0.78f),
                    bezelShadow,
                    bezelHighlight.copy(alpha = 0.90f)
                )
            } else {
                listOf(bezelHighlight, bezelShadow)
            },
            start = Offset(center.x - outerRadius, center.y - outerRadius),
            end = Offset(center.x + outerRadius, center.y + outerRadius)
        ),
        radius = outerRadius,
        center = center,
        style = Stroke(width = (outerRadius * 0.028f).coerceAtLeast(2.8f))
    )

    // Inner recessed bezel lip
    drawCircle(
        color = innerLip.copy(alpha = if (isDark) 0.85f else 0.55f),
        radius = bezelStepRadius,
        center = center,
        style = Stroke(width = 1.4f)
    )
}

private fun DrawScope.drawOemInnerLadderTrack(
    center: Offset,
    ladderOuterRadius: Float,
    ladderInnerRadius: Float,
    startAngleDeg: Float,
    sweepAngleDeg: Float,
    lineColor: Color
) {
    drawArc(
        color = lineColor,
        startAngle = startAngleDeg,
        sweepAngle = sweepAngleDeg,
        useCenter = false,
        topLeft = Offset(center.x - ladderOuterRadius, center.y - ladderOuterRadius),
        size = Size(ladderOuterRadius * 2f, ladderOuterRadius * 2f),
        style = Stroke(width = 1.2f)
    )
    drawArc(
        color = lineColor,
        startAngle = startAngleDeg,
        sweepAngle = sweepAngleDeg,
        useCenter = false,
        topLeft = Offset(center.x - ladderInnerRadius, center.y - ladderInnerRadius),
        size = Size(ladderInnerRadius * 2f, ladderInnerRadius * 2f),
        style = Stroke(width = 1.2f)
    )

    val rungCount = 42
    for (i in 0..rungCount) {
        val angleDeg = startAngleDeg + sweepAngleDeg * (i.toFloat() / rungCount.toFloat())
        val rad = angleDeg * (PI / 180.0)
        drawLine(
            color = lineColor.copy(alpha = 0.55f),
            start = Offset(
                center.x + (cos(rad) * ladderInnerRadius).toFloat(),
                center.y + (sin(rad) * ladderInnerRadius).toFloat()
            ),
            end = Offset(
                center.x + (cos(rad) * ladderOuterRadius).toFloat(),
                center.y + (sin(rad) * ladderOuterRadius).toFloat()
            ),
            strokeWidth = 1.0f
        )
    }
}

private fun DrawScope.drawOemCenterTftCore(
    center: Offset,
    tftCoreRadius: Float,
    isDark: Boolean,
    accentColor: Color,
    coreCenter: Color,
    coreEdge: Color,
    rimHighlight: Color,
    rimShadow: Color
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(coreCenter, coreEdge),
            center = center,
            radius = tftCoreRadius
        ),
        radius = tftCoreRadius,
        center = center
    )
    drawCircle(
        brush = Brush.linearGradient(
            colors = if (isDark) {
                listOf(rimHighlight.copy(alpha = 0.62f), rimShadow)
            } else {
                listOf(rimHighlight, rimShadow)
            },
            start = Offset(center.x, center.y - tftCoreRadius),
            end = Offset(center.x, center.y + tftCoreRadius)
        ),
        radius = tftCoreRadius,
        center = center,
        style = Stroke(width = 1.6f)
    )
    drawCircle(
        color = accentColor.copy(alpha = 0.16f),
        radius = tftCoreRadius - 2.5f,
        center = center,
        style = Stroke(width = 1.0f)
    )
}

private fun DrawScope.drawOemCollarNeedle(
    needleOuterPath: Path,
    needleCorePath: Path,
    needleCollarPath: Path,
    center: Offset,
    dim: Float,
    collarInnerRadius: Float,
    bladeStartRadius: Float,
    tipRadius: Float,
    angleDeg: Float,
    needleCoreColor: Color,
    needleEdgeColor: Color,
    collarColor: Color
) {
    val rad = angleDeg * (PI / 180.0)
    val perpRad = (angleDeg + 90f) * (PI / 180.0)
    val cosA = cos(rad).toFloat()
    val sinA = sin(rad).toFloat()
    val cosP = cos(perpRad).toFloat()
    val sinP = sin(perpRad).toFloat()

    // Machined counterweight collar sitting cleanly on the TFT rim
    val collarStart = Offset(center.x + cosA * collarInnerRadius, center.y + sinA * collarInnerRadius)
    val collarEnd = Offset(center.x + cosA * (bladeStartRadius + dim * 0.015f), center.y + sinA * (bladeStartRadius + dim * 0.015f))
    val collarHalf = dim * 0.017f
    needleCollarPath.reset()
    needleCollarPath.moveTo(collarStart.x + cosP * collarHalf, collarStart.y + sinP * collarHalf)
    needleCollarPath.lineTo(collarEnd.x + cosP * (collarHalf * 0.85f), collarEnd.y + sinP * (collarHalf * 0.85f))
    needleCollarPath.lineTo(collarEnd.x - cosP * (collarHalf * 0.85f), collarEnd.y - sinP * (collarHalf * 0.85f))
    needleCollarPath.lineTo(collarStart.x - cosP * collarHalf, collarStart.y - sinP * collarHalf)
    needleCollarPath.close()
    drawPath(path = needleCollarPath, color = collarColor)

    // Rimmed outer tapered needle blade
    val basePos = Offset(center.x + cosA * bladeStartRadius, center.y + sinA * bladeStartRadius)
    val tipPos = Offset(center.x + cosA * tipRadius, center.y + sinA * tipRadius)
    val halfBase = dim * 0.0135f
    val halfTip = dim * 0.0034f

    needleOuterPath.reset()
    needleOuterPath.moveTo(basePos.x + cosP * halfBase, basePos.y + sinP * halfBase)
    needleOuterPath.lineTo(tipPos.x + cosP * halfTip, tipPos.y + sinP * halfTip)
    needleOuterPath.lineTo(tipPos.x - cosP * halfTip, tipPos.y - sinP * halfTip)
    needleOuterPath.lineTo(basePos.x - cosP * halfBase, basePos.y - sinP * halfBase)
    needleOuterPath.close()
    drawPath(path = needleOuterPath, color = needleEdgeColor)

    // Illuminated center spine
    val coreBasePos = Offset(center.x + cosA * (bladeStartRadius + dim * 0.010f), center.y + sinA * (bladeStartRadius + dim * 0.010f))
    val coreTipPos = Offset(center.x + cosA * (tipRadius - dim * 0.010f), center.y + sinA * (tipRadius - dim * 0.010f))
    val coreHalfBase = dim * 0.0072f
    val coreHalfTip = dim * 0.0016f

    needleCorePath.reset()
    needleCorePath.moveTo(coreBasePos.x + cosP * coreHalfBase, coreBasePos.y + sinP * coreHalfBase)
    needleCorePath.lineTo(coreTipPos.x + cosP * coreHalfTip, coreTipPos.y + sinP * coreHalfTip)
    needleCorePath.lineTo(coreTipPos.x - cosP * coreHalfTip, coreTipPos.y - sinP * coreHalfTip)
    needleCorePath.lineTo(coreBasePos.x - cosP * coreHalfBase, coreBasePos.y - sinP * coreHalfBase)
    needleCorePath.close()
    drawPath(path = needleCorePath, color = needleCoreColor)
}

/**
 * Refined minimalist vector vehicle silhouette drawn cleanly on Canvas —
 * replaces heavy stock/AI photos in dashboard & vehicle cards.
 */
@Composable
fun LuxuryVehicleSilhouette(
    modifier: Modifier = Modifier,
    accentGlow: Color = LocalDriveOsColors.current.accent,
    lineColor: Color = LocalDriveOsColors.current.textSecondary
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawLine(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, accentGlow.copy(alpha = 0.5f), Color.Transparent)
            ),
            start = Offset(w * 0.04f, h * 0.80f),
            end = Offset(w * 0.96f, h * 0.80f),
            strokeWidth = 2f
        )

        val body = Path().apply {
            moveTo(w * 0.09f, h * 0.66f)
            lineTo(w * 0.11f, h * 0.52f)
            cubicTo(w * 0.14f, h * 0.45f, w * 0.23f, h * 0.43f, w * 0.31f, h * 0.41f)
            cubicTo(w * 0.41f, h * 0.26f, w * 0.56f, h * 0.23f, w * 0.72f, h * 0.30f)
            cubicTo(w * 0.80f, h * 0.35f, w * 0.85f, h * 0.42f, w * 0.90f, h * 0.47f)
            lineTo(w * 0.91f, h * 0.66f)
        }
        drawPath(
            path = body,
            color = lineColor,
            style = Stroke(width = 2.6f, cap = StrokeCap.Round)
        )

        val cabin = Path().apply {
            moveTo(w * 0.34f, h * 0.42f)
            cubicTo(w * 0.43f, h * 0.29f, w * 0.56f, h * 0.27f, w * 0.70f, h * 0.34f)
            lineTo(w * 0.74f, h * 0.43f)
            close()
        }
        drawPath(
            path = cabin,
            color = accentGlow.copy(alpha = 0.45f),
            style = Stroke(width = 1.6f)
        )

        val wheelRadius = h * 0.135f
        val wheelY = h * 0.67f
        listOf(w * 0.25f, w * 0.76f).forEach { wx ->
            drawCircle(
                color = lineColor,
                radius = wheelRadius,
                center = Offset(wx, wheelY),
                style = Stroke(width = 2.6f)
            )
            drawCircle(
                color = accentGlow.copy(alpha = 0.6f),
                radius = wheelRadius * 0.46f,
                center = Offset(wx, wheelY),
                style = Stroke(width = 1.6f)
            )
        }

        drawLine(
            color = accentGlow,
            start = Offset(w * 0.10f, h * 0.52f),
            end = Offset(w * 0.16f, h * 0.50f),
            strokeWidth = 3f,
            cap = StrokeCap.Round
        )
    }
}
