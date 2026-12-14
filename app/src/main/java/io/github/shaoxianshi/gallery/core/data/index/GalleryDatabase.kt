package io.github.shaoxianshi.gallery.core.data.index

import android.net.Uri
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import android.content.Context
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto

/**
 * 持久索引的一行。**只缓存能从文件重新算出来的东西**：
 * 路径、大小、mtime、EXIF 基础字段。删掉整个库最多是重扫一次。
 */
@Entity(tableName = "photos")
data class PhotoEntity(
    @PrimaryKey val uri: String,
    val name: String,
    val relPath: String,
    val folder: String,
    val mimeType: String,
    val size: Long,
    val lastModified: Long,
    val capturedAt: Long? = null,
    val camera: String? = null,
    val lens: String? = null,
    val width: Int? = null,
    val height: Int? = null,
    val city: String? = null,
    val region: String? = null,
    val country: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val durationMs: Long? = null,
    val namePinyin: String? = null,
    val favorite: Boolean = false,
    val eventId: Long? = null,
    val eventName: String? = null,
)

@Entity(
    tableName = "events",
    indices = [Index(value = ["desktopId"], unique = true)],
)
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val coverUri: String? = null,
    val kind: String = "trip",
    val startedOn: String? = null,
    val endedOn: String? = null,
    val note: String? = null,
    val fieldsJson: String = "{}",
    /** 桌面 events.db 里的 id；本地尚未写回时为 null。 */
    val desktopId: Long? = null,
)

/** 桌面 events.db 的 photo_events 在手机侧的镜像，保留多对多关系。 */
@Entity(
    tableName = "photo_events",
    primaryKeys = ["relPath", "eventId"],
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("eventId")],
)
data class PhotoEventEntity(
    val relPath: String,
    val eventId: Long,
)

/** 一条照片→事件的绑定，带事件名，用于补全多事件归属。 */
data class PhotoEventBinding(
    val relPath: String,
    val eventId: Long,
    val eventName: String,
)

/** 桌面 events.db 的一条原始绑定，path 已由调用方归一化。 */
data class DesktopBinding(val relPath: String, val desktopId: Long)

fun PhotoEntity.toScannedPhoto(): ScannedPhoto {
    return ScannedPhoto(
        uri = Uri.parse(uri),
        name = name,
        relPath = relPath,
        folder = folder,
        mimeType = mimeType,
        size = size,
        lastModified = lastModified,
        capturedAt = capturedAt,
        camera = camera,
        lens = lens,
        width = width,
        height = height,
        city = city,
        region = region,
        country = country,
        latitude = latitude,
        longitude = longitude,
        durationMs = durationMs,
        namePinyin = namePinyin,
        favorite = favorite,
        eventId = eventId,
        eventName = eventName,
    )
}

/**
 * 用本地库里已存在的元数据补全新一轮结构扫描结果。
 *
 * 结构扫描不读 EXIF，如果直接用扫描结果覆盖列表，capturedAt 会先变成 null，
 * 排序就会从拍摄时间退回文件修改时间；补全阶段再变回来，用户看到的就是顺序跳变。
 */
fun ScannedPhoto.withStored(stored: PhotoEntity?): ScannedPhoto {
    if (stored == null) return this
    return copy(
        capturedAt = stored.capturedAt ?: capturedAt,
        camera = stored.camera ?: camera,
        lens = stored.lens ?: lens,
        width = stored.width ?: width,
        height = stored.height ?: height,
        city = stored.city ?: city,
        region = stored.region ?: region,
        country = stored.country ?: country,
        latitude = stored.latitude ?: latitude,
        longitude = stored.longitude ?: longitude,
        durationMs = stored.durationMs ?: durationMs,
        namePinyin = stored.namePinyin ?: namePinyin,
        favorite = stored.favorite,
        eventId = stored.eventId,
        eventName = stored.eventName,
    )
}

