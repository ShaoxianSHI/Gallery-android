package io.github.shaoxianshi.gallery.core.data.saf

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import io.github.shaoxianshi.gallery.core.data.events.EventDraft
import io.github.shaoxianshi.gallery.core.data.events.EventKind
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.index.PhotoDao
import io.github.shaoxianshi.gallery.core.data.index.PhotoEventEntity
import io.github.shaoxianshi.gallery.core.data.index.sqlChunks
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.cancellation.CancellationException
import org.json.JSONObject
import java.text.Normalizer

/**
 * 直接读写桌面库的 `.gallery/events.db`（v5 结构）。
 *
 * 桌面端是主要写者，手机也会按用户操作写同一份文件。为了不把半截数据库写回库：
 * - 先复制到 cache，修改副本；
 * - 写回前重新读一次远端，内容变了就放弃；
 * - 远端存在 WAL/SHM 时暂不写；
 * - 写完再用同一份快照刷新 Room。
 *
 * 事件字段按列名读取，未知列忽略。
 */
object DesktopEventSync {
    data class Status(
        val events: Int = 0,
        val bindings: Int = 0,
        val unmatched: Int = 0,
        val error: String? = null,
    ) {
        val ok: Boolean get() = error == null
    }

    private data class DesktopEvent(
        val desktopId: Long,
        val kind: String,
        val title: String,
        val startedOn: String?,
        val endedOn: String?,
        val note: String?,
        val coverPath: String?,
        val fieldsJson: String,
    )

    private data class DesktopData(
        val events: List<DesktopEvent>,
        val bindings: List<Pair<String, Long>>,
    )

    private data class KindColumns(
        val table: String,
        val fields: Map<String, String>,
    )

    private val mutex = Mutex()

    private val KIND_COLUMNS = mapOf(
        "trip" to KindColumns(
            "event_trip",
            mapOf(
                "destination" to "destinations",
                "companions" to "companions",
                "transport" to "transport",
                "lodging" to "lodging",
                "cost" to "cost",
                "rating" to "rating",
            ),
        ),
        "show" to KindColumns(
            "event_show",
            mapOf(
                "artist" to "artist",
                "guests" to "guests",
                "program" to "program",
                "show_type" to "show_type",
                "start_time" to "start_time",
                "city" to "city",
                "venue" to "venue",
                "ticket_price" to "ticket_price",
                "paid" to "paid",
                "seat" to "seat",
                "channel" to "channel",
                "rating" to "rating",
                "thoughts" to "thoughts",
            ),
        ),
        "movie" to KindColumns(
            "event_movie",
            mapOf(
                "source" to "source",
                "code" to "code",
                "duration" to "duration",
                "creator" to "creator",
                "label" to "label",
                "series" to "series",
                "director" to "director",
                "actors" to "actors",
                "tags" to "tags",
                "rating" to "rating",
            ),
        ),
        "game" to KindColumns(
            "event_game",
            mapOf(
                "game" to "game",
                "platform" to "platform",
                "status" to "status",
                "playtime" to "playtime",
                "genres" to "genres",
                "developer" to "developer",
                "price" to "price",
                "rating" to "rating",
            ),
        ),
    )

    suspend fun import(context: Context, treeUri: Uri, dao: PhotoDao): Status {
        return mutex.withLock { importLocked(context, treeUri, dao) }
    }

    private suspend fun importLocked(context: Context, treeUri: Uri, dao: PhotoDao): Status {
        return runCatching {
            val snapshot = DesktopDbSnapshot.read(context, treeUri, "events.db")
                ?: return Status(error = "找不到 .gallery/events.db").also {
                    android.util.Log.w("Gallery", "desktop events: ${it.error}")
                }
            val status = importSnapshot(context, snapshot, dao)
            android.util.Log.d(
                "Gallery",
                "desktop events: events=${status.events} bindings=${status.bindings} " +
                    "unmatched=${status.unmatched} error=${status.error}",
            )
            status
        }.getOrElse { error ->
            if (error is CancellationException) throw error
            android.util.Log.w("Gallery", "desktop events import failed", error)
            Status(error = error.message ?: error::class.java.simpleName)
        }
    }

