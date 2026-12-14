package io.github.shaoxianshi.gallery.ui.gallery

import android.content.IntentSender
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.collation.PinyinKey
import io.github.shaoxianshi.gallery.core.data.events.EventDraft
import io.github.shaoxianshi.gallery.core.data.events.EventKind
import io.github.shaoxianshi.gallery.core.data.events.multiValueFieldIds
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.displayTime
import io.github.shaoxianshi.gallery.core.data.saf.localDate
import io.github.shaoxianshi.gallery.core.data.settings.NavigationConfig
import io.github.shaoxianshi.gallery.core.data.settings.dateGroupKeyMatches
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
    /** 打开的日期分组 key：2024 / 2024-05 / 2024-05-03。 */
    val dateGroupFilter: String?,
    val kindFilter: MediaKind,
    val favoriteOnly: Boolean,
    val placeOnly: Boolean,
    val eventFilterName: String?,
    val eventKindFilterName: String?,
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
)

/** 底部导航项：桌面端能用来“分组”的字段都可以放到这里。 */
internal enum class NavItem(
    @param:StringRes val label: Int,
    val icon: ImageVector,
    val key: String,
    val page: Page,
    val group: GroupMode?,
    val eventKind: EventKind? = null,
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
    EventTrip(R.string.event_kind_trip, Icons.Default.FlightTakeoff, NavigationConfig.EVENT_TRIP, Page.Photos, GroupMode.Event, EventKind.Trip),
    EventShow(R.string.event_kind_show, Icons.Default.TheaterComedy, NavigationConfig.EVENT_SHOW, Page.Photos, GroupMode.Event, EventKind.Show),
    EventMovie(R.string.event_kind_movie, Icons.Default.Movie, NavigationConfig.EVENT_MOVIE, Page.Photos, GroupMode.Event, EventKind.Movie),
    EventGame(R.string.event_kind_game, Icons.Default.SportsEsports, NavigationConfig.EVENT_GAME, Page.Photos, GroupMode.Event, EventKind.Game),
    EventSource(R.string.nav_event_source, Icons.Default.Description, NavigationConfig.EVENT_SOURCE, Page.Photos, GroupMode.EventSource),
    EventRating(R.string.nav_event_rating, Icons.Default.Star, NavigationConfig.EVENT_RATING, Page.Photos, GroupMode.EventRating),
    EventDestination(R.string.nav_event_destination, Icons.Default.Place, NavigationConfig.EVENT_DESTINATION, Page.Photos, GroupMode.EventDestination),
    EventShowType(R.string.nav_event_show_type, Icons.Default.Celebration, NavigationConfig.EVENT_SHOW_TYPE, Page.Photos, GroupMode.EventShowType),
    EventPlatform(R.string.nav_event_platform, Icons.Default.Public, NavigationConfig.EVENT_PLATFORM, Page.Photos, GroupMode.EventPlatform),
    EventTransport(R.string.nav_event_transport, Icons.Default.Description, NavigationConfig.EVENT_TRANSPORT, Page.Photos, GroupMode.EventTransport),
    EventCompanions(R.string.nav_event_companions, Icons.Default.Description, NavigationConfig.EVENT_COMPANIONS, Page.Photos, GroupMode.EventCompanions),
    EventCity(R.string.nav_event_city, Icons.Default.Description, NavigationConfig.EVENT_CITY, Page.Photos, GroupMode.EventCity),
    EventVenue(R.string.nav_event_venue, Icons.Default.Description, NavigationConfig.EVENT_VENUE, Page.Photos, GroupMode.EventVenue),
    EventArtist(R.string.nav_event_artist, Icons.Default.Person, NavigationConfig.EVENT_ARTIST, Page.Photos, GroupMode.EventArtist),
    EventGuests(R.string.nav_event_guests, Icons.Default.Description, NavigationConfig.EVENT_GUESTS, Page.Photos, GroupMode.EventGuests),
    EventCreator(R.string.nav_event_creator, Icons.Default.Description, NavigationConfig.EVENT_CREATOR, Page.Photos, GroupMode.EventCreator),
    EventDirector(R.string.nav_event_director, Icons.Default.Description, NavigationConfig.EVENT_DIRECTOR, Page.Photos, GroupMode.EventDirector),
    EventActors(R.string.nav_event_actors, Icons.Default.Groups, NavigationConfig.EVENT_ACTORS, Page.Photos, GroupMode.EventActors),
    EventLabel(R.string.nav_event_label, Icons.Default.Description, NavigationConfig.EVENT_LABEL, Page.Photos, GroupMode.EventLabel),
    EventTags(R.string.nav_event_tags, Icons.Default.Description, NavigationConfig.EVENT_TAGS, Page.Photos, GroupMode.EventTags),
    EventDeveloper(R.string.nav_event_developer, Icons.Default.Description, NavigationConfig.EVENT_DEVELOPER, Page.Photos, GroupMode.EventDeveloper),
    EventGenres(R.string.nav_event_genres, Icons.Default.Description, NavigationConfig.EVENT_GENRES, Page.Photos, GroupMode.EventGenres),
    EventGameStatus(R.string.nav_event_gamestatus, Icons.Default.Description, NavigationConfig.EVENT_GAMESTATUS, Page.Photos, GroupMode.EventGameStatus),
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
    EventSource(R.string.group_event_source),
    EventRating(R.string.group_event_rating),
    EventDestination(R.string.group_event_destination),
    EventShowType(R.string.group_event_show_type),
    EventPlatform(R.string.group_event_platform),
    EventTransport(R.string.group_event_transport),
    EventCompanions(R.string.group_event_companions),
    EventCity(R.string.group_event_city),
    EventVenue(R.string.group_event_venue),
    EventArtist(R.string.group_event_artist),
    EventGuests(R.string.group_event_guests),
    EventCreator(R.string.group_event_creator),
    EventDirector(R.string.group_event_director),
    EventActors(R.string.group_event_actors),
    EventLabel(R.string.group_event_label),
    EventTags(R.string.group_event_tags),
    EventDeveloper(R.string.group_event_developer),
    EventGenres(R.string.group_event_genres),
    EventGameStatus(R.string.group_event_gamestatus),
}

