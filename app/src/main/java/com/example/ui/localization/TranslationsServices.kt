package com.example.ui.localization

object AppL10nServices {

    // Notifications & Channels
    fun lessonChannelName(lang: AppLanguage) = loc(
        lang,
        en = "Class Reminders",
        az = "Dərs xatırlatmaları",
        ru = "Напоминания о занятиях"
    )

    fun lessonChannelDesc(lang: AppLanguage) = loc(
        lang,
        en = "Notifications about upcoming lessons and classes",
        az = "Dərslərin başlanması barədə bildirişlər",
        ru = "Уведомления о начале уроков и пар"
    )

    fun hwChannelName(lang: AppLanguage) = loc(
        lang,
        en = "Homework Reminders",
        az = "Ev tapşırığı xatırlatmaları",
        ru = "Напоминания о домашнем задании"
    )

    fun hwChannelDesc(lang: AppLanguage) = loc(
        lang,
        en = "Daily reminders to complete homework assignments",
        az = "Ev tapşırıqlarını yerinə yetirmək üçün gündəlik xatırlatmalar",
        ru = "Ежедневные напоминания о выполнении домашних заданий"
    )

    fun testNotifTitle(lang: AppLanguage) = loc(
        lang,
        en = "Tablics: Test Notification",
        az = "Tablics: Test bildirişi",
        ru = "Tablics: Тестовое уведомление"
    )

    fun testNotifBody(lang: AppLanguage) = loc(
        lang,
        en = "Notifications work great! You will be alerted before classes start.",
        az = "Bildirişlər əla işləyir! Dərslərin başlanması barədə vaxtında xəbər alacaqsınız.",
        ru = "Уведомления работают отлично! Вы вовремя узнаете о начале уроков."
    )

    fun hwTestNotifTitle(lang: AppLanguage) = loc(
        lang,
        en = "📚 Tablics: Homework Reminder",
        az = "📚 Tablics: Ev tapşırığı xatırlatması",
        ru = "📚 Tablics: Напоминание о Д/З"
    )

    fun hwTestNotifBody(lang: AppLanguage) = loc(
        lang,
        en = "Time to study! All pending assignments are waiting in your schedule.",
        az = "Dərs oxumaq vaxtıdır! Bütün tamamlanmamış tapşırıqlar cədvəldə gözləyir.",
        ru = "Пора делать уроки! Все невыполненные задания ждут вас в расписании."
    )

    fun hwReceiverControlTitle(lang: AppLanguage) = loc(
        lang,
        en = "Heads up: Test coming soon! & HW for tomorrow",
        az = "Diqqət: Tezliklə yoxlama! Və sabaha tapşırıqlar",
        ru = "Внимание: Скоро Контрольная! И Д/З на завтра"
    )

    fun hwReceiverNormalTitle(lang: AppLanguage) = loc(
        lang,
        en = "📚 Tablics: Time to do homework for tomorrow!",
        az = "📚 Tablics: Sabahkı ev tapşırığını etmək vaxtıdır!",
        ru = "📚 Tablics: Пора делать уроки на завтра!"
    )

    fun hwReceiverControlPrefix(lang: AppLanguage) = loc(
        lang,
        en = "⚠️ Test tomorrow: ",
        az = "⚠️ Sabah yoxlama işi: ",
        ru = "⚠️ Завтра к/р: "
    )

    fun hwReceiverMoreItems(items: String, extraCount: Int, lang: AppLanguage) = loc(
        lang,
        en = "$items (and $extraCount more)",
        az = "$items (və daha $extraCount)",
        ru = "$items (и ещё $extraCount)"
    )

    fun hwReceiverAllDone(lang: AppLanguage) = loc(
        lang,
        en = "All homework for tomorrow is done! Check your schedule ✍️",
        az = "Sabah üçün bütün ev tapşırıqları hazırdır! Cədvəli yoxlayın ✍️",
        ru = "На завтра все домашние задания готовы! Проверьте расписание ✍️"
    )

    fun lessonReminderDefaultSubject(lang: AppLanguage) = loc(
        lang,
        en = "Lesson", az = "Dərs", ru = "Занятие"
    )

