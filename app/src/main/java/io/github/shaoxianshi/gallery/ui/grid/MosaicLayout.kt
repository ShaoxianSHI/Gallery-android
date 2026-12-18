package io.github.shaoxianshi.gallery.ui.grid

import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 马赛克布局的参数与 Aves 一致：
 * - 每一行共用同一个高度，宽度按照片真实宽高比分配，整行铺满可用宽度；
 * - 一行太矮会让单张照片小于基础格子，太高的行最多到基础格子的 2.4 倍；
 * - 极端长图按 9:32 / 32:9 截断比例，避免一张照片占满整屏。
 */
/** 默认跨度仅用于测试；实际渲染使用“内容宽度像素数”作为跨度，1 像素 = 1 跨度。 */
internal const val MOSAIC_SPAN_COUNT = 1_000
internal const val MOSAIC_MAX_HEIGHT_FACTOR = 2.4f
internal const val MOSAIC_MIN_ASPECT = 9f / 32f
internal const val MOSAIC_MAX_ASPECT = 32f / 9f

/** 一个马赛克条目：真实照片、分区标题，或为了补齐行尾而插入的空白占位。 */
internal data class MosaicLayoutItem(
    val entry: GridEntry?,
    val key: Any,
    val span: Int,
    val heightPx: Float,
    val trailingGapPx: Float,
    val spacer: Boolean = false,
    /** 条目在内容坐标里的顶边（含内容内边距），用于滚动条按像素反查条目。 */
    val yPx: Float = 0f,
)

internal data class MosaicLayout(
    val items: List<MosaicLayoutItem>,
    val positions: Map<Any, GridRect>,
    val contentHeightPx: Float,
)

internal data class MosaicCell(
    val entry: GridEntry,
    val widthPx: Float,
)

internal data class MosaicRow(
    val cells: List<MosaicCell>,
    val tileHeightPx: Float,
)

/** 只含几何、不含照片的行结果，方便单独测试拼行算法。 */
internal data class MosaicRowSpec(
    val widths: FloatArray,
    val tileHeightPx: Float,
)

/**
 * 把“标题 + 照片”序列排成行。标题单独成行，照片只在同一个分区内拼行，
 * 不会跨过分区标题。
 */
internal fun buildMosaicLayout(
    entries: List<GridEntry>,
    targetTilePx: Float,
    contentWidthPx: Float,
    spacingPx: Float,
    paddingPx: Float,
    headerHeightPx: Float,
    spanCount: Int = MOSAIC_SPAN_COUNT,
): MosaicLayout {
    if (entries.isEmpty() || contentWidthPx <= 0f || targetTilePx <= 0f || spanCount <= 0) {
        return MosaicLayout(emptyList(), emptyMap(), paddingPx * 2f)
    }
    val unit = contentWidthPx / spanCount
    val items = ArrayList<MosaicLayoutItem>(entries.size)
    val positions = HashMap<Any, GridRect>(entries.size)
    var y = paddingPx
    var logicalRow = 0
    var runStart = 0

    fun addPhotoRow(row: MosaicRow) {
        val count = row.cells.size
        val naturalUsed = row.cells.sumOf { it.widthPx.toDouble() }.toFloat() +
            (count - 1) * spacingPx
        val underfilled = naturalUsed < contentWidthPx - 0.5f

        // Aves 在行高触顶时会保留照片真实宽度，行尾留白；这里用空白条目补齐
        // LazyGrid 的 span，照片本身不会被强行拉伸。
        val slots = FloatArray(count + if (underfilled) 1 else 0)
        if (underfilled) {
            for (i in 0 until count) slots[i] = row.cells[i].widthPx + spacingPx
            val rest = contentWidthPx - slots.take(count).sum()
            if (rest > 0.5f) {
                slots[count] = rest
            } else {
                slots[count - 1] = (slots[count - 1] + rest).coerceAtLeast(1f)
            }
        } else {
            for (i in 0 until count) {
                slots[i] = if (i == count - 1) {
                    row.cells[i].widthPx
                } else {
                    row.cells[i].widthPx + spacingPx
                }
            }
        }
        val hasSpacer = slots.size > count
        val spans = computeSpans(slots, unit, spanCount)

        var x = paddingPx
        for (i in 0 until count) {
            val cell = row.cells[i]
            val gap = if (i < count - 1 || underfilled && hasSpacer) spacingPx else 0f
            items += MosaicLayoutItem(
                entry = cell.entry,
                key = cell.entry.key,
                span = spans[i],
                heightPx = row.tileHeightPx,
                trailingGapPx = gap,
                yPx = y,
            )
            positions[cell.entry.key] = GridRect(
                x = x,
                y = y,
                width = (slots[i] - gap).coerceAtLeast(1f),
                height = row.tileHeightPx,
            )
            x += slots[i]
        }
        if (hasSpacer) {
            items += MosaicLayoutItem(
                entry = null,
                key = "mosaic-spacer:$logicalRow",
                span = spans[count],
                heightPx = row.tileHeightPx,
                trailingGapPx = 0f,
                spacer = true,
                yPx = y,
            )
        }
        y += row.tileHeightPx + spacingPx
        logicalRow++
    }

    fun flushPhotoRun(endExclusive: Int) {
        if (endExclusive <= runStart) return
        val rows = computeMosaicRows(
            entries = entries.subList(runStart, endExclusive),
            contentWidthPx = contentWidthPx,
            spacingPx = spacingPx,
            targetTilePx = targetTilePx,
        )
        rows.forEach(::addPhotoRow)
        runStart = endExclusive
    }

    entries.forEachIndexed { index, entry ->
        if (entry.photo == null) {
            flushPhotoRun(index)
            items += MosaicLayoutItem(
                entry = entry,
                key = entry.key,
                span = spanCount,
                heightPx = headerHeightPx,
                trailingGapPx = 0f,
                yPx = y,
            )
            positions[entry.key] = GridRect(paddingPx, y, contentWidthPx, headerHeightPx)
            y += headerHeightPx + spacingPx
            logicalRow++
            runStart = index + 1
        }
    }
    flushPhotoRun(entries.size)

    return MosaicLayout(
        items = items,
        positions = positions,
        contentHeightPx = (y - spacingPx + paddingPx).coerceAtLeast(0f),
    )
}

