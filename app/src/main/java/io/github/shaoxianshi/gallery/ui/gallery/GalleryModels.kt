package io.github.shaoxianshi.gallery.ui.gallery

import android.content.IntentSender
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.collation.PinyinKey
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.displayTime
import io.github.shaoxianshi.gallery.core.data.saf.localDate
import io.github.shaoxianshi.gallery.core.data.settings.NavigationConfig
import java.time.LocalDate

internal enum class Page {
    Photos,
    Folders,
    Calendar,
    Search,
}

/**
 * 网格滚动位置。层级栈只存“父层”，进入分组/日历某天时把当前网格位置一并压栈，
 * 返回后按 index + offset 恢复，避免被点进去的那一项顶到屏幕边缘。
 */
internal data class GridScroll(
    val index: Int,
    val offset: Int,
    val groupCards: Boolean,
)

internal data class PhotoLevel(
    val pageName: String,
    val folderFilter: String?,
    val dateFilter: LocalDate?,
    val kindFilter: MediaKind,
    val favoriteOnly: Boolean,
    val placeOnly: Boolean,
    val eventFilterName: String?,
    val facetFilterModeName: String?,
    val facetFilterKey: String?,
    val selectedGroupModeName: String?,
    val selectedGroupKey: String?,
    val groupIndex: Int,
    val sortIndex: Int,
    val gridIndex: Int,
    val gridOffset: Int,
    val groupCards: Boolean,
    val returnToCalendarOnBack: Boolean,
    val drawerEntry: DrawerEntry,
)

/** 底部导航项：桌面端能用来“分组”的字段都可以放到这里。 */
internal enum class NavItem(
    @param:StringRes val label: Int,
    val icon: ImageVector,
    val key: String,
    val page: Page,
    val group: GroupMode?,
) {
    All(R.string.nav_all, Icons.Default.PhotoLibrary, NavigationConfig.ALL, Page.Photos, GroupMode.None),
    Date(R.string.nav_date, Icons.Default.CalendarToday, NavigationConfig.DATE, Page.Photos, GroupMode.Date),
    Folder(R.string.nav_folder, Icons.Default.Folder, NavigationConfig.FOLDER, Page.Photos, GroupMode.Folder),
    Camera(R.string.nav_camera, Icons.Default.PhotoCamera, NavigationConfig.CAMERA, Page.Photos, GroupMode.Camera),
    Lens(R.string.nav_lens, Icons.Default.CameraAlt, NavigationConfig.LENS, Page.Photos, GroupMode.Lens),
    Format(R.string.nav_format, Icons.Default.Description, NavigationConfig.FORMAT, Page.Photos, GroupMode.Format),
    Place(R.string.nav_place, Icons.Default.Place, NavigationConfig.PLACE, Page.Photos, GroupMode.Place),
    Region(R.string.nav_region, Icons.Default.Public, NavigationConfig.REGION, Page.Photos, GroupMode.Region),
    Event(R.string.nav_event, Icons.Default.Celebration, NavigationConfig.EVENT, Page.Photos, GroupMode.Event),
    Calendar(R.string.tab_calendar, Icons.Default.CalendarMonth, NavigationConfig.CALENDAR, Page.Calendar, null),
    ;

    companion object {
        fun byKey(key: String): NavItem? = entries.firstOrNull { it.key == key }
    }
}

internal enum class PhotoSort(@param:StringRes val label: Int) {
    Name(R.string.sort_name),
    Date(R.string.sort_date),
    Size(R.string.sort_size),
    Camera(R.string.sort_camera),
    Lens(R.string.sort_lens),
    Format(R.string.sort_format),
    Place(R.string.sort_place),
    Added(R.string.sort_added),
}

internal enum class GroupMode(@param:StringRes val label: Int) {
    None(R.string.group_none),
    Date(R.string.group_date),
    Folder(R.string.group_folder),
    Camera(R.string.group_camera),
    Lens(R.string.group_lens),
    Format(R.string.group_format),
    Place(R.string.group_place),
    Region(R.string.group_region),
    Event(R.string.group_event),
}

internal enum class MediaKind { All, Images, Videos }

internal enum class DrawerEntry(@param:StringRes val label: Int, val icon: ImageVector) {
    AllMedia(R.string.drawer_all_media, Icons.Default.PhotoLibrary),
    Recent(R.string.drawer_recent, Icons.Default.Schedule),
    Images(R.string.drawer_images, Icons.Default.Image),
    Videos(R.string.drawer_videos, Icons.Default.Movie),
    Search(R.string.drawer_search, Icons.Default.Search),
    Favorites(R.string.drawer_favorites, Icons.Default.Star),
    NewEvent(R.string.drawer_new_event, Icons.Default.AddCircle),
    EditEvents(R.string.drawer_edit_events, Icons.Default.EditCalendar),
}

internal enum class GroupLayout { Sections, Groups }

internal fun groupKeyOf(photo: ScannedPhoto, mode: GroupMode): String {
    return when (mode) {
        GroupMode.None -> ""
        GroupMode.Date -> photo.localDate().toString()
        GroupMode.Folder -> photo.folder
        GroupMode.Camera -> photo.camera?.takeIf { it.isNotBlank() } ?: "未知相机"
        GroupMode.Lens -> photo.lens?.takeIf { it.isNotBlank() } ?: "未知镜头"
        GroupMode.Format -> photo.name.substringAfterLast('.', "").uppercase()
        GroupMode.Place -> photo.city?.takeIf { it.isNotBlank() } ?: "未知地点"
        GroupMode.Region -> photo.region?.takeIf { it.isNotBlank() }
            ?: photo.country?.takeIf { it.isNotBlank() }
            ?: "未知地区"

        GroupMode.Event -> photo.eventName?.takeIf { it.isNotBlank() } ?: "未分组事件"
    }
}

