package com.example.ui.localization

object AppL10nDialogsUi {

    // --- TablicsPremiumDialog ---
    fun premiumActiveSubtitle(lang: AppLanguage) = loc(
        lang,
        "Active subscription • All features unlocked",
        "Aktiv abunəlik • Bütün funksiyalar açıqdır",
        "Подписка активна • Все функции открыты"
    )

    fun premiumPromoSubtitle(lang: AppLanguage) = loc(
        lang,
        "Unlock full access to Tablics",
        "Tablics-ə tam giriş əldə et",
        "Откройте полный доступ к Tablics"
    )

    fun subscriptionStatusLabel(lang: AppLanguage) = loc(
        lang,
        "Subscription status", "Abunəlik statusu", "Статус подписки"
    )

    fun premiumActivePlanTitle(lang: AppLanguage) = loc(
        lang,
        "Tablics Premium Active", "Tablics Premium Aktivdir", "Tablics Premium Активен"
    )

    fun tariffPlanTitle(lang: AppLanguage) = loc(
        lang,
        "Tablics Premium Plan", "Tablics Premium Tarifi", "Тариф Tablics Premium"
    )

    fun activePlanBadgeDesc(lang: AppLanguage) = loc(
        lang,
        "All exclusive features unlocked",
        "Bütün eksklüziv imkanlar açıqdır",
        "Все эксклюзивные возможности разблокированы"
    )

    fun tariffPromoDesc(lang: AppLanguage) = loc(
        lang,
        "Monthly subscription via RuStore Pay",
        "RuStore Pay ilə aylıq abunəlik",
        "Ежемесячная подписка через RuStore Pay"
    )

    fun activeChipBadge(lang: AppLanguage) = loc(
        lang, "ACTIVE", "AKTİV", "АКТИВНА"
    )

    fun whatsIncludedHeader(lang: AppLanguage) = loc(
        lang,
        "What's included:", "Abunəliyə daxildir:", "Что входит в подписку:"
    )

    fun premFeatThemesTitle(lang: AppLanguage) = loc(
        lang, "All themes & rare skins", "Bütün temalar və nadir skinlər", "Все темы и редкие скины"
    )

    fun premFeatThemesDesc(lang: AppLanguage) = loc(
        lang,
        "Aurora Borealis, Solar Gold & Neon sets",
        "Qütb İşığı, Günəş Qızılı və Neon",
        "Доступ к Северному сиянию, Золоту и Неону"
    )

    fun premFeatAiTitle(lang: AppLanguage) = loc(
        lang, "Unlimited Hex AI assistant", "Limitsiz Hex AI köməkçisi", "Безлимитный ИИ-ассистент Hex"
    )

    fun premFeatAiDesc(lang: AppLanguage) = loc(
        lang,
        "Priority homework help and voice commands",
        "Tapşırıqlara kömək və səsli əmrlər",
        "Приоритетная помощь с Д/З и голосовые команды"
    )

    fun premFeatCloudTitle(lang: AppLanguage) = loc(
        lang, "Cloud Backup & Sync Pro", "Bulud nüsxə və Sinxronizasiya Pro", "Облачный бэкап и Sync Pro"
    )

    fun premFeatCloudDesc(lang: AppLanguage) = loc(
        lang,
        "Instant schedule transfer across all devices",
        "Cədvəlin bütün cihazlara ani ötürülməsi",
        "Мгновенный перенос расписания на все устройства"
    )

    fun premFeatWidgetsTitle(lang: AppLanguage) = loc(
        lang, "Widgets & Now Bar customization", "Vidcetlər və Now Bar fərdiləşdirməsi", "Виджеты и кастомизация Now Bar"
    )

    fun premFeatWidgetsDesc(lang: AppLanguage) = loc(
        lang,
        "Lockscreen live lesson countdown",
        "Kilid ekranında canlı dərs taymeri",
        "Живой таймер уроков на экране блокировки"
    )

    fun premFeatNoAdsTitle(lang: AppLanguage) = loc(
        lang, "Ad-free & Developer support", "Reklamsız və tərtibatçıya dəstək", "Без рекламы и поддержка автора"
    )

    fun premFeatNoAdsDesc(lang: AppLanguage) = loc(
        lang,
        "Support independent Tablics updates",
        "Müstəqil Tablics layihəsinin inkişafına kömək",
        "Помощь в развитии независимого проекта Tablics"
    )

    fun ruStoreFooterNote(lang: AppLanguage) = loc(
        lang,
        "Secure payment via RuStore (SBP, bank cards, SberPay, T-Pay). Managed in RuStore.",
        "RuStore vasitəsilə təhlükəsiz ödəniş (kartlar, SBP). Abunəlik RuStore-da idarə olunur.",
        "Безопасная оплата через RuStore (СБП, карты, SberPay, T-Pay). Подписка продлевается в RuStore."
    )

