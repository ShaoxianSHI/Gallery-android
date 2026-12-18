package io.github.shaoxianshi.gallery.ui.grid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class MosaicLayoutTest {
    private val spacing = 10f
    private val width = 1_000f
    private val target = 200f

    private fun specs(vararg ratios: Float): List<MosaicRowSpec> = computeMosaicRowSpecs(
        ratios = ratios.toList(),
        contentWidthPx = width,
        spacingPx = spacing,
        targetTilePx = target,
    )

    @Test
    fun sameRowPhotosShareHeightAndFillWidth() {
        val rows = specs(1.5f, 1.5f)

        assertEquals(1, rows.size)
        val row = rows.single()
        assertEquals(2, row.widths.size)
        assertTrue(abs(row.widths.sum() + spacing - width) < 0.01f)
        assertTrue(row.tileHeightPx > target)
    }

    @Test
    fun narrowPhotoKeepsItsRealWidthShare() {
        val row = specs(0.75f, 0.75f, 1.5f).single()

        assertEquals(3, row.widths.size)
        assertEquals(2f, row.widths[2] / row.widths[0], 0.001f)
        assertTrue(abs(row.widths.sum() + spacing * 2 - width) < 0.01f)
    }

    @Test
    fun breakingHappensBeforeItemsBecomeTooSmall() {
        val rows = specs(0.75f, 0.75f, 0.75f, 0.75f, 0.75f)

        assertEquals(2, rows.size)
        assertEquals(4, rows[0].widths.size)
        assertEquals(1, rows[1].widths.size)
    }

    @Test
    fun tallRowIsCappedAndMayBeNarrowerThanTheRow() {
        val row = specs(0.75f).single()

        assertEquals(1, row.widths.size)
        assertEquals(target * MOSAIC_MAX_HEIGHT_FACTOR - spacing, row.tileHeightPx, 0.5f)
        assertTrue(row.widths[0] < width)
    }

    @Test
    fun aspectRatioIsClampedLikeAves() {
        assertEquals(MOSAIC_MIN_ASPECT, clampMosaicAspect(0.1f), 0.0001f)
        assertEquals(MOSAIC_MAX_ASPECT, clampMosaicAspect(10f), 0.0001f)
        assertEquals(0.75f, clampMosaicAspect(0.75f), 0.0001f)
    }

    @Test
    fun spansAlwaysFillTheWholeLine() {
        val spans = computeSpans(
            slots = floatArrayOf(333f, 333f, 334f),
            unit = width / MOSAIC_SPAN_COUNT,
            spanCount = MOSAIC_SPAN_COUNT,
        )

        assertEquals(MOSAIC_SPAN_COUNT, spans.sum())
        assertTrue(spans.all { it > 0 })
    }

    @Test
    fun scrollTargetSkipsSpacerAndMapsProgress() {
        val layout = MosaicLayout(
            items = listOf(
                MosaicLayoutItem(entry = null, key = "h", span = 100, heightPx = 50f, trailingGapPx = 0f, yPx = 10f),
                MosaicLayoutItem(entry = null, key = "a", span = 100, heightPx = 100f, trailingGapPx = 0f, yPx = 70f),
                MosaicLayoutItem(
                    entry = null,
                    key = "sp",
                    span = 100,
                    heightPx = 100f,
                    trailingGapPx = 0f,
                    spacer = true,
                    yPx = 70f,
                ),
                MosaicLayoutItem(entry = null, key = "b", span = 100, heightPx = 100f, trailingGapPx = 0f, yPx = 180f),
            ),
            positions = emptyMap(),
            contentHeightPx = 290f,
        )
        // 视口 120，maxScroll 170。
        assertEquals(0 to 0, mosaicScrollTarget(layout, 0f, 120f))
        // 0.5 * 170 = 85：标题已滚走，第一个可见条目是 a，偏移 85 - 70 = 15。
        assertEquals(1 to 15, mosaicScrollTarget(layout, 0.5f, 120f))
        // 进度 1 时滚动 170，落在 gap 中，吸附到下一行的 b。
        assertEquals(3 to 0, mosaicScrollTarget(layout, 1f, 120f))
    }
}
