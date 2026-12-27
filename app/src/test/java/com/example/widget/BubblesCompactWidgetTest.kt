package com.example.widget

import com.example.data.Lesson
import com.example.ui.localization.AppL10nServices
import com.example.ui.localization.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Test

class BubblesCompactWidgetTest {

    private fun lesson(subject: String, start: String, end: String) = Lesson(
        subject = subject,
        dayOfWeek = 1,
        startTime = start,
        endTime = end
    )

    @Test
    fun runningLessonShowsRemainingMinutesAndZeroAtEndBoundary() {
        val lessons = listOf(
            lesson("Алгебра", "09:00", "09:45"),
            lesson("Физика", "10:00", "10:45")
        )

        val mid = BubblesCompactWidgetProvider.computeCompactWidgetState(lessons, 9 * 60 + 30)
        assertEquals(CompactWidgetState.Running("Алгебра", 15), mid)

        val endBoundary = BubblesCompactWidgetProvider.computeCompactWidgetState(lessons, 9 * 60 + 45)
        assertEquals(CompactWidgetState.Running("Алгебра", 0), endBoundary)
    }

    @Test
    fun backToBackLessonsSwitchToNextLessonImmediately() {
        val lessons = listOf(
            lesson("История", "10:00", "10:45"),
            lesson("Химия", "09:15", "10:00")
        )

        val switchState = BubblesCompactWidgetProvider.computeCompactWidgetState(lessons, 10 * 60)
        assertEquals(CompactWidgetState.Running("История", 45), switchState)
    }

    @Test
    fun breakReturnedBeforeNextLesson() {
        val lessons = listOf(
            lesson("Алгебра", "09:00", "09:45"),
            lesson("Физика", "10:00", "10:45")
        )

        val between = BubblesCompactWidgetProvider.computeCompactWidgetState(lessons, 9 * 60 + 50)
        assertEquals(CompactWidgetState.Break("Физика", "10:00"), between)

        val beforeFirst = BubblesCompactWidgetProvider.computeCompactWidgetState(lessons, 8 * 60 + 30)
        assertEquals(CompactWidgetState.Break("Алгебра", "09:00"), beforeFirst)
    }

    @Test
    fun restReturnedAfterAllLessonsOrWhenEmpty() {
        val lessons = listOf(lesson("Алгебра", "09:00", "09:45"))

        val afterAll = BubblesCompactWidgetProvider.computeCompactWidgetState(lessons, 15 * 60)
        assertEquals(CompactWidgetState.Rest, afterAll)

        val empty = BubblesCompactWidgetProvider.computeCompactWidgetState(emptyList(), 10 * 60)
        assertEquals(CompactWidgetState.Rest, empty)
    }

    @Test
    fun invalidTimesAreIgnored() {
        val lessons = listOf(lesson("Bad", "", "bad"))
        val state = BubblesCompactWidgetProvider.computeCompactWidgetState(lessons, 0)
        assertEquals(CompactWidgetState.Rest, state)
    }

    @Test
    fun russianRemainingPluralizationMatchesExpectedForms() {
        assertEquals("Осталось 0 минут", AppL10nServices.widgetBubblesRemaining(0, AppLanguage.RU))
        assertEquals("Осталась 1 минута", AppL10nServices.widgetBubblesRemaining(1, AppLanguage.RU))
        assertEquals("Осталось 2 минуты", AppL10nServices.widgetBubblesRemaining(2, AppLanguage.RU))
        assertEquals("Осталось 5 минут", AppL10nServices.widgetBubblesRemaining(5, AppLanguage.RU))
        assertEquals("Осталось 11 минут", AppL10nServices.widgetBubblesRemaining(11, AppLanguage.RU))
        assertEquals("Осталось 14 минут", AppL10nServices.widgetBubblesRemaining(14, AppLanguage.RU))
        assertEquals("Осталась 21 минута", AppL10nServices.widgetBubblesRemaining(21, AppLanguage.RU))
        assertEquals("Осталось 22 минуты", AppL10nServices.widgetBubblesRemaining(22, AppLanguage.RU))
        assertEquals("Перерыв", AppL10nServices.widgetBubblesBreak(AppLanguage.RU))
        assertEquals("Отдыхайте", AppL10nServices.widgetBubblesRest(AppLanguage.RU))
    }
}