internal enum class MediaKind { All, Images, Videos }

internal enum class GroupLayout { Sections, Groups }

/** 这些分组的外部打开应该交给地图：地点、地区、目的地、城市、场馆。 */
internal val GroupMode.usesMapExternal: Boolean
    get() = when (this) {
        GroupMode.Place,
        GroupMode.Region,
        GroupMode.EventDestination,
        GroupMode.EventCity,
        GroupMode.EventVenue,
        -> true
        else -> false
    }

/** 事件字段分组对应的 EventDraft 字段 id。 */
internal val GroupMode.eventFieldId: String?
    get() = when (this) {
        GroupMode.EventSource -> "source"
        GroupMode.EventRating -> "rating"
        GroupMode.EventDestination -> "destination"
        GroupMode.EventShowType -> "show_type"
        GroupMode.EventPlatform -> "platform"
        GroupMode.EventTransport -> "transport"
        GroupMode.EventCompanions -> "companions"
        GroupMode.EventCity -> "city"
        GroupMode.EventVenue -> "venue"
        GroupMode.EventArtist -> "artist"
        GroupMode.EventGuests -> "guests"
        GroupMode.EventCreator -> "creator"
        GroupMode.EventDirector -> "director"
        GroupMode.EventActors -> "actors"
        GroupMode.EventLabel -> "label"
        GroupMode.EventTags -> "tags"
        GroupMode.EventDeveloper -> "developer"
        GroupMode.EventGenres -> "genres"
        GroupMode.EventGameStatus -> "status"
        else -> null
    }

internal const val UNASSIGNED_EVENT = "未分组事件"

internal fun eventNamesOf(photo: ScannedPhoto): List<String> {
    val names = photo.eventNames.filter { it.isNotBlank() }.distinct()
    if (names.isNotEmpty()) return names
    return listOfNotNull(photo.eventName?.takeIf { it.isNotBlank() })
}

internal fun eventGroupKeysOf(photo: ScannedPhoto): List<String> {
    return eventNamesOf(photo).ifEmpty { listOf(UNASSIGNED_EVENT) }
}

/** 多值字段的分隔符：中英文逗号、顿号、分号。 */
private val MULTI_VALUE_SEPARATOR = Regex("[,，、;；]")

internal fun splitMultiValue(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return raw.split(MULTI_VALUE_SEPARATOR)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
}

/**
 * 事件查询缓存。分组/过滤会按照片反复查事件字段，这里预建 id/name 索引，
 * 并且每个事件的 `fieldsJson` 只解析一次，避免 `O(照片 × 事件)` 的 JSON 解析。
 */
