package com.samev1ultra.driveos.ui.components

import android.app.Activity
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color as AndroidColor
import android.view.Gravity
import android.widget.TextView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.samev1ultra.driveos.core.settings.DriveOsSettings
import com.samev1ultra.driveos.core.theme.LocalDriveOsColors
import com.samev1ultra.driveos.core.widgets.AvailableWidgetAppGroup
import com.samev1ultra.driveos.core.widgets.DriveOsAppWidgetController
import com.samev1ultra.driveos.core.widgets.DriveOsAppWidgetHostView
import com.samev1ultra.driveos.core.widgets.HomeWidgetPlacement
import com.samev1ultra.driveos.core.widgets.PlacedWidgetItem
import com.samev1ultra.driveos.core.widgets.WidgetAddFlowResult
import com.samev1ultra.driveos.core.widgets.WidgetGridLayoutEngine
import com.samev1ultra.driveos.core.widgets.WidgetGridSpec
import com.samev1ultra.driveos.core.widgets.WidgetSizeConstraints
import kotlin.math.hypot

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

@Composable
fun HomeAppWidgetsArea(
    settings: DriveOsSettings,
    appWidgetController: DriveOsAppWidgetController,
    availableWidgetGroups: List<AvailableWidgetAppGroup>,
    resolvedWidgetInfos: Map<Int, AppWidgetProviderInfo>,
    widgetCatalogLoaded: Boolean,
    isLoadingWidgets: Boolean,
    onRefreshAvailableWidgets: () -> Unit,
    onAddWidgetPlacement: (HomeWidgetPlacement, AppWidgetProviderInfo?) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onMoveWidget: (Int, Int) -> Unit,
    onReorderWidget: (Int, Int) -> Unit,
    onResizeWidget: (Int, Int, Int) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val activity = remember(context) { context.findHostActivity() }
    val shape = RoundedCornerShape(t.cardCornerRadius)

    var showPicker by remember { mutableStateOf(false) }
    var isEditMode by remember { mutableStateOf(false) }
    var selectedWidgetId by remember { mutableStateOf<Int?>(null) }
    var menuWidgetId by remember { mutableStateOf<Int?>(null) }
    var resizeWidgetId by remember { mutableStateOf<Int?>(null) }
    var draggingWidgetId by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var hoveredTargetWidgetId by remember { mutableStateOf<Int?>(null) }
    var latestGridSpec by remember { mutableStateOf<WidgetGridSpec?>(null) }

    val rawPlacements = settings.homeWidgets
    val placements = remember(rawPlacements, resolvedWidgetInfos) {
        rawPlacements.filter { resolvedWidgetInfos.containsKey(it.appWidgetId) }
    }

    val exitEditMode: () -> Unit = {
        isEditMode = false
        selectedWidgetId = null
        menuWidgetId = null
        resizeWidgetId = null
        draggingWidgetId = null
        dragOffset = Offset.Zero
        hoveredTargetWidgetId = null
    }

    val openWidgetPicker: () -> Unit = {
        onRefreshAvailableWidgets()
        showPicker = true
    }

    BackHandler(enabled = isEditMode) {
        exitEditMode()
    }

    LaunchedEffect(placements) {
        if (placements.isEmpty()) {
            exitEditMode()
        } else {
            val activeIds = placements.map { it.appWidgetId }.toSet()
            if (selectedWidgetId != null && selectedWidgetId !in activeIds) {
                selectedWidgetId = null
                menuWidgetId = null
                resizeWidgetId = null
            }
        }
    }

    val bindConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        val pending = appWidgetController.consumePendingBind() ?: return@rememberLauncherForActivityResult

        val granted = activityResult.resultCode == Activity.RESULT_OK
        val returnedId = activityResult.data
            ?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pending.appWidgetId)
            ?.takeIf { it > 0 }
            ?: pending.appWidgetId
        if (returnedId != pending.appWidgetId) {
            appWidgetController.deleteAppWidgetId(pending.appWidgetId)
        }

        val next = appWidgetController.continueAfterBindResult(
            granted = granted,
            appWidgetId = returnedId,
            info = pending.info,
            colSpan = pending.colSpan,
            rowSpan = pending.rowSpan
        )
        when (next) {
            is WidgetAddFlowResult.Added -> {
                showPicker = false
                onAddWidgetPlacement(next.placement, next.info)
            }
            is WidgetAddFlowResult.NeedsConfiguration -> {
                showPicker = false
                val hostActivity = activity
                if (hostActivity == null || !appWidgetController.launchConfigureActivity(hostActivity, next.pending)) {
                    onShowMessage("Unable to open widget configuration screen.")
                }
            }
            is WidgetAddFlowResult.Failed -> {
                onShowMessage(next.message)
            }
            is WidgetAddFlowResult.NeedsBindConsent -> Unit
        }
    }

    val containerBorderColor = if (isEditMode) t.accent.copy(alpha = 0.45f) else t.divider

    Surface(
        shape = shape,
        color = t.surfaceRaised.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, containerBorderColor),
        modifier = modifier
            .clip(shape)
            .testTag("dash_widgets_area")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (rawPlacements.isNotEmpty() && placements.isEmpty() && !widgetCatalogLoaded) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Loading widgets...",
                        style = MaterialTheme.typography.bodySmall,
                        color = t.textSecondary
                    )
                }
            } else if (placements.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onLongPress = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    openWidgetPicker()
                                }
                            )
                        }
                        .padding(18.dp)
                        .testTag("empty_widgets_long_press_area"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Widgets,
                            contentDescription = "Long-press to add widgets",
                            tint = t.accent.copy(alpha = 0.65f),
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Long-press to add widgets",
                            style = MaterialTheme.typography.bodySmall,
                            color = t.textMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val areaWidthDp = maxWidth.value
                    val areaHeightDp = maxHeight.value

                    val constraintsMap = remember(placements, resolvedWidgetInfos) {
                        placements.associate { placement ->
                            val info = resolvedWidgetInfos[placement.appWidgetId]
                            val constraints = if (info != null) {
                                WidgetSizeConstraints.fromProviderInfo(info)
                            } else {
                                WidgetSizeConstraints()
                            }
                            placement.appWidgetId to constraints
                        }
                    }

                    val layoutPlan = remember(placements, areaWidthDp, areaHeightDp, constraintsMap) {
                        val initialPlan = WidgetGridLayoutEngine.packWidgetsIntoPages(
                            placements = placements,
                            availableWidthDp = areaWidthDp,
                            availableHeightDp = areaHeightDp,
                            constraintsByWidgetId = constraintsMap
                        )
                        if (initialPlan.pages.size > 1) {
                            WidgetGridLayoutEngine.packWidgetsIntoPages(
                                placements = placements,
                                availableWidthDp = areaWidthDp,
                                availableHeightDp = (areaHeightDp - 14f).coerceAtLeast(100f),
                                constraintsByWidgetId = constraintsMap
                            )
                        } else {
                            initialPlan
                        }
                    }

                    LaunchedEffect(layoutPlan.grid) {
                        latestGridSpec = layoutPlan.grid
                    }

                    val pages = layoutPlan.pages
                    val pagerState = rememberPagerState(pageCount = { pages.size.coerceAtLeast(1) })
                    var knownWidgetIds by remember { mutableStateOf(placements.map { it.appWidgetId }.toSet()) }

                    LaunchedEffect(pages, placements) {
                        val currentIds = placements.map { it.appWidgetId }.toSet()
                        val newlyAddedIds = currentIds - knownWidgetIds
                        knownWidgetIds = currentIds
                        val targetId = newlyAddedIds.lastOrNull()
                        if (targetId != null) {
                            val targetPage = pages.indexOfFirst { page ->
                                page.items.any { it.placement.appWidgetId == targetId }
                            }
                            if (targetPage >= 0 && targetPage != pagerState.currentPage) {
                                pagerState.animateScrollToPage(targetPage)
                            }
                        }
                    }

                    Column(modifier = Modifier.fillMaxSize()) {
                        HorizontalPager(
                            state = pagerState,
                            userScrollEnabled = draggingWidgetId == null,
                            beyondViewportPageCount = 1,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) { pageIndex ->
                            val page = pages.getOrNull(pageIndex)
                            val pageItems = page?.items.orEmpty()

                            val currentIsEditMode by rememberUpdatedState(isEditMode)
                            val currentExitEditMode by rememberUpdatedState(exitEditMode)
                            val currentOpenPicker by rememberUpdatedState(openWidgetPicker)

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(Unit) {
                                        detectTapGestures(
                                            onTap = {
                                                if (currentIsEditMode) {
                                                    currentExitEditMode()
                                                }
                                            },
                                            onLongPress = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                currentExitEditMode()
                                                currentOpenPicker()
                                            }
                                        )
                                    }
                                    .testTag("widget_page_canvas_$pageIndex")
                            ) {
                                pageItems.forEach { item ->
                                    val widgetId = item.placement.appWidgetId
                                    key(widgetId) {
                                        val globalIndex = placements.indexOfFirst { it.appWidgetId == widgetId }
                                        val providerInfo = resolvedWidgetInfos[widgetId]
                                        val isDraggingThis = draggingWidgetId == widgetId
                                        val isSelected = selectedWidgetId == widgetId
                                        val isDropTarget = hoveredTargetWidgetId == widgetId &&
                                            draggingWidgetId != null &&
                                            draggingWidgetId != widgetId

                                        val animOffsetX by animateDpAsState(
                                            targetValue = item.offsetXdp.dp,
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                            label = "widget_x_$widgetId"
                                        )
                                        val animOffsetY by animateDpAsState(
                                            targetValue = item.offsetYdp.dp,
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                            label = "widget_y_$widgetId"
                                        )
                                        val animWidth by animateDpAsState(
                                            targetValue = item.widthDp.dp,
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                            label = "widget_w_$widgetId"
                                        )
                                        val animHeight by animateDpAsState(
                                            targetValue = item.heightDp.dp,
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                            label = "widget_h_$widgetId"
                                        )

                                        val currentPageItems by rememberUpdatedState(pageItems)
                                        val currentPlacements by rememberUpdatedState(placements)
                                        val currentItem by rememberUpdatedState(item)
                                        val currentOnReorderWidget by rememberUpdatedState(onReorderWidget)

                                        HostedAppWidgetCard(
                                            item = item,
                                            providerInfo = providerInfo,
                                            appWidgetController = appWidgetController,
                                            isEditMode = isEditMode,
                                            isSelected = isSelected,
                                            isDragging = isDraggingThis,
                                            isDropTarget = isDropTarget,
                                            isMenuExpanded = isEditMode && menuWidgetId == widgetId && !isDraggingThis,
                                            isResizingThis = isEditMode && resizeWidgetId == widgetId && !isDraggingThis,
                                            canMoveBackward = globalIndex > 0,
                                            canMoveForward = globalIndex in 0 until placements.lastIndex,
                                            onEnterEditAndSelect = {
                                                isEditMode = true
                                                selectedWidgetId = widgetId
                                                menuWidgetId = null
                                                resizeWidgetId = null
                                            },
                                            onTapInEditMode = {
                                                if (selectedWidgetId == widgetId) {
                                                    menuWidgetId = if (menuWidgetId == widgetId) null else widgetId
                                                } else {
                                                    selectedWidgetId = widgetId
                                                    menuWidgetId = null
                                                    resizeWidgetId = null
                                                }
                                            },
                                            onOpenMenu = {
                                                selectedWidgetId = widgetId
                                                resizeWidgetId = null
                                                menuWidgetId = widgetId
                                            },
                                            onDismissMenu = { menuWidgetId = null },
                                            onStartResize = {
                                                menuWidgetId = null
                                                selectedWidgetId = widgetId
                                                resizeWidgetId = widgetId
                                            },
                                            onFinishResize = { resizeWidgetId = null },
                                            onMoveBackward = {
                                                menuWidgetId = null
                                                onMoveWidget(widgetId, -1)
                                            },
                                            onMoveForward = {
                                                menuWidgetId = null
                                                onMoveWidget(widgetId, 1)
                                            },
                                            onResize = { newColSpan, newRowSpan ->
                                                onResizeWidget(widgetId, newColSpan, newRowSpan)
                                            },
                                            onReconfigure = {
                                                menuWidgetId = null
                                                val info = providerInfo ?: return@HostedAppWidgetCard
                                                val pending = appWidgetController.prepareReconfigure(
                                                    placement = item.placement,
                                                    info = info
                                                ) ?: return@HostedAppWidgetCard
                                                val hostActivity = activity
                                                if (hostActivity == null ||
                                                    !appWidgetController.launchConfigureActivity(hostActivity, pending)
                                                ) {
                                                    onShowMessage("Unable to open widget settings.")
                                                }
                                            },
                                            onAddAnotherWidget = {
                                                menuWidgetId = null
                                                openWidgetPicker()
                                            },
                                            onRemove = {
                                                menuWidgetId = null
                                                resizeWidgetId = null
                                                if (selectedWidgetId == widgetId) selectedWidgetId = null
                                                onRemoveWidget(widgetId)
                                            },
                                            modifier = Modifier
                                                .zIndex(
                                                    when {
                                                        isDraggingThis -> 20f
                                                        isSelected -> 6f
                                                        else -> 1f
                                                    }
                                                )
                                                .offset(
                                                    x = if (isDraggingThis) item.offsetXdp.dp else animOffsetX,
                                                    y = if (isDraggingThis) item.offsetYdp.dp else animOffsetY
                                                )
                                                .size(
                                                    width = if (isDraggingThis) item.widthDp.dp else animWidth,
                                                    height = if (isDraggingThis) item.heightDp.dp else animHeight
                                                )
                                                .graphicsLayer {
                                                    if (isDraggingThis) {
                                                        translationX = dragOffset.x
                                                        translationY = dragOffset.y
                                                    }
                                                }
                                                .pointerInput(isEditMode, widgetId) {
                                                    if (isEditMode) {
                                                        detectDragGestures(
                                                            onDragStart = {
                                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                draggingWidgetId = widgetId
                                                                selectedWidgetId = widgetId
                                                                menuWidgetId = null
                                                                resizeWidgetId = null
                                                                dragOffset = Offset.Zero
                                                                hoveredTargetWidgetId = null
                                                            },
                                                            onDrag = { change, dragAmount ->
                                                                change.consume()
                                                                dragOffset += dragAmount
                                                                val draggedItem = currentItem
                                                                val originCenterX = with(density) {
                                                                    (draggedItem.offsetXdp + draggedItem.widthDp / 2f).dp.toPx()
                                                                }
                                                                val originCenterY = with(density) {
                                                                    (draggedItem.offsetYdp + draggedItem.heightDp / 2f).dp.toPx()
                                                                }
                                                                val draggedCenterX = originCenterX + dragOffset.x
                                                                val draggedCenterY = originCenterY + dragOffset.y

                                                                hoveredTargetWidgetId = findDropTargetWidgetId(
                                                                    draggedWidgetId = widgetId,
                                                                    draggedCenterPx = Offset(draggedCenterX, draggedCenterY),
                                                                    pageItems = currentPageItems,
                                                                    density = density
                                                                )
                                                            },
                                                            onDragEnd = {
                                                                val targetId = hoveredTargetWidgetId
                                                                if (targetId != null && targetId != widgetId) {
                                                                    val targetIdx = currentPlacements.indexOfFirst {
                                                                        it.appWidgetId == targetId
                                                                    }
                                                                    if (targetIdx >= 0) {
                                                                        currentOnReorderWidget(widgetId, targetIdx)
                                                                    }
                                                                }
                                                                draggingWidgetId = null
                                                                dragOffset = Offset.Zero
                                                                hoveredTargetWidgetId = null
                                                            },
                                                            onDragCancel = {
                                                                draggingWidgetId = null
                                                                dragOffset = Offset.Zero
                                                                hoveredTargetWidgetId = null
                                                            }
                                                        )
                                                    }
                                                }
                                        )
                                    }
                                }
                            }
                        }

                        if (pages.size > 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp, top = 2.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                pages.indices.forEach { idx ->
                                    val selected = pagerState.currentPage == idx
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 3.dp)
                                            .size(width = if (selected) 16.dp else 6.dp, height = 6.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) t.accent else t.textMuted.copy(alpha = 0.45f))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Ephemeral edit-mode floating pill (completely absent during normal operation)
            AnimatedVisibility(
                visible = isEditMode && draggingWidgetId == null,
                enter = fadeIn() + scaleIn(initialScale = 0.92f),
                exit = fadeOut() + scaleOut(targetScale = 0.92f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .zIndex(30f)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = t.bgObsidian.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, t.accent.copy(alpha = 0.5f)),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Surface(
                            onClick = openWidgetPicker,
                            shape = RoundedCornerShape(8.dp),
                            color = t.accentSoft,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("edit_mode_add_widget_btn")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = "Add widget",
                                    tint = t.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = exitEditMode,
                            shape = RoundedCornerShape(8.dp),
                            color = t.accent,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("edit_mode_done_btn")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Done editing widgets",
                                    tint = t.onAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPicker) {
        HomeWidgetPickerDialog(
            groups = availableWidgetGroups,
            isLoading = isLoadingWidgets,
            onRefresh = onRefreshAvailableWidgets,
            onSelectWidget = { option ->
                val activeGrid = latestGridSpec ?: WidgetGridLayoutEngine.computeGridSpec(320f, 240f)
                val bounds = WidgetGridLayoutEngine.computeSpanBounds(option.constraints, activeGrid)

                when (
                    val result = appWidgetController.beginAddWidget(
                        info = option.info,
                        colSpan = bounds.defaultColSpan,
                        rowSpan = bounds.defaultRowSpan
                    )
                ) {
                    is WidgetAddFlowResult.Added -> {
                        showPicker = false
                        onAddWidgetPlacement(result.placement, result.info)
                    }
                    is WidgetAddFlowResult.NeedsBindConsent -> {
                        runCatching {
                            bindConsentLauncher.launch(result.bindIntent)
                        }.onFailure {
                            appWidgetController.consumePendingBind()
                            appWidgetController.deleteAppWidgetId(result.appWidgetId)
                            onShowMessage("Android blocked binding permission dialog on this firmware.")
                        }
                    }
                    is WidgetAddFlowResult.NeedsConfiguration -> {
                        showPicker = false
                        val hostActivity = activity
                        if (hostActivity == null ||
                            !appWidgetController.launchConfigureActivity(hostActivity, result.pending)
                        ) {
                            onShowMessage("Unable to launch widget configuration activity.")
                        }
                    }
                    is WidgetAddFlowResult.Failed -> {
                        onShowMessage(result.message)
                    }
                }
            },
            onDismiss = { showPicker = false }
        )
    }
}

