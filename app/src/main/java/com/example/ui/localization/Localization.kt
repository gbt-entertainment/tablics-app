package com.example.ui.localization

import android.content.Context
import java.util.Locale

enum class AppLanguage(val code: String, val displayName: String, val flag: String) {
    EN("en", "English", "🇬🇧"),
    AZ("az", "Azərbaycan", "🇦🇿"),
    RU("ru", "Русский", "🇷🇺");

    companion object {
        fun fromCode(code: String): AppLanguage {
            val normalized = code.lowercase().trim()
            return entries.find { it.code.equals(normalized, ignoreCase = true) }
                ?: when {
                    normalized.startsWith("ru") -> RU
                    normalized.startsWith("az") -> AZ
                    normalized.startsWith("en") -> EN
                    else -> {
                        val sys = Locale.getDefault().language.lowercase()
                        entries.find { it.code.equals(sys, ignoreCase = true) } ?: RU
                    }
                }
        }
    }
}

object Strings {

    fun currentLanguage(context: Context): AppLanguage {
        val prefs = context.getSharedPreferences("tablics_prefs", Context.MODE_PRIVATE)
        val saved = prefs.getString("app_language", null)
        return if (!saved.isNullOrBlank()) {
            AppLanguage.fromCode(saved)
        } else {
            AppLanguage.fromCode(Locale.getDefault().language)
        }
    }

    fun localeFor(lang: AppLanguage): Locale = when (lang) {
        AppLanguage.EN -> Locale.ENGLISH
        AppLanguage.AZ -> Locale("az")
        AppLanguage.RU -> Locale("ru")
    }

    fun speechLocaleTag(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "en-US"
        AppLanguage.AZ -> "az-AZ"
        AppLanguage.RU -> "ru-RU"
    }

    fun getGreeting(lang: AppLanguage, hour: Int): String = when (hour) {
        in 5..11 -> loc(lang, en = "Good morning", az = "Sabahınız xeyir", ru = "Доброе утро")
        in 12..17 -> loc(lang, en = "Good afternoon", az = "Hər vaxtınız xeyir", ru = "Добрый день")
        in 18..22 -> loc(lang, en = "Good evening", az = "Axşamınız xeyir", ru = "Добрый вечер")
        else -> loc(lang, en = "Good night", az = "Gecəniz xeyrə", ru = "Доброй ночи")
    }

    fun tabToday(lang: AppLanguage) = loc(lang, en = "Today", az = "Bu gün", ru = "Сегодня")

    fun tabSchedule(lang: AppLanguage) = loc(lang, en = "Schedule", az = "Cədvəl", ru = "Расписание")

    fun tabWeek(lang: AppLanguage) = loc(lang, en = "Week", az = "Həftə", ru = "Неделя")

    fun tabHomework(lang: AppLanguage) = loc(lang, en = "Homework", az = "Ev tapşırığı", ru = "Д/З")

    fun tabSettings(lang: AppLanguage) = loc(lang, en = "Settings", az = "Tənzimləmələr", ru = "Настройки")

    fun tabAi(lang: AppLanguage) = "Hex"

    fun tabChat(lang: AppLanguage) = loc(lang, en = "Chat", az = "Söhbət", ru = "Чат")

    fun dayName(day: Int, lang: AppLanguage): String = when (day) {
        1 -> loc(lang, en = "Monday", az = "Bazar ertəsi", ru = "Понедельник")
        2 -> loc(lang, en = "Tuesday", az = "Çərşənbə axşamı", ru = "Вторник")
        3 -> loc(lang, en = "Wednesday", az = "Çərşənbə", ru = "Среда")
        4 -> loc(lang, en = "Thursday", az = "Cümə axşamı", ru = "Четверг")
        5 -> loc(lang, en = "Friday", az = "Cümə", ru = "Пятница")
        6 -> loc(lang, en = "Saturday", az = "Şənbə", ru = "Суббота")
        7 -> loc(lang, en = "Sunday", az = "Bazar", ru = "Воскресенье")
        else -> ""
    }