    fun lessonReminderTitle(subject: String, lang: AppLanguage) = loc(
        lang,
        en = "🔔 Class soon: $subject",
        az = "🔔 Tezliklə dərs: $subject",
        ru = "🔔 Скоро урок: $subject"
    )

    fun lessonReminderBody(startTime: String, timeRange: String, lang: AppLanguage) = loc(
        lang,
        en = "Starts at $startTime ($timeRange)",
        az = "Başlayır: $startTime ($timeRange)",
        ru = "Начало в $startTime ($timeRange)"
    )

    // Live Timer / Now Bar
    fun liveChannelName(lang: AppLanguage) = loc(
        lang,
        en = "Current Lesson (Now Bar & Pill)",
        az = "Cari dərs (Now Bar və taymer)",
        ru = "Текущий урок (Now Bar и пилюля)"
    )

    fun liveChannelDesc(lang: AppLanguage) = loc(
        lang,
        en = "Current lesson countdown timer for the status bar pill and Lock Screen Now Bar",
        az = "Status paneli və kilid ekranı Now Bar üçün cari dərs taymeri",
        ru = "Таймер текущего урока для статус-бара (пилюли) и Now Bar на экране блокировки"
    )

    fun liveRemainingMinSec(mins: Int, secsFormatted: String, lang: AppLanguage) = loc(
        lang,
        en = "Ends in: $mins min $secsFormatted sec",
        az = "Dərsin sonuna: $mins dəq $secsFormatted san",
        ru = "До конца урока: $mins мин $secsFormatted сек"
    )

    fun liveRemainingSec(secs: Int, lang: AppLanguage) = loc(
        lang,
        en = "Ends in: $secs sec",
        az = "Dərsin sonuna: $secs san",
        ru = "До конца урока: $secs сек"
    )

    fun liveTestSubtext(lang: AppLanguage) = loc(
        lang,
        en = "Now Bar • Timer Test",
        az = "Now Bar • Taymer testi",
        ru = "Now Bar • Тест таймера"
    )

    fun liveHideAction(lang: AppLanguage) = loc(
        lang,
        en = "Hide", az = "Gizlət", ru = "Скрыть"
    )

    fun liveTestSubject(lang: AppLanguage) = loc(
        lang,
        en = "Mathematics", az = "Riyaziyyat", ru = "Математика"
    )

    fun liveTestRoom(lang: AppLanguage) = loc(
        lang,
        en = "Rm. 204", az = "Ot. 204", ru = "Каб. 204"
    )

    // Home Screen Widget
    fun widgetLessonsCount(count: Int, lang: AppLanguage) = loc(
        lang,
        en = "$count cls", az = "$count dərs", ru = "$count ур."
    )

    fun widgetNowRunning(lang: AppLanguage) = loc(
        lang,
        en = "⚡ In progress:", az = "⚡ İndi gedir:", ru = "⚡ Сейчас идет:"
    )

    fun widgetNextIn(mins: Int, lang: AppLanguage) = loc(
        lang,
        en = "⏳ Next in $mins min:",
        az = "⏳ Növbəti $mins dəq sonra:",
        ru = "⏳ Следующий через $mins мин:"
    )

    fun widgetAllDoneStatus(lang: AppLanguage) = loc(
        lang,
        en = "✅ All lessons completed",
        az = "✅ Bütün dərslər bitdi",
        ru = "✅ Все уроки завершены"
    )

    fun widgetAllDoneSubject(lang: AppLanguage) = loc(
        lang,
        en = "Great job!", az = "Əla iş!", ru = "Отличная работа!"
    )

    fun widgetAllDoneTotal(count: Int, lang: AppLanguage) = loc(
        lang,
        en = "Total $count classes",
        az = "Cəmi $count dərs",
        ru = "Всего $count уроков"
    )

    fun widgetAllDoneTip(lang: AppLanguage) = loc(
        lang,
        en = "Rest and get ready for tomorrow",
        az = "İstirahət edin və sabaha hazırlaşın",
        ru = "Отдыхайте и готовьтесь к завтрашнему дню"
    )

    fun widgetDayOffStatus(lang: AppLanguage) = loc(
        lang,
        en = "🎉 Day off", az = "🎉 İstirahət günü", ru = "🎉 Выходной"
    )

    fun widgetDayOffSubject(lang: AppLanguage) = loc(
        lang,
        en = "No classes today",
        az = "Bu gün dərs yoxdur",
        ru = "На сегодня уроков нет"
    )

