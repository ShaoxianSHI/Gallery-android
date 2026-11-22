package io.github.shaoxianshi.gallery.core.data.settings

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.ui.graphics.vector.ImageVector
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

enum class PhotoAction(@param:StringRes val label: Int, val icon: ImageVector) {
    Search(R.string.tab_search, Icons.Default.Search),
    Rename(R.string.viewer_rename, Icons.Default.Edit),
    SelectAll(R.string.selection_all, Icons.Default.CheckCircleOutline),
    External(R.string.topbar_open_external, Icons.Default.OpenInNew),
    Share(R.string.viewer_share, Icons.Default.Share),
    Copy(R.string.action_copy, Icons.Default.ContentCopy),
    CopyPath(R.string.action_copy_path, Icons.Default.ContentCopy),
    CopyToAlbum(R.string.viewer_copy_to_album, Icons.Default.ContentCopy),
    MoveToAlbum(R.string.viewer_move_to_album, Icons.Default.DriveFileMove),
    Delete(R.string.selection_delete, Icons.Default.Delete),
    AssignEvent(R.string.event_assign, Icons.Default.Celebration),
    SetEventCover(R.string.event_set_cover, Icons.Default.Wallpaper),
}

enum class GroupAction(@param:StringRes val label: Int, val icon: ImageVector) {
    SelectAll(R.string.selection_all, Icons.Default.CheckCircleOutline),
    External(R.string.topbar_open_external, Icons.Default.OpenInNew),
    Edit(R.string.viewer_edit, Icons.Default.Edit),
    Share(R.string.menu_share_group, Icons.Default.Share),
    Copy(R.string.action_copy, Icons.Default.ContentCopy),
    CopyPath(R.string.action_copy_path, Icons.Default.ContentCopy),
    CopyToAlbum(R.string.viewer_copy_to_album, Icons.Default.ContentCopy),
    MoveToAlbum(R.string.viewer_move_to_album, Icons.Default.DriveFileMove),
    Delete(R.string.selection_delete, Icons.Default.Delete),
    LeaveEvent(R.string.event_leave, Icons.Default.Delete),
    ClearEventCover(R.string.event_clear_cover, Icons.Default.Wallpaper),
}