    suspend fun create(
        context: Context,
        treeUri: Uri,
        dao: PhotoDao,
        draft: EventDraft,
        targets: List<String>,
    ): Status {
        return mutate(context, treeUri, dao) { db ->
            insertEvent(db, draft, targets)
        }
    }

    suspend fun update(
        context: Context,
        treeUri: Uri,
        dao: PhotoDao,
        event: EventEntity,
        draft: EventDraft,
    ): Status {
        val desktopId = event.desktopId
        if (desktopId == null) {
            val status = mutate(context, treeUri, dao) { db ->
                insertEvent(db, draft, targets = emptyList())
            }
            if (status.ok) dao.deleteEventById(event.id)
            return status
        }
        return mutate(context, treeUri, dao) { db ->
            updateEvent(db, desktopId, event.kind, draft)
        }
    }

    suspend fun delete(
        context: Context,
        treeUri: Uri,
        dao: PhotoDao,
        event: EventEntity,
    ): Status {
        val desktopId = event.desktopId
        if (desktopId == null) {
            dao.deleteEventById(event.id)
            return Status()
        }
        return mutate(context, treeUri, dao) { db ->
            deleteEvent(db, desktopId, event.kind)
        }
    }

    suspend fun assign(
        context: Context,
        treeUri: Uri,
        dao: PhotoDao,
        event: EventEntity,
        targets: List<String>,
    ): Status {
        val desktopId = event.desktopId
        if (desktopId == null) {
            val status = mutate(context, treeUri, dao) { db ->
                insertEvent(db, draftOf(event), targets)
            }
            if (status.ok) dao.deleteEventById(event.id)
            return status
        }
        return mutate(context, treeUri, dao) { db ->
            assignBindings(db, desktopId, targets)
        }
    }

    /** 一次快照写入多个事件的绑定，避免每个事件都复制/写回一次 events.db。 */
    suspend fun assignMany(
        context: Context,
        treeUri: Uri,
        dao: PhotoDao,
        events: List<EventEntity>,
        targets: List<String>,
    ): Status {
        if (events.isEmpty() || targets.isEmpty()) return Status()
        val localOnly = events.filter { it.desktopId == null }
        val status = mutate(context, treeUri, dao) { db ->
            localOnly.forEach { event ->
                insertEvent(db, draftOf(event), targets)
            }
            events.filter { it.desktopId != null }.forEach { event ->
                assignBindings(db, event.desktopId!!, targets)
            }
        }
        if (status.ok) localOnly.forEach { dao.deleteEventById(it.id) }
        return status
    }

    suspend fun leave(
        context: Context,
        treeUri: Uri,
        dao: PhotoDao,
        event: EventEntity,
        targets: List<String>,
    ): Status {
        val desktopId = event.desktopId
            ?: return Status(error = "事件尚未同步到桌面库")
        return mutate(context, treeUri, dao) { db ->
            removeBindings(db, desktopId, targets)
        }
    }

    /** 一次快照把多个事件的绑定移除，避免逐事件写回。 */
    suspend fun leaveMany(
        context: Context,
        treeUri: Uri,
        dao: PhotoDao,
        events: List<EventEntity>,
        targets: List<String>,
    ): Status {
        if (events.isEmpty() || targets.isEmpty()) return Status()
        val remote = events.filter { it.desktopId != null }
        if (remote.isEmpty()) return Status(error = "事件尚未同步到桌面库")
        return mutate(context, treeUri, dao) { db ->
            remote.forEach { event -> removeBindings(db, event.desktopId!!, targets) }
        }
    }

    suspend fun clearCover(
        context: Context,
        treeUri: Uri,
        dao: PhotoDao,
        event: EventEntity,
    ): Status {
        val desktopId = event.desktopId
            ?: return Status(error = "事件尚未同步到桌面库")
        return mutate(context, treeUri, dao) { db ->
            setCoverPath(db, desktopId, null)
        }
    }

