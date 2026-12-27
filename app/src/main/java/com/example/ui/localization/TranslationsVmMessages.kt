package com.example.ui.localization

object AppL10nVm {

    fun aiWelcomeMessage(lang: AppLanguage) = loc(
        lang,
        en = "👋 Hi! I'm **Hex** — your smart school AI assistant in Tablics.\n\nAsk me anything about your schedule, tomorrow's classes, homework, tests, or any school topic — I'll check the app data and answer right away!",
        az = "👋 Salam! Mən **Hex** — Tablics-də ağıllı dərs İİ köməkçinəm.\n\nCədvəlin, sabahkı dərslər, ev tapşırıqları, yoxlama işləri və ya istənilən dərs mövzusu barədə soruş — tətbiqdəki məlumatlara baxıb dərhal cavab verəcəyəm!",
        ru = "👋 Привет! Я **Hex** (Гекс) — твой умный школьный ИИ-ассистент в Tablics.\n\nСпроси что угодно про расписание, уроки на завтра, домашку, контрольные или школьные темы — я сам найду нужные данные в приложении и отвечу!"
    )

    fun aiQueryError(err: String, lang: AppLanguage) = loc(
        lang,
        en = "Error processing request: $err",
        az = "Sorğu emalında xəta: $err",
        ru = "Произошла ошибка при обработке запроса: $err"
    )

    fun hexAiError(err: String, lang: AppLanguage) = loc(
        lang, "Hex AI error: $err", "Hex AI xətası: $err", "Ошибка Hex AI: $err"
    )

    fun buySkinTitle(skinName: String, lang: AppLanguage) = loc(
        lang,
        "Skin purchased: $skinName 🎨",
        "Skin alındı: $skinName 🎨",
        "Покупка скина: $skinName 🎨"
    )

    fun buySkinDesc(rarity: String, lang: AppLanguage) = loc(
        lang, "Rarity: $rarity", "Nadirlik: $rarity", "Редкость: $rarity"
    )

    fun coinRewardAttendance(lang: AppLanguage) = loc(
        lang,
        en = "+100 TabCoins for attending classes! 🪙",
        az = "Dərslərdə iştirak üçün +100 TabCoins! 🪙",
        ru = "+100 TabCoins за посещение уроков! 🪙"
    )

    fun coinRewardHomework(lang: AppLanguage) = loc(
        lang,
        en = "+50 TabCoins for completing homework! 🪙",
        az = "Ev tapşırığı üçün +50 TabCoins! 🪙",
        ru = "+50 TabCoins за выполненное Д/З! 🪙"
    )

    fun transferCodeReady(code: String, lang: AppLanguage) = loc(
        lang,
        en = "Code ready (themes, coins, streak & schedule): $code",
        az = "Kod hazırdır (tema, sikkə, zərbə və cədvəl): $code",
        ru = "Код готов (темы, монеты, стрик и расписание): $code"
    )

    fun exportError(err: String, lang: AppLanguage) = loc(
        lang, "Export error: $err", "İxrac xətası: $err", "Ошибка экспорта: $err"
    )

    fun networkFailure(lang: AppLanguage) = loc(
        lang, "Connection failed", "Bağlantı xətası", "Сбой соединения"
    )

    fun enter16CharOrBackup(lang: AppLanguage) = loc(
        lang,
        "Enter a 16-char code or encrypted backup",
        "16 simvollu kod və ya şifrəli nüsxə daxil edin",
        "Введите 16-значный код или зашифрованный бэкап"
    )

    fun transferSuccess(count: Int, lang: AppLanguage) = loc(
        lang,
        "Restored themes, coins, streak and schedule ($count classes)!",
        "Temalar, sikkələr, zərbə və cədvəl köçürüldü ($count dərs)!",
        "Перенесены темы, монеты, ударный режим и расписание ($count уроков)!"
    )

    fun codeNotFound(lang: AppLanguage) = loc(
        lang, "Code not found", "Kod tapılmadı", "Код не найден"
    )

    fun transferError(lang: AppLanguage) = loc(
        lang, "Transfer error", "Köçürmə xətası", "Ошибка переноса"
    )

    fun cloudSavedSuccess(syncId: String, lang: AppLanguage) = loc(
        lang,
        "Data (themes, coins, streak & schedule) saved! Code: $syncId",
        "Məlumatlar saxlanıldı! Kod: $syncId",
        "Данные (темы, монеты, стрик и расписание) сохранены! Код: $syncId"
    )

    fun cloudError(err: String, lang: AppLanguage) = loc(
        lang, "Cloud error: $err", "Bulud xətası: $err", "Ошибка облака: $err"
    )