    fun dayShortName(day: Int, lang: AppLanguage): String = when (day) {
        1 -> loc(lang, en = "Mon", az = "B.e", ru = "Пн")
        2 -> loc(lang, en = "Tue", az = "Ç.a", ru = "Вт")
        3 -> loc(lang, en = "Wed", az = "Çər", ru = "Ср")
        4 -> loc(lang, en = "Thu", az = "C.a", ru = "Чт")
        5 -> loc(lang, en = "Fri", az = "Cüm", ru = "Пт")
        6 -> loc(lang, en = "Sat", az = "Şən", ru = "Сб")
        7 -> loc(lang, en = "Sun", az = "Baz", ru = "Вс")
        else -> ""
    }

    fun todaySchedule(lang: AppLanguage) = loc(
        lang,
        en = "Today's Schedule", az = "Bugünkü cədvəl", ru = "Расписание на сегодня"
    )

    fun inProgress(lang: AppLanguage) = loc(
        lang,
        en = "NOW IN PROGRESS", az = "HAL-HAZIRDA GEDİR", ru = "ИДЕТ СЕЙЧАС"
    )

    fun timeLeft(mins: Int, lang: AppLanguage) = loc(
        lang,
        en = "$mins min left", az = "Qaldı $mins dəq", ru = "Осталось $mins мин"
    )

    fun nextIn(mins: Int, lang: AppLanguage) = loc(
        lang,
        en = "NEXT CLASS IN $mins MIN", az = "NÖVBƏTİ DƏRSƏ $mins DƏQ QALIB", ru = "СЛЕДУЮЩИЙ УРОК ЧЕРЕЗ $mins МИН"
    )

    fun allCompleted(lang: AppLanguage) = loc(
        lang,
        en = "All classes finished for today!", az = "Bugünkü bütün dərslər bitdi!", ru = "Все занятия на сегодня завершены!"
    )

    fun allCompletedSub(lang: AppLanguage) = loc(
        lang,
        en = "Great job! Time to relax or do homework.",
        az = "Əla iş! Dincəlmək və ya ev tapşırıqlarını etmək vaxtıdır.",
        ru = "Отличная работа! Время отдохнуть или сделать уроки."
    )

    fun noClassesToday(lang: AppLanguage) = loc(
        lang,
        en = "No classes scheduled today", az = "Bu gün üçün dərs yoxdur", ru = "На сегодня занятий нет"
    )

    fun noClassesForDay(lang: AppLanguage) = loc(
        lang,
        en = "No classes scheduled for this day", az = "Bu gün üçün dərs yoxdur", ru = "На этот день занятий нет"
    )

    fun noClassesTodaySub(lang: AppLanguage) = loc(
        lang,
        en = "You have no classes today. Add a new lesson anytime.",
        az = "Bu gün heç bir dərsiniz yoxdur. İstədiyiniz vaxt yeni dərs əlavə edə bilərsiniz.",
        ru = "Занятия не запланированы. Вы можете добавить урок в любое время."
    )

    fun dayProgress(lang: AppLanguage) = loc(
        lang,
        en = "Day progress", az = "Günün gedişatı", ru = "Прогресс дня"
    )

    fun completedOf(done: Int, total: Int, lang: AppLanguage) = loc(
        lang,
        en = "$done of $total completed", az = "$total dərsdən $done tamamlandı", ru = "$done из $total выполнено"
    )

    fun addLesson(lang: AppLanguage) = loc(
        lang,
        en = "Add lesson", az = "Dərs əlavə et", ru = "Добавить занятие"
    )

    fun editLesson(lang: AppLanguage) = loc(
        lang,
        en = "Edit lesson", az = "Dərsi redaktə et", ru = "Редактировать занятие"
    )

    fun homework(lang: AppLanguage) = loc(
        lang,
        en = "Homework", az = "Ev tapşırığı", ru = "Домашнее задание"
    )

    fun homeworkPlaceholder(lang: AppLanguage) = loc(
        lang,
        en = "Enter homework assignment (e.g. Exercises 1-5, Page 42)",
        az = "Ev tapşırığını daxil edin (məs: Çalışma 1-5, Səh 42)",
        ru = "Введите домашнее задание (например: № 124-128, стр. 45)"
    )

    fun homeworkDone(lang: AppLanguage) = loc(
        lang,
        en = "Homework done", az = "Ev tapşırığı hazırdır", ru = "Д/З выполнено"
    )

    fun notes(lang: AppLanguage) = loc(
        lang,
        en = "Notes", az = "Qeydlər", ru = "Заметки"
    )

