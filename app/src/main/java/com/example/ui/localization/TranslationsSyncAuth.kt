package com.example.ui.localization

object AppL10nAuth {

    fun googleSignInConfigNotFound(lang: AppLanguage) = loc(
        lang,
        en = "Google Sign-In configuration not found",
        az = "Google Sign-In konfiqurasiyası tapılmadı",
        ru = "Конфигурация Google Sign-In не найдена"
    )

    fun googleSignInWindowNotFound(lang: AppLanguage) = loc(
        lang,
        en = "Could not open Google dialog: window not found",
        az = "Google pəncərəsi açıla bilmədi",
        ru = "Не удалось запустить диалог Google: окно не найдено"
    )

    fun googleSignInUnknownCred(lang: AppLanguage) = loc(
        lang,
        en = "Unknown Google credential type",
        az = "Naməlum Google etimadnamə növü",
        ru = "Неизвестный тип учётных данных Google"
    )

    fun googleSignInNoCreds(lang: AppLanguage) = loc(
        lang,
        en = "No Google accounts found on device. You can continue as a guest.",
        az = "Cihazda Google hesabı tapılmadı. Qonaq kimi davam edə bilərsiniz.",
        ru = "На устройстве не найдены аккаунты Google. Вы можете продолжить без входа (как гость)."
    )

    fun googleSignInNetworkErr(lang: AppLanguage) = loc(
        lang,
        en = "Network error. You can continue without an account.",
        az = "Şəbəkə xətası. Hesabsız davam edə bilərsiniz.",
        ru = "Проблема с подключением к сети. Вы можете продолжить без аккаунта."
    )

    fun googleSignInFailed(err: String, lang: AppLanguage) = loc(
        lang,
        en = "Google Sign-In failed ($err). You can continue without an account.",
        az = "Google ilə giriş alınmadı ($err). Hesabsız davam edə bilərsiniz.",
        ru = "Не удалось войти через Google ($err). Вы можете продолжить без аккаунта."
    )

    fun signInSubtitle(lang: AppLanguage) = loc(
        lang,
        en = "Class schedule with Firebase cloud sync",
        az = "Firebase bulud sinxronizasiyalı dərs cədvəli",
        ru = "Расписание уроков с облачной синхронизацией Firebase"
    )

    fun featureScheduleTitle(lang: AppLanguage) = loc(
        lang, "School Schedule", "Dərs Cədvəli", "Учебное расписание"
    )

    fun featureScheduleDesc(lang: AppLanguage) = loc(
        lang,
        "Easy view of classes, rooms and topics",
        "Dərs, otaq və mövzuların rahat görünüşü",
        "Удобный просмотр уроков, кабинетов и тем"
    )

    fun featureShiftsTitle(lang: AppLanguage) = loc(
        lang, "1st & 2nd Shift", "1-ci və 2-ci növbə", "1-я и 2-я смена"
    )

    fun featureShiftsDesc(lang: AppLanguage) = loc(
        lang,
        "Instant bell schedule switching",
        "Zəng cədvəlinin ani dəyişdirilməsi",
        "Мгновенное переключение с расписанием"
    )

    fun featureCloudTitle(lang: AppLanguage) = loc(
        lang, "Firebase Cloud", "Firebase Cloud", "Firebase Cloud"
    )

    fun featureCloudDesc(lang: AppLanguage) = loc(
        lang,
        "Reliable backup and cross-device access",
        "Bütün cihazlardan etibarlı giriş",
        "Надёжное хранение и доступ со всех устройств"
    )

    fun signingInProgress(lang: AppLanguage) = loc(
        lang, "Signing in...", "Daxil olunur...", "Вход в аккаунт..."
    )

    fun signInWithGoogle(lang: AppLanguage) = loc(
        lang, "Sign in with Google", "Google ilə daxil ol", "Войти через Google"
    )

    fun continueWithoutAccount(lang: AppLanguage) = loc(
        lang, "Continue without account", "Hesabsız davam et", "Продолжить без аккаунта"
    )

