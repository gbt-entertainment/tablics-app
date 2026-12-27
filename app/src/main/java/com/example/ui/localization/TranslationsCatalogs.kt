package com.example.ui.localization

import com.example.data.highlighter.NeonColor
import com.example.data.streak.StreakTier
import com.example.ui.theme.ExpressivePalette
import com.example.ui.theme.SkinRarity

object AppL10nCatalogs {

    fun shiftTitle(shiftId: Int, lang: AppLanguage): String = if (shiftId == 2) {
        Strings.secondShiftTitle(lang)
    } else {
        Strings.firstShiftTitle(lang)
    }

    fun shiftSubtitle(shiftId: Int, lang: AppLanguage): String = if (shiftId == 2) {
        Strings.secondShiftDesc(lang)
    } else {
        Strings.firstShiftDesc(lang)
    }

    fun lessonSlotLabel(num: Int, lang: AppLanguage): String = loc(
        lang,
        en = "Lesson $num", az = "$num. dərs", ru = "$num урок"
    )

    fun paletteTitle(palette: ExpressivePalette, lang: AppLanguage): String = when (palette) {
        ExpressivePalette.INDIGO -> loc(lang, en = "Indigo", az = "İndiqo", ru = "Индиго")
        ExpressivePalette.OCEAN_EMERALD -> loc(lang, en = "Emerald", az = "Zümrüd", ru = "Изумруд")
        ExpressivePalette.SUNSET_AMBER -> loc(lang, en = "Amber", az = "Kəhrəba", ru = "Янтарь")
        ExpressivePalette.BERRY_VIOLET -> loc(lang, en = "Berry", az = "Giləmeyvə", ru = "Ягода")
        ExpressivePalette.MIDNIGHT_SLATE -> loc(lang, en = "Graphite", az = "Qrafit", ru = "Графит")
    }

    fun skinRarity(rarity: SkinRarity, lang: AppLanguage): String = when (rarity) {
        SkinRarity.COMMON -> loc(lang, en = "Common", az = "Adi", ru = "Обычный")
        SkinRarity.RARE -> loc(lang, en = "Rare", az = "Nadir", ru = "Редкий")
        SkinRarity.EPIC -> loc(lang, en = "Epic", az = "Epik", ru = "Эпический")
        SkinRarity.MYTHIC -> loc(lang, en = "Mythic", az = "Mifik", ru = "Мифический")
        SkinRarity.LEGENDARY -> loc(lang, en = "Legendary", az = "Əfsanəvi", ru = "Легендарный")
    }

    fun skinName(skinId: String, lang: AppLanguage): String = when (skinId) {
        "classic_indigo" -> loc(lang, en = "Classic Indigo", az = "Klassik İndiqo", ru = "Классический Индиго")
        "minimal_graphite" -> loc(lang, en = "Minimal Graphite", az = "Minimal Qrafit", ru = "Минималистичный Графит")
        "emerald_mint" -> loc(lang, en = "Emerald Mint", az = "Zümrüd Nanə", ru = "Изумрудная Мята")
        "sunset_amber" -> loc(lang, en = "Sunset Amber", az = "Qürub Kəhrəba", ru = "Закатный Янтарь")
        "cyber_neon" -> loc(lang, en = "Cyber Neon", az = "Kiber Neon", ru = "Кибер Неон")
        "velvet_purple" -> loc(lang, en = "Velvet Amethyst", az = "Məxmər Ametist", ru = "Бархатный Аметист")
        "sakura_blossom" -> loc(lang, en = "Sakura Blossom", az = "Sakura Çiçəyi", ru = "Сакура Блоссом")
        "solar_gold" -> loc(lang, en = "Solar Gold", az = "Günəş Qızılı", ru = "Солнечное Золото")
        "aurora_borealis" -> loc(lang, en = "Aurora Borealis", az = "Qütb İşığı", ru = "Северное Сияние")
        else -> loc(lang, en = "Cosmic Void", az = "Kosmik Boşluq", ru = "Космическая Бездна")
    }

