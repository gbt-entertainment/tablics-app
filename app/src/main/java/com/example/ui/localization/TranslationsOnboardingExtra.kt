package com.example.ui.localization

object AppL10nOnboarding {

    fun alreadyHasCardIdLogin(lang: AppLanguage) = loc(
        lang,
        en = "Already have a Card ID? Sign in",
        az = "Artıq ID kartınız var? Hesaba daxil olun",
        ru = "Уже есть ID-карта? Войти в аккаунт"
    )

    fun teacherNameSub(lang: AppLanguage) = loc(
        lang,
        en = "Enter your full name so your schedule and lesson cards look neat",
        az = "Cədvəl və dərs kartlarınızın səliqəli görünməsi üçün adınızı qeyd edin",
        ru = "Укажите имя и отчество, чтобы ваше расписание и карточки уроков выглядели идеально"
    )

    fun studentNameSub(lang: AppLanguage) = loc(
        lang,
        en = "We will greet you by name every morning and evening!",
        az = "Hər səhər və axşam səni adınla salamlayacağıq!",
        ru = "Мы будем здороваться с тобой по имени каждое утро и вечер!"
    )

    fun teacherNamePlaceholder(lang: AppLanguage) = loc(
        lang, "e.g. Elena", "Məsələn: Leyla", "Например: Елена"
    )

    fun studentNamePlaceholder(lang: AppLanguage) = loc(
        lang, "e.g. Alex or Maya", "Məsələn: Elvin və ya Leyla", "Например: Александр или Лейла"
    )

    fun surnameForCardLabel(lang: AppLanguage) = loc(
        lang, "Last name (for ID Card)", "Soyad (ID kart üçün)", "Фамилия (для ID-карты)"
    )

    fun teacherSurnamePlaceholder(lang: AppLanguage) = loc(
        lang, "e.g. Smith", "Məsələn: Məmmədova", "Например: Смирнова"
    )

    fun studentSurnamePlaceholder(lang: AppLanguage) = loc(
        lang, "e.g. Miller or Ali", "Məsələn: Əliyev", "Например: Иванов или Алиева"
    )

    fun whereDoYouLiveTitle(lang: AppLanguage) = loc(
        lang, "Where do you live?", "Harada yaşayırsan?", "Где ты живёшь?"
    )

    fun whereDoYouLiveSub(lang: AppLanguage) = loc(
        lang,
        en = "Choose a country so Streak mode respects your weekend days and doesn't reset.",
        az = "Zərbə rejiminin həftə sonlarını düzgün hesablaması üçün ölkəni seç.",
        ru = "Выбери страну, чтобы ударный режим знал твои выходные дни и не сбрасывал серию."
    )

    fun saturdaySchoolYesDesc(lang: AppLanguage) = loc(
        lang,
        en = "📅 Saturday has classes, Sunday is off",
        az = "📅 Şənbə dərs günüdür, Bazar istirahət",
        ru = "📅 В субботу есть занятия, в воскресенье — выходной"
    )

    fun saturdaySchoolNoDesc(lang: AppLanguage) = loc(
        lang,
        en = "📅 Saturday and Sunday are off (won't break streak)",
        az = "📅 Şənbə və Bazar istirahətdir (seriya pozulmur)",
        ru = "📅 Суббота и воскресенье — выходные (в стрик не считываются)"
    )

    fun getCardIdAndPwdBtn(lang: AppLanguage) = loc(
        lang, "Get ID Card & Password", "ID kart və şifrə al", "Получить ID-карту и пароль"
    )

    fun whatGradeTitle(lang: AppLanguage) = loc(
        lang, "What grade are you in?", "Neçənci sinifdə oxuyursan?", "В каком ты классе?"
    )

    fun whatGradeSub(lang: AppLanguage) = loc(
        lang,
        en = "Select your grade from 1 to 12 to tailor default subjects",
        az = "Uyğun fənləri tənzimləmək üçün 1-dən 12-dək sinfini seç",
        ru = "Выбери свой класс от 1 до 12, чтобы настроить подходящие предметы"
    )

    fun gradeUnit(lang: AppLanguage) = loc(
        lang, "grade", "sinif", "класс"
    )

    fun weatherHomeTitle(lang: AppLanguage) = loc(
        lang, "Weather on Home Screen", "Ana ekranda hava", "Погода на главном экране"
    )

    fun weatherHomeSub(lang: AppLanguage) = loc(
        lang,
        en = "Allow approximate location to show live weather under the aurora. Or pick a city manually.",
        az = "Qütb işığı altında havanı göstərmək üçün məkana icazə ver və ya şəhəri əl ilə seç.",
        ru = "Разреши доступ к приблизительной геолокации, чтобы показывать актуальную погоду под северным сиянием. Если откажешься, город можно выбрать вручную."
    )

    fun allowLocationBtn(lang: AppLanguage) = loc(
        lang, "Allow location", "Məkana icazə ver", "Разрешить геолокацию"
    )

    fun chooseCityManuallyBtn(lang: AppLanguage) = loc(
        lang, "Choose city manually", "Şəhəri əl ilə seç", "Выбрать город вручную"
    )

    fun wantTemplatesTitle(lang: AppLanguage) = loc(
        lang, "Add lesson templates?", "Dərs şablonları əlavə edək?", "Хочешь добавить шаблоны уроков?"
    )

