package com.samev1ultra.driveos.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samev1ultra.driveos.R

enum class DriveOsVisualTheme(
    val displayName: String,
    val description: String,
    val defaultAccent: AmbientColor
) {
    SPORT(
        displayName = "Sport",
        description = "Dynamic carbon styling, crisp geometry, and stronger blue accents",
        defaultAccent = AmbientColor.ELECTRIC_BLUE
    ),
    LUXURY(
        displayName = "Luxury",
        description = "Understated warm surfaces, refined typography, and champagne accents",
        defaultAccent = AmbientColor.CHAMPAGNE
    ),
    CLASSIC(
        displayName = "Classic",
        description = "Timeless instrument-cluster character with silver and white details",
        defaultAccent = AmbientColor.ICE_BLUE
    ),
    MODERN(
        displayName = "Modern",
        description = "Minimal futuristic cockpit with clean surfaces and ice-blue accents",
        defaultAccent = AmbientColor.ICE_BLUE
    );

    companion object {
        fun fromStored(raw: String?, default: DriveOsVisualTheme = CLASSIC): DriveOsVisualTheme {
            if (raw.isNullOrBlank()) return default
            return when (raw.uppercase()) {
                "SPORT", "PERFORMANCE_SPORT" -> SPORT
                "LUXURY", "LUXURY_OEM" -> LUXURY
                "CLASSIC", "EXECUTIVE_LOUNGE" -> CLASSIC
                "MODERN", "MINIMAL_DARK" -> MODERN
                else -> entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default
            }
        }
    }
}

enum class AmbientColor(
    val displayName: String,
    val color: Color,
    val softColor: Color,
    val nightColor: Color,
    val nightSoftColor: Color,
    val lightColor: Color,
    val lightSoftColor: Color,
    val onDarkAccent: Color,
    val onLightAccent: Color
) {
    ICE_BLUE(
        displayName = "Ice Blue",
        color = Color(0xFF5CD6F5),
        softColor = Color(0xFF133B4E),
        nightColor = Color(0xFF429BB5),
        nightSoftColor = Color(0xFF0D2532),
        lightColor = Color(0xFF0277B5),
        lightSoftColor = Color(0xFFD6EEF9),
        onDarkAccent = Color(0xFF04131B),
        onLightAccent = Color.White
    ),
    ELECTRIC_BLUE(
        displayName = "Electric Blue",
        color = Color(0xFF4F8FFF),
        softColor = Color(0xFF173264),
        nightColor = Color(0xFF3C71CC),
        nightSoftColor = Color(0xFF102242),
        lightColor = Color(0xFF1D56D8),
        lightSoftColor = Color(0xFFDCE7FE),
        onDarkAccent = Color(0xFF040B1A),
        onLightAccent = Color.White
    ),
    EMERALD(
        displayName = "Emerald",
        color = Color(0xFF34D399),
        softColor = Color(0xFF113D2E),
        nightColor = Color(0xFF289C73),
        nightSoftColor = Color(0xFF0B271D),
        lightColor = Color(0xFF047857),
        lightSoftColor = Color(0xFFD6F3E8),
        onDarkAccent = Color(0xFF041A11),
        onLightAccent = Color.White
    ),
    CHAMPAGNE(
        displayName = "Champagne",
        color = Color(0xFFDFBE78),
        softColor = Color(0xFF493A1A),
        nightColor = Color(0xFFB39557),
        nightSoftColor = Color(0xFF2E240F),
        lightColor = Color(0xFF8C661A),
        lightSoftColor = Color(0xFFF5ECDA),
        onDarkAccent = Color(0xFF191306),
        onLightAccent = Color.White
    ),
    RED(
        displayName = "Red",
        color = Color(0xFFF26663),
        softColor = Color(0xFF561B1B),
        nightColor = Color(0xFFC24947),
        nightSoftColor = Color(0xFF381212),
        lightColor = Color(0xFFC62828),
        lightSoftColor = Color(0xFFFBDCDC),
        onDarkAccent = Color(0xFF1B0505),
        onLightAccent = Color.White
    ),
    VIOLET(
        displayName = "Violet",
        color = Color(0xFFA78BFA),
        softColor = Color(0xFF33235E),
        nightColor = Color(0xFF836BC7),
        nightSoftColor = Color(0xFF21173D),
        lightColor = Color(0xFF6D28D9),
        lightSoftColor = Color(0xFFEBE2FE),
        onDarkAccent = Color(0xFF110924),
        onLightAccent = Color.White
    );

    fun accentFor(mode: EffectiveDisplayMode): Color = when (mode) {
        EffectiveDisplayMode.LIGHT -> lightColor
        EffectiveDisplayMode.DARK -> color
        EffectiveDisplayMode.NIGHT -> nightColor
    }

    fun softFor(mode: EffectiveDisplayMode): Color = when (mode) {
        EffectiveDisplayMode.LIGHT -> lightSoftColor
        EffectiveDisplayMode.DARK -> softColor
        EffectiveDisplayMode.NIGHT -> nightSoftColor
    }

    fun onAccentFor(mode: EffectiveDisplayMode): Color = when (mode) {
        EffectiveDisplayMode.LIGHT -> onLightAccent
        EffectiveDisplayMode.DARK, EffectiveDisplayMode.NIGHT -> onDarkAccent
    }

    companion object {
        const val PRESET_DEFAULT_TOKEN = "PRESET_DEFAULT"

        fun fromStoredOverride(raw: String?): AmbientColor? {
            if (raw.isNullOrBlank() || raw.equals(PRESET_DEFAULT_TOKEN, ignoreCase = true)) {
                return null
            }
            return when (raw.uppercase()) {
                "ICE_BLUE" -> ICE_BLUE
                "ELECTRIC_BLUE", "DEEP_BLUE" -> ELECTRIC_BLUE
                "EMERALD" -> EMERALD
                "CHAMPAGNE", "WARM_GOLD" -> CHAMPAGNE
                "RED", "ROSE" -> RED
                "VIOLET" -> VIOLET
                else -> entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
            }
        }
    }
}

