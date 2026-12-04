package com.samev1ultra.driveos.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samev1ultra.driveos.core.navigation.DriveOsRoutes
import com.samev1ultra.driveos.core.theme.DashboardWallpaper
import com.samev1ultra.driveos.core.theme.DriveOsVisualTheme
import com.samev1ultra.driveos.core.theme.EurostileFamily
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.data.repository.AppRepository
import com.samev1ultra.driveos.R

@Composable
fun AmbientWallpaperBackground(
    wallpaper: DashboardWallpaper,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    val bgBrush = when {
        t.isNightMode -> Brush.verticalGradient(
            colors = listOf(t.bgObsidian, t.bgSecondary.copy(alpha = 0.55f), t.bgObsidian)
        )
        t.visualTheme == DriveOsVisualTheme.SPORT -> Brush.radialGradient(
            colors = listOf(
                t.accentSoft.copy(alpha = if (t.isDark) 0.24f else 0.14f),
                t.bgSecondary,
                t.bgObsidian
            ),
            center = Offset(320f, 0f),
            radius = 1280f
        )
        t.visualTheme == DriveOsVisualTheme.LUXURY -> Brush.radialGradient(
            colors = listOf(
                t.accentSoft.copy(alpha = if (t.isDark) 0.18f else 0.12f),
                t.bgObsidian,
                t.bgSecondary
            ),
            center = Offset(640f, 200f),
            radius = 1350f
        )
        t.visualTheme == DriveOsVisualTheme.CLASSIC -> Brush.verticalGradient(
            colors = listOf(t.bgObsidian, t.bgSecondary, t.bgObsidian)
        )
        t.visualTheme == DriveOsVisualTheme.MODERN -> Brush.linearGradient(
            colors = listOf(t.bgObsidian, t.bgSecondary.copy(alpha = 0.85f), t.bgObsidian)
        )
        else -> when (wallpaper) {
            DashboardWallpaper.MBUX_COCKPIT -> Brush.verticalGradient(
                colors = listOf(t.bgObsidian, t.bgSecondary, t.bgObsidian)
            )
            DashboardWallpaper.OBSIDIAN_SILK -> Brush.verticalGradient(
                colors = listOf(t.bgObsidian, t.bgObsidian)
            )
            DashboardWallpaper.MIDNIGHT_CARBON -> Brush.linearGradient(
                colors = listOf(t.bgObsidian, t.bgSecondary)
            )
            DashboardWallpaper.AURORA_MESH -> Brush.radialGradient(
                colors = listOf(t.accentSoft.copy(alpha = if (t.isDark) 0.25f else 0.12f), t.bgObsidian),
                center = Offset(400f, 0f),
                radius = 1200f
            )
        }
    }
    Box(modifier = modifier.fillMaxSize().background(bgBrush))
}

@Composable
fun HmiHairlineHorizontal(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = LocalDriveOsColors.current.divider
    )
}

@Composable
fun HmiHairlineVertical(modifier: Modifier = Modifier) {
    VerticalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = LocalDriveOsColors.current.divider
    )
}

/**
 * Restrained automotive surface container used selectively where tonal grouping adds clarity.
 */
@Composable
fun HmiSurface(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = LocalDriveOsColors.current.cardCornerRadius,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val t = LocalDriveOsColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val bg = if (elevated) t.surfaceElevated else t.surfaceRaised

    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = bg,
        contentColor = t.textPrimary,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun HmiSectionTitle(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = t.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = t.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) trailing()
    }
}

@Composable
fun HorizontalTelemetryBar(
    label: String,
    valueText: String,
    fraction: Float,
    barColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    val anim by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "hmi_bar"
    )
    val fillColor = barColor ?: t.accent
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = t.textSecondary)
            Text(
                text = valueText,
                fontFamily = EurostileFamily,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = t.textPrimary
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(t.divider)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(anim)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(fillColor)
            )
        }
    }
}

data class TopLevelNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

val DriveOsTopNavItems = listOf(
    TopLevelNavItem(DriveOsRoutes.HOME, "Home", Icons.Outlined.Home, "nav_home"),
    TopLevelNavItem(DriveOsRoutes.APPS, "Apps", Icons.Outlined.Apps, "nav_apps"),
    TopLevelNavItem(DriveOsRoutes.DRIVING, "Driving", Icons.Outlined.Speed, "nav_driving"),
    TopLevelNavItem(DriveOsRoutes.MEDIA, "Media", Icons.Outlined.MusicNote, "nav_media"),
    TopLevelNavItem(DriveOsRoutes.SETTINGS, "Settings", Icons.Outlined.Settings, "nav_settings")
)

object DriveOsWindowBreakpoints {
    fun shouldUseNavRail(widthDp: Float): Boolean = widthDp >= 600f
    fun isLargeTablet(widthDp: Float): Boolean = widthDp >= 960f
    fun isLandscapeCockpit(widthDp: Float, heightDp: Float): Boolean =
        widthDp >= 680f && widthDp >= heightDp * 1.05f
    fun isPortraitTabletCockpit(widthDp: Float, heightDp: Float): Boolean =
        !isLandscapeCockpit(widthDp, heightDp) && widthDp >= 600f
}

