package io.github.shaoxianshi.gallery.core.data.index

import android.net.Uri
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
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
    )
}

@Dao
abstract class PhotoDao {
    @Query("SELECT * FROM photos")
    abstract suspend fun all(): List<PhotoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertAll(items: List<PhotoEntity>)

    @Query("DELETE FROM photos")
    abstract suspend fun clear()

    @Query("DELETE FROM photos WHERE uri IN (:uris)")
    abstract suspend fun deleteByUris(uris: List<String>)

    @Query("DELETE FROM photos WHERE uri NOT IN (:uris)")
    abstract suspend fun deleteNotIn(uris: List<String>)

    /** 增量同步：更新现有、插入新增、删掉已经不在磁盘上的。 */
    @Transaction
    open suspend fun syncAll(items: List<PhotoEntity>) {
        if (items.isEmpty()) {
            clear()
            return
        }
        upsertAll(items)
        deleteNotIn(items.map { it.uri })
    }
}

@Database(entities = [PhotoEntity::class], version = 1, exportSchema = false)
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
                ).build().also { instance = it }
            }
        }
    }
}
