package com.example.ui.localization

object AppL10nSettings {

    fun copiedToast(label: String, lang: AppLanguage) = loc(
        lang, "$label copied", "$label kopyalandı", "$label скопировано"
    )

    fun logoutConfirmTitle(lang: AppLanguage) = loc(
        lang, "Sign out of account?", "Hesabdan çıxılsın?", "Выйти из аккаунта?"
    )

    fun logoutConfirmText(cardId: String, lang: AppLanguage) = loc(
        lang,
        en = "You can sign back in anytime on any device using your Card ID ($cardId) and password.",
        az = "İstənilən cihazdan Kart ID ($cardId) və şifrənizlə yenidən daxil ola bilərsiniz.",
        ru = "Вы сможете снова войти с любого устройства по ID вашей карты ($cardId) и паролю."
    )

    fun logoutBtn(lang: AppLanguage) = loc(
        lang, "Sign out", "Çıxış", "Выйти"
    )

    fun studyShiftTitle(lang: AppLanguage) = loc(
        lang, "School Shift", "Tədris növbəsi", "Смена обучения"
    )

    fun studyShiftSub(lang: AppLanguage) = loc(
        lang,
        "1st or 2nd class shift",
        "1-ci və ya 2-ci dərs növbəsi",
        "1-я или 2-я смена уроков"
    )

    fun skinShopTitle(lang: AppLanguage) = loc(
        lang, "Skin Shop", "Skin Mağazası", "Магазин скинов"
    )

    fun skinShopSub(lang: AppLanguage) = loc(
        lang,
        "App-wide visual themes",
        "Bütün tətbiq üçün dizayn temaları",
        "Темы оформления для всего приложения"
    )

    fun currentThemePrefix(name: String, lang: AppLanguage) = loc(
        lang, "Current theme: $name", "Cari tema: $name", "Текущая тема: $name"
    )

    fun openSkinShopBtn(lang: AppLanguage) = loc(
        lang, "Open Skin Shop", "Skin mağazasını aç", "Открыть магазин скинов"
    )

    fun greetingTeacher(name: String, lang: AppLanguage) = loc(
        lang, "Hello, $name!", "Salam, $name!", "Здравствуйте, $name!"
    )

    fun greetingStudent(name: String, lang: AppLanguage) = loc(
        lang, "Hi, $name!", "Salam, $name!", "Привет, $name!"
    )

    fun teacherProfileMeta(role: String, count: Int, flag: String, country: String, lang: AppLanguage) = loc(
        lang,
        en = "👩‍🏫 $role • $count templates • $flag $country",
        az = "👩‍🏫 $role • $count fənn şablonu • $flag $country",
        ru = "👩‍🏫 $role • $count шаблонов предметов • $flag $country"
    )

    fun studentProfileMeta(grade: Int, count: Int, flag: String, country: String, lang: AppLanguage) = loc(
        lang,
        en = "🎓 Grade $grade • $count templates • $flag $country",
        az = "🎓 $grade-ci sinif • $count fənn şablonu • $flag $country",
        ru = "🎓 $grade класс • $count шаблонов предметов • $flag $country"
    )

    fun cardIdLabelValue(cardId: String, lang: AppLanguage) = loc(
        lang, "Card ID: $cardId", "Kart ID: $cardId", "ID карты: $cardId"
    )

    fun cardIdLabelShort(lang: AppLanguage) = loc(
        lang, "Card ID", "Kart ID", "ID карты"
    )

    fun copyCardIdCd(lang: AppLanguage) = AppL10nAuth.copyIdCd(lang)

    fun toServerBtn(lang: AppLanguage) = loc(
        lang, "To server", "Serverə", "На сервер"
    )

    fun fromServerBtn(lang: AppLanguage) = loc(
        lang, "From server", "Serverdən", "С сервера"
    )

    fun changeAccountPwdBtn(lang: AppLanguage) = loc(
        lang, "Change account password", "Hesab şifrəsini dəyiş", "Сменить пароль аккаунта"
    )