    suspend fun setCover(
        context: Context,
        treeUri: Uri,
        dao: PhotoDao,
        event: EventEntity,
        relPath: String?,
    ): Status {
        val desktopId = event.desktopId
        if (desktopId == null) {
            val status = mutate(context, treeUri, dao) { db ->
                val id = insertEvent(db, draftOf(event), targets = emptyList())
                setCoverPath(db, id, relPath)
            }
            if (status.ok) dao.deleteEventById(event.id)
            return status
        }
        return mutate(context, treeUri, dao) { db ->
            setCoverPath(db, desktopId, relPath)
        }
    }

    /** 一次快照给多个事件设置封面。 */
    suspend fun setCoverMany(
        context: Context,
        treeUri: Uri,
        dao: PhotoDao,
        events: List<EventEntity>,
        relPath: String?,
    ): Status {
        if (events.isEmpty()) return Status()
        val localOnly = events.filter { it.desktopId == null }
        val status = mutate(context, treeUri, dao) { db ->
            localOnly.forEach { event ->
                val id = insertEvent(db, draftOf(event), targets = emptyList())
                setCoverPath(db, id, relPath)
            }
            events.filter { it.desktopId != null }.forEach { event ->
                setCoverPath(db, event.desktopId!!, relPath)
            }
        }
        if (status.ok) localOnly.forEach { dao.deleteEventById(it.id) }
        return status
    }

    /** 重命名 / 移动照片后，把 events.db 里的绑定路径一起迁移。 */
    suspend fun relocatePaths(
        context: Context,
        treeUri: Uri,
        dao: PhotoDao,
        mapping: Map<String, String>,
    ): Status {
        if (mapping.isEmpty()) return Status()
        val normalized = mapping.mapKeys { normalizeRelPath(it.key) }
            .mapValues { normalizeRelPath(it.value) }
        return mutate(context, treeUri, dao) { db ->
            normalized.forEach { (oldPath, newPath) ->
                if (oldPath != newPath) {
                    // 新路径可能已经存在同一事件的绑定（复制后再重命名）。
                    // 先 OR IGNORE 迁移，再清掉没能迁移的旧行，避免主键冲突。
                    db.execSQL(
                        "UPDATE OR IGNORE photo_events SET path = ? WHERE path = ?",
                        arrayOf(newPath, oldPath),
                    )
                    db.delete("photo_events", "path = ?", arrayOf(oldPath))
                }
            }
        }
    }

