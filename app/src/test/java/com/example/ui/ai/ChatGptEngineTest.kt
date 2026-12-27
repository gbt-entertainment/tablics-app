package com.example.ui.ai

import com.example.data.Lesson
import com.example.ui.localization.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [34])
class ChatGptEngineTest {

    private fun newEngine() = ChatGptEngine(
        onAddLesson = {},
        onDeleteLesson = {},
        onUpdateHomework = { _, _ -> false },
        onMarkHomeworkDone = { false },
        onClearSchedule = {}
    )

    @Test
    fun parseCloudflareResponse_parsesNativeResultResponse() {
        val raw = """{"result":{"response":"Привет! Чем помочь?"},"success":true,"errors":[],"messages":[]}"""
        assertEquals("Привет! Чем помочь?", ChatGptEngine.parseCloudflareResponse(raw))
    }

    @Test
    fun parseCloudflareResponse_parsesOpenAiCompatibleChoices() {
        val raw = """{"result":{"choices":[{"message":{"role":"assistant","content":"Answer 42"}}]},"success":true}"""
        assertEquals("Answer 42", ChatGptEngine.parseCloudflareResponse(raw))
    }

    @Test
    fun parseCloudflareResponse_returnsNullOnFailureEnvelope() {
        val raw = """{"success":false,"errors":[{"code":10000,"message":"Authentication error"}]}"""
        assertNull(ChatGptEngine.parseCloudflareResponse(raw))
        assertEquals("Authentication error", ChatGptEngine.parseCloudflareError(raw))
    }

    @Test
    fun scheduleIntentMatchers_doNotHijackGeneralQuestions() {
        val engine = newEngine()
        assertFalse(engine.isTodayScheduleQuery("какая сегодня погода?"))
        assertFalse(engine.isTodayScheduleQuery("what happened today in history"))
        assertTrue(engine.isTodayScheduleQuery("какие уроки сегодня"))
        assertTrue(engine.isTodayScheduleQuery("today"))
        assertTrue(engine.isTomorrowScheduleQuery("расписание на завтра"))
        assertFalse(engine.isTomorrowScheduleQuery("будет ли завтра дождь?"))
    }

    @Test
    fun buildSystemInstruction_includesTomorrowLessonsHomeworkAndTests() {
        val lessons = listOf(
            Lesson(
                subject = "Алгебра",
                teacher = "Иванова",
                classroom = "204",
                dayOfWeek = 1,
                startTime = "08:30",
                endTime = "09:15"
            ),
            Lesson(
                subject = "Физика",
                teacher = "Петров",
                classroom = "305",
                dayOfWeek = 2,
                startTime = "10:00",
                endTime = "10:45",
                homework = "§12 упр. 4",
                isHomeworkDone = false,
                isControlWork = true,
                controlWorkTopic = "Законы Ньютона",
                note = "Взять линейку"
            )
        )
        val prompt = ChatGptEngine.buildSystemInstruction(
            allLessons = lessons,
            todayIso = 1,
            nowMinutes = 9 * 60 + 30,
            language = AppLanguage.RU
        )
        assertTrue(prompt.contains("TOMORROW (Вторник):"))
        assertTrue(prompt.contains("Физика"))
        assertTrue(prompt.contains("room=305"))
        assertTrue(prompt.contains("teacher=Петров"))
        assertTrue(prompt.contains("""hw(PENDING)="§12 упр. 4""""))
        assertTrue(prompt.contains("""TEST="Законы Ньютона""""))
        assertTrue(prompt.contains("""note="Взять линейку""""))
        assertTrue(prompt.contains("PENDING HOMEWORK:"))
        assertTrue(prompt.contains("UPCOMING TESTS / CONTROL WORKS:"))
    }

    @Test
    fun extractHexAction_stripsActionTagAndParsesJson() {
        val withAction = """Добавил **Физику** на вторник в 10:00.
[[HEX_ACTION:{"action":"add_lesson","subject":"Физика","day":2,"start":"10:00","end":"10:45"}]]"""
        val (clean, json) = ChatGptEngine.extractHexAction(withAction)
        assertEquals("Добавил **Физику** на вторник в 10:00.", clean)
        assertNotNull(json)
        assertEquals("add_lesson", json?.optString("action"))
        assertEquals("Физика", json?.optString("subject"))
        assertEquals(2, json?.optInt("day"))

        val plain = "Завтра у вас **Физика** в 10:00, кабинет 305."
        val (plainClean, plainJson) = ChatGptEngine.extractHexAction(plain)
        assertEquals(plain, plainClean)
        assertNull(plainJson)

        val broken = "Готово.\n[[HEX_ACTION:{bad json}]]"
        val (brokenClean, brokenJson) = ChatGptEngine.extractHexAction(broken)
        assertEquals("Готово.", brokenClean)
        assertNull(brokenJson)
    }
}
