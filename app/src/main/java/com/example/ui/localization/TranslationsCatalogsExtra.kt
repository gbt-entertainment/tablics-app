package com.example.ui.localization

object AppL10nCatalogsExtra {

    fun skinDesc(skinId: String, lang: AppLanguage): String = when (skinId) {
        "classic_indigo" -> loc(
            lang,
            "Standard elegant theme in deep indigo tones.",
            "Dərin indiqo tonlarında standart zərif tema.",
            "Стандартная элегантная тема в глубоких индиго тонах."
        )
        "minimal_graphite" -> loc(
            lang,
            "Strict matte monochrome with a subtle titanium sheen.",
            "Yüngül titan parıltılı ciddi mat monoxrom.",
            "Строгий матовый монохром с лёгким титановым отблеском."
        )
        "emerald_mint" -> loc(
            lang,
            "Fresh botanical palette with a crisp mint accent.",
            "Təravətli nanə vurğulu təzə yaşıl palitra.",
            "Свежая травяная палитра с освежающим мятным акцентом."
        )
        "sunset_amber" -> loc(
            lang,
            "Warm sunset in ripe orange and honey amber hues.",
            "Yetişmiş portağal və bal kəhrəba çalarlı isti qürub.",
            "Тёплый закат с оттенками спелого апельсина и медового янтаря."
        )
        "cyber_neon" -> loc(
            lang,
            "Futuristic neon pulse inspired by cyberpunk nights.",
            "Gecə kiberpank üslubunda futuristik neon nəbz.",
            "Футуристичный неоновый пульс в стиле ночного Киберпанка."
        )
        "velvet_purple" -> loc(
            lang,
            "Deep royal lavender and precious violet velvet.",
            "Dərin kral lavandası və qiymətli bənövşəyi məxmər.",
            "Глубокая королевская лаванда и драгоценный фиолетовый вельвет."
        )
        "sakura_blossom" -> loc(
            lang,
            "Delicate cherry blossom petals, rose quartz and soft silk.",
            "Zərif albalı çiçəyi ləçəkləri, çəhrayı kvars və ipək.",
            "Нежные лепестки цветущей вишни, розовый кварц и мягкий шелк."
        )
        "solar_gold" -> loc(
            lang,
            "Imperial pure gold, radiant amber and luxury shine.",
            "İmperiya saf qızılı, parlaq kəhrəba və premium parıltı.",
            "Имперское чистое золото, сияющий янтарь и премиальный блеск."
        )
        "aurora_borealis" -> loc(
            lang,
            "Magical polar lights: emerald, neon cyan and mystic violet.",
            "Sehrli qütb işığı: zümrüd, neon mavi və mistik bənövşəyi.",
            "Магическое полярное сияние: изумрудный, неоновый циан и мистический фиолет."
        )
        else -> loc(
            lang,
            "Deep starry universe, galactic ultramarine and neon dust.",
            "Dərin ulduzlu kainat, qalaktik ultramarin və neon tozu.",
            "Глубокая звёздная вселенная, галактический ультрамарин и неоновая пыль."
        )
    }

    fun lessonColorName(hex: String, lang: AppLanguage): String = when (hex.uppercase()) {
        "#4F46E5" -> loc(lang, "Indigo", "İndiqo", "Индиго")
        "#06B6D4" -> loc(lang, "Cyan", "Mavi", "Бирюзовый")
        "#F59E0B" -> loc(lang, "Amber", "Kəhrəba", "Янтарь")
        "#10B981" -> loc(lang, "Emerald", "Zümrüd", "Изумруд")
        "#8B5CF6" -> loc(lang, "Purple", "Bənövşəyi", "Фиолетовый")
        "#EC4899" -> loc(lang, "Pink", "Çəhrayı", "Розовый")
        "#F43F5E" -> loc(lang, "Coral", "Mərcan", "Коралл")
        "#F97316" -> loc(lang, "Orange", "Narıncı", "Оранжевый")
        "#2563EB", "#3B82F6" -> loc(lang, "Blue", "Göy", "Синий")
        "#14B8A6" -> loc(lang, "Mint", "Nanə", "Мятный")
        "#EF4444" -> loc(lang, "Red", "Qırmızı", "Красный")
        "#6366F1" -> loc(lang, "Violet", "Bənövşə", "Ультрамарин")
        else -> loc(lang, "Lime", "Laym", "Лайм")
    }

    fun lessonIconName(id: String, lang: AppLanguage): String = when (id) {
        "book" -> loc(lang, "Book", "Kitab", "Книга")
        "math" -> loc(lang, "Math", "Riyaziyyat", "Математика")
        "physics" -> loc(lang, "Physics", "Fizika", "Физика")
        "chemistry" -> loc(lang, "Chemistry", "Kimya", "Химия")
        "biology" -> loc(lang, "Biology", "Biologiya", "Биология")
        "language" -> loc(lang, "Languages", "Dillər", "Языки")
        "literature" -> loc(lang, "Literature", "Ədəbiyyat", "Литература")
        "history" -> loc(lang, "History", "Tarix", "История")
        "geography" -> loc(lang, "Geography", "Coğrafiya", "География")
        "computer" -> loc(lang, "CS / Tech", "İnformatika", "Информатика")
        "art" -> loc(lang, "Art", "İncəsənət", "Искусство")
        "music" -> loc(lang, "Music", "Musiqi", "Музыка")
        "sports" -> loc(lang, "P.E.", "İdman", "Физкультура")
        "exam" -> loc(lang, "Exam", "İmtahan", "Экзамен")
        else -> loc(lang, "Special", "Xüsusi", "Особое")
    }
}