    fun paymentWindowErr(err: String, lang: AppLanguage) = loc(
        lang,
        "Could not open payment window: $err",
        "Ödəniş pəncərəsi açılmadı: $err",
        "Ошибка получения окна оплаты: $err"
    )

    fun processingPayment(lang: AppLanguage) = loc(
        lang,
        "Processing payment...", "Ödəniş emal edilir...", "Обработка оплаты..."
    )

    fun buyViaRuStoreBtn(lang: AppLanguage) = loc(
        lang,
        "Buy via RuStore", "RuStore ilə al", "Купить через RuStore"
    )

    fun restorePurchasesBtn(lang: AppLanguage) = loc(
        lang,
        "Restore purchases", "Alışları bərpa et", "Восстановить покупки"
    )

    // --- StreaksAchievementsDialog ---
    fun streakTabTitle(idx: Int, lang: AppLanguage): String = when (idx) {
        0 -> loc(lang, "Streak", "Seriya", "Стрик")
        1 -> loc(lang, "Badges", "Nailiyyətlər", "Награды")
        2 -> loc(lang, "Freeze", "Dondurma", "Заморозка")
        else -> loc(lang, "Setup", "Ayarlar", "Настройки")
    }

    fun streakWeeksUnitShort(hasSaturday: Boolean, lang: AppLanguage): String {
        val d = if (hasSaturday) 6 else 5
        return loc(lang, "$d-d wk", "$d gün", "$d-дн.")
    }

    fun daysInStreakText(days: Int, lang: AppLanguage) = loc(
        lang, "$days d. streak!", "$days gün ardıcıl!", "$days дн. в ударе!"
    )

    fun weekSeriesSummary(weeks: Int, best: Int, lang: AppLanguage) = loc(
        lang,
        "Week streak: $weeks • Record: $best wk",
        "Həftə seriyası: $weeks • Rekord: $best həftə",
        "Недельная серия: $weeks • Рекорд: $best нед."
    )

    fun shieldCountLabel(count: Int, lang: AppLanguage) = loc(
        lang, "Shield: $count", "Qalxan: $count", "Щит: $count"
    )

    fun levelAndTitleLabel(level: Int, title: String, lang: AppLanguage) = loc(
        lang, "Level $level: $title", "Səviyyə $level: $title", "Уровень $level: $title"
    )

    fun todayStatusHeader(lang: AppLanguage) = loc(
        lang, "Today's status:", "Bu günün statusu:", "Статус на сегодня:"
    )

    fun todayStatusRest(lang: AppLanguage) = loc(
        lang,
        "Day off (streak will not break)",
        "İstirahət günüdür (seriya qırılmır)",
        "Выходной день (стрик не сгорит)"
    )

    fun todayStatusPerfect(lang: AppLanguage) = loc(
        lang,
        "All classes attended! +1 day to streak",
        "Bütün dərslərdə iştirak etdiniz! +1 gün",
        "Все уроки посещены! +1 день к стрику"
    )

    fun todayStatusProgress(done: Int, total: Int, lang: AppLanguage) = loc(
        lang,
        "Attended $done of $total classes",
        "$total dərsdən $done-də iştirak edilib",
        "Посещено $done из $total уроков"
    )

    fun todayStatusNoLessons(lang: AppLanguage) = loc(
        lang,
        "No classes today", "Bu gün dərs yoxdur", "Сегодня уроков нет"
    )

    fun countingRulesTitle(lang: AppLanguage) = loc(
        lang, "Counting rules:", "Hesablama qaydaları:", "Правила подсчёта:"
    )

    fun ruleSunRest(lang: AppLanguage) = loc(
        lang,
        "• Sunday is always a rest day (exempt).",
        "• Bazar günü həmişə istirahətdir (hesablanmır).",
        "• Воскресенье всегда выходной (не считывается)."
    )

    fun ruleSatCountry(country: String, hasSaturday: Boolean, lang: AppLanguage) = if (hasSaturday) {
        loc(
            lang,
            "• In $country, Saturday is a school day (attendance counted).",
            "• $country üçün Şənbə dərs günüdür (nəzərə alınır).",
            "• В стране $country суббота — учебный день (считается)."
        )
    } else {
        loc(
            lang,
            "• In $country, Saturday is a day off (exempt).",
            "• $country üçün Şənbə istirahət günüdür (hesablanmır).",
            "• В стране $country суббота — выходной (пропуск не сбивает стрик)."
        )
    }

    fun ruleFullWeekBonus(hasSaturday: Boolean, lang: AppLanguage): String {
        val d = if (hasSaturday) 6 else 5
        return loc(
            lang,
            "• 100% weekly attendance ($d school days) adds +1 week streak.",
            "• Həftəlik 100% davamiyyət ($d gün) +1 həftəlik seriya verir.",
            "• 100% посещаемость недели ($d уч. дн.) даёт +1 неделю стрика."
        )
    }

