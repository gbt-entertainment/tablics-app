package com.example

import com.example.data.Lesson
import com.example.data.csv.CsvHelper
import com.example.notification.NotificationHelper
import com.example.ui.ScheduleViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun parseMinutes_isCorrect() {
        val minutes = ScheduleViewModel.parseMinutes("08:30")
        assertEquals(8 * 60 + 30, minutes)
    }

    @Test
    fun nextTriggerTime_isFuture() {
        val trigger = NotificationHelper.computeNextTriggerTime(1, "12:00", 10)
        assertTrue(trigger > 0)
    }

    @Test
    fun csvExportAndImport_isCorrect() {
        val originalLessons = listOf(
            Lesson(
                id = 1,
                subject = "Calculus, Linear Algebra",
                teacher = "Dr. Euler",
                classroom = "Hall A",
                dayOfWeek = 2,
                startTime = "09:00",
                endTime = "10:30",
                type = "Lecture",
                colorHex = "#4F46E5",
                homework = "Section 3.4, problems 1-8",
                isHomeworkDone = true,
                note = "Bring textbook"
            )
        )

        val csvString = CsvHelper.exportToCsv(originalLessons)
        assertTrue(csvString.contains("Calculus"))
        assertTrue(csvString.contains("Dr. Euler"))
        assertTrue(csvString.contains("Section 3.4"))

        val parsed = CsvHelper.parseFromCsv(csvString)
        assertEquals(1, parsed.size)
        val l = parsed[0]
        assertEquals("Calculus, Linear Algebra", l.subject)
        assertEquals("Dr. Euler", l.teacher)
        assertEquals(2, l.dayOfWeek)
        assertEquals("09:00", l.startTime)
        assertEquals("10:30", l.endTime)
        assertEquals("Section 3.4, problems 1-8", l.homework)
        assertTrue(l.isHomeworkDone)
    }

    @Test
    fun bellOffsetShiftTime_isExact() {
        // User explicit requirement: "Например: 10:25 стал 10:22 и все другие времени"
        val shifted1025 = com.example.data.SchoolShift.shiftTime("10:25", -3)
        assertEquals("10:22", shifted1025)

        val shifted0830 = com.example.data.SchoolShift.shiftTime("08:30", -3)
        assertEquals("08:27", shifted0830)

        val shifted0925 = com.example.data.SchoolShift.shiftTime("09:25", -3)
        assertEquals("09:22", shifted0925)

        val shiftedLater = com.example.data.SchoolShift.shiftTime("10:25", 5)
        assertEquals("10:30", shiftedLater)

        val shiftedEarlier5 = com.example.data.SchoolShift.shiftTime("10:25", -5)
        assertEquals("10:20", shiftedEarlier5)
    }

}