    fun widgetDayOffTip(lang: AppLanguage) = loc(
        lang,
        en = "No lessons scheduled",
        az = "Planlaşdırılmış dərs yoxdur",
        ru = "Занятия не запланированы"
    )

    fun widgetOpenHint(lang: AppLanguage) = loc(
        lang,
        en = "Open Tablics", az = "Tablics-i açın", ru = "Откройте Tablics"
    )

    fun widgetTapHint(lang: AppLanguage) = loc(
        lang,
        en = "Tap to open Tablics",
        az = "Tablics-i açmaq üçün toxunun",
        ru = "Нажмите, чтобы открыть Tablics"
    )

    fun widgetBubblesRemaining(minutes: Int, lang: AppLanguage): String {
        val m = minutes.coerceAtLeast(0)
        return when (lang) {
            AppLanguage.EN -> "$m min left"
            AppLanguage.AZ -> "$m dəq qalıb"
            AppLanguage.RU -> {
                val mod100 = m % 100
                val mod10 = m % 10
                when {
                    mod100 !in 11..14 && mod10 == 1 -> "Осталась $m минута"
                    mod100 !in 11..14 && mod10 in 2..4 -> "Осталось $m минуты"
                    else -> "Осталось $m минут"
                }
            }
        }
    }

    fun widgetBubblesBreak(lang: AppLanguage) = loc(
        lang,
        en = "Break",
        az = "Fasilə",
        ru = "Перерыв"
    )

    fun widgetBubblesRest(lang: AppLanguage) = loc(
        lang,
        en = "Relax",
        az = "Dincəlin",
        ru = "Отдыхайте"
    )

    // Weather
    fun weatherNearYou(lang: AppLanguage) = loc(
        lang,
        en = "Near you", az = "Yaxınlığınızda", ru = "Рядом с вами"
    )

    fun weatherSelectedCity(lang: AppLanguage) = loc(
        lang,
        en = "Selected city", az = "Seçilmiş şəhər", ru = "Выбранный город"
    )

    fun weatherUpdateError(lang: AppLanguage) = loc(
        lang,
        en = "Failed to update weather",
        az = "Hava məlumatını yeniləmək alınmadı",
        ru = "Не удалось обновить погоду"
    )

    fun weatherCondition(code: Int, lang: AppLanguage): String = when (code) {
        0 -> loc(lang, "Clear", "Açıq", "Ясно")
        1 -> loc(lang, "Mostly clear", "Az buludlu", "Малооблачно")
        2 -> loc(lang, "Partly cloudy", "Dəyişkən buludlu", "Переменно")
        3 -> loc(lang, "Overcast", "Buludlu", "Пасмурно")
        45, 48 -> loc(lang, "Fog", "Duman", "Туман")
        51, 53, 55, 56, 57 -> loc(lang, "Drizzle", "Çiskin", "Морось")
        61, 63, 65, 66, 67, 80, 81, 82 -> loc(lang, "Rain", "Yağış", "Дождь")
        71, 73, 75, 77, 85, 86 -> loc(lang, "Snow", "Qar", "Снег")
        95, 96, 99 -> loc(lang, "Thunderstorm", "İldırım", "Гроза")
        else -> loc(lang, "Weather", "Hava", "Погода")
    }

    // RuStore Billing
    fun billingUnavailable(lang: AppLanguage) = loc(
        lang,
        en = "RuStore is not installed or payments are unavailable",
        az = "RuStore quraşdırılmayıb və ya ödənişlər əlçatan deyil",
        ru = "RuStore не установлен или платежи недоступны"
    )

    fun billingAvailabilityError(lang: AppLanguage) = loc(
        lang,
        en = "Error checking RuStore Pay availability",
        az = "RuStore Pay əlçatanlığını yoxlama xətası",
        ru = "Ошибка проверки доступности RuStore Pay"
    )

    fun billingInitializing(lang: AppLanguage) = loc(
        lang,
        en = "Initializing RuStore payment...",
        az = "RuStore ödənişi başladılır...",
        ru = "Инициализация платежа в RuStore..."
    )

