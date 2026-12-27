package com.example.ui.localization

object AppL10nAi {

    fun scheduleCleared(lang: AppLanguage) = loc(
        lang,
        "🗑️ Schedule cleared! The database is now empty.",
        "🗑️ Cədvəl tam təmizləndi! İndi baza boşdur.",
        "🗑️ Расписание полностью очищено! Теперь база данных пуста."
    )

    fun noLessonsToday(dayName: String, lang: AppLanguage) = loc(
        lang,
        "📅 No classes scheduled for today ($dayName).\n\nWant to add one? Try:\n\"Add lesson Physics at 08:30 room 204\"",
        "📅 Bu gün ($dayName) üçün dərs yoxdur.\n\nƏlavə etmək istəyirsən? Yaz:\n«Fizika dərsini 08:30 otaq 204 əlavə et»",
        "📅 На сегодня ($dayName) уроков не запланировано.\n\nХочешь добавить урок? Напиши, например:\n«Добавь урок Физика в 08:30 кабинет 204»"
    )

    fun todayScheduleHeader(dayName: String, lang: AppLanguage) = loc(
        lang,
        "📅 **Your schedule for today ($dayName):**\n\n",
        "📅 **Bu günki cədvəlin ($dayName):**\n\n",
        "📅 **Твоё расписание на сегодня ($dayName):**\n\n"
    )

    fun completedTag(lang: AppLanguage) = loc(
        lang, "✓ (done)", "✓ (bitdi)", "✓ (завершён)"
    )

    fun hwTag(hw: String, lang: AppLanguage) = " | 📝 ${AppL10nDialogsExtra.hwShortPrefix(lang)}: $hw"

    fun roomShortTag(room: String, lang: AppLanguage) = " (${AppL10nCore.roomShort(room, lang)})"

    fun noLessonsTomorrow(dayName: String, lang: AppLanguage) = loc(
        lang,
        "📅 No classes tomorrow ($dayName)! Time to rest or finish homework.",
        "📅 Sabah ($dayName) dərs yoxdur! Dincəlmək və ya tapşırıq etmək vaxtıdır.",
        "📅 На завтра ($dayName) уроков нет! Время отдохнуть или сделать домашку."
    )

    fun tomorrowScheduleHeader(dayName: String, lang: AppLanguage) = loc(
        lang,
        "📅 **Tomorrow's schedule ($dayName):**\n\n",
        "📅 **Sabahkı cədvəl ($dayName):**\n\n",
        "📅 **Расписание на завтра ($dayName):**\n\n"
    )

    fun noLessonsOnDay(dayTitle: String, lang: AppLanguage) = loc(
        lang,
        "📅 No classes on $dayTitle.",
        "📅 Bu gün ($dayTitle) dərs yoxdur.",
        "📅 В этот день ($dayTitle) уроков нет."
    )

    fun dayScheduleHeader(dayTitle: String, lang: AppLanguage) = loc(
        lang,
        "📅 **Schedule for $dayTitle:**\n\n",
        "📅 **$dayTitle cədvəli:**\n\n",
        "📅 **Расписание на $dayTitle:**\n\n"
    )

    fun roomNotSpecified(lang: AppLanguage) = loc(
        lang, "not set", "qeyd edilməyib", "не указан"
    )

    fun currentLessonMsg(subject: String, roomDisplay: String, minsLeft: Int, lang: AppLanguage) = loc(
        lang,
        "🔔 Currently in **$subject** (room $roomDisplay).\nTime left until bell: **$minsLeft min**.",
        "🔔 Hazırda **$subject** gedir (otaq $roomDisplay).\nZəngə qalıb: **$minsLeft dəq**.",
        "🔔 Сейчас идёт **$subject** (каб. $roomDisplay).\nДо звонка осталось: **$minsLeft мин**."
    )