    fun notesPlaceholder(lang: AppLanguage) = loc(
        lang,
        en = "Extra notes, classroom equipment, reminders",
        az = "Əlavə qeydlər, ləvazimatlar, xatırlatmalar",
        ru = "Дополнительные заметки, тетради, ссылки"
    )

    fun subjectName(lang: AppLanguage) = loc(
        lang,
        en = "Subject name *", az = "Fənnin adı *", ru = "Название предмета *"
    )

    fun teacher(lang: AppLanguage) = loc(
        lang,
        en = "Teacher / Professor", az = "Müəllim", ru = "Учитель / Преподаватель"
    )

    fun classroom(lang: AppLanguage) = loc(
        lang,
        en = "Classroom / Room", az = "Kabinet / Otaq", ru = "Кабинет / Ауд."
    )

    fun startTime(lang: AppLanguage) = loc(lang, en = "Start", az = "Başlama", ru = "Начало")

    fun endTime(lang: AppLanguage) = loc(lang, en = "End", az = "Bitmə", ru = "Конец")

    fun duration(lang: AppLanguage) = loc(lang, en = "Duration:", az = "Müddət:", ru = "Длительность:")

    fun save(lang: AppLanguage) = loc(lang, en = "Save", az = "Yadda saxla", ru = "Сохранить")

    fun cancel(lang: AppLanguage) = loc(lang, en = "Cancel", az = "Ləğv et", ru = "Отмена")

    fun delete(lang: AppLanguage) = loc(lang, en = "Delete", az = "Sil", ru = "Удалить")

    fun language(lang: AppLanguage) = loc(lang, en = "Language", az = "Dil", ru = "Язык")

    fun selectLanguage(lang: AppLanguage) = loc(lang, en = "Select language:", az = "Dili seçin:", ru = "Выберите язык:")

    fun csvTitle(lang: AppLanguage) = loc(
        lang,
        en = "CSV Backup & Migration", az = "CSV Yedəkləmə və Miqrasiya", ru = "CSV Экспорт и Импорт"
    )

    fun exportCsv(lang: AppLanguage) = loc(
        lang,
        en = "Export to CSV", az = "CSV kimi ixrac et", ru = "Экспортировать в CSV"
    )

    fun importCsv(lang: AppLanguage) = loc(
        lang,
        en = "Import from CSV", az = "CSV-dən idxal et", ru = "Импортировать из CSV"
    )

    fun csvDescription(lang: AppLanguage) = loc(
        lang,
        en = "Export your schedule to an Excel-friendly CSV file or restore data easily.",
        az = "Cədvəli Excel və ya Google Sheets-ə uyğun CSV faylına köçürün və ya geri bərpa edin.",
        ru = "Сохраните расписание в универсальный CSV-файл для Excel/Таблиц или восстановите из него."
    )

    fun searchPlaceholder(lang: AppLanguage) = loc(
        lang,
        en = "Search...", az = "Fənn, müəllim və ya tapşırıq axtar...", ru = "Поиск предмета, учителя или Д/З..."
    )

    fun theme(lang: AppLanguage) = loc(lang, en = "Appearance", az = "Görünüş", ru = "Оформление")

    fun notifications(lang: AppLanguage) = loc(lang, en = "Notifications", az = "Bildirişlər", ru = "Уведомления")

    fun cloudSync(lang: AppLanguage) = loc(
        lang,
        en = "Cloud Sync", az = "Bulud sinxronizasiyası", ru = "Облачная синхронизация"
    )

    fun syncCode(lang: AppLanguage) = loc(
        lang,
        en = "Sync code", az = "Sinxronizasiya kodu", ru = "Код синхронизации"
    )

    fun uploadCloud(lang: AppLanguage) = loc(
        lang,
        en = "Upload to cloud", az = "Buluda yüklə", ru = "Загрузить в облако"
    )

    fun downloadCloud(lang: AppLanguage) = loc(
        lang,
        en = "Download from cloud", az = "Buluddan endir", ru = "Скачать из облака"
    )

    fun clearAll(lang: AppLanguage) = loc(
        lang,
        en = "Clear all lessons", az = "Bütün dərsləri sil", ru = "Очистить всё расписание"
    )

    fun widgetInfo(lang: AppLanguage) = loc(
        lang,
        en = "Home Screen Widget", az = "Əsas ekran vidceti", ru = "Виджет для рабочего стола"
    )

