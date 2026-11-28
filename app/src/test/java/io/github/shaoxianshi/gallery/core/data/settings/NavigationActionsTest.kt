package io.github.shaoxianshi.gallery.core.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationActionsTest {
    @Test
    fun groupSelectedKeepsEditFirstAndNeverOffersSetCover() {
        val config = NavigationConfig().normalized()
        val actions = config.actions(ActionContext.GroupSelected)

        assertEquals(UiAction.Edit, actions.first())
        assertFalse(UiAction.SetEventCover in actions)
        assertTrue(UiAction.ClearEventCover in actions)
    }

    @Test
    fun eachContextOnlyExposesItsOwnActions() {
        val config = NavigationConfig().normalized()

        assertTrue(UiAction.Search in config.actions(ActionContext.ThumbUnselected))
        assertTrue(UiAction.Search in config.actions(ActionContext.GroupUnselected))
        assertFalse(UiAction.Edit in config.actions(ActionContext.ThumbUnselected))
        assertTrue(UiAction.Edit in config.actions(ActionContext.GroupInnerUnselected))
        assertFalse(
            UiAction.SetEventCover in config.actions(ActionContext.GroupInnerUnselected),
        )
        assertFalse(UiAction.NewAlbum in config.actions(ActionContext.GroupInnerUnselected))
        assertFalse(UiAction.CopyFilter in config.actions(ActionContext.GroupInnerUnselected))
        assertEquals(
            UiAction.ClearEventCover,
            config.moreActions(ActionContext.GroupInnerUnselected).last(),
        )
        assertFalse(UiAction.Search in config.actions(ActionContext.ThumbSelected))
        assertTrue(UiAction.Favorite in config.actions(ActionContext.Viewer))
        assertFalse(UiAction.Favorite in config.actions(ActionContext.ThumbSelected))
        assertTrue(UiAction.SetEventCover in config.actions(ActionContext.ThumbSelected))
        assertFalse(UiAction.SetEventCover in config.actions(ActionContext.GroupSelected))
        assertEquals(
            UiAction.LeaveEvent,
            config.moreActions(ActionContext.ThumbSelected).last(),
        )
    }

    @Test
    fun outerPhotoThumbnailsKeepMoreMenuSmall() {
        val config = NavigationConfig().normalized()
        val more = config.moreActions(ActionContext.ThumbUnselected)

        assertEquals(
            setOf(
                UiAction.Slideshow,
                UiAction.ToggleGroupLayout,
                UiAction.Sort,
                UiAction.GridColumns,
                UiAction.ToggleMosaic,
            ),
            more.toSet(),
        )
    }

    @Test
    fun slideshowOnlyOfferedWherePhotosCanPlay() {
        val config = NavigationConfig().normalized()

        assertTrue(UiAction.Slideshow in config.actions(ActionContext.Viewer))
        assertTrue(UiAction.Slideshow in config.actions(ActionContext.ThumbUnselected))
        assertTrue(UiAction.Slideshow in config.actions(ActionContext.GroupInnerUnselected))
        assertFalse(UiAction.Slideshow in config.actions(ActionContext.ThumbSelected))
        assertFalse(UiAction.Slideshow in config.actions(ActionContext.GroupUnselected))
        assertFalse(UiAction.Slideshow in config.actions(ActionContext.GroupSelected))
        assertFalse(UiAction.Slideshow in config.outsideActions(ActionContext.Viewer))
        assertEquals(
            UiAction.Slideshow,
            config.moreActions(ActionContext.Viewer).last(),
        )
        assertEquals(
            "more",
            config.placement(ActionContext.ThumbUnselected, UiAction.Slideshow),
        )
    }

    @Test
    fun mosaicOnlyOfferedForPhotoThumbnails() {
        val config = NavigationConfig().normalized()

        assertTrue(UiAction.ToggleMosaic in config.actions(ActionContext.ThumbUnselected))
        assertTrue(UiAction.ToggleMosaic in config.actions(ActionContext.GroupInnerUnselected))
        assertFalse(UiAction.ToggleMosaic in config.actions(ActionContext.GroupUnselected))
        assertFalse(UiAction.ToggleMosaic in config.actions(ActionContext.ThumbSelected))
        assertFalse(UiAction.ToggleMosaic in config.actions(ActionContext.GroupSelected))
        assertFalse(UiAction.ToggleMosaic in config.actions(ActionContext.Viewer))
        assertEquals(
            "more",
            config.placement(ActionContext.ThumbUnselected, UiAction.ToggleMosaic),
        )
        assertEquals(
            "more",
            config.placement(ActionContext.GroupInnerUnselected, UiAction.ToggleMosaic),
        )
    }

    @Test
    fun mosaicColumnsStayInRange() {
        assertEquals(2, NavigationConfig(mosaicColumns = 1).normalized().mosaicColumns)
        assertEquals(6, NavigationConfig(mosaicColumns = 9).normalized().mosaicColumns)
        assertEquals(4, NavigationConfig().normalized().mosaicColumns)
    }

    @Test
    fun changedPlacementSortsActionIntoItsGroup() {
        val config = NavigationConfig()
        val context = ActionContext.ThumbSelected
        val current = config.actionConfig(context)
        val moved = config.withActionConfig(
            context,
            current.copy(
                placements = current.placements + (UiAction.Delete.name to "outside"),
            ),
        ).normalized()

        assertTrue(UiAction.Delete in moved.outsideActions(context))
        assertFalse(UiAction.Delete in moved.moreActions(context))
    }

    @Test
    fun normalizationDropsUnknownActionsAndAppendsMissingOnes() {
        val config = NavigationConfig(
            actionConfigs = mapOf(
                ActionContext.Viewer.name to ActionConfig(
                    order = listOf(UiAction.Search, UiAction.Edit),
                    placements = mapOf(UiAction.Edit.name to "bogus"),
                ),
            ),
        ).normalized()

        val viewer = config.actions(ActionContext.Viewer)
        assertFalse(UiAction.Search in viewer)
        assertTrue(UiAction.Edit in viewer)
        assertTrue(UiAction.Share in viewer)
        assertEquals("outside", config.placement(ActionContext.Viewer, UiAction.Edit))
    }
}
