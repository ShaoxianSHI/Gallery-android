package io.github.shaoxianshi.gallery.core.data.settings

import androidx.annotation.StringRes
import io.github.shaoxianshi.gallery.R

/**
 * 应用级导航与显示配置。**设备本地**，不写 `.gallery/`。
 *
 * `tabs` 是底部导航的 key 顺序。可选项不再只是页面，而是桌面端的“分组方式”：
 * 所有媒体 / 日期 / 文件夹 / 相机 / 镜头 / 格式 / 地点 / 地区，外加日历页。
 * 最多同时显示 [MAX_TABS] 个；搜索固定在照片页左上角，不占底栏。
 */

enum class PhotoBarAction(@param:StringRes val label: Int) {
    Search(R.string.tab_search),
    Rename(R.string.viewer_rename),
    SelectAll(R.string.selection_all),
    External(R.string.topbar_open_external),
}

enum class PhotoMenuAction(@param:StringRes val label: Int) {
    Share(R.string.viewer_share),
    Copy(R.string.action_copy),
    CopyPath(R.string.action_copy_path),
    CopyToAlbum(R.string.viewer_copy_to_album),
    MoveToAlbum(R.string.viewer_move_to_album),
    Delete(R.string.selection_delete),
    AssignEvent(R.string.event_assign),
    SetEventCover(R.string.event_set_cover),
}

enum class ViewerBarAction(@param:StringRes val label: Int) {
    Edit(R.string.viewer_edit),
    Rename(R.string.viewer_rename),
    Favorite(R.string.viewer_favorite),
    Share(R.string.viewer_share),
    Delete(R.string.viewer_delete),
}

enum class ViewerMenuAction(@param:StringRes val label: Int) {
    Copy(R.string.action_copy),
    CopyPath(R.string.action_copy_path),
    CopyToAlbum(R.string.viewer_copy_to_album),
    MoveToAlbum(R.string.viewer_move_to_album),
    AssignEvent(R.string.event_assign),
    SetEventCover(R.string.event_set_cover),
}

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
    /** 照片页顶栏（搜索/重命名/全选/外部打开）的可见性与顺序。 */
    val photoBarActions: List<PhotoBarAction> = DEFAULT_PHOTO_BAR,
    /** 照片选择态 ⋮ 菜单的可见性与顺序。 */
    val photoMenuActions: List<PhotoMenuAction> = DEFAULT_PHOTO_MENU,
    /** 大图页底部按钮的可见性与顺序。 */
    val viewerBarActions: List<ViewerBarAction> = DEFAULT_VIEWER_BAR,
    /** 大图页 ⋮ 菜单的可见性与顺序。 */
    val viewerMenuActions: List<ViewerMenuAction> = DEFAULT_VIEWER_MENU,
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
            photoBarActions = photoBarActions.distinct(),
            photoMenuActions = photoMenuActions.distinct(),
            viewerBarActions = viewerBarActions.distinct(),
            viewerMenuActions = viewerMenuActions.distinct(),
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

        val DEFAULT_PHOTO_BAR = listOf(
            PhotoBarAction.Search,
            PhotoBarAction.Rename,
            PhotoBarAction.SelectAll,
            PhotoBarAction.External,
        )
        val DEFAULT_PHOTO_MENU = listOf(
            PhotoMenuAction.Share,
            PhotoMenuAction.Copy,
            PhotoMenuAction.CopyPath,
            PhotoMenuAction.CopyToAlbum,
            PhotoMenuAction.MoveToAlbum,
            PhotoMenuAction.Delete,
            PhotoMenuAction.AssignEvent,
            PhotoMenuAction.SetEventCover,
        )
        val DEFAULT_VIEWER_BAR = listOf(
            ViewerBarAction.Edit,
            ViewerBarAction.Rename,
            ViewerBarAction.Favorite,
            ViewerBarAction.Share,
            ViewerBarAction.Delete,
        )
        val DEFAULT_VIEWER_MENU = listOf(
            ViewerMenuAction.Copy,
            ViewerMenuAction.CopyPath,
            ViewerMenuAction.CopyToAlbum,
            ViewerMenuAction.MoveToAlbum,
            ViewerMenuAction.AssignEvent,
            ViewerMenuAction.SetEventCover,
        )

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
