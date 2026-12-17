package com.example

import com.example.data.model.DisplayMode
import com.example.ui.components.nextDisplayMode
import org.junit.Assert.assertEquals
import org.junit.Test

class DisplayModeNavigationTest {

    @Test
    fun displayModesContainsExactlySevenDistinctEntries() {
        assertEquals(7, DisplayMode.entries.size)
        assertEquals(7, DisplayMode.entries.map { it.name }.toSet().size)
    }

    @Test
    fun nextDisplayModeStepsForwardThroughAllSevenAndWraps() {
        var current = DisplayMode.NORMAL
        val visited = mutableListOf(current)
        repeat(6) {
            current = nextDisplayMode(current, 1)
            visited += current
        }
        assertEquals(DisplayMode.entries, visited)
        assertEquals(DisplayMode.NORMAL, nextDisplayMode(current, 1))
    }

    @Test
    fun nextDisplayModeWrapsBackwardFromNormalToIstirahat() {
        assertEquals(DisplayMode.ISTIRAHAT, nextDisplayMode(DisplayMode.NORMAL, -1))
        assertEquals(DisplayMode.PENGUMUMAN, nextDisplayMode(DisplayMode.NORMAL, -2))
    }

    @Test
    fun nextDisplayModeHandlesZeroAndLargeDeltas() {
        assertEquals(DisplayMode.JUMAT, nextDisplayMode(DisplayMode.JUMAT, 0))
        assertEquals(DisplayMode.AZAN, nextDisplayMode(DisplayMode.AZAN, 14))
        assertEquals(DisplayMode.PENGUMUMAN, nextDisplayMode(DisplayMode.NORMAL, -9))
    }

    @Test
    fun buildOrderedPrayerItemsInsertsSyuruqRightAfterSubuh() {
        val slots = listOf(
            com.example.data.model.PrayerTimeSlot(com.example.data.model.PrayerName.SUBUH, "04:32", 4, 32),
            com.example.data.model.PrayerTimeSlot(com.example.data.model.PrayerName.DZUHUR, "11:55", 11, 55, isNext = true),
            com.example.data.model.PrayerTimeSlot(com.example.data.model.PrayerName.ASHAR, "15:15", 15, 15),
            com.example.data.model.PrayerTimeSlot(com.example.data.model.PrayerName.MAGHRIB, "17:58", 17, 58),
            com.example.data.model.PrayerTimeSlot(com.example.data.model.PrayerName.ISYA, "19:10", 19, 10)
        )
        val ordered = com.example.ui.components.buildOrderedPrayerItems(slots, "05:49", showTerbit = true)
        assertEquals(6, ordered.size)
        assertEquals(
            com.example.ui.components.OrderedPrayerItem.Syuruq("05:49"),
            ordered[1]
        )
        assertEquals(
            com.example.data.model.PrayerName.DZUHUR,
            (ordered[2] as com.example.ui.components.OrderedPrayerItem.Prayer).slot.prayer
        )
    }

    @Test
    fun buildOrderedPrayerItemsOmitsSyuruqWhenDisabledOrBlankAndHandlesEmpty() {
        val slots = listOf(
            com.example.data.model.PrayerTimeSlot(com.example.data.model.PrayerName.SUBUH, "04:32", 4, 32),
            com.example.data.model.PrayerTimeSlot(com.example.data.model.PrayerName.DZUHUR, "11:55", 11, 55)
        )
        assertEquals(2, com.example.ui.components.buildOrderedPrayerItems(slots, "05:49", showTerbit = false).size)
        assertEquals(2, com.example.ui.components.buildOrderedPrayerItems(slots, "   ", showTerbit = true).size)
        assertEquals(0, com.example.ui.components.buildOrderedPrayerItems(emptyList(), "05:49", showTerbit = true).size)
    }

    @Test
    fun computePrayerWindowProgressHandlesMidWindowAndMidnightWrap() {
        val slots = listOf(
            com.example.data.model.PrayerTimeSlot(com.example.data.model.PrayerName.SUBUH, "04:00", 4, 0, isNext = true),
            com.example.data.model.PrayerTimeSlot(com.example.data.model.PrayerName.ISYA, "20:00", 20, 0)
        )
        // 20:00 -> 04:00 is 8 hours (28800s); 4 hours (14400s) remaining = 0.5f
        val progress = com.example.ui.components.computePrayerWindowProgress(slots, 14_400L)
        assertEquals(0.5f, progress!!, 0.001f)
        assertEquals(null, com.example.ui.components.computePrayerWindowProgress(emptyList(), 100L))
    }
}