    fun setCardIdPwdBtn(lang: AppLanguage) = loc(
        lang, "Set password for ID Card", "ID kart üçün şifrə qoy", "Задать пароль для ID-карты"
    )

    fun editCardNameBtn(lang: AppLanguage) = loc(
        lang,
        "Edit name & surname (ID Card)",
        "Ad və soyadı dəyiş (ID kart)",
        "Изменить имя и фамилию (для ID-карты)"
    )

    fun resetSetupBtn(lang: AppLanguage) = loc(
        lang, "Redo setup", "Yenidən qur", "Сетап заново"
    )

    fun countryWeekImpact(desc: String, lang: AppLanguage) = loc(
        lang,
        "Affects school week: $desc.",
        "Dərs həftəsinə təsiri: $desc.",
        "Влияет на учебную неделю: $desc."
    )

    fun qrInstantBadge(lang: AppLanguage) = loc(
        lang, "Instant", "Ani", "Мгновенно"
    )

    fun transferCodeTitle(lang: AppLanguage) = loc(
        lang, "16-char Transfer Code", "16 simvollu köçürmə kodu", "16-значный код переноса"
    )

    fun transferCodeSub(lang: AppLanguage) = loc(
        lang,
        "Schedule, themes, coins and streak",
        "Cədvəl, temalar, sikkələr və zərbə rejimi",
        "Расписание, темы, монеты и ударный режим"
    )

    fun yourTransferCodeLabel(lang: AppLanguage) = loc(
        lang, "Your transfer code:", "Köçürmə kodunuz:", "Ваш код переноса:"
    )

    fun transferCode16Label(lang: AppLanguage) = loc(
        lang, "16-char code", "16 simvollu kod", "16-значный код"
    )

    fun codeNotGeneratedYet(lang: AppLanguage) = loc(
        lang, "Code not generated yet", "Kod hələ yaradılmayıb", "Код ещё не сгенерирован"
    )

    fun generateCodeBtn(lang: AppLanguage) = loc(
        lang, "Generate code", "Kod yarat", "Сгенерировать код"
    )

    fun refreshCodeBtn(lang: AppLanguage) = loc(
        lang, "Refresh code", "Kodu yenilə", "Обновить код"
    )

    fun offlineCodeLabel(lang: AppLanguage) = loc(
        lang, "Offline code", "Oflayn kod", "Офлайн-код"
    )

    fun offlineStringBtn(lang: AppLanguage) = loc(
        lang, "Offline string", "Oflayn sətir", "Офлайн-строка"
    )

    fun importTransferTitle(lang: AppLanguage) = loc(
        lang,
        en = "Import data (schedule, themes, coins, streak):",
        az = "Məlumatları köçür (cədvəl, tema, sikkə, zərbə):",
        ru = "Импортировать данные (расписание, темы, монеты, стрик):"
    )

    fun importTransferPlaceholder(lang: AppLanguage) = loc(
        lang,
        en = "XXXX-XXXX-XXXX-XXXX or TABLICS_V1 string",
        az = "XXXX-XXXX-XXXX-XXXX və ya TABLICS_V1 sətri",
        ru = "XXXX-XXXX-XXXX-XXXX или строка TABLICS_V1"
    )

    fun pastedToast(lang: AppLanguage) = loc(
        lang, "Pasted from clipboard", "Buferdən yapışdırıldı", "Вставлено из буфера"
    )

    fun pasteCd(lang: AppLanguage) = loc(
        lang, "Paste", "Yapışdır", "Вставить"
    )

    fun enterCodeOrOfflineToast(lang: AppLanguage) = loc(
        lang,
        "Enter a code or offline string",
        "Kod və ya oflayn sətir daxil edin",
        "Введите код или офлайн-строку"
    )

