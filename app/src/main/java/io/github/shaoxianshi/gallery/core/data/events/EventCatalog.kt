package io.github.shaoxianshi.gallery.core.data.events

import androidx.annotation.StringRes
import io.github.shaoxianshi.gallery.R
import io.github.shaoxianshi.gallery.core.collation.PinyinKey
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.saf.localDate
import org.json.JSONObject

/** 事件类型：与桌面端一致，旅行 / 演出 / 影片 / 游戏。 */
enum class EventKind(@param:StringRes val label: Int) {
    Trip(R.string.event_kind_trip),
    Show(R.string.event_kind_show),
    Movie(R.string.event_kind_movie),
    Game(R.string.event_kind_game),
    ;

    val id: String get() = name.lowercase()

    companion object {
        fun fromId(id: String?): EventKind =
            entries.firstOrNull { it.id == id } ?: Trip
    }
}

enum class EventFieldType { Text, Day, Integer, Decimal, Choice }

data class EventChoice(
    val value: String,
    @param:StringRes val label: Int? = null,
)

data class EventField(
    val id: String,
    @param:StringRes val label: Int,
    val type: EventFieldType = EventFieldType.Text,
    val multiple: Boolean = false,
    val place: Boolean = false,
    val choices: List<EventChoice> = emptyList(),
)

private val ratingChoices = (1..5).map { EventChoice(it.toString()) }

private val sourceChoices = listOf(
    "爱奇艺", "腾讯视频", "优酷", "芒果TV", "Bilibili", "YouTube", "抖音", "TikTok",
    "JavDB", "Pornhub",
).map { EventChoice(it) }

private val gameStatusChoices = listOf(
    EventChoice("playing", R.string.event_status_playing),
    EventChoice("completed", R.string.event_status_completed),
    EventChoice("paused", R.string.event_status_paused),
    EventChoice("dropped", R.string.event_status_dropped),
)

/** 多个值用逗号分隔的字段 id，供分组/搜索时拆分。 */
val multiValueFieldIds: Set<String> by lazy {
    EventKind.entries
        .flatMap { fieldsFor(it) }
        .filter { it.multiple }
        .mapTo(HashSet()) { it.id }
}

fun fieldsFor(kind: EventKind): List<EventField> = when (kind) {
    EventKind.Trip -> listOf(
        EventField(
            "destination",
            R.string.event_field_destination,
            multiple = true,
            place = true,
        ),
        EventField("companions", R.string.event_field_companions, multiple = true),
        EventField("transport", R.string.event_field_transport),
        EventField("lodging", R.string.event_field_lodging),
        EventField("cost", R.string.event_field_cost, EventFieldType.Decimal),
        EventField("rating", R.string.event_field_rating, EventFieldType.Choice, choices = ratingChoices),
    )

    EventKind.Show -> listOf(
        EventField("program", R.string.event_field_program),
        EventField("artist", R.string.event_field_artist, multiple = true),
        EventField("guests", R.string.event_field_guests, multiple = true),
        EventField("show_type", R.string.event_field_show_type),
        EventField("city", R.string.event_field_city, place = true),
        EventField("venue", R.string.event_field_venue),
        EventField("start_time", R.string.event_field_start_time),
        EventField("ticket_price", R.string.event_field_ticket_price, EventFieldType.Decimal),
        EventField("paid", R.string.event_field_paid, EventFieldType.Decimal),
        EventField("seat", R.string.event_field_seat),
        EventField("channel", R.string.event_field_channel),
        EventField("rating", R.string.event_field_rating, EventFieldType.Choice, choices = ratingChoices),
        EventField("thoughts", R.string.event_field_thoughts),
    )

    EventKind.Movie -> listOf(
        EventField("source", R.string.event_field_source, EventFieldType.Choice, choices = sourceChoices),
        EventField("code", R.string.event_field_code),
        EventField("duration", R.string.event_field_duration, EventFieldType.Integer),
        EventField("creator", R.string.event_field_creator),
        EventField("label", R.string.event_field_label),
        EventField("series", R.string.event_field_series),
        EventField("director", R.string.event_field_director),
        EventField("actors", R.string.event_field_actors, multiple = true),
        EventField("tags", R.string.event_field_tags, multiple = true),
        EventField("rating", R.string.event_field_rating, EventFieldType.Choice, choices = ratingChoices),
    )

    EventKind.Game -> listOf(
        EventField("game", R.string.event_field_game),
        EventField("platform", R.string.event_field_platform, multiple = true),
        EventField(
            "status",
            R.string.event_field_status,
            EventFieldType.Choice,
            choices = gameStatusChoices,
        ),
        EventField("playtime", R.string.event_field_playtime, EventFieldType.Decimal),
        EventField("genres", R.string.event_field_genres, multiple = true),
        EventField("developer", R.string.event_field_developer),
        EventField("price", R.string.event_field_price, EventFieldType.Decimal),
        EventField("rating", R.string.event_field_rating, EventFieldType.Choice, choices = ratingChoices),
    )
}