    fun signInGuestHint(lang: AppLanguage) = loc(
        lang,
        en = "You can use the schedule right now, and link a Google account anytime in Settings.",
        az = "Cədvəldən dərhal istifadə edə və istənilən vaxt Ayarlarda Google hesabı bağlaya bilərsiniz.",
        ru = "Вы сможете пользоваться расписанием прямо сейчас, а привязать Google Аккаунт можно в любой момент в Настройках."
    )

    fun tabRegister(lang: AppLanguage) = loc(
        lang, "Register", "Qeydiyyat", "Регистрация"
    )

    fun tabLoginByCardId(lang: AppLanguage) = loc(
        lang, "Sign in by Card ID", "Kart ID ilə giriş", "Вход по ID карты"
    )

    fun accountSignInTitle(lang: AppLanguage) = loc(
        lang, "Account Sign In", "Hesaba giriş", "Вход в аккаунт"
    )

    fun accountSignInSub(lang: AppLanguage) = loc(
        lang,
        "Enter your 8-character student card ID and password",
        "Tələbə kartındakı 8 simvollu ID və şifrəni daxil edin",
        "Введите 8-значный ID с вашей ученической карты и пароль"
    )

    fun cardIdFieldLabel(lang: AppLanguage) = loc(
        lang, "Card ID (8 chars)", "Kart ID (8 simvol)", "ID карты (8 символов)"
    )

    fun cardIdPlaceholder(lang: AppLanguage) = loc(
        lang, "e.g. A7K2M9P4", "Məsələn: A7K2M9P4", "Например: A7K2M9P4"
    )

    fun clipboardEmpty(lang: AppLanguage) = loc(
        lang, "Clipboard is empty", "Bufer boşdur", "Буфер обмена пуст"
    )

    fun pasteIdCd(lang: AppLanguage) = loc(
        lang, "Paste ID", "ID yapışdır", "Вставить ID"
    )

    fun cardIdSupporting(len: Int, lang: AppLanguage) = loc(
        lang,
        en = "$len/8 chars • letters and digits",
        az = "$len/8 simvol • hərf və rəqəmlər",
        ru = "$len/8 символов • буквы и цифры"
    )

    fun accountPasswordLabel(lang: AppLanguage) = loc(
        lang, "Account password", "Hesab şifrəsi", "Пароль аккаунта"
    )

    fun enterPasswordPlaceholder(lang: AppLanguage) = loc(
        lang, "Enter password", "Şifrəni daxil edin", "Введите пароль"
    )

    fun hidePasswordCd(lang: AppLanguage) = loc(
        lang, "Hide password", "Şifrəni gizlət", "Скрыть пароль"
    )

    fun showPasswordCd(lang: AppLanguage) = loc(
        lang, "Show password", "Şifrəni göstər", "Показать пароль"
    )

    fun loggingIn(lang: AppLanguage) = loc(
        lang, "Signing in...", "Daxil olunur...", "Вход..."
    )

    fun signInWithCardIdBtn(lang: AppLanguage) = loc(
        lang, "Sign in with Card ID", "Kart ID ilə daxil ol", "Войти по ID карты"
    )

    fun noCardIdCreateAccount(lang: AppLanguage) = loc(
        lang,
        en = "No Card ID? Create a new account",
        az = "ID kartınız yoxdur? Yeni hesab yaradın",
        ru = "Нет ID-карты? Создать новый аккаунт"
    )

    fun cloudServerSecureHeader(lang: AppLanguage) = loc(
        lang,
        en = "Tablics Cloud Server • Secure Sign In",
        az = "Tablics Bulud Serveri • Təhlükəsiz giriş",
        ru = "Tablics Cloud Server • Безопасный вход"
    )

    fun yourCardAndPwdTitle(lang: AppLanguage) = loc(
        lang,
        en = "Your ID Card & Password",
        az = "ID kartınız və şifrəniz",
        ru = "Твоя ID-карта и пароль"
    )

    fun save8CharCardIdSub(lang: AppLanguage) = loc(
        lang,
        en = "Save your 8-character Card ID — you will need it to sign in from any device.",
        az = "8 simvollu ID-ni saxlayın — istənilən cihazdan giriş üçün lazım olacaq.",
        ru = "Сохрани 8-значный ID карты — он понадобится для входа в аккаунт с любого устройства."
    )

