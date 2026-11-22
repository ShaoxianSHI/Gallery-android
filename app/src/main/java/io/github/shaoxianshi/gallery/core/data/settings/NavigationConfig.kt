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

enum class ActionPlacement(@param:StringRes val label: Int) {
    Outside(R.string.settings_action_outside),
    More(R.string.settings_action_more),
    Hidden(R.string.settings_action_hidden),
}

enum class PhotoAction(@param:StringRes val label: Int) {
    Search(R.string.tab_search),
    Rename(R.string.viewer_rename),
    SelectAll(R.string.selection_all),
    External(R.string.topbar_open_external),
    Share(R.string.viewer_share),
    Copy(R.string.action_copy),
    CopyPath(R.string.action_copy_path),
    CopyToAlbum(R.string.viewer_copy_to_album),
    MoveToAlbum(R.string.viewer_move_to_album),
    Delete(R.string.selection_delete),
    AssignEvent(R.string.event_assign),
    SetEventCover(R.string.event_set_cover),
}

enum class ViewerAction(@param:StringRes val label: Int) {
    Edit(R.string.viewer_edit),
    Rename(R.string.viewer_rename),
    Favorite(R.string.viewer_favorite),
    Share(R.string.viewer_share),
    Delete(R.string.viewer_delete),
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
    /** 照片页动作的统一候选顺序；位置由 photoPlacements 决定。 */
    val photoActions: List<PhotoAction> = DEFAULT_PHOTO_ACTIONS,
    val photoPlacements: Map<String, String> = DEFAULT_PHOTO_PLACEMENTS,
    /** 大图页动作的统一候选顺序；位置由 viewerPlacements 决定。 */
    val viewerActions: List<ViewerAction> = DEFAULT_VIEWER_ACTIONS,
    val viewerPlacements: Map<String, String> = DEFAULT_VIEWER_PLACEMENTS,
    val photoSort: Boolean = true,
    val photoGroup: Boolean = true,
) {
    fun photoPlacement(action: PhotoAction): String =
        photoPlacements[action.name] ?: DEFAULT_PHOTO_PLACEMENTS[action.name] ?: "more"

    fun viewerPlacement(action: ViewerAction): String =
        viewerPlacements[action.name] ?: DEFAULT_VIEWER_PLACEMENTS[action.name] ?: "more"

    private fun <T> normalizeActions(items: List<T>, all: List<T>): List<T> {
        val known = items.distinct()
        return known + all.filterNot { it in known }
    }

    fun normalized(): NavigationConfig {
        val cleaned = tabs
            .mapNotNull(::migrateKey)
            .filter { it in ALL_TABS }
            .distinct()
            .take(MAX_TABS)
        val mergedPhotoPlacements = DEFAULT_PHOTO_PLACEMENTS + photoPlacements.filterValues {
            it in setOf("outside", "more", "hidden")
        }
        val mergedViewerPlacements = DEFAULT_VIEWER_PLACEMENTS + viewerPlacements.filterValues {
            it in setOf("outside", "more", "hidden")
        }
        fun rank(raw: String?): Int = when (raw) {
            "outside" -> 0
            "more" -> 1
            else -> 2
        }
        return copy(
            tabs = cleaned.ifEmpty { DEFAULT_TABS },
            gridColumns = gridColumns.coerceIn(2, 6),
            groupColumns = groupColumns.coerceIn(2, 4),
            groupLayouts = groupLayouts.filter { (key, value) ->
                key.isNotBlank() && (value == "sections" || value == "groups")
            },
            sortDirections = sortDirections.filterKeys { it.isNotBlank() },
            photoActions = normalizeActions(photoActions, PhotoAction.entries.toList())
                .sortedBy { rank(mergedPhotoPlacements[it.name]) },
            viewerActions = normalizeActions(viewerActions, ViewerAction.entries.toList())
                .sortedBy { rank(mergedViewerPlacements[it.name]) },
            photoPlacements = mergedPhotoPlacements,
            viewerPlacements = mergedViewerPlacements,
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
        const val EVENT_SOURCE = "event_source"
        const val EVENT_RATING = "event_rating"
        const val EVENT_DESTINATION = "event_destination"
        const val EVENT_SHOW_TYPE = "event_show_type"
        const val EVENT_PLATFORM = "event_platform"
        const val EVENT_TRANSPORT = "event_transport"
        const val EVENT_COMPANIONS = "event_companions"
        const val EVENT_CITY = "event_city"
        const val EVENT_VENUE = "event_venue"
        const val EVENT_ARTIST = "event_artist"
        const val EVENT_GUESTS = "event_guests"
        const val EVENT_CREATOR = "event_creator"
        const val EVENT_DIRECTOR = "event_director"
        const val EVENT_ACTORS = "event_actors"
        const val EVENT_LABEL = "event_label"
        const val EVENT_TAGS = "event_tags"
        const val EVENT_DEVELOPER = "event_developer"
        const val EVENT_GENRES = "event_genres"
        const val EVENT_GAMESTATUS = "event_status"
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
            EVENT_SOURCE,
            EVENT_RATING,
            EVENT_DESTINATION,
            EVENT_SHOW_TYPE,
            EVENT_PLATFORM,
            EVENT_TRANSPORT,
            EVENT_COMPANIONS,
            EVENT_CITY,
            EVENT_VENUE,
            EVENT_ARTIST,
            EVENT_GUESTS,
            EVENT_CREATOR,
            EVENT_DIRECTOR,
            EVENT_ACTORS,
            EVENT_LABEL,
            EVENT_TAGS,
            EVENT_DEVELOPER,
            EVENT_GENRES,
            EVENT_GAMESTATUS,
            CALENDAR,
        )
        val DEFAULT_TABS = listOf(ALL, FOLDER, CALENDAR, PLACE)

        val DEFAULT_PHOTO_ACTIONS = listOf(
            PhotoAction.Search,
            PhotoAction.Rename,
            PhotoAction.SelectAll,
            PhotoAction.External,
            PhotoAction.Share,
            PhotoAction.Copy,
            PhotoAction.CopyPath,
            PhotoAction.CopyToAlbum,
            PhotoAction.MoveToAlbum,
            PhotoAction.Delete,
            PhotoAction.AssignEvent,
            PhotoAction.SetEventCover,
        )
        val DEFAULT_PHOTO_PLACEMENTS = DEFAULT_PHOTO_ACTIONS.associate {
            it.name to if (it in listOf(
                    PhotoAction.Search,
                    PhotoAction.Rename,
                    PhotoAction.SelectAll,
                    PhotoAction.External,
                )
            ) "outside" else "more"
        }
        val DEFAULT_VIEWER_ACTIONS = listOf(
            ViewerAction.Edit,
            ViewerAction.Rename,
            ViewerAction.Favorite,
            ViewerAction.Share,
            ViewerAction.Delete,
            ViewerAction.Copy,
            ViewerAction.CopyPath,
            ViewerAction.CopyToAlbum,
            ViewerAction.MoveToAlbum,
            ViewerAction.AssignEvent,
            ViewerAction.SetEventCover,
        )
        val DEFAULT_VIEWER_PLACEMENTS = DEFAULT_VIEWER_ACTIONS.associate {
            it.name to if (it in listOf(
                    ViewerAction.Edit,
                    ViewerAction.Rename,
                    ViewerAction.Favorite,
                    ViewerAction.Share,
                    ViewerAction.Delete,
                )
            ) "outside" else "more"
        }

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
