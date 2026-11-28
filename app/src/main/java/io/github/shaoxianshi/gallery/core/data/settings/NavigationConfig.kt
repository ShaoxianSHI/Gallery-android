package io.github.shaoxianshi.gallery.core.data.settings

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.shaoxianshi.gallery.R

/**
 * 应用级导航与显示配置。**设备本地**，不写 `.gallery/`。
 *
 * 按钮与菜单按五个界面状态分别配置：照片大图、照片缩略图（未选中 / 选中）、
 * 分组缩略图（未选中 / 选中）。事件相关动作始终保留在候选中，运行时再按当前
 * 对象自动隐藏，因此不再为“事件分组 / 其他分组”维护两套配置。
 */

enum class ActionPlacement(@param:StringRes val label: Int) {
    Outside(R.string.settings_action_outside),
    More(R.string.settings_action_more),
    Hidden(R.string.settings_action_hidden),
}

enum class ActionContext(@param:StringRes val label: Int) {
    Viewer(R.string.settings_context_viewer),
    ThumbUnselected(R.string.settings_context_thumb_unselected),
    GroupInnerUnselected(R.string.settings_context_group_inner_unselected),
    ThumbSelected(R.string.settings_context_thumb_selected),
    GroupUnselected(R.string.settings_context_group_unselected),
    GroupSelected(R.string.settings_context_group_selected),
}

/** 顶栏、菜单和大图底部栏共用的动作模型。 */
enum class UiAction(@param:StringRes val label: Int, val icon: ImageVector) {
    Search(R.string.tab_search, Icons.Default.Search),
    Rename(R.string.viewer_rename, Icons.Default.Edit),
    Edit(R.string.viewer_edit, Icons.Default.Edit),
    SelectAll(R.string.selection_all, Icons.Default.CheckCircleOutline),
    External(R.string.topbar_open_external, Icons.Default.OpenInNew),
    Share(R.string.viewer_share, Icons.Default.Share),
    Slideshow(R.string.action_slideshow, Icons.Default.Slideshow),
    ShareGroup(R.string.menu_share_group, Icons.Default.Share),
    Copy(R.string.action_copy, Icons.Default.ContentCopy),
    CopyPath(R.string.action_copy_path, Icons.Default.ContentCopy),
    CopyToAlbum(R.string.viewer_copy_to_album, Icons.Default.ContentCopy),
    MoveToAlbum(R.string.viewer_move_to_album, Icons.Default.DriveFileMove),
    Delete(R.string.selection_delete, Icons.Default.Delete),
    AssignEvent(R.string.event_assign, Icons.Default.Celebration),
    SetEventCover(R.string.event_set_cover, Icons.Default.Wallpaper),
    ClearEventCover(R.string.event_clear_cover, Icons.Default.Wallpaper),
    LeaveEvent(R.string.event_leave, Icons.Default.Delete),
    Favorite(R.string.viewer_favorite, Icons.Default.Star),
    ToggleGroupLayout(R.string.settings_action_toggle_layout, Icons.Default.ViewAgenda),
    Sort(R.string.settings_sort, Icons.Default.Sort),
    GridColumns(R.string.action_grid_columns, Icons.Default.GridView),
    GroupColumns(R.string.action_group_columns, Icons.Default.GridView),
    ToggleMosaic(R.string.action_mosaic, Icons.Default.ViewQuilt),
    CopyFilter(R.string.action_copy_filter, Icons.Default.ContentCopy),
    BackToGroups(R.string.menu_back_groups, Icons.Default.GridView),
    NewAlbum(R.string.album_new, Icons.Default.Add),
}

/** 一个界面状态的动作顺序和位置。 */
data class ActionConfig(
    val order: List<UiAction> = emptyList(),
    val placements: Map<String, String> = emptyMap(),
) {
    fun placement(action: UiAction): String = placements[action.name] ?: "more"
}