internal fun photoMatchesGroup(photo: ScannedPhoto, mode: GroupMode, key: String): Boolean {
    return mode == GroupMode.None || groupKeyOf(photo, mode) == key
}

internal fun isUnknownGroupKey(mode: GroupMode, key: String): Boolean {
    return when (mode) {
        GroupMode.Camera -> key == "未知相机"
        GroupMode.Lens -> key == "未知镜头"
        GroupMode.Place -> key == "未知地点"
        GroupMode.Region -> key == "未知地区"
        GroupMode.Event -> key == "未分组事件"
        GroupMode.Format -> key.isBlank()
        GroupMode.None, GroupMode.Date, GroupMode.Folder -> false
    }
}

internal fun parseSortDirections(raw: String): Map<String, Boolean> {
    if (raw.isBlank()) return emptyMap()
    return raw.split(';').mapNotNull { part ->
        val index = part.indexOf('=')
        if (index <= 0) return@mapNotNull null
        val key = part.substring(0, index).trim()
        val value = part.substring(index + 1).trim().toBooleanStrictOrNull()
        if (key.isEmpty() || value == null) null else key to value
    }.toMap()
}

internal fun sortedGroups(
    mode: GroupMode,
    groups: List<Pair<String, List<ScannedPhoto>>>,
    descending: Boolean,
    events: List<EventEntity>,
): List<Pair<String, List<ScannedPhoto>>> {
    val eventByTitle = events.associateBy { it.name }
    fun groupOrder(title: String): String? {
        if (isUnknownGroupKey(mode, title)) return null
        return when (mode) {
            GroupMode.Date, GroupMode.Folder, GroupMode.Camera, GroupMode.Lens,
            GroupMode.Format, GroupMode.Place, GroupMode.Region,
            -> if (mode == GroupMode.Date) title else PinyinKey.of(title)

            GroupMode.Event -> {
                val event = eventByTitle[title] ?: return null
                val date = event.startedOn?.takeIf { it.isNotBlank() } ?: return null
                val id = event.desktopId ?: event.id
                "$date#${id.toString().padStart(8, '0')}"
            }

            GroupMode.None -> null
        }
    }

    val valued = groups.mapNotNull { group -> groupOrder(group.first)?.let { it to group } }
    val unvalued = groups.filter { groupOrder(it.first) == null }
        .sortedBy { PinyinKey.of(it.first) }
    val comparator = compareBy<Pair<String, Pair<String, List<ScannedPhoto>>>> { it.first }
        .thenBy { PinyinKey.of(it.second.first) }
    val ordered = valued.sortedWith(if (descending) comparator.reversed() else comparator)
    return ordered.map { it.second } + unvalued
}

private val photoNameComparator: Comparator<ScannedPhoto> =
    compareBy<ScannedPhoto> { it.namePinyin ?: PinyinKey.of(it.name) }
        .thenBy { it.relPath }

internal fun sortPhotos(
    photos: List<ScannedPhoto>,
    mode: PhotoSort,
    descending: Boolean,
): List<ScannedPhoto> {
    fun ordered(comparator: Comparator<ScannedPhoto>): List<ScannedPhoto> {
        return photos.sortedWith(if (descending) comparator.reversed() else comparator)
    }

    fun textSort(selector: (ScannedPhoto) -> String?): List<ScannedPhoto> {
        val unknown = photos.filter { selector(it).isNullOrBlank() }
            .sortedWith(photoNameComparator)
        val known = photos.filterNot { selector(it).isNullOrBlank() }
        val comparator = compareBy<ScannedPhoto> { selector(it)!!.lowercase() }
            .then(photoNameComparator)
        return known.sortedWith(if (descending) comparator.reversed() else comparator) + unknown
    }

    return when (mode) {
        PhotoSort.Name -> ordered(photoNameComparator)
        PhotoSort.Date -> ordered(compareBy<ScannedPhoto> { it.displayTime }.then(photoNameComparator))
        PhotoSort.Size -> ordered(compareBy<ScannedPhoto> { it.size }.then(photoNameComparator))
        PhotoSort.Camera -> textSort { it.camera }
        PhotoSort.Lens -> textSort { it.lens }
        PhotoSort.Format -> textSort { it.name.substringAfterLast('.', "").ifBlank { null } }
        PhotoSort.Place -> textSort { it.city }
        PhotoSort.Added -> ordered(
            compareBy<ScannedPhoto> { it.lastModified }.then(photoNameComparator),
        )
    }
}

internal data class DeleteRequest(
    val photos: List<ScannedPhoto>,
    val trashIntent: IntentSender?,
)

internal fun NavigationConfig.groupLayoutFor(mode: GroupMode): GroupLayout {
    return if (groupLayouts[mode.name] == "groups") GroupLayout.Groups else GroupLayout.Sections
}

internal fun NavigationConfig.withGroupLayout(
    mode: GroupMode,
    layout: GroupLayout,
): NavigationConfig {
    val value = if (layout == GroupLayout.Groups) "groups" else "sections"
    return copy(groupLayouts = groupLayouts + (mode.name to value)).normalized()
}

internal fun NavigationConfig.sortDescendingFor(mode: GroupMode): Boolean {
    return sortDirections[mode.name] ?: true
}

internal fun NavigationConfig.withSortDescending(
    mode: GroupMode,
    descending: Boolean,
): NavigationConfig {
    return copy(sortDirections = sortDirections + (mode.name to descending)).normalized()
}