/** 按 Aves 的 `computeMosaicRows`：先尽量把行填满，再按行高反推每张照片宽度。 */
internal fun computeMosaicRows(
    entries: List<GridEntry>,
    contentWidthPx: Float,
    spacingPx: Float,
    targetTilePx: Float,
): List<MosaicRow> {
    if (entries.isEmpty()) return emptyList()
    val specs = computeMosaicRowSpecs(
        ratios = entries.map(::photoAspectRatio),
        contentWidthPx = contentWidthPx,
        spacingPx = spacingPx,
        targetTilePx = targetTilePx,
    )
    var index = 0
    return specs.map { spec ->
        val cells = spec.widths.mapIndexed { offset, width ->
            MosaicCell(entries[index + offset], width)
        }
        index += spec.widths.size
        MosaicRow(cells = cells, tileHeightPx = spec.tileHeightPx)
    }
}

internal fun computeMosaicRowSpecs(
    ratios: List<Float>,
    contentWidthPx: Float,
    spacingPx: Float,
    targetTilePx: Float,
): List<MosaicRowSpec> {
    if (ratios.isEmpty()) return emptyList()
    val heightMax = targetTilePx.toDouble() * MOSAIC_MAX_HEIGHT_FACTOR
    val rows = ArrayList<MosaicRowSpec>()
    val current = ArrayList<Float>()
    var ratioSum = 0.0
    var ratioMin = Double.POSITIVE_INFINITY

    fun addRow(complete: Boolean) {
        if (current.isEmpty()) return
        val available = contentWidthPx.toDouble() - (current.size - 1) * spacingPx.toDouble()
        val heightWithSpacing = available / ratioSum + spacingPx
        if (heightWithSpacing > heightMax + 0.01) {
            if (!complete) {
                ratioSum = available / (heightMax - spacingPx)
                addRow(true)
            }
            return
        }
        val tileHeight = (heightWithSpacing - spacingPx).toFloat().coerceAtLeast(1f)
        rows += MosaicRowSpec(
            widths = current.map { ratio ->
                (available * ratio / ratioSum).toFloat()
            }.toFloatArray(),
            tileHeightPx = tileHeight,
        )
        current.clear()
        ratioSum = 0.0
        ratioMin = Double.POSITIVE_INFINITY
    }

    ratios.forEach { rawRatio ->
        val ratio = clampMosaicAspect(rawRatio).toDouble()
        val nextAvailable = contentWidthPx.toDouble() - current.size * spacingPx.toDouble()
        val nextRatioSum = ratioSum + ratio
        val nextMinWidth = nextAvailable * min(ratio, ratioMin) / nextRatioSum
        val nextHeight = nextAvailable / nextRatioSum + spacingPx
        if (current.isNotEmpty() && (nextMinWidth < targetTilePx || nextHeight < targetTilePx)) {
            addRow(true)
        }
        current += ratio.toFloat()
        ratioMin = min(ratioMin, ratio)
        ratioSum += ratio
    }
    if (current.isNotEmpty()) addRow(false)
    return rows
}

