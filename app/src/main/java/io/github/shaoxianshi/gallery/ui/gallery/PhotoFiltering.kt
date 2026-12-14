package io.github.shaoxianshi.gallery.ui.gallery

import io.github.shaoxianshi.gallery.core.data.events.EventKind
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.isVideo
import io.github.shaoxianshi.gallery.core.data.saf.localDate
import io.github.shaoxianshi.gallery.core.data.settings.DateGrouping
import io.github.shaoxianshi.gallery.core.data.settings.dateGroupKeyMatches
import io.github.shaoxianshi.gallery.core.data.settings.toDateGroupKey
import io.github.shaoxianshi.gallery.ui.grid.ScrubberLabel
import java.time.LocalDate

/**
 * 照片列表的过滤条件。抽成数据类后，`PhotosScreen` 与搜索页的层级过滤共用同一套逻辑，
 * 也方便单元测试。
 */
internal data class PhotoFilter(
    val folderFilter: String? = null,
    val dateFilter: LocalDate? = null,
    val dateGroupFilter: String? = null,
    val kindFilter: MediaKind = MediaKind.All,
    val placeOnly: Boolean = false,
    val favoriteOnly: Boolean = false,
    val eventFilterName: String? = null,
    val eventKindFilter: EventKind? = null,
    val facetFilterMode: GroupMode? = null,
    val facetFilterKey: String? = null,
)

internal fun filterPhotos(
    photos: List<ScannedPhoto>,
    events: List<EventEntity>,
    filter: PhotoFilter,
): List<ScannedPhoto> = filterPhotos(photos, EventLookup(events), filter)

internal fun filterPhotos(
    photos: List<ScannedPhoto>,
    lookup: EventLookup,
    filter: PhotoFilter,
): List<ScannedPhoto> {
    val needsDate = filter.dateFilter != null || filter.dateGroupFilter != null
    return photos.filter { photo ->
        val date = if (needsDate) photo.localDate() else null
        (filter.kindFilter == MediaKind.All ||
            (filter.kindFilter == MediaKind.Videos) == photo.isVideo) &&
            (!filter.placeOnly || !photo.city.isNullOrBlank()) &&
            (!filter.favoriteOnly || photo.favorite) &&
            (filter.folderFilter == null || photo.folder == filter.folderFilter) &&
            (filter.dateFilter == null || date == filter.dateFilter) &&
            (
                filter.dateGroupFilter == null ||
                    dateGroupKeyMatches(date!!, filter.dateGroupFilter)
                ) &&
            (
                filter.eventFilterName == null ||
                    lookup.matchesGroupKey(photo, filter.eventFilterName)
                ) &&
            (
                filter.eventKindFilter == null ||
                    photoHasEventOfKind(photo, filter.eventKindFilter, lookup)
                ) &&
            (
                filter.facetFilterMode == null ||
                    filter.facetFilterKey == null ||
                    photoMatchesGroup(photo, filter.facetFilterMode, filter.facetFilterKey, lookup)
                )
    }
}

