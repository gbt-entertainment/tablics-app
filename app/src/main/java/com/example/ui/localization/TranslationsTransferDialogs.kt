package com.example.ui.localization

object AppL10nTransfer {

    // --- TabCoinDialog Months & Navigation ---
    fun monthName(monthIndex: Int, lang: AppLanguage): String = when (monthIndex.coerceIn(0, 11)) {
        0 -> loc(lang, "January", "Yanvar", "Январь")
        1 -> loc(lang, "February", "Fevral", "Февраль")
        2 -> loc(lang, "March", "Mart", "Март")
        3 -> loc(lang, "April", "Aprel", "Апрель")
        4 -> loc(lang, "May", "May", "Май")
        5 -> loc(lang, "June", "İyun", "Июнь")
        6 -> loc(lang, "July", "İyul", "Июль")
        7 -> loc(lang, "August", "Avqust", "Август")
        8 -> loc(lang, "September", "Sentyabr", "Сентябрь")
        9 -> loc(lang, "October", "Oktyabr", "Октябрь")
        10 -> loc(lang, "November", "Noyabr", "Ноябрь")
        else -> loc(lang, "December", "Dekabr", "Декабрь")
    }

    fun prevMonthCd(lang: AppLanguage) = loc(
        lang, "Previous month", "Əvvəlki ay", "Предыдущий месяц"
    )

    fun nextMonthCd(lang: AppLanguage) = loc(
        lang, "Next month", "Növbəti ay", "Следующий месяц"
    )

    // --- NeonHighlighterComponents ---
    fun neonMarkerTitle(lang: AppLanguage) = loc(
        lang, "Neon highlighter", "Neon marker", "Неоновый маркер"
    )

    fun neonHighlightDatePrefix(dayName: String, lang: AppLanguage) = loc(
        lang, "Highlight date: $dayName", "Tarix seçimi: $dayName", "Выделение даты: $dayName"
    )

    fun neonPreviewFallback(lang: AppLanguage) = loc(
        lang, "Neon highlight", "Neon qeyd", "Неоновое выделение"
    )

    fun neonPickShadeLabel(lang: AppLanguage) = loc(
        lang, "Choose marker color:", "Marker rəngini seçin:", "Выберите оттенок маркера:"
    )

    fun neonNoteLabel(lang: AppLanguage) = loc(
        lang, "Date note (optional)", "Tarix üçün qeyd (istəyə bağlı)", "Заметка для даты (необязательно)"
    )

    fun neonNotePlaceholder(lang: AppLanguage) = loc(
        lang, "e.g. Exam day!", "Məsələn: İmtahan!", "Например: Контрольная работа!"
    )

    fun neonQuickTags(lang: AppLanguage): List<String> = when (lang) {
        AppLanguage.RU -> listOf("Контрольная!", "Экзамен", "Важно", "ДР", "Событие", "Выходной")
        AppLanguage.AZ -> listOf("Yoxlama!", "İmtahan", "Vacib", "Ad günü", "Tədbir", "İstirahət")
        AppLanguage.EN -> listOf("Test!", "Exam", "Important", "Birthday", "Event", "Day off")
    }

    fun eraseBtn(lang: AppLanguage) = loc(
        lang, "Erase", "Sil", "Стереть"
    )

    fun highlightBtn(lang: AppLanguage) = loc(
        lang, "Highlight", "Seç", "Выделить"
    )

    // --- QrShowDialog ---
    fun qrGradeSubtitle(name: String, grade: Int, lessonCount: Int, lang: AppLanguage) = if (name.isNotBlank()) {
        loc(lang, "$name • Grade $grade", "$name • $grade-ci sinif", "$name • $grade класс")
    } else {
        loc(lang, "$lessonCount classes in schedule", "Cədvəldə $lessonCount dərs", "$lessonCount уроков в расписании")
    }

    fun qrOfflineChip(lang: AppLanguage) = loc(
        lang, "Offline QR (Direct)", "Oflayn QR (birbaşa)", "Офлайн QR (прямой)"
    )

    fun qrCloudChip(lang: AppLanguage) = loc(
        lang, "Cloud Code", "Bulud kodu", "Облачный код"
    )

    fun qrScanWithCamTag(lang: AppLanguage) = loc(
        lang,
        "Tablics Express QR • Scan with camera",
        "Tablics Express QR • Kamera ilə skan et",
        "Tablics Express QR • Сканируй камерой"
    )