    fun wantTemplatesSub(lang: AppLanguage) = loc(
        lang,
        en = "Templates let you insert subjects with teacher, icon and color in 1 tap!",
        az = "Şablonlar müəllim, ikon və rəngli fənləri 1 toxunuşla əlavə etməyə imkan verir!",
        ru = "Шаблоны позволяют в 1 клик вставлять предметы с учителем, иконкой и цветом в расписание на любой день!"
    )

    fun letsGoBtn(lang: AppLanguage) = loc(
        lang, "Let's go", "Başlayaq", "Давай"
    )

    fun laterGoToCardIdBtn(lang: AppLanguage) = loc(
        lang, "Later, go to ID Card", "Sonra, ID karta keç", "Позже, перейти к ID-карте"
    )

    fun lessonTemplatesTitle(lang: AppLanguage) = loc(
        lang, "Lesson Templates", "Dərs şablonları", "Шаблоны уроков"
    )

    fun lessonTemplatesSub(grade: Int, lang: AppLanguage) = loc(
        lang,
        en = "We added core subjects for grade $grade. You can also create custom templates:",
        az = "$grade-ci sinif üçün əsas fənlər əlavə edildi. Öz şablonlarını da yarada bilərsən:",
        ru = "Мы добавили базовые предметы для $grade класса. Ты можешь создать свои шаблоны с учителем, иконкой и цветом:"
    )

    fun addOwnTemplateTitle(lang: AppLanguage) = loc(
        lang, "Add your template:", "Öz şablonunu əlavə et:", "Добавить свой шаблон:"
    )

    fun subjectExampleLabel(lang: AppLanguage) = loc(
        lang, "Subject (e.g. Robotics)", "Fənn (məs: Robototexnika)", "Предмет (например: Робототехника)"
    )

    fun lessonTypeLabel(lang: AppLanguage) = loc(
        lang, "Lesson / Type", "Dərs / Növ", "Урок / Тип"
    )

    fun chooseIconLabel(lang: AppLanguage) = loc(
        lang, "Choose icon:", "İkon seç:", "Выбери иконку:"
    )

    fun chooseColorLabel(lang: AppLanguage) = loc(
        lang, "Choose color:", "Rəng seç:", "Выбери цвет:"
    )

    fun addTemplateBtn(lang: AppLanguage) = loc(
        lang, "Add template", "Şablon əlavə et", "Добавить шаблон"
    )

    fun yourAddedTemplates(lang: AppLanguage) = loc(
        lang, "Your added templates:", "Əlavə etdiyin şablonlar:", "Добавленные тобой шаблоны:"
    )

    fun nextCardAndPwdBtn(lang: AppLanguage) = loc(
        lang, "Next: ID Card & Password", "Növbəti: ID kart və şifrə", "Далее: ID-карта и пароль"
    )

    fun subj(key: String, lang: AppLanguage): String = when (key) {
        "math" -> loc(lang, "Mathematics", "Riyaziyyat", "Математика")
        "algebra" -> loc(lang, "Algebra", "Cəbr", "Алгебра")
        "geometry" -> loc(lang, "Geometry", "Həndəsə", "Геометрия")
        "calculus" -> loc(lang, "Algebra & Calculus", "Cəbr və Analiz", "Алгебра и начала анализа")
        "native_lang" -> loc(lang, "Language Arts", "Ana dili", "Русский язык")
        "literature" -> loc(lang, "Literature", "Ədəbiyyat", "Литература")
        "reading" -> loc(lang, "Reading", "Oxu", "Литературное чтение")
        "world" -> loc(lang, "Science & Nature", "Həyat bilgisi", "Окружающий мир")
        "english" -> loc(lang, "English", "İngilis dili", "Английский язык")
        "foreign" -> loc(lang, "Foreign Language", "Xarici dil", "Иностранный язык")
        "physics" -> loc(lang, "Physics", "Fizika", "Физика")
        "chemistry" -> loc(lang, "Chemistry", "Kimya", "Химия")
        "biology" -> loc(lang, "Biology", "Biologiya", "Биология")
        "history" -> loc(lang, "History", "Tarix", "История")
        "social" -> loc(lang, "Social Studies", "Cəmiyyət bilgisi", "Обществознание")
        "geography" -> loc(lang, "Geography", "Coğrafiya", "География")
        "cs" -> loc(lang, "Computer Science", "İnformatika", "Информатика")
        "pe" -> loc(lang, "Physical Education", "Fiziki tərbiyə", "Физкультура")
        "music" -> loc(lang, "Music", "Musiqi", "Музыка")
        "art" -> loc(lang, "Art", "Təsviri incəsənət", "ИЗО")
        "tech" -> loc(lang, "Technology", "Texnologiya", "Технология")
        "safety" -> loc(lang, "Safety Studies", "Həyat təhlükəsizliyi", "ОБЖ / ОБЗР")
        "primary" -> loc(lang, "Primary School", "İbtidai sinif", "Начальные классы")
        else -> loc(lang, "Robotics", "Robototexnika", "Робототехника")
    }

    fun teacherSubjects(lang: AppLanguage): List<String> = listOf(
        "math", "algebra", "geometry", "native_lang", "literature", "english", "foreign",
        "physics", "chemistry", "biology", "history", "social", "geography", "cs",
        "pe", "music", "art", "tech", "safety", "primary", "robotics"
    ).map { subj(it, lang) }
}
