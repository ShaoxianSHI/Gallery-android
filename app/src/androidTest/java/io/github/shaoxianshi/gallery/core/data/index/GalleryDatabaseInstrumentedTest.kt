package io.github.shaoxianshi.gallery.core.data.index

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** 在真机/模拟器上验证事务清库、删除绑定与 8→9 迁移。 */
@RunWith(AndroidJUnit4::class)
class GalleryDatabaseInstrumentedTest {
    private fun newDatabase(): GalleryDatabase {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "test_${System.nanoTime()}"
        return Room.databaseBuilder(context, GalleryDatabase::class.java, name)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun cleanTestArtifacts() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.databaseList()
            .filter { it.startsWith("test_") || it.startsWith("mig_") }
            .forEach { context.deleteDatabase(it) }
        context.cacheDir.listFiles()
            ?.filter { it.name.startsWith("test_") || it.name.startsWith("mig_") }
            ?.forEach { it.delete() }
    }

    private fun photo(uri: String, relPath: String) = PhotoEntity(
        uri = uri,
        name = relPath.substringAfterLast('/'),
        relPath = relPath,
        folder = "",
        mimeType = "image/jpeg",
        size = 1,
        lastModified = 1,
    )

    @Test
    fun deleteWithFtsAlsoRemovesEventBindings() = runBlocking {
        val db = newDatabase()
        val dao = db.photoDao()
        dao.upsertAll(listOf(photo("u1", "a.jpg")))
        dao.upsertFts(listOf(PhotoFtsEntity(stableRowId("u1"), "u1", "a.jpg", "")))
        val eventId = dao.upsertEvent(EventEntity(name = "Trip", desktopId = 1))
        dao.upsertPhotoEvents(listOf(PhotoEventEntity("a.jpg", eventId)))
        assertEquals(1, dao.eventBindings().size)

        dao.deleteWithFts(listOf("u1"), listOf("a.jpg"))

        assertTrue(dao.all().isEmpty())
        assertTrue(dao.allFts().isEmpty())
        assertTrue(dao.eventBindings().isEmpty())
        db.close()
    }

    @Test
    fun resetLibraryClearsPhotosFtsEventsAndBindings() = runBlocking {
        val db = newDatabase()
        val dao = db.photoDao()
        dao.upsertAll(listOf(photo("u1", "a.jpg")))
        dao.upsertFts(listOf(PhotoFtsEntity(stableRowId("u1"), "u1", "a.jpg", "")))
        val eventId = dao.upsertEvent(EventEntity(name = "Trip", desktopId = 1))
        dao.upsertPhotoEvents(listOf(PhotoEventEntity("a.jpg", eventId)))
        dao.setPhotoEvent("u1", eventId, "Trip")

        dao.resetLibrary()

        assertTrue(dao.all().isEmpty())
        assertTrue(dao.allFts().isEmpty())
        assertTrue(dao.events().isEmpty())
        assertTrue(dao.eventBindings().isEmpty())
        assertTrue(dao.all().firstOrNull()?.eventName == null)
        db.close()
    }

    @Test
    fun replaceDesktopDataRebuildsBindingsInOneShot() = runBlocking {
        val db = newDatabase()
        val dao = db.photoDao()
        dao.upsertAll(listOf(photo("u1", "a.jpg"), photo("u2", "b.jpg")))

        val unmatched = dao.replaceDesktopData(
            events = listOf(EventEntity(name = "Trip", desktopId = 7)),
            bindings = listOf(
                DesktopBinding("a.jpg", 7),
                DesktopBinding("missing.jpg", 7),
            ),
            photoUrisByPath = mapOf("a.jpg" to "u1", "b.jpg" to "u2"),
        )

        assertEquals(1, unmatched)
        assertEquals(1, dao.events().size)
        assertEquals(1, dao.eventBindings().size)
        assertEquals("Trip", dao.all().first { it.uri == "u1" }.eventName)
        assertEquals(null, dao.all().first { it.uri == "u2" }.eventName)
        db.close()
    }

    @Test
    fun migration8To9AddsDesktopEventsAndBindings() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "mig_${System.nanoTime()}"
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name), null).use { db ->
            db.execSQL(
                "CREATE TABLE photos (uri TEXT NOT NULL, name TEXT NOT NULL, relPath TEXT NOT NULL, " +
                    "folder TEXT NOT NULL, mimeType TEXT NOT NULL, size INTEGER NOT NULL, " +
                    "lastModified INTEGER NOT NULL, capturedAt INTEGER, camera TEXT, lens TEXT, " +
                    "width INTEGER, height INTEGER, city TEXT, region TEXT, country TEXT, " +
                    "latitude REAL, longitude REAL, durationMs INTEGER, namePinyin TEXT, " +
                    "favorite INTEGER NOT NULL DEFAULT 0, eventId INTEGER, eventName TEXT, " +
                    "PRIMARY KEY(uri))",
            )
            db.execSQL(
                "CREATE TABLE events (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "name TEXT NOT NULL, coverUri TEXT, kind TEXT NOT NULL DEFAULT 'trip', " +
                    "startedOn TEXT, endedOn TEXT, note TEXT, " +
                    "fieldsJson TEXT NOT NULL DEFAULT '{}')",
            )
            db.execSQL("CREATE VIRTUAL TABLE photo_fts USING FTS4(uri, name, folder)")
            db.execSQL("PRAGMA user_version = 8")
        }

        val migrated = Room.databaseBuilder(context, GalleryDatabase::class.java, name)
            .addMigrations(*GalleryDatabase.MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        val columns = migrated.openHelper.writableDatabase.query("PRAGMA table_info(events)")
            .use { cursor ->
                val result = mutableSetOf<String>()
                val index = cursor.getColumnIndexOrThrow("name")
                while (cursor.moveToNext()) result += cursor.getString(index)
                result
            }
        assertTrue("desktopId", columns.contains("desktopId"))
        val tables = migrated.openHelper.writableDatabase.query(
            "SELECT name FROM sqlite_master WHERE type='table' AND name='photo_events'",
        ).use { cursor ->
            var count = 0
            while (cursor.moveToNext()) count++
            count
        }
        assertEquals(1, tables)
        migrated.close()
    }
}