enum class AppearanceMode(val displayName: String, val subtitle: String) {
    LIGHT("Light", "Crisp daytime contrast"),
    DARK("Dark", "Balanced dark cockpit"),
    NIGHT("Night", "Reduced-glare palette for night driving"),
    AUTOMATIC("Automatic", "Follows vehicle lighting, system theme, or night hours");

    companion object {
        fun fromStored(raw: String?, default: AppearanceMode = DARK): AppearanceMode {
            if (raw.isNullOrBlank()) return default
            return when (raw.uppercase()) {
                "LIGHT" -> LIGHT
                "DARK" -> DARK
                "NIGHT" -> NIGHT
                "AUTOMATIC", "AUTO" -> AUTOMATIC
                else -> entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default
            }
        }
    }
}

enum class EffectiveDisplayMode(val displayName: String) {
    LIGHT("Light"),
    DARK("Dark"),
    NIGHT("Night")
}

fun resolveEffectiveDisplayMode(
    selectedMode: AppearanceMode,
    isCarModeActive: Boolean,
    systemNightSignal: Boolean?,
    systemInDarkTheme: Boolean,
    isNightHour: Boolean
): EffectiveDisplayMode = when (selectedMode) {
    AppearanceMode.LIGHT -> EffectiveDisplayMode.LIGHT
    AppearanceMode.DARK -> EffectiveDisplayMode.DARK
    AppearanceMode.NIGHT -> EffectiveDisplayMode.NIGHT
    AppearanceMode.AUTOMATIC -> when {
        isCarModeActive && systemNightSignal == true -> EffectiveDisplayMode.NIGHT
        isCarModeActive && systemNightSignal == false -> EffectiveDisplayMode.LIGHT
        systemNightSignal == true -> if (isNightHour) EffectiveDisplayMode.NIGHT else EffectiveDisplayMode.DARK
        systemNightSignal == false -> EffectiveDisplayMode.LIGHT
        isNightHour -> EffectiveDisplayMode.NIGHT
        systemInDarkTheme -> EffectiveDisplayMode.DARK
        else -> EffectiveDisplayMode.LIGHT
    }
}

enum class DashboardWallpaper(val displayName: String) {
    MBUX_COCKPIT("Horizon Satin"),
    OBSIDIAN_SILK("Obsidian Plain"),
    MIDNIGHT_CARBON("Midnight Navy"),
    AURORA_MESH("Ambient Edge")
}

enum class ClockStyle(val displayName: String) {
    DIGITAL_LUXURY("Integrated Digital"),
    MINIMAL_CLEAN("Minimal"),
    TELEMETRY_DUAL("Telemetry")
}

enum class GaugeStyle(val displayName: String, val subtitle: String) {
    LUXURY("Luxury", "Balanced grand-tourer dual dial"),
    SPORT("Sport", "Central tachometer & performance bars"),
    MINIMAL("Minimal", "Large focal speed with clean horizon"),
    EXECUTIVE("Executive", "Full digital cockpit & ECU matrix")
}

