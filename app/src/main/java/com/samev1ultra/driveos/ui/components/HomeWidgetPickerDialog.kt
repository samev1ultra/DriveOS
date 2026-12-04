package com.samev1ultra.driveos.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.core.widgets.AvailableWidgetAppGroup
import com.samev1ultra.driveos.core.widgets.AvailableWidgetOption

@Composable
fun HomeWidgetPickerDialog(
    groups: List<AvailableWidgetAppGroup>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onSelectWidget: (AvailableWidgetOption) -> Unit,
    onDismiss: () -> Unit
) {
    val t = LocalDriveOsColors.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedPackage by remember(groups) {
        mutableStateOf(groups.firstOrNull()?.packageName)
    }

    val filteredGroups = remember(groups, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            groups
        } else {
            groups.mapNotNull { group ->
                val matchesApp = group.appLabel.lowercase().contains(q)
                val matchingWidgets = if (matchesApp) {
                    group.widgets
                } else {
                    group.widgets.filter { it.widgetLabel.lowercase().contains(q) }
                }
                if (matchingWidgets.isEmpty()) null else group.copy(widgets = matchingWidgets)
            }
        }
    }

    val activeGroup = remember(filteredGroups, selectedPackage) {
        filteredGroups.firstOrNull { it.packageName == selectedPackage }
            ?: filteredGroups.firstOrNull()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            val wideLayout = maxWidth >= 640.dp
            val dialogMaxWidth = if (maxWidth >= 960.dp) 920.dp else maxWidth
            val dialogMaxHeight = (maxHeight * 0.92f).coerceAtLeast(360.dp)

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = t.bgSecondary,
                border = BorderStroke(1.dp, t.divider),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = dialogMaxWidth)
                    .heightIn(max = dialogMaxHeight)
                    .testTag("widget_picker_dialog")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header + Search
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Widgets,
                                contentDescription = null,
                                tint = t.accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "Add Home Widget",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = t.textPrimary
                                )
                                Text(
                                    text = "${groups.sumOf { it.widgets.size }} widgets from ${groups.size} apps",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = t.textSecondary
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Refresh widget list",
                                    tint = t.textSecondary
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("widget_picker_close_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Close widget picker",
                                    tint = t.textPrimary
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = t.textSecondary
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Clear search",
                                        tint = t.textMuted
                                    )
                                }
                            }
                        },
                        placeholder = {
                            Text("Search installed apps or widgets...", color = t.textMuted)
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = t.accent,
                            unfocusedBorderColor = t.divider,
                            focusedTextColor = t.textPrimary,
                            unfocusedTextColor = t.textPrimary,
                            focusedContainerColor = t.surfaceRaised,
                            unfocusedContainerColor = t.surfaceRaised
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("widget_picker_search")
                    )

                    Spacer(Modifier.height(10.dp))
                    HmiHairlineHorizontal()

                    when {
                        isLoading && groups.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = t.accent)
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = "Scanning installed app widgets...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = t.textSecondary
                                    )
                                }
                            }
                        }
                        filteredGroups.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Outlined.Widgets,
                                        contentDescription = null,
                                        tint = t.textMuted,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = if (searchQuery.isBlank()) {
                                            "No Android App Widgets found"
                                        } else {
                                            "No widgets match \"$searchQuery\""
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = t.textPrimary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Install apps that provide Android widgets (Music, Weather, Calendar, Clock) to add them here.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = t.textSecondary
                                    )
                                }
                            }
                        }
                        wideLayout -> {
                            // Tablet / Headunit 2-pane browser: Left App List + Right Widget Previews Grid
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                LazyColumn(
                                    modifier = Modifier
                                        .width(240.dp)
                                        .fillMaxHeight()
                                        .background(t.bgObsidian.copy(alpha = 0.4f)),
                                    contentPadding = PaddingValues(vertical = 8.dp)
                                ) {
                                    items(filteredGroups, key = { it.packageName }) { group ->
                                        val isSelected = activeGroup?.packageName == group.packageName
                                        val iconBitmap = rememberDrawableBitmap(group.appIcon, 72)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .clickable { selectedPackage = group.packageName }
                                                .background(if (isSelected) t.surfaceRaised else Color.Transparent)
                                                .padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (iconBitmap != null) {
                                                Image(
                                                    bitmap = iconBitmap,
                                                    contentDescription = group.appLabel,
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Outlined.Widgets,
                                                    contentDescription = group.appLabel,
                                                    tint = if (isSelected) t.accent else t.textSecondary,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = group.appLabel,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (isSelected) t.textPrimary else t.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${group.widgets.size} widget${if (group.widgets.size == 1) "" else "s"}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isSelected) t.accent else t.textMuted
                                                )
                                            }
                                        }
                                    }
                                }

                                HmiHairlineVertical()

                                val widgetsToShow = if (searchQuery.isNotBlank()) {
                                    filteredGroups.flatMap { it.widgets }
                                } else {
                                    activeGroup?.widgets.orEmpty()
                                }

                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = 210.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    contentPadding = PaddingValues(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(
                                        items = widgetsToShow,
                                        key = { "${it.packageName}/${it.className}" }
                                    ) { option ->
                                        WidgetOptionPreviewCard(
                                            option = option,
                                            showAppSubtitle = searchQuery.isNotBlank(),
                                            onSelect = { onSelectWidget(option) }
                                        )
                                    }
                                }
                            }
                        }
                        else -> {
                            // Phone Portrait: Grouped scrollable list with previews
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentPadding = PaddingValues(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                filteredGroups.forEach { group ->
                                    item(key = "hdr_${group.packageName}") {
                                        val iconBitmap = rememberDrawableBitmap(group.appIcon, 64)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(top = 4.dp)
                                        ) {
                                            if (iconBitmap != null) {
                                                Image(
                                                    bitmap = iconBitmap,
                                                    contentDescription = group.appLabel,
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(RoundedCornerShape(5.dp))
                                                )
                                            }
                                            Text(
                                                text = group.appLabel,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = t.textPrimary
                                            )
                                        }
                                    }
                                    items(
                                        items = group.widgets,
                                        key = { "${it.packageName}/${it.className}" }
                                    ) { option ->
                                        WidgetOptionPreviewCard(
                                            option = option,
                                            showAppSubtitle = false,
                                            onSelect = { onSelectWidget(option) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetOptionPreviewCard(
    option: AvailableWidgetOption,
    showAppSubtitle: Boolean,
    onSelect: () -> Unit
) {
    val t = LocalDriveOsColors.current
    val previewBitmap = rememberDrawableBitmap(option.previewDrawable, 320)

    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(14.dp),
        color = t.surfaceRaised,
        border = BorderStroke(1.dp, t.divider),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("widget_option_${option.packageName}_${option.className}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = option.widgetLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = t.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (showAppSubtitle) {
                        Text(
                            text = option.appLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = t.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = t.accentSoft
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Add",
                            tint = t.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${option.approxCols}×${option.approxRows}",
                            style = MaterialTheme.typography.labelSmall,
                            color = t.accent
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(t.bgObsidian.copy(alpha = 0.55f))
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap,
                        contentDescription = option.widgetLabel,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Widgets,
                        contentDescription = option.widgetLabel,
                        tint = t.textMuted,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val badges = buildList {
                    if (option.constraints.canResizeHorizontal || option.constraints.canResizeVertical) {
                        add("Resizable")
                    }
                    if (option.hasConfigureActivity) {
                        add("Configurable")
                    }
                }
                if (badges.isEmpty()) {
                    Text(
                        text = "${option.constraints.minWidthDp}×${option.constraints.minHeightDp} dp",
                        style = MaterialTheme.typography.labelSmall,
                        color = t.textMuted
                    )
                } else {
                    badges.forEach { badge ->
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = t.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberDrawableBitmap(drawable: Drawable?, maxPx: Int): ImageBitmap? {
    return remember(drawable, maxPx) {
        drawableToBitmap(drawable, maxPx)?.asImageBitmap()
    }
}

private fun drawableToBitmap(drawable: Drawable?, maxPx: Int): Bitmap? {
    if (drawable == null) return null
    val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxPx
    val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxPx
    val scale = minOf(1f, maxPx.toFloat() / maxOf(intrinsicW, intrinsicH).toFloat())
    val w = (intrinsicW * scale).toInt().coerceIn(24, maxPx)
    val h = (intrinsicH * scale).toInt().coerceIn(24, maxPx)
    return runCatching {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        bitmap
    }.getOrNull()
}
