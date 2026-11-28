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
}
