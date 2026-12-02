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
    fun stableRowIdIsStableAndCollisionResistant() {
        assertEquals(stableRowId("content://photo/a"), stableRowId("content://photo/a"))
        assertNotEquals(stableRowId("content://photo/a"), stableRowId("content://photo/b"))

        val ids = List(10_000) { stableRowId("content://photo/$it.jpg") }.toSet()
        assertEquals(10_000, ids.size)
    }
}
