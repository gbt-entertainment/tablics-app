package com.example.ui.localization

object AppL10nDialogsExtra {

    // --- CityPickerDialog ---
    fun cityWeatherTitle(lang: AppLanguage) = loc(
        lang,
        "Weather city", "Hava şəhəri", "Город для погоды"
    )

    fun detectByGeoBtn(lang: AppLanguage) = loc(
        lang,
        "Detect by location", "Məkanla müəyyən et", "Определить по геолокации"
    )

    fun citySearchPlaceholder(lang: AppLanguage) = loc(
        lang,
        "Search city (e.g. London)", "Şəhər axtarışı (məs: Bakı)", "Поиск города (например: Москва)"
    )

    fun searchingCities(lang: AppLanguage) = loc(
        lang,
        "Searching cities...", "Şəhərlər axtarılır...", "Поиск городов..."
    )

    fun popularCitiesLabel(lang: AppLanguage) = loc(
        lang,
        "Popular cities:", "Məşhur şəhərlər:", "Популярные города:"
    )

    fun presetCityLabel(ruName: String, lang: AppLanguage): String = when (ruName) {
        "Москва" -> loc(lang, "Moscow", "Moskva", "Москва")
        "Санкт-Петербург" -> loc(lang, "Saint Petersburg", "Sankt-Peterburq", "Санкт-Петербург")
        "Баку" -> loc(lang, "Baku", "Bakı", "Баку")
        "Алматы" -> loc(lang, "Almaty", "Almatı", "Алматы")
        "Астана" -> loc(lang, "Astana", "Astana", "Астана")
        "Минск" -> loc(lang, "Minsk", "Minsk", "Минск")
        "Ташкент" -> loc(lang, "Tashkent", "Daşkənd", "Ташкент")
        "Казань" -> loc(lang, "Kazan", "Kazan", "Казань")
        "Новосибирск" -> loc(lang, "Novosibirsk", "Novosibirsk", "Новосибирск")
        "Екатеринбург" -> loc(lang, "Yekaterinburg", "Yekaterinburq", "Екатеринбург")
        else -> ruName
    }

    // --- SkinShopDialog ---
    fun skinShopTitle(lang: AppLanguage) = loc(
        lang,
        "Theme Shop", "Tema Mağazası", "Магазин тем"
    )

    fun skinShopSubtitle(lang: AppLanguage) = loc(
        lang,
        "Themes for the entire Tablics app", "Bütün Tablics tətbiqi üçün temalar", "Темы для всего приложения Tablics"
    )

    fun yourBalanceLabel(lang: AppLanguage) = loc(
        lang,
        "Your TabCoins balance:", "TabCoins balansınız:", "Ваш баланс TabCoins:"
    )

    fun allFilterLabel(count: Int, lang: AppLanguage) = loc(
        lang,
        "All ($count)", "Hamısı ($count)", "Все ($count)"
    )

    fun skinAppliedToast(name: String, lang: AppLanguage) = loc(
        lang,
        "Theme \"$name\" applied! ✨", "«$name» teması tətbiq edildi! ✨", "Скин «$name» применён! ✨"
    )

    fun skinBoughtToast(name: String, lang: AppLanguage) = loc(
        lang,
        "Theme \"$name\" bought & equipped! ✨", "«$name» alındı və tətbiq edildi! ✨", "Скин «$name» куплен и надет! ✨"
    )

    fun notEnoughCoinsToast(lang: AppLanguage) = loc(
        lang,
        "Not enough coins", "Sikkə kifayət deyil", "Недостаточно монет для покупки"
    )

    fun equippedBadge(lang: AppLanguage) = loc(
        lang,
        "EQUIPPED", "SEÇİLİB", "НАДЕТО"
    )

    fun currentThemeActive(lang: AppLanguage) = loc(
        lang,
        "Current theme active", "Cari tema aktivdir", "Текущая тема активна"
    )

    fun applySkinBtn(lang: AppLanguage) = loc(
        lang,
        "Apply theme", "Temanı tətbiq et", "Применить скин"
    )

    fun buyForCoins(price: Int, lang: AppLanguage) = loc(
        lang,
        "Buy for $price TabCoins", "$price TabCoins ilə al", "Купить за $price TabCoins"
    )

    // --- AddEditLessonDialog ---
    fun quickInsertTemplate(lang: AppLanguage) = loc(
        lang,
        "⚡ Quick insert from template:", "⚡ Şablondan sürətli əlavə:", "⚡ Быстрая вставка из шаблона:"
    )

    fun lessonTypeHeader(lang: AppLanguage) = loc(
        lang,
        "Lesson type:", "Dərs növü:", "Тип занятия:"
    )

