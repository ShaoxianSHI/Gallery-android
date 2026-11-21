package io.github.shaoxianshi.gallery.ui.grid

/**
 * 双指捏合切列数的公共状态机：照片网格 2..6 列、分组卡片 2..4 列共用。
 *
 * 第一档阈值 10%，同一手势后续档 20%；两次切档至少间隔 220ms，
 * 避免缓慢捏一下直接跨两档。
 */
class GridPinchController(
    private val minColumns: Int,
    private val maxColumns: Int,
) {
    private var accumulator = 1f
    private var steps = 0
    private var lastStepAt = 0L

    fun begin() {
        accumulator = 1f
        steps = 0
    }

    fun next(currentColumns: Int, zoom: Float, canStep: Boolean = true): Int? {
        if (zoom == 1f) return null
        accumulator *= zoom
        val up = if (steps == 0) 1.10f else 1.20f
        val down = if (steps == 0) 0.90f else 0.80f
        val next = when {
            accumulator >= up && currentColumns > minColumns -> currentColumns - 1
            accumulator <= down && currentColumns < maxColumns -> currentColumns + 1
            else -> null
        } ?: return null
        val now = System.currentTimeMillis()
        if (!canStep || now - lastStepAt < 220L) return null
        lastStepAt = now
        steps++
        accumulator = 1f
        return next
    }
}