    fun idForLoginLabel(lang: AppLanguage) = loc(
        lang, "Sign-in ID:", "Giriş ID:", "ID для входа:"
    )

    fun idCopiedToast(id: String, lang: AppLanguage) = loc(
        lang, "ID $id copied", "ID $id kopyalandı", "ID $id скопирован"
    )

    fun copyIdCd(lang: AppLanguage) = loc(
        lang, "Copy ID", "ID-ni kopyala", "Копировать ID"
    )

    fun copyShort(lang: AppLanguage) = loc(
        lang, "Copy", "Kopyala", "Копия"
    )

    fun regenerateIdCd(lang: AppLanguage) = loc(
        lang, "Generate another ID", "Başqa ID yarat", "Сгенерировать другой ID"
    )

    fun createPasswordMin6(lang: AppLanguage) = loc(
        lang,
        "Create password (6+ chars)",
        "Şifrə yaradın (min. 6 simvol)",
        "Придумайте пароль (от 6 символов)"
    )

    fun passwordStrengthPrefix(label: String, lang: AppLanguage) = loc(
        lang,
        "Password strength: $label",
        "Şifrə etibarlılığı: $label",
        "Надёжность пароля: $label"
    )

    fun repeatPassword(lang: AppLanguage) = loc(
        lang, "Repeat password", "Şifrəni təkrarlayın", "Повторите пароль"
    )

    fun cloudAccountNotice(lang: AppLanguage) = loc(
        lang,
        en = "Your account and ID card will be saved on the Tablics Cloud server",
        az = "Hesab və ID kart Tablics Cloud serverində saxlanılacaq",
        ru = "Аккаунт и ID-карта будут сохранены на сервере Tablics Cloud"
    )

    fun errPasswordMin6(lang: AppLanguage) = loc(
        lang,
        "Password must be at least 6 characters",
        "Şifrə ən azı 6 simvol olmalıdır",
        "Пароль должен содержать минимум 6 символов"
    )

    fun errPasswordsMismatch(lang: AppLanguage) = loc(
        lang, "Passwords do not match", "Şifrələr uyğun gəlmir", "Пароли не совпадают"
    )

    fun savingToServer(lang: AppLanguage) = loc(
        lang, "Saving to server...", "Serverə yazılır...", "Сохранение на сервере..."
    )

    fun createAccountAndSave(lang: AppLanguage) = loc(
        lang, "Create Account & Save", "Hesab yarat və saxla", "Создать аккаунт и сохранить"
    )

    fun pwdChangeTitle(lang: AppLanguage) = loc(
        lang, "Change card password", "Kart şifrəsini dəyiş", "Смена пароля карты"
    )

    fun pwdCreateForIdTitle(cardId: String, lang: AppLanguage) = loc(
        lang,
        "Set password for ID $cardId",
        "ID $cardId üçün şifrə təyin et",
        "Задать пароль для ID $cardId"
    )

    fun pwdChangeSub(cardId: String, lang: AppLanguage) = loc(
        lang,
        en = "Password protects Card ID $cardId sign-in on the server.",
        az = "Şifrə serverdə ID $cardId girişini qoruyur.",
        ru = "Пароль защищает вход по ID-карте $cardId на сервере."
    )

    fun pwdCreateSub(cardId: String, lang: AppLanguage) = loc(
        lang,
        en = "Create a password (6+ chars) to link card $cardId to the server.",
        az = "$cardId kartını serverə bağlamaq üçün şifrə (6+ simvol) yaradın.",
        ru = "Придумайте пароль (от 6 символов), чтобы привязать карту $cardId к серверу и входить в аккаунт."
    )

    fun currentPasswordLabel(lang: AppLanguage) = loc(
        lang, "Current password", "Cari şifrə", "Текущий пароль"
    )

    fun newPasswordMin6Label(lang: AppLanguage) = loc(
        lang, "New password (6+ chars)", "Yeni şifrə (6+ simvol)", "Новый пароль (от 6 символов)"
    )