    fun nextLessonMsg(subject: String, startTime: String, roomDisplay: String, minsToNext: Int, lang: AppLanguage) = loc(
        lang,
        "⏳ Next class: **$subject** at $startTime (room $roomDisplay).\nStarts in **$minsToNext min**.",
        "⏳ Növbəti dərs: **$subject** saat $startTime (otaq $roomDisplay).\nBaşlayır: **$minsToNext dəq** sonra.",
        "⏳ Следующий урок: **$subject** в $startTime (каб. $roomDisplay).\nНачнётся через **$minsToNext мин**."
    )

    fun allLessonsCompletedToday(lang: AppLanguage) = loc(
        lang,
        "All classes for today are finished! Great job! 🎉",
        "Bu günkü bütün dərslər bitdi! Əla iş! 🎉",
        "Все уроки на сегодня уже завершены! Отличная работа! 🎉"
    )

    fun noHomeworkRecorded(lang: AppLanguage) = loc(
        lang,
        "🎉 Awesome! No homework recorded — everything is clear!",
        "🎉 Əla! Ev tapşırığı yazılmayıb, hər şey təmizdir!",
        "🎉 Отлично! Домашних заданий не записано, все чисто!"
    )

    fun recordedHomeworkHeader(lang: AppLanguage) = loc(
        lang,
        "📝 **Recorded homework:**\n\n",
        "📝 **Yazılmış ev tapşırıqları:**\n\n",
        "📝 **Записанные домашние задания:**\n\n"
    )

    fun hwDoneTag(lang: AppLanguage) = loc(
        lang, "✅ (Done)", "✅ (Hazırdır)", "✅ (Сделано)"
    )

    fun hwPendingTag(lang: AppLanguage) = loc(
        lang, "⏳ (Pending)", "⏳ (Edilməyib)", "⏳ (Не сделано)"
    )

    fun lessonAddedMsg(subject: String, dayName: String, start: String, end: String, room: String, lang: AppLanguage): String {
        val roomPart = if (room.isNotBlank()) roomShortTag(room, lang) else ""
        return loc(
            lang,
            "✅ Lesson **$subject** added!\n\n📅 **$dayName**\n⏰ **$start – $end**$roomPart",
            "✅ **$subject** dərsi əlavə edildi!\n\n📅 **$dayName**\n⏰ **$start – $end**$roomPart",
            "✅ Урок **$subject** успешно добавлен!\n\n📅 **$dayName**\n⏰ **$start – $end**$roomPart"
        )
    }

    fun lessonDeletedMsg(subject: String, dayName: String, start: String, lang: AppLanguage) = loc(
        lang,
        "🗑️ Lesson **$subject** ($dayName, $start) removed from schedule.",
        "🗑️ **$subject** ($dayName, $start) dərsi cədvəldən silindi.",
        "🗑️ Урок **$subject** ($dayName, $start) успешно удалён из расписания."
    )

    fun lessonNotFoundToDelete(lang: AppLanguage) = loc(
        lang,
        "Could not find that lesson to delete. Check the subject name and day.",
        "Silinəcək belə bir dərs tapılmadı. Fənnin adını və günü yoxla.",
        "Не удалось найти такой урок для удаления. Проверь название предмета и день недели."
    )

    fun hwMarkedDoneMsg(subject: String, lang: AppLanguage) = loc(
        lang,
        "🎉 Homework for **$subject** marked as completed!",
        "🎉 **$subject** üzrə ev tapşırığı yerinə yetirildi!",
        "🎉 Домашнее задание по **$subject** отмечено как выполненное!"
    )

    fun hwSavedMsg(subject: String, hwText: String, lang: AppLanguage) = loc(
        lang,
        "📝 Homework for **$subject** saved:\n\"$hwText\"",
        "📝 **$subject** üzrə tapşırıq saxlanıldı:\n«$hwText»",
        "📝 Домашнее задание по **$subject** успешно сохранено:\n«$hwText»"
    )