/** 按当前分组模式把照片摊平成「标题 + 照片」列表，顺序与网格 item 顺序一致。 */
internal fun buildPhotoGroups(
    visiblePhotos: List<ScannedPhoto>,
    folders: List<String>,
    showEmptyAlbums: Boolean,
    groupMode: GroupMode,
    sortDescending: Boolean,
    dateGrouping: DateGrouping,
    eventKindFilter: EventKind?,
    lookup: EventLookup,
): List<Pair<String, List<ScannedPhoto>>> {
    fun multiGroup(
        keysOf: (ScannedPhoto) -> List<String>,
    ): List<Pair<String, List<ScannedPhoto>>> {
        val grouped = linkedMapOf<String, MutableList<ScannedPhoto>>()
        visiblePhotos.forEach { photo ->
            keysOf(photo).distinct().forEach { key ->
                grouped.getOrPut(key) { mutableListOf() }.add(photo)
            }
        }
        return grouped.toList().sortedBy { it.first }
    }

    val raw = when (groupMode) {
        GroupMode.Date -> visiblePhotos
            .groupBy { it.localDate().toDateGroupKey(dateGrouping) }
            .toList()
            .sortedByDescending { it.first }

        GroupMode.Folder -> {
            val grouped = visiblePhotos.groupBy { it.folder }.toMutableMap()
            if (showEmptyAlbums) {
                folders.filter { it.isNotBlank() && it !in grouped }
                    .forEach { grouped[it] = emptyList() }
            }
            grouped.toList().sortedBy { it.first }
        }

        GroupMode.Camera -> visiblePhotos
            .groupBy { it.camera?.takeIf { c -> c.isNotBlank() } ?: "未知相机" }
            .toList()
            .sortedBy { it.first }

        GroupMode.Lens -> visiblePhotos
            .groupBy { it.lens?.takeIf { l -> l.isNotBlank() } ?: "未知镜头" }
            .toList()
            .sortedBy { it.first }

        GroupMode.Format -> visiblePhotos
            .groupBy { it.name.substringAfterLast('.', "").uppercase() }
            .toList()
            .sortedBy { it.first }

        GroupMode.Place -> visiblePhotos
            .groupBy { it.city?.takeIf { c -> c.isNotBlank() } ?: "未知地点" }
            .toList()
            .sortedBy { it.first }

        GroupMode.Region -> visiblePhotos
            .groupBy {
                it.region?.takeIf { r -> r.isNotBlank() }
                    ?: it.country?.takeIf { c -> c.isNotBlank() }
                    ?: "未知地区"
            }
            .toList()
            .sortedBy { it.first }

        GroupMode.Event -> multiGroup { eventGroupKeysOf(it, eventKindFilter, lookup) }

        GroupMode.EventSource -> multiGroup { eventFieldKeysOf(it, "source", lookup) }
        GroupMode.EventRating -> multiGroup { eventFieldKeysOf(it, "rating", lookup) }
        GroupMode.EventDestination -> multiGroup { eventFieldKeysOf(it, "destination", lookup) }
        GroupMode.EventShowType -> multiGroup { eventFieldKeysOf(it, "show_type", lookup) }
        GroupMode.EventPlatform -> multiGroup { eventFieldKeysOf(it, "platform", lookup) }
        GroupMode.EventTransport -> multiGroup { eventFieldKeysOf(it, "transport", lookup) }
        GroupMode.EventCompanions -> multiGroup { eventFieldKeysOf(it, "companions", lookup) }
        GroupMode.EventCity -> multiGroup { eventFieldKeysOf(it, "city", lookup) }
        GroupMode.EventVenue -> multiGroup { eventFieldKeysOf(it, "venue", lookup) }
        GroupMode.EventArtist -> multiGroup { eventFieldKeysOf(it, "artist", lookup) }
        GroupMode.EventGuests -> multiGroup { eventFieldKeysOf(it, "guests", lookup) }
        GroupMode.EventCreator -> multiGroup { eventFieldKeysOf(it, "creator", lookup) }
        GroupMode.EventDirector -> multiGroup { eventFieldKeysOf(it, "director", lookup) }
        GroupMode.EventActors -> multiGroup { eventFieldKeysOf(it, "actors", lookup) }
        GroupMode.EventLabel -> multiGroup { eventFieldKeysOf(it, "label", lookup) }
        GroupMode.EventTags -> multiGroup { eventFieldKeysOf(it, "tags", lookup) }
        GroupMode.EventDeveloper -> multiGroup { eventFieldKeysOf(it, "developer", lookup) }
        GroupMode.EventGenres -> multiGroup { eventFieldKeysOf(it, "genres", lookup) }
        GroupMode.EventGameStatus -> multiGroup { eventFieldKeysOf(it, "status", lookup) }
        GroupMode.None -> emptyList()
    }
    return sortedGroups(groupMode, raw, sortDescending, lookup.eventsByKey)
}

/** 照片网格的快速滚动条标签：无分组时按照片日期，分组时按分区标题 + 组内照片日期。 */
internal fun buildScrubberLabels(
    visiblePhotos: List<ScannedPhoto>,
    groupMode: GroupMode,
    groups: List<Pair<String, List<ScannedPhoto>>>,
    includeGroupHeaders: Boolean = true,
): List<ScrubberLabel?> {
    val labels = mutableListOf<ScrubberLabel?>()
    if (groupMode == GroupMode.None || !includeGroupHeaders) {
        // 进入分组后网格里只剩照片，没有分区标题，标签也必须一一对应。
        visiblePhotos.forEach {
            val date = it.localDate()
            labels += ScrubberLabel(date.year, date.monthValue)
        }
    } else {
        groups.forEach { (title, items) ->
            labels += if (groupMode == GroupMode.Date) {
                dateGroupScrubberLabel(title)
            } else {
                null
            }
            items.forEach {
                val date = it.localDate()
                labels += ScrubberLabel(date.year, date.monthValue)
            }
        }
    }
    return labels
}

/** 分组卡片的快速滚动条：日期/事件有年月就显示气泡，其余分组只显示滑块。 */
internal fun buildGroupScrubberLabels(
    groups: List<Pair<String, List<ScannedPhoto>>>,
    groupMode: GroupMode,
    eventsByKey: Map<String, EventEntity>,
): List<ScrubberLabel?> {
    return groups.map { (title, _) ->
        when (groupMode) {
            GroupMode.Date -> dateGroupScrubberLabel(title)
            GroupMode.Event -> eventsByKey[title]?.startedOn
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?.let { ScrubberLabel(it.year, it.monthValue) }
            else -> null
        }
    }
}

/** 日期分组 key 在快速滚动条里的气泡：年分组只显示年，月/日分组显示年月。 */
internal fun dateGroupScrubberLabel(key: String): ScrubberLabel? = when (key.length) {
    4 -> key.toIntOrNull()?.let { ScrubberLabel(it) }
    7 -> {
        val year = key.take(4).toIntOrNull()
        val month = key.substring(5).toIntOrNull()
        if (year != null && month != null) ScrubberLabel(year, month) else null
    }
    else -> runCatching { LocalDate.parse(key) }.getOrNull()
        ?.let { ScrubberLabel(it.year, it.monthValue) }
}