    fun qrGenerating(lang: AppLanguage) = loc(
        lang, "Generating QR code...", "QR kod yaradılır...", "Генерация QR-кода..."
    )

    fun qrCloudNeedUpload(lang: AppLanguage) = loc(
        lang,
        "Upload your schedule to the cloud first for a Cloud QR",
        "Bulud QR üçün əvvəlcə cədvəli buluda yükləyin",
        "Для облачного QR необходимо сначала выгрузить расписание в облако"
    )

    fun uploadToCloudBtn(lang: AppLanguage) = loc(
        lang, "Upload to cloud", "Buluda yüklə", "Выгрузить в облако"
    )

    fun qrAddLessonsHint(lang: AppLanguage) = loc(
        lang,
        "Add classes to generate a QR code",
        "QR kod yaratmaq üçün dərs əlavə edin",
        "Добавьте уроки в расписание, чтобы сгенерировать QR-код"
    )

    fun nfcTapTitle(lang: AppLanguage) = loc(
        lang, "1-Tap Share (NFC)", "1 toxunuşla ötür (NFC)", "Передача в 1 касание (NFC)"
    )

    fun nfcStatusMsg(supported: Boolean, enabled: Boolean, lang: AppLanguage) = when {
        !supported -> loc(
            lang,
            "NFC is not supported on this device (scan QR instead)",
            "Bu cihaz NFC dəstəkləmir (QR skan edin)",
            "NFC не поддерживается этим устройством (сканируйте QR)"
        )
        !enabled -> loc(
            lang,
            "NFC is off (enable it in Android settings to tap-to-share)",
            "NFC sönülüdür (Android ayarlarından aktivləşdirin)",
            "NFC выключен (включите в настройках Android для передачи касанием)"
        )
        else -> loc(
            lang,
            "Touch backs of phones together — schedule transfers instantly!",
            "Telefonları arxa-arxaya toxundurun — cədvəl dərhal ötürüləcək!",
            "Приложите телефон задней крышкой к телефону друга — расписание передастся мгновенно!"
        )
    }

    fun howToShareTitle(lang: AppLanguage) = loc(
        lang,
        "💡 How to share your schedule:",
        "💡 Cədvəli necə paylaşmaq olar:",
        "💡 Как передать расписание:"
    )

    fun shareBtn(lang: AppLanguage) = loc(
        lang, "Share", "Paylaş", "Поделиться"
    )

    fun myTransferCodePrefix(syncId: String, lang: AppLanguage) = loc(
        lang,
        "My Tablics schedule code: $syncId",
        "Tablics cədvəl kodum: $syncId",
        "Мой код расписания в Tablics: $syncId"
    )

    fun copyShortBtn(lang: AppLanguage) = AppL10nAuth.copyShort(lang)

    fun codeCopiedToast(syncId: String, lang: AppLanguage) = loc(
        lang,
        "Code copied: $syncId",
        "Kod kopyalandı: $syncId",
        "Код скопирован: $syncId"
    )

    // --- QrScannerDialog & NfcReceivedDialog ---
    fun qrNotFoundInImage(lang: AppLanguage) = loc(
        lang,
        "No QR code found in image",
        "Şəkildə QR kod tapılmadı",
        "QR-код на изображении не найден"
    )

    fun imageReadError(msg: String, lang: AppLanguage) = loc(
        lang,
        "Image read error: $msg",
        "Şəkil oxuma xətası: $msg",
        "Ошибка чтения изображения: $msg"
    )

    fun scheduleSyncedToast(lang: AppLanguage) = loc(
        lang,
        "Schedule synced successfully!",
        "Cədvəl uğurla sinxronlaşdırıldı!",
        "Расписание успешно синхронизировано!"
    )

    fun cameraPermissionQrDesc(lang: AppLanguage) = loc(
        lang,
        "Camera access is required to scan a QR code",
        "QR kodu skan etmək üçün kamera icazəsi lazımdır",
        "Доступ к камере необходим для сканирования QR-кода"
    )

    fun allowCameraBtn(lang: AppLanguage) = loc(
        lang, "Allow camera", "Kameraya icazə ver", "Разрешить камеру"
    )

    fun pickPhotoGalleryBtn(lang: AppLanguage) = loc(
        lang, "Choose photo from gallery", "Qalereyadan şəkil seç", "Выбрать фото из галереи"
    )

    fun qrUpdatedCountToast(count: Int, lang: AppLanguage) = loc(
        lang,
        "Schedule updated! ($count classes)",
        "Cədvəl yeniləndi! ($count dərs)",
        "Расписание обновлено! ($count уроков)"
    )

