package com.samev1ultra.driveos.launcher.appdrawer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.samev1ultra.driveos.core.settings.DriveOsSettings
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.data.repository.AppRepository
import com.samev1ultra.driveos.data.repository.InstalledApp
import com.samev1ultra.driveos.ui.components.HmiHairlineHorizontal
import com.samev1ultra.driveos.ui.components.InstalledAppIcon

private enum class AppDrawerFilter(val label: String) {
    ALL("All Apps"),
    FAVORITES("Favorites"),
    RECENTS("Recent"),
    NAVIGATION("Navigation")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    apps: List<InstalledApp>,
    isLoading: Boolean,
    settings: DriveOsSettings,
    appRepository: AppRepository,
    onLaunchApp: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onTogglePinnedShortcut: (String) -> Unit,
    onRefreshApps: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(AppDrawerFilter.ALL) }

    val filteredApps = remember(apps, searchQuery, selectedFilter, settings.favoriteAppPackages, settings.recentAppPackages) {
        val base = when (selectedFilter) {
            AppDrawerFilter.ALL -> apps
            AppDrawerFilter.FAVORITES -> apps.filter { it.packageName in settings.favoriteAppPackages }
            AppDrawerFilter.RECENTS -> {
                val map = apps.associateBy { it.packageName }
                settings.recentAppPackages.mapNotNull { map[it] }
            }
            AppDrawerFilter.NAVIGATION -> apps.filter { it.isNavigationApp }
        }
        if (searchQuery.isBlank()) base
        else base.filter { it.label.contains(searchQuery.trim(), ignoreCase = true) }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 760.dp
        val isLargeTablet = maxWidth >= 960.dp
        val hPad = if (isTablet) 28.dp else 20.dp
        val vPad = if (isTablet) 18.dp else 14.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = hPad, vertical = vPad)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search applications") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Outlined.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .testTag("app_drawer_search")
                    )
                }
                Spacer(Modifier.width(12.dp))
                IconButton(
                    onClick = onRefreshApps,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("app_drawer_refresh")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh installed apps", tint = t.textPrimary)
                }
            }

        Spacer(Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            items(AppDrawerFilter.entries.size) { index ->
                val filter = AppDrawerFilter.entries[index]
                val selected = selectedFilter == filter
                Column(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { selectedFilter = filter }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) t.textPrimary else t.textSecondary
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(32.dp)
                            .height(2.5.dp)
                            .background(if (selected) t.accent else androidx.compose.ui.graphics.Color.Transparent)
                    )
                }
            }
        }

        HmiHairlineHorizontal()
        Spacer(Modifier.height(12.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = t.accent)
            }
        } else if (filteredApps.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Icon(Icons.Outlined.Apps, contentDescription = null, tint = t.textMuted, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = when (selectedFilter) {
                            AppDrawerFilter.FAVORITES -> "No favorite applications yet"
                            AppDrawerFilter.RECENTS -> "No recently launched applications"
                            AppDrawerFilter.NAVIGATION -> "No compatible navigation apps detected"
                            AppDrawerFilter.ALL -> "No matching applications"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = t.textPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Use the star icon to favorite or the pin icon to add an app shortcut to Home.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = t.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = if (isLargeTablet) 152.dp else if (isTablet) 142.dp else 132.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(if (isTablet) 16.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(if (isTablet) 18.dp else 14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredApps, key = { it.packageName }) { app ->
                    val isFav = app.packageName in settings.favoriteAppPackages
                    val isPinned = app.packageName in settings.pinnedShortcutPackages

                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isPinned) t.surfaceRaised else androidx.compose.ui.graphics.Color.Transparent)
                            .combinedClickable(
                                onClick = { onLaunchApp(app.packageName) },
                                onLongClick = { onToggleFavorite(app.packageName) }
                            )
                            .padding(if (isTablet) 12.dp else 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            IconButton(
                                onClick = { onToggleFavorite(app.packageName) },
                                modifier = Modifier.size(if (isTablet) 36.dp else 32.dp).align(Alignment.CenterStart)
                            ) {
                                Icon(
                                    imageVector = if (isFav) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                                    contentDescription = "Favorite",
                                    tint = if (isFav) t.accent else t.textMuted,
                                    modifier = Modifier.size(if (isTablet) 18.dp else 16.dp)
                                )
                            }
                            if (app.isNavigationApp) {
                                Icon(
                                    imageVector = Icons.Outlined.Navigation,
                                    contentDescription = "Navigation app",
                                    tint = t.accent,
                                    modifier = Modifier.size(14.dp).align(Alignment.Center)
                                )
                            }
                            IconButton(
                                onClick = { onTogglePinnedShortcut(app.packageName) },
                                modifier = Modifier.size(if (isTablet) 36.dp else 32.dp).align(Alignment.CenterEnd)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PushPin,
                                    contentDescription = "Pin to Home",
                                    tint = if (isPinned) t.accent else t.textMuted,
                                    modifier = Modifier.size(if (isTablet) 18.dp else 16.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        InstalledAppIcon(
                            packageName = app.packageName,
                            appName = app.label,
                            appRepository = appRepository,
                            modifier = Modifier.size(if (isTablet) 64.dp else 56.dp)
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = t.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        }
    }
}