private fun findDropTargetWidgetId(
    draggedWidgetId: Int,
    draggedCenterPx: Offset,
    pageItems: List<PlacedWidgetItem>,
    density: androidx.compose.ui.unit.Density
): Int? {
    val others = pageItems.filter { it.placement.appWidgetId != draggedWidgetId }
    if (others.isEmpty()) return null

    // Direct hit inside another widget's bounding box
    for (candidate in others) {
        val left = with(density) { candidate.offsetXdp.dp.toPx() }
        val top = with(density) { candidate.offsetYdp.dp.toPx() }
        val right = with(density) { (candidate.offsetXdp + candidate.widthDp).dp.toPx() }
        val bottom = with(density) { (candidate.offsetYdp + candidate.heightDp).dp.toPx() }
        if (draggedCenterPx.x in left..right && draggedCenterPx.y in top..bottom) {
            return candidate.placement.appWidgetId
        }
    }

    // Fallback to nearest neighbor center if dragged meaningfully toward another slot
    val draggedItem = pageItems.firstOrNull { it.placement.appWidgetId == draggedWidgetId } ?: return null
    val originCenterX = with(density) { (draggedItem.offsetXdp + draggedItem.widthDp / 2f).dp.toPx() }
    val originCenterY = with(density) { (draggedItem.offsetYdp + draggedItem.heightDp / 2f).dp.toPx() }
    val movedDist = hypot(draggedCenterPx.x - originCenterX, draggedCenterPx.y - originCenterY)
    val minMoveThreshold = with(density) { 36.dp.toPx() }
    if (movedDist < minMoveThreshold) return null

    var closestId: Int? = null
    var bestDist = Float.MAX_VALUE
    for (candidate in others) {
        val cx = with(density) { (candidate.offsetXdp + candidate.widthDp / 2f).dp.toPx() }
        val cy = with(density) { (candidate.offsetYdp + candidate.heightDp / 2f).dp.toPx() }
        val dist = hypot(draggedCenterPx.x - cx, draggedCenterPx.y - cy)
        val selfDist = hypot(draggedCenterPx.x - originCenterX, draggedCenterPx.y - originCenterY)
        if (dist < selfDist && dist < bestDist) {
            bestDist = dist
            closestId = candidate.placement.appWidgetId
        }
    }
    return closestId
}