    fun filterAllCount(count: Int, lang: AppLanguage) = AppL10nDialogsExtra.allFilterLabel(count, lang)

    fun filterUnlockedCount(count: Int, lang: AppLanguage) = loc(
        lang,
        "Unlocked ($count)", "Alınanlar ($count)", "Открыто ($count)"
    )

    fun filterInProgress(lang: AppLanguage) = loc(
        lang, "In progress", "Prosesdə", "В процессе"
    )

    fun unlockedWithXp(xp: Int, lang: AppLanguage) = loc(
        lang, "Unlocked (+$xp XP)", "Alındı (+$xp XP)", "Разблокировано (+$xp XP)"
    )

    fun freezeShopTitle(lang: AppLanguage) = loc(
        lang, "Streak Freeze Shop", "Dondurma Mağazası", "Магазин заморозок"
    )

    fun freezeShopSub(lang: AppLanguage) = loc(
        lang,
        "Protect your streak if you accidentally miss a school day!",
        "Dərsi təsadüfən buraxsanız seriyanızı qoruyun!",
        "Защитите ваш ударный режим, если случайно пропустили учебный день!"
    )

    fun balanceLabelShort(balance: Int, lang: AppLanguage) = loc(
        lang, "Balance: $balance TabCoins", "Balans: $balance TabCoins", "Баланс: $balance TabCoins"
    )

    fun freezesAvailable(count: Int, lang: AppLanguage) = loc(
        lang, "Available freezes: $count", "Mövcud dondurma: $count", "Доступно заморозок: $count"
    )

    fun twoFreezesTitle(lang: AppLanguage) = loc(
        lang, "2 Streak Freezes", "2 Dondurma", "2 Заморозки стрика"
    )

    fun twoFreezesSub(lang: AppLanguage) = loc(
        lang,
        "Protects against 2 missed school days",
        "2 buraxılmış dərs gününü qoruyur",
        "Защитят 2 пропущенных учебных дня"
    )

    fun buyTwoFreezesBtn(lang: AppLanguage) = loc(
        lang,
        "Buy 2 freezes for 600 TabCoins",
        "600 TabCoins-ə 2 dondurma al",
        "Купить 2 заморозки за 600 TabCoins"
    )

    fun boughtTwoFreezesToast(lang: AppLanguage) = loc(
        lang,
        "Bought 2 freezes! ❄️ (-600 TabCoins)",
        "2 dondurma alındı! ❄️ (-600 TabCoins)",
        "Куплено 2 заморозки! ❄️ (-600 TabCoins)"
    )

    fun need600CoinsToast(lang: AppLanguage) = loc(
        lang,
        "Need 600 TabCoins to purchase!",
        "Almaq üçün 600 TabCoins lazımdır!",
        "Недостаточно средств! Нужно 600 TabCoins."
    )

    fun howToEarnCoinsTitle(lang: AppLanguage) = loc(
        lang, "How to earn TabCoins?", "TabCoins necə qazanmaq olar?", "Как заработать TabCoins?"
    )

    fun howToEarnCoinsBody(lang: AppLanguage) = loc(
        lang,
        "• Attending classes per day: +100 TabCoins\n• Completing homework: +50 TabCoins\n• Welcome bonus in Tablics: +100 TabCoins",
        "• Günlük dərsə davamiyyət: +100 TabCoins\n• Ev tapşırığının icrası: +50 TabCoins\n• Tablics qarşılama bonusu: +100 TabCoins",
        "• Посещение школы в день: +100 TabCoins\n• Выполнение Д/З: +50 TabCoins\n• Бонус за старт в Tablics: +100 TabCoins"
    )

    fun countryAndScheduleTitle(lang: AppLanguage) = loc(
        lang, "Country & school schedule", "Ölkə və dərs cədvəli", "Страна и учебный график"
    )

    fun countryAndScheduleSub(lang: AppLanguage) = loc(
        lang,
        "Weekend rules depend on your selected country. Choose where you study:",
        "İstirahət günləri qaydası ölkədən asılıdır. Təhsil aldığınız ölkəni seçin:",
        "Правила выходных дней зависят от выбранной страны. Выберите страну, в которой вы учитесь:"
    )

    fun countryUpdatedToast(countryName: String, lang: AppLanguage) = loc(
        lang,
        "Country updated: $countryName",
        "Ölkə yeniləndi: $countryName",
        "Страна обновлена: $countryName"
    )

    fun premUnlimitedTitle(lang: AppLanguage) = loc(
        lang,
        "Unlimited subjects & schedules",
        "Limitsiz fənlər və cədvəllər",
        "Неограниченные предметы и расписания"
    )