/** 把当前照片的全部事件绑定补到 [ScannedPhoto] 上。 */
fun ScannedPhoto.withEventBindings(bindings: List<PhotoEventBinding>): ScannedPhoto {
    return copy(
        eventIds = bindings.map { it.eventId }.toSet(),
        eventNames = bindings.map { it.eventName }.distinct(),
    )
}

suspend fun PhotoDao.allWithEvents(): List<ScannedPhoto> {
    val bindings = eventBindings().groupBy { it.relPath }
    return all().map { entity ->
        entity.toScannedPhoto().withEventBindings(
            bindings[entity.relPath].orEmpty(),
        )
    }
}

/** 补全结果只覆盖读到的字段，读不到的沿用上一轮，避免刷新时元数据被清空。 */
fun ScannedPhoto.withFallback(previous: ScannedPhoto?): ScannedPhoto {
    if (previous == null) return this
    return copy(
        capturedAt = capturedAt ?: previous.capturedAt,
        camera = camera ?: previous.camera,
        lens = lens ?: previous.lens,
        width = width ?: previous.width,
        height = height ?: previous.height,
        city = city ?: previous.city,
        region = region ?: previous.region,
        country = country ?: previous.country,
        latitude = latitude ?: previous.latitude,
        longitude = longitude ?: previous.longitude,
        durationMs = durationMs ?: previous.durationMs,
        namePinyin = namePinyin ?: previous.namePinyin,
        favorite = favorite || previous.favorite,
        eventId = eventId ?: previous.eventId,
        eventName = eventName ?: previous.eventName,
        eventIds = eventIds.ifEmpty { previous.eventIds },
        eventNames = eventNames.ifEmpty { previous.eventNames },
    )
}

fun ScannedPhoto.toEntity(): PhotoEntity {
    return PhotoEntity(
        uri = uri.toString(),
        name = name,
        relPath = relPath,
        folder = folder,
        mimeType = mimeType,
        size = size,
        lastModified = lastModified,
        capturedAt = capturedAt,
        camera = camera,
        lens = lens,
        width = width,
        height = height,
        city = city,
        region = region,
        country = country,
        latitude = latitude,
        longitude = longitude,
        durationMs = durationMs,
        namePinyin = namePinyin,
        favorite = favorite,
        eventId = eventId,
        eventName = eventName,
    )
}

@Dao
abstract class PhotoDao {
    @Query("SELECT * FROM photos")
    abstract suspend fun all(): List<PhotoEntity>

    @Query("SELECT * FROM photos WHERE uri IN (:uris)")
    abstract suspend fun byUris(uris: List<String>): List<PhotoEntity>

    @Query("SELECT uri FROM photos WHERE favorite = 1")
    abstract suspend fun favoriteUris(): List<String>

    @Query("UPDATE photos SET favorite = :favorite WHERE uri = :uri")
    abstract suspend fun setFavorite(uri: String, favorite: Boolean)

    @Query("SELECT * FROM events ORDER BY name")
    abstract suspend fun events(): List<EventEntity>

    @Query("DELETE FROM events")
    abstract suspend fun clearAllEvents()

    /** 事件表整体重建时，photos 上的“主事件”冗余字段也要一起清掉。 */
    @Query("UPDATE photos SET eventId = NULL, eventName = NULL")
    abstract suspend fun clearPhotoEventFields()

    @Transaction
    open suspend fun resetEvents() {
        clearAllEvents()
        clearPhotoEvents()
        clearPhotoEventFields()
    }

