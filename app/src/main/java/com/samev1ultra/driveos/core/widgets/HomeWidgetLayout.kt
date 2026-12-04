package com.samev1ultra.driveos.core.widgets

import android.appwidget.AppWidgetProviderInfo
import android.os.Build
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Persisted placement and user layout metadata for a single Android App Widget hosted on Home.
 */
data class HomeWidgetPlacement(
    val appWidgetId: Int,
    val providerPackage: String,
    val providerClass: String,
    val colSpan: Int = 2,
    val rowSpan: Int = 2,
    val orderIndex: Int = 0
)

/**
 * Pure sizing constraints extracted from [AppWidgetProviderInfo] so layout math stays unit-testable.
 */
data class WidgetSizeConstraints(
    val minWidthDp: Int = 110,
    val minHeightDp: Int = 70,
    val targetCellWidth: Int = 0,
    val targetCellHeight: Int = 0,
    val minResizeWidthDp: Int = 0,
    val minResizeHeightDp: Int = 0,
    val maxResizeWidthDp: Int = 0,
    val maxResizeHeightDp: Int = 0,
    val canResizeHorizontal: Boolean = true,
    val canResizeVertical: Boolean = true
) {
    companion object {
        fun fromProviderInfo(info: AppWidgetProviderInfo): WidgetSizeConstraints {
            val targetCols = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) info.targetCellWidth else 0
            val targetRows = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) info.targetCellHeight else 0
            val maxW = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) info.maxResizeWidth else 0
            val maxH = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) info.maxResizeHeight else 0

            return WidgetSizeConstraints(
                minWidthDp = info.minWidth.coerceAtLeast(40),
                minHeightDp = info.minHeight.coerceAtLeast(40),
                targetCellWidth = targetCols.coerceAtLeast(0),
                targetCellHeight = targetRows.coerceAtLeast(0),
                minResizeWidthDp = info.minResizeWidth.coerceAtLeast(0),
                minResizeHeightDp = info.minResizeHeight.coerceAtLeast(0),
                maxResizeWidthDp = maxW.coerceAtLeast(0),
                maxResizeHeightDp = maxH.coerceAtLeast(0),
                canResizeHorizontal = (info.resizeMode and AppWidgetProviderInfo.RESIZE_HORIZONTAL) != 0,
                canResizeVertical = (info.resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL) != 0
            )
        }
    }
}

data class WidgetGridSpec(
    val availableWidthDp: Float,
    val availableHeightDp: Float,
    val columns: Int,
    val rows: Int,
    val cellWidthDp: Float,
    val cellHeightDp: Float,
    val paddingDp: Float,
    val gapDp: Float
) {
    fun spanWidthDp(spanX: Int): Float =
        spanX * cellWidthDp + (spanX - 1).coerceAtLeast(0) * gapDp

    fun spanHeightDp(spanY: Int): Float =
        spanY * cellHeightDp + (spanY - 1).coerceAtLeast(0) * gapDp

    fun offsetXdp(col: Int): Float = paddingDp + col * (cellWidthDp + gapDp)

    fun offsetYdp(row: Int): Float = paddingDp + row * (cellHeightDp + gapDp)
}

data class WidgetSpanBounds(
    val defaultColSpan: Int,
    val defaultRowSpan: Int,
    val minColSpan: Int,
    val maxColSpan: Int,
    val minRowSpan: Int,
    val maxRowSpan: Int,
    val canResizeHorizontal: Boolean,
    val canResizeVertical: Boolean
)

data class PlacedWidgetItem(
    val placement: HomeWidgetPlacement,
    val pageIndex: Int,
    val col: Int,
    val row: Int,
    val colSpan: Int,
    val rowSpan: Int,
    val offsetXdp: Float,
    val offsetYdp: Float,
    val widthDp: Float,
    val heightDp: Float,
    val bounds: WidgetSpanBounds
)

data class WidgetPageLayout(
    val pageIndex: Int,
    val items: List<PlacedWidgetItem>
)

data class WidgetAreaLayoutPlan(
    val grid: WidgetGridSpec,
    val pages: List<WidgetPageLayout>
)

/**
 * Pure DataStore serialization and list manipulation helpers for [HomeWidgetPlacement].
 */
object HomeWidgetStorage {

