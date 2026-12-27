package com.example.ui.localization

import com.example.data.classroom.ClassSubTab
import com.example.data.classroom.IdeaStatus

object AppL10nClass {

    fun tabMyClass(lang: AppLanguage) = loc(
        lang, en = "My Class", az = "Sinifim", ru = "Мой класс"
    )

    fun screenTitle(lang: AppLanguage) = loc(
        lang, en = "My Class", az = "Mənim sinifim", ru = "Мой класс"
    )

    // Student ID Passport Gate & Badge
    fun authGateTitle(lang: AppLanguage) = loc(
        lang,
        en = "Student ID Passport Required",
        az = "Tələbə ID Pasportu Tələb Olunur",
        ru = "Нужен ID паспорта"
    )

    fun authGateDesc(lang: AppLanguage) = loc(
        lang,
        en = "Create or sign in to your Tablics ID passport in Settings to create or join a class by 6-digit code.",
        az = "6 rəqəmli kodla sinifə qoşulmaq və ya yaratmaq üçün Ayarlarda Tablics ID pasportunuza daxil olun.",
        ru = "Создайте или войдите в свой ID паспорта Tablics, чтобы создавать классы и заходить по 6-значному коду."
    )

    fun authGateBtn(lang: AppLanguage) = loc(
        lang,
        en = "Open ID Settings",
        az = "ID Ayarlarını Aç",
        ru = "Открыть паспорт ID"
    )

    fun passportBadgeLabel(cardId: String, name: String, lang: AppLanguage) = loc(
        lang,
        en = "Passport ID: $cardId • $name",
        az = "Pasport ID: $cardId • $name",
        ru = "ID паспорта: $cardId • $name"
    )

    // No-class Onboarding (Create or Join with 6-digit code)
    fun joinOrCreateSubtitle(lang: AppLanguage) = loc(
        lang,
        en = "You can belong to one active class at a time",
        az = "Eyni anda yalnız bir aktiv sinifdə ola bilərsiniz",
        ru = "Одновременно можно состоять только в одном активном классе"
    )

    fun joinClassTitle(lang: AppLanguage) = loc(
        lang,
        en = "Join by 6-digit code",
        az = "6 rəqəmli kodla qoşul",
        ru = "Войти по 6-значному коду"
    )

    fun joinClassDesc(lang: AppLanguage) = loc(
        lang,
        en = "Ask your classmate or teacher for the 6-digit invite code",
        az = "Sinif yoldaşınızdan və ya müəllimdən 6 rəqəmli dəvət kodunu alın",
        ru = "Попросите у одноклассника или учителя 6-значный код приглашения"
    )

    fun codeLabel(lang: AppLanguage) = loc(
        lang, en = "6-digit code", az = "6 rəqəmli kod", ru = "6-значный код"
    )

    fun joinBtn(lang: AppLanguage) = loc(
        lang, en = "Join class", az = "Sinifə qoşul", ru = "Присоединиться"
    )

    fun createClassTitle(lang: AppLanguage) = loc(
        lang,
        en = "Create a new class",
        az = "Yeni sinif yarat",
        ru = "Создать новый класс"
    )

    fun createClassDesc(lang: AppLanguage) = loc(
        lang,
        en = "We will generate a unique 6-digit invite code for your classmates",
        az = "Sinif yoldaşlarınız üçün unikal 6 rəqəmli kod yaradılacaq",
        ru = "Мы создадим уникальный 6-значный код, по которому подключатся одноклассники"
    )

    fun classNameLabel(lang: AppLanguage) = loc(
        lang, en = "Class name (e.g. 10-A)", az = "Sinif adı (məs. 10-A)", ru = "Название класса (напр. 10-А)"
    )

    fun classDescLabel(lang: AppLanguage) = loc(
        lang, en = "Description (optional)", az = "Təsvir (istəyə bağlı)", ru = "Описание (необязательно)"
    )

    fun createBtn(lang: AppLanguage) = loc(
        lang, en = "Create class", az = "Sinif yarat", ru = "Создать класс"
    )

    // Header & Membership
    fun inviteCodeChip(code: String, lang: AppLanguage) = loc(
        lang,
        en = "Code: $code",
        az = "Kod: $code",
        ru = "Код: $code"
    )

    fun codeRotatesIn(countdown: String, lang: AppLanguage) = loc(
        lang,
        en = "Rotates in $countdown",
        az = "$countdown yenilənir",
        ru = "Смена через $countdown"
    )

    fun codeCopiedToast(code: String, lang: AppLanguage) = loc(
        lang,
        en = "Class code $code copied",
        az = "Sinif kodu $code kopyalandı",
        ru = "Код класса $code скопирован"
    )