    fun transferToDeviceBtn(lang: AppLanguage) = loc(
        lang,
        "Restore data to this device",
        "Məlumatları bu cihaza köçür",
        "Перенести данные на это устройство"
    )

    fun transferringStatus(lang: AppLanguage) = loc(
        lang, "Transferring...", "Köçürülür...", "Выполняется перенос..."
    )

    fun backupTitle(lang: AppLanguage) = loc(
        lang, "Backup & Export", "Ehtiyat nüsxə", "Резервное копирование"
    )

    fun backupSub(lang: AppLanguage) = loc(
        lang,
        "CSV spreadsheets & JSON backups",
        "CSV cədvəllər və JSON nüsxələr",
        "CSV таблицы и JSON резервные копии"
    )

    fun csvExportBtn(lang: AppLanguage) = loc(
        lang, "CSV Export", "CSV ixrac", "CSV экспорт"
    )

    fun jsonBackupLabel(lang: AppLanguage) = loc(
        lang, "JSON Backup", "JSON nüsxə", "Резервная копия JSON"
    )

    fun copyJsonBtn(lang: AppLanguage) = loc(
        lang, "Copy JSON", "JSON kopyala", "Копия JSON"
    )

    fun notifLessonsSub(lang: AppLanguage) = loc(
        lang, "Class start reminders", "Dərs xatırlatmaları", "Напоминания об уроках"
    )

    fun remindMinutesBeforeLabel(lang: AppLanguage) = loc(
        lang,
        "Remind before (min):",
        "Neçə dəqiqə əvvəl:",
        "За сколько минут напоминать:"
    )

    fun minutesShort(mins: Int, lang: AppLanguage) = loc(
        lang, "$mins min", "$mins dəq", "$mins мин"
    )

    fun testNotifBtn(lang: AppLanguage) = loc(
        lang, "Test notification", "Test bildirişi", "Тест уведомления"
    )

    fun hwReminderTitle(lang: AppLanguage) = loc(
        lang, "Homework Reminder", "Ev tapşırığı xatırlatması", "Напоминание о Д/З"
    )

    fun hwReminderSub(lang: AppLanguage) = loc(
        lang,
        en = "Daily push • Resets Sunday 23:59 (end of week)",
        az = "Gündəlik bildiriş • Bazar 23:59-da sıfırlanır",
        ru = "Ежедневный пуш • Сброс в вс 23:59 (в конце недели)"
    )

    fun reminderTimeLabel(lang: AppLanguage) = loc(
        lang, "Reminder time:", "Xatırlatma vaxtı:", "Время напоминания:"
    )

    fun otherTimeBtn(lang: AppLanguage) = loc(
        lang, "Custom time", "Başqa vaxt", "Другое время"
    )

    fun testHwPushBtn(lang: AppLanguage) = loc(
        lang, "Test HW push", "Ev tap. testi", "Тест Д/З пуша"
    )

    fun hwAutoResetTip(lang: AppLanguage) = loc(
        lang,
        en = "💡 Homework automatically resets at 3:00 AM the following day.",
        az = "💡 Növbəti gün saat 03:00-da ev tapşırıqları avtomatik sıfırlanır.",
        ru = "💡 Ровно в 3:00 ночи следующего дня домашние задания автоматически сбрасываются."
    )

    fun nowBarTitle(lang: AppLanguage) = loc(
        lang, "Now Bar & Ongoing Pill", "Now Bar və Canlı Taymer", "Now Bar и Ongoing-пилюля"
    )

    fun nowBarSub(lang: AppLanguage) = loc(
        lang,
        "Automatically active during lessons",
        "Dərslər zamanı avtomatik aktivdir",
        "Включено автоматически во время уроков"
    )

    fun nowBarPillBullet(lang: AppLanguage) = loc(
        lang,
        "• Status bar pill: MM:SS timer",
        "• Status paneldə: MM:SS taymer",
        "• Пилюля в статус-баре: таймер ММ:СС"
    )