    /**
     * 从桌面 events.db 快照整体重建事件镜像。整段在一个事务里：
     * 中途失败时不会留下“事件已删、绑定未建”的半截状态。
     *
     * [photoUrisByPath] 的 key 是归一化后的 relPath，由上层提供，避免数据层依赖 SAF 归一化规则。
     * 返回无法匹配到照片的绑定条数。
     */
    @Transaction
    open suspend fun replaceDesktopData(
        events: List<EventEntity>,
        bindings: List<DesktopBinding>,
        photoUrisByPath: Map<String, String>,
    ): Int {
        clearAllEvents()
        clearPhotoEvents()

        val roomIdByDesktop = HashMap<Long, Long>()
        val nameByRoomId = HashMap<Long, String>()
        events.forEach { event ->
            val roomId = upsertEvent(event.copy(id = 0))
            event.desktopId?.let { roomIdByDesktop[it] = roomId }
            nameByRoomId[roomId] = event.name
        }

        var unmatched = 0
        val rows = ArrayList<PhotoEventEntity>(bindings.size)
        bindings.forEach { binding ->
            val roomId = roomIdByDesktop[binding.desktopId]
            if (roomId == null || binding.relPath !in photoUrisByPath) {
                unmatched++
            } else {
                rows += PhotoEventEntity(binding.relPath, roomId)
            }
        }
        upsertPhotoEvents(rows)

        val primaryByPath = rows.groupBy { it.relPath }
            .mapValues { (_, items) -> items.minByOrNull { it.eventId }!! }
        val current = all().associateBy { it.uri }
        photoUrisByPath.forEach { (path, uri) ->
            val photo = current[uri] ?: return@forEach
            val primary = primaryByPath[path]
            val name = primary?.let { nameByRoomId[it.eventId] }
            if (photo.eventId != primary?.eventId || photo.eventName != name) {
                setPhotoEvent(uri, primary?.eventId, name)
            }
        }
        return unmatched
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertPhotoEvents(items: List<PhotoEventEntity>)

    @Query("DELETE FROM photo_events")
    abstract suspend fun clearPhotoEvents()

    @Query(
        "SELECT pe.relPath AS relPath, e.id AS eventId, e.name AS eventName " +
            "FROM photo_events pe INNER JOIN events e ON e.id = pe.eventId",
    )
    abstract suspend fun eventBindings(): List<PhotoEventBinding>

    @Query("UPDATE photos SET eventId = :id, eventName = :name WHERE uri = :uri")
    abstract suspend fun setPhotoEvent(uri: String, id: Long?, name: String?)

    @Query("UPDATE photo_events SET relPath = :newPath WHERE relPath = :oldPath")
    abstract suspend fun updatePhotoEventPath(oldPath: String, newPath: String)

    @Query(
        "UPDATE photos SET capturedAt = :capturedAt, camera = :camera, lens = :lens, " +
            "city = :city, region = :region, country = :country, " +
            "latitude = :latitude, longitude = :longitude WHERE uri = :uri",
    )
    abstract suspend fun updateDesktopMetadata(
        uri: String,
        capturedAt: Long?,
        camera: String?,
        lens: String?,
        city: String?,
        region: String?,
        country: String?,
        latitude: Double?,
        longitude: Double?,
    )

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertEvent(event: EventEntity): Long

    @Query("DELETE FROM events WHERE id = :id")
    abstract suspend fun deleteEventById(id: Long)

    @Query("UPDATE events SET coverUri = :coverUri WHERE id = :id")
    abstract suspend fun setEventCover(id: Long, coverUri: String?)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertAll(items: List<PhotoEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertFts(items: List<PhotoFtsEntity>)

    @Query("DELETE FROM photos")
    abstract suspend fun clear()

    @Query("DELETE FROM photo_fts")
    abstract suspend fun clearFts()

    /** 切库/解除库：所有表一起清空，避免旧库事件按 relPath 串到新库照片上。 */
    @Transaction
    open suspend fun resetLibrary() {
        clear()
        clearFts()
        clearAllEvents()
        clearPhotoEvents()
        clearPhotoEventFields()
    }

    @Query("DELETE FROM photos WHERE uri IN (:uris)")
    abstract suspend fun deleteByUris(uris: List<String>)

    @Query("DELETE FROM photo_fts WHERE uri IN (:uris)")
    abstract suspend fun deleteFtsByUris(uris: List<String>)

    // FTS4 的 rowid 不是普通列，SELECT * 不含它，必须显式列出。
    @Query("SELECT rowid, uri, name, folder FROM photo_fts")
    abstract suspend fun allFts(): List<PhotoFtsEntity>

    /** 删除照片时同步清掉 relPath 事件绑定，避免同路径新照片继承旧事件。 */
    @Query("DELETE FROM photo_events WHERE relPath IN (:paths)")
    abstract suspend fun deleteBindingsByPaths(paths: List<String>)

    @Query(
        "SELECT p.* FROM photos p JOIN photo_fts ON p.uri = photo_fts.uri " +
            "WHERE photo_fts MATCH :query LIMIT 5000",
    )
    abstract suspend fun searchFts(query: String): List<PhotoEntity>

    /** 增量同步：更新现有、插入新增、删掉已经不在磁盘上的。 */
    @Transaction
    open suspend fun syncAll(items: List<PhotoEntity>) {
        if (items.isEmpty()) {
            clear()
            clearFts()
            return
        }
        val existing = all().associateBy { it.uri }
        val merged = items.map { item ->
            val old = existing[item.uri]
            item.copy(
                favorite = item.favorite || old?.favorite == true,
                eventId = old?.eventId ?: item.eventId,
                eventName = old?.eventName ?: item.eventName,
            )
        }
        upsertAll(merged)
        // 不做全表 NOT IN：已在本地的 uri 与本次扫描结果求差集，
        // 只删除真正消失的文件，避免超过 SQLite 绑定变量上限。
        val mergedUris = merged.mapTo(HashSet(merged.size)) { it.uri }
        val removed = existing.keys.filterNot { it in mergedUris }
        removed.sqlChunks().forEach { chunk ->
            deleteByUris(chunk)
            deleteFtsByUris(chunk)
        }
        // FTS 只更新真正变化的行，不再先 clearFts() 全表重建。
        upsertFts(changedFtsRows(allFts(), merged.map { it.toFts() }))
    }

    /** 第二阶段补全时同步更新 FTS。收藏是本地状态，不被扫描结果覆盖。 */
    @Transaction
    open suspend fun upsertEnriched(items: List<PhotoEntity>) {
        if (items.isEmpty()) return
        val existing = items.map { it.uri }.sqlChunks()
            .flatMap { byUris(it) }
            .associateBy { it.uri }
        val merged = items.map { item ->
            val old = existing[item.uri]
            item.copy(
                favorite = item.favorite || old?.favorite == true,
                eventId = old?.eventId ?: item.eventId,
                eventName = old?.eventName ?: item.eventName,
            )
        }
        upsertAll(merged)
        upsertFts(merged.map { it.toFts() })
    }

    /**
     * [relPaths] 只在真正删除文件（而非重命名/移动）时传入：
     * 重命名/移动需要保留并迁移 photo_events，不能先删掉。
     */
    @Transaction
    open suspend fun deleteWithFts(uris: List<String>, relPaths: List<String> = emptyList()) {
        uris.sqlChunks().forEach { chunk ->
            deleteByUris(chunk)
            deleteFtsByUris(chunk)
        }
        relPaths.sqlChunks().forEach { chunk -> deleteBindingsByPaths(chunk) }
    }

    companion object {
        /** 低于 SQLite 常见的 999 个绑定变量上限，给其他占位符留余量。 */
        const val SQL_CHUNK = 500
    }
}

/** 去重后按 SQLite 绑定变量上限分批；DAO 与桌面 events.db 写回共用。 */
internal fun List<String>.sqlChunks(): List<List<String>> =
    distinct().chunked(PhotoDao.SQL_CHUNK)

/** FTS 增量：只返回 URI 不存在或字段已变化的行。 */
internal fun changedFtsRows(
    old: List<PhotoFtsEntity>,
    new: List<PhotoFtsEntity>,
): List<PhotoFtsEntity> {
    val byUri = old.associateBy { it.uri }
    return new.filter { byUri[it.uri] != it }
}

private fun PhotoEntity.toFts(): PhotoFtsEntity {
    return PhotoFtsEntity(
        rowid = stableRowId(uri),
        uri = uri,
        name = name,
        folder = folder,
    )
}

/**
 * FTS4 的 rowid 只要求唯一。32 位 `String.hashCode()` 在 10 万张照片时
 * 碰撞概率已接近 1，碰到就会静默覆盖另一条索引。这里用 64 位 FNV-1a。
 */
internal fun stableRowId(value: String): Long {
    var hash = -0x340d631b7bdddcdbL // 0xcbf29ce484222325
    val bytes = value.toByteArray(Charsets.UTF_8)
    for (byte in bytes) {
        hash = hash xor (byte.toLong() and 0xff)
        hash *= 0x100000001b3L
    }
    return hash
}

@Fts4
@Entity(tableName = "photo_fts")
data class PhotoFtsEntity(
    @PrimaryKey
    @androidx.room.ColumnInfo(name = "rowid")
    val rowid: Long,
    val uri: String,
    val name: String,
    val folder: String,
)

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE photos ADD COLUMN city TEXT")
        db.execSQL("ALTER TABLE photos ADD COLUMN region TEXT")
        db.execSQL("ALTER TABLE photos ADD COLUMN country TEXT")
        db.execSQL("ALTER TABLE photos ADD COLUMN latitude REAL")
        db.execSQL("ALTER TABLE photos ADD COLUMN longitude REAL")
    }
}