    fun todaySummaryEmpty(dayName: String, lang: AppLanguage) = loc(
        lang,
        "No classes on $dayName. Enjoy your free time!",
        "$dayName dərs yoxdur. Dincələ və ya öz işlərinlə məşğul ola bilərsən!",
        "На $dayName уроков нет. Можно отдохнуть или заняться своими делами!"
    )

    fun todaySummaryIntro(dayName: String, count: Int, lang: AppLanguage) = loc(
        lang,
        "Hi! Today is $dayName, you have $count classes: ",
        "Salam! Bu gün $dayName, $count dərsin var: ",
        "Привет! Сегодня $dayName, у тебя $count уроков: "
    )

    fun todaySummaryItem(idx: Int, subject: String, startTime: String, room: String, lang: AppLanguage): String {
        val r = if (room.isNotBlank()) roomShortTag(room, lang) else ""
        return "$idx — $subject ($startTime)$r. "
    }

    fun todaySummaryHwNote(subject: String, hw: String, lang: AppLanguage) = loc(
        lang,
        "Note: you have homework for $subject: $hw.",
        "Diqqət: $subject fənnindən ev tapşırığı var: $hw.",
        "Обрати внимание: по $subject есть домашнее задание: $hw."
    )

    fun studyDiscriminant(lang: AppLanguage) = loc(
        lang,
        "📐 **Discriminant formula:**\n\nD = b² - 4ac\n\n• **D > 0** → 2 real roots: x₁,₂ = (-b ± √D) / (2a)\n• **D = 0** → 1 root: x = -b / (2a)\n• **D < 0** → no real roots.",
        "📐 **Diskriminant düsturu:**\n\nD = b² - 4ac\n\n• **D > 0** → 2 kök: x₁,₂ = (-b ± √D) / (2a)\n• **D = 0** → 1 kök: x = -b / (2a)\n• **D < 0** → həqiqi kökü yoxdur.",
        "📐 **Формула дискриминанта:**\n\nD = b² - 4ac\n\n• Если **D > 0** — уравнение имеет **2 разных корня**:\n  x₁,₂ = (-b ± √D) / (2a)\n• Если **D = 0** — **1 корень**:\n  x = -b / (2a)\n• Если **D < 0** — действительных корней **нет**."
    )

    fun studyPythagoras(lang: AppLanguage) = loc(
        lang,
        "📐 **Pythagorean Theorem:**\n\nIn a right triangle, c² = a² + b²\n\nSo: c = √(a² + b²) and a = √(c² - b²).",
        "📐 **Pifaqor teoremi:**\n\nDüzbucaqlı üçbucaqda hipotenuzun kvadratı katetlərin kvadratları cəminə bərabərdir: c² = a² + b².",
        "📐 **Теорема Пифагора:**\n\nВ прямоугольном треугольнике квадрат длины гипотенузы равен сумме квадратов длин катетов:\n\nc² = a² + b²\n\nОтсюда:\nc = √(a² + b²)\na = √(c² - b²)"
    )

    fun studyNewton(lang: AppLanguage) = loc(
        lang,
        "⚡ **Newton's Laws of Motion:**\n\n1. Inertia: body stays at rest/uniform motion unless net force acts.\n2. F = m · a.\n3. Action & reaction: F₁ = -F₂.",
        "⚡ **Nyuton qanunları:**\n\n1. Ətalət qanunu.\n2. F = m · a.\n3. Təsir və əks-təsir: F₁ = -F₂.",
        "⚡ **Законы Ньютона:**\n\n1. **Первый закон (инерции):** тело остаётся в покое или движется прямолинейно и равномерно, пока на него не действуют силы.\n2. **Второй закон (основной):** F = m · a (сила равна массе, умноженной на ускорение).\n3. **Третий закон (действия и противодействия):** сила действия равна по модулю и противоположна по направлению силе противодействия (F₁ = -F₂)."
    )

