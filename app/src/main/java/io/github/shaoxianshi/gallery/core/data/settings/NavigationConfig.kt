package io.github.shaoxianshi.gallery.core.data.settings

/**
 * 应用级导航与显示配置。**设备本地**，不写 `.gallery/`。
 *
 * 只放“界面怎么摆”，不放库的语义。`tabs` 是底部导航的 key 顺序；
 * `photos` 永远保留，见 [normalized]。
 */
data class NavigationConfig(
    val tabs: List<String> = DEFAULT_TABS,
    val gridColumns: Int = 3,
    val viewerShare: Boolean = true,
    val viewerEdit: Boolean = true,
    val viewerDelete: Boolean = true,
    val photoSort: Boolean = true,
    val photoGroup: Boolean = true,
) {
    fun normalized(): NavigationConfig {
        val cleaned = tabs.filter { it in ALL_TABS }.distinct()
        val withPhotos = if ("photos" in cleaned) cleaned else listOf("photos") + cleaned
        return copy(
            tabs = withPhotos.ifEmpty { DEFAULT_TABS },
            gridColumns = gridColumns.coerceIn(2, 6),
        )
    }

    companion object {
        const val PHOTOS = "photos"
        const val FOLDERS = "folders"
        const val CALENDAR = "calendar"
        const val SEARCH = "search"
        val ALL_TABS = listOf(PHOTOS, FOLDERS, CALENDAR, SEARCH)
        val DEFAULT_TABS = listOf(PHOTOS, FOLDERS, CALENDAR, SEARCH)
    }
}