    fun opFailed(lang: AppLanguage) = loc(
        lang, "Operation failed", "Əməliyyat xətası", "Сбой операции"
    )

    fun unknownError(lang: AppLanguage) = loc(
        lang, "Unknown error", "Naməlum xəta", "Неизвестная ошибка"
    )

    fun enterSyncCode(lang: AppLanguage) = loc(
        lang,
        "Enter sync code",
        "Sinxronizasiya kodunu daxil edin",
        "Введите код синхронизации"
    )

    fun cloudDownloadedSuccess(count: Int, lang: AppLanguage) = loc(
        lang,
        "Data restored ($count classes, themes, coins, streak)!",
        "Məlumatlar uğurla köçürüldü ($count dərs)!",
        "Данные успешно перенесены ($count уроков, темы, монеты, стрик)!"
    )

    fun invalidCode(lang: AppLanguage) = loc(
        lang, "Invalid code", "Yanlış kod", "Неверный код"
    )

    fun googleSignInRequired(lang: AppLanguage) = loc(
        lang,
        "Please sign in with Google",
        "Google ilə daxil olmaq lazımdır",
        "Необходимо войти через Google"
    )

    fun backupLabel(lang: AppLanguage) = loc(
        lang, "Backup", "Ehtiyat nüsxə", "Резервная копия"
    )

    fun firestoreSynced(count: Int, lang: AppLanguage) = loc(
        lang,
        "Schedule ($count classes) synced with Firebase!",
        "Cədvəl ($count dərs) Firebase ilə sinxronlaşdırıldı!",
        "Расписание ($count уроков) синхронизировано с Firebase!"
    )

    fun firestoreSyncError(lang: AppLanguage) = loc(
        lang,
        "Firebase sync error",
        "Firebase sinxronizasiya xətası",
        "Ошибка синхронизации с Firebase"
    )

    fun firestoreLoaded(count: Int, lang: AppLanguage) = loc(
        lang,
        "Loaded $count classes from Firebase!",
        "Firebase-dən $count dərs yükləndi!",
        "Загружено $count уроков из Firebase!"
    )

    fun firestoreNoLessons(lang: AppLanguage) = loc(
        lang,
        "No classes in Firebase for this account yet",
        "Bu hesab üçün Firebase-də hələ dərs yoxdur",
        "В Firebase пока нет уроков для этого аккаунта"
    )

    fun firestoreLoadError(lang: AppLanguage) = loc(
        lang,
        "Failed to load from Firebase",
        "Firebase-dən yükləmə xətası",
        "Ошибка загрузки из Firebase"
    )

    fun statusSyncedWithServer(lang: AppLanguage) = loc(
        lang, "Synced with server", "Serverlə sinxronlaşdırılıb", "Синхронизирован с сервером"
    )

    fun statusBoundToCloud(lang: AppLanguage) = loc(
        lang, "Linked to cloud server", "Bulud serverinə bağlıdır", "Привязан к облачному серверу"
    )

    fun statusSavedLocally(lang: AppLanguage) = loc(
        lang,
        "Saved locally (waiting for network)",
        "Lokal saxlanılıb (şəbəkə gözlənilir)",
        "Сохранён локально (ждёт сеть)"
    )

    fun statusLoadedFromServer(lang: AppLanguage) = loc(
        lang,
        "Loaded from cloud server",
        "Bulud serverindən yüklənib",
        "Загружен с облачного сервера"
    )

    fun statusAuthOffline(lang: AppLanguage) = loc(
        lang, "Signed in offline", "Oflayn giriş edildi", "Авторизован офлайн"
    )

    fun statusLocalUpToDate(lang: AppLanguage) = loc(
        lang, "Up to date (local copy)", "Aktualdır (lokal nüsxə)", "Актуален (локальная копия)"
    )

    fun statusNotBound(lang: AppLanguage) = loc(
        lang,
        "Not linked (set a password)",
        "Bağlı deyil (şifrə təyin edin)",
        "Не привязан (задайте пароль)"
    )

    fun errEnterNameForCard(lang: AppLanguage) = loc(
        lang,
        "Enter a name to issue ID Card",
        "ID kart üçün ad daxil edin",
        "Введите имя для выпуска ID-карты"
    )

    fun cardSavedOnServer(cardId: String, lang: AppLanguage) = loc(
        lang,
        "ID Card $cardId saved on server!",
        "ID kart $cardId serverdə saxlanıldı!",
        "ID-карта $cardId сохранена на сервере!"
    )

    fun cardCreatedAndSaved(cardId: String, lang: AppLanguage) = loc(
        lang,
        "ID Card $cardId created & saved!",
        "ID kart $cardId yaradıldı və saxlanıldı!",
        "ID-карта $cardId создана и сохранена!"
    )