    fun qrRecognitionErr(lang: AppLanguage) = loc(
        lang, "QR recognition error", "QR tanıma xətası", "Ошибка распознавания QR-кода"
    )

    fun scanAgainBtn(lang: AppLanguage) = loc(
        lang, "Scan again", "Yenidən skan et", "Сканировать снова"
    )

    fun scheduleReceivedTitle(lang: AppLanguage) = loc(
        lang, "Schedule received!", "Cədvəl alındı!", "Расписание получено!"
    )

    fun lessonsFoundLabel(count: Int, days: String, lang: AppLanguage) = loc(
        lang,
        "Found classes: $count • $days",
        "Tapılan dərs: $count • $days",
        "Найдено уроков: $count • $days"
    )

    fun subjectsInScheduleLabel(lang: AppLanguage) = loc(
        lang, "Subjects in schedule:", "Cədvəldəki fənlər:", "Предметы в расписании:"
    )

    fun replaceScheduleWarning(lang: AppLanguage) = loc(
        lang,
        "⚠️ Warning: your current schedule will be replaced with the scanned one.",
        "⚠️ Diqqət: hazırkı cədvəliniz tam əvəz olunacaq.",
        "⚠️ Внимание: текущее расписание будет полностью заменено на отсканированное."
    )

    fun applyScheduleBtn(lang: AppLanguage) = loc(
        lang, "Apply schedule", "Cədvəli tətbiq et", "Применить расписание"
    )

    fun loadingFromCloudTitle(lang: AppLanguage) = loc(
        lang,
        "Loading schedule from cloud...",
        "Cədvəl buluddan yüklənir...",
        "Загрузка расписания из облака..."
    )

    fun codePrefix(syncId: String, lang: AppLanguage) = loc(
        lang, "Code: $syncId", "Kod: $syncId", "Код: $syncId"
    )

    fun loadErrorTitle(lang: AppLanguage) = loc(
        lang, "Loading failed", "Yükləmə xətası", "Ошибка загрузки"
    )

    fun retryBtn(lang: AppLanguage) = loc(
        lang, "Retry", "Yenidən cəhd et", "Повторить"
    )

    fun syncDoneTitle(lang: AppLanguage) = loc(
        lang, "Sync completed!", "Sinxronizasiya tamamlandı!", "Синхронизация завершена!"
    )

    fun studentIdCardTitle(lang: AppLanguage) = loc(
        lang, "Student ID Card", "Tələbə ID kartı", "ID-карта ученика"
    )

    fun doneBtn(lang: AppLanguage) = loc(
        lang, "Done", "Hazır", "Готово"
    )

    fun nfcReceivedTitle(lang: AppLanguage) = loc(
        lang,
        "Schedule transferred via NFC!",
        "Cədvəl NFC ilə ötürüldü!",
        "Расписание передано по NFC!"
    )

    fun nfcReceivedSub(lang: AppLanguage) = loc(
        lang,
        "Phones touched and data received successfully",
        "Telefonlar toxundu və məlumat uğurla alındı",
        "Телефоны соприкоснулись и данные успешно получены"
    )

    fun lessonCountColon(lang: AppLanguage) = loc(
        lang, "Class count:", "Dərs sayı:", "Количество уроков:"
    )

    fun daysOfWeekColon(lang: AppLanguage) = loc(
        lang, "Days of week:", "Həftənin günləri:", "Дни недели:"
    )

    fun allDaysFallback(lang: AppLanguage) = loc(
        lang, "All days", "Bütün günlər", "Все дни"
    )

    fun replaceMyScheduleBtn(lang: AppLanguage) = loc(
        lang, "Replace my schedule", "Cədvəlimi əvəz et", "Заменить моё расписание"
    )

    fun mergeSchedulesBtn(lang: AppLanguage) = loc(
        lang, "Merge with current", "Hazırkı ilə birləşdir", "Объединить с текущим"
    )

    fun themesAndSkinsShopBtn(lang: AppLanguage) = loc(
        lang, "Themes & Skins Shop", "Tema və Skin Mağazası", "Магазин тем и скинов"
    )

    fun qrShareEmailSubject(lang: AppLanguage) = loc(
        lang, "Tablics Schedule", "Tablics Dərs Cədvəli", "Расписание Tablics"
    )

    fun flashlightCd(lang: AppLanguage) = loc(
        lang, "Flashlight", "Fənər", "Фонарик"
    )
}