    fun parsePlacements(raw: String?): List<HomeWidgetPlacement> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(";")
            .asSequence()
            .filter { it.isNotBlank() }
            .mapNotNull { entry ->
                val parts = entry.split("|")
                if (parts.size < 6) return@mapNotNull null
                val widgetId = parts[0].toIntOrNull() ?: return@mapNotNull null
                val pkg = parts[1].trim()
                val cls = parts[2].trim()
                if (pkg.isEmpty() || cls.isEmpty()) return@mapNotNull null
                val colSpan = (parts[3].toIntOrNull() ?: 2).coerceIn(1, 6)
                val rowSpan = (parts[4].toIntOrNull() ?: 2).coerceIn(1, 6)
                val order = parts[5].toIntOrNull() ?: 0
                HomeWidgetPlacement(
                    appWidgetId = widgetId,
                    providerPackage = pkg,
                    providerClass = cls,
                    colSpan = colSpan,
                    rowSpan = rowSpan,
                    orderIndex = order
                )
            }
            .distinctBy { it.appWidgetId }
            .sortedBy { it.orderIndex }
            .mapIndexed { idx, item -> item.copy(orderIndex = idx) }
            .toList()
    }

    fun serializePlacements(placements: List<HomeWidgetPlacement>): String {
        return placements
            .sortedBy { it.orderIndex }
            .mapIndexed { idx, item ->
                val safePkg = item.providerPackage.replace("|", "").replace(";", "")
                val safeCls = item.providerClass.replace("|", "").replace(";", "")
                "${item.appWidgetId}|$safePkg|$safeCls|${item.colSpan.coerceIn(1, 6)}|${item.rowSpan.coerceIn(1, 6)}|$idx"
            }
            .joinToString(";")
    }

    fun addOrUpdatePlacement(
        current: List<HomeWidgetPlacement>,
        placement: HomeWidgetPlacement
    ): List<HomeWidgetPlacement> {
        val mutable = current.filterNot { it.appWidgetId == placement.appWidgetId }.toMutableList()
        mutable.add(placement.copy(orderIndex = mutable.size))
        return mutable.mapIndexed { idx, item -> item.copy(orderIndex = idx) }
    }

    fun removePlacement(
        current: List<HomeWidgetPlacement>,
        appWidgetId: Int
    ): List<HomeWidgetPlacement> {
        return current
            .filterNot { it.appWidgetId == appWidgetId }
            .sortedBy { it.orderIndex }
            .mapIndexed { idx, item -> item.copy(orderIndex = idx) }
    }

    fun movePlacement(
        current: List<HomeWidgetPlacement>,
        appWidgetId: Int,
        delta: Int
    ): List<HomeWidgetPlacement> {
        val sorted = current.sortedBy { it.orderIndex }.toMutableList()
        val index = sorted.indexOfFirst { it.appWidgetId == appWidgetId }
        if (index == -1) return sorted
        val targetIndex = (index + delta).coerceIn(0, sorted.lastIndex)
        if (targetIndex == index) return sorted
        val item = sorted.removeAt(index)
        sorted.add(targetIndex, item)
        return sorted.mapIndexed { idx, p -> p.copy(orderIndex = idx) }
    }

    fun movePlacementToIndex(
        current: List<HomeWidgetPlacement>,
        appWidgetId: Int,
        targetIndex: Int
    ): List<HomeWidgetPlacement> {
        val sorted = current.sortedBy { it.orderIndex }.toMutableList()
        val index = sorted.indexOfFirst { it.appWidgetId == appWidgetId }
        if (index == -1 || sorted.isEmpty()) return sorted
        val clampedTarget = targetIndex.coerceIn(0, sorted.lastIndex)
        if (clampedTarget == index) return sorted
        val item = sorted.removeAt(index)
        sorted.add(clampedTarget, item)
        return sorted.mapIndexed { idx, p -> p.copy(orderIndex = idx) }
    }

    fun resizePlacement(
        current: List<HomeWidgetPlacement>,
        appWidgetId: Int,
        newColSpan: Int,
        newRowSpan: Int
    ): List<HomeWidgetPlacement> {
        return current.map { item ->
            if (item.appWidgetId == appWidgetId) {
                item.copy(
                    colSpan = newColSpan.coerceIn(1, 6),
                    rowSpan = newRowSpan.coerceIn(1, 6)
                )
            } else {
                item
            }
        }
    }

    fun pruneInvalidPlacements(
        current: List<HomeWidgetPlacement>,
        isBoundAndValid: (HomeWidgetPlacement) -> Boolean
    ): List<HomeWidgetPlacement> {
        return current
            .asSequence()
            .distinctBy { it.appWidgetId }
            .filter(isBoundAndValid)
            .sortedBy { it.orderIndex }
            .mapIndexed { idx, item -> item.copy(orderIndex = idx) }
            .toList()
    }
}

