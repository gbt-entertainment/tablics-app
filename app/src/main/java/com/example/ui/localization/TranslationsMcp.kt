package com.example.ui.localization

object AppL10nMcp {
    fun sectionTitle(lang: AppLanguage) = loc(
        lang,
        en = "ChatGPT & MCP",
        az = "ChatGPT və MCP",
        ru = "ChatGPT и MCP"
    )

    fun sectionSubtitle(lang: AppLanguage) = loc(
        lang,
        en = "Connect your Tablics schedule and homework to ChatGPT using OAuth 2.1 or a personal Bearer token (timezone: Asia/Baku).",
        az = "Tablics cədvəlini və ev tapşırıqlarını OAuth 2.1 və ya şəxsi Bearer token ilə ChatGPT-yə qoşun (saat qurşağı: Asia/Baku).",
        ru = "Подключите ваше расписание и домашние задания к ChatGPT через OAuth 2.1 или персональный токен (часовой пояс: Asia/Baku)."
    )

    fun endpointLabel(lang: AppLanguage) = loc(
        lang, "MCP server URL", "MCP server ünvanı", "Адрес MCP-сервера"
    )

    fun copyUrl(lang: AppLanguage) = loc(
        lang, "Copy URL", "Ünvanı kopyala", "Скопировать URL"
    )

    fun copiedToast(lang: AppLanguage) = loc(
        lang, "Copied to clipboard", "Buferə kopyalandı", "Скопировано"
    )

    fun connectBtn(lang: AppLanguage) = loc(
        lang, "Connect ChatGPT", "ChatGPT-ni qoş", "Подключить ChatGPT"
    )

    fun sessionsBtn(lang: AppLanguage) = loc(
        lang, "Connections", "Qoşulmalar", "Подключения"
    )

    fun dialogTitle(lang: AppLanguage) = loc(
        lang, "Authorize ChatGPT (MCP)", "ChatGPT avtorizasiyası (MCP)", "Авторизация ChatGPT (MCP)"
    )

    fun dialogDesc(cardId: String, lang: AppLanguage) = loc(
        lang,
        en = "Enter password for Card ID $cardId to confirm ownership. Passwords are never saved here.",
        az = "Sahibliyi təsdiqləmək üçün ID $cardId şifrəsini daxil edin. Şifrə burada saxlanılmır.",
        ru = "Введите пароль от Card ID $cardId для подтверждения. Пароль не сохраняется."
    )

    fun passwordLabel(lang: AppLanguage) = loc(
        lang, "Account password", "Hesab şifrəsi", "Пароль аккаунта"
    )

    fun labelField(lang: AppLanguage) = loc(
        lang, "Device / connection label", "Qoşulma adı", "Название подключения"
    )

    fun modeLinkCode(lang: AppLanguage) = loc(
        lang, "6-digit OAuth code", "6 rəqəmli OAuth kodu", "6-значный код OAuth"
    )

    fun modeDirectToken(lang: AppLanguage) = loc(
        lang, "Bearer token", "Bearer token", "Bearer-токен"
    )

    fun generateBtn(lang: AppLanguage) = loc(
        lang, "Generate", "Yarat", "Создать"
    )

    fun loadSessionsBtn(lang: AppLanguage) = loc(
        lang, "Load active sessions", "Aktiv sessiyaları göstər", "Показать подключения"
    )

    fun linkCodeReadyTitle(lang: AppLanguage) = loc(
        lang,
        en = "One-time link code (10 min)",
        az = "Birdəfəlik qoşulma kodu (10 dəq)",
        ru = "Одноразовый код подключения (10 мин)"
    )

    fun linkCodeHint(lang: AppLanguage) = loc(
        lang,
        en = "Enter this code on the Tablics OAuth screen when ChatGPT connects.",
        az = "ChatGPT qoşularkən bu kodu Tablics OAuth səhifəsində daxil edin.",
        ru = "Введите этот код на странице авторизации Tablics при подключении в ChatGPT."
    )

    fun tokenReadyTitle(lang: AppLanguage) = loc(
        lang,
        en = "Personal Bearer token (shown once)",
        az = "Şəxsi Bearer token (bir dəfə göstərilir)",
        ru = "Персональный Bearer-токен (показывается один раз)"
    )

    fun tokenReadyHint(lang: AppLanguage) = loc(
        lang,
        en = "Copy it now and store securely. Only a hash is stored on the server.",
        az = "İndi kopyalayıb təhlükəsiz saxlayın. Serverdə yalnız heş saxlanılır.",
        ru = "Скопируйте токен сейчас — на сервере хранится только его хеш."
    )

    fun hideSecretBtn(lang: AppLanguage) = loc(
        lang, "Hide", "Gizlət", "Скрыть"
    )

    fun activeSessionsTitle(lang: AppLanguage) = loc(
        lang, "Active ChatGPT connections", "Aktiv ChatGPT qoşulmaları", "Активные подключения ChatGPT"
    )

