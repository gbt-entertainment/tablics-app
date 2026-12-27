package com.example.ui.localization

object AppL10nExtras {

    fun aiActionAddedTitle(lang: AppLanguage) = loc(
        lang,
        en = "Lesson added", az = "Dərs əlavə edildi", ru = "Урок добавлен"
    )

    fun aiActionAddedBadge(dayShort: String, lang: AppLanguage) = "+ $dayShort"

    fun aiActionDeletedTitle(lang: AppLanguage) = loc(
        lang,
        en = "Lesson deleted", az = "Dərs silindi", ru = "Урок удалён"
    )

    fun aiActionDeletedBadge(lang: AppLanguage) = loc(
        lang,
        en = "Deleted", az = "Silindi", ru = "Удалено"
    )

    fun aiActionHwUpdatedTitle(lang: AppLanguage) = loc(
        lang,
        en = "Homework updated", az = "Tapşırıq yeniləndi", ru = "Д/З обновлено"
    )

    fun aiActionHwSavedBadge(lang: AppLanguage) = loc(
        lang,
        en = "HW Saved", az = "Yadda saxlandı", ru = "Д/З сохранено"
    )

    fun aiActionHwDoneTitle(lang: AppLanguage) = loc(
        lang,
        en = "Homework completed", az = "Ev tapşırığı yerinə yetirildi", ru = "Д/З выполнено"
    )

    fun aiActionDoneBadge(lang: AppLanguage) = loc(
        lang,
        en = "Done", az = "Hazır", ru = "Готово"
    )

    fun aiActionClearedTitle(lang: AppLanguage) = loc(
        lang,
        en = "Schedule cleared", az = "Cədvəl təmizləndi", ru = "Расписание очищено"
    )

    fun aiActionClearedSub(lang: AppLanguage) = loc(
        lang,
        en = "All lessons removed", az = "Bütün dərslər silindi", ru = "Все уроки удалены"
    )

    fun aiActionClearedBadge(lang: AppLanguage) = loc(
        lang,
        en = "Cleared", az = "Təmizləndi", ru = "Очищено"
    )

    fun chatClearCd(lang: AppLanguage) = loc(
        lang,
        en = "Clear chat", az = "Söhbəti təmizlə", ru = "Очистить чат"
    )

    fun sendCd(lang: AppLanguage) = loc(
        lang,
        en = "Send", az = "Göndər", ru = "Отправить"
    )

    fun voiceInputCd(lang: AppLanguage) = loc(
        lang,
        en = "Voice input", az = "Səsli daxiletmə", ru = "Голосовой ввод"
    )

    fun hwAllDoneCongrats(lang: AppLanguage) = loc(
        lang,
        en = "All homework done!", az = "Bütün ev tapşırıqları hazırdır!", ru = "Все домашние задания выполнены!"
    )

    fun hwEditCd(lang: AppLanguage) = loc(
        lang,
        en = "Edit homework", az = "Tapşırığı redaktə et", ru = "Редактировать Д/З"
    )

    fun hwProgressTitle(lang: AppLanguage) = loc(
        lang,
        en = "Homework progress", az = "Tapşırıqların gedişatı", ru = "Прогресс выполнения"
    )

    fun searchOrAiHint(lang: AppLanguage) = loc(
        lang,
        en = "Search or ask Hex AI...", az = "Axtar və ya Hex AI-dən soruş...", ru = "Поиск или вопрос для Hex AI..."
    )

    fun smartSearchTitle(lang: AppLanguage) = loc(
        lang,
        en = "Smart Search & Hex AI", az = "Ağıllı axtarış və Hex AI", ru = "Умный поиск и Hex AI"
    )

    fun smartSearchSub(lang: AppLanguage) = loc(
        lang,
        en = "Find classes by name/room or give an AI command by voice or text",
        az = "Dərsləri ad və ya otağa görə tapın, yaxud AI-yə səs və mətnlə əmr verin",
        ru = "Находите уроки или давайте команды ИИ голосом и текстом"
    )

    fun smartActionAdded(subject: String, startTime: String, lang: AppLanguage) = loc(
        lang,
        en = "Added: $subject ($startTime)", az = "Əlavə edildi: $subject ($startTime)", ru = "Добавлено: $subject ($startTime)"
    )

    fun smartActionDeleted(subject: String, lang: AppLanguage) = loc(
        lang,
        en = "Deleted: $subject", az = "Silindi: $subject", ru = "Удалено: $subject"
    )

    fun smartActionDone(subject: String, lang: AppLanguage) = loc(
        lang,
        en = "Done: $subject", az = "Hazırdır: $subject", ru = "Готово: $subject"
    )

    fun smartActionHw(subject: String, lang: AppLanguage) = loc(
        lang,
        en = "HW saved: $subject", az = "Ev tapşırığı saxlandı: $subject", ru = "Д/З сохранено: $subject"
    )

    fun smartBarQuickCommands(lang: AppLanguage): List<String> = when (lang) {
        AppLanguage.RU -> listOf("Что мне задали?", "Какие уроки завтра?", "Добавь математику на 10:00", "Отметь Д/З готовым")
        AppLanguage.AZ -> listOf("Ev tapşırığım nədir?", "Sabah hansı dərslər var?", "Saat 10:00-a Riyaziyyat əlavə et", "Tapşırığı hazır kimi qeyd et")
        AppLanguage.EN -> listOf("What is my homework?", "What classes tomorrow?", "Add Math at 10:00", "Mark homework done")
    }
}
