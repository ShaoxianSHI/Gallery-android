package io.github.shaoxianshi.gallery.ui.grid

/** 过渡里的一格：从旧屏幕矩形飞到新屏幕矩形。 */
data class GridFlightItem(
    val entry: GridEntry,
    val oldRect: GridRect,
    val newRect: GridRect,
)

/** 一趟切档过渡的完整画面数据；progress 由控制器单独持有。 */
data class GridFlight(
    val items: List<GridFlightItem>,
    val oldFraction: Float,
    val newFraction: Float,
    val oldContentHeight: Float,
    val newContentHeight: Float,
)