    private suspend fun mutate(
        context: Context,
        treeUri: Uri,
        dao: PhotoDao,
        block: (SQLiteDatabase) -> Unit,
    ): Status {
        return mutex.withLock {
            runCatching {
            val snapshot = DesktopDbSnapshot.read(context, treeUri, "events.db")
                ?: return Status(error = "找不到 .gallery/events.db")
            if (snapshot.wal != null || snapshot.shm != null) {
                return Status(error = "桌面事件库有未合并的 WAL，稍后再试")
            }
            val cache = DesktopDbSnapshot.materialize(
                context,
                "desktop-events",
                "events.db",
                snapshot,
            )
            try {
                val db = SQLiteDatabase.openDatabase(
                    cache.main.path,
                    null,
                    SQLiteDatabase.OPEN_READWRITE,
                )
                try {
                    db.beginTransaction()
                    try {
                        block(db)
                        db.setTransactionSuccessful()
                    } finally {
                        db.endTransaction()
                    }
                    db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() }
                } finally {
                    db.close()
                }
                val modified = cache.main.readBytes()
                if (!writeBack(context, treeUri, snapshot.main, modified)) {
                    return Status(error = "桌面 events.db 已变化，稍后再试")
                }
            } finally {
                DesktopDbSnapshot.cleanup(cache)
            }
                importLocked(context, treeUri, dao)
            }.getOrElse { error ->
                if (error is CancellationException) throw error
                Status(error = error.message ?: error::class.java.simpleName)
            }
        }
    }

    private fun insertEvent(db: SQLiteDatabase, draft: EventDraft, targets: List<String>): Long {
        val now = System.currentTimeMillis() / 1000L
        val common = ContentValues().apply {
            put("kind", draft.kind.id)
            put("title", draft.title.trim())
            put("started_on", draft.startedOn.ifBlank { null })
            put("ended_on", draft.endedOn.ifBlank { null })
            put("note", draft.note.ifBlank { null })
            put("created_at", now)
            put("modified_at", now)
        }
        val id = db.insertOrThrow("events", null, common)
        writeKindRow(db, id, draft)
        insertBindings(db, id, targets)
        return id
    }

    private fun updateEvent(
        db: SQLiteDatabase,
        desktopId: Long,
        oldKind: String,
        draft: EventDraft,
    ) {
        val common = ContentValues().apply {
            put("kind", draft.kind.id)
            put("title", draft.title.trim())
            put("started_on", draft.startedOn.ifBlank { null })
            put("ended_on", draft.endedOn.ifBlank { null })
            put("note", draft.note.ifBlank { null })
            put("modified_at", System.currentTimeMillis() / 1000L)
        }
        db.update("events", common, "id = ?", arrayOf(desktopId.toString()))
        if (oldKind != draft.kind.id) {
            KIND_COLUMNS[oldKind]?.let { db.delete(it.table, "event_id = ?", arrayOf(desktopId.toString())) }
        }
        writeKindRow(db, desktopId, draft)
    }

    private fun deleteEvent(db: SQLiteDatabase, desktopId: Long, kind: String) {
        db.delete("photo_events", "event_id = ?", arrayOf(desktopId.toString()))
        KIND_COLUMNS[kind]?.let { db.delete(it.table, "event_id = ?", arrayOf(desktopId.toString())) }
        db.delete("events", "id = ?", arrayOf(desktopId.toString()))
    }

    private fun assignBindings(db: SQLiteDatabase, desktopId: Long, targets: List<String>) {
        if (targets.isEmpty()) return
        insertBindings(db, desktopId, targets)
    }

    private fun removeBindings(db: SQLiteDatabase, desktopId: Long, targets: List<String>) {
        if (targets.isEmpty()) return
        targets.sqlChunks().forEach { chunk ->
            val placeholders = chunk.joinToString(",") { "?" }
            db.delete(
                "photo_events",
                "event_id = ? AND path IN ($placeholders)",
                arrayOf(desktopId.toString(), *chunk.toTypedArray()),
            )
        }
    }

    private fun insertBindings(db: SQLiteDatabase, desktopId: Long, targets: List<String>) {
        targets.distinct().forEach { path ->
            val values = ContentValues().apply {
                put("path", path)
                put("event_id", desktopId)
            }
            db.insertWithOnConflict(
                "photo_events",
                null,
                values,
                SQLiteDatabase.CONFLICT_IGNORE,
            )
        }
    }

    private fun writeKindRow(db: SQLiteDatabase, desktopId: Long, draft: EventDraft) {
        val kind = KIND_COLUMNS[draft.kind.id] ?: return
        db.delete(kind.table, "event_id = ?", arrayOf(desktopId.toString()))
        val values = ContentValues().apply { put("event_id", desktopId) }
        kind.fields.forEach { (fieldId, column) ->
            val value = draft.field(fieldId).trim()
            if (value.isNotEmpty()) values.put(column, value)
        }
        db.insertOrThrow(kind.table, null, values)
    }

    private fun setCoverPath(db: SQLiteDatabase, desktopId: Long, relPath: String?) {
        val values = ContentValues().apply { put("cover_path", relPath) }
        db.update("events", values, "id = ?", arrayOf(desktopId.toString()))
    }

    private suspend fun importSnapshot(
        context: Context,
        snapshot: DesktopDbSnapshot.Snapshot,
        dao: PhotoDao,
    ): Status {
        val cache = DesktopDbSnapshot.materialize(
            context,
            "desktop-events",
            "events.db",
            snapshot,
        )
        return try {
            val db = SQLiteDatabase.openDatabase(
                cache.main.path,
                null,
                SQLiteDatabase.OPEN_READONLY,
            )
            val data = try {
                readData(db)
            } finally {
                db.close()
            }
            applyToRoom(dao, data)
        } finally {
            DesktopDbSnapshot.cleanup(cache)
        }
    }

    private fun readData(db: SQLiteDatabase): DesktopData {
        val events = mutableListOf<DesktopEvent>()
        db.rawQuery(
            "SELECT id, kind, title, started_on, ended_on, note, cover_path FROM events ORDER BY id",
            null,
        ).use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow("id")
            val kindIndex = cursor.getColumnIndexOrThrow("kind")
            val titleIndex = cursor.getColumnIndexOrThrow("title")
            val startedIndex = cursor.getColumnIndexOrThrow("started_on")
            val endedIndex = cursor.getColumnIndexOrThrow("ended_on")
            val noteIndex = cursor.getColumnIndexOrThrow("note")
            val coverIndex = cursor.getColumnIndexOrThrow("cover_path")
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIndex)
                val kind = cursor.getString(kindIndex) ?: continue
                val fields = readKindFields(db, kind, id)
                events += DesktopEvent(
                    desktopId = id,
                    kind = kind,
                    title = cursor.getString(titleIndex).orEmpty(),
                    startedOn = cursor.getString(startedIndex),
                    endedOn = cursor.getString(endedIndex),
                    note = cursor.getString(noteIndex),
                    coverPath = cursor.getString(coverIndex),
                    fieldsJson = fields.toString(),
                )
            }
        }
        val bindings = mutableListOf<Pair<String, Long>>()
        db.rawQuery("SELECT path, event_id FROM photo_events", null).use { cursor ->
            val pathIndex = cursor.getColumnIndexOrThrow("path")
            val eventIndex = cursor.getColumnIndexOrThrow("event_id")
            while (cursor.moveToNext()) {
                bindings += cursor.getString(pathIndex) to cursor.getLong(eventIndex)
            }
        }
        return DesktopData(events, bindings)
    }

    private fun readKindFields(db: SQLiteDatabase, kind: String, desktopId: Long): JSONObject {
        val json = JSONObject()
        val columns = KIND_COLUMNS[kind] ?: return json
        db.rawQuery(
            "SELECT * FROM ${columns.table} WHERE event_id = ? LIMIT 1",
            arrayOf(desktopId.toString()),
        ).use { cursor ->
            if (!cursor.moveToFirst()) return json
            columns.fields.forEach { (fieldId, column) ->
                val index = cursor.getColumnIndex(column)
                if (index < 0 || cursor.isNull(index)) return@forEach
                val value = when (cursor.getType(index)) {
                    android.database.Cursor.FIELD_TYPE_FLOAT -> {
                        val number = cursor.getDouble(index)
                        if (number == number.toLong().toDouble()) {
                            number.toLong().toString()
                        } else {
                            number.toString()
                        }
                    }
                    else -> cursor.getString(index)
                }
                if (!value.isNullOrBlank()) json.put(fieldId, value)
            }
        }
        return json
    }

    private suspend fun applyToRoom(dao: PhotoDao, data: DesktopData): Status {
        val photos = dao.all()
        val byRelPath = photos.associateBy { normalizeRelPath(it.relPath) }
        val roomIdByDesktop = mutableMapOf<Long, Long>()
        val nameByDesktop = mutableMapOf<Long, String>()

        data.events.forEach { event ->
            val existing = dao.eventByDesktopId(event.desktopId)
            val coverRelPath = event.coverPath?.let(::normalizeRelPath)
            val entity = EventEntity(
                id = existing?.id ?: 0,
                name = event.title,
                coverUri = coverRelPath?.let { byRelPath[it]?.uri?.toString() },
                kind = event.kind,
                startedOn = event.startedOn,
                endedOn = event.endedOn,
                note = event.note,
                fieldsJson = event.fieldsJson,
                desktopId = event.desktopId,
            )
            val roomId = dao.upsertEvent(entity)
            roomIdByDesktop[event.desktopId] = roomId
            nameByDesktop[event.desktopId] = event.title
        }

        if (roomIdByDesktop.isEmpty()) {
            dao.deleteAllDesktopEvents()
        } else {
            dao.desktopEvents()
                .filter { it.desktopId !in roomIdByDesktop }
                .forEach { stale -> dao.deleteEventById(stale.id) }
        }
        dao.clearPhotoEvents()

        var unmatched = 0
        val rows = ArrayList<PhotoEventEntity>()
        data.bindings.forEach { (rawPath, desktopId) ->
            val path = normalizeRelPath(rawPath)
            val roomId = roomIdByDesktop[desktopId]
            if (roomId != null && path in byRelPath) {
                rows += PhotoEventEntity(path, roomId)
            } else {
                unmatched += 1
            }
        }
        if (rows.isNotEmpty()) {
            dao.upsertPhotoEvents(rows)
        }

        val primaryByPath = rows.groupBy { it.relPath }.mapValues { (_, items) ->
            items.minByOrNull { it.eventId }!!
        }
        val nameByRoomId = roomIdByDesktop.mapValues { (desktopId, _) ->
            nameByDesktop[desktopId].orEmpty()
        }
        photos.forEach { photo ->
            val primary = primaryByPath[normalizeRelPath(photo.relPath)]
            val eventName = primary?.let { nameByRoomId[it.eventId] }
            if (photo.eventId != primary?.eventId || photo.eventName != eventName) {
                dao.setPhotoEvent(photo.uri, primary?.eventId, eventName)
            }
        }

        return Status(
            events = data.events.size,
            bindings = rows.size,
            unmatched = unmatched,
        )
    }


    private fun writeBack(
        context: Context,
        treeUri: Uri,
        original: ByteArray,
        modified: ByteArray,
    ): Boolean {
        val resolver = context.contentResolver
        val rootId = android.provider.DocumentsContract.getTreeDocumentId(treeUri)
        val gallery = DesktopDbSnapshot.findChild(
            resolver,
            treeUri,
            rootId,
            ".gallery",
            directory = true,
        ) ?: return false
        if (DesktopDbSnapshot.findChild(
                resolver,
                treeUri,
                gallery,
                "events.db-wal",
                directory = false,
            ) != null ||
            DesktopDbSnapshot.findChild(
                resolver,
                treeUri,
                gallery,
                "events.db-shm",
                directory = false,
            ) != null
        ) {
            return false
        }
        val mainId = DesktopDbSnapshot.findChild(
            resolver,
            treeUri,
            gallery,
            "events.db",
            directory = false,
        ) ?: return false
        val mainUri = DesktopDbSnapshot.documentUri(treeUri, mainId)
        val current = DesktopDbSnapshot.readBytes(resolver, mainUri) ?: return false
        if (!current.contentEquals(original)) return false
        return runCatching {
            resolver.openOutputStream(mainUri, "rwt")?.use { it.write(modified) } ?: false
            val check = DesktopDbSnapshot.readBytes(resolver, mainUri)
            if (check?.contentEquals(modified) == true) {
                true
            } else {
                resolver.openOutputStream(mainUri, "rwt")?.use { it.write(original) }
                false
            }
        }.getOrDefault(false)
    }

    internal fun normalizeRelPath(path: String): String {
        return java.text.Normalizer.normalize(
            path.replace('\\', '/').trimStart('/'),
            java.text.Normalizer.Form.NFC,
        )
    }

    private fun draftOf(event: EventEntity): EventDraft {
        return EventDraft(
            kind = EventKind.fromId(event.kind),
            title = event.name,
            startedOn = event.startedOn.orEmpty(),
            endedOn = event.endedOn.orEmpty(),
            note = event.note.orEmpty(),
            fields = eventDraftFields(event),
        )
    }

    private fun eventDraftFields(event: EventEntity): Map<String, String> {
        return runCatching {
            val json = JSONObject(event.fieldsJson)
            buildMap {
                json.keys().forEach { key -> put(key, json.optString(key, "")) }
            }
        }.getOrDefault(emptyMap())
    }

}