    fun changeCodeBtn(lang: AppLanguage) = loc(
        lang, en = "Change code", az = "Kodu dəyiş", ru = "Изменить код"
    )

    fun changeCodeDialogTitle(lang: AppLanguage) = loc(
        lang, en = "Change class code", az = "Sinif kodunu dəyiş", ru = "Изменить код класса"
    )

    fun changeCodeDialogDesc(lang: AppLanguage) = loc(
        lang,
        en = "Enter a custom 6-digit code or generate a new random one. It stays active for 6 hours.",
        az = "Öz 6 rəqəmli kodunuzu yazın və ya yeni təsadüfi kod yaradın. Kod 6 saat aktiv qalır.",
        ru = "Введите свой 6-значный код или создайте новый случайный. Код действует 6 часов."
    )

    fun saveCodeBtn(lang: AppLanguage) = loc(
        lang, en = "Save", az = "Yadda saxla", ru = "Сохранить"
    )

    fun generateNewCodeBtn(lang: AppLanguage) = loc(
        lang, en = "New random", az = "Yeni təsadüfi", ru = "Новый случайный"
    )

    fun codeChangedToast(code: String, lang: AppLanguage) = loc(
        lang,
        en = "Class code changed to $code",
        az = "Sinif kodu dəyişdirildi: $code",
        ru = "Код класса изменён: $code"
    )

    fun codeAlreadyUsedError(lang: AppLanguage) = loc(
        lang,
        en = "This 6-digit code is already used by another class",
        az = "Bu 6 rəqəmli kod başqa sinifdə istifadə olunur",
        ru = "Этот 6-значный код уже используется другим классом"
    )

    fun onlyOwnerCanChangeCodeError(lang: AppLanguage) = loc(
        lang,
        en = "Only the class admin can change the code",
        az = "Kodu yalnız sinif admini dəyişə bilər",
        ru = "Менять код может только создатель класса"
    )

    fun membersCountBadge(count: Int, lang: AppLanguage) = loc(
        lang,
        en = "$count members",
        az = "$count üzv",
        ru = "$count уч."
    )

    fun leaveClassTitle(lang: AppLanguage) = loc(
        lang, en = "Leave class?", az = "Sinifdən çıxmaq?", ru = "Выйти из класса?"
    )

    fun leaveClassBody(className: String, lang: AppLanguage) = loc(
        lang,
        en = "You will leave \"$className\" and can join another class with a 6-digit code.",
        az = "\"$className\" sinfindən çıxacaqsınız və 6 rəqəmli kodla başqa sinifə qoşula bilərsiniz.",
        ru = "Вы покинете класс «$className» и сможете войти в другой класс по 6-значному коду."
    )

    fun leaveBtn(lang: AppLanguage) = loc(
        lang, en = "Leave", az = "Çıx", ru = "Выйти"
    )

    fun cancelBtn(lang: AppLanguage) = loc(
        lang, en = "Cancel", az = "Ləğv et", ru = "Отмена"
    )

    fun classCreatedToast(code: String, lang: AppLanguage) = loc(
        lang,
        en = "Class created! Share code $code",
        az = "Sinif yaradıldı! Kodu paylaşın: $code",
        ru = "Класс создан! Код приглашения: $code"
    )

    fun joinedClassToast(className: String, lang: AppLanguage) = loc(
        lang,
        en = "Welcome to $className!",
        az = "$className sinfinə xoş gəldiniz!",
        ru = "Вы вошли в класс «$className»!"
    )

    fun invalidCodeError(lang: AppLanguage) = loc(
        lang,
        en = "Enter a valid 6-digit code",
        az = "Düzgün 6 rəqəmli kod daxil edin",
        ru = "Введите корректный 6-значный код"
    )

    fun classCodeExpiredError(lang: AppLanguage) = loc(
        lang,
        en = "This code expired (codes rotate every 6 hours). Ask your classmate for the new code.",
        az = "Bu kodun müddəti bitib (kodlar hər 6 saatdan bir dəyişir). Yeni kodu istəyin.",
        ru = "Срок действия кода истёк (код меняется каждые 6 часов). Попросите новый код у одноклассника."
    )

    fun classCodeNotFoundError(lang: AppLanguage) = loc(
        lang,
        en = "No class found for this 6-digit code",
        az = "Bu 6 rəqəmli kodla sinif tapılmadı",
        ru = "Класс с таким 6-значным кодом не найден"
    )

    fun membersSheetTitle(lang: AppLanguage) = loc(
        lang, en = "Class Members", az = "Sinif üzvləri", ru = "Участники класса"
    )

    fun ownerBadge(lang: AppLanguage) = loc(
        lang, en = "Admin", az = "Admin", ru = "Создатель"
    )