internal class EventLookup(events: List<EventEntity>) {
    private val byId: Map<Long, EventEntity> = events.associateBy { it.id }
    private val eventsByNameAll: Map<String, List<EventEntity>> = events.groupBy { it.name }
    // 只在真正读取事件字段时才解析 JSON；只按名称/类型分组时完全不碰 fieldsJson。
    private val draftsById: Map<Long, EventDraft> by lazy {
        byId.values.associate { it.id to EventDraft.fromEntity(it) }
    }

    /**
     * 分组 key。事件名唯一时继续用事件名，保持旧界面和存档兼容；
     * 同名事件用「名称 · 城市/目的地/场馆 · 日期」区分，仍冲突再加事件 id。
     */
    val eventsByKey: Map<String, EventEntity>
    private val keyById: Map<Long, String>

    init {
        val duplicateNames = eventsByNameAll.filterValues { it.size > 1 }.keys
        val keys = LinkedHashMap<String, EventEntity>(events.size)
        val ids = HashMap<Long, String>(events.size)
        events.sortedBy { it.desktopId ?: it.id }.forEach { event ->
            val base = if (event.name in duplicateNames) {
                disambiguatedEventKey(event)
            } else {
                event.name.ifBlank { "#${event.desktopId ?: event.id}" }
            }
            var key = base
            if (keys.containsKey(key)) {
                key = "$base · #${event.desktopId ?: event.id}"
            }
            while (keys.containsKey(key)) key += "·"
            keys[key] = event
            ids[event.id] = key
        }
        eventsByKey = keys
        keyById = ids
    }

    val isEmpty: Boolean get() = byId.isEmpty()

    fun entitiesFor(photo: ScannedPhoto): List<EventEntity> =
        entitiesFor(photo.eventIds, photo.eventName)

    fun entitiesFor(eventIds: Set<Long>, eventName: String?): List<EventEntity> {
        if (eventIds.isNotEmpty()) {
            return eventIds.mapNotNull { byId[it] }.distinctBy { it.id }
        }
        // 没有 id 绑定、只有名称时，同名事件都算匹配；后续再靠 key 分流。
        val name = eventName?.takeIf { it.isNotBlank() } ?: return emptyList()
        return eventsByNameAll[name].orEmpty()
    }

    /** 这张照片在事件分组里的 key 列表。 */
    fun groupKeysFor(photo: ScannedPhoto, kind: EventKind?): List<String> {
        val keys = entitiesFor(photo)
            .filter { kind == null || EventKind.fromId(it.kind) == kind }
            .mapNotNull { keyById[it.id] }
            .distinct()
        return if (kind == null) keys.ifEmpty { listOf(UNASSIGNED_EVENT) } else keys
    }

    /** 打开某个事件分组时，按照片实际绑定的事件 id / 名称匹配。 */
    fun matchesGroupKey(photo: ScannedPhoto, key: String): Boolean {
        if (key == UNASSIGNED_EVENT) return eventNamesOf(photo).isEmpty()
        val entities = entitiesFor(photo)
        if (entities.any { keyById[it.id] == key }) return true
        // 兼容旧存档：旧版本把事件名直接当 key。
        return key !in eventsByKey && entities.any { it.name == key }
    }

    private fun disambiguatedEventKey(event: EventEntity): String {
        val draft = EventDraft.fromEntity(event)
        val place = draft.field("city")
            .ifBlank { draft.field("destination") }
            .ifBlank { draft.field("venue") }
            .trim()
        val date = event.startedOn?.trim().orEmpty()
        val extras = listOf(place, date).filter { it.isNotBlank() }
        if (extras.isEmpty()) {
            return "${event.name} · #${event.desktopId ?: event.id}"
        }
        return listOf(event.name, *extras.toTypedArray()).joinToString(" · ")
    }

    fun fieldValues(events: List<EventEntity>, field: String): List<String> {
        val multiple = field in multiValueFieldIds
        return events.flatMap { event ->
            val raw = draftsById[event.id]?.field(field).orEmpty()
            if (multiple) splitMultiValue(raw) else listOf(raw.trim()).filter { it.isNotEmpty() }
        }.distinct()
    }
}

internal fun photoEventEntities(
    photo: ScannedPhoto,
    events: List<EventEntity>,
): List<EventEntity> = EventLookup(events).entitiesFor(photo)

internal fun photoEventEntities(
    photo: ScannedPhoto,
    lookup: EventLookup,
): List<EventEntity> = lookup.entitiesFor(photo)