    fun noActiveSessions(lang: AppLanguage) = loc(
        lang, "No active connections yet.", "Aktiv qoşulma yoxdur.", "Активных подключений пока нет."
    )

    fun revokeBtn(lang: AppLanguage) = loc(
        lang, "Revoke", "Ləğv et", "Отозвать"
    )

    fun revokeAllBtn(lang: AppLanguage) = loc(
        lang, "Disconnect all", "Hamısını ayır", "Отключить все"
    )

    fun eventsTitle(lang: AppLanguage) = loc(
        lang, "School events (synced to MCP)", "Məktəb tədbirləri (MCP ilə sinxron)", "Школьные мероприятия (для ChatGPT)"
    )

    fun addEventBtn(lang: AppLanguage) = loc(
        lang, "Add event", "Tədbir əlavə et", "Добавить мероприятие"
    )

    fun noEventsText(lang: AppLanguage) = loc(
        lang,
        en = "No school events added yet. Control works from your schedule also appear automatically in ChatGPT.",
        az = "Hələ məktəb tədbiri əlavə edilməyib. Cədvəldəki yoxlama işləri ChatGPT-də avtomatik görünür.",
        ru = "Мероприятий пока нет. Контрольные работы из расписания также автоматически доступны в ChatGPT."
    )

    fun eventTitleLabel(lang: AppLanguage) = loc(
        lang, "Event title", "Tədbir adı", "Название мероприятия"
    )

    fun eventDateLabel(lang: AppLanguage) = loc(
        lang, "Date (YYYY-MM-DD)", "Tarix (YYYY-MM-DD)", "Дата (ГГГГ-ММ-ДД)"
    )

    fun eventTimeLabel(lang: AppLanguage) = loc(
        lang, "Time (HH:mm, optional)", "Saat (HH:mm, istəyə bağlı)", "Время (ЧЧ:мм, необязательно)"
    )

    fun eventLocationLabel(lang: AppLanguage) = loc(
        lang, "Location (optional)", "Məkan (istəyə bağlı)", "Место (необязательно)"
    )

    fun eventDescLabel(lang: AppLanguage) = loc(
        lang, "Description (optional)", "Açıqlama (istəyə bağlı)", "Описание (необязательно)"
    )

    fun examplesTitle(lang: AppLanguage) = loc(
        lang, "Example questions for ChatGPT", "ChatGPT üçün nümunə suallar", "Примеры запросов для ChatGPT"
    )

    fun examplePrompts(lang: AppLanguage): List<String> = when (lang) {
        AppLanguage.AZ -> listOf(
            "Sabahkı dərs cədvəlim necədir?",
            "Növbəti dərsim nədir?",
            "Riyaziyyatdan ev tapşırığı nədir?",
            "Həftəlik dərs cədvəlimi göstər"
        )
        AppLanguage.EN -> listOf(
            "What is my schedule tomorrow?",
            "What is my next lesson?",
            "What is my math homework?",
            "Show my weekly schedule"
        )
        AppLanguage.RU -> listOf(
            "Какое у меня завтра расписание?",
            "Какой следующий урок?",
            "Что задали по математике?",
            "Покажи моё расписание на неделю"
        )
    }

    fun errNeedAccount(lang: AppLanguage) = loc(
        lang,
        en = "Set up a Card ID account and password first to connect ChatGPT.",
        az = "ChatGPT-ni qoşmaq üçün əvvəlcə Kart ID hesabı və şifrə yaradın.",
        ru = "Сначала создайте аккаунт Card ID и пароль, чтобы подключить ChatGPT."
    )

    fun errInvalidDate(lang: AppLanguage) = loc(
        lang, "Use YYYY-MM-DD format", "YYYY-MM-DD formatından istifadə edin", "Используйте формат ГГГГ-ММ-ДД"
    )

    // --- Native OAuth 2.1 Consent Screen (Android App Links) ---

    fun consentBadge(lang: AppLanguage) = loc(
        lang, "Secure OAuth 2.1 • PKCE S256", "Təhlükəsiz OAuth 2.1 • PKCE S256", "Защищённый OAuth 2.1 • PKCE S256"
    )

    fun consentTitle(clientName: String, lang: AppLanguage): String {
        val target = clientName.trim().ifBlank { "ChatGPT" }
        return loc(
            lang,
            en = "Allow $target access to your Tablics account?",
            az = "$target-ə Tablics hesabınıza giriş icazəsi verilsin?",
            ru = "Разрешить $target доступ к вашему аккаунту Tablics?"
        )
    }

    fun consentSubtitle(lang: AppLanguage) = loc(
        lang,
        en = "Read-only access to your personal data only:",
        az = "Yalnız şəxsi məlumatlarınıza oxuma rejimində giriş:",
        ru = "Доступ только для чтения к вашим личным данным:"
    )

    fun scopeSchedule(lang: AppLanguage) = loc(
        lang, "School schedule", "Məktəb dərs cədvəli", "Школьное расписание"
    )