    fun neonColorName(color: NeonColor, lang: AppLanguage): String = when (color) {
        NeonColor.YELLOW -> loc(lang, en = "Neon Yellow", az = "Neon Sarı", ru = "Неоновый желтый")
        NeonColor.GREEN -> loc(lang, en = "Neon Lime", az = "Neon Yaşıl", ru = "Неоновый салатовый")
        NeonColor.PINK -> loc(lang, en = "Neon Pink", az = "Neon Çəhrayı", ru = "Неоновый розовый")
        NeonColor.CYAN -> loc(lang, en = "Neon Cyan", az = "Neon Mavi", ru = "Неоновый бирюзовый")
        NeonColor.ORANGE -> loc(lang, en = "Neon Orange", az = "Neon Narıncı", ru = "Неоновый оранжевый")
        NeonColor.PURPLE -> loc(lang, en = "Neon Purple", az = "Neon Bənövşəyi", ru = "Неоновый фиолетовый")
    }

    fun countryName(code: String, lang: AppLanguage): String = when (code.uppercase()) {
        "RU" -> loc(lang, "Russia", "Rusiya", "Россия")
        "KZ" -> loc(lang, "Kazakhstan", "Qazaxıstan", "Казахстан")
        "BY" -> loc(lang, "Belarus", "Belarus", "Беларусь")
        "UZ" -> loc(lang, "Uzbekistan", "Özbəkistan", "Узбекистан")
        "AZ" -> loc(lang, "Azerbaijan", "Azərbaycan", "Азербайджан")
        "AM" -> loc(lang, "Armenia", "Ermənistan", "Армения")
        "GE" -> loc(lang, "Georgia", "Gürcüstan", "Грузия")
        "KG" -> loc(lang, "Kyrgyzstan", "Qırğızıstan", "Кыргызстан")
        "TJ" -> loc(lang, "Tajikistan", "Tacikistan", "Таджикистан")
        "DE" -> loc(lang, "Germany", "Almaniya", "Германия")
        "US" -> loc(lang, "USA", "ABŞ", "США")
        "FR" -> loc(lang, "France", "Fransa", "Франция")
        "TR" -> loc(lang, "Turkey", "Türkiyə", "Турция")
        "IL" -> loc(lang, "Israel", "İsrail", "Израиль")
        "AE" -> loc(lang, "UAE", "BƏƏ", "ОАЭ")
        "OTHER_6" -> loc(lang, "Other (6-day week)", "Digər (6 gün)", "Другая страна (6-дневка)")
        else -> loc(lang, "Other (5-day week)", "Digər (5 gün)", "Другая страна (5-дневка)")
    }

    fun countryDesc(code: String, hasSaturday: Boolean, lang: AppLanguage): String = when {
        code.equals("IL", ignoreCase = true) -> loc(
            lang,
            "Sun–Thu (Fri & Sat off)",
            "B.–C.a (Cümə və Şənbə istirahət)",
            "Вс-Чт (пт и сб — выходные)"
        )
        hasSaturday -> loc(
            lang,
            "6-day week (Sat is school day)",
            "6 günlük (Şənbə dərs günüdür)",
            "6-дневка (сб — учебный день, вс — выходной)"
        )
        else -> loc(
            lang,
            "5-day week (Sat & Sun off)",
            "5 günlük (Şənbə və Bazar istirahət)",
            "5-дневка (сб и вс — выходные)"
        )
    }

    fun streakTier(tier: StreakTier, lang: AppLanguage): String = when (tier) {
        StreakTier.BRONZE -> loc(lang, "Bronze", "Bürünc", "Бронза")
        StreakTier.SILVER -> loc(lang, "Silver", "Gümüş", "Серебро")
        StreakTier.GOLD -> loc(lang, "Gold", "Qızıl", "Золото")
        StreakTier.DIAMOND -> loc(lang, "Diamond", "Almaz", "Алмаз")
    }

