package io.github.shaoxianshi.gallery.ui.gallery

import io.github.shaoxianshi.gallery.core.data.index.EventEntity
import io.github.shaoxianshi.gallery.core.data.saf.ScannedPhoto
import io.github.shaoxianshi.gallery.core.data.settings.NavigationConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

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
    fun selectNavItemClearsTemporaryBrowseFilters() {
        val nav = GalleryNavigationState()
        nav.kindFilter = MediaKind.Images
        nav.folderFilter = "TestAlbum"
        nav.dateFilter = LocalDate.of(2026, 11, 14)
        assertTrue(nav.temporaryLevel)

        nav.selectNavItem(NavItem.Date)

        assertEquals(Page.Photos, nav.page)
        assertEquals(GroupMode.Date.ordinal, nav.groupIndex)
        assertEquals(MediaKind.All, nav.kindFilter)
        assertNull(nav.folderFilter)
        assertNull(nav.dateFilter)
        assertFalse(nav.temporaryLevel)
    }


    @Test
    fun multiValueFieldsSplitOnCommasAndDunhao() {
        assertEquals(listOf("张三", "李四", "王五"), splitMultiValue("张三, 李四，王五"))
        assertEquals(listOf("A", "B", "C"), splitMultiValue("A、B；C"))
        assertEquals(listOf("same"), splitMultiValue("same, same"))
        assertEquals(emptyList<String>(), splitMultiValue("  ,，、;  "))
    }

    @Test
    fun eventLookupResolvesByIdFirstThenName() {
        val event = EventEntity(id = 7, name = "Trip", kind = "trip", fieldsJson = "{}")
        val lookup = EventLookup(listOf(event))

        assertEquals(listOf(7L), lookup.entitiesFor(setOf(7L), "Other").map { it.id })
        assertEquals(listOf(7L), lookup.entitiesFor(emptySet(), "Trip").map { it.id })
        assertTrue(lookup.entitiesFor(emptySet(), "Missing").isEmpty())
    }

    @Test
    fun sortedGroupsOrdersByPinyinAndKeepsUnknownLast() {
        val groups = listOf(
            "上海" to emptyList<ScannedPhoto>(),
            "北京" to emptyList<ScannedPhoto>(),
            "未知相机" to emptyList<ScannedPhoto>(),
        )

        val ascending = sortedGroups(GroupMode.Camera, groups, descending = false, events = emptyList())
        assertEquals(listOf("北京", "上海", "未知相机"), ascending.map { it.first })

        val descending = sortedGroups(GroupMode.Camera, groups, descending = true, events = emptyList())
        assertEquals(listOf("上海", "北京", "未知相机"), descending.map { it.first })
    }

    @Test
    fun duplicateEventNamesGetDistinctGroupKeys() {
        val lookup = EventLookup(
            listOf(
                EventEntity(
                    id = 9,
                    name = "无人生还",
                    kind = "show",
                    startedOn = "2023-09-29",
                ),
                EventEntity(
                    id = 60,
                    name = "无人生还",
                    kind = "show",
                    startedOn = "2026-08-21",
                ),
            ),
        )

        assertEquals(
            setOf("无人生还 · 2023-09-29", "无人生还 · 2026-08-21"),
            lookup.eventsByKey.keys,
        )
    }

    @Test
    fun uniqueEventNameKeepsOldGroupKey() {
        val lookup = EventLookup(
            listOf(EventEntity(id = 9, name = "雷雨", kind = "show")),
        )

        assertEquals(setOf("雷雨"), lookup.eventsByKey.keys)
    }
}
