package io.github.shaoxianshi.gallery.ui.gallery

import io.github.shaoxianshi.gallery.core.data.settings.NavigationConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GalleryModelsTest {
    @Test
    fun sortDirectionsRoundTripIgnoresInvalidEntries() {
        val parsed = parseSortDirections("Date=true;Folder=false;Broken=maybe;=true")
        assertEquals(mapOf("Date" to true, "Folder" to false), parsed)
        assertEquals(emptyMap<String, Boolean>(), parseSortDirections(""))
    }

    @Test
    fun navigationConfigNormalizesPerGroupSettings() {
        val normalized = NavigationConfig(
            gridColumns = 99,
            groupColumns = 9,
            groupLayouts = mapOf(
                "Date" to "groups",
                "Folder" to "cards",
                " " to "sections",
            ),
            sortDirections = mapOf("Date" to false, " " to true),
        ).normalized()

        assertEquals(6, normalized.gridColumns)
        assertEquals(4, normalized.groupColumns)
        assertEquals(mapOf("Date" to "groups"), normalized.groupLayouts)
        assertEquals(mapOf("Date" to false), normalized.sortDirections)
    }

    @Test
    fun unknownGroupKeysStayDetectable() {
        assertTrue(isUnknownGroupKey(GroupMode.Camera, "未知相机"))
        assertTrue(isUnknownGroupKey(GroupMode.Place, "未知地点"))
        assertTrue(isUnknownGroupKey(GroupMode.Event, "未分组事件"))
        assertTrue(isUnknownGroupKey(GroupMode.Format, ""))
        assertFalse(isUnknownGroupKey(GroupMode.Folder, ""))
        assertFalse(isUnknownGroupKey(GroupMode.Date, "2026-11-22"))
    }

    @Test
    fun perGroupLayoutAndDirectionAreIndependent() {
        val config = NavigationConfig()
            .withGroupLayout(GroupMode.Event, GroupLayout.Groups)
            .withGroupLayout(GroupMode.Date, GroupLayout.Sections)
            .withSortDescending(GroupMode.Event, false)
            .withSortDescending(GroupMode.Date, true)

        assertEquals(GroupLayout.Groups, config.groupLayoutFor(GroupMode.Event))
        assertEquals(GroupLayout.Sections, config.groupLayoutFor(GroupMode.Date))
        assertFalse(config.sortDescendingFor(GroupMode.Event))
        assertTrue(config.sortDescendingFor(GroupMode.Date))
        assertEquals(GroupLayout.Sections, config.groupLayoutFor(GroupMode.Folder))
        assertTrue(config.sortDescendingFor(GroupMode.Folder))
    }

    @Test
    fun imageAndVideoDrawerActionsDoNotFallBackToBottomTab() {
        val nav = GalleryNavigationState()
        nav.openImages()
        assertEquals(Page.Photos, nav.page)
        assertEquals(MediaKind.Images, nav.kindFilter)
        assertEquals(GroupMode.None.ordinal, nav.groupIndex)
        assertTrue(nav.temporaryLevel)

        nav.openVideos()
        assertEquals(MediaKind.Videos, nav.kindFilter)
        assertEquals(GroupMode.None.ordinal, nav.groupIndex)
        assertTrue(nav.temporaryLevel)

        nav.openAllMedia()
        assertEquals(MediaKind.All, nav.kindFilter)
        assertFalse(nav.temporaryLevel)
    }
}