    fun billingSuccess(lang: AppLanguage) = loc(
        lang,
        en = "Tablics Premium subscription activated!",
        az = "Tablics Premium abunəliyi uğurla aktivləşdirildi!",
        ru = "Подписка Tablics Premium успешно оформлена!"
    )

    fun billingCancelledOrFailed(lang: AppLanguage) = loc(
        lang,
        en = "Payment cancelled or failed",
        az = "Ödəniş ləğv edildi və ya xəta baş verdi",
        ru = "Оплата отменена или завершилась сбоем"
    )

    fun billingRequestError(lang: AppLanguage) = loc(
        lang,
        en = "Failed to create purchase request",
        az = "Alış sorğusu yaratmaq alınmadı",
        ru = "Сбой при создании запроса на покупку"
    )

    fun billingRestored(lang: AppLanguage) = loc(
        lang,
        en = "Tablics Premium subscription is active and restored.",
        az = "Tablics Premium abunəliyi aktivdir və bərpa edildi.",
        ru = "Подписка Tablics Premium активна и восстановлена."
    )

    fun billingNoActiveSubs(lang: AppLanguage) = loc(
        lang,
        en = "No active RuStore subscriptions found.",
        az = "Aktiv RuStore abunəliyi tapılmadı.",
        ru = "Активных подписок RuStore не найдено."
    )

    fun billingNetworkError(lang: AppLanguage) = loc(
        lang,
        en = "RuStore server connection error",
        az = "RuStore serveri ilə əlaqə xətası",
        ru = "Ошибка связи с сервером RuStore"
    )

    fun billingRestoreError(lang: AppLanguage) = loc(
        lang,
        en = "Error restoring purchases",
        az = "Alışların bərpası xətası",
        ru = "Ошибка восстановления покупок"
    )

    // Card Account Server
    fun cardIdMustBe8(lang: AppLanguage) = loc(
        lang,
        en = "Card ID must contain 8 letters and digits",
        az = "Kart ID-si 8 hərf və rəqəmdən ibarət olmalıdır",
        ru = "ID карты должен содержать 8 букв и цифр"
    )

    fun pwdHashMissing(lang: AppLanguage) = loc(
        lang,
        en = "Password hash is missing",
        az = "Şifrə heşi tapılmadı",
        ru = "Отсутствует хеш пароля"
    )

    fun invalidCardIdFormat(lang: AppLanguage) = loc(
        lang,
        en = "Invalid Card ID format",
        az = "Yanlış Kart ID formatı",
        ru = "Неверный формат ID карты"
    )

    fun cardDataNotFoundOnServer(id: String, lang: AppLanguage) = loc(
        lang,
        en = "Data for ID $id was not found on the server yet",
        az = "ID $id üçün məlumat hələ serverdə tapılmadı",
        ru = "Данные для ID $id пока не найдены на сервере"
    )

    fun enter8CharCardId(lang: AppLanguage) = loc(
        lang,
        en = "Enter an 8-character Card ID (letters and digits)",
        az = "8 simvollu Kart ID daxil edin (hərf və rəqəmlər)",
        ru = "Введите 8-значный ID карты (буквы и цифры)"
    )

    fun enterPassword(lang: AppLanguage) = loc(
        lang,
        en = "Enter password",
        az = "Şifrəni daxil edin",
        ru = "Введите пароль"
    )

    fun accountNotFoundOnServer(id: String, lang: AppLanguage) = loc(
        lang,
        en = "Account with Card ID $id not found on server",
        az = "Kart ID $id olan hesab serverdə tapılmadı",
        ru = "Аккаунт с ID карты $id не найден на сервере"
    )

    fun wrongPasswordForCard(id: String, lang: AppLanguage) = loc(
        lang,
        en = "Incorrect password for card $id",
        az = "$id kartı üçün yanlış şifrə",
        ru = "Неверный пароль для карты $id"
    )

    fun newPwdMin6(lang: AppLanguage) = loc(
        lang,
        en = "New password must be at least 6 characters",
        az = "Yeni şifrə ən azı 6 simvoldan ibarət olmalıdır",
        ru = "Новый пароль должен содержать минимум 6 символов"
    )

    // Books & Textbooks
    fun fileNotFound(lang: AppLanguage) = loc(
        lang,
        en = "File not found", az = "Fayl tapılmadı", ru = "Файл не найден"
    )