/** 面板交出来的一份事件草稿；公共列与类型独有字段分开放。 */
data class EventDraft(
    val kind: EventKind = EventKind.Trip,
    val title: String = "",
    val startedOn: String = "",
    val endedOn: String = "",
    val note: String = "",
    val fields: Map<String, String> = emptyMap(),
) {
    fun field(id: String): String = fields[id].orEmpty()

    fun withField(id: String, value: String): EventDraft =
        copy(fields = fields + (id to value))

    fun placeValue(): String =
        fieldsFor(kind).firstOrNull { it.place }?.let { field(it.id) }.orEmpty()

    fun toFieldsJson(): String {
        val json = JSONObject()
        fields.forEach { (key, value) ->
            if (value.isNotBlank()) json.put(key, value)
        }
        return json.toString()
    }

    companion object {
        fun fromEntity(entity: EventEntity): EventDraft {
            val fields = runCatching {
                val json = JSONObject(entity.fieldsJson)
                buildMap {
                    json.keys().forEach { key ->
                        put(key, json.optString(key, ""))
                    }
                }
            }.getOrDefault(emptyMap())
            return EventDraft(
                kind = EventKind.fromId(entity.kind),
                title = entity.name,
                startedOn = entity.startedOn.orEmpty(),
                endedOn = entity.endedOn.orEmpty(),
                note = entity.note.orEmpty(),
                fields = fields,
            )
        }
    }
}

/** 用选中的照片预填：起止日期取最早/最晚一天，地点取所有已定位照片共有的最细一层。 */
fun prefillEventDraft(
    kind: EventKind,
    photos: List<ScannedPhoto>,
    title: String = "",
): EventDraft {
    val days = photos.map { it.localDate() }.sorted()
    val place = commonPlace(photos)
    val placeField = fieldsFor(kind).firstOrNull { it.place }
    val fields = if (place.isNotBlank() && placeField != null) {
        mapOf(placeField.id to place)
    } else {
        emptyMap()
    }
    return EventDraft(
        kind = kind,
        title = title.ifBlank {
            if (kind == EventKind.Trip) place else ""
        },
        startedOn = days.firstOrNull()?.toString().orEmpty(),
        endedOn = days.lastOrNull()?.toString().orEmpty(),
        fields = fields,
    )
}

/**
 * 事件选择列表统一按事件时间从新到旧：优先开始日期，缺失时退回结束日期；
 * 无日期的事件排在最后，同一天先按创建顺序、再按名称拼音兜底。
 */
fun eventsNewestFirst(events: List<EventEntity>): List<EventEntity> {
    fun dateKey(event: EventEntity): String =
        event.startedOn?.trim().orEmpty().ifBlank { event.endedOn?.trim().orEmpty() }
    return events
        .map { it to dateKey(it) }
        .sortedWith(
            compareByDescending<Pair<EventEntity, String>> { it.second.isNotEmpty() }
                .thenByDescending { it.second }
                .thenByDescending { it.first.desktopId ?: it.first.id }
                .thenBy { PinyinKey.of(it.first.name) },
        )
        .map { it.first }
}

private fun commonPlace(photos: List<ScannedPhoto>): String {
    val located = photos.filter {
        !it.city.isNullOrBlank() || !it.region.isNullOrBlank() || !it.country.isNullOrBlank()
    }
    if (located.isEmpty()) return ""
    val levels = listOf<(ScannedPhoto) -> String?>(
        { it.city },
        { it.region },
        { it.country },
    )
    levels.forEach { getter ->
        val values = located.map { getter(it).orEmpty() }
        if (values.all { it.isNotBlank() } && values.distinct().size == 1) {
            return values.first()
        }
    }
    return ""
}
