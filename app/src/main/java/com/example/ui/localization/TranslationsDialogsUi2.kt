package com.example.ui.localization

object AppL10nDialogsUi2 {

    // --- SubjectBookDialog & TextbookDialog ---
    fun bookAttachedToast(subject: String, lang: AppLanguage) = loc(
        lang,
        "Book attached to \"$subject\" 📖",
        "\"$subject\" fənninə kitab əlavə edildi 📖",
        "Книга прикреплена к «$subject» 📖"
    )

    fun bookRemovedToast(lang: AppLanguage) = loc(
        lang, "Book removed", "Kitab silindi", "Книга удалена"
    )

    fun subjectBookTitle(lang: AppLanguage) = loc(
        lang, "Textbook / Book", "Dərslik / Kitab", "Учебник / Книга"
    )

    fun fileSizeLabel(size: String, lang: AppLanguage) = loc(
        lang, "Size: $size", "Ölçü: $size", "Размер: $size"
    )

    fun changeFileLabel(lang: AppLanguage) = loc(
        lang, "Change file", "Faylı dəyiş", "Изменить файл"
    )

    fun bookOpenTip(lang: AppLanguage) = loc(
        lang,
        "💡 Tapping this subject's icon will now open the book instantly!",
        "💡 İndi bu fənnin ikonuna toxunduqda kitab dərhal açılacaq!",
        "💡 Теперь при нажатии на иконку этого предмета книга откроется моментально!"
    )

    fun openBtn(lang: AppLanguage) = loc(
        lang, "Open", "Aç", "Открыть"
    )

    fun noBookTitle(lang: AppLanguage) = loc(
        lang, "No book attached", "Kitab əlavə edilməyib", "Учебник не прикреплен"
    )

    fun noBookDesc(lang: AppLanguage) = loc(
        lang,
        "Attach a PDF or any document (EPUB, DOCX, etc.) to open it in 1 tap right from your schedule!",
        "PDF kitab və ya istənilən sənəd (EPUB, DOCX və s.) əlavə edin — bir toxunuşla açın!",
        "Прикрепите PDF-книгу или документ любого формата (EPUB, DOCX и др.). Открывайте в 1 касание из расписания!"
    )

    fun choosePdfOrFileBtn(lang: AppLanguage) = loc(
        lang, "Choose PDF or file", "PDF və ya fayl seç", "Выбрать PDF или файл"
    )

    fun textbookSubtitle(lang: AppLanguage) = loc(
        lang, "Subject textbook", "Fənn üzrə dərslik", "Учебник по предмету"
    )

    fun documentFallbackBadge(lang: AppLanguage) = loc(
        lang, "DOCUMENT", "SƏNƏD", "ДОКУМЕНТ"
    )

    fun openTextbookNowBtn(lang: AppLanguage) = loc(
        lang, "Open textbook now", "Dərsliyi indi aç", "Открыть учебник прямо сейчас"
    )

    fun attachPdfOrBookBtn(lang: AppLanguage) = loc(
        lang, "Attach PDF or another book", "PDF və ya kitab əlavə et", "Прикрепить PDF или другую книгу"
    )

    // --- PinLockDialog ---
    fun pinEnterTitle(lang: AppLanguage) = loc(
        lang, "Enter PIN", "PIN daxil edin", "Введите PIN-код"
    )

    fun pinEnterSub(lang: AppLanguage) = loc(
        lang,
        "Protect your personal notes and grades",
        "Şəxsi qeydlər və qiymətlərin qorunması",
        "Защита личных заметок и оценок"
    )

    fun pinRepeatTitle(lang: AppLanguage) = loc(
        lang, "Repeat PIN", "PIN-i təkrarlayın", "Повторите PIN-код"
    )

    fun pinCreateTitle(lang: AppLanguage) = loc(
        lang, "Create a 4-digit PIN", "4 rəqəmli PIN yaradın", "Придумайте 4-значный PIN"
    )

    fun pinRepeatNewTitle(lang: AppLanguage) = loc(
        lang, "Repeat new PIN", "Yeni PIN-i təkrarlayın", "Повторите новый PIN"
    )

    fun pinEnterNewTitle(lang: AppLanguage) = loc(
        lang, "Enter new PIN", "Yeni PIN daxil edin", "Введите новый PIN"
    )

    fun pinConfirmSub(lang: AppLanguage) = loc(
        lang,
        "Confirm to make sure it matches",
        "Düzgünlüyü təsdiqləmək üçün",
        "Для подтверждения правильности"
    )

    fun pinProtectSub(lang: AppLanguage) = loc(
        lang, "Protects access to your data", "Məlumatlarınızın qorunması", "Защита ваших данных"
    )

    fun pinWrongErr(lang: AppLanguage) = loc(
        lang, "Incorrect PIN", "Yanlış PIN", "Неверный PIN-код"
    )

    fun pinMismatchErr(lang: AppLanguage) = loc(
        lang,
        "PINs do not match. Try again",
        "PIN-lər uyğun gəlmir. Yenidən cəhd edin",
        "PIN-коды не совпадают. Попробуйте снова"
    )

    // --- TimePickerDialog ---
    fun hoursLabel(lang: AppLanguage) = loc(
        lang, "Hours", "Saat", "Часы"
    )

    fun minutesLabel(lang: AppLanguage) = loc(
        lang, "Minutes", "Dəqiqə", "Минуты"
    )

    fun firstShiftMorningPreset(lang: AppLanguage) = loc(
        lang, "1st shift (morning):", "1-ci növbə (səhər):", "1-я смена (утро):"
    )

    fun secondShiftDayPreset(lang: AppLanguage) = loc(
        lang, "2nd shift (afternoon):", "2-ci növbə (günorta):", "2-я смена (день):"
    )

    fun selectBtn(lang: AppLanguage) = loc(
        lang, "Select", "Seç", "Выбрать"
    )

    fun pinAccessNotesSub(lang: AppLanguage) = loc(
        lang,
        "Used to access private notes and grades",
        "Şəxsi qeydlər və qiymətlərə giriş üçün istifadə olunur",
        "Используется для доступа к личным заметкам и оценкам"
    )

    fun pinConfirmNewSub(lang: AppLanguage) = loc(
        lang, "Confirm new PIN", "Yeni PIN-i təsdiqləyin", "Подтвердите новый PIN"
    )

    fun pinBiometricCd(lang: AppLanguage) = loc(
        lang, "Biometric unlock", "Biometrik kilid açma", "Вход по биометрии"
    )

    fun pinBackspaceCd(lang: AppLanguage) = loc(
        lang, "Delete digit", "Rəqəmi sil", "Удалить цифру"
    )

    fun hoursLessCd(lang: AppLanguage) = loc(lang, "Decrease hours", "Saatı azalt", "Меньше часов")
    fun hoursMoreCd(lang: AppLanguage) = loc(lang, "Increase hours", "Saatı artır", "Больше часов")
    fun minutesLessCd(lang: AppLanguage) = loc(lang, "Decrease minutes", "Dəqiqəni azalt", "Меньше минут")
    fun minutesMoreCd(lang: AppLanguage) = loc(lang, "Increase minutes", "Dəqiqəni artır", "Больше минут")
}