    fun fileNameNotFound(name: String, lang: AppLanguage) = loc(
        lang,
        en = "File \"$name\" not found on device",
        az = "«$name» faylı cihazda tapılmadı",
        ru = "Файл «$name» не найден на устройстве"
    )

    fun openChooserTitle(name: String, lang: AppLanguage) = loc(
        lang,
        en = "Open: $name", az = "Aç: $name", ru = "Открыть: $name"
    )

    fun openFileChooser(lang: AppLanguage) = loc(
        lang,
        en = "Open file", az = "Faylı aç", ru = "Открыть файл"
    )

    fun openFileNamedChooser(name: String, lang: AppLanguage) = loc(
        lang,
        en = "Open file: $name", az = "Faylı aç: $name", ru = "Открыть файл: $name"
    )

    fun noPdfReaderApp(fileName: String, lang: AppLanguage) = loc(
        lang,
        en = "No app found to open $fileName. Please install a PDF reader.",
        az = "$fileName faylını açmaq üçün proqram tapılmadı. PDF oxuyucu quraşdırın.",
        ru = "Не найдено приложение для открытия $fileName. Установите PDF-ридер."
    )

    fun openFileError(err: String?, lang: AppLanguage): String {
        val unknown = loc(lang, "unknown error", "naməlum xəta", "неизвестная ошибка")
        val detail = err?.takeIf { it.isNotBlank() } ?: unknown
        return loc(
            lang,
            en = "Error opening file: $detail",
            az = "Açılma xətası: $detail",
            ru = "Ошибка открытия: $detail"
        )
    }

    fun defaultBookFileName(lang: AppLanguage) = loc(
        lang,
        en = "Book.pdf", az = "Kitab.pdf", ru = "Книга.pdf"
    )

    fun unitGb(lang: AppLanguage) = loc(lang, en = "GB", az = "QB", ru = "ГБ")
    fun unitMb(lang: AppLanguage) = loc(lang, en = "MB", az = "MB", ru = "МБ")
    fun unitKb(lang: AppLanguage) = loc(lang, en = "KB", az = "KB", ru = "КБ")
    fun unitB(lang: AppLanguage) = loc(lang, en = "B", az = "B", ru = "Б")

    // Transfer Code & Cloud Sync
    fun invalidTransferCodeFormat(lang: AppLanguage) = loc(
        lang,
        en = "Invalid code format. 16 characters required (e.g. ABCD-EFGH-JKLM-NPQR)",
        az = "Yanlış kod formatı. 16 simvol tələb olunur (məs: ABCD-EFGH-JKLM-NPQR)",
        ru = "Неверный формат кода. Требуется 16 символов (например: ABCD-EFGH-JKLM-NPQR)"
    )

    fun emptyServerResponse(lang: AppLanguage) = loc(
        lang,
        en = "Empty response from cloud server",
        az = "Bulud serverindən boş cavab",
        ru = "Пустой ответ от облачного сервера"
    )

    fun serverHttpError(code: Int, lang: AppLanguage) = loc(
        lang,
        en = "Server error: $code",
        az = "Server xətası: $code",
        ru = "Ошибка сервера: $code"
    )

    fun syncCodeNotFound(code: Int, lang: AppLanguage) = loc(
        lang,
        en = "Sync code not found (status: $code)",
        az = "Sinxronizasiya kodu tapılmadı (kod: $code)",
        ru = "Код синхронизации не найден (код: $code)"
    )

    fun syncServerConnectFailed(lang: AppLanguage) = loc(
        lang,
        en = "Could not connect to sync server",
        az = "Sinxronizasiya serverinə qoşulmaq alınmadı",
        ru = "Не удалось подключиться к серверу синхронизации"
    )

    fun transferCodeNotFoundOnServer(code: String, lang: AppLanguage) = loc(
        lang,
        en = "Transfer code $code not found on server",
        az = "$code köçürmə kodu serverdə tapılmadı",
        ru = "Код переноса $code не найден на сервере"
    )

    fun noCloudScheduleForAccount(lang: AppLanguage) = loc(
        lang,
        en = "No cloud schedule found for this account",
        az = "Bu hesab üçün buludda cədvəl tapılmadı",
        ru = "Нет расписания в облаке для этого аккаунта"
    )

