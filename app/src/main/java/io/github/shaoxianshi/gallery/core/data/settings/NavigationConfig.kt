package io.github.shaoxianshi.gallery.core.data.settings

/**
 * 应用级导航与显示配置。**设备本地**，不写 `.gallery/`。
 *
 * `tabs` 是底部导航的 key 顺序。可选项不再只是页面，而是桌面端的“分组方式”：
 * 所有媒体 / 日期 / 文件夹 / 相机 / 镜头 / 格式 / 地点 / 地区，外加日历页。
 * 最多同时显示 [MAX_TABS] 个；搜索固定在照片页左上角，不占底栏。
 */
data class NavigationConfig(
    val tabs: List<String> = DEFAULT_TABS,
    val gridColumns: Int = 3,
    /** 分组卡片模式的列数：2 / 3 / 4。 */
    val groupColumns: Int = 2,
    val searchAllLibrary: Boolean = true,
    /** 每种分组模式各自的「分区 / 卡片」布局，key 是 GroupMode 名。 */
    val groupLayouts: Map<String, String> = emptyMap(),
    /** 每种分组模式各自的升序 / 降序，key 是 GroupMode 名。 */
    val sortDirections: Map<String, Boolean> = emptyMap(),
    val viewerShare: Boolean = true,
    val viewerEdit: Boolean = true,
    val viewerDelete: Boolean = true,
    /** 是否允许打开 JavDB / Pornhub 的影片链接；默认关闭。 */
    val movieAdultSources: Boolean = false,
    val photoSort: Boolean = true,
    val photoGroup: Boolean = true,
) {
    fun normalized(): NavigationConfig {
        val cleaned = tabs
            .mapNotNull(::migrateKey)
            .filter { it in ALL_TABS }
            .distinct()
            .take(MAX_TABS)
        return copy(
            tabs = cleaned.ifEmpty { DEFAULT_TABS },
            gridColumns = gridColumns.coerceIn(2, 6),
            groupColumns = groupColumns.coerceIn(2, 4),
            groupLayouts = groupLayouts.filter { (key, value) ->
                key.isNotBlank() && (value == "sections" || value == "groups")
            },
            sortDirections = sortDirections.filterKeys { it.isNotBlank() },
        )
    }

    companion object {
        const val MAX_TABS = 5

        const val ALL = "all"
        const val DATE = "date"
        const val FOLDER = "folder"
        const val CAMERA = "camera"
        const val LENS = "lens"
        const val FORMAT = "format"
        const val PLACE = "place"
        const val REGION = "region"
        const val EVENT = "event"
        const val CALENDAR = "calendar"

        val ALL_TABS = listOf(
            ALL,
            DATE,
            FOLDER,
            CAMERA,
            LENS,
            FORMAT,
            PLACE,
            REGION,
            EVENT,
            CALENDAR,
        )
        val DEFAULT_TABS = listOf(ALL, FOLDER, CALENDAR, PLACE)

        /** 旧版本的 key（photos/folders/search）迁移到新模型。 */
        private fun migrateKey(key: String): String? {
            return when (key) {
                "photos" -> ALL
                "folders" -> FOLDER
                "search" -> null
                "calendar" -> CALENDAR
                else -> key
            }
        }
    }
}