    fun premUnlimitedDesc(lang: AppLanguage) = loc(
        lang,
        "Add any number of classes, templates and notes without limits",
        "İstənilən sayda dərs, şablon və qeyd əlavə edin",
        "Добавляйте любое количество уроков, шаблонов и заметок без ограничений"
    )

    fun premBadgeTitle(lang: AppLanguage) = loc(
        lang,
        "Premium profile badge",
        "Profildə Premium nişanı",
        "Премиум-бейдж в профиле"
    )

    fun premBadgeDesc(lang: AppLanguage) = loc(
        lang,
        "Golden Tablics Premium badge on your home screen",
        "Əsas ekranda qızılı Tablics Premium nişanı",
        "Золотой знак отличия Tablics Premium на главном экране"
    )

    fun streakHeroWeeksSub(weeks: Int, lang: AppLanguage) = if (weeks > 0) {
        loc(
            lang,
            "Streak: $weeks full weeks without absences",
            "Seriya: $weeks tam həftə buraxılışsız",
            "Серия: $weeks полных недель без пропусков"
        )
    } else {
        loc(
            lang,
            "Streak with zero missed classes",
            "Heç bir dərs buraxmadan seriya",
            "Серия без единого пропуска пар"
        )
    }

    fun todayRestFullMsg(hasSaturday: Boolean, lang: AppLanguage): String {
        val restDayName = if (hasSaturday) {
            Strings.dayName(7, lang)
        } else {
            "${Strings.dayName(6, lang)} / ${Strings.dayName(7, lang)}"
        }
        return loc(
            lang,
            "🌴 Today is a day off ($restDayName). Your streak is protected!",
            "🌴 Bu gün istirahət günüdür ($restDayName). Seriyanız qorunur!",
            "🌴 Сегодня выходной день ($restDayName). Ударный режим защищён и не сбрасывается!"
        )
    }

    fun todayNoLessonsKeepMsg(lang: AppLanguage) = loc(
        lang,
        "No classes scheduled today. Your streak stays intact!",
        "Bu gün cədvəldə dərs yoxdur. Seriyanız qorunur!",
        "В расписании на сегодня нет уроков. Серия сохраняется!"
    )

    fun todayPerfectXpMsg(count: Int, lang: AppLanguage) = loc(
        lang,
        "🎉 Perfect! All $count classes attended today. +25 XP!",
        "🎉 Əla! Bu gün bütün $count dərsdə iştirak etdiniz. +25 XP!",
        "🎉 Идеально! Все $count уроков сегодня посещены. +25 XP к прогрессу!"
    )

    fun todayProgressPromptMsg(done: Int, total: Int, lang: AppLanguage) = loc(
        lang,
        "Attended $done of $total classes. Mark all classes to keep your streak!",
        "$total dərsdən $done-də iştirak edilib. Seriyanı saxlamaq üçün hamısını qeyd edin!",
        "Посещено $done из $total уроков. Отметьте все уроки, чтобы продолжить стрик!"
    )

    fun freezeActivatedToast(lang: AppLanguage) = loc(
        lang,
        "Freeze activated! Streak protected ❄️",
        "Dondurma aktivləşdirildi! Seriya qorundu ❄️",
        "Заморозка активирована! Серия защищена ❄️"
    )

    fun noFreezesToast(lang: AppLanguage) = loc(
        lang,
        "No freezes available",
        "Mövcud dondurma yoxdur",
        "Нет доступных заморозок"
    )

    fun freezeAddedToast(lang: AppLanguage) = loc(
        lang,
        "Streak freeze added (+1) 🛡️",
        "Seriya dondurması əlavə edildi (+1) 🛡️",
        "Добавлена заморозка стрика (+1) 🛡️"
    )

    fun freezesCountHeader(count: Int, lang: AppLanguage) = loc(
        lang,
        "Streak freezes: $count",
        "Seriya dondurmaları: $count əd.",
        "Заморозки серии: $count шт."
    )

    fun freezesHeroDesc(lang: AppLanguage) = loc(
        lang,
        "A freeze saves your streak if you miss a school day due to illness or events. Your streak stays alive!",
        "Xəstəlik və ya tədbir səbəbindən dərsi buraxsanız, dondurma seriyanızı xilas edir!",
        "Заморозка спасает стрик, если вы пропустили учебный день из-за болезни или соревнований. Серия не сгорит!"
    )

    fun useFreezeBtn(lang: AppLanguage) = loc(
        lang, "Use", "İstifadə et", "Использовать"
    )

    fun addFreezeBtn(lang: AppLanguage) = loc(
        lang, "Add (+1)", "Əlavə et (+1)", "Добавить (+1)"
    )
}