enum class HomeInstrumentStyle(val displayName: String, val subtitle: String) {
    MINIMAL("Minimal", "Large digital GPS speed with subtle circular arc"),
    CLASSIC_CIRCULAR("Classic Circular", "Graduated circular dial, animated needle, and redline accents"),
    SPORT_BAR("Sport Bar", "Horizontal segmented digital display with speed graduations")
}

enum class DashboardLayoutStyle(val displayName: String) {
    WIDESCREEN_COCKPIT("Balanced Cockpit"),
    DRIVER_FOCUS("Driver Focus"),
    MEDIA_NAV_SPLIT("Media & Nav Focus")
}

@Immutable
data class DriveOsTokens(
    val bgObsidian: Color,
    val bgSecondary: Color,
    val surfaceRaised: Color,
    val surfaceElevated: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color = Color(0xFF050A10),
    val divider: Color,
    val success: Color,
    val warning: Color,
    val critical: Color,
    val isDark: Boolean,
    val isNightMode: Boolean = false,
    val visualTheme: DriveOsVisualTheme = DriveOsVisualTheme.CLASSIC,
    val effectiveDisplayMode: EffectiveDisplayMode = EffectiveDisplayMode.DARK,
    val cardCornerRadius: Dp = 12.dp,
    val buttonCornerRadius: Dp = 10.dp,
    val dialFaceCenter: Color = Color(0xFF121722),
    val dialFaceEdge: Color = Color(0xFF040609),
    val dialBezelHighlight: Color = Color(0xFFDFE6F0),
    val dialBezelShadow: Color = Color(0xFF333B47),
    val dialNumeralColor: Color = Color(0xFFF2F5FA),
    val dialRedlineColor: Color = Color(0xFFE53935),
    val needleCoreColor: Color = Color(0xFFFF2424)
)

