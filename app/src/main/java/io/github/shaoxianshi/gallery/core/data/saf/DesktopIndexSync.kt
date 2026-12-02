package io.github.shaoxianshi.gallery.core.data.saf

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import io.github.shaoxianshi.gallery.core.data.index.PhotoDao
import kotlin.coroutines.cancellation.CancellationException
import java.text.Normalizer

/**
 * 只读复用桌面 `.gallery/index.db` 里的 EXIF / 地点结论。
 *
 * 桌面 index.db 的 schema 会变，所以这里只按列名读、读不到就忽略；它是缓存，
 * 不会覆盖 Android 已经读到的值，只补空字段。
 */
object DesktopIndexSync {
    data class Status(
        val rows: Int = 0,
        val matched: Int = 0,
        val updated: Int = 0,
        val error: String? = null,
    ) {
        val ok: Boolean get() = error == null
    }

    suspend fun import(context: Context, treeUri: Uri, dao: PhotoDao): Status {
        return runCatching {
            val snapshot = DesktopDbSnapshot.read(context, treeUri, "index.db")
                ?: return Status(error = "找不到 .gallery/index.db")
            val cache = DesktopDbSnapshot.materialize(
                context,
                "desktop-index",
                "index.db",
                snapshot,
            )
            try {
                val db = SQLiteDatabase.openDatabase(
                    cache.main.path,
                    null,
                    SQLiteDatabase.OPEN_READONLY,
                )
                val rows = try {
                    readRows(db)
                } finally {
                    db.close()
                }
                applyToRoom(dao, rows)
            } finally {
                DesktopDbSnapshot.cleanup(cache)
            }
        }.getOrElse { error ->
            if (error is CancellationException) throw error
            Status(error = error.message ?: error::class.java.simpleName)
        }
    }

    private data class IndexRow(
        val relPath: String,
        val capturedAt: Long?,
        val camera: String?,
        val lens: String?,
        val city: String?,
        val region: String?,
        val country: String?,
        val latitude: Double?,
        val longitude: Double?,
    )

    private fun readRows(db: SQLiteDatabase): List<IndexRow> {
        val rows = mutableListOf<IndexRow>()
        db.rawQuery(
            "SELECT p.name, p.folder, f.captured, f.camera, f.lens, f.city, " +
                "f.region, f.country, f.latitude, f.longitude " +
                "FROM photos p LEFT JOIN facets f ON f.path = p.path",
            null,
        ).use { cursor ->
            fun text(name: String): String? {
                val index = cursor.getColumnIndex(name)
                return if (index < 0 || cursor.isNull(index)) null else cursor.getString(index)
            }
            fun number(name: String): Double? {
                val index = cursor.getColumnIndex(name)
                return if (index < 0 || cursor.isNull(index)) null else cursor.getDouble(index)
            }
            val nameIndex = cursor.getColumnIndex("name")
            val folderIndex = cursor.getColumnIndex("folder")
            if (nameIndex < 0) return emptyList()
            while (cursor.moveToNext()) {
                val name = cursor.getString(nameIndex) ?: continue
                val folder = if (folderIndex >= 0) cursor.getString(folderIndex).orEmpty() else ""
                val relPath = normalizeRelPath(if (folder.isEmpty()) name else "$folder/$name")
                val captured = number("captured")?.times(1000.0)?.toLong()
                rows += IndexRow(
                    relPath = relPath,
                    capturedAt = captured,
                    camera = text("camera"),
                    lens = text("lens"),
                    city = text("city"),
                    region = text("region"),
                    country = text("country"),
                    latitude = number("latitude"),
                    longitude = number("longitude"),
                )
            }
        }
        return rows
    }

    private suspend fun applyToRoom(dao: PhotoDao, rows: List<IndexRow>): Status {
        val photos = dao.all()
        val byPath = photos.associateBy { normalizeRelPath(it.relPath) }
        var matched = 0
        var updated = 0
        rows.forEach { row ->
            val photo = byPath[row.relPath] ?: return@forEach
            matched += 1
            val next = photo.copy(
                capturedAt = photo.capturedAt ?: row.capturedAt,
                camera = photo.camera?.takeIf { it.isNotBlank() } ?: row.camera,
                lens = photo.lens?.takeIf { it.isNotBlank() } ?: row.lens,
                city = photo.city?.takeIf { it.isNotBlank() } ?: row.city,
                region = photo.region?.takeIf { it.isNotBlank() } ?: row.region,
                country = photo.country?.takeIf { it.isNotBlank() } ?: row.country,
                latitude = photo.latitude ?: row.latitude,
                longitude = photo.longitude ?: row.longitude,
            )
            if (next != photo) {
                dao.updateDesktopMetadata(
                    uri = photo.uri,
                    capturedAt = next.capturedAt,
                    camera = next.camera,
                    lens = next.lens,
                    city = next.city,
                    region = next.region,
                    country = next.country,
                    latitude = next.latitude,
                    longitude = next.longitude,
                )
                updated += 1
            }
        }
        return Status(rows = rows.size, matched = matched, updated = updated)
    }


    private fun normalizeRelPath(path: String): String {
        return java.text.Normalizer.normalize(
            path.replace('\\', '/').trimStart('/'),
            java.text.Normalizer.Form.NFC,
        )
    }

}
