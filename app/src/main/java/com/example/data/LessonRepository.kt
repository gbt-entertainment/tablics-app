package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class LessonRepository(
    private val lessonDao: LessonDao,
    private val templateDao: LessonTemplateDao,
    private val context: Context
) {

    val allLessons: Flow<List<Lesson>> = lessonDao.getAllLessons()
    val allTemplates: Flow<List<LessonTemplate>> = templateDao.getAllTemplates()

    fun getLessonsForDay(dayOfWeek: Int): Flow<List<Lesson>> =
        lessonDao.getLessonsForDay(dayOfWeek)

    suspend fun getLessonById(id: Long): Lesson? = withContext(Dispatchers.IO) {
        lessonDao.getLessonById(id)
    }

    suspend fun getLessonsSync(): List<Lesson> = withContext(Dispatchers.IO) {
        lessonDao.getLessonsSync()
    }

    suspend fun getLessonsForDaySync(dayOfWeek: Int): List<Lesson> = withContext(Dispatchers.IO) {
        lessonDao.getLessonsForDaySync(dayOfWeek)
    }

    suspend fun insert(lesson: Lesson): Long = withContext(Dispatchers.IO) {
        lessonDao.insert(lesson)
    }

    suspend fun insertAll(lessons: List<Lesson>) = withContext(Dispatchers.IO) {
        lessonDao.insertAll(lessons)
    }

    suspend fun update(lesson: Lesson) = withContext(Dispatchers.IO) {
        lessonDao.update(lesson)
    }

    suspend fun delete(lesson: Lesson) = withContext(Dispatchers.IO) {
        lessonDao.delete(lesson)
    }

    suspend fun deleteById(id: Long) = withContext(Dispatchers.IO) {
        lessonDao.deleteById(id)
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        lessonDao.deleteAll()
    }

    suspend fun replaceAll(lessons: List<Lesson>) = withContext(Dispatchers.IO) {
        lessonDao.deleteAll()
        lessonDao.insertAll(lessons)
    }

    suspend fun resetAllCompleted(): Int = withContext(Dispatchers.IO) {
        lessonDao.resetAllCompleted()
    }

    // --- TEMPLATES ---
    suspend fun getTemplatesSync(): List<LessonTemplate> = withContext(Dispatchers.IO) {
        templateDao.getAllTemplatesSync()
    }

    suspend fun insertTemplate(template: LessonTemplate): Long = withContext(Dispatchers.IO) {
        templateDao.insertTemplate(template)
    }

    suspend fun insertTemplates(templates: List<LessonTemplate>) = withContext(Dispatchers.IO) {
        templateDao.insertTemplates(templates)
    }

    suspend fun replaceTemplates(templates: List<LessonTemplate>) = withContext(Dispatchers.IO) {
        templateDao.clearAllTemplates()
        if (templates.isNotEmpty()) {
            templateDao.insertTemplates(templates)
        }
    }

    suspend fun deleteTemplate(template: LessonTemplate) = withContext(Dispatchers.IO) {
        templateDao.deleteTemplate(template)
    }

    suspend fun clearTemplates() = withContext(Dispatchers.IO) {
        templateDao.clearAllTemplates()
    }

    /**
     * Converts current lessons (and optionally templates) to a JSON payload for Cloud Storage sync.
     */
    fun exportToJson(
        lessons: List<Lesson>,
        templates: List<LessonTemplate> = emptyList()
    ): String {
        val root = JSONObject()
        root.put("app", "Tablics")
        root.put("version", 3)
        root.put("timestamp", System.currentTimeMillis())

        val array = JSONArray()
        for (lesson in lessons) {
            val obj = JSONObject()
            obj.put("subject", lesson.subject)
            obj.put("teacher", lesson.teacher)
            obj.put("classroom", lesson.classroom)
            obj.put("dayOfWeek", lesson.dayOfWeek)
            obj.put("startTime", lesson.startTime)
            obj.put("endTime", lesson.endTime)
            obj.put("type", lesson.type)
            obj.put("colorHex", lesson.colorHex)
            obj.put("homework", lesson.homework)
            obj.put("isHomeworkDone", lesson.isHomeworkDone)
            obj.put("homeworkUpdatedAt", lesson.homeworkUpdatedAt)
            obj.put("isControlWork", lesson.isControlWork)
            obj.put("controlWorkTopic", lesson.controlWorkTopic)
            obj.put("note", lesson.note)
            obj.put("iconName", lesson.iconName)
            obj.put("weekType", lesson.weekType)
            obj.put("isCompleted", lesson.isCompleted)
            array.put(obj)
        }
        root.put("lessons", array)

        if (templates.isNotEmpty()) {
            root.put("templates", templatesToJsonArray(templates))
        }
        return root.toString()
    }

    fun templatesToJsonArray(templates: List<LessonTemplate>): JSONArray {
        val arr = JSONArray()
        for (t in templates) {
            arr.put(JSONObject().apply {
                put("subject", t.subject)
                put("teacher", t.teacher)
                put("classroom", t.classroom)
                put("type", t.type)
                put("colorHex", t.colorHex)
                put("iconName", t.iconName)
            })
        }
        return arr
    }

    fun parseTemplatesFromJson(jsonString: String): List<LessonTemplate> {
        if (jsonString.isBlank()) return emptyList()
        return try {
            val root = JSONObject(jsonString)
            val arr = when {
                root.has("templates") -> root.optJSONArray("templates")
                root.has("data") && root.getJSONObject("data").has("templates") ->
                    root.getJSONObject("data").optJSONArray("templates")
                else -> null
            } ?: return emptyList()
            parseTemplatesArray(arr)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun parseTemplatesArray(arr: JSONArray): List<LessonTemplate> {
        val out = mutableListOf<LessonTemplate>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val subject = obj.optString("subject", "").trim()
            if (subject.isBlank()) continue
            out.add(
                LessonTemplate(
                    id = 0,
                    subject = subject,
                    teacher = obj.optString("teacher", ""),
                    classroom = obj.optString("classroom", ""),
                    type = obj.optString("type", "Урок"),
                    colorHex = obj.optString("colorHex", "#4F46E5"),
                    iconName = obj.optString("iconName", "book")
                )
            )
        }
        return out
    }

    /**
     * Parses a JSON string and extracts lessons.
     */
    fun parseFromJson(jsonString: String): List<Lesson> {
        if (jsonString.isBlank()) return emptyList()
        val result = mutableListOf<Lesson>()
        val root = JSONObject(jsonString)
        val array = if (root.has("lessons")) {
            root.getJSONArray("lessons")
        } else if (root.has("data") && root.getJSONObject("data").has("lessons")) {
            root.getJSONObject("data").getJSONArray("lessons")
        } else {
            JSONArray()
        }

        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            result.add(
                Lesson(
                    id = 0,
                    subject = obj.optString("subject", "Class"),
                    teacher = obj.optString("teacher", ""),
                    classroom = obj.optString("classroom", ""),
                    dayOfWeek = obj.optInt("dayOfWeek", 1),
                    startTime = obj.optString("startTime", "08:30"),
                    endTime = obj.optString("endTime", "09:15"),
                    type = obj.optString("type", "Урок"),
                    colorHex = obj.optString("colorHex", "#4F46E5"),
                    homework = obj.optString("homework", ""),
                    isHomeworkDone = obj.optBoolean("isHomeworkDone", false),
                    homeworkUpdatedAt = obj.optLong("homeworkUpdatedAt", 0L),
                    isControlWork = obj.optBoolean("isControlWork", false),
                    controlWorkTopic = obj.optString("controlWorkTopic", ""),
                    note = obj.optString("note", ""),
                    iconName = obj.optString("iconName", "book"),
                    weekType = obj.optInt("weekType", 0),
                    isCompleted = obj.optBoolean("isCompleted", false)
                )
            )
        }
        return result
    }
}