internal fun photoHasEventOfKind(
    photo: ScannedPhoto,
    kind: EventKind,
    events: List<EventEntity>,
): Boolean = photoHasEventOfKind(photo, kind, EventLookup(events))

internal fun photoHasEventOfKind(
    photo: ScannedPhoto,
    kind: EventKind,
    lookup: EventLookup,
): Boolean {
    return lookup.entitiesFor(photo).any { EventKind.fromId(it.kind) == kind }
}

internal fun eventGroupKeysOf(
    photo: ScannedPhoto,
    kind: EventKind?,
    events: List<EventEntity>,
): List<String> = eventGroupKeysOf(photo, kind, EventLookup(events))

internal fun eventGroupKeysOf(
    photo: ScannedPhoto,
    kind: EventKind?,
    lookup: EventLookup,
): List<String> = lookup.groupKeysFor(photo, kind)

internal fun photoHasEvent(photo: ScannedPhoto): Boolean {
    return photo.eventIds.isNotEmpty() || !photo.eventName.isNullOrBlank()
}

internal fun eventFieldKeysOf(
    photo: ScannedPhoto,
    field: String,
    events: List<EventEntity>,
): List<String> = eventFieldKeysOf(photo, field, EventLookup(events))

internal fun eventFieldKeysOf(
    photo: ScannedPhoto,
    field: String,
    lookup: EventLookup,
): List<String> {
    val values = lookup.fieldValues(lookup.entitiesFor(photo), field)
    return values.ifEmpty { listOf(UNASSIGNED_EVENT) }
}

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

        GroupMode.Event -> photo.eventName?.takeIf { it.isNotBlank() } ?: UNASSIGNED_EVENT
        GroupMode.EventSource,
        GroupMode.EventRating,
        GroupMode.EventDestination,
        GroupMode.EventShowType,
        GroupMode.EventPlatform,
        GroupMode.EventTransport,
        GroupMode.EventCompanions,
        GroupMode.EventCity,
        GroupMode.EventVenue,
        GroupMode.EventArtist,
        GroupMode.EventGuests,
        GroupMode.EventCreator,
        GroupMode.EventDirector,
        GroupMode.EventActors,
        GroupMode.EventLabel,
        GroupMode.EventTags,
        GroupMode.EventDeveloper,
        GroupMode.EventGenres,
        GroupMode.EventGameStatus,
        -> photo.eventName?.takeIf { it.isNotBlank() } ?: UNASSIGNED_EVENT
    }
}

internal fun photoMatchesGroup(
    photo: ScannedPhoto,
    mode: GroupMode,
    key: String,
    events: List<EventEntity> = emptyList(),
): Boolean = photoMatchesGroup(photo, mode, key, EventLookup(events))

internal fun photoMatchesGroup(
    photo: ScannedPhoto,
    mode: GroupMode,
    key: String,
    lookup: EventLookup,
): Boolean {
    if (mode == GroupMode.None) return true
    if (mode == GroupMode.Date) return dateGroupKeyMatches(photo.localDate(), key)
    if (mode == GroupMode.Event) return lookup.matchesGroupKey(photo, key)
    val field = mode.eventFieldId
    if (field != null && !lookup.isEmpty) {
        return eventFieldKeysOf(photo, field, lookup).contains(key)
    }
    return groupKeyOf(photo, mode) == key
}