/**
 * Computes responsive grid geometry and packs widgets cleanly across swipeable pages
 * without overlapping, clipping, or hardcoded screen assumptions.
 */
object WidgetGridLayoutEngine {

    private const val TARGET_CELL_WIDTH_DP = 88f
    private const val TARGET_CELL_HEIGHT_DP = 72f

    fun computeGridSpec(availableWidthDp: Float, availableHeightDp: Float): WidgetGridSpec {
        val safeW = availableWidthDp.coerceAtLeast(140f)
        val safeH = availableHeightDp.coerceAtLeast(110f)
        val isCompact = safeW < 280f || safeH < 200f
        val paddingDp = if (isCompact) 6f else 10f
        val gapDp = if (isCompact) 6f else 8f

        val usableW = (safeW - 2f * paddingDp).coerceAtLeast(110f)
        val usableH = (safeH - 2f * paddingDp).coerceAtLeast(90f)

        val columns = floor((usableW + gapDp) / (TARGET_CELL_WIDTH_DP + gapDp)).toInt().coerceIn(2, 6)
        val rows = floor((usableH + gapDp) / (TARGET_CELL_HEIGHT_DP + gapDp)).toInt().coerceIn(2, 6)

        val cellWidthDp = ((usableW - (columns - 1) * gapDp) / columns).coerceAtLeast(48f)
        val cellHeightDp = ((usableH - (rows - 1) * gapDp) / rows).coerceAtLeast(42f)

        return WidgetGridSpec(
            availableWidthDp = safeW,
            availableHeightDp = safeH,
            columns = columns,
            rows = rows,
            cellWidthDp = cellWidthDp,
            cellHeightDp = cellHeightDp,
            paddingDp = paddingDp,
            gapDp = gapDp
        )
    }

    fun computeSpanBounds(
        constraints: WidgetSizeConstraints,
        grid: WidgetGridSpec
    ): WidgetSpanBounds {
        val prefWidthDp = if (constraints.targetCellWidth > 0) {
            maxOf(constraints.minWidthDp.toFloat(), constraints.targetCellWidth * 74f)
        } else {
            constraints.minWidthDp.toFloat().coerceAtLeast(90f)
        }
        val prefHeightDp = if (constraints.targetCellHeight > 0) {
            maxOf(constraints.minHeightDp.toFloat(), constraints.targetCellHeight * 68f)
        } else {
            constraints.minHeightDp.toFloat().coerceAtLeast(64f)
        }

        val defaultCols = dpToSpanCeil(prefWidthDp, grid.cellWidthDp, grid.gapDp).coerceIn(1, grid.columns)
        val defaultRows = dpToSpanCeil(prefHeightDp, grid.cellHeightDp, grid.gapDp).coerceIn(1, grid.rows)

        val minWidthFloor = if (constraints.canResizeHorizontal && constraints.minResizeWidthDp > 0) {
            constraints.minResizeWidthDp.toFloat()
        } else {
            prefWidthDp
        }
        val minHeightFloor = if (constraints.canResizeVertical && constraints.minResizeHeightDp > 0) {
            constraints.minResizeHeightDp.toFloat()
        } else {
            prefHeightDp
        }

        val minCols = if (constraints.canResizeHorizontal) {
            dpToSpanCeil(minWidthFloor, grid.cellWidthDp, grid.gapDp).coerceIn(1, grid.columns)
        } else {
            defaultCols
        }
        val minRows = if (constraints.canResizeVertical) {
            dpToSpanCeil(minHeightFloor, grid.cellHeightDp, grid.gapDp).coerceIn(1, grid.rows)
        } else {
            defaultRows
        }

        val maxCols = if (!constraints.canResizeHorizontal) {
            defaultCols
        } else if (constraints.maxResizeWidthDp > 0) {
            dpToSpanFloor(constraints.maxResizeWidthDp.toFloat(), grid.cellWidthDp, grid.gapDp)
                .coerceIn(minCols, grid.columns)
        } else {
            grid.columns
        }

        val maxRows = if (!constraints.canResizeVertical) {
            defaultRows
        } else if (constraints.maxResizeHeightDp > 0) {
            dpToSpanFloor(constraints.maxResizeHeightDp.toFloat(), grid.cellHeightDp, grid.gapDp)
                .coerceIn(minRows, grid.rows)
        } else {
            grid.rows
        }

        return WidgetSpanBounds(
            defaultColSpan = defaultCols.coerceIn(minCols, maxCols),
            defaultRowSpan = defaultRows.coerceIn(minRows, maxRows),
            minColSpan = minCols,
            maxColSpan = maxCols,
            minRowSpan = minRows,
            maxRowSpan = maxRows,
            canResizeHorizontal = constraints.canResizeHorizontal,
            canResizeVertical = constraints.canResizeVertical
        )
    }

