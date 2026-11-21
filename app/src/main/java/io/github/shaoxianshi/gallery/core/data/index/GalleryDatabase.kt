package io.github.shaoxianshi.gallery.core.data.index

import android.net.Uri
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Fts4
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
)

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
    )
}

@Dao
abstract class PhotoDao {
    @Query("SELECT * FROM photos")
    abstract suspend fun all(): List<PhotoEntity>

    @Query("SELECT uri FROM photos WHERE favorite = 1")
    abstract suspend fun favoriteUris(): List<String>

    @Query("UPDATE photos SET favorite = :favorite WHERE uri = :uri")
    abstract suspend fun setFavorite(uri: String, favorite: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertAll(items: List<PhotoEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertFts(items: List<PhotoFtsEntity>)

    @Query("DELETE FROM photos")
    abstract suspend fun clear()

    @Query("DELETE FROM photo_fts")
    abstract suspend fun clearFts()

    @Query("DELETE FROM photos WHERE uri IN (:uris)")
    abstract suspend fun deleteByUris(uris: List<String>)

    @Query("DELETE FROM photo_fts WHERE uri IN (:uris)")
    abstract suspend fun deleteFtsByUris(uris: List<String>)

    @Query("DELETE FROM photos WHERE uri NOT IN (:uris)")
    abstract suspend fun deleteNotIn(uris: List<String>)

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
        val favorites = favoriteUris().toSet()
        val merged = items.map { item ->
            if (item.favorite || item.uri !in favorites) item else item.copy(favorite = true)
        }
        upsertAll(merged)
        deleteNotIn(merged.map { it.uri })
        clearFts()
        upsertFts(merged.map { it.toFts() })
    }

    /** 第二阶段补全时同步更新 FTS。收藏是本地状态，不被扫描结果覆盖。 */
    @Transaction
    open suspend fun upsertEnriched(items: List<PhotoEntity>) {
        val favorites = favoriteUris().toSet()
        val merged = items.map { item ->
            if (item.favorite || item.uri !in favorites) item else item.copy(favorite = true)
        }
        upsertAll(merged)
        upsertFts(merged.map { it.toFts() })
    }

    @Transaction
    open suspend fun deleteWithFts(uris: List<String>) {
        deleteByUris(uris)
        deleteFtsByUris(uris)
    }
}

private fun PhotoEntity.toFts(): PhotoFtsEntity {
    return PhotoFtsEntity(
        rowid = uri.hashCode(),
        uri = uri,
        name = name,
        folder = folder,
    )
}

@Fts4
@Entity(tableName = "photo_fts")
data class PhotoFtsEntity(
    @PrimaryKey
    @androidx.room.ColumnInfo(name = "rowid")
    val rowid: Int,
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

@Database(entities = [PhotoEntity::class, PhotoFtsEntity::class], version = 6, exportSchema = false)
abstract class GalleryDatabase : RoomDatabase() {
    abstract fun photoDao(): PhotoDao

    companion object {
        @Volatile
        private var instance: GalleryDatabase? = null

        fun get(context: Context): GalleryDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GalleryDatabase::class.java,
                    "gallery.db",
                ).addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                ).build().also { instance = it }
            }
        }
    }
}