    fun weekOverview(lang: AppLanguage) = loc(
        lang,
        en = "Full Week Overview", az = "Bütün həftəlik icmal", ru = "Обзор всей недели"
    )

    fun totalLessons(count: Int, lang: AppLanguage) = loc(
        lang,
        en = "$count classes on schedule", az = "Cədvəldə $count dərs var", ru = "Всего $count уроков в расписании"
    )

    fun color(lang: AppLanguage) = loc(lang, en = "Card color:", az = "Kartın rəngi:", ru = "Цвет карточки:")

    fun selectWhoYouAre(lang: AppLanguage) = loc(
        lang,
        en = "Choose who you are", az = "Kim olduğunuzu seçin", ru = "Выберите кто вы"
    )

    fun selectRoleSubtitle(lang: AppLanguage) = loc(
        lang,
        en = "So Tablics adapts to your needs", az = "Tablics-in sizə uyğunlaşması üçün", ru = "Чтобы Tablics подстроился под вас"
    )

    fun student(lang: AppLanguage) = loc(lang, en = "Student", az = "Şagird", ru = "Ученик")

    fun roleTeacher(lang: AppLanguage) = loc(lang, en = "Teacher", az = "Müəllim", ru = "Учитель")

    fun next(lang: AppLanguage) = loc(lang, en = "Next", az = "Növbəti", ru = "Далее")

    fun back(lang: AppLanguage) = loc(lang, en = "Back", az = "Geri", ru = "Назад")

    fun whatIsYourName(lang: AppLanguage) = loc(
        lang,
        en = "What is your name?", az = "Adınız nədir?", ru = "Как вас зовут?"
    )

    fun nameRequiredError(lang: AppLanguage) = loc(
        lang,
        en = "Please enter your name", az = "Zəhmət olmasa adınızı daxil edin", ru = "Пожалуйста, введите ваше имя"
    )

    fun whatLessonsDoYouTeach(lang: AppLanguage) = loc(
        lang,
        en = "Which subjects do you teach?", az = "Hansı fənləri tədris edirsiniz?", ru = "Какие уроки вы преподаёте?"
    )

    fun selectOrAddSubject(lang: AppLanguage) = loc(
        lang,
        en = "Select subjects from the list or add your own",
        az = "Siyahıdan fənləri seçin və ya öz variantınızı əlavə edin",
        ru = "Выберите предметы из списка или добавьте свой"
    )

    fun addNewSubject(lang: AppLanguage) = loc(
        lang,
        en = "Add custom subject", az = "Öz fənninizi əlavə edin", ru = "Добавить свой предмет"
    )

    fun enterSubjectName(lang: AppLanguage) = loc(
        lang,
        en = "Subject name", az = "Fənnin adı", ru = "Название предмета"
    )

    fun finishRegistration(lang: AppLanguage) = loc(
        lang,
        en = "Complete Registration", az = "Qeydiyyatı tamamla", ru = "Завершить регистрацию"
    )

    fun enterSubjectPlaceholder(lang: AppLanguage) = loc(
        lang,
        en = "e.g. Astronomy", az = "Məsələn: Astronomiya", ru = "Например: Астрономия"
    )

    fun subjectTimeDistribution(lang: AppLanguage) = loc(
        lang,
        en = "Subject Time Distribution", az = "Fənlər üzrə vaxt bölgüsü", ru = "Распределение времени по предметам"
    )

    fun weeklyTotalTime(hours: Int, mins: Int, lang: AppLanguage) = loc(
        lang,
        en = "Total weekly: ${hours}h ${mins}m",
        az = "Həftəlik cəmi: ${hours} saat ${mins} dəq",
        ru = "Всего за неделю: ${hours} ч ${mins} мин"
    )

    fun noLessonsForChart(lang: AppLanguage) = loc(
        lang,
        en = "Add lessons to schedule to view time distribution",
        az = "Vaxt qrafikini görmək üçün cədvələ dərslər əlavə edin",
        ru = "Добавьте уроки в расписание, чтобы увидеть график времени"
    )

    fun lessonsCountShort(count: Int, lang: AppLanguage) = loc(
        lang,
        en = "$count cls", az = "$count dərs", ru = "$count ур."
    )

    fun qrCodeTitle(lang: AppLanguage) = loc(
        lang,
        en = "Schedule QR Code", az = "Dərs cədvəli QR-kodu", ru = "QR-код расписания"
    )