enum class ViewerAction(@param:StringRes val label: Int, val icon: ImageVector) {
    Edit(R.string.viewer_edit, Icons.Default.Edit),
    Rename(R.string.viewer_rename, Icons.Default.Edit),
    Favorite(R.string.viewer_favorite, Icons.Default.Star),
    Share(R.string.viewer_share, Icons.Default.Share),
    Delete(R.string.viewer_delete, Icons.Default.Delete),
    Copy(R.string.action_copy, Icons.Default.ContentCopy),
    CopyPath(R.string.action_copy_path, Icons.Default.ContentCopy),
    CopyToAlbum(R.string.viewer_copy_to_album, Icons.Default.ContentCopy),
    MoveToAlbum(R.string.viewer_move_to_album, Icons.Default.DriveFileMove),
    AssignEvent(R.string.event_assign, Icons.Default.Celebration),
    SetEventCover(R.string.event_set_cover, Icons.Default.Wallpaper),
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
    /** 照片页无选中时的动作。 */
    val photoDefaultActions: List<PhotoAction> = DEFAULT_PHOTO_DEFAULT_ACTIONS,
    val photoDefaultPlacements: Map<String, String> = DEFAULT_PHOTO_DEFAULT_PLACEMENTS,
    /** 照片选中时的动作。 */
    val photoSelectionActions: List<PhotoAction> = DEFAULT_PHOTO_SELECTION_ACTIONS,
    val photoSelectionPlacements: Map<String, String> = DEFAULT_PHOTO_SELECTION_PLACEMENTS,
    /** 大图页动作的统一候选顺序；位置由 viewerPlacements 决定。 */
    val viewerActions: List<ViewerAction> = DEFAULT_VIEWER_ACTIONS,
    val viewerPlacements: Map<String, String> = DEFAULT_VIEWER_PLACEMENTS,
    val eventGroupActions: List<GroupAction> = DEFAULT_EVENT_GROUP_ACTIONS,
    val eventGroupPlacements: Map<String, String> = DEFAULT_EVENT_GROUP_PLACEMENTS,
    val otherGroupActions: List<GroupAction> = DEFAULT_OTHER_GROUP_ACTIONS,
    val otherGroupPlacements: Map<String, String> = DEFAULT_OTHER_GROUP_PLACEMENTS,
    val photoSort: Boolean = true,
    val photoGroup: Boolean = true,
) {
    fun photoDefaultPlacement(action: PhotoAction): String =
        photoDefaultPlacements[action.name]
            ?: DEFAULT_PHOTO_DEFAULT_PLACEMENTS[action.name] ?: "more"

    fun photoSelectionPlacement(action: PhotoAction): String =
        photoSelectionPlacements[action.name]
            ?: DEFAULT_PHOTO_SELECTION_PLACEMENTS[action.name] ?: "more"

    fun viewerPlacement(action: ViewerAction): String =
        viewerPlacements[action.name] ?: DEFAULT_VIEWER_PLACEMENTS[action.name] ?: "more"

    fun eventGroupPlacement(action: GroupAction): String =
        eventGroupPlacements[action.name]
            ?: DEFAULT_EVENT_GROUP_PLACEMENTS[action.name] ?: "more"

    fun otherGroupPlacement(action: GroupAction): String =
        otherGroupPlacements[action.name]
            ?: DEFAULT_OTHER_GROUP_PLACEMENTS[action.name] ?: "more"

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
        val mergedPhotoDefaultPlacements =
            DEFAULT_PHOTO_DEFAULT_PLACEMENTS + photoDefaultPlacements.filterValues {
                it in setOf("outside", "more", "hidden")
            }
        val mergedPhotoSelectionPlacements =
            DEFAULT_PHOTO_SELECTION_PLACEMENTS + photoSelectionPlacements.filterValues {
                it in setOf("outside", "more", "hidden")
            }
        val mergedViewerPlacements = DEFAULT_VIEWER_PLACEMENTS + viewerPlacements.filterValues {
            it in setOf("outside", "more", "hidden")
        }
        val mergedEventGroupPlacements =
            DEFAULT_EVENT_GROUP_PLACEMENTS + eventGroupPlacements.filterValues {
                it in setOf("outside", "more", "hidden")
            }
        val mergedOtherGroupPlacements =
            DEFAULT_OTHER_GROUP_PLACEMENTS + otherGroupPlacements.filterValues {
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
            photoDefaultActions = normalizeActions(
                photoDefaultActions,
                DEFAULT_PHOTO_DEFAULT_ACTIONS,
            ).sortedBy { rank(mergedPhotoDefaultPlacements[it.name]) },
            photoDefaultPlacements = mergedPhotoDefaultPlacements,
            photoSelectionActions = normalizeActions(
                photoSelectionActions,
                DEFAULT_PHOTO_SELECTION_ACTIONS,
            ).sortedBy { rank(mergedPhotoSelectionPlacements[it.name]) },
            photoSelectionPlacements = mergedPhotoSelectionPlacements,
            viewerActions = normalizeActions(viewerActions, ViewerAction.entries.toList())
                .sortedBy { rank(mergedViewerPlacements[it.name]) },
            viewerPlacements = mergedViewerPlacements,
            eventGroupActions = normalizeActions(
                eventGroupActions,
                DEFAULT_EVENT_GROUP_ACTIONS,
            ).sortedBy { rank(mergedEventGroupPlacements[it.name]) },
            eventGroupPlacements = mergedEventGroupPlacements,
            otherGroupActions = normalizeActions(
                otherGroupActions,
                DEFAULT_OTHER_GROUP_ACTIONS,
            ).sortedBy { rank(mergedOtherGroupPlacements[it.name]) },
            otherGroupPlacements = mergedOtherGroupPlacements,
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

        val DEFAULT_PHOTO_DEFAULT_ACTIONS = listOf(
            PhotoAction.Search,
            PhotoAction.SelectAll,
            PhotoAction.External,
        )
        val DEFAULT_PHOTO_DEFAULT_PLACEMENTS = DEFAULT_PHOTO_DEFAULT_ACTIONS.associate {
            it.name to "outside"
        }
        val DEFAULT_PHOTO_SELECTION_ACTIONS = listOf(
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
        val DEFAULT_PHOTO_SELECTION_PLACEMENTS = DEFAULT_PHOTO_SELECTION_ACTIONS.associate {
            it.name to if (it in listOf(
                    PhotoAction.Rename,
                    PhotoAction.SelectAll,
                    PhotoAction.External,
                )
            ) "outside" else "more"
        }
        val DEFAULT_EVENT_GROUP_ACTIONS = listOf(
            GroupAction.Edit,
            GroupAction.SelectAll,
            GroupAction.External,
            GroupAction.Share,
            GroupAction.Copy,
            GroupAction.CopyPath,
            GroupAction.CopyToAlbum,
            GroupAction.MoveToAlbum,
            GroupAction.Delete,
            GroupAction.LeaveEvent,
            GroupAction.ClearEventCover,
        )
        val DEFAULT_EVENT_GROUP_PLACEMENTS = DEFAULT_EVENT_GROUP_ACTIONS.associate {
            it.name to if (it in listOf(
                    GroupAction.SelectAll,
                    GroupAction.External,
                    GroupAction.Edit,
                )
            ) "outside" else "more"
        }
        val DEFAULT_OTHER_GROUP_ACTIONS = listOf(
            GroupAction.Edit,
            GroupAction.SelectAll,
            GroupAction.External,
            GroupAction.Share,
            GroupAction.Copy,
            GroupAction.CopyPath,
            GroupAction.CopyToAlbum,
            GroupAction.MoveToAlbum,
            GroupAction.Delete,
        )
        val DEFAULT_OTHER_GROUP_PLACEMENTS = DEFAULT_OTHER_GROUP_ACTIONS.associate {
            it.name to if (it in listOf(
                    GroupAction.SelectAll,
                    GroupAction.External,
                    GroupAction.Edit,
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
