package io.github.shaoxianshi.gallery.ui.grid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GridPinchControllerTest {
    @Test
    fun pinchOutUsesFewerColumns() {
        val controller = GridPinchController(2, 6)
        controller.begin()

        assertEquals(3, controller.next(currentColumns = 4, zoom = 1.2f))
    }

    @Test
    fun pinchInUsesMoreColumns() {
        val controller = GridPinchController(2, 6)
        controller.begin()

        assertEquals(5, controller.next(currentColumns = 4, zoom = 0.8f))
    }

    @Test
    fun zoomStopsAtBothEnds() {
        val out = GridPinchController(2, 6).apply { begin() }
        assertNull(out.next(currentColumns = 2, zoom = 1.2f))

        val inController = GridPinchController(2, 6).apply { begin() }
        assertNull(inController.next(currentColumns = 6, zoom = 0.8f))
    }
}