    fun levelTitle(level: Int, lang: AppLanguage): String = when (level) {
        1 -> loc(lang, "Rookie", "Yeni başlayan", "Новичок")
        2 -> loc(lang, "Diligent Student", "Çalışqan şagird", "Прилежный студент")
        3 -> loc(lang, "Discipline Master", "Nizam-intizam ustası", "Мастер дисциплины")
        4 -> loc(lang, "Unstoppable", "Dayandırılmaz", "Неудержимый")
        else -> loc(lang, "Tablics Legend", "Tablics Əfsanəsi", "Легенда Tablics")
    }

    fun unlockedBadge(lang: AppLanguage) = loc(
        lang,
        en = "Unlocked", az = "Alındı", ru = "Получено"
    )

    fun achievementTitle(id: String, lang: AppLanguage): String = when (id) {
        "first_step" -> loc(lang, "First Step", "İlk addım", "Первый шаг")
        "three_days" -> loc(lang, "Fire of Discipline", "İntizam alovu", "Огонь дисциплины")
        "one_week" -> loc(lang, "Week Champion", "Həftənin çempionu", "Недельный чемпион")
        "two_weeks" -> loc(lang, "Double Strike", "İkili zərbə", "Двойной удар")
        "four_weeks" -> loc(lang, "Golden Month", "Qızıl ay", "Золотой месяц")
        "eight_weeks" -> loc(lang, "Iron Streak", "Dəmir seriya", "Железный стрик")
        "semester_legend" -> loc(lang, "Semester Legend", "Semestr əfsanəsi", "Легенда семестра")
        "hundred_lessons" -> loc(lang, "Centurion", "Senturion", "Центурион")
        else -> loc(lang, "Cold Calculation", "Soyuq hesab", "Холодный расчёт")
    }

    fun achievementDesc(id: String, lang: AppLanguage): String = when (id) {
        "first_step" -> loc(
            lang,
            "Attend all classes in one school day",
            "Bir gündəki bütün dərslərdə iştirak et",
            "Посетить все пары за один учебный день"
        )
        "three_days" -> loc(
            lang,
            "3 consecutive school days with zero absences",
            "Ardıcıl 3 gün heç bir dərs buraxmadan",
            "3 учебных дня подряд без единого пропуска"
        )
        "one_week" -> loc(
            lang,
            "1 full school week with zero absences",
            "1 tam dərs həftəsi buraxmadan",
            "1 полная учебная неделя без единого пропуска"
        )
        "two_weeks" -> loc(
            lang,
            "2 consecutive weeks with 100% attendance",
            "2 həftə ardıcıl 100% davamiyyət",
            "2 недели подряд 100% посещаемости пар"
        )
        "four_weeks" -> loc(
            lang,
            "4 weeks of uninterrupted perfect attendance!",
            "4 həftə fasiləsiz mükəmməl davamiyyət!",
            "4 недели (целый месяц) непрерывной идеальной посещаемости!"
        )
        "eight_weeks" -> loc(
            lang,
            "8 weeks straight with zero absences — iron will!",
            "8 həftə ardıcıl heç bir buraxılış olmadan!",
            "8 недель подряд без единого пропуска — железная воля!"
        )
        "semester_legend" -> loc(
            lang,
            "12 weeks of perfect attendance — legendary status",
            "12 həftə mükəmməl davamiyyət — əfsanəvi status",
            "12 недель идеальной посещаемости — легендарный статус"
        )
        "hundred_lessons" -> loc(
            lang,
            "Attend more than 100 classes in total",
            "Cəmi 100-dən çox dərsdə iştirak et",
            "Посетить более 100 пар суммарно"
        )
        else -> loc(
            lang,
            "Use a streak freeze to protect your streak",
            "Seriyanı qorumaq üçün dondurmadan istifadə et",
            "Использовать заморозку стрика для сохранения серии"
        )
    }
}