    fun repeatNewPasswordLabel(lang: AppLanguage) = loc(
        lang, "Repeat new password", "Yeni şifrəni təkrarla", "Повторите новый пароль"
    )

    fun errEnterCurrentPwd(lang: AppLanguage) = loc(
        lang, "Enter current password", "Cari şifrəni daxil edin", "Введите текущий пароль"
    )

    fun errMin6Chars(lang: AppLanguage) = loc(
        lang, "At least 6 characters", "Minimum 6 simvol", "Минимум 6 символов"
    )

    fun pwdWeakMin6(lang: AppLanguage) = errMin6Chars(lang)

    fun pwdMedium(lang: AppLanguage) = loc(
        lang, "Medium", "Orta", "Средний"
    )

    fun pwdGood(lang: AppLanguage) = loc(
        lang, "Good", "Yaxşı", "Хороший"
    )

    fun pwdStrong(lang: AppLanguage) = loc(
        lang, "Strong", "Güclü", "Надёжный"
    )

    fun emailVerificationTitle(lang: AppLanguage) = loc(
        lang, "Email verification", "E-poçt təsdiqi", "Подтверждение почты"
    )

    fun emailVerificationSub(lang: AppLanguage) = loc(
        lang,
        en = "Confirm your email with a 6-digit code before creating your account.",
        az = "Hesab yaratmazdan əvvəl e-poçtunuzu 6 rəqəmli kodla təsdiqləyin.",
        ru = "Подтвердите почту 6-значным кодом перед созданием аккаунта."
    )

    fun emailVerificationLoginTitle(lang: AppLanguage) = loc(
        lang, "Confirm your sign-in", "Girişi təsdiqləyin", "Подтвердите вход"
    )

    fun emailVerificationLoginSub(lang: AppLanguage) = loc(
        lang,
        en = "We require a 6-digit code sent to your linked email on every sign-in.",
        az = "Hər girişdə bağlı e-poçtunuza göndərilən 6 rəqəmli kod tələb olunur.",
        ru = "При каждом входе требуется 6-значный код, отправленный на привязанную почту."
    )

    fun emailVerificationLegacyTitle(lang: AppLanguage) = loc(
        lang, "Link & verify your email", "E-poçtunuzu əlavə edin və təsdiqləyin", "Привяжите и подтвердите почту"
    )

    fun emailVerificationLegacySub(lang: AppLanguage) = loc(
        lang,
        en = "This account does not have a verified email yet. Verify now for stronger protection or continue later.",
        az = "Bu hesabda hələ təsdiqlənmiş e-poçt yoxdur. Daha güclü qoruma üçün indi təsdiqləyin və ya sonra davam edin.",
        ru = "У этого аккаунта ещё нет подтверждённой почты. Подтвердите её сейчас для защиты входа или продолжите позже."
    )

    fun emailFieldLabel(lang: AppLanguage) = loc(
        lang, "Email", "E-poçt", "Электронная почта"
    )

    fun emailFieldPlaceholder(lang: AppLanguage) = loc(
        lang, "name@example.com", "name@example.com", "name@example.com"
    )

    fun sendCodeBtn(lang: AppLanguage) = loc(
        lang, "Send code", "Kod göndər", "Отправить код"
    )

    fun resendCodeBtn(lang: AppLanguage) = loc(
        lang, "Resend code", "Yenidən göndər", "Отправить снова"
    )

    fun resendCodeTimer(seconds: Int, lang: AppLanguage) = loc(
        lang,
        en = "Resend in ${seconds}s",
        az = "${seconds} san sonra",
        ru = "Повторить через $seconds с"
    )

    fun sendingCode(lang: AppLanguage) = loc(
        lang, "Sending...", "Göndərilir...", "Отправка..."
    )

    fun codeSentInfo(email: String, lang: AppLanguage) = loc(
        lang,
        en = "Code sent to $email (valid for 10 min)",
        az = "Kod $email ünvanına göndərildi (10 dəq etibarlıdır)",
        ru = "Код отправлен на $email (действует 10 мин)"
    )

