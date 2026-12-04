package com.samev1ultra.driveos.features.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.samev1ultra.driveos.core.settings.BuiltInShortcut
import com.samev1ultra.driveos.core.settings.DriveOsSettings
import com.samev1ultra.driveos.core.settings.QuickAccessLogic
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.data.repository.AppRepository
import com.samev1ultra.driveos.data.repository.InstalledApp
import com.samev1ultra.driveos.ui.components.HmiHairlineHorizontal
import com.samev1ultra.driveos.ui.components.HmiSectionTitle
import com.samev1ultra.driveos.ui.components.InstalledAppIcon

fun builtInShortcutIcon(shortcut: BuiltInShortcut): ImageVector = when (shortcut) {
    BuiltInShortcut.OBD2 -> Icons.Outlined.Build
    BuiltInShortcut.VEHICLE -> Icons.Outlined.DirectionsCar
    BuiltInShortcut.CONTROLS -> Icons.Outlined.Tune
    BuiltInShortcut.DIAGNOSTICS -> Icons.Outlined.Memory
    BuiltInShortcut.DRIVING -> Icons.Outlined.Speed
    BuiltInShortcut.WEATHER -> Icons.Outlined.Cloud
}

@Composable
fun QuickAccessSettingsScreen(
    settings: DriveOsSettings,
    installedApps: List<InstalledApp>,
    appRepository: AppRepository,
    onAssignSlot: (Int, String) -> Unit,
    onRemoveSlot: (Int) -> Unit,
    onResetDefaults: () -> Unit,
    onRefreshApps: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    val slots = remember(settings.quickAccessSlots) {
        QuickAccessLogic.normalize(settings.quickAccessSlots)
    }
    val appMap = remember(installedApps) {
        installedApps.associateBy { it.packageName }
    }
    var selectedSlotIndex by remember {
        mutableIntStateOf(slots.indexOfFirst { it.isBlank() }.let { if (it >= 0) it else 0 })
    }
    var searchQuery by remember { mutableStateOf("") }

    val filteredApps = remember(installedApps, searchQuery) {
        if (searchQuery.isBlank()) installedApps
        else installedApps.filter { it.label.contains(searchQuery.trim(), ignoreCase = true) }
    }

    fun assignAndAdvance(targetId: String) {
        onAssignSlot(selectedSlotIndex, targetId)
        val updated = QuickAccessLogic.assignSlot(slots, selectedSlotIndex, targetId)
        val nextEmpty = updated.indexOfFirst { it.isBlank() }
        if (nextEmpty != -1) {
            selectedSlotIndex = nextEmpty
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isTablet = maxWidth >= 760.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1040.dp),
            contentPadding = PaddingValues(
                horizontal = if (isTablet) 28.dp else 20.dp,
                vertical = if (isTablet) 18.dp else 14.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        item {
            HmiSectionTitle(
                title = "Home Quick Access Slots",
                subtitle = "Select a slot below, then choose a built-in action or installed app",
                trailing = {
                    OutlinedButton(
                        onClick = onResetDefaults,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = t.textPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("quick_access_reset_btn")
                    ) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset to Default")
                    }
                }
            )
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (index in 0 until QuickAccessLogic.SLOT_COUNT) {
                    val slotId = slots[index]
                    val isSelected = selectedSlotIndex == index
                    val builtIn = QuickAccessLogic.resolveBuiltIn(slotId)
                    val pkg = QuickAccessLogic.extractAppPackage(slotId)
                    val app = pkg?.let { appMap[it] }
                    val isUnavailableApp = pkg != null && app == null

                    val labelText = when {
                        builtIn != null -> builtIn.label
                        app != null -> app.label
                        isUnavailableApp -> "Unavailable"
                        else -> "Empty"
                    }

                    val slotShape = RoundedCornerShape(12.dp)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(slotShape)
                            .background(if (isSelected) t.surfaceElevated else t.surfaceRaised)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) t.accent else t.divider,
                                shape = slotShape
                            )
                            .clickable { selectedSlotIndex = index }
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                            .testTag("quick_access_config_slot_$index"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Slot ${index + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) t.accent else t.textMuted
                            )
                            if (slotId.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        onRemoveSlot(index)
                                        selectedSlotIndex = index
                                    },
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("quick_access_remove_slot_$index")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Remove Slot ${index + 1}",
                                        tint = t.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else {
                                Spacer(Modifier.size(28.dp))
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        Box(
                            modifier = Modifier.size(38.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                builtIn != null -> Icon(
                                    imageVector = builtInShortcutIcon(builtIn),
                                    contentDescription = builtIn.label,
                                    tint = t.accent,
                                    modifier = Modifier.size(26.dp)
                                )
                                app != null -> InstalledAppIcon(
                                    packageName = app.packageName,
                                    appName = app.label,
                                    appRepository = appRepository,
                                    modifier = Modifier.size(36.dp)
                                )
                                isUnavailableApp -> Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = "Unavailable app",
                                    tint = t.warning,
                                    modifier = Modifier.size(24.dp)
                                )
                                else -> Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = "Empty slot",
                                    tint = t.textMuted,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isUnavailableApp -> t.warning
                                slotId.isBlank() -> t.textMuted
                                else -> t.textPrimary
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "Editing Slot ${selectedSlotIndex + 1} — tap any shortcut or app below to assign or replace.",
                style = MaterialTheme.typography.bodyMedium,
                color = t.accent
            )
        }

        item { HmiHairlineHorizontal() }

        item {
            HmiSectionTitle(
                title = "Built-in DriveOS Shortcuts",
                subtitle = "Core cockpit modules"
            )
        }

        if (isTablet) {
            items(BuiltInShortcut.entries.chunked(2), key = { pair -> pair.first().id }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { shortcut ->
                        val assignedSlot = slots.indexOf(shortcut.id)
                        val alreadyAssignedElsewhere = assignedSlot != -1 && assignedSlot != selectedSlotIndex
                        val assignedHere = assignedSlot == selectedSlotIndex
                        BuiltInShortcutAssignCard(
                            shortcut = shortcut,
                            assignedSlot = assignedSlot,
                            assignedHere = assignedHere,
                            alreadyAssignedElsewhere = alreadyAssignedElsewhere,
                            onAssign = { assignAndAdvance(shortcut.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            items(BuiltInShortcut.entries, key = { it.id }) { shortcut ->
                val assignedSlot = slots.indexOf(shortcut.id)
                val alreadyAssignedElsewhere = assignedSlot != -1 && assignedSlot != selectedSlotIndex
                val assignedHere = assignedSlot == selectedSlotIndex
                BuiltInShortcutAssignCard(
                    shortcut = shortcut,
                    assignedSlot = assignedSlot,
                    assignedHere = assignedHere,
                    alreadyAssignedElsewhere = alreadyAssignedElsewhere,
                    onAssign = { assignAndAdvance(shortcut.id) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item { HmiHairlineHorizontal() }

        item {
            HmiSectionTitle(
                title = "Installed Applications",
                subtitle = "Launchable Android apps on this headunit",
                trailing = {
                    IconButton(onClick = onRefreshApps) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Refresh applications",
                            tint = t.textPrimary
                        )
                    }
                }
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search installed apps") },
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
                    .testTag("quick_access_app_search")
            )
        }

        if (filteredApps.isEmpty()) {
            item {
                Text(
                    text = if (installedApps.isEmpty()) "No launchable third-party apps detected." else "No matching applications.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = t.textSecondary
                )
            }
        } else if (isTablet) {
            items(filteredApps.chunked(2), key = { pair -> pair.first().packageName }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { app ->
                        val targetId = QuickAccessLogic.appSlotId(app.packageName)
                        val assignedSlot = slots.indexOf(targetId)
                        val alreadyAssignedElsewhere = assignedSlot != -1 && assignedSlot != selectedSlotIndex
                        val assignedHere = assignedSlot == selectedSlotIndex
                        InstalledAppAssignCard(
                            app = app,
                            appRepository = appRepository,
                            selectedSlotIndex = selectedSlotIndex,
                            assignedSlot = assignedSlot,
                            assignedHere = assignedHere,
                            alreadyAssignedElsewhere = alreadyAssignedElsewhere,
                            onAssign = { assignAndAdvance(targetId) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            items(filteredApps, key = { it.packageName }) { app ->
                val targetId = QuickAccessLogic.appSlotId(app.packageName)
                val assignedSlot = slots.indexOf(targetId)
                val alreadyAssignedElsewhere = assignedSlot != -1 && assignedSlot != selectedSlotIndex
                val assignedHere = assignedSlot == selectedSlotIndex
                InstalledAppAssignCard(
                    app = app,
                    appRepository = appRepository,
                    selectedSlotIndex = selectedSlotIndex,
                    assignedSlot = assignedSlot,
                    assignedHere = assignedHere,
                    alreadyAssignedElsewhere = alreadyAssignedElsewhere,
                    onAssign = { assignAndAdvance(targetId) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        }
    }
}

@Composable
private fun BuiltInShortcutAssignCard(
    shortcut: BuiltInShortcut,
    assignedSlot: Int,
    assignedHere: Boolean,
    alreadyAssignedElsewhere: Boolean,
    onAssign: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    Surface(
        onClick = {
            if (!alreadyAssignedElsewhere && !assignedHere) {
                onAssign()
            }
        },
        enabled = !alreadyAssignedElsewhere && !assignedHere,
        shape = RoundedCornerShape(10.dp),
        color = if (assignedHere) t.surfaceElevated else t.surfaceRaised,
        modifier = modifier.alpha(if (alreadyAssignedElsewhere) 0.55f else 1f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(t.bgSecondary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = builtInShortcutIcon(shortcut),
                        contentDescription = shortcut.label,
                        tint = t.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = shortcut.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = t.textPrimary
                    )
                    Text(
                        text = shortcut.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = t.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            Text(
                text = when {
                    assignedHere -> "Slot ${assignedSlot + 1} · Selected"
                    alreadyAssignedElsewhere -> "Slot ${assignedSlot + 1}"
                    else -> "Assign"
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (assignedSlot != -1) t.accent else t.textSecondary
            )
        }
    }
}

@Composable
private fun InstalledAppAssignCard(
    app: InstalledApp,
    appRepository: AppRepository,
    selectedSlotIndex: Int,
    assignedSlot: Int,
    assignedHere: Boolean,
    alreadyAssignedElsewhere: Boolean,
    onAssign: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    Surface(
        onClick = {
            if (!alreadyAssignedElsewhere && !assignedHere) {
                onAssign()
            }
        },
        enabled = !alreadyAssignedElsewhere && !assignedHere,
        shape = RoundedCornerShape(10.dp),
        color = if (assignedHere) t.surfaceElevated else t.surfaceRaised,
        modifier = modifier
            .alpha(if (alreadyAssignedElsewhere) 0.55f else 1f)
            .testTag("quick_access_app_${app.packageName}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InstalledAppIcon(
                    packageName = app.packageName,
                    appName = app.label,
                    appRepository = appRepository,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = t.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = t.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            Text(
                text = when {
                    assignedHere -> "Slot ${assignedSlot + 1} · Selected"
                    alreadyAssignedElsewhere -> "Slot ${assignedSlot + 1}"
                    else -> "Slot ${selectedSlotIndex + 1}"
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (assignedSlot != -1) t.accent else t.textSecondary
            )
        }
    }
}