    fun registerFailed(lang: AppLanguage) = loc(
        lang,
        "Failed to register account",
        "Hesab qeydiyyatı alınmadı",
        "Не удалось зарегистрировать аккаунт"
    )

    fun registerError(lang: AppLanguage) = loc(
        lang, "Registration error", "Qeydiyyat xətası", "Ошибка регистрации"
    )

    fun savingAccountProgress(lang: AppLanguage) = AppL10nAuth.savingToServer(lang)

    fun checkingCardOnServer(lang: AppLanguage) = loc(
        lang,
        "Checking Card ID on server...",
        "Kart ID serverdə yoxlanılır...",
        "Проверка ID карты на сервере..."
    )

    fun welcomeBackCard(nameOrId: String, lang: AppLanguage) = loc(
        lang,
        "Welcome back, $nameOrId!",
        "Xoş gəldin, $nameOrId!",
        "С возвращением, $nameOrId!"
    )

    fun invalidCardOrPwd(lang: AppLanguage) = loc(
        lang,
        "Invalid Card ID or password",
        "Yanlış kart ID və ya şifrə",
        "Неверный ID карты или пароль"
    )

    fun serverConnError(lang: AppLanguage) = loc(
        lang,
        "Server connection error",
        "Serverə qoşulma xətası",
        "Ошибка подключения к серверу"
    )

    fun setPwdToBindServer(lang: AppLanguage) = loc(
        lang,
        "Set a Card ID password to link the server",
        "Serverə bağlamaq üçün ID kart şifrəsi qoyun",
        "Задайте пароль для ID-карты, чтобы привязать сервер"
    )

    fun uploadedToServerMsg(lang: AppLanguage) = loc(
        lang,
        "Themes, coins, streak & schedule uploaded to server!",
        "Temalar, sikkələr, zərbə və cədvəl serverə yükləndi!",
        "Темы, монеты, ударный режим и расписание загружены на сервер!"
    )

    fun serverUnavailableSavedLocal(lang: AppLanguage) = loc(
        lang,
        "Server unavailable, saved locally",
        "Server əlçatan deyil, lokal saxlanıldı",
        "Сервер временно недоступен, данные сохранены локально"
    )

    fun accountSyncError(lang: AppLanguage) = loc(
        lang,
        "Account sync error",
        "Hesab sinxronizasiya xətası",
        "Ошибка синхронизации аккаунта"
    )

    fun serverError(lang: AppLanguage) = loc(
        lang, "Server error", "Server xətası", "Ошибка сервера"
    )

    fun cardIdNotFound(lang: AppLanguage) = loc(
        lang, "Card ID not found", "Kart ID tapılmadı", "ID карты не найден"
    )

    fun pulledFromServerMsg(lang: AppLanguage) = loc(
        lang,
        "Data (themes, coins, streak, schedule) downloaded from server!",
        "Məlumatlar serverdən yükləndi!",
        "Данные (темы, монеты, стрик, расписание) загружены с сервера!"
    )

    fun localAlreadyUpToDate(lang: AppLanguage) = loc(
        lang,
        "Local data is already up to date",
        "Lokal məlumatlar artıq aktualdır",
        "Локальные данные уже актуальны"
    )

    fun pullFailedMsg(lang: AppLanguage) = loc(
        lang,
        "Failed to pull data from server",
        "Serverdən yükləmək alınmadı",
        "Не удалось загрузить данные с сервера"
    )

    fun bindingPwdToServer(lang: AppLanguage) = loc(
        lang,
        "Linking password and card to server...",
        "Şifrə və kart serverə bağlanır...",
        "Привязка пароля и карты к серверу..."
    )

    fun pwdSavedOnServer(cardId: String, lang: AppLanguage) = loc(
        lang,
        "Password for ID $cardId saved on server!",
        "ID $cardId şifrəsi serverdə saxlanıldı!",
        "Пароль для ID $cardId сохранён на сервере!"
    )

    fun saveError(lang: AppLanguage) = loc(
        lang, "Save error", "Saxlama xətası", "Ошибка сохранения"
    )

    fun updatingPwdOnServer(lang: AppLanguage) = loc(
        lang,
        "Updating password on server...",
        "Serverdə şifrə yenilənir...",
        "Обновление пароля на сервере..."
    )

    fun pwdChangedSuccess(lang: AppLanguage) = loc(
        lang,
        "Password changed successfully!",
        "Şifrə uğurla dəyişdirildi!",
        "Пароль успешно изменён!"
    )

    fun pwdChangeFailed(lang: AppLanguage) = loc(
        lang,
        "Failed to change password",
        "Şifrəni dəyişmək alınmadı",
        "Не удалось сменить пароль"
    )
}