data class NavigationConfig(
    val tabs: List<String> = DEFAULT_TABS,
    val gridColumns: Int = 3,
    /** 分组卡片模式的列数：2 / 3 / 4。 */
    val groupColumns: Int = 2,
    /** 照片缩略图使用马赛克拼贴；分组卡片始终是普通网格。 */
    val photoMosaic: Boolean = false,
    /** 马赛克的基础格子档位 2..6，只由双指缩放调整，和普通网格的列数分开。 */
    val mosaicColumns: Int = 4,
    /** 日期分组按年 / 月 / 日聚合。 */
    val dateGrouping: DateGrouping = DateGrouping.Day,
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
    /** 外部日历：system / google。 */
    val calendarApp: String = CALENDAR_APP_SYSTEM,
    /** 五个界面状态各自的按钮与菜单配置，key 是 [ActionContext] 名。 */
    val actionConfigs: Map<String, ActionConfig> = DEFAULT_ACTION_CONFIGS,
    val photoSort: Boolean = true,
    val photoGroup: Boolean = true,
) {
    fun actionConfig(context: ActionContext): ActionConfig =
        actionConfigs[context.name] ?: DEFAULT_ACTION_CONFIGS.getValue(context.name)

    fun actions(context: ActionContext): List<UiAction> = actionConfig(context).order

    fun placements(context: ActionContext): Map<String, String> =
        actionConfig(context).placements

    fun placement(context: ActionContext, action: UiAction): String =
        placements(context)[action.name]
            ?: DEFAULT_ACTION_CONFIGS.getValue(context.name).placements[action.name]
            ?: "more"

    fun outsideActions(context: ActionContext): List<UiAction> =
        actions(context).filter { placement(context, it) == "outside" }

    fun moreActions(context: ActionContext): List<UiAction> =
        actions(context).filter { placement(context, it) == "more" }

    fun withActionConfig(context: ActionContext, value: ActionConfig): NavigationConfig =
        copy(actionConfigs = actionConfigs + (context.name to value))

    private fun <T> normalizeActions(items: List<T>, all: List<T>): List<T> {
        val known = items.distinct().filter { it in all }
        val missing = all.filterNot { it in known }
        if (missing.isEmpty()) return known
        // 新增动作按默认顺序插到已有顺序里最接近的位置，而不是一律追加到末尾。
        // 用户自己调整过的相对顺序保持不变。
        val merged = known.toMutableList()
        missing.forEach { item ->
            val defaultIndex = all.indexOf(item)
            val insertAt = merged.indexOfFirst { all.indexOf(it) > defaultIndex }
            if (insertAt >= 0) {
                merged.add(insertAt, item)
            } else {
                merged.add(item)
            }
        }
        return merged
    }

    fun normalized(): NavigationConfig {
        val cleaned = tabs
            .mapNotNull(::migrateKey)
            .filter { it in ALL_TABS }
            .distinct()
            .take(MAX_TABS)
        fun rank(raw: String?): Int = when (raw) {
            "outside" -> 0
            "more" -> 1
            else -> 2
        }
        val normalizedActions = ActionContext.entries.associate { context ->
            val fallback = DEFAULT_ACTION_CONFIGS.getValue(context.name)
            val stored = actionConfigs[context.name]
            val allowed = allowedActions(context)
            val order = normalizeActions(stored?.order.orEmpty(), allowed)
            val placements = allowed.associate { action ->
                val raw = stored?.placements?.get(action.name)
                    ?.takeIf { it in VALID_PLACEMENTS }
                    ?: fallback.placements[action.name]
                    ?: "more"
                action.name to raw
            }
            context.name to ActionConfig(
                order = order.sortedBy { rank(placements[it.name]) },
                placements = placements,
            )
        }
        return copy(
            tabs = cleaned.ifEmpty { DEFAULT_TABS },
            gridColumns = gridColumns.coerceIn(2, 6),
            groupColumns = groupColumns.coerceIn(2, 4),
            mosaicColumns = mosaicColumns.coerceIn(2, 6),
            groupLayouts = groupLayouts.filter { (key, value) ->
                key.isNotBlank() && (value == "sections" || value == "groups")
            },
            sortDirections = sortDirections.filterKeys { it.isNotBlank() },
            calendarApp = calendarApp.takeIf { it in CALENDAR_APPS } ?: CALENDAR_APP_SYSTEM,
            actionConfigs = normalizedActions,
        )
    }

    companion object {
        const val MAX_TABS = 5

        const val CALENDAR_APP_SYSTEM = "system"
        const val CALENDAR_APP_GOOGLE = "google"
        val CALENDAR_APPS = setOf(CALENDAR_APP_SYSTEM, CALENDAR_APP_GOOGLE)

        const val ALL = "all"
        const val DATE = "date"
        const val FOLDER = "folder"
        const val CAMERA = "camera"
        const val LENS = "lens"
        const val FORMAT = "format"
        const val PLACE = "place"
        const val REGION = "region"
        const val EVENT = "event"
        const val EVENT_TRIP = "event_trip"
        const val EVENT_SHOW = "event_show"
        const val EVENT_MOVIE = "event_movie"
        const val EVENT_GAME = "event_game"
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
            EVENT_TRIP,
            EVENT_SHOW,
            EVENT_MOVIE,
            EVENT_GAME,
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

        private val VALID_PLACEMENTS = setOf("outside", "more", "hidden")

        private val VIEWER_ACTIONS = listOf(
            UiAction.Edit,
            UiAction.Rename,
            UiAction.Favorite,
            UiAction.Share,
            UiAction.Delete,
            UiAction.Copy,
            UiAction.CopyPath,
            UiAction.CopyToAlbum,
            UiAction.MoveToAlbum,
            UiAction.AssignEvent,
            UiAction.SetEventCover,
            UiAction.Slideshow,
        )
        private val THUMB_UNSELECTED_ACTIONS = listOf(
            UiAction.Search,
            UiAction.SelectAll,
            UiAction.External,
            UiAction.Slideshow,
            UiAction.ToggleGroupLayout,
            UiAction.Sort,
            UiAction.GridColumns,
            UiAction.ToggleMosaic,
        )
        private val GROUP_INNER_UNSELECTED_ACTIONS = listOf(
            UiAction.Edit,
            UiAction.SelectAll,
            UiAction.External,
            UiAction.Slideshow,
            UiAction.ShareGroup,
            UiAction.Copy,
            UiAction.CopyPath,
            UiAction.CopyToAlbum,
            UiAction.MoveToAlbum,
            UiAction.Delete,
            UiAction.Sort,
            UiAction.GridColumns,
            UiAction.ToggleMosaic,
            UiAction.BackToGroups,
            UiAction.ClearEventCover,
        )
        private val THUMB_SELECTED_ACTIONS = listOf(
            UiAction.Rename,
            UiAction.SelectAll,
            UiAction.External,
            UiAction.Share,
            UiAction.Copy,
            UiAction.CopyPath,
            UiAction.CopyToAlbum,
            UiAction.MoveToAlbum,
            UiAction.Delete,
            UiAction.AssignEvent,
            UiAction.SetEventCover,
            UiAction.LeaveEvent,
        )
        private val GROUP_UNSELECTED_ACTIONS = listOf(
            UiAction.Search,
            UiAction.SelectAll,
            UiAction.External,
            UiAction.ToggleGroupLayout,
            UiAction.NewAlbum,
            UiAction.Sort,
            UiAction.GridColumns,
            UiAction.GroupColumns,
        )
        private val GROUP_SELECTED_ACTIONS = listOf(
            UiAction.Edit,
            UiAction.SelectAll,
            UiAction.External,
            UiAction.ShareGroup,
            UiAction.Copy,
            UiAction.CopyPath,
            UiAction.CopyToAlbum,
            UiAction.MoveToAlbum,
            UiAction.Delete,
            UiAction.ClearEventCover,
        )

        private fun allowedActions(context: ActionContext): List<UiAction> = when (context) {
            ActionContext.Viewer -> VIEWER_ACTIONS
            ActionContext.ThumbUnselected -> THUMB_UNSELECTED_ACTIONS
            ActionContext.GroupInnerUnselected -> GROUP_INNER_UNSELECTED_ACTIONS
            ActionContext.ThumbSelected -> THUMB_SELECTED_ACTIONS
            ActionContext.GroupUnselected -> GROUP_UNSELECTED_ACTIONS
            ActionContext.GroupSelected -> GROUP_SELECTED_ACTIONS
        }

        private fun defaultOutside(context: ActionContext): List<UiAction> = when (context) {
            ActionContext.Viewer -> listOf(
                UiAction.Edit,
                UiAction.Rename,
                UiAction.Favorite,
                UiAction.Share,
                UiAction.Delete,
            )
            ActionContext.ThumbUnselected -> listOf(
                UiAction.Search,
                UiAction.SelectAll,
                UiAction.External,
            )
            ActionContext.GroupInnerUnselected -> listOf(
                UiAction.Edit,
                UiAction.SelectAll,
                UiAction.External,
            )
            ActionContext.ThumbSelected -> listOf(
                UiAction.Rename,
                UiAction.SelectAll,
                UiAction.External,
            )
            ActionContext.GroupUnselected -> listOf(
                UiAction.Search,
                UiAction.SelectAll,
                UiAction.External,
            )
            ActionContext.GroupSelected -> listOf(
                UiAction.Edit,
                UiAction.SelectAll,
                UiAction.External,
            )
        }

        val DEFAULT_ACTION_CONFIGS: Map<String, ActionConfig> =
            ActionContext.entries.associate { context ->
                val order = allowedActions(context)
                val outside = defaultOutside(context).toSet()
                context.name to ActionConfig(
                    order = order,
                    placements = order.associate {
                        it.name to if (it in outside) "outside" else "more"
                    },
                )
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