@Composable
private fun HostedAppWidgetCard(
    item: PlacedWidgetItem,
    providerInfo: AppWidgetProviderInfo?,
    appWidgetController: DriveOsAppWidgetController,
    isEditMode: Boolean,
    isSelected: Boolean,
    isDragging: Boolean,
    isDropTarget: Boolean,
    isMenuExpanded: Boolean,
    isResizingThis: Boolean,
    canMoveBackward: Boolean,
    canMoveForward: Boolean,
    onEnterEditAndSelect: () -> Unit,
    onTapInEditMode: () -> Unit,
    onOpenMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onStartResize: () -> Unit,
    onFinishResize: () -> Unit,
    onMoveBackward: () -> Unit,
    onMoveForward: () -> Unit,
    onResize: (Int, Int) -> Unit,
    onReconfigure: () -> Unit,
    onAddAnotherWidget: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalDriveOsColors.current
    val haptic = LocalHapticFeedback.current
    val cardShape = RoundedCornerShape((t.cardCornerRadius - 2.dp).coerceAtLeast(8.dp))
    val currentOnEnterEdit by rememberUpdatedState(onEnterEditAndSelect)
    val currentOnTapInEdit by rememberUpdatedState(onTapInEditMode)

    val canResizeHoriz = item.bounds.canResizeHorizontal && item.bounds.maxColSpan > item.bounds.minColSpan
    val canResizeVert = item.bounds.canResizeVertical && item.bounds.maxRowSpan > item.bounds.minRowSpan
    val canResizeAny = canResizeHoriz || canResizeVert
    val canReconfigure = providerInfo != null && appWidgetController.isReconfigurable(providerInfo)

    val scale by animateFloatAsState(
        targetValue = when {
            isDragging -> 1.03f
            isDropTarget -> 0.97f
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "widget_scale_${item.placement.appWidgetId}"
    )
    val borderWidth by animateDpAsState(
        targetValue = when {
            isDragging || isSelected || isDropTarget -> 2.dp
            else -> 1.dp
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "widget_border_${item.placement.appWidgetId}"
    )

    val borderColor = when {
        isDragging || isSelected -> t.accent
        isDropTarget -> t.accent.copy(alpha = 0.85f)
        isEditMode -> t.accent.copy(alpha = 0.32f)
        else -> t.divider.copy(alpha = 0.68f)
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(cardShape)
            .background(t.bgSecondary.copy(alpha = 0.55f))
            .border(width = borderWidth, color = borderColor, shape = cardShape)
            .pointerInput(isEditMode, item.placement.appWidgetId) {
                detectTapGestures(
                    onTap = {
                        if (isEditMode) {
                            currentOnTapInEdit()
                        }
                    },
                    onLongPress = {
                        if (!isEditMode) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            currentOnEnterEdit()
                        }
                    }
                )
            }
            .testTag("hosted_widget_${item.placement.appWidgetId}")
    ) {
        if (providerInfo != null) {
            AndroidView(
                factory = { ctx ->
                    val hostView = appWidgetController.createHostView(
                        context = ctx,
                        appWidgetId = item.placement.appWidgetId,
                        info = providerInfo
                    )
                    if (hostView is DriveOsAppWidgetHostView) {
                        hostView.isEditModeActive = isEditMode
                        hostView.onWidgetLongPress = { currentOnEnterEdit() }
                    }
                    appWidgetController.updateWidgetViewSize(
                        hostView = hostView,
                        widthDp = item.widthDp,
                        heightDp = item.heightDp
                    )
                    hostView
                },
                update = { view ->
                    if (view is DriveOsAppWidgetHostView) {
                        view.isEditModeActive = isEditMode
                        view.onWidgetLongPress = { currentOnEnterEdit() }
                    }
                    if (view is AppWidgetHostView) {
                        appWidgetController.updateWidgetViewSize(
                            hostView = view,
                            widthDp = item.widthDp,
                            heightDp = item.heightDp
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Subtle selection / drop-target tint without obscuring the live widget
        if (isEditMode && (isSelected || isDragging || isDropTarget)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        when {
                            isDropTarget -> t.accentSoft.copy(alpha = 0.55f)
                            isDragging -> t.bgObsidian.copy(alpha = 0.22f)
                            else -> t.accentSoft.copy(alpha = 0.18f)
                        }
                    )
            )
        }

        // Restrained contextual trigger & menu only on the selected widget in edit mode
        if (isEditMode && isSelected && !isDragging) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
            ) {
                Surface(
                    onClick = onOpenMenu,
                    shape = CircleShape,
                    color = t.bgObsidian.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, t.accent.copy(alpha = 0.65f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("widget_context_menu_btn_${item.placement.appWidgetId}")
                ) {
                    Box(
                        modifier = Modifier.padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreHoriz,
                            contentDescription = "Widget options",
                            tint = t.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = isMenuExpanded,
                    onDismissRequest = onDismissMenu,
                    modifier = Modifier.background(t.surfaceElevated)
                ) {
                    if (canResizeAny) {
                        DropdownMenuItem(
                            text = { Text("Resize (${item.colSpan}×${item.rowSpan})", color = t.textPrimary) },
                            leadingIcon = {
                                Icon(Icons.Outlined.AspectRatio, contentDescription = null, tint = t.accent)
                            },
                            onClick = onStartResize
                        )
                    }
                    if (canReconfigure) {
                        DropdownMenuItem(
                            text = { Text("Configure widget", color = t.textPrimary) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Settings, contentDescription = null, tint = t.textSecondary)
                            },
                            onClick = onReconfigure
                        )
                    }
                    if (canMoveBackward) {
                        DropdownMenuItem(
                            text = { Text("Move earlier", color = t.textPrimary) },
                            leadingIcon = {
                                Icon(
                                    Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                    contentDescription = null,
                                    tint = t.textSecondary
                                )
                            },
                            onClick = onMoveBackward
                        )
                    }
                    if (canMoveForward) {
                        DropdownMenuItem(
                            text = { Text("Move later", color = t.textPrimary) },
                            leadingIcon = {
                                Icon(
                                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = t.textSecondary
                                )
                            },
                            onClick = onMoveForward
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Add widget", color = t.textPrimary) },
                        leadingIcon = {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = t.accent)
                        },
                        onClick = onAddAnotherWidget
                    )
                    HorizontalDivider(color = t.divider)
                    DropdownMenuItem(
                        text = { Text("Remove", color = t.critical) },
                        leadingIcon = {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = t.critical)
                        },
                        onClick = onRemove,
                        modifier = Modifier.testTag("widget_menu_remove_${item.placement.appWidgetId}")
                    )
                }
            }

            // Compact inline resize stepper bar when Resize is chosen from contextual menu
            if (isResizingThis && canResizeAny) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = t.bgObsidian.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, t.accent.copy(alpha = 0.6f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (canResizeHoriz) {
                            if (item.colSpan > item.bounds.minColSpan) {
                                ResizeStepChip(
                                    label = "W-",
                                    onClick = { onResize(item.colSpan - 1, item.rowSpan) },
                                    testTag = "widget_shrink_w_${item.placement.appWidgetId}"
                                )
                            }
                            if (item.colSpan < item.bounds.maxColSpan) {
                                ResizeStepChip(
                                    label = "W+",
                                    onClick = { onResize(item.colSpan + 1, item.rowSpan) },
                                    testTag = "widget_expand_w_${item.placement.appWidgetId}"
                                )
                            }
                        }
                        if (canResizeVert) {
                            if (item.rowSpan > item.bounds.minRowSpan) {
                                ResizeStepChip(
                                    label = "H-",
                                    onClick = { onResize(item.colSpan, item.rowSpan - 1) },
                                    testTag = "widget_shrink_h_${item.placement.appWidgetId}"
                                )
                            }
                            if (item.rowSpan < item.bounds.maxRowSpan) {
                                ResizeStepChip(
                                    label = "H+",
                                    onClick = { onResize(item.colSpan, item.rowSpan + 1) },
                                    testTag = "widget_expand_h_${item.placement.appWidgetId}"
                                )
                            }
                        }
                        Text(
                            text = "${item.colSpan}×${item.rowSpan}",
                            style = MaterialTheme.typography.labelSmall,
                            color = t.textSecondary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Surface(
                            onClick = onFinishResize,
                            shape = RoundedCornerShape(8.dp),
                            color = t.accent,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Finish resizing",
                                    tint = t.onAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResizeStepChip(
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    val t = LocalDriveOsColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = t.surfaceElevated,
        border = BorderStroke(1.dp, t.divider),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = t.textPrimary,
                maxLines = 1
            )
        }
    }
}