    fun studyOhm(lang: AppLanguage) = loc(
        lang,
        "⚡ **Ohm's Law:**\n\nI = U / R\n• **I** — Current (A)\n• **U** — Voltage (V)\n• **R** — Resistance (Ω)",
        "⚡ **Om qanunu:**\n\nI = U / R (I — cərəyan şiddəti, U — gərginlik, R — müqavimət)",
        "⚡ **Закон Ома для участка цепи:**\n\nI = U / R\n\n• **I** — сила тока (в Амперах, А)\n• **U** — напряжение (в Вольтах, В)\n• **R** — сопротивление (в Омах, Ом)"
    )

    fun studyTsyaTsyas(lang: AppLanguage) = loc(
        lang,
        "✍️ **Russian verb rule «-тся / -ться»:**\n\nAsk the question:\n• «Что дела**ть**?» → write **-ться** (*учиться*).\n• «Что дела**ет**?» → write **-тся** (*учится*).",
        "✍️ **Rus dilində «-тся / -ться» qaydası:**\n\n• «Что делать?» (nə etmək?) → **-ться**\n• «Что делает?» (nə edir?) → **-тся**",
        "✍️ **Правило «-тся» и «-ться» в глаголах:**\n\nЗадайте вопрос к глаголу:\n• Если в вопросе **есть мягкий знак** («Что дела**ть**?», «Что сдела**ть**?») — пишется **-ться** (*учиться, улыбаться*).\n• Если в вопросе **нет мягкого знака** («Что дела**ет**?», «Что сдела**ет**?») — пишется **-тся** (*учится, улыбается*)."
    )

    fun studyFsu(lang: AppLanguage) = loc(
        lang,
        "📐 **Algebraic Identities:**\n\n1. (a + b)² = a² + 2ab + b²\n2. (a - b)² = a² - 2ab + b²\n3. a² - b² = (a - b)(a + b)\n4. (a + b)³ = a³ + 3a²b + 3ab² + b³\n5. a³ + b³ = (a + b)(a² - ab + b²)",
        "📐 **Müxtəsər vurma düsturları:**\n\n1. (a + b)² = a² + 2ab + b²\n2. (a - b)² = a² - 2ab + b²\n3. a² - b² = (a - b)(a + b)\n4. (a + b)³ = a³ + 3a²b + 3ab² + b³\n5. a³ + b³ = (a + b)(a² - ab + b²)",
        "📐 **Основные формулы сокращенного умножения (ФСУ):**\n\n1. Квадрат суммы: (a + b)² = a² + 2ab + b²\n2. Квадрат разности: (a - b)² = a² - 2ab + b²\n3. Разность квадратов: a² - b² = (a - b)(a + b)\n4. Куб суммы: (a + b)³ = a³ + 3a²b + 3ab² + b³\n5. Сумма кубов: a³ + b³ = (a + b)(a² - ab + b²)"
    )

    fun studyExamTips(lang: AppLanguage) = loc(
        lang,
        "🔥 **Hex Exam Prep Tips:**\n\n1. Write key formulas on a cheat sheet by hand.\n2. Solve 2–3 practice problems instead of just re-reading.\n3. Get good sleep!\n4. Do easy tasks first, then tackle hard ones.\n\nYou've got this! 🚀",
        "🔥 **Yoxlama üçün Hex məsləhətləri:**\n\n1. Əsas düsturları əl ilə qeyd et.\n2. 2-3 nümunə məsələ həll et.\n3. Yaxşı yat!\n4. Əvvəl asan sualları həll et. Uğurlar! 🚀",
        "🔥 **Советы Hex перед контрольной:**\n\n1. **Повтори ключевые формулы и правила** — выпиши их на отдельный листок от руки.\n2. **Реши 2-3 типовые задачи**, а не просто перечитывай конспект.\n3. **Выспись!** Мозг структурирует знания во время сна.\n4. **На контрольной:** сначала реши все лёгкие задания, а сложные оставь на вторую половину времени.\n\nТы обязательно справишься! 🚀"
    )

