package com.example.ui.localization

internal fun loc(
    lang: AppLanguage,
    en: String,
    az: String,
    ru: String
): String = when (lang) {
    AppLanguage.EN -> en
    AppLanguage.AZ -> az
    AppLanguage.RU -> ru
}

object AppL10nCore {

    fun addHwShort(lang: AppLanguage) = loc(
        lang,
        en = "+ HW", az = "+ Ev", ru = "+ Д/З"
    )

    fun allTodayAttended(lang: AppLanguage) = loc(
        lang,
        en = "All today's classes attended!",
        az = "Bu gün bütün dərslərdə iştirak edildi!",
        ru = "Все уроки сегодня посещены!"
    )

    fun attendedBadge(lang: AppLanguage) = loc(
        lang,
        en = "Attended", az = "İştirak edilib", ru = "Посещено"
    )

    fun collapse(lang: AppLanguage) = loc(
        lang,
        en = "Collapse", az = "Yığ", ru = "Свернуть"
    )

    fun collapseDockDesc(lang: AppLanguage) = loc(
        lang,
        en = "Collapse navigation bar",
        az = "Naviqasiya panelini yığ",
        ru = "Свернуть панель навигации"
    )

    fun detailsShort(lang: AppLanguage) = loc(
        lang,
        en = "Details", az = "Təfərrüat", ru = "Детали"
    )

    fun expand(lang: AppLanguage) = loc(
        lang,
        en = "Expand", az = "Genişləndir", ru = "Развернуть"
    )

    fun foundThisWeek(count: Int, lang: AppLanguage) = loc(
        lang,
        en = "Found in week schedule: $count",
        az = "Həftəlik cədvəldə tapıldı: $count",
        ru = "Найдено в расписании на неделю: $count"
    )

    fun hoursMinutesShort(hours: Int, mins: Int, lang: AppLanguage) = loc(
        lang,
        en = "${hours}h ${mins}m", az = "${hours}s ${mins}d", ru = "${hours}ч ${mins}м"
    )

    fun hoursShortUnit(hours: Int, lang: AppLanguage) = loc(
        lang,
        en = "${hours}h", az = "${hours} s", ru = "${hours} ч"
    )

    fun hwPrefix(hw: String, lang: AppLanguage) = loc(
        lang,
        en = "HW: $hw", az = "Ev: $hw", ru = "Д/З: $hw"
    )

    fun markAttendance(lang: AppLanguage) = loc(
        lang,
        en = "Mark attendance", az = "İştirakı qeyd et", ru = "Отметить посещение"
    )

    fun unmarkAttendance(lang: AppLanguage) = loc(
        lang,
        en = "Undo attendance", az = "Qeydi ləğv et", ru = "Снять отметку"
    )

    fun mascotCd(lang: AppLanguage) = loc(
        lang,
        en = "Tablics mascot", az = "Tablics maskotu", ru = "Маскот Tablics"
    )

    fun neonMarker(lang: AppLanguage) = loc(
        lang,
        en = "Neon highlighter", az = "Neon marker", ru = "Неоновый маркер"
    )

    fun nothingFound(lang: AppLanguage) = loc(
        lang,
        en = "Nothing found", az = "Heç nə tapılmadı", ru = "Ничего не найдено"
    )

    fun openDayCd(lang: AppLanguage) = loc(
        lang,
        en = "Open day schedule", az = "Günün cədvəlini aç", ru = "Открыть расписание дня"
    )

    fun privateNoteProtected(lang: AppLanguage) = loc(
        lang,
        en = "Private note protected by PIN",
        az = "Şəxsi qeyd PIN ilə qorunur",
        ru = "Личная заметка защищена PIN-кодом"
    )

    fun releaseToConfirm(lang: AppLanguage) = loc(
        lang,
        en = "Release to confirm", az = "Təsdiqləmək üçün buraxın", ru = "Отпустите для подтверждения"
    )

    fun roomShort(room: String, lang: AppLanguage) = loc(
        lang,
        en = "Rm. $room", az = "Ot. $room", ru = "Каб. $room"
    )

    fun selectCityChip(lang: AppLanguage) = loc(
        lang,
        en = "Select city", az = "Şəhər seçin", ru = "Выбрать город"
    )

    fun showAllCount(count: Int, lang: AppLanguage) = loc(
        lang,
        en = "Show all ($count)", az = "Hamısını göstər ($count)", ru = "Показать все ($count)"
    )

    fun streakContinuesOpenAchievements(streak: Int, lang: AppLanguage) = loc(
        lang,
        en = "Streak continues: $streak d. • Open achievements",
        az = "Zərbə rejimi davam edir: $streak gün • Nailiyyətlər",
        ru = "Ударный режим продолжается: $streak дн. • Открыть достижения"
    )

    fun streakModeTitle(lang: AppLanguage) = loc(
        lang,
        en = "Streak mode", az = "Zərbə rejimi", ru = "Ударный режим"
    )

    fun studyShiftLabel(lang: AppLanguage) = loc(
        lang,
        en = "Study shift:", az = "Tədris növbəsi:", ru = "Смена обучения:"
    )

    fun swipeRightAction(lang: AppLanguage) = loc(
        lang,
        en = "Swipe right", az = "Sağa sürüşdür", ru = "Свайп вправо"
    )

    fun tapForDetailsAndHw(lang: AppLanguage) = loc(
        lang,
        en = "Tap for details and homework",
        az = "Təfərrüat və ev tapşırığı üçün toxunun",
        ru = "Нажмите для деталей и Д/З"
    )

    fun testTodayBanner(lang: AppLanguage) = loc(
        lang,
        en = "Test today!", az = "Bu gün yoxlama var!", ru = "Сегодня контрольная!"
    )

    fun testWorkLabel(lang: AppLanguage) = loc(
        lang,
        en = "TEST / EXAM", az = "YOXLAMA İŞİ", ru = "КОНТРОЛЬНАЯ РАБОТА"
    )

    fun testWorkWithTopic(topic: String, lang: AppLanguage) = loc(
        lang,
        en = "🔥 TEST: $topic", az = "🔥 YOXLAMA: $topic", ru = "🔥 КОНТРОЛЬНАЯ: $topic"
    )

    fun tryAnotherQuery(lang: AppLanguage) = loc(
        lang,
        en = "Try a different query", az = "Başqa sorğu yoxlayın", ru = "Попробуйте изменить запрос"
    )

    fun weatherChipTitle(lang: AppLanguage) = loc(
        lang,
        en = "Weather • Select city", az = "Hava • Şəhər seçin", ru = "Погода • Выбрать город"
    )
}
