package com.example.ui.localization

object AppL10nHwSettings {

    fun hwHeaderTitle(lang: AppLanguage) = loc(
        lang,
        en = "Homework", az = "Ev tapşırıqları", ru = "Домашние задания"
    )

    fun hwCompletedProgress(done: Int, total: Int, lang: AppLanguage) = loc(
        lang,
        en = "$done of $total done", az = "$total-dən $done hazırdır", ru = "Выполнено $done из $total"
    )

    fun hwResetSundayBadge(lang: AppLanguage) = loc(
        lang,
        en = "Homework resets on Sunday at 23:59",
        az = "Bazar günü 23:59-da sıfırlanır",
        ru = "Сброс заданий в воскресенье 23:59"
    )

    fun hwWarningTests(count: Int, lang: AppLanguage) = loc(
        lang,
        en = "Heads up! $count test(s) ahead",
        az = "Diqqət! Qarşıda $count yoxlama var",
        ru = "Внимание! Впереди контрольных: $count"
    )

    fun hwTestsSoon(lang: AppLanguage) = loc(
        lang,
        en = "Tests coming soon", az = "Yaxınlaşan yoxlamalar", ru = "Контрольные скоро"
    )

    fun hwTopicPrefix(topic: String, lang: AppLanguage) = loc(
        lang,
        en = "Topic: $topic", az = "Mövzu: $topic", ru = "Тема: $topic"
    )

    fun hwFilterAll(lang: AppLanguage) = loc(
        lang,
        en = "All", az = "Hamısı", ru = "Все"
    )

    fun hwFilterPending(lang: AppLanguage) = loc(
        lang,
        en = "To do", az = "Qalanlar", ru = "К выполнению"
    )

    fun hwFilterDone(lang: AppLanguage) = loc(
        lang,
        en = "Done", az = "Hazır", ru = "Готово"
    )

    fun hwFilterTests(lang: AppLanguage) = loc(
        lang,
        en = "Tests", az = "Yoxlamalar", ru = "Контрольные"
    )

    fun hwEmptyAllTitle(lang: AppLanguage) = loc(
        lang,
        en = "No homework tasks yet", az = "Hələ ev tapşırığı yoxdur", ru = "Пока нет домашних заданий"
    )

    fun hwEmptyAllSub(lang: AppLanguage) = loc(
        lang,
        en = "Swipe a lesson card left or ask Hex AI to add homework.",
        az = "Dərs kartını sola sürüşdürün və ya Hex AI-dən əlavə etməyi xahiş edin.",
        ru = "Свайпните карточку урока влево или попросите Hex AI добавить Д/З."
    )

    fun hwEmptyDoneTitle(lang: AppLanguage) = loc(
        lang,
        en = "No completed homework yet", az = "Tamamlanmış tapşırıq yoxdur", ru = "Нет выполненных заданий"
    )

    fun hwEmptyDoneSub(lang: AppLanguage) = loc(
        lang,
        en = "Tap the checkmark when finished (+50 TabCoins)",
        az = "Bitirdikdə işarəyə toxunun (+50 TabCoins)",
        ru = "Нажмите галочку, когда сделаете (+50 TabCoins)"
    )

    fun hwEmptyTestsTitle(lang: AppLanguage) = loc(
        lang,
        en = "No upcoming tests marked", az = "Yaxınlaşan yoxlama qeyd edilməyib", ru = "Контрольные работы не отмечены"
    )

    fun hwDueToday(lang: AppLanguage) = loc(
        lang,
        en = "Today", az = "Bu gün", ru = "Сегодня"
    )

    fun hwDueTomorrow(lang: AppLanguage) = loc(
        lang,
        en = "Tomorrow", az = "Sabah", ru = "Завтра"
    )

    fun hwDueInDays(days: Int, lang: AppLanguage) = loc(
        lang,
        en = "In $days d", az = "$days gündən sonra", ru = "Через $days дн"
    )

    fun hwTestChip(lang: AppLanguage) = loc(
        lang,
        en = "TEST", az = "YOXLAMA", ru = "КОНТРОЛЬНАЯ"
    )

    fun hwTestTopicFull(topic: String, lang: AppLanguage) = loc(
        lang,
        en = "Test topic: $topic", az = "Yoxlama mövzusu: $topic", ru = "Тема контрольной: $topic"
    )

    fun hwStatusDone(lang: AppLanguage) = loc(
        lang,
        en = "Completed", az = "Tamamlandı", ru = "Выполнено"
    )

    fun hwStatusPending(lang: AppLanguage) = loc(
        lang,
        en = "Pending", az = "Gözləmədə", ru = "Ожидает выполнения"
    )

    fun hwCheckmarkMeaning(lang: AppLanguage) = loc(
        lang,
        en = "Everything is ready!", az = "Hər şey hazırdır!", ru = "Всё готово!"
    )

    fun hwDoneChip(lang: AppLanguage) = loc(
        lang,
        en = "Done", az = "Hazır", ru = "Готово"
    )

    fun hwInProgressChip(lang: AppLanguage) = loc(
        lang,
        en = "Active", az = "İcra", ru = "В работе"
    )
}