    fun lessonIconLabel(lang: AppLanguage) = loc(
        lang,
        "Lesson icon:", "Dərs ikonu:", "Иконка урока:"
    )

    fun saveAsTemplateLabel(lang: AppLanguage) = loc(
        lang,
        "Save this subject as a template", "Bu fənni şablon kimi saxla", "Сохранить этот предмет как шаблон"
    )

    fun deleteLessonBtn(lang: AppLanguage) = loc(
        lang,
        "Delete lesson", "Dərsi sil", "Удалить урок"
    )

    fun enterSubjectError(lang: AppLanguage) = loc(
        lang,
        "Please enter subject name", "Zəhmət olmasa fənnin adını daxil edin", "Пожалуйста, введите название предмета"
    )

    // --- HomeworkDialog ---
    fun hwShortPrefix(lang: AppLanguage) = loc(
        lang,
        "HW", "Tapşırıq", "Д/З"
    )

    fun statusDone(lang: AppLanguage) = loc(
        lang,
        "Status: Done! 🎉", "Status: Hazırdır! 🎉", "Статус: Сделано! 🎉"
    )

    fun statusNotDone(lang: AppLanguage) = loc(
        lang,
        "Status: Not done", "Status: Hazır deyil", "Статус: Не сделано"
    )

    fun doneCheckSub(lang: AppLanguage) = loc(
        lang,
        "Checked off", "İşarələnib", "Галочка поставлена"
    )

    fun notDoneCheckSub(lang: AppLanguage) = loc(
        lang,
        "Check off when finished", "Bitirdikdə işarələyin", "Поставьте галочку, когда сделаете"
    )

    fun controlWorkTitle(lang: AppLanguage) = loc(
        lang,
        "Exam / Test coming up!", "Yoxlama / İmtahan olacaq!", "Будет контрольная работа!"
    )

    fun controlWorkSub(lang: AppLanguage) = loc(
        lang,
        "Alert for quiz, exam or test", "Yoxlama, test və imtahan qeydi", "Упоминание к/р, проверочной или теста"
    )

    fun controlWorkTopicLabel(lang: AppLanguage) = loc(
        lang,
        "Test / exam topic", "Yoxlama / imtahan mövzusu", "Тема контрольной / проверочной"
    )

    fun controlWorkTopicPlaceholder(lang: AppLanguage) = loc(
        lang,
        "e.g. Quadratic equations, Unit 4 Test",
        "Məsələn: Kvadrat tənliklər, Unit 4",
        "Например: Квадратные уравнения, Unit 4 Test"
    )

    fun hwTextLabel(lang: AppLanguage) = loc(
        lang,
        "Homework text", "Ev tapşırığının mətni", "Текст домашнего задания"
    )

    fun hwTextPlaceholder(lang: AppLanguage) = loc(
        lang,
        "e.g. Chapter 12, ex. 145, 148...",
        "Məsələn: § 12, tapşırıq 145, 148...",
        "Например: параграф 12, № 145, 148, выучить теорему..."
    )

    fun quickTemplatesLabel(lang: AppLanguage) = loc(
        lang,
        "Quick templates:", "Sürətli şablonlar:", "Быстрые шаблоны:"
    )

    fun hwAutoResetBanner(lang: AppLanguage) = loc(
        lang,
        "⏳ Homework resets automatically at 3:00 AM next day.",
        "⏳ Ev tapşırığı növbəti gün saat 03:00-da avtomatik sıfırlanır.",
        "⏳ Домашнее задание сбросится ровно в 3:00 ночи следующего дня."
    )

    fun clearBtn(lang: AppLanguage) = loc(
        lang,
        "Clear", "Təmizlə", "Очистить"
    )

    fun hwQuickTemplates(lang: AppLanguage): List<String> = when (lang) {
        AppLanguage.RU -> listOf("📖 Параграф и вопросы", "✍️ Упр. в тетради", "🔬 Лабораторная", "📊 Доклад / Презентация", "📝 Подготовка к к/р", "🔤 Выучить правила")
        AppLanguage.AZ -> listOf("📖 Mövzu və suallar", "✍️ Dəftərdə çalışma", "🔬 Laboratoriya", "📊 Təqdimat / Məruzə", "📝 Yoxlamaya hazırlıq", "🔤 Qaydaları öyrənmək")
        AppLanguage.EN -> listOf("📖 Chapter & questions", "✍️ Workbook exercises", "🔬 Lab work", "📊 Presentation / Report", "📝 Exam prep", "🔤 Memorize rules")
    }
}
