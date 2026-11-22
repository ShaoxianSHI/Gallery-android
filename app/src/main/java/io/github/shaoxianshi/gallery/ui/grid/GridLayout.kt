package io.github.shaoxianshi.gallery.ui.grid

import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto

/** 网格里的一个条目：分区标题或照片。顺序与 LazyGrid 的 item 顺序一致。 */
data class GridEntry(
    val key: Any,
    val photo: ScannedPhoto?,
    val headerTitle: String? = null,
    val headerKind: GridHeaderKind = GridHeaderKind.Other,
)

enum class GridHeaderKind { Date, Folder, Event, Other }

/**
 * 当前网格的一份不可变快照：条目顺序、分区标题类型都由它一处说了算。
 * 分组/筛选/扫描一变就换新实例；过渡控制器以它为 key，旧过渡不会跨层残留。
 */
class GridModel(
    val entries: List<GridEntry>,
    val headerKind: GridHeaderKind,
)

/** 内容坐标里的一块矩形（像素）。 */
data class GridRect(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
)

/**
 * 一套几何下所有条目的位置。对应桌面端的 `GridLayout`：
 * 标题占整行，照片按列数分行；位置全部是**内容坐标**。
 */
data class GridLayoutModel(
    val entries: List<GridEntry>,
    val positions: Map<Any, GridRect>,
    val contentHeight: Float,
    val columns: Int,
)

/**
 * 与桌面端 `GridLayout.of` 同一套数学。`entries` 必须按网格的 item 顺序给：
 * 每个分区 = 标题 + 该分区照片，最后一个分区的照片之后不额外留间距。
 */
fun buildGridLayout(
    entries: List<GridEntry>,
    columns: Int,
    cell: Float,
    header: Float,
    spacing: Float,
    padding: Float,
    contentWidth: Float,
): GridLayoutModel {
    val safeColumns = columns.coerceAtLeast(1)
    val positions = HashMap<Any, GridRect>(entries.size)
    var top = padding
    var index = 0
    while (index < entries.size) {
        val entry = entries[index]
        if (entry.photo == null) {
            positions[entry.key] = GridRect(padding, top, contentWidth, header)
            top += header + spacing
            index++
            continue
        }
        val start = index
        while (index < entries.size && entries[index].photo != null) {
            index++
        }
        val count = index - start
        for (offset in 0 until count) {
            val column = offset % safeColumns
            val row = offset / safeColumns
            positions[entries[start + offset].key] = GridRect(
                x = padding + column * (cell + spacing),
                y = top + row * (cell + spacing),
                width = cell,
                height = cell,
            )
        }
        top += ((count + safeColumns - 1) / safeColumns) * (cell + spacing)
    }
    return GridLayoutModel(
        entries = entries,
        positions = positions,
        contentHeight = (top - spacing + padding).coerceAtLeast(0f),
        columns = safeColumns,
    )
}

fun gridPhotoCell(viewportWidth: Int, columns: Int, spacing: Float, padding: Float): Float {
    val contentWidth = viewportWidth.toFloat() - padding * 2f
    if (columns <= 0 || contentWidth <= 0f) return 0f
    return ((contentWidth - (columns - 1) * spacing) / columns).coerceAtLeast(1f)
}

fun gridIsHeaderKey(key: Any?): Boolean =
    (key as? String)?.startsWith("header:") == true

/** 分区模式里同一张照片可能出现在多个分区，key 必须带上分区。 */
fun gridPhotoKey(section: String?, photo: ScannedPhoto): String =
    gridPhotoKey(section, photo.uri.toString())

fun gridPhotoKey(section: String?, uri: String): String =
    if (section == null) uri else "$section\u0000$uri"

fun GridRect.offsetBy(x: Float, y: Float): GridRect =
    GridRect(this.x + x, this.y + y, width, height)

fun GridRect.intersectsViewport(viewportHeight: Float, margin: Float): Boolean =
    y + height >= -margin && y <= viewportHeight + margin