/**
 * Slim left vertical rail for landscape cockpits.
 * Restrained active-state accent bar instead of oversized floating pills.
 */
@Composable
fun DriveOsNavRail(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    isLargeTablet: Boolean = false,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    val railWidth = if (isLargeTablet) 86.dp else 72.dp
    val itemHeight = if (isLargeTablet) 64.dp else 56.dp
    val iconSize = if (isLargeTablet) 24.dp else 22.dp

    Row(modifier = modifier.fillMaxHeight()) {
        BoxWithConstraints(
            modifier = Modifier
                .width(railWidth)
                .fillMaxHeight()
                .background(t.bgSecondary.copy(alpha = 0.94f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = maxHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = if (isLargeTablet) 16.dp else 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                DriveOsTopNavItems.forEach { item ->
                    val itemSelected = currentRoute == item.route
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(itemHeight)
                            .minimumInteractiveComponentSize()
                            .semantics(mergeDescendants = true) {
                                selected = itemSelected
                            }
                            .clickable(role = Role.Tab) { onNavigate(item.route) }
                            .testTag(item.testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        if (itemSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .width(3.dp)
                                    .height(if (isLargeTablet) 30.dp else 26.dp)
                                    .clip(RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp))
                                    .background(t.accent)
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = if (itemSelected) t.accent else t.textSecondary,
                                modifier = Modifier.size(iconSize)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = if (isLargeTablet) 12.sp else 11.sp,
                                fontWeight = if (itemSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (itemSelected) t.textPrimary else t.textMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        HmiHairlineVertical()
    }
}

/**
 * Clean automotive bottom bar for portrait screens with restrained top accent indicator.
 */
@Composable
fun DriveOsBottomBar(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(t.bgSecondary)
            .navigationBarsPadding()
    ) {
        HmiHairlineHorizontal()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DriveOsTopNavItems.forEach { item ->
                val itemSelected = currentRoute == item.route
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .minimumInteractiveComponentSize()
                        .semantics(mergeDescendants = true) {
                            selected = itemSelected
                        }
                        .clickable(role = Role.Tab) { onNavigate(item.route) }
                        .testTag(item.testTag),
                    contentAlignment = Alignment.Center
                ) {
                    if (itemSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .width(28.dp)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(bottomStart = 2.dp, bottomEnd = 2.dp))
                                .background(t.accent)
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = if (itemSelected) t.accent else t.textSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = item.label,
                            fontSize = 11.sp,
                            fontWeight = if (itemSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (itemSelected) t.textPrimary else t.textMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

fun weatherConditionIcon(code: Int, isDay: Boolean): ImageVector = when (code) {
    0, 1 -> if (isDay) Icons.Outlined.WbSunny else Icons.Outlined.DarkMode
    2, 3, 45, 48 -> Icons.Outlined.Cloud
    51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> Icons.Outlined.WaterDrop
    71, 73, 75, 77, 85, 86 -> Icons.Outlined.AcUnit
    95, 96, 99 -> Icons.Outlined.Thunderstorm
    else -> Icons.Outlined.Cloud
}

@Composable
fun InstalledAppIcon(
    packageName: String,
    appName: String,
    appRepository: AppRepository,
    modifier: Modifier = Modifier
) {
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, packageName) {
        value = appRepository.getAppIcon(packageName)
    }
    val t = LocalDriveOsColors.current
    if (iconBitmap != null) {
        Image(
            bitmap = iconBitmap!!,
            contentDescription = appName,
            modifier = modifier.clip(RoundedCornerShape(12.dp)),
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(12.dp))
                .background(t.surfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = appName.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = t.accent
            )
        }
    }
}

/**
 * Prominent blended automotive vehicle showcase with edge-feathered transparency in dark themes
 * and crisp silhouette fallback in light theme — free of boxes, headings, or decorative badges.
 */
@Composable
fun BlendedVehicleHero(
    modifier: Modifier = Modifier,
    contentDescription: String = "Vehicle profile"
) {
    val t = LocalDriveOsColors.current
    if (t.isDark) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_vehicle_silhouette),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        // Feather edges smoothly into the surrounding obsidian surface
                        drawRect(
                            brush = Brush.radialGradient(
                                0.0f to Color.Black,
                                0.72f to Color.Black,
                                1.0f to Color.Transparent,
                                center = Offset(size.width * 0.5f, size.height * 0.52f),
                                radius = size.width * 0.58f
                            ),
                            blendMode = BlendMode.DstIn
                        )
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.14f to Color.Black,
                                0.84f to Color.Black,
                                1.0f to Color.Transparent
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
            )
        }
    } else {
        LuxuryVehicleSilhouette(
            modifier = modifier
        )
    }
}