    // TabCoins Transactions
    fun welcomeBonusTitle(lang: AppLanguage) = loc(
        lang,
        en = "Tablics Welcome Bonus 🎉",
        az = "Tablics Xoş Gəlmə Bonusu 🎉",
        ru = "Приветственный бонус Tablics 🎉"
    )

    fun welcomeBonusDesc(lang: AppLanguage) = loc(
        lang,
        en = "Welcome to TabCoins! Earn coins for classes and homework.",
        az = "TabCoins dünyasına xoş gəlmisiniz! Dərslərə və ev tapşırıqlarına görə sikkə qazanın.",
        ru = "Добро пожаловать в мир TabCoins! Получайте монетки за уроки и Д/З."
    )

    fun attendanceTitle(lang: AppLanguage) = loc(
        lang,
        en = "School Attendance 🏫",
        az = "Dərsə davamiyyət 🏫",
        ru = "Посещение школы 🏫"
    )

    fun attendanceDesc(lang: AppLanguage) = loc(
        lang,
        en = "Reward for attending today's classes (+100 TabCoins)",
        az = "Bugünkü dərslərdə iştiraka görə mükafat (+100 TabCoins)",
        ru = "Награда за посещение уроков сегодня (+100 TabCoins)"
    )

    fun homeworkDoneTitle(subject: String, lang: AppLanguage) = loc(
        lang,
        en = "Homework Done: $subject ✍️",
        az = "Ev tapşırığı: $subject ✍️",
        ru = "Выполнение Д/З: $subject ✍️"
    )

    fun homeworkDoneDesc(lang: AppLanguage) = loc(
        lang,
        en = "Reward for completing homework (+50 TabCoins)",
        az = "Yerinə yetirilmiş ev tapşırığına görə mükafat (+50 TabCoins)",
        ru = "Награда за сданное домашнее задание (+50 TabCoins)"
    )

    fun freezePurchaseTitle(lang: AppLanguage) = loc(
        lang,
        en = "2 Streak Freezes",
        az = "2 Dondurma alışı",
        ru = "Покупка 2 заморозок"
    )

    fun freezePurchaseDesc(lang: AppLanguage) = loc(
        lang,
        en = "TabCoins Shop: streak protection (+2 freezes)",
        az = "TabCoins Mağazası: seriya qoruması (+2 dondurma)",
        ru = "Магазин TabCoins: защита ударного режима (+2 заморозки)"
    )

    // QR Helper
    fun qrEmpty(lang: AppLanguage) = loc(
        lang,
        en = "Empty QR code", az = "Boş QR kod", ru = "Пустой QR-код"
    )

    fun qrReadScheduleError(err: String?, lang: AppLanguage) = loc(
        lang,
        en = "Error reading schedule: ${err ?: ""}",
        az = "Cədvəli oxuma xətası: ${err ?: ""}",
        ru = "Ошибка чтения расписания: ${err ?: ""}"
    )

    fun qrUnrecognizedFormat(lang: AppLanguage) = loc(
        lang,
        en = "Unrecognized QR code format",
        az = "Tanınmayan QR kod formatı",
        ru = "Нераспознанный формат QR-кода"
    )

    fun qrDefaultSubject(lang: AppLanguage) = loc(
        lang,
        en = "Lesson", az = "Dərs", ru = "Урок"
    )

    fun defaultLessonSubject(lang: AppLanguage) = loc(
        lang,
        en = "Lesson", az = "Dərs", ru = "Урок"
    )

    // Cloudflare Worker KV Auto-Sync Toasts
    fun workerSaved(lang: AppLanguage) = loc(
        lang,
        en = "Saved",
        az = "Saxlanıldı",
        ru = "Сохранено"
    )

    fun workerLoaded(lang: AppLanguage) = loc(
        lang,
        en = "Loaded",
        az = "Yükləndi",
        ru = "Загружено"
    )

    fun workerError(lang: AppLanguage) = loc(
        lang,
        en = "Error",
        az = "Xəta",
        ru = "Ошибка"
    )

    fun workerNotReady(lang: AppLanguage) = loc(
        lang,
        en = "Error: Worker not updated yet",
        az = "Xəta: Worker hələ yenilənməyib",
        ru = "Ошибка: воркер ещё не обновлён"
    )
}