    // Sub-tabs
    fun subTabTitle(tab: ClassSubTab, lang: AppLanguage): String = when (tab) {
        ClassSubTab.CHAT -> loc(lang, en = "Chat", az = "Söhbət", ru = "Чат")
        ClassSubTab.IDEAS -> loc(lang, en = "Ideas", az = "İdeyalar", ru = "Задумки")
        ClassSubTab.MEMOGRAM -> loc(lang, en = "Memogram", az = "Memogram", ru = "Мемограм")
        ClassSubTab.CALLS -> loc(lang, en = "Calls", az = "Zənglər", ru = "Созвоны")
    }

    // Chat
    fun chatEmpty(lang: AppLanguage) = loc(
        lang,
        en = "No messages yet. Say hello to your class!",
        az = "Hələ mesaj yoxdur. Sinifə salam deyin!",
        ru = "Сообщений пока нет. Поздоровайтесь с классом!"
    )

    fun chatPlaceholder(lang: AppLanguage) = loc(
        lang,
        en = "Message...",
        az = "Mesaj...",
        ru = "Сообщение..."
    )

    fun replyingToPrefix(name: String, lang: AppLanguage) = loc(
        lang,
        en = "Replying to $name",
        az = "$name cavab",
        ru = "Ответ: $name"
    )

    fun backBtn(lang: AppLanguage) = loc(
        lang, en = "Back", az = "Geri", ru = "Назад"
    )

    fun voiceRecordBtn(lang: AppLanguage) = loc(
        lang, en = "Voice message", az = "Səsli mesaj", ru = "Голосовое сообщение"
    )

    fun micPermissionNeeded(lang: AppLanguage) = loc(
        lang,
        en = "Microphone permission is required for voice messages",
        az = "Səsli mesaj üçün mikrofon icazəsi lazımdır",
        ru = "Для голосовых сообщений нужно разрешение на микрофон"
    )

    fun voiceTooShortOrFailed(lang: AppLanguage) = loc(
        lang,
        en = "Could not record voice message",
        az = "Səsli mesajı yazmaq mümkün olmadı",
        ru = "Не удалось записать голосовое сообщение"
    )

    fun attachPhotoBtn(lang: AppLanguage) = loc(
        lang, en = "Attach photo", az = "Şəkil əlavə et", ru = "Прикрепить фото"
    )

    fun emojiBtn(lang: AppLanguage) = loc(
        lang, en = "Emoji", az = "Emoji", ru = "Смайлики"
    )

    fun voiceUploadFailed(lang: AppLanguage) = loc(
        lang,
        en = "Failed to send voice message",
        az = "Səsli mesaj göndərilmədi",
        ru = "Не удалось отправить голосовое сообщение"
    )

    fun voicePlayCd(lang: AppLanguage) = loc(
        lang, en = "Play voice message", az = "Səsi oxut", ru = "Воспроизвести"
    )

    fun voicePauseCd(lang: AppLanguage) = loc(
        lang, en = "Pause voice message", az = "Dayandır", ru = "Пауза"
    )

    fun chatPhotoLabel(lang: AppLanguage) = loc(
        lang, en = "Photo", az = "Şəkil", ru = "Фото"
    )

    fun recordingLabel(lang: AppLanguage) = loc(
        lang, en = "Recording", az = "Yazılır", ru = "Запись"
    )

    // Ideas
    fun newIdeaBtn(lang: AppLanguage) = loc(
        lang, en = "Propose idea", az = "İdeya təklif et", ru = "Предложить задумку"
    )

    fun ideaTitleLabel(lang: AppLanguage) = loc(
        lang, en = "Idea title", az = "İdeya başlığı", ru = "Заголовок задумки"
    )

    fun ideaDescLabel(lang: AppLanguage) = loc(
        lang, en = "Details", az = "Təfərrüatlar", ru = "Подробности"
    )

    fun ideasEmpty(lang: AppLanguage) = loc(
        lang,
        en = "No ideas yet. Propose something cool and vote!",
        az = "Hələ ideya yoxdur. Maraqlı bir fikir təklif edin və səs verin!",
        ru = "Задумок пока нет. Предложите идею и голосуйте!"
    )

    fun ideaStatusLabel(status: IdeaStatus, lang: AppLanguage): String = when (status) {
        IdeaStatus.PROPOSED -> loc(lang, en = "Proposed", az = "Təklif edilib", ru = "Предложено")
        IdeaStatus.IN_PROGRESS -> loc(lang, en = "In Progress", az = "İşlənir", ru = "В работе")
        IdeaStatus.DONE -> loc(lang, en = "Done", az = "Hazırdır", ru = "Готово")
        IdeaStatus.DECLINED -> loc(lang, en = "Declined", az = "Rədd edilib", ru = "Отклонено")
    }