internal fun photoAspectRatio(entry: GridEntry): Float {
    val width = entry.photo?.width ?: 0
    val height = entry.photo?.height ?: 0
    if (width <= 0 || height <= 0) return 1f
    return clampMosaicAspect(width.toFloat() / height)
}

internal fun clampMosaicAspect(ratio: Float): Float =
    ratio.coerceIn(MOSAIC_MIN_ASPECT, MOSAIC_MAX_ASPECT)

/** 把像素槽位换算成 span，最后一项吃掉舍入误差，保证整行正好铺满。 */
internal fun computeSpans(slots: FloatArray, unit: Float, spanCount: Int): IntArray {
    if (slots.isEmpty()) return IntArray(0)
    val spans = IntArray(slots.size)
    var used = 0
    for (i in 0 until slots.lastIndex) {
        val span = (slots[i] / unit).roundToInt().coerceAtLeast(1)
        spans[i] = span
        used += span
    }
    spans[slots.lastIndex] = (spanCount - used).coerceAtLeast(1)
    var overflow = spans.sum() - spanCount
    var index = spans.lastIndex
    while (overflow > 0 && index >= 0) {
        val trim = min(overflow, spans[index] - 1)
        spans[index] -= trim
        overflow -= trim
        index--
    }
    return spans
}

/** 快速滚动条位置：用第一张有坐标的可见条目的内容坐标反推当前滚动像素。 */
internal fun mosaicScrollProgress(
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState,
    layout: MosaicLayout,
    paddingPx: Float,
): Float {
    val info = gridState.layoutInfo
    if (info.visibleItemsInfo.isEmpty()) return 0f
    val item = info.visibleItemsInfo.firstOrNull { layout.positions.containsKey(it.key) }
        ?: return 0f
    val position = layout.positions[item.key] ?: return 0f
    val scroll = (position.y - item.offset.y - paddingPx).coerceAtLeast(0f)
    val maxScroll = (layout.contentHeightPx - info.viewportSize.height).coerceAtLeast(0f)
    return if (maxScroll > 0f) (scroll / maxScroll).coerceIn(0f, 1f) else 0f
}

/**
 * 把滚动条进度换算成 LazyGrid 的 (itemIndex, scrollOffset)。
 *
 * 拖动条不能连续 dispatchRawDelta 跨大段距离：LazyGrid 会从当前首项逐行量到目标，
 * 把中间几千张照片全部组合/测量一遍，主线程一次卡几百毫秒。直接定位到目标条目即可。
 */
internal fun mosaicScrollTarget(
    layout: MosaicLayout,
    progress: Float,
    viewportHeight: Float,
): Pair<Int, Int>? {
    if (layout.items.isEmpty() || viewportHeight <= 0f) return null
    val maxScroll = (layout.contentHeightPx - viewportHeight).coerceAtLeast(0f)
    if (maxScroll <= 0f) return 0 to 0
    val scrollPx = progress.coerceIn(0f, 1f) * maxScroll
    var lo = 0
    var hi = layout.items.size
    while (lo < hi) {
        val mid = (lo + hi) ushr 1
        val item = layout.items[mid]
        if (item.yPx + item.heightPx > scrollPx) hi = mid else lo = mid + 1
    }
    val index = if (lo < layout.items.size) lo else layout.items.lastIndex
    val item = layout.items[index]
    val maxOffset = (item.heightPx.roundToInt() - 1).coerceAtLeast(0)
    val offset = (scrollPx - item.yPx).coerceAtLeast(0f).roundToInt().coerceAtMost(maxOffset)
    return index to offset
}