fun buildDriveOsTokens(
    visualTheme: DriveOsVisualTheme,
    effectiveMode: EffectiveDisplayMode,
    accentOverride: AmbientColor? = null
): DriveOsTokens {
    val activeAccent = accentOverride ?: visualTheme.defaultAccent
    val accent = activeAccent.accentFor(effectiveMode)
    val accentSoft = activeAccent.softFor(effectiveMode)
    val onAccent = activeAccent.onAccentFor(effectiveMode)
    val isDark = effectiveMode != EffectiveDisplayMode.LIGHT
    val isNight = effectiveMode == EffectiveDisplayMode.NIGHT

    val cardRadius = when (visualTheme) {
        DriveOsVisualTheme.SPORT -> 10.dp
        DriveOsVisualTheme.LUXURY -> 16.dp
        DriveOsVisualTheme.CLASSIC -> 12.dp
        DriveOsVisualTheme.MODERN -> 16.dp
    }
    val buttonRadius = when (visualTheme) {
        DriveOsVisualTheme.SPORT -> 8.dp
        DriveOsVisualTheme.LUXURY -> 14.dp
        DriveOsVisualTheme.CLASSIC -> 10.dp
        DriveOsVisualTheme.MODERN -> 14.dp
    }

    val statusSuccess = when (effectiveMode) {
        EffectiveDisplayMode.LIGHT -> Color(0xFF047857)
        EffectiveDisplayMode.DARK -> Color(0xFF34D399)
        EffectiveDisplayMode.NIGHT -> Color(0xFF289E74)
    }
    val statusWarning = when (effectiveMode) {
        EffectiveDisplayMode.LIGHT -> Color(0xFFB45309)
        EffectiveDisplayMode.DARK -> Color(0xFFFBBF24)
        EffectiveDisplayMode.NIGHT -> Color(0xFFC4921D)
    }
    val statusCritical = when (effectiveMode) {
        EffectiveDisplayMode.LIGHT -> Color(0xFFC62828)
        EffectiveDisplayMode.DARK -> Color(0xFFF87171)
        EffectiveDisplayMode.NIGHT -> Color(0xFFC95555)
    }
    val redline = when (effectiveMode) {
        EffectiveDisplayMode.LIGHT -> Color(0xFFD32F2F)
        EffectiveDisplayMode.DARK -> Color(0xFFE53935)
        EffectiveDisplayMode.NIGHT -> Color(0xFFB83230)
    }
    val needle = when (effectiveMode) {
        EffectiveDisplayMode.LIGHT -> Color(0xFFD92626)
        EffectiveDisplayMode.DARK -> Color(0xFFFF2424)
        EffectiveDisplayMode.NIGHT -> Color(0xFFD12828)
    }

    return when (effectiveMode) {
        EffectiveDisplayMode.LIGHT -> when (visualTheme) {
            DriveOsVisualTheme.SPORT -> DriveOsTokens(
                bgObsidian = Color(0xFFEFF3F8),
                bgSecondary = Color(0xFFE3EAF3),
                surfaceRaised = Color(0xFFFFFFFF),
                surfaceElevated = Color(0xFFF6F9FD),
                textPrimary = Color(0xFF0D1420),
                textSecondary = Color(0xFF425166),
                textMuted = Color(0xFF607085),
                accent = accent,
                accentSoft = accentSoft,
                onAccent = onAccent,
                divider = Color(0xFFCFD9E6),
                success = statusSuccess,
                warning = statusWarning,
                critical = statusCritical,
                isDark = false,
                isNightMode = false,
                visualTheme = visualTheme,
                effectiveDisplayMode = effectiveMode,
                cardCornerRadius = cardRadius,
                buttonCornerRadius = buttonRadius,
                dialFaceCenter = Color(0xFFFFFFFF),
                dialFaceEdge = Color(0xFFE5ECF4),
                dialBezelHighlight = Color(0xFF8C9BB0),
                dialBezelShadow = Color(0xFFCBD5E1),
                dialNumeralColor = Color(0xFF0D1420),
                dialRedlineColor = redline,
                needleCoreColor = needle
            )
            DriveOsVisualTheme.LUXURY -> DriveOsTokens(
                bgObsidian = Color(0xFFF7F4EE),
                bgSecondary = Color(0xFFEDE7DC),
                surfaceRaised = Color(0xFFFFFDFA),
                surfaceElevated = Color(0xFFFBF8F2),
                textPrimary = Color(0xFF1D1914),
                textSecondary = Color(0xFF5A5146),
                textMuted = Color(0xFF7A7063),
                accent = accent,
                accentSoft = accentSoft,
                onAccent = onAccent,
                divider = Color(0xFFDED5C7),
                success = statusSuccess,
                warning = statusWarning,
                critical = statusCritical,
                isDark = false,
                isNightMode = false,
                visualTheme = visualTheme,
                effectiveDisplayMode = effectiveMode,
                cardCornerRadius = cardRadius,
                buttonCornerRadius = buttonRadius,
                dialFaceCenter = Color(0xFFFFFDF8),
                dialFaceEdge = Color(0xFFECE5D8),
                dialBezelHighlight = Color(0xFFB59E70),
                dialBezelShadow = Color(0xFFD6CCBA),
                dialNumeralColor = Color(0xFF1D1914),
                dialRedlineColor = redline,
                needleCoreColor = needle
            )
            DriveOsVisualTheme.CLASSIC -> DriveOsTokens(
                bgObsidian = Color(0xFFF2F4F7),
                bgSecondary = Color(0xFFE6E9EE),
                surfaceRaised = Color(0xFFFFFFFF),
                surfaceElevated = Color(0xFFF8F9FB),
                textPrimary = Color(0xFF12161C),
                textSecondary = Color(0xFF4B5460),
                textMuted = Color(0xFF6A7380),
                accent = accent,
                accentSoft = accentSoft,
                onAccent = onAccent,
                divider = Color(0xFFD3D9E2),
                success = statusSuccess,
                warning = statusWarning,
                critical = statusCritical,
                isDark = false,
                isNightMode = false,
                visualTheme = visualTheme,
                effectiveDisplayMode = effectiveMode,
                cardCornerRadius = cardRadius,
                buttonCornerRadius = buttonRadius,
                dialFaceCenter = Color(0xFFFFFFFF),
                dialFaceEdge = Color(0xFFE7EBEF),
                dialBezelHighlight = Color(0xFF9AA4B2),
                dialBezelShadow = Color(0xFFD0D6DE),
                dialNumeralColor = Color(0xFF12161C),
                dialRedlineColor = redline,
                needleCoreColor = needle
            )
            DriveOsVisualTheme.MODERN -> DriveOsTokens(
                bgObsidian = Color(0xFFF4F8FB),
                bgSecondary = Color(0xFFE9F0F6),
                surfaceRaised = Color(0xFFFFFFFF),
                surfaceElevated = Color(0xFFF9FCFE),
                textPrimary = Color(0xFF0E1722),
                textSecondary = Color(0xFF4A5A6B),
                textMuted = Color(0xFF67788A),
                accent = accent,
                accentSoft = accentSoft,
                onAccent = onAccent,
                divider = Color(0xFFD6E2EC),
                success = statusSuccess,
                warning = statusWarning,
                critical = statusCritical,
                isDark = false,
                isNightMode = false,
                visualTheme = visualTheme,
                effectiveDisplayMode = effectiveMode,
                cardCornerRadius = cardRadius,
                buttonCornerRadius = buttonRadius,
                dialFaceCenter = Color(0xFFFFFFFF),
                dialFaceEdge = Color(0xFFEBF2F8),
                dialBezelHighlight = Color(0xFF9FB4C7),
                dialBezelShadow = Color(0xFFD4E0EA),
                dialNumeralColor = Color(0xFF0E1722),
                dialRedlineColor = redline,
                needleCoreColor = needle
            )
        }

        EffectiveDisplayMode.DARK -> when (visualTheme) {
            DriveOsVisualTheme.SPORT -> DriveOsTokens(
                bgObsidian = Color(0xFF080B10),
                bgSecondary = Color(0xFF0F141C),
                surfaceRaised = Color(0xFF161D28),
                surfaceElevated = Color(0xFF1D2736),
                textPrimary = Color(0xFFF3F6FA),
                textSecondary = Color(0xFFA2B0C2),
                textMuted = Color(0xFF6C7A8C),
                accent = accent,
                accentSoft = accentSoft,
                onAccent = onAccent,
                divider = Color(0xFF232D3D),
                success = statusSuccess,
                warning = statusWarning,
                critical = statusCritical,
                isDark = true,
                isNightMode = false,
                visualTheme = visualTheme,
                effectiveDisplayMode = effectiveMode,
                cardCornerRadius = cardRadius,
                buttonCornerRadius = buttonRadius,
                dialFaceCenter = Color(0xFF121824),
                dialFaceEdge = Color(0xFF04060A),
                dialBezelHighlight = Color(0xFFC2D0E3),
                dialBezelShadow = Color(0xFF2A3445),
                dialNumeralColor = Color(0xFFF4F7FB),
                dialRedlineColor = redline,
                needleCoreColor = needle
            )
            DriveOsVisualTheme.LUXURY -> DriveOsTokens(
                bgObsidian = Color(0xFF0B0A08),
                bgSecondary = Color(0xFF14120F),
                surfaceRaised = Color(0xFF1C1915),
                surfaceElevated = Color(0xFF25211B),
                textPrimary = Color(0xFFF5F1EA),
                textSecondary = Color(0xFFB5ACA0),
                textMuted = Color(0xFF7D7469),
                accent = accent,
                accentSoft = accentSoft,
                onAccent = onAccent,
                divider = Color(0xFF2C261F),
                success = statusSuccess,
                warning = statusWarning,
                critical = statusCritical,
                isDark = true,
                isNightMode = false,
                visualTheme = visualTheme,
                effectiveDisplayMode = effectiveMode,
                cardCornerRadius = cardRadius,
                buttonCornerRadius = buttonRadius,
                dialFaceCenter = Color(0xFF171410),
                dialFaceEdge = Color(0xFF060504),
                dialBezelHighlight = Color(0xFFDCC9A3),
                dialBezelShadow = Color(0xFF3E3527),
                dialNumeralColor = Color(0xFFF6F1E7),
                dialRedlineColor = redline,
                needleCoreColor = needle
            )
            DriveOsVisualTheme.CLASSIC -> DriveOsTokens(
                bgObsidian = Color(0xFF0A0D12),
                bgSecondary = Color(0xFF12161E),
                surfaceRaised = Color(0xFF191F29),
                surfaceElevated = Color(0xFF212936),
                textPrimary = Color(0xFFF2F5F8),
                textSecondary = Color(0xFFA7B0BA),
                textMuted = Color(0xFF717B87),
                accent = accent,
                accentSoft = accentSoft,
                onAccent = onAccent,
                divider = Color(0xFF262F3C),
                success = statusSuccess,
                warning = statusWarning,
                critical = statusCritical,
                isDark = true,
                isNightMode = false,
                visualTheme = visualTheme,
                effectiveDisplayMode = effectiveMode,
                cardCornerRadius = cardRadius,
                buttonCornerRadius = buttonRadius,
                dialFaceCenter = Color(0xFF141922),
                dialFaceEdge = Color(0xFF05070A),
                dialBezelHighlight = Color(0xFFE6ECF2),
                dialBezelShadow = Color(0xFF36404E),
                dialNumeralColor = Color(0xFFF5F7FA),
                dialRedlineColor = redline,
                needleCoreColor = needle
            )
            DriveOsVisualTheme.MODERN -> DriveOsTokens(
                bgObsidian = Color(0xFF05080D),
                bgSecondary = Color(0xFF0B1119),
                surfaceRaised = Color(0xFF111924),
                surfaceElevated = Color(0xFF172231),
                textPrimary = Color(0xFFECF3F8),
                textSecondary = Color(0xFF93A5B8),
                textMuted = Color(0xFF607285),
                accent = accent,
                accentSoft = accentSoft,
                onAccent = onAccent,
                divider = Color(0xFF1B2736),
                success = statusSuccess,
                warning = statusWarning,
                critical = statusCritical,
                isDark = true,
                isNightMode = false,
                visualTheme = visualTheme,
                effectiveDisplayMode = effectiveMode,
                cardCornerRadius = cardRadius,
                buttonCornerRadius = buttonRadius,
                dialFaceCenter = Color(0xFF0D141E),
                dialFaceEdge = Color(0xFF030508),
                dialBezelHighlight = Color(0xFFBBD2E6),
                dialBezelShadow = Color(0xFF253242),
                dialNumeralColor = Color(0xFFEDF4FA),
                dialRedlineColor = redline,
                needleCoreColor = needle
            )
        }

        EffectiveDisplayMode.NIGHT -> when (visualTheme) {
            DriveOsVisualTheme.SPORT -> DriveOsTokens(
                bgObsidian = Color(0xFF020305),
                bgSecondary = Color(0xFF06090D),
                surfaceRaised = Color(0xFF0B1016),
                surfaceElevated = Color(0xFF111822),
                textPrimary = Color(0xFFCAD4E0),
                textSecondary = Color(0xFF8190A2),
                textMuted = Color(0xFF566373),
                accent = accent,
                accentSoft = accentSoft,
                onAccent = onAccent,
                divider = Color(0xFF161E29),
                success = statusSuccess,
                warning = statusWarning,
                critical = statusCritical,
                isDark = true,
                isNightMode = true,
                visualTheme = visualTheme,
                effectiveDisplayMode = effectiveMode,
                cardCornerRadius = cardRadius,
                buttonCornerRadius = buttonRadius,
                dialFaceCenter = Color(0xFF080C12),
                dialFaceEdge = Color(0xFF010203),
                dialBezelHighlight = Color(0xFF6F7E91),
                dialBezelShadow = Color(0xFF1B222D),
                dialNumeralColor = Color(0xFFC9D4E2),
                dialRedlineColor = redline,
                needleCoreColor = needle
            )
            DriveOsVisualTheme.LUXURY -> DriveOsTokens(
                bgObsidian = Color(0xFF030302),
                bgSecondary = Color(0xFF080706),
                surfaceRaised = Color(0xFF0F0D0A),
                surfaceElevated = Color(0xFF16130F),
                textPrimary = Color(0xFFD1C9BD),
                textSecondary = Color(0xFF8C8478),
                textMuted = Color(0xFF5E574D),
                accent = accent,
                accentSoft = accentSoft,
                onAccent = onAccent,
                divider = Color(0xFF1C1812),
                success = statusSuccess,
                warning = statusWarning,
                critical = statusCritical,
                isDark = true,
                isNightMode = true,
                visualTheme = visualTheme,
                effectiveDisplayMode = effectiveMode,
                cardCornerRadius = cardRadius,
                buttonCornerRadius = buttonRadius,
                dialFaceCenter = Color(0xFF0A0907),
                dialFaceEdge = Color(0xFF020201),
                dialBezelHighlight = Color(0xFF8E7E60),
                dialBezelShadow = Color(0xFF241E16),
                dialNumeralColor = Color(0xFFD5CCB9),
                dialRedlineColor = redline,
                needleCoreColor = needle
            )
            DriveOsVisualTheme.CLASSIC -> DriveOsTokens(
                bgObsidian = Color(0xFF020304),
                bgSecondary = Color(0xFF07090C),
                surfaceRaised = Color(0xFF0D1016),
                surfaceElevated = Color(0xFF131820),
                textPrimary = Color(0xFFCDD4DC),
                textSecondary = Color(0xFF848D99),
                textMuted = Color(0xFF5A626E),
                accent = accent,
                accentSoft = accentSoft,
                onAccent = onAccent,
                divider = Color(0xFF181E27),
                success = statusSuccess,
                warning = statusWarning,
                critical = statusCritical,
                isDark = true,
                isNightMode = true,
                visualTheme = visualTheme,
                effectiveDisplayMode = effectiveMode,
                cardCornerRadius = cardRadius,
                buttonCornerRadius = buttonRadius,
                dialFaceCenter = Color(0xFF090C10),
                dialFaceEdge = Color(0xFF010203),
                dialBezelHighlight = Color(0xFF86909C),
                dialBezelShadow = Color(0xFF1E242D),
                dialNumeralColor = Color(0xFFD0D7DF),
                dialRedlineColor = redline,
                needleCoreColor = needle
            )
            DriveOsVisualTheme.MODERN -> DriveOsTokens(
                bgObsidian = Color(0xFF010204),
                bgSecondary = Color(0xFF05080D),
                surfaceRaised = Color(0xFF090F17),
                surfaceElevated = Color(0xFF0F1722),
                textPrimary = Color(0xFFC8D5E0),
                textSecondary = Color(0xFF7B8FA3),
                textMuted = Color(0xFF516375),
                accent = accent,
                accentSoft = accentSoft,
                onAccent = onAccent,
                divider = Color(0xFF131C28),
                success = statusSuccess,
                warning = statusWarning,
                critical = statusCritical,
                isDark = true,
                isNightMode = true,
                visualTheme = visualTheme,
                effectiveDisplayMode = effectiveMode,
                cardCornerRadius = cardRadius,
                buttonCornerRadius = buttonRadius,
                dialFaceCenter = Color(0xFF060A10),
                dialFaceEdge = Color(0xFF010203),
                dialBezelHighlight = Color(0xFF6B8196),
                dialBezelShadow = Color(0xFF17202B),
                dialNumeralColor = Color(0xFFC8D6E3),
                dialRedlineColor = redline,
                needleCoreColor = needle
            )
        }
    }
}