    fun packWidgetsIntoPages(
        placements: List<HomeWidgetPlacement>,
        availableWidthDp: Float,
        availableHeightDp: Float,
        constraintsByWidgetId: Map<Int, WidgetSizeConstraints>
    ): WidgetAreaLayoutPlan {
        val grid = computeGridSpec(availableWidthDp, availableHeightDp)
        if (placements.isEmpty()) {
            return WidgetAreaLayoutPlan(grid = grid, pages = emptyList())
        }

        val sorted = placements.sortedBy { it.orderIndex }
        val pageOccupancies = mutableListOf(BooleanArray(grid.columns * grid.rows))
        val pageItems = mutableListOf(mutableListOf<PlacedWidgetItem>())

        for (placement in sorted) {
            val constraints = constraintsByWidgetId[placement.appWidgetId] ?: WidgetSizeConstraints()
            val bounds = computeSpanBounds(constraints, grid)
            val spanX = placement.colSpan.coerceIn(bounds.minColSpan, bounds.maxColSpan)
            val spanY = placement.rowSpan.coerceIn(bounds.minRowSpan, bounds.maxRowSpan)

            // Try the current active page first to preserve deterministic user ordering across pages
            val activePageIdx = pageOccupancies.lastIndex
            var slot = findFirstFreeSlot(pageOccupancies[activePageIdx], grid.columns, grid.rows, spanX, spanY)
            var targetPageIdx = activePageIdx

            if (slot == null) {
                pageOccupancies.add(BooleanArray(grid.columns * grid.rows))
                pageItems.add(mutableListOf())
                targetPageIdx = pageOccupancies.lastIndex
                slot = 0 to 0
            }

            val (col, row) = slot
            markOccupied(pageOccupancies[targetPageIdx], grid.columns, col, row, spanX, spanY)

            pageItems[targetPageIdx].add(
                PlacedWidgetItem(
                    placement = placement,
                    pageIndex = targetPageIdx,
                    col = col,
                    row = row,
                    colSpan = spanX,
                    rowSpan = spanY,
                    offsetXdp = grid.offsetXdp(col),
                    offsetYdp = grid.offsetYdp(row),
                    widthDp = grid.spanWidthDp(spanX),
                    heightDp = grid.spanHeightDp(spanY),
                    bounds = bounds
                )
            )
        }

        val pages = pageItems.mapIndexed { idx, items ->
            WidgetPageLayout(pageIndex = idx, items = items)
        }
        return WidgetAreaLayoutPlan(grid = grid, pages = pages)
    }

    private fun dpToSpanCeil(sizeDp: Float, cellDp: Float, gapDp: Float): Int {
        return ceil(((sizeDp + gapDp) / (cellDp + gapDp)).toDouble()).toInt().coerceAtLeast(1)
    }

    private fun dpToSpanFloor(sizeDp: Float, cellDp: Float, gapDp: Float): Int {
        return floor(((sizeDp + gapDp) / (cellDp + gapDp)).toDouble()).toInt().coerceAtLeast(1)
    }

    private fun findFirstFreeSlot(
        occupied: BooleanArray,
        columns: Int,
        rows: Int,
        spanX: Int,
        spanY: Int
    ): Pair<Int, Int>? {
        for (r in 0..(rows - spanY)) {
            for (c in 0..(columns - spanX)) {
                var free = true
                outer@ for (dr in 0 until spanY) {
                    for (dc in 0 until spanX) {
                        if (occupied[(r + dr) * columns + (c + dc)]) {
                            free = false
                            break@outer
                        }
                    }
                }
                if (free) return c to r
            }
        }
        return null
    }

    private fun markOccupied(
        occupied: BooleanArray,
        columns: Int,
        col: Int,
        row: Int,
        spanX: Int,
        spanY: Int
    ) {
        for (dr in 0 until spanY) {
            for (dc in 0 until spanX) {
                occupied[(row + dr) * columns + (col + dc)] = true
            }
        }
    }
}
