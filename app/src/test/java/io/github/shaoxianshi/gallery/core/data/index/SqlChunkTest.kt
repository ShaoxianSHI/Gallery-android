package io.github.shaoxianshi.gallery.core.data.index

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SqlChunkTest {
    @Test
    fun chunksStayBelowSqliteLimitAndDeduplicate() {
        val uris = List(1201) { "content://photo/$it" } + "content://photo/0"
        val chunks = uris.sqlChunks()

        assertEquals(3, chunks.size)
        assertEquals(listOf(500, 500, 201), chunks.map { it.size })
        assertEquals(1201, chunks.flatten().toSet().size)
        assertTrue(chunks.all { it.size <= PhotoDao.SQL_CHUNK })
    }

    @Test
    fun ftsDeltaOnlyContainsNewOrChangedRows() {
        val a = PhotoFtsEntity(stableRowId("a"), "a", "IMG.jpg", "DCIM")
        val b = PhotoFtsEntity(stableRowId("b"), "b", "old.jpg", "DCIM")
        val bChanged = b.copy(name = "new.jpg")
        val c = PhotoFtsEntity(stableRowId("c"), "c", "NEW.jpg", "Trip")

        assertEquals(
            listOf(bChanged, c),
            changedFtsRows(listOf(a, b), listOf(a, bChanged, c)),
        )
        assertTrue(changedFtsRows(listOf(a, b), listOf(a, b)).isEmpty())
    }

    @Test
    fun stableRowIdIsStableAndCollisionResistant() {
        assertEquals(stableRowId("content://photo/a"), stableRowId("content://photo/a"))
        assertNotEquals(stableRowId("content://photo/a"), stableRowId("content://photo/b"))

        val ids = List(10_000) { stableRowId("content://photo/$it.jpg") }.toSet()
        assertEquals(10_000, ids.size)
    }
}