    fun codeFieldLabel(lang: AppLanguage) = loc(
        lang, "6-digit code", "6 rəqəmli kod", "6-значный код"
    )

    fun codeFieldPlaceholder(lang: AppLanguage) = loc(
        lang, "123456", "123456", "123456"
    )

    fun codeSupporting(len: Int, lang: AppLanguage) = loc(
        lang, "$len/6 digits", "$len/6 rəqəm", "$len/6 цифр"
    )

    fun verifyCodeBtn(lang: AppLanguage) = loc(
        lang, "Verify", "Təsdiqlə", "Подтвердить"
    )

    fun verifyingCode(lang: AppLanguage) = loc(
        lang, "Verifying...", "Yoxlanılır...", "Проверка..."
    )

    fun emailVerifiedBadge(email: String, lang: AppLanguage) = loc(
        lang,
        en = "Email verified: $email",
        az = "E-poçt təsdiqləndi: $email",
        ru = "Почта подтверждена: $email"
    )

    fun registrationVerifyEmailHint(lang: AppLanguage) = loc(
        lang,
        en = "Verify your email to unlock account creation.",
        az = "Hesab yaratmaq üçün əvvəlcə e-poçtunuzu təsdiqləyin.",
        ru = "Подтвердите почту, чтобы создать аккаунт."
    )

    fun continueLaterBtn(lang: AppLanguage) = loc(
        lang, "Continue later", "Sonra davam et", "Продолжить позже"
    )

    fun changeAccountBtn(lang: AppLanguage) = loc(
        lang, "Back to sign-in", "Girişə qayıt", "Назад ко входу"
    )

    fun errInvalidEmail(lang: AppLanguage) = loc(
        lang,
        en = "Please enter a valid email address",
        az = "Düzgün e-poçt ünvanı daxil edin",
        ru = "Введите корректный адрес электронной почты"
    )

    fun errInvalidCode(lang: AppLanguage) = loc(
        lang,
        en = "Invalid 6-digit code. Please check and try again.",
        az = "Kod yanlışdır. 6 rəqəmli kodu yoxlayıb yenidən cəhd edin.",
        ru = "Неверный код. Проверьте 6 цифр и попробуйте снова."
    )

    fun errCodeExpired(lang: AppLanguage) = loc(
        lang,
        en = "This code has expired (10 min limit). Request a new one.",
        az = "Kodun müddəti bitib (10 dəq). Yeni kod istəyin.",
        ru = "Срок действия кода истёк (10 мин). Запросите новый код."
    )

    fun errRateLimited(lang: AppLanguage) = loc(
        lang,
        en = "Too many attempts or requests. Please wait a bit and try again.",
        az = "Çox sayda cəhd və ya sorğu. Biraz gözləyib yenidən cəhd edin.",
        ru = "Превышен лимит попыток или запросов. Подождите немного и попробуйте снова."
    )

    fun errEmailSendFailed(lang: AppLanguage) = loc(
        lang,
        en = "Could not send verification email. Please try again later.",
        az = "Təsdiq məktubu göndərilə bilmədi. Daha sonra yenidən cəhd edin.",
        ru = "Не удалось отправить письмо с кодом. Попробуйте позже."
    )

    fun errEmailNetwork(lang: AppLanguage) = loc(
        lang,
        en = "Network error while contacting server. Check your connection.",
        az = "Serverlə əlaqə zamanı şəbəkə xətası. Bağlantını yoxlayın.",
        ru = "Ошибка сети при обращении к серверу. Проверьте интернет."
    )

    fun errVerifyEmailFirst(lang: AppLanguage) = loc(
        lang,
        en = "Verify your email address before continuing.",
        az = "Davam etməzdən əvvəl e-poçtunuzu təsdiqləyin.",
        ru = "Сначала подтвердите электронную почту."
    )

    fun errEmailUnknown(detail: String, lang: AppLanguage) = loc(
        lang,
        en = "Verification failed: $detail",
        az = "Təsdiqləmə alınmadı: $detail",
        ru = "Ошибка подтверждения: $detail"
    )
}