    fun nowBarLockBullet(lang: AppLanguage) = loc(
        lang,
        en = "• Expanded & lock screen Now Bar: subject name and remaining time",
        az = "• Genişləndirilmiş və kilid ekranında: dərs adı və qalan vaxt",
        ru = "• При развороте и в Now Bar (экран блокировки): название урока и сколько осталось до конца"
    )

    fun allowLiveUpdatesBtn(lang: AppLanguage) = loc(
        lang,
        "Allow Live Updates in System",
        "Sistemdə Live Updates icazəsi",
        "Разрешить Live Updates в системе"
    )

    fun testNowBarStartedToast(lang: AppLanguage) = loc(
        lang,
        "Test Now Bar started for 15 min",
        "Test Now Bar 15 dəq başladıldı",
        "Тест Now Bar запущен на 15 мин"
    )

    fun testNowBarBtn(lang: AppLanguage) = loc(
        lang, "Test Now Bar", "Now Bar testi", "Тест Now Bar"
    )

    fun timerHiddenToast(lang: AppLanguage) = loc(
        lang, "Timer hidden", "Taymer gizlədildi", "Таймер скрыт"
    )

    fun weatherUpdating(lang: AppLanguage) = loc(
        lang, "Updating weather...", "Hava yenilənir...", "Обновление погоды..."
    )

    fun cityNotSelected(lang: AppLanguage) = loc(
        lang, "City not selected", "Şəhər seçilməyib", "Город не выбран"
    )

    fun weatherLocationTitle(lang: AppLanguage) = loc(
        lang, "Weather & Location", "Hava və Geokasiya", "Погода и геолокация"
    )

    fun chooseCityOrGeoBtn(lang: AppLanguage) = loc(
        lang,
        "Choose city or location",
        "Şəhər və ya məkan seç",
        "Выбрать город или геолокацию"
    )

    fun themeAppearanceTitle(lang: AppLanguage) = loc(
        lang, "Appearance Theme", "Görünüş teması", "Тема оформления"
    )

    fun themeLight(lang: AppLanguage) = loc(
        lang, "Light", "Açıq", "Светлая"
    )

    fun themeDark(lang: AppLanguage) = loc(
        lang, "Dark", "Tünd", "Тёмная"
    )

    fun themeSystem(lang: AppLanguage) = loc(
        lang, "System", "Sistem", "Системная"
    )

    fun clearAllTitle(lang: AppLanguage) = loc(
        lang, "Clear entire schedule", "Bütün cədvəli təmizlə", "Очистить всё расписание"
    )

    fun clearAllWarning(lang: AppLanguage) = loc(
        lang,
        "Deletes all lessons and settings. This cannot be undone.",
        "Bütün dərsləri və ayarları silir. Geri qaytarıla bilməz.",
        "Удаляет все уроки и настройки. Действие необратимо."
    )

    fun clearAllDataBtn(lang: AppLanguage) = loc(
        lang, "Clear all data", "Bütün məlumatları sil", "Очистить все данные"
    )

    fun clearDialogTitle(lang: AppLanguage) = loc(
        lang, "Clear schedule?", "Cədvəl təmizlənsin?", "Очистить расписание?"
    )

    fun clearDialogText(lang: AppLanguage) = loc(
        lang,
        en = "Are you sure you want to delete all lessons? Consider creating a backup first.",
        az = "Bütün dərsləri silmək istədiyinizə əminsiniz? Əvvəlcə ehtiyat nüsxə saxlayın.",
        ru = "Вы уверены, что хотите удалить все уроки? Рекомендуется сначала сохранить резервную копию."
    )

    fun scheduleClearedToast(lang: AppLanguage) = loc(
        lang, "Schedule cleared", "Cədvəl təmizləndi", "Расписание очищено"
    )

    fun yesDeleteAllBtn(lang: AppLanguage) = loc(
        lang, "Yes, delete all", "Bəli, hamısını sil", "Да, удалить всё"
    )
}