    fun qrCodeSubtitle(lang: AppLanguage) = loc(
        lang,
        en = "Share timetable with classmates or scan another's QR code",
        az = "Cədvəli yoldaşlarınızla paylaşın və ya başqa QR-kodu skan edin",
        ru = "Поделитесь расписанием с одноклассниками или отсканируйте чужой QR-код"
    )

    fun showMyQr(lang: AppLanguage) = loc(
        lang,
        en = "Show My QR Code", az = "Mənim QR kodum", ru = "Показать мой QR-код"
    )

    fun scanQr(lang: AppLanguage) = loc(
        lang,
        en = "Scan QR Code", az = "QR kodu skan et", ru = "Сканировать QR-код"
    )

    fun qrScanInstruction(lang: AppLanguage) = loc(
        lang,
        en = "Point camera at the schedule QR code",
        az = "Kameranı dərs cədvəli QR koduna yönəldin",
        ru = "Наведите камеру на экран с QR-кодом расписания"
    )

    fun qrShareDialogDesc(lang: AppLanguage) = loc(
        lang,
        en = "The other person opens Settings -> Scan QR Code and points their camera at this screen. The schedule transfers automatically!",
        az = "Başqa şəxs Tənzimləmələr -> QR kodu skan et bölməsini açıb kameranı bu ekrana yönəldir. Cədvəl dərhal köçürüləcək!",
        ru = "Другой человек открывает в своём приложении Настройки -> Сканировать QR-код и наводит камеру на этот экран. Расписание перенесётся автоматически!"
    )

    // === TABCOINS LOCALIZATION ===
    fun tabCoinsTitle(lang: AppLanguage) = "TabCoins"

    fun tabCoinsSubtitle(lang: AppLanguage) = loc(
        lang,
        en = "School currency & rewards",
        az = "Məktəb valyutası və mükafatlar",
        ru = "Школьная валюта и награды"
    )

    fun tabCoinsBalanceLabel(lang: AppLanguage) = loc(
        lang,
        en = "Current Balance",
        az = "Cari balans",
        ru = "Текущий баланс"
    )

    fun tabCoinsFreezesLabel(lang: AppLanguage) = loc(
        lang,
        en = "freezes",
        az = "dondurma",
        ru = "заморозок"
    )

    fun tabCoinsBuy2FreezesButton(lang: AppLanguage) = loc(
        lang,
        en = "Buy 2 Freezes (600 🪙)",
        az = "2 dondurma al (600 🪙)",
        ru = "Купить 2 заморозки (600 🪙)"
    )

    fun tabCoinsFreezeBoughtSuccess(lang: AppLanguage) = loc(
        lang,
        en = "Success! 2 streak freezes purchased ❄️❄️",
        az = "Uğurlu! 2 zərbə rejimi dondurması alındı ❄️❄️",
        ru = "Успешно! Куплено 2 заморозки стрика ❄️❄️"
    )

    fun tabCoinsNotEnoughCoins(lang: AppLanguage) = loc(
        lang,
        en = "Not enough TabCoins (600 required)",
        az = "Kifayət qədər TabCoins yoxdur (600 lazımdır)",
        ru = "Недостаточно TabCoins (нужно 600)"
    )

    fun tabCoinsNeedMoreCoins(lang: AppLanguage, needed: Int) = loc(
        lang,
        en = "Need $needed more 🪙 for 2 freezes",
        az = "2 dondurma üçün daha $needed 🪙 lazımdır",
        ru = "До 2 заморозок не хватает $needed 🪙"
    )

    fun tabCoinsHowToEarn(lang: AppLanguage) = loc(
        lang,
        en = "How to earn TabCoins",
        az = "TabCoins necə qazanılır",
        ru = "Как зарабатывать TabCoins"
    )

    fun tabCoinsRuleSchool(lang: AppLanguage) = loc(
        lang,
        en = "School Attendance: +100 🪙",
        az = "Dərslərə qatılmaq: +100 🪙",
        ru = "Посещение школы: +100 🪙"
    )

    fun tabCoinsRuleSchoolDesc(lang: AppLanguage) = loc(
        lang,
        en = "Awarded once per day when attending classes",
        az = "Gündə 1 dəfə dərslərdə iştirak edərkən verilir",
        ru = "Награда выдаётся 1 раз в день за уроки"
    )

