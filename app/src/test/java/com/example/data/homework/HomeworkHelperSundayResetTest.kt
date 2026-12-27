package com.example.data.homework

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class HomeworkHelperSundayResetTest {

    private fun timeOf(year: Int, monthZeroBased: Int, day: Int, hour: Int = 12): Long {
        return Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, day, hour, 0, 0)
        }.timeInMillis
    }

    @Test
    fun sameWeekMonToSat_mapsToSamePreviousSunday_andDoesNotReset() {
        val mon = timeOf(2026, Calendar.DECEMBER, 14) // Monday
        val sat = timeOf(2026, Calendar.DECEMBER, 19) // Saturday
        val monKey = HomeworkHelper.getLatestSundayResetKey(mon)
        val satKey = HomeworkHelper.getLatestSundayResetKey(sat)

        assertEquals(monKey, satKey)
        assertFalse(HomeworkHelper.shouldResetCompletedLessons(monKey, sat))
    }

    @Test
    fun saturdayToSunday_triggersResetOnce() {
        val sat = timeOf(2026, Calendar.DECEMBER, 19, 23)
        val sunMorning = timeOf(2026, Calendar.DECEMBER, 20, 1)
        val sunEvening = timeOf(2026, Calendar.DECEMBER, 20, 19)

        val satKey = HomeworkHelper.getLatestSundayResetKey(sat)
        val sunKey = HomeworkHelper.getLatestSundayResetKey(sunMorning)

        assertNotEquals(satKey, sunKey)
        assertTrue(HomeworkHelper.shouldResetCompletedLessons(satKey, sunMorning))
        assertFalse(HomeworkHelper.shouldResetCompletedLessons(sunKey, sunEvening))
    }

    @Test
    fun missedSunday_resetsOnMonday() {
        val sat = timeOf(2026, Calendar.DECEMBER, 19)
        val mon = timeOf(2026, Calendar.DECEMBER, 21)
        val satKey = HomeworkHelper.getLatestSundayResetKey(sat)

        assertTrue(HomeworkHelper.shouldResetCompletedLessons(satKey, mon))
        assertEquals(
            HomeworkHelper.getLatestSundayResetKey(timeOf(2026, Calendar.DECEMBER, 20)),
            HomeworkHelper.getLatestSundayResetKey(mon)
        )
    }

    @Test
    fun firstLaunch_onlyResetsIfSunday() {
        val wed = timeOf(2026, Calendar.DECEMBER, 16)
        val sun = timeOf(2026, Calendar.DECEMBER, 20)

        assertFalse(HomeworkHelper.shouldResetCompletedLessons(null, wed))
        assertTrue(HomeworkHelper.shouldResetCompletedLessons(null, sun))
    }

    @Test
    fun yearRollover_producesDistinctKeys() {
        val dec27 = timeOf(2026, Calendar.DECEMBER, 27) // Sunday
        val jan4 = timeOf(2027, Calendar.JANUARY, 4)    // Monday after Sunday Jan 3
        val key1 = HomeworkHelper.getLatestSundayResetKey(dec27)
        val key2 = HomeworkHelper.getLatestSundayResetKey(jan4)

        assertNotEquals(key1, key2)
        assertTrue(HomeworkHelper.shouldResetCompletedLessons(key1, jan4))
    }
}