internal fun isUnknownGroupKey(mode: GroupMode, key: String): Boolean {
    return when (mode) {
        GroupMode.Camera -> key == "未知相机"
        GroupMode.Lens -> key == "未知镜头"
        GroupMode.Place -> key == "未知地点"
        GroupMode.Region -> key == "未知地区"
        GroupMode.Event,
        GroupMode.EventSource,
        GroupMode.EventRating,
        GroupMode.EventDestination,
        GroupMode.EventShowType,
        GroupMode.EventPlatform,
        GroupMode.EventTransport,
        GroupMode.EventCompanions,
        GroupMode.EventCity,
        GroupMode.EventVenue,
        GroupMode.EventArtist,
        GroupMode.EventGuests,
        GroupMode.EventCreator,
        GroupMode.EventDirector,
        GroupMode.EventActors,
        GroupMode.EventLabel,
        GroupMode.EventTags,
        GroupMode.EventDeveloper,
        GroupMode.EventGenres,
        GroupMode.EventGameStatus,
        -> key == UNASSIGNED_EVENT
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
): List<Pair<String, List<ScannedPhoto>>> =
    sortedGroups(mode, groups, descending, EventLookup(events).eventsByKey)

internal fun sortedGroups(
    mode: GroupMode,
    groups: List<Pair<String, List<ScannedPhoto>>>,
    descending: Boolean,
    eventByTitle: Map<String, EventEntity>,
): List<Pair<String, List<ScannedPhoto>>> {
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

            GroupMode.EventSource,
            GroupMode.EventRating,
            GroupMode.EventDestination,
            GroupMode.EventShowType,
            GroupMode.EventPlatform,
            GroupMode.EventTransport,
            GroupMode.EventCompanions,
            GroupMode.EventCity,
            GroupMode.EventVenue,
            GroupMode.EventArtist,
            GroupMode.EventGuests,
            GroupMode.EventCreator,
            GroupMode.EventDirector,
            GroupMode.EventActors,
            GroupMode.EventLabel,
            GroupMode.EventTags,
            GroupMode.EventDeveloper,
            GroupMode.EventGenres,
            GroupMode.EventGameStatus,
            -> PinyinKey.of(title)

            GroupMode.None -> null
        }
    }

    // 每个分组只算一次 orderKey 和拼音，排序比较器里不再重复转换汉字。
    val decorated = groups.map { group ->
        Triple(groupOrder(group.first), PinyinKey.of(group.first), group)
    }
    val valued = decorated.filter { it.first != null }
    val unvalued = decorated.filter { it.first == null }.sortedBy { it.second }
    val comparator = compareBy<Triple<String?, String, Pair<String, List<ScannedPhoto>>>> {
        it.first.orEmpty()
    }.thenBy { it.second }
    val ordered = valued.sortedWith(if (descending) comparator.reversed() else comparator)
    return ordered.map { it.third } + unvalued.map { it.third }
}

/**
 * 装饰-排序-还原：拼音键与文本小写键只在装饰阶段算一次。
 * PinyinKey.of 逐字符分配字符串，放到比较器里会被调用 O(n log n) 次。
 */
private data class NameKey(val pinyin: String, val relPath: String)
private data class Decorated(val photo: ScannedPhoto, val name: NameKey, val value: Any?)

private val nameComparator: Comparator<Decorated> =
    compareBy<Decorated> { it.name.pinyin }.thenBy { it.name.relPath }

internal fun sortPhotos(
    photos: List<ScannedPhoto>,
    mode: PhotoSort,
    descending: Boolean,
): List<ScannedPhoto> {
    val decorated = photos.map { photo ->
        Decorated(
            photo = photo,
            name = NameKey(photo.namePinyin ?: PinyinKey.of(photo.name), photo.relPath),
            value = when (mode) {
                PhotoSort.Date -> photo.displayTime
                PhotoSort.Size -> photo.size
                PhotoSort.Camera -> photo.camera?.lowercase()?.takeIf { it.isNotBlank() }
                PhotoSort.Lens -> photo.lens?.lowercase()?.takeIf { it.isNotBlank() }
                PhotoSort.Format -> photo.name.substringAfterLast('.', "")
                    .ifBlank { null }?.lowercase()
                PhotoSort.Place -> photo.city?.lowercase()?.takeIf { it.isNotBlank() }
                PhotoSort.Added -> photo.lastModified
                PhotoSort.Name -> null
            },
        )
    }

    fun ordered(valueOf: (Decorated) -> Comparable<*>): List<Decorated> {
        val comparator = compareBy<Decorated> { valueOf(it) }.then(nameComparator)
        return decorated.sortedWith(if (descending) comparator.reversed() else comparator)
    }

    fun textSort(): List<Decorated> {
        val unknown = decorated.filter { it.value == null }.sortedWith(nameComparator)
        val known = decorated.filterNot { it.value == null }
        val comparator = compareBy<Decorated> { it.value as String }.then(nameComparator)
        return known.sortedWith(if (descending) comparator.reversed() else comparator) + unknown
    }

    val ordered = when (mode) {
        PhotoSort.Name -> decorated.sortedWith(
            if (descending) nameComparator.reversed() else nameComparator,
        )
        PhotoSort.Date -> ordered { it.value as Long }
        PhotoSort.Size -> ordered { it.value as Long }
        PhotoSort.Added -> ordered { it.value as Long }
        PhotoSort.Camera, PhotoSort.Lens, PhotoSort.Format, PhotoSort.Place -> textSort()
    }
    return ordered.map { it.photo }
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