val LocalDriveOsColors = staticCompositionLocalOf {
    buildDriveOsTokens(
        visualTheme = DriveOsVisualTheme.CLASSIC,
        effectiveMode = EffectiveDisplayMode.DARK,
        accentOverride = null
    )
}

object DriveOsSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

val PlusJakartaFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
val InterFamily = FontFamily(Font(R.font.inter, FontWeight.Normal))
val SpaceGroteskFamily = FontFamily(Font(R.font.space_grotesk, FontWeight.Normal))
val EurostileFamily = FontFamily(Font(R.font.michroma, FontWeight.Normal))

fun typographyForVisualTheme(visualTheme: DriveOsVisualTheme): Typography {
    val headingFamily = when (visualTheme) {
        DriveOsVisualTheme.SPORT -> SpaceGroteskFamily
        DriveOsVisualTheme.LUXURY -> PlusJakartaFamily
        DriveOsVisualTheme.CLASSIC -> PlusJakartaFamily
        DriveOsVisualTheme.MODERN -> SpaceGroteskFamily
    }
    val bodyFamily = when (visualTheme) {
        DriveOsVisualTheme.SPORT -> SpaceGroteskFamily
        DriveOsVisualTheme.LUXURY -> PlusJakartaFamily
        DriveOsVisualTheme.CLASSIC -> InterFamily
        DriveOsVisualTheme.MODERN -> InterFamily
    }
    val titleSpacing = when (visualTheme) {
        DriveOsVisualTheme.SPORT -> 0.4.sp
        DriveOsVisualTheme.LUXURY -> 0.35.sp
        DriveOsVisualTheme.CLASSIC -> 0.15.sp
        DriveOsVisualTheme.MODERN -> 0.25.sp
    }

    return Typography(
        displayLarge = TextStyle(
            fontFamily = EurostileFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 56.sp,
            lineHeight = 62.sp,
            letterSpacing = 0.5.sp,
            fontFeatureSettings = "tnum"
        ),
        displayMedium = TextStyle(
            fontFamily = EurostileFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 38.sp,
            lineHeight = 44.sp,
            letterSpacing = 0.25.sp,
            fontFeatureSettings = "tnum"
        ),
        displaySmall = TextStyle(
            fontFamily = EurostileFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            letterSpacing = 0.25.sp,
            fontFeatureSettings = "tnum"
        ),
        headlineLarge = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            letterSpacing = titleSpacing
        ),
        headlineMedium = TextStyle(
            fontFamily = headingFamily,
            fontWeight = if (visualTheme == DriveOsVisualTheme.LUXURY) FontWeight.Normal else FontWeight.Medium,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = titleSpacing
        ),
        titleLarge = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            letterSpacing = titleSpacing
        ),
        titleMedium = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 21.sp,
            letterSpacing = titleSpacing * 0.6f
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 21.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        labelLarge = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = if (visualTheme == DriveOsVisualTheme.SPORT) 0.4.sp else 0.15.sp
        ),
        labelSmall = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            letterSpacing = if (visualTheme == DriveOsVisualTheme.LUXURY) 0.6.sp else 0.4.sp
        )
    )
}