    fun smartFallback(lang: AppLanguage) = loc(
        lang,
        "✨ **Hex:** I read your request carefully.\n\nI can:\n• **Manage schedule:** \"Add lesson Math on Tuesday at 10:00\"\n• **Manage homework:** \"What's my homework?\"\n• **Explain topics:** math formulas, physics laws & study tips!\n\nHow can I help right now?",
        "✨ **Hex:** Sorğunu diqqətlə oxudum.\n\nMən:\n• **Cədvəli idarə edirəm** (əlavə et, sil)\n• **Ev tapşırıqlarına baxıram**\n• **Dərs mövzularını izah edirəm**\n\nİndi sənə necə kömək edim?",
        "✨ **Hex (Гекс):** Я внимательно изучил твой запрос.\n\nЯ умею:\n• **Управлять расписанием:** «Добавь урок Алгебра во вторник в 10:00 в каб. 302» или «Удали физику»\n• **Помогать с домашкой:** «Что задано?» или «Запиши домашку по истории: параграф 14»\n• **Объяснять школьные темы:** формулы по алгебре, законы физики, правила русского языка!\n\nЧем могу помочь прямо сейчас?"
    )

    fun aiCloudMissingKeys(lang: AppLanguage) = loc(
        lang,
        "Hex AI online mode isn't configured yet. Set `CLOUDFLARE_ACCOUNT_ID` and `CLOUDFLARE_API_KEY` in project secrets to enable full AI answers.\n\nFor now, schedule commands and built-in formulas still work!",
        "Hex AI onlayn rejimi hələ quraşdırılmayıb. Tam cavablar üçün `CLOUDFLARE_ACCOUNT_ID` və `CLOUDFLARE_API_KEY` açarlarını layihənin Secrets bölməsinə əlavə edin.\n\nHazırda cədvəl əmrləri və daxili düsturlar işləyir!",
        "Онлайн-режим Hex AI пока не настроен. Добавьте `CLOUDFLARE_ACCOUNT_ID` и `CLOUDFLARE_API_KEY` в панель Secrets, чтобы включить полные ответы ИИ.\n\nПока что команды расписания и встроенные шпаргалки работают!"
    )

    fun aiCloudAuthError(code: Int, lang: AppLanguage) = loc(
        lang,
        "Hex AI couldn't authenticate with Cloudflare Workers AI (HTTP $code). Check `CLOUDFLARE_ACCOUNT_ID` and `CLOUDFLARE_API_KEY`.",
        "Hex AI Cloudflare Workers AI ilə təsdiqlənə bilmədi (HTTP $code). `CLOUDFLARE_ACCOUNT_ID` və `CLOUDFLARE_API_KEY` dəyərlərini yoxlayın.",
        "Hex AI не прошёл авторизацию в Cloudflare Workers AI (HTTP $code). Проверьте `CLOUDFLARE_ACCOUNT_ID` и `CLOUDFLARE_API_KEY`."
    )

    fun aiCloudRateLimitError(lang: AppLanguage) = loc(
        lang,
        "Cloudflare Workers AI rate limit reached. Please try again in a moment.",
        "Cloudflare Workers AI limitinə çatıldı. Bir az sonra yenidən cəhd edin.",
        "Превышен лимит запросов Cloudflare Workers AI. Попробуйте чуть позже."
    )

    fun aiCloudRequestError(detail: String, lang: AppLanguage) = loc(
        lang,
        "Couldn't reach Hex AI right now: $detail. Please check your connection and try again.",
        "Hazırda Hex AI ilə əlaqə qurmaq mümkün olmadı: $detail. İnternet bağlantısını yoxlayıb yenidən cəhd edin.",
        "Не удалось получить ответ от Hex AI: $detail. Проверьте подключение и попробуйте снова."
    )
}