    fun filterAll(lang: AppLanguage) = loc(lang, en = "All", az = "Hamısı", ru = "Все")
    fun filterTop(lang: AppLanguage) = loc(lang, en = "Top", az = "Top", ru = "Топ")

    // Memogram
    fun newMemeHint(lang: AppLanguage) = loc(
        lang,
        en = "Share a meme or thought with the class...",
        az = "Siniflə mem və ya fikir paylaşın...",
        ru = "Запостить мем или мысль для класса..."
    )

    fun pickImageBtn(lang: AppLanguage) = loc(
        lang, en = "Photo", az = "Şəkil", ru = "Картинка"
    )

    fun postMemeBtn(lang: AppLanguage) = loc(
        lang, en = "Post", az = "Paylaş", ru = "Опубликовать"
    )

    fun memesEmpty(lang: AppLanguage) = loc(
        lang,
        en = "Memogram is empty. Drop the first meme!",
        az = "Memogram boşdur. İlk memi siz paylaşın!",
        ru = "В Мемограме пока пусто. Опубликуйте первый мем!"
    )

    fun commentsTitle(count: Int, lang: AppLanguage) = loc(
        lang, en = "Comments ($count)", az = "Şərhlər ($count)", ru = "Комментарии ($count)"
    )

    fun addCommentHint(lang: AppLanguage) = loc(
        lang, en = "Write a comment...", az = "Şərh yazın...", ru = "Написать комментарий..."
    )

    fun imageTooLargeToast(lang: AppLanguage) = loc(
        lang,
        en = "Could not compress image small enough",
        az = "Şəkli kifayət qədər sıxmaq mümkün olmadı",
        ru = "Не удалось сжать картинку для отправки"
    )

    // Discord-style Calls
    fun callsLobbyHeader(lang: AppLanguage) = loc(
        lang,
        en = "VOICE & VIDEO CHANNELS",
        az = "SƏS VƏ VİDEO KANALLARI",
        ru = "ГОЛОСОВЫЕ И ВИДЕОКАНАЛЫ"
    )

    fun newCallRoomBtn(lang: AppLanguage) = loc(
        lang, en = "New channel", az = "Yeni kanal", ru = "Создать канал"
    )

    fun newCallRoomTitle(lang: AppLanguage) = loc(
        lang, en = "Channel name", az = "Kanal adı", ru = "Название канала"
    )

    fun defaultGeneralRoomTitle(lang: AppLanguage) = loc(
        lang, en = "general-call", az = "ümumi-zəng", ru = "общий-созвон"
    )

    fun joinCallBtn(lang: AppLanguage) = loc(
        lang, en = "Join Call", az = "Qoşul", ru = "Войти в созвон"
    )

    fun liveCountLabel(count: Int, lang: AppLanguage) = loc(
        lang,
        en = if (count == 0) "Empty" else "$count in call",
        az = if (count == 0) "Boşdur" else "$count zəngdə",
        ru = if (count == 0) "Пусто" else "$count в звонке"
    )

    fun waitingForGroupNotice(lang: AppLanguage) = loc(
        lang,
        en = "Group call mode — waiting for 2+ classmates to join with camera or voice",
        az = "Qrup zəngi rejimi — digər sinif yoldaşlarının qoşulması gözlənilir",
        ru = "Групповой созвон для многих людей — ждём подключения одноклассников"
    )

    fun callConnectedBanner(roomName: String, count: Int, lang: AppLanguage) = loc(
        lang,
        en = "Video Connected • #$roomName ($count)",
        az = "Video Qoşuldu • #$roomName ($count)",
        ru = "Видео подключено • #$roomName ($count)"
    )

    fun youSuffix(name: String, lang: AppLanguage) = loc(
        lang, en = "$name (You)", az = "$name (Siz)", ru = "$name (Вы)"
    )

    fun tapToReturnToCall(lang: AppLanguage) = loc(
        lang,
        en = "Return to call",
        az = "Zəngə qayıt",
        ru = "Вернуться к созвону"
    )

    fun permissionsNeededToast(lang: AppLanguage) = loc(
        lang,
        en = "Camera and microphone permissions are needed for video calls",
        az = "Video zəng üçün kamera və mikrofon icazələri lazımdır",
        ru = "Для видеозвонка нужны разрешения на камеру и микрофон"
    )

    fun sendBtn(lang: AppLanguage) = loc(
        lang, en = "Send", az = "Göndər", ru = "Отправить"
    )

    fun deleteBtn(lang: AppLanguage) = loc(
        lang, en = "Delete", az = "Sil", ru = "Удалить"
    )
}