private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE photos ADD COLUMN durationMs INTEGER")
    }
}

private val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE VIRTUAL TABLE IF NOT EXISTS photo_fts " +
                "USING FTS4(uri, name, folder)",
        )
    }
}

private val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE photos ADD COLUMN namePinyin TEXT")
    }
}

private val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE photos ADD COLUMN favorite INTEGER NOT NULL DEFAULT 0")
    }
}

private val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE events ADD COLUMN kind TEXT NOT NULL DEFAULT 'trip'")
        db.execSQL("ALTER TABLE events ADD COLUMN startedOn TEXT")
        db.execSQL("ALTER TABLE events ADD COLUMN endedOn TEXT")
        db.execSQL("ALTER TABLE events ADD COLUMN note TEXT")
        db.execSQL("ALTER TABLE events ADD COLUMN fieldsJson TEXT NOT NULL DEFAULT '{}'")
    }
}

private val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE photos ADD COLUMN eventId INTEGER")
        db.execSQL("ALTER TABLE photos ADD COLUMN eventName TEXT")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS events (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "name TEXT NOT NULL, " +
                "coverUri TEXT)",
        )
    }
}

private val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE events ADD COLUMN desktopId INTEGER")
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS index_events_desktopId ON events(desktopId)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS photo_events (" +
                "relPath TEXT NOT NULL, " +
                "eventId INTEGER NOT NULL, " +
                "PRIMARY KEY(relPath, eventId), " +
                "FOREIGN KEY(eventId) REFERENCES events(id) ON DELETE CASCADE)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_photo_events_eventId ON photo_events(eventId)",
        )
    }
}

@Database(
    entities = [
        PhotoEntity::class,
        PhotoFtsEntity::class,
        EventEntity::class,
        PhotoEventEntity::class,
    ],
    version = 9,
    exportSchema = true,
)
abstract class GalleryDatabase : RoomDatabase() {
    abstract fun photoDao(): PhotoDao

    companion object {
        @Volatile
        private var instance: GalleryDatabase? = null

        /** instrumented 测试用同一组迁移，避免测试与生产走两套路径。 */
        internal val MIGRATIONS = arrayOf(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
        )

        fun get(context: Context): GalleryDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GalleryDatabase::class.java,
                    "gallery.db",
                ).addMigrations(*MIGRATIONS).build().also { instance = it }
            }
        }
    }
}