    fun tabCoinsRuleHomework(lang: AppLanguage) = loc(
        lang,
        en = "Completed Homework: +50 🪙",
        az = "Ev tapşırığı: +50 🪙",
        ru = "Выполнение Д/З: +50 🪙"
    )

    fun tabCoinsRuleHomeworkDesc(lang: AppLanguage) = loc(
        lang,
        en = "For each completed homework task",
        az = "Hər tamamlanmış ev tapşırığı üçün",
        ru = "За каждое выполненное домашнее задание"
    )

    fun tabCoinsMonthlyHistory(lang: AppLanguage) = loc(
        lang,
        en = "Monthly History",
        az = "Aylıq tarixçə",
        ru = "История за месяц"
    )

    fun tabCoinsEarnedLabel(lang: AppLanguage) = loc(
        lang,
        en = "Earned",
        az = "Qazanıldı",
        ru = "Получено"
    )

    fun tabCoinsSpentLabel(lang: AppLanguage) = loc(
        lang,
        en = "Spent",
        az = "Xərcləndi",
        ru = "Потрачено"
    )

    fun tabCoinsNoTransactions(lang: AppLanguage) = loc(
        lang,
        en = "No transactions this month",
        az = "Bu ayda heç bir əməliyyat olmayıb",
        ru = "В этом месяце операций не было"
    )

    // === SCHOOL SHIFT LOCALIZATION ===
    fun firstShiftTitle(lang: AppLanguage) = loc(
        lang,
        en = "1st Shift",
        az = "1-ci növbə",
        ru = "1-я смена"
    )

    fun secondShiftTitle(lang: AppLanguage) = loc(
        lang,
        en = "2nd Shift",
        az = "2-ci növbə",
        ru = "2-я смена"
    )

    fun firstShiftDesc(lang: AppLanguage) = loc(
        lang,
        en = "Morning (08:30 – 14:00)",
        az = "Səhər (08:30 – 14:00)",
        ru = "Утренняя (08:30 – 14:00)"
    )

    fun secondShiftDesc(lang: AppLanguage) = loc(
        lang,
        en = "Afternoon (13:30 – 19:00)",
        az = "Gündüz (13:30 – 19:00)",
        ru = "Дневная (13:30 – 19:00)"
    )

    fun sundayResetNotice(lang: AppLanguage) = loc(
        lang,
        en = "Homework resets on Sunday at 23:59 (end of week)",
        az = "Bazar günü 23:59-da ev tapşırıqları sıfırlanır (həftənin sonunda)",
        ru = "Сброс Д/З в воскресенье 23:59 (в конце недели)"
    )

    // === BELL TIMING & OFFSET LOCALIZATION ===
    fun bellTimingTitle(lang: AppLanguage) = loc(
        lang,
        en = "School Bell Timing (Offset)",
        az = "Zəng vaxtının tənzimlənməsi",
        ru = "Когда бьёт звонок (смещение)"
    )

    fun bellTimingSubtitle(lang: AppLanguage) = loc(
        lang,
        en = "Bell rings early or late? Shift schedule from −5 to +5 minutes for all lessons.",
        az = "Zəng tez və ya gec çalınır? Bütün dərslər üçün −5-dən +5 dəqiqəyə qədər tənzimləyin.",
        ru = "Звонок звенит раньше или опаздывает? Сдвиньте расписание от −5 до +5 минут для всех уроков."
    )

    fun bellTimingStatus(lang: AppLanguage, offset: Int): String = when {
        offset < 0 -> loc(
            lang,
            en = "${-offset} min earlier",
            az = "Dərslər ${-offset} dəqiqə əvvəl",
            ru = "На ${-offset} мин раньше"
        )
        offset > 0 -> loc(
            lang,
            en = "$offset min later",
            az = "Dərslər $offset dəqiqə sonra",
            ru = "На $offset мин позже"
        )
        else -> loc(
            lang,
            en = "Exactly on time (0 min)",
            az = "Dəqiq vaxtında (0 dəq)",
            ru = "Точно по расписанию (0 мин)"
        )
    }

    fun bellTimingReset(lang: AppLanguage) = loc(
        lang,
        en = "Reset to 0",
        az = "0-a sıfırla",
        ru = "Сбросить на 0"
    )
}

typealias Localization = Strings
