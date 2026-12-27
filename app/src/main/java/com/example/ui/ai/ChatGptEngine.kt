package com.example.ui.ai

import com.example.BuildConfig
import com.example.data.Lesson
import com.example.data.SchoolShift
import com.example.data.classroom.PersistentServerConfig
import com.example.ui.ScheduleViewModel
import com.example.ui.localization.AppL10nAi
import com.example.ui.localization.AppL10nServices
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class ChatGptEngine(
    private val onAddLesson: suspend (Lesson) -> Unit,
    private val onDeleteLesson: suspend (Lesson) -> Unit,
    private val onUpdateHomework: suspend (String, String) -> Boolean,
    private val onMarkHomeworkDone: suspend (String) -> Boolean,
    private val onClearSchedule: suspend () -> Unit
) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val daysMap: Map<String, Int> = buildMap {
        putAll(
            mapOf(
                "понедельник" to 1, "пн" to 1, "monday" to 1,
                "вторник" to 2, "вт" to 2, "tuesday" to 2,
                "среда" to 3, "среду" to 3, "ср" to 3, "wednesday" to 3,
                "четверг" to 4, "чт" to 4, "thursday" to 4,
                "пятница" to 5, "пятницу" to 5, "пт" to 5, "friday" to 5,
                "суббота" to 6, "субботу" to 6, "сб" to 6, "saturday" to 6,
                "воскресенье" to 7, "вс" to 7, "sunday" to 7
            )
        )
        for (lang in AppLanguage.entries) {
            for (day in 1..7) {
                put(Strings.dayName(day, lang).lowercase(), day)
            }
        }
    }

    private val tomorrowKeywords = listOf(
        "завтра", "tomorrow", "sabah"
    )

    private val addKeywords = listOf(
        "добавь", "создай", "поставь", "add lesson", "add ", "əlavə", "yarat"
    )

    private val deleteKeywords = listOf(
        "удали", "сотри", "delete lesson", "delete ", "remove lesson", "sil"
    )

    private val hwKeywords = listOf(
        "домашк", "д/з", "задай", "запиши", "homework", "tapşır", "ev tapşır"
    )

    private val hwDoneKeywords = listOf(
        "сделан", "выполнен", "готов", "done", "finish", "complete", "bitdi", "hazır", "tamamland"
    )

    suspend fun processQuery(
        prompt: String,
        allLessons: List<Lesson>,
        todayIso: Int,
        nowMinutes: Int,
        language: AppLanguage = AppLanguage.RU,
        history: List<ChatMessage> = emptyList()
    ): Pair<String, AssistantAction?> = withContext(Dispatchers.Default) {
        val trimmed = prompt.trim()
        val lower = trimmed.lowercase()

        // 1. AI-FIRST: Let Cloudflare Workers AI search live app data & reason naturally
        val cloudResult = queryOnlineAi(trimmed, allLessons, todayIso, nowMinutes, language, history)
        if (cloudResult is CloudAiResult.Success) {
            val (cleanText, actionJson) = extractHexAction(cloudResult.text)
            val executedAction = if (actionJson != null) {
                executeAiAction(actionJson, allLessons, todayIso)
            } else null
            val finalReply = cleanText.ifBlank { cloudResult.text.replace(HEX_ACTION_REGEX, "").trim() }
            return@withContext Pair(finalReply, executedAction)
        }

        // 2. OFFLINE FALLBACK ONLY (when Cloudflare AI isn't configured or network fails)
        if (addKeywords.any { lower.startsWith(it) }) {
            handleAddLessonCommand(trimmed, lower, todayIso, language)?.let { return@withContext it }
        }
        if (deleteKeywords.any { lower.startsWith(it) }) {
            handleDeleteLessonCommand(lower, allLessons, todayIso, language)?.let { return@withContext it }
        }
        if (hwKeywords.any { lower.contains(it) } &&
            listOf("добав", "задай", "запиш", "сделан", "выполнен", "готов", "set ", "add ", "mark ", "done", "finish", "complete", "yaz", "əlavə", "bitdi", "hazır", "tamamland").any { lower.contains(it) }
        ) {
            handleHomeworkCommand(trimmed, lower, allLessons, language)?.let { return@withContext it }
        }
        if (lower.contains("очисти расписание") || lower.contains("удали все уроки") ||
            lower.contains("сбрось расписание") || lower.contains("clear schedule") ||
            lower.contains("delete all lessons") || lower.contains("reset schedule") ||
            lower.contains("cədvəli təmizlə") || lower.contains("bütün dərsləri sil") ||
            lower.contains("cədvəli sıfırla")
        ) {
            onClearSchedule()
            return@withContext Pair(AppL10nAi.scheduleCleared(language), AssistantAction.ScheduleCleared)
        }
        if (lower.contains("озвучь") || lower.contains("скажи расписание") ||
            lower.contains("прочитай расписание") || lower.contains("сводка") ||
            lower.contains("speak schedule") || lower.contains("today summary") ||
            lower.contains("read schedule") || lower.contains("cədvəli oxu") ||
            lower.contains("günün xülasəsi") || lower.contains("bu günün cədvəlini de")
        ) {
            return@withContext Pair(generateTodaySummary(allLessons, todayIso, language), null)
        }
        if (isTodayScheduleQuery(lower)) {
            return@withContext Pair(formatDayScheduleOffline(allLessons, todayIso, language, isTomorrow = false), null)
        }
        if (isTomorrowScheduleQuery(lower)) {
            val tomorrowIso = if (todayIso >= 7) 1 else todayIso + 1
            return@withContext Pair(formatDayScheduleOffline(allLessons, tomorrowIso, language, isTomorrow = true), null)
        }
        matchSpecificDayScheduleQuery(lower)?.let { dayNum ->
            return@withContext Pair(formatDayScheduleOffline(allLessons, dayNum, language, isTomorrow = false), null)
        }
        if (isNextLessonQuery(lower)) {
            val todayLessons = allLessons.filter { it.dayOfWeek == todayIso }
                .sortedBy { ScheduleViewModel.parseMinutes(it.startTime) }
            var current: Lesson? = null
            var next: Lesson? = null
            var minsLeft = 0
            var minsToNext = 0
            for (l in todayLessons) {
                val s = ScheduleViewModel.parseMinutes(l.startTime)
                val e = ScheduleViewModel.parseMinutes(l.endTime)
                if (nowMinutes in s..e) {
                    current = l
                    minsLeft = e - nowMinutes
                    break
                } else if (s > nowMinutes && next == null) {
                    next = l
                    minsToNext = s - nowMinutes
                }
            }
            return@withContext when {
                current != null -> Pair(AppL10nAi.currentLessonMsg(current.subject, current.classroom.ifBlank { AppL10nAi.roomNotSpecified(language) }, minsLeft, language), null)
                next != null -> Pair(AppL10nAi.nextLessonMsg(next.subject, next.startTime, next.classroom.ifBlank { AppL10nAi.roomNotSpecified(language) }, minsToNext, language), null)
                else -> Pair(AppL10nAi.allLessonsCompletedToday(language), null)
            }
        }
        if (isHomeworkListQuery(lower)) {
            val hwLessons = allLessons.filter { it.homework.isNotBlank() }
            if (hwLessons.isEmpty()) return@withContext Pair(AppL10nAi.noHomeworkRecorded(language), null)
            val sb = StringBuilder(AppL10nAi.recordedHomeworkHeader(language))
            hwLessons.forEach { l ->
                val status = if (l.isHomeworkDone) AppL10nAi.hwDoneTag(language) else AppL10nAi.hwPendingTag(language)
                sb.append("• **${l.subject}**: ${l.homework} $status\n")
            }
            return@withContext Pair(sb.toString().trim(), null)
        }
        findStudyHelperAnswer(lower, language)?.let { return@withContext Pair(it, null) }

        val fallback = when (cloudResult) {
            is CloudAiResult.NotConfigured -> AppL10nAi.aiCloudMissingKeys(language)
            is CloudAiResult.Error -> when (cloudResult.httpCode) {
                401, 403 -> AppL10nAi.aiCloudAuthError(cloudResult.httpCode, language)
                429 -> AppL10nAi.aiCloudRateLimitError(language)
                else -> AppL10nAi.aiCloudRequestError(cloudResult.detail, language)
            }
            is CloudAiResult.Success -> cloudResult.text
        }
        return@withContext Pair(fallback, null)
    }

    private fun formatDayScheduleOffline(
        allLessons: List<Lesson>,
        dayIso: Int,
        language: AppLanguage,
        isTomorrow: Boolean
    ): String {
        val lessons = allLessons.filter { it.dayOfWeek == dayIso }
            .sortedBy { ScheduleViewModel.parseMinutes(it.startTime) }
        val dayName = Strings.dayName(dayIso, language)
        if (lessons.isEmpty()) {
            return if (isTomorrow) AppL10nAi.noLessonsTomorrow(dayName, language)
            else AppL10nAi.noLessonsOnDay(dayName, language)
        }
        val sb = StringBuilder(
            if (isTomorrow) AppL10nAi.tomorrowScheduleHeader(dayName, language)
            else AppL10nAi.dayScheduleHeader(dayName, language)
        )
        lessons.forEachIndexed { idx, lesson ->
            val cab = if (lesson.classroom.isNotBlank()) AppL10nAi.roomShortTag(lesson.classroom, language) else ""
            val hw = if (lesson.homework.isNotBlank()) AppL10nAi.hwTag(lesson.homework, language) else ""
            sb.append("${idx + 1}. **${lesson.subject}** ${lesson.startTime}–${lesson.endTime}$cab$hw\n")
        }
        return sb.toString().trim()
    }

    private suspend fun executeAiAction(
        actionJson: JSONObject,
        allLessons: List<Lesson>,
        todayIso: Int
    ): AssistantAction? {
        return try {
            when (actionJson.optString("action", "").lowercase()) {
                "add_lesson" -> {
                    val subject = actionJson.optString("subject", "").trim()
                    if (subject.isBlank()) return null
                    val day = actionJson.optInt("day", todayIso).coerceIn(1, 7)
                    val startRaw = actionJson.optString("start", "08:30").trim().ifBlank { "08:30" }
                    val startMin = ScheduleViewModel.parseMinutes(startRaw)
                    val endRaw = actionJson.optString("end", "").trim().ifBlank {
                        val e = startMin + 45
                        String.format("%02d:%02d", (e / 60) % 24, e % 60)
                    }
                    val colors = listOf("#4F46E5", "#06B6D4", "#10B981", "#F59E0B", "#8B5CF6", "#EC4899")
                    val lesson = Lesson(
                        subject = subject,
                        teacher = actionJson.optString("teacher", "").trim(),
                        classroom = actionJson.optString("classroom", "").trim(),
                        dayOfWeek = day,
                        startTime = startRaw,
                        endTime = endRaw,
                        type = actionJson.optString("type", "Урок").trim().ifBlank { "Урок" },
                        colorHex = colors.random()
                    )
                    onAddLesson(lesson)
                    AssistantAction.LessonAdded(lesson)
                }
                "delete_lesson" -> {
                    val subject = actionJson.optString("subject", "").trim()
                    if (subject.isBlank()) return null
                    val dayFilter = if (actionJson.has("day") && !actionJson.isNull("day")) {
                        actionJson.optInt("day", 0).takeIf { it in 1..7 }
                    } else null
                    val target = allLessons.firstOrNull {
                        it.subject.contains(subject, ignoreCase = true) && (dayFilter == null || it.dayOfWeek == dayFilter)
                    } ?: allLessons.firstOrNull {
                        it.subject.contains(subject, ignoreCase = true)
                    } ?: return null
                    onDeleteLesson(target)
                    AssistantAction.LessonDeleted(target)
                }
                "update_homework" -> {
                    val subject = actionJson.optString("subject", "").trim()
                    val homework = actionJson.optString("homework", "").trim()
                    if (subject.isBlank() || homework.isBlank()) return null
                    val targetSubject = allLessons.firstOrNull {
                        it.subject.equals(subject, ignoreCase = true) || it.subject.contains(subject, ignoreCase = true)
                    }?.subject ?: subject
                    val ok = onUpdateHomework(targetSubject, homework)
                    if (ok) AssistantAction.HomeworkUpdated(targetSubject, homework) else null
                }
                "mark_homework_done" -> {
                    val subject = actionJson.optString("subject", "").trim()
                    if (subject.isBlank()) return null
                    val targetSubject = allLessons.firstOrNull {
                        it.subject.equals(subject, ignoreCase = true) || it.subject.contains(subject, ignoreCase = true)
                    }?.subject ?: subject
                    val ok = onMarkHomeworkDone(targetSubject)
                    if (ok) AssistantAction.HomeworkCompleted(targetSubject) else null
                }
                "clear_schedule" -> {
                    onClearSchedule()
                    AssistantAction.ScheduleCleared
                }
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    internal fun isTodayScheduleQuery(lower: String): Boolean {
        val exact = setOf("сегодня", "уроки", "расписание", "today", "schedule", "bu gün", "bugün", "cədvəl", "dərslər")
        if (lower in exact) return true
        val hasToday = listOf("сегодня", "today", "bu gün", "bugün").any { lower.contains(it) }
        val hasScheduleWord = listOf(
            "урок", "расписан", "пар", "какие", "lesson", "class", "schedule",
            "dərs", "cədvəl", "hansı"
        ).any { lower.contains(it) }
        return hasToday && hasScheduleWord
    }

    internal fun isTomorrowScheduleQuery(lower: String): Boolean {
        if (tomorrowKeywords.any { lower == it }) return true
        val hasTomorrow = tomorrowKeywords.any { lower.contains(it) }
        val hasScheduleWord = listOf(
            "урок", "расписан", "пар", "занят", "какие", "lesson", "class", "schedule",
            "dərs", "cədvəl", "hansı"
        ).any { lower.contains(it) }
        return hasTomorrow && hasScheduleWord
    }

    private fun matchSpecificDayScheduleQuery(lower: String): Int? {
        if (addKeywords.any { lower.contains(it) } || deleteKeywords.any { lower.contains(it) }) return null
        val hasScheduleIntent = listOf(
            "урок", "расписан", "пар", "какие", "lesson", "class", "schedule",
            "dərs", "cədvəl", "hansı"
        ).any { lower.contains(it) }
        val tokens = lower.split(Regex("[^\\p{L}]+")).filter { it.isNotBlank() }.toSet()
        for ((name, dayNum) in daysMap) {
            val matched = if (name.length <= 3) name in tokens else lower.contains(name)
            if (matched && (lower == name || hasScheduleIntent)) {
                return dayNum
            }
        }
        return null
    }

    private fun isNextLessonQuery(lower: String): Boolean {
        return listOf(
            "следующий урок", "следующая пара", "что сейчас", "какая пара", "какой урок",
            "next lesson", "next class", "current lesson", "what's next",
            "növbəti dərs", "hazırda nə", "indi hansı dərs", "hansı dərs"
        ).any { lower.contains(it) }
    }

    private fun isHomeworkListQuery(lower: String): Boolean {
        return listOf(
            "что задано", "что мне задали", "какая домашка", "список дз", "мои долги", "долги по",
            "what's my homework", "what is my homework", "my homework", "homework list", "show homework",
            "nə tapşırılıb", "tapşırıq siyahısı", "ev tapşırığı siyahısı", "ev tapşırıqlarım"
        ).any { lower.contains(it) }
    }

    private suspend fun handleAddLessonCommand(
        prompt: String,
        lower: String,
        todayIso: Int,
        language: AppLanguage
    ): Pair<String, AssistantAction?>? {
        var targetDay = todayIso
        for ((name, dayNum) in daysMap) {
            if (name.length >= 2 && lower.contains(name)) {
                targetDay = dayNum
                break
            }
        }
        if (tomorrowKeywords.any { lower.contains(it) }) {
            targetDay = if (todayIso >= 7) 1 else todayIso + 1
        }

        val subjectRegex = Regex(
            "(?:добавь|создай|поставь|add lesson|add|əlavə et|əlavə|yarat)(?:\\s+урок|\\s+lesson|\\s+dərs(?:i|ini)?)?\\s+([\\p{L}0-9\\s]{2,25}?)(?:\\s+(?:в|на|on|at|room|кабинет|каб|otaq|saat|$))",
            RegexOption.IGNORE_CASE
        )
        val match = subjectRegex.find(prompt)
        var subject = match?.groups?.get(1)?.value?.trim() ?: ""

        subject = subject.replace(
            Regex("(понедельник|вторник|среду|четверг|пятницу|субботу|воскресенье|monday|tuesday|wednesday|thursday|friday|saturday|sunday|bazar ertəsi|çərşənbə axşamı|çərşənbə|cümə axşamı|cümə|şənbə|bazar|завтра|сегодня|tomorrow|today|sabah|bu gün|bugün)", RegexOption.IGNORE_CASE),
            ""
        ).trim()

        if (subject.isBlank()) {
            val words = prompt.split(" ")
            val cand = words.getOrNull(1) ?: words.getOrNull(2) ?: AppL10nServices.defaultLessonSubject(language)
            subject = cand.replaceFirstChar { it.uppercase() }
        } else {
            subject = subject.replaceFirstChar { it.uppercase() }
        }

        val timeRegex = Regex("(\\d{1,2}[:.]\\d{2})")
        val timeMatch = timeRegex.find(prompt)
        val startTime = if (timeMatch != null) {
            val raw = timeMatch.value.replace('.', ':')
            val parts = raw.split(":")
            val h = parts[0].padStart(2, '0')
            val m = parts[1]
            "$h:$m"
        } else {
            val bells = SchoolShift.getBellsForShift(SchoolShift.FIRST)
            bells.firstOrNull()?.start ?: "08:30"
        }

        val endMinutes = ScheduleViewModel.parseMinutes(startTime) + 45
        val endTime = String.format("%02d:%02d", endMinutes / 60, endMinutes % 60)

        val cabRegex = Regex("(?:каб(?:инет)?\\.?|room|rm\\.?|otaq|ot\\.?)\\s*(\\d+[\\p{L}]?)", RegexOption.IGNORE_CASE)
        val cabMatch = cabRegex.find(prompt)
        val classroom = cabMatch?.groups?.get(1)?.value?.trim() ?: ""

        val colors = listOf("#4F46E5", "#06B6D4", "#10B981", "#F59E0B", "#8B5CF6", "#EC4899")
        val newLesson = Lesson(
            subject = subject,
            teacher = "",
            classroom = classroom,
            dayOfWeek = targetDay,
            startTime = startTime,
            endTime = endTime,
            type = "Урок",
            colorHex = colors.random()
        )

        onAddLesson(newLesson)

        val dayName = Strings.dayName(targetDay, language)
        return Pair(
            AppL10nAi.lessonAddedMsg(subject, dayName, startTime, endTime, classroom, language),
            AssistantAction.LessonAdded(newLesson)
        )
    }

    private suspend fun handleDeleteLessonCommand(
        lower: String,
        allLessons: List<Lesson>,
        todayIso: Int,
        language: AppLanguage
    ): Pair<String, AssistantAction?>? {
        var targetDay = todayIso
        for ((name, dayNum) in daysMap) {
            if (name.length >= 2 && lower.contains(name)) {
                targetDay = dayNum
                break
            }
        }
        if (tomorrowKeywords.any { lower.contains(it) }) {
            targetDay = if (todayIso >= 7) 1 else todayIso + 1
        }

        val dayLessons = allLessons.filter { it.dayOfWeek == targetDay }
        val stripped = lower.replace(
            Regex("(удали|сотри|урок|delete|remove|lesson|sil|dərs|в|на|on|понедельник|вторник|среду|четверг|пятницу|субботу|воскресенье|monday|tuesday|wednesday|thursday|friday|saturday|sunday|bazar ertəsi|çərşənbə axşamı|çərşənbə|cümə axşamı|cümə|şənbə|bazar|завтра|сегодня|tomorrow|today|sabah|bu gün|bugün)"),
            ""
        ).trim()

        val toDelete = dayLessons.firstOrNull { lesson ->
            lower.contains(lesson.subject.lowercase()) ||
                (stripped.isNotEmpty() && lesson.subject.lowercase().contains(stripped))
        } ?: allLessons.firstOrNull { lesson ->
            lower.contains(lesson.subject.lowercase())
        }

        if (toDelete != null) {
            onDeleteLesson(toDelete)
            val dayName = Strings.dayName(toDelete.dayOfWeek, language)
            return Pair(
                AppL10nAi.lessonDeletedMsg(toDelete.subject, dayName, toDelete.startTime, language),
                AssistantAction.LessonDeleted(toDelete)
            )
        }

        return Pair(AppL10nAi.lessonNotFoundToDelete(language), null)
    }

    private suspend fun handleHomeworkCommand(
        prompt: String,
        lower: String,
        allLessons: List<Lesson>,
        language: AppLanguage
    ): Pair<String, AssistantAction?>? {
        if (hwDoneKeywords.any { lower.contains(it) }) {
            val target = allLessons.firstOrNull { lower.contains(it.subject.lowercase()) }
            if (target != null) {
                onMarkHomeworkDone(target.subject)
                return Pair(
                    AppL10nAi.hwMarkedDoneMsg(target.subject, language),
                    AssistantAction.HomeworkCompleted(target.subject)
                )
            }
        }

        val target = allLessons.firstOrNull { lower.contains(it.subject.lowercase()) }
        if (target != null) {
            val textParts = prompt.split(":", "-", "—", "задай", "запиши", "yaz", "tapşır")
            val hwText = if (textParts.size > 1) textParts.last().trim()
            else prompt.replace(Regex("(добавь|запиши|домашк[а-я]*|д/з|homework|əlavə|yaz|ev tapşır[\\p{L}]*|tapşırıq|по|${Regex.escape(target.subject)})", RegexOption.IGNORE_CASE), "").trim()

            if (hwText.isNotBlank()) {
                onUpdateHomework(target.subject, hwText)
                return Pair(
                    AppL10nAi.hwSavedMsg(target.subject, hwText, language),
                    AssistantAction.HomeworkUpdated(target.subject, hwText)
                )
            }
        }

        return null
    }

    private fun generateTodaySummary(
        allLessons: List<Lesson>,
        todayIso: Int,
        language: AppLanguage
    ): String {
        val today = allLessons.filter { it.dayOfWeek == todayIso }
            .sortedBy { ScheduleViewModel.parseMinutes(it.startTime) }
        val dayName = Strings.dayName(todayIso, language)
        if (today.isEmpty()) {
            return AppL10nAi.todaySummaryEmpty(dayName, language)
        }
        val sb = StringBuilder(AppL10nAi.todaySummaryIntro(dayName, today.size, language))
        today.forEachIndexed { i, l ->
            sb.append(AppL10nAi.todaySummaryItem(i + 1, l.subject, l.startTime, l.classroom, language))
        }
        val withHw = today.filter { it.homework.isNotBlank() && !it.isHomeworkDone }
        if (withHw.isNotEmpty()) {
            sb.append(AppL10nAi.todaySummaryHwNote(withHw.first().subject, withHw.first().homework, language))
        }
        return sb.toString()
    }

    private fun findStudyHelperAnswer(lower: String, language: AppLanguage): String? {
        return when {
            lower.contains("дискриминант") || lower.contains("discriminant") || lower.contains("diskriminant") ->
                AppL10nAi.studyDiscriminant(language)
            lower.contains("пифагор") || lower.contains("pythagor") || lower.contains("pifaqor") ->
                AppL10nAi.studyPythagoras(language)
            lower.contains("ньютон") || lower.contains("newton") || lower.contains("nyuton") ->
                AppL10nAi.studyNewton(language)
            lower.contains("закон ома") || lower.contains("ohm") || lower.contains("om qanun") ->
                AppL10nAi.studyOhm(language)
            lower.contains("-тся") || lower.contains("-ться") ->
                AppL10nAi.studyTsyaTsyas(language)
            lower.contains("сокращенного умножения") || lower.contains("фсу") || lower.contains("identit") || lower.contains("müxtəsər vurma") ->
                AppL10nAi.studyFsu(language)
            (lower.contains("подготов") && lower.contains("контрольн")) ||
                (lower.contains("exam") && lower.contains("tip")) ||
                (lower.contains("test") && lower.contains("prep")) ||
                (lower.contains("yoxlama") && lower.contains("hazırl")) ->
                AppL10nAi.studyExamTips(language)
            else -> null
        }
    }

    private suspend fun queryOnlineAi(
        prompt: String,
        allLessons: List<Lesson>,
        todayIso: Int,
        nowMinutes: Int,
        language: AppLanguage,
        history: List<ChatMessage>
    ): CloudAiResult = withContext(Dispatchers.IO) {
        val proxyUrl = HEX_AI_PROXY_URL.ifBlank {
            "${PersistentServerConfig.customServerBaseUrl()}/api/ai"
        }
        if (proxyUrl.isNotBlank()) {
            val proxyRes = queryCloudflareProxy(
                proxyUrl = proxyUrl,
                prompt = prompt,
                allLessons = allLessons,
                todayIso = todayIso,
                nowMinutes = nowMinutes,
                language = language,
                history = history
            )
            if (proxyRes is CloudAiResult.Success) {
                return@withContext proxyRes
            }
        }

        val cfAccountId = HexCloudVault.accountId().trim()
        val cfApiKey = HexCloudVault.apiKey().trim()
        val hasCloudflare = cfAccountId.isNotBlank() &&
            cfAccountId != CLOUDFLARE_ACCOUNT_PLACEHOLDER &&
            cfApiKey.isNotBlank() &&
            cfApiKey != CLOUDFLARE_KEY_PLACEHOLDER

        if (hasCloudflare) {
            return@withContext queryCloudflareWorkersAi(
                accountId = cfAccountId,
                apiKey = cfApiKey,
                prompt = prompt,
                allLessons = allLessons,
                todayIso = todayIso,
                nowMinutes = nowMinutes,
                language = language,
                history = history
            )
        }

        val geminiKey = BuildConfig.GEMINI_API_KEY.trim()
        if (geminiKey.isNotBlank() && geminiKey != "MY_GEMINI_API_KEY") {
            val geminiRes = queryGeminiFallback(geminiKey, prompt, allLessons, todayIso, nowMinutes, language)
            if (geminiRes is CloudAiResult.Success) return@withContext geminiRes
        }

        CloudAiResult.NotConfigured
    }

    private fun queryCloudflareWorkersAi(
        accountId: String,
        apiKey: String,
        prompt: String,
        allLessons: List<Lesson>,
        todayIso: Int,
        nowMinutes: Int,
        language: AppLanguage,
        history: List<ChatMessage>
    ): CloudAiResult {
        val messagesArray = JSONArray().apply {
            put(JSONObject().apply {
                put("role", "system")
                put("content", buildSystemInstruction(allLessons, todayIso, nowMinutes, language))
            })
            history.takeLast(10).forEach { msg ->
                val content = msg.text.trim()
                if (content.isNotBlank()) {
                    put(JSONObject().apply {
                        put("role", if (msg.sender == MessageSender.USER) "user" else "assistant")
                        put("content", content.take(1500))
                    })
                }
            }
            put(JSONObject().apply {
                put("role", "user")
                put("content", prompt)
            })
        }

        val payload = JSONObject().apply {
            put("messages", messagesArray)
            put("max_tokens", 1024)
            put("temperature", 0.4)
        }.toString()

        val mediaType = "application/json; charset=utf-8".toMediaType()
        var lastError: CloudAiResult.Error? = null

        for (model in CLOUDFLARE_MODELS) {
            try {
                val request = Request.Builder()
                    .url("https://api.cloudflare.com/client/v4/accounts/$accountId/ai/run/$model")
                    .header("Authorization", "Bearer $apiKey")
                    .header("Content-Type", "application/json")
                    .post(payload.toRequestBody(mediaType))
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    val respString = response.body?.string().orEmpty()
                    if (response.isSuccessful) {
                        val text = parseCloudflareResponse(respString)
                        if (!text.isNullOrBlank()) {
                            return CloudAiResult.Success(text)
                        }
                        val err = parseCloudflareError(respString) ?: "Empty response"
                        lastError = CloudAiResult.Error(response.code, err)
                    } else {
                        val err = parseCloudflareError(respString) ?: "HTTP ${response.code}"
                        if (response.code == 401 || response.code == 403 || response.code == 429) {
                            return CloudAiResult.Error(response.code, err)
                        }
                        lastError = CloudAiResult.Error(response.code, err)
                    }
                }
            } catch (e: Exception) {
                lastError = CloudAiResult.Error(0, e.localizedMessage ?: "Network error")
            }
        }

        return lastError ?: CloudAiResult.Error(0, "No response")
    }

    private fun queryCloudflareProxy(
        proxyUrl: String,
        prompt: String,
        allLessons: List<Lesson>,
        todayIso: Int,
        nowMinutes: Int,
        language: AppLanguage,
        history: List<ChatMessage>
    ): CloudAiResult {
        val messagesArray = JSONArray().apply {
            put(JSONObject().apply {
                put("role", "system")
                put("content", buildSystemInstruction(allLessons, todayIso, nowMinutes, language))
            })
            history.takeLast(10).forEach { msg ->
                val content = msg.text.trim()
                if (content.isNotBlank()) {
                    put(JSONObject().apply {
                        put("role", if (msg.sender == MessageSender.USER) "user" else "assistant")
                        put("content", content.take(1500))
                    })
                }
            }
            put(JSONObject().apply {
                put("role", "user")
                put("content", prompt)
            })
        }
        val payload = JSONObject().apply {
            put("messages", messagesArray)
            put("max_tokens", 1024)
            put("temperature", 0.4)
        }.toString()
        val mediaType = "application/json; charset=utf-8".toMediaType()
        return try {
            val request = Request.Builder()
                .url(proxyUrl)
                .header("Content-Type", "application/json")
                .post(payload.toRequestBody(mediaType))
                .build()
            httpClient.newCall(request).execute().use { response ->
                val respString = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val text = parseCloudflareResponse(respString)
                    if (!text.isNullOrBlank()) CloudAiResult.Success(text)
                    else CloudAiResult.Error(response.code, parseCloudflareError(respString) ?: "Empty response")
                } else {
                    CloudAiResult.Error(response.code, parseCloudflareError(respString) ?: "HTTP ${response.code}")
                }
            }
        } catch (e: Exception) {
            CloudAiResult.Error(0, e.localizedMessage ?: "Network error")
        }
    }

    private fun queryGeminiFallback(
        apiKey: String,
        prompt: String,
        allLessons: List<Lesson>,
        todayIso: Int,
        nowMinutes: Int,
        language: AppLanguage
    ): CloudAiResult {
        return try {
            val systemInstruction = buildSystemInstruction(allLessons, todayIso, nowMinutes, language)
            val jsonBody = JSONObject().apply {
                put("contents", JSONArray().put(JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                }))
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
                })
            }
            val mediaType = "application/json; charset=utf-8".toMediaType()
            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey")
                .post(jsonBody.toString().toRequestBody(mediaType))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val respString = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return CloudAiResult.Error(response.code, "HTTP ${response.code}")
                }
                val respJson = JSONObject(respString)
                val text = respJson.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                if (!text.isNullOrBlank()) CloudAiResult.Success(text.trim())
                else CloudAiResult.Error(response.code, "Empty response")
            }
        } catch (e: Exception) {
            CloudAiResult.Error(0, e.localizedMessage ?: "Network error")
        }
    }

    internal sealed class CloudAiResult {
        data class Success(val text: String) : CloudAiResult()
        data object NotConfigured : CloudAiResult()
        data class Error(val httpCode: Int, val detail: String) : CloudAiResult()
    }

    companion object {
        // Set to your deployed Cloudflare Worker URL (cloudflare-worker/worker.js) to remove all keys from the APK
        private const val HEX_AI_PROXY_URL = ""
        private const val CLOUDFLARE_ACCOUNT_PLACEHOLDER = "YOUR_CLOUDFLARE_ACCOUNT_ID"
        private const val CLOUDFLARE_KEY_PLACEHOLDER = "YOUR_CLOUDFLARE_API_KEY"
        private val HEX_ACTION_REGEX = Regex("\\[\\[HEX_ACTION:(\\{.*?\\})\\]\\]", setOf(RegexOption.DOT_MATCHES_ALL))
        private val CLOUDFLARE_MODELS = listOf(
            "@cf/meta/llama-3.3-70b-instruct-fp8-fast",
            "@cf/meta/llama-3.1-8b-instruct-fast"
        )

        private fun formatLessonLine(l: Lesson): String {
            val parts = mutableListOf("${l.startTime}-${l.endTime} ${l.subject}")
            if (l.type.isNotBlank() && l.type != "Урок") parts += "[${l.type}]"
            if (l.classroom.isNotBlank()) parts += "room=${l.classroom}"
            if (l.teacher.isNotBlank()) parts += "teacher=${l.teacher}"
            if (l.homework.isNotBlank()) {
                parts += "hw(${if (l.isHomeworkDone) "DONE" else "PENDING"})=\"${l.homework}\""
            }
            if (l.isControlWork) {
                parts += "TEST=\"${l.controlWorkTopic.ifBlank { "Control work" }}\""
            }
            if (l.note.isNotBlank()) parts += "note=\"${l.note}\""
            if (l.isCompleted) parts += "[completed]"
            return parts.joinToString(" | ")
        }

        internal fun buildSystemInstruction(
            allLessons: List<Lesson>,
            todayIso: Int,
            nowMinutes: Int,
            language: AppLanguage
        ): String {
            val tomorrowIso = if (todayIso >= 7) 1 else todayIso + 1
            val timeStr = String.format("%02d:%02d", (nowMinutes / 60) % 24, nowMinutes % 60)
            val todayName = Strings.dayName(todayIso, language)
            val tomorrowName = Strings.dayName(tomorrowIso, language)

            val todayLessons = allLessons.filter { it.dayOfWeek == todayIso }
                .sortedBy { ScheduleViewModel.parseMinutes(it.startTime) }
            val tomorrowLessons = allLessons.filter { it.dayOfWeek == tomorrowIso }
                .sortedBy { ScheduleViewModel.parseMinutes(it.startTime) }

            val currentLesson = todayLessons.firstOrNull {
                nowMinutes in ScheduleViewModel.parseMinutes(it.startTime)..ScheduleViewModel.parseMinutes(it.endTime)
            }
            val nextLesson = todayLessons.firstOrNull { ScheduleViewModel.parseMinutes(it.startTime) > nowMinutes }

            val statusLine = buildString {
                if (currentLesson != null) {
                    val left = ScheduleViewModel.parseMinutes(currentLesson.endTime) - nowMinutes
                    append("Current lesson: ${currentLesson.subject} (ends ${currentLesson.endTime}, $left min left). ")
                }
                if (nextLesson != null) {
                    val inMin = ScheduleViewModel.parseMinutes(nextLesson.startTime) - nowMinutes
                    append("Next lesson today: ${nextLesson.subject} at ${nextLesson.startTime} (in $inMin min).")
                } else if (currentLesson == null) {
                    append("No more lessons remaining today.")
                }
            }

            val weekBlock = if (allLessons.isEmpty()) {
                "EMPTY (no lessons added yet)."
            } else {
                (1..7).mapNotNull { day ->
                    val list = allLessons.filter { it.dayOfWeek == day }
                        .sortedBy { ScheduleViewModel.parseMinutes(it.startTime) }
                    if (list.isEmpty()) null
                    else "Day $day (${Strings.dayName(day, language)}):\n" +
                        list.joinToString("\n") { "  - ${formatLessonLine(it)}" }
                }.joinToString("\n")
            }

            val pendingHw = allLessons.filter { it.homework.isNotBlank() && !it.isHomeworkDone }
            val hwBlock = if (pendingHw.isEmpty()) "None"
            else pendingHw.joinToString("\n") { l ->
                "  - ${Strings.dayName(l.dayOfWeek, language)} / ${l.subject}: ${l.homework}"
            }

            val tests = allLessons.filter { it.isControlWork }
            val testsBlock = if (tests.isEmpty()) "None"
            else tests.joinToString("\n") { l ->
                "  - ${Strings.dayName(l.dayOfWeek, language)} ${l.startTime} / ${l.subject}: ${l.controlWorkTopic.ifBlank { "Test" }}"
            }

            return """
                You are Hex, the built-in AI assistant of the Tablics school schedule app.
                You have LIVE read/write access to the user's app database below.
                ALWAYS inspect the app data below to answer questions about today, tomorrow, any weekday, lessons, rooms, teachers, homework, notes, tests, or current/next class. Never invent lessons or homework that are not listed.

                LIVE APP CONTEXT:
                - Current time: $timeStr
                - Today: Day $todayIso ($todayName)
                - Tomorrow: Day $tomorrowIso ($tomorrowName)
                - Live status: $statusLine

                TODAY ($todayName):
                ${if (todayLessons.isEmpty()) "  - No lessons" else todayLessons.joinToString("\n") { "  - ${formatLessonLine(it)}" }}

                TOMORROW ($tomorrowName):
                ${if (tomorrowLessons.isEmpty()) "  - No lessons" else tomorrowLessons.joinToString("\n") { "  - ${formatLessonLine(it)}" }}

                PENDING HOMEWORK:
                $hwBlock

                UPCOMING TESTS / CONTROL WORKS:
                $testsBlock

                FULL WEEKLY SCHEDULE:
                $weekBlock

                ACTIONS:
                Only when the user explicitly asks to change the schedule or homework, append ONE single line at the very end in this exact format:
                [[HEX_ACTION:{"action":"add_lesson","subject":"...","day":1,"start":"09:00","end":"09:45","classroom":"","teacher":"","type":"Урок"}]]
                OR {"action":"delete_lesson","subject":"...","day":1}
                OR {"action":"update_homework","subject":"...","homework":"..."}
                OR {"action":"mark_homework_done","subject":"..."}
                OR {"action":"clear_schedule"}
                Do NOT include [[HEX_ACTION:...]] for normal questions.

                RESPONSE RULES:
                - Always respond strictly in ${language.displayName}.
                - Be concise, accurate, friendly, and format lists clearly with **bold** subject names.
            """.trimIndent()
        }

        internal fun extractHexAction(rawReply: String): Pair<String, JSONObject?> {
            val match = HEX_ACTION_REGEX.find(rawReply) ?: return rawReply.trim() to null
            val jsonObj = try {
                JSONObject(match.groupValues[1])
            } catch (_: Exception) {
                null
            }
            val cleaned = rawReply.replace(match.value, "").trim()
            return cleaned to jsonObj
        }

        internal fun parseCloudflareResponse(rawBody: String): String? {
            if (rawBody.isBlank()) return null
            return try {
                val root = JSONObject(rawBody)
                if (root.has("success") && !root.optBoolean("success", true)) return null
                val result = root.optJSONObject("result")
                val nativeText = result?.optString("response", "").orEmpty().trim()
                if (nativeText.isNotEmpty()) return nativeText
                val openAiText = result?.optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content", "")
                    .orEmpty()
                    .trim()
                if (openAiText.isNotEmpty()) return openAiText
                val topLevelOpenAi = root.optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content", "")
                    .orEmpty()
                    .trim()
                topLevelOpenAi.ifEmpty { null }
            } catch (_: Exception) {
                null
            }
        }

        internal fun parseCloudflareError(rawBody: String): String? {
            if (rawBody.isBlank()) return null
            return try {
                val root = JSONObject(rawBody)
                val firstErr = root.optJSONArray("errors")?.optJSONObject(0)
                val msg = firstErr?.optString("message", "").orEmpty().trim()
                if (msg.isNotEmpty()) msg else null
            } catch (_: Exception) {
                null
            }
        }
    }
}