    fun scopeHomework(lang: AppLanguage) = loc(
        lang, "Homework assignments", "Ev tapşırıqları", "Домашние задания"
    )

    fun scopeNextLesson(lang: AppLanguage) = loc(
        lang, "Next lesson information", "Növbəti dərs haqqında məlumat", "Информация о следующем уроке"
    )

    fun scopeEvents(lang: AppLanguage) = loc(
        lang, "School events & control works", "Məktəb tədbirləri və yoxlama işləri", "Школьные мероприятия"
    )

    fun scopeProfile(lang: AppLanguage) = loc(
        lang, "Basic profile (name, grade, shift)", "Əsas profil (ad, sinif, növbə)", "Базовый профиль (имя, класс, смена)"
    )

    fun consentRedirectLabel(host: String, lang: AppLanguage) = loc(
        lang,
        en = "After confirmation you will return to $host",
        az = "Təsdiqdən sonra $host ünvanına qayıdacaqsınız",
        ru = "После подтверждения вы вернётесь в $host"
    )

    fun consentIdentifierLabel(lang: AppLanguage) = loc(
        lang,
        en = "Card ID, card number, or verified email",
        az = "Card ID, kart nömrəsi və ya təsdiqlənmiş email",
        ru = "Card ID, номер карты или подтверждённый Email"
    )

    fun consentPasswordLabel(lang: AppLanguage) = loc(
        lang,
        en = "Tablics account password",
        az = "Tablics hesab şifrəsi",
        ru = "Пароль от аккаунта Tablics"
    )

    fun consentPasswordHint(lang: AppLanguage) = loc(
        lang,
        en = "Password is verified directly by the server and never saved here. Access tokens are never placed in links.",
        az = "Şifrə birbaşa serverdə yoxlanılır və burada saxlanılmır. Tokenlər linklərə ötürülmür.",
        ru = "Пароль проверяется напрямую на сервере и не сохраняется. Токены доступа не передаются в ссылках."
    )

    fun consentAllowBtn(lang: AppLanguage) = loc(
        lang, "Allow", "İcazə ver", "Разрешить"
    )

    fun consentCancelBtn(lang: AppLanguage) = loc(
        lang, "Cancel", "Ləğv et", "Отмена"
    )

    fun consentCloseBtn(lang: AppLanguage) = loc(
        lang, "Close", "Bağla", "Закрыть"
    )

    fun consentChecking(lang: AppLanguage) = loc(
        lang,
        en = "Verifying authorization request...",
        az = "Avtorizasiya sorğusu yoxlanılır...",
        ru = "Проверяем запрос авторизации..."
    )

    fun consentSessionExpires(mmss: String, lang: AppLanguage) = loc(
        lang,
        en = "Session expires in $mmss",
        az = "Sessiya bitir: $mmss",
        ru = "Сессия действует ещё $mmss"
    )

    fun consentSessionExpired(lang: AppLanguage) = loc(
        lang,
        en = "Authorization session expired. Please restart connection from ChatGPT.",
        az = "Avtorizasiya sessiyasının vaxtı bitib. ChatGPT-dən qoşulmanı yenidən başladın.",
        ru = "Срок действия авторизационной сессии истёк. Начните подключение в ChatGPT заново."
    )

    fun consentInvalidTitle(lang: AppLanguage) = loc(
        lang,
        en = "Authorization Error",
        az = "Avtorizasiya xətası",
        ru = "Ошибка авторизации"
    )

    fun consentCredentialsRequired(lang: AppLanguage) = loc(
        lang,
        en = "Enter your Card ID / email and password.",
        az = "Card ID / email və şifrənizi daxil edin.",
        ru = "Введите Card ID / Email и пароль."
    )

    fun consentOpenInBrowser(lang: AppLanguage) = loc(
        lang,
        en = "Open in browser",
        az = "Brauzerdə aç",
        ru = "Открыть в браузере"
    )

    fun consentReturnFailed(lang: AppLanguage) = loc(
        lang,
        en = "Could not open browser to return to ChatGPT.",
        az = "ChatGPT-yə qayıtmaq üçün brauzer açılmadı.",
        ru = "Не удалось открыть браузер для возврата в ChatGPT."
    )

    fun consentAppLinksHint(lang: AppLanguage) = loc(
        lang,
        en = "When you connect Tablics in ChatGPT, this app opens automatically via HTTPS App Links to confirm access.",
        az = "ChatGPT-də Tablics qoşarkən bu tətbiq təsdiqləmə üçün HTTPS App Links vasitəsilə avtomatik açılır.",
        ru = "При подключении Tablics из ChatGPT приложение автоматически откроется через HTTPS App Links для подтверждения доступа."
    )

    fun consentPrivacyBtn(lang: AppLanguage) = loc(
        lang, "Privacy Policy", "Məxfilik siyasəti", "Политика конфиденциальности"
    )
}