fun shapesForVisualTheme(visualTheme: DriveOsVisualTheme): Shapes = when (visualTheme) {
    DriveOsVisualTheme.SPORT -> Shapes(
        small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(10.dp),
        large = RoundedCornerShape(12.dp),
        extraLarge = RoundedCornerShape(16.dp)
    )
    DriveOsVisualTheme.LUXURY -> Shapes(
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(20.dp),
        extraLarge = RoundedCornerShape(24.dp)
    )
    DriveOsVisualTheme.CLASSIC -> Shapes(
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(16.dp),
        extraLarge = RoundedCornerShape(20.dp)
    )
    DriveOsVisualTheme.MODERN -> Shapes(
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(14.dp),
        large = RoundedCornerShape(18.dp),
        extraLarge = RoundedCornerShape(22.dp)
    )
}

val DriveOsTypography = typographyForVisualTheme(DriveOsVisualTheme.CLASSIC)
val DriveOsShapes = shapesForVisualTheme(DriveOsVisualTheme.CLASSIC)

@Composable
fun DriveOsTheme(
    visualTheme: DriveOsVisualTheme = DriveOsVisualTheme.CLASSIC,
    accentOverride: AmbientColor? = null,
    effectiveDisplayMode: EffectiveDisplayMode = EffectiveDisplayMode.DARK,
    content: @Composable () -> Unit
) {
    val tokens = buildDriveOsTokens(
        visualTheme = visualTheme,
        effectiveMode = effectiveDisplayMode,
        accentOverride = accentOverride
    )

    val colorScheme = if (tokens.isDark) {
        darkColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.onAccent,
            primaryContainer = tokens.accentSoft,
            onPrimaryContainer = tokens.textPrimary,
            inversePrimary = (accentOverride ?: visualTheme.defaultAccent).lightColor,
            secondary = tokens.textSecondary,
            onSecondary = tokens.bgObsidian,
            secondaryContainer = tokens.surfaceElevated,
            onSecondaryContainer = tokens.textPrimary,
            tertiary = tokens.accent,
            onTertiary = tokens.onAccent,
            tertiaryContainer = tokens.accentSoft,
            onTertiaryContainer = tokens.textPrimary,
            background = tokens.bgObsidian,
            onBackground = tokens.textPrimary,
            surface = tokens.bgSecondary,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surfaceRaised,
            onSurfaceVariant = tokens.textSecondary,
            surfaceDim = tokens.bgObsidian,
            surfaceBright = tokens.surfaceElevated,
            surfaceContainerLowest = tokens.bgObsidian,
            surfaceContainerLow = tokens.bgSecondary,
            surfaceContainer = tokens.surfaceRaised,
            surfaceContainerHigh = tokens.surfaceElevated,
            surfaceContainerHighest = tokens.surfaceElevated,
            inverseSurface = Color(0xFFE7EDF3),
            inverseOnSurface = Color(0xFF0F172A),
            outline = tokens.divider,
            outlineVariant = tokens.divider,
            error = tokens.critical,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.onAccent,
            primaryContainer = tokens.accentSoft,
            onPrimaryContainer = tokens.textPrimary,
            inversePrimary = (accentOverride ?: visualTheme.defaultAccent).color,
            secondary = tokens.textSecondary,
            onSecondary = Color.White,
            secondaryContainer = tokens.bgSecondary,
            onSecondaryContainer = tokens.textPrimary,
            tertiary = tokens.accent,
            onTertiary = tokens.onAccent,
            tertiaryContainer = tokens.accentSoft,
            onTertiaryContainer = tokens.textPrimary,
            background = tokens.bgObsidian,
            onBackground = tokens.textPrimary,
            surface = tokens.surfaceRaised,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.bgSecondary,
            onSurfaceVariant = tokens.textSecondary,
            surfaceDim = tokens.bgSecondary,
            surfaceBright = tokens.surfaceRaised,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = tokens.surfaceElevated,
            surfaceContainer = tokens.bgSecondary,
            surfaceContainerHigh = tokens.surfaceRaised,
            surfaceContainerHighest = tokens.bgSecondary,
            inverseSurface = Color(0xFF131E2A),
            inverseOnSurface = Color(0xFFEDF3F7),
            outline = tokens.divider,
            outlineVariant = tokens.divider,
            error = tokens.critical,
            onError = Color.White
        )
    }

    CompositionLocalProvider(
        LocalDriveOsColors provides tokens,
        LocalContentColor provides tokens.textPrimary
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typographyForVisualTheme(visualTheme),
            shapes = shapesForVisualTheme(visualTheme),
            content = content
        )
    }
}
