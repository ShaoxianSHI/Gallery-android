package io.github.shaoxianshi.gallery.ui.gallery

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanGuardTest {
    @Test
    fun onlyOneScanCanBeActiveAtATime() {
        val guard = ScanGuard()

        assertTrue(guard.acquire())
        assertTrue(guard.isActive)
        assertFalse(guard.acquire())
        assertFalse(guard.acquire())

        guard.release()
        assertFalse(guard.isActive)
        assertTrue(guard.acquire())
    }
}
