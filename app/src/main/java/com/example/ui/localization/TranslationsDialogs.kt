package com.example.ui.localization

object AppL10nDialogs {

    fun idCardEditPhoto(hasPhoto: Boolean, lang: AppLanguage) = if (hasPhoto) {
        loc(lang, en = "Change photo", az = "Şəkli dəyiş", ru = "Сменить фото")
    } else {
        loc(lang, en = "Add photo", az = "Şəkil əlavə et", ru = "Добавить фото")
    }

    fun idCardNameBtn(lang: AppLanguage) = loc(
        lang,
        en = "Edit Name", az = "Adı dəyiş", ru = "Имя"
    )

    fun localizeLessonType(rawType: String, lang: AppLanguage): String {
        val norm = rawType.trim().lowercase()
        return when {
            norm.startsWith("урок") || norm == "lesson" ->
                loc(lang, en = "Lesson", az = "Dərs", ru = "Урок")
            norm.startsWith("лекц") || norm == "lecture" ->
                loc(lang, en = "Lecture", az = "Mühazirə", ru = "Лекция")
            norm.startsWith("практ") || norm == "practice" ->
                loc(lang, en = "Practice", az = "Praktika", ru = "Практика")
            norm.startsWith("лаб") || norm == "lab" ->
                loc(lang, en = "Lab", az = "Laboratoriya", ru = "Лабораторная")
            norm.startsWith("семин") || norm == "seminar" ->
                loc(lang, en = "Seminar", az = "Seminar", ru = "Семинар")
            norm.startsWith("конс") || norm == "consultation" ->
                loc(lang, en = "Consultation", az = "Məsləhət", ru = "Консультация")
            norm.startsWith("факульт") || norm == "elective" ->
                loc(lang, en = "Elective", az = "Fakültətiv", ru = "Факультатив")
            else -> rawType
        }
    }

    fun closeBtn(lang: AppLanguage) = loc(lang, en = "Close", az = "Bağla", ru = "Закрыть")

    fun okBtn(lang: AppLanguage) = "OK"

    fun applyBtn(lang: AppLanguage) = loc(lang, en = "Apply", az = "Tətbiq et", ru = "Применить")
}
