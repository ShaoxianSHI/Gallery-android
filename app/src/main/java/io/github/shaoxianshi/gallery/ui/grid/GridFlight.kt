package io.github.shaoxianshi.gallery.ui.grid

/** 过渡里的一格：从旧屏幕矩形飞到新屏幕矩形。 */
data class GridFlightItem(
    val entry: GridEntry,
    val oldRect: GridRect,
    val newRect: GridRect,
)

/**
 * 一趟切档过渡的完整画面数据；progress 由控制器单独持有。
 *
 * [thumbnailEdge] 是过渡开始时网格正在用的缩略图边长。过渡层沿用它，
 * 保证飞行中的格子直接用已经解码好的小图，而不是去生成另一档尺寸。
 */
data class GridFlight(
    val items: List<GridFlightItem>,
    val oldFraction: Float,
    val newFraction: Float,
    val oldContentHeight: Float,
    val newContentHeight: Float,
    val thumbnailEdge: Int,
)
