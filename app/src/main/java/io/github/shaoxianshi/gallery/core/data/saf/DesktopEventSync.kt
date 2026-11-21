package io.github.shaoxianshi.gallery.core.data.saf

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import io.github.shaoxianshi.gallery.core.data.events.EventDraft
import io.github.shaoxianshi.gallery.core.data.events.EventKind
import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.index.PhotoDao
import io.github.shaoxianshi.gallery.core.data.index.PhotoEventEntity
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.io.File
import java.text.Normalizer

/**
 * 直接读写桌面库的 `.gallery/events.db`（v5 结构）。
 *
 * 桌面端是唯一写者，但手机也会写同一份文件。为了不把半截数据库写回库：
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

    private data class Snapshot(
        val main: ByteArray,
        val wal: ByteArray? = null,
        val shm: ByteArray? = null,
    )

    private data class CacheFiles(
        val main: File,
        val wal: File,
        val shm: File,
    )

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
            val snapshot = readSnapshot(context, treeUri)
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
        }.getOrElse {
            android.util.Log.w("Gallery", "desktop events import failed", it)
            Status(error = it.message ?: it::class.java.simpleName)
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
            val draft = EventDraft(
                kind = EventKind.fromId(event.kind),
                title = event.name,
                startedOn = event.startedOn.orEmpty(),
                endedOn = event.endedOn.orEmpty(),
                note = event.note.orEmpty(),
                fields = eventDraftFields(event),
            )
            val status = mutate(context, treeUri, dao) { db ->
                insertEvent(db, draft, targets)
            }
            if (status.ok) dao.deleteEventById(event.id)
            return status
        }
        return mutate(context, treeUri, dao) { db ->
            assignBindings(db, desktopId, targets)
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
            val draft = EventDraft(
                kind = EventKind.fromId(event.kind),
                title = event.name,
                startedOn = event.startedOn.orEmpty(),
                endedOn = event.endedOn.orEmpty(),
                note = event.note.orEmpty(),
                fields = eventDraftFields(event),
            )
            val status = mutate(context, treeUri, dao) { db ->
                val id = insertEvent(db, draft, targets = emptyList())
                setCoverPath(db, id, relPath)
            }
            if (status.ok) dao.deleteEventById(event.id)
            return status
        }
        return mutate(context, treeUri, dao) { db ->
            setCoverPath(db, desktopId, relPath)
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
            val snapshot = readSnapshot(context, treeUri)
                ?: return Status(error = "找不到 .gallery/events.db")
            if (snapshot.wal != null || snapshot.shm != null) {
                return Status(error = "桌面事件库有未合并的 WAL，稍后再试")
            }
            val cache = materialize(context, snapshot)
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
                cleanup(cache)
            }
                importLocked(context, treeUri, dao)
            }.getOrElse { Status(error = it.message ?: it::class.java.simpleName) }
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
        val placeholders = targets.joinToString(",") { "?" }
        db.delete("photo_events", "path IN ($placeholders)", targets.toTypedArray())
        insertBindings(db, desktopId, targets)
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
        snapshot: Snapshot,
        dao: PhotoDao,
    ): Status {
        val cache = materialize(context, snapshot)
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
            cleanup(cache)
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
        photos.forEach { photo ->
            val primary = primaryByPath[normalizeRelPath(photo.relPath)]
            val eventName = primary?.let { item ->
                data.events.firstOrNull { roomIdByDesktop[it.desktopId] == item.eventId }?.title
            }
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

    private fun readSnapshot(context: Context, treeUri: Uri): Snapshot? {
        val resolver = context.contentResolver
        val rootId = DocumentsContract.getTreeDocumentId(treeUri)
        val gallery = findChild(resolver, treeUri, rootId, ".gallery", directory = true)
            ?: return null
        val mainId = findChild(resolver, treeUri, gallery, "events.db", directory = false)
            ?: return null
        val main = readBytes(resolver, documentUri(treeUri, mainId)) ?: return null
        val walId = findChild(resolver, treeUri, gallery, "events.db-wal", directory = false)
        val shmId = findChild(resolver, treeUri, gallery, "events.db-shm", directory = false)
        val wal = walId?.let { readBytes(resolver, documentUri(treeUri, it)) }
        val shm = shmId?.let { readBytes(resolver, documentUri(treeUri, it)) }
        return Snapshot(main, wal, shm)
    }

    private fun writeBack(
        context: Context,
        treeUri: Uri,
        original: ByteArray,
        modified: ByteArray,
    ): Boolean {
        val resolver = context.contentResolver
        val rootId = DocumentsContract.getTreeDocumentId(treeUri)
        val gallery = findChild(resolver, treeUri, rootId, ".gallery", directory = true)
            ?: return false
        if (findChild(resolver, treeUri, gallery, "events.db-wal", directory = false) != null ||
            findChild(resolver, treeUri, gallery, "events.db-shm", directory = false) != null
        ) {
            return false
        }
        val mainId = findChild(resolver, treeUri, gallery, "events.db", directory = false)
            ?: return false
        val mainUri = documentUri(treeUri, mainId)
        val current = readBytes(resolver, mainUri) ?: return false
        if (!current.contentEquals(original)) return false
        return runCatching {
            resolver.openOutputStream(mainUri, "rwt")?.use { it.write(modified) } ?: false
            val check = readBytes(resolver, mainUri)
            if (check?.contentEquals(modified) == true) {
                true
            } else {
                resolver.openOutputStream(mainUri, "rwt")?.use { it.write(original) }
                false
            }
        }.getOrDefault(false)
    }

    private fun materialize(context: Context, snapshot: Snapshot): CacheFiles {
        val dir = File(context.cacheDir, "desktop-events").apply {
            deleteRecursively()
            mkdirs()
        }
        val main = File(dir, "events.db")
        val wal = File(dir, "events.db-wal")
        val shm = File(dir, "events.db-shm")
        main.writeBytes(snapshot.main)
        snapshot.wal?.let { wal.writeBytes(it) }
        snapshot.shm?.let { shm.writeBytes(it) }
        return CacheFiles(main, wal, shm)
    }

    private fun cleanup(files: CacheFiles) {
        files.main.delete()
        files.wal.delete()
        files.shm.delete()
    }

    private fun readBytes(resolver: ContentResolver, uri: Uri): ByteArray? {
        return runCatching {
            resolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull()
    }

    private fun findChild(
        resolver: ContentResolver,
        treeUri: Uri,
        parentId: String,
        name: String,
        directory: Boolean,
    ): String? {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
        resolver.query(
            childrenUri,
            arrayOf(
                Document.COLUMN_DOCUMENT_ID,
                Document.COLUMN_DISPLAY_NAME,
                Document.COLUMN_MIME_TYPE,
            ),
            null,
            null,
            null,
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(Document.COLUMN_DOCUMENT_ID)
            val nameIndex = cursor.getColumnIndexOrThrow(Document.COLUMN_DISPLAY_NAME)
            val mimeIndex = cursor.getColumnIndexOrThrow(Document.COLUMN_MIME_TYPE)
            while (cursor.moveToNext()) {
                if (cursor.getString(nameIndex) != name) continue
                val isDir = cursor.getString(mimeIndex) == Document.MIME_TYPE_DIR
                if (isDir == directory) return cursor.getString(idIndex)
            }
        }
        return null
    }

    private fun documentUri(treeUri: Uri, documentId: String): Uri {
        return DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
    }

    private fun normalizeRelPath(path: String): String {
        return Normalizer.normalize(
            path.replace('\\', '/').trimStart('/'),
            Normalizer.Form.NFC,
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
