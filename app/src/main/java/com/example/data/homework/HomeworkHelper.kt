package com.example.data.homework

import com.example.data.Lesson
import java.util.Calendar

object HomeworkHelper {

    /**
     * Determines whether homework for a lesson has expired.
     * USER REQUIREMENT:
     * "сбрасывай их в воскресенье 23:59, точнее, д/з которые написаны в любой день недели
     * сбрасывалось в конце недели."
     * Any homework written or updated in a given calendar week expires at Sunday 23:59:59.999
     * of that same week.
     */
    fun isLessonHomeworkExpired(lesson: Lesson, now: Long = System.currentTimeMillis()): Boolean {
        if (lesson.homework.isBlank() || lesson.homeworkUpdatedAt <= 0L) return false
        val endOfWeek = getEndOfWeekTimestamp(lesson.homeworkUpdatedAt)
        return now > endOfWeek
    }

    /**
     * Determines whether homework set at [updatedAt] has expired at the end of its week (Sunday 23:59).
     */
    fun isHomeworkExpired(updatedAt: Long, now: Long = System.currentTimeMillis()): Boolean {
        if (updatedAt <= 0L) return false
        val endOfWeek = getEndOfWeekTimestamp(updatedAt)
        return now > endOfWeek
    }

    /**
     * Calculates the end-of-week timestamp (Sunday 23:59:59.999) for a given epoch millis.
     * ISO standard: Monday is day 1, Sunday is day 7.
     */
    fun getEndOfWeekTimestamp(timestamp: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val dayOfWeek = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
        val daysUntilSunday = 7 - dayOfWeek
        val sundayCal = Calendar.getInstance().apply {
            timeInMillis = timestamp
            add(Calendar.DAY_OF_YEAR, daysUntilSunday)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return sundayCal.timeInMillis
    }

    /**
     * Calculates the exact epoch millis of the upcoming Sunday 23:59:59.
     */
    fun getNextSundayResetTriggerTime(now: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val dayOfWeek = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
        val daysUntilSunday = 7 - dayOfWeek
        val sundayCal = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, daysUntilSunday)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 0)
        }
        if (sundayCal.timeInMillis <= now) {
            // Already past this Sunday 23:59, schedule for next Sunday
            sundayCal.add(Calendar.DAY_OF_YEAR, 7)
        }
        return sundayCal.timeInMillis
    }

    /**
     * Legacy helper kept for backward compatibility if called from alarms,
     * routes to weekly Sunday reset.
     */
    fun getNext3AmTriggerTime(): Long = getNextSundayResetTriggerTime()

    /**
     * Returns pending homework list for reminders.
     * Only reminds about homework for the upcoming school day (tomorrow or next school day).
     * Lessons scheduled for 2, 3, or more days later are NOT warned today with other homework.
     */
    fun getPendingHomeworkForUpcomingDay(
        lessons: List<Lesson>,
        currentDayOfWeek: Int,
        now: Long = System.currentTimeMillis()
    ): List<Pair<String, String>> {
        val daysWithLessons = lessons.map { it.dayOfWeek }.distinct()
        if (daysWithLessons.isEmpty()) return emptyList()

        val tomorrow = if (currentDayOfWeek == 7) 1 else currentDayOfWeek + 1

        val targetDay = if (tomorrow in daysWithLessons) {
            tomorrow
        } else {
            (1..6).map { offset -> ((currentDayOfWeek - 1 + offset) % 7) + 1 }
                .firstOrNull { it in daysWithLessons } ?: tomorrow
        }

        return lessons
            .filter { it.dayOfWeek == targetDay }
            .filter { it.homework.isNotBlank() && !it.isHomeworkDone && !isLessonHomeworkExpired(it, now) }
            .map { it.subject to it.homework }
    }

    fun getPendingHomeworkSummary(lessons: List<Lesson>): List<Pair<String, String>> {
        val today = com.example.ui.ScheduleViewModel.getTodayIsoDay()
        return getPendingHomeworkForUpcomingDay(lessons, today)
    }

    const val PREF_LAST_COMPLETED_RESET_KEY = "last_completed_reset_sunday_key"

    /**
     * Returns a stable key (e.g. "2026-354") representing the most recent Sunday (inclusive of today).
     * Mon..Sat map to the previous Sunday; Sunday maps to itself.
     */
    fun getLatestSundayResetKey(now: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val daysSinceSunday = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SUNDAY -> 0
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            else -> 0
        }
        cal.add(Calendar.DAY_OF_YEAR, -daysSinceSunday)
        val year = cal.get(Calendar.YEAR)
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        return "%04d-%03d".format(year, dayOfYear)
    }

    /**
     * True when all attended/completed lesson checkmarks should be reset right now.
     * - On first launch without a stored key: resets only if today is Sunday; on Mon..Sat callers just save the key.
     * - On subsequent runs: resets whenever the most recent Sunday key advances past [lastSavedKey].
     */
    fun shouldResetCompletedLessons(
        lastSavedKey: String?,
        now: Long = System.currentTimeMillis()
    ): Boolean {
        val currentKey = getLatestSundayResetKey(now)
        if (lastSavedKey.isNullOrBlank()) {
            val cal = Calendar.getInstance().apply { timeInMillis = now }
            return cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
        }
        return lastSavedKey != currentKey
    }
}
