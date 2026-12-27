package com.example.ui.localization

object AppL10nAuthAi {

    fun firstNameLabel(lang: AppLanguage) = loc(
        lang,
        en = "First name", az = "Ad", ru = "Имя"
    )

    fun lastNameLabel(lang: AppLanguage) = loc(
        lang,
        en = "Last name", az = "Soyad", ru = "Фамилия"
    )

    fun aiHeaderSubtitle(lang: AppLanguage) = loc(
        lang,
        en = "Smart Schedule & Study Assistant",
        az = "Ağıllı dərs köməkçisi",
        ru = "Умный ИИ-ассистент расписания"
    )

    fun aiChatPlaceholder(lang: AppLanguage) = loc(
        lang,
        en = "Message Hex AI...", az = "Hex AI-yə yazın...", ru = "Напишите Hex AI..."
    )

    fun aiThinking(lang: AppLanguage) = loc(
        lang,
        en = "Hex AI is thinking...", az = "Hex AI düşünür...", ru = "Hex AI думает..."
    )

    fun voicePrompt(lang: AppLanguage) = loc(
        lang,
        en = "Say a command or question...", az = "Əmr və ya sual söyləyin...", ru = "Скажите команду или вопрос..."
    )

    fun micUnavailableToast(lang: AppLanguage) = loc(
        lang,
        en = "Voice recognition unavailable on this device",
        az = "Bu cihazda səs tanıma mövcud deyil",
        ru = "Голосовой ввод недоступен на этом устройстве"
    )

    fun smartBarPlaceholder(lang: AppLanguage) = loc(
        lang,
        en = "Search or command Hex AI...", az = "Axtarış və ya Hex AI əmri...", ru = "Поиск или команда Hex AI..."
    )

    fun smartBarProcessing(lang: AppLanguage) = loc(
        lang,
        en = "Hex AI is processing...", az = "Hex AI emal edir...", ru = "Hex AI выполняет..."
    )

    fun smartBarOpenFullChat(lang: AppLanguage) = loc(
        lang,
        en = "Open full Hex AI chat", az = "Hex AI çatını aç", ru = "Открыть полный чат с Hex AI"
    )

    fun aiSuggestions(isTeacher: Boolean, lang: AppLanguage): List<String> {
        if (isTeacher) {
            return when (lang) {
                AppLanguage.RU -> listOf(
                    "Какие уроки я веду сегодня?",
                    "Добавь Физику на вторник 10:00",
                    "Сколько всего уроков на неделе?",
                    "Помоги составить план урока"
                )
                AppLanguage.AZ -> listOf(
                    "Bu gün hansı dərslərim var?",
                    "Çərşənbə axşamı 10:00-a Fizika əlavə et",
                    "Həftədə neçə dərsim var?",
                    "Dərs planı qurmağa kömək et"
                )
                AppLanguage.EN -> listOf(
                    "What classes do I teach today?",
                    "Add Physics on Tuesday at 10:00",
                    "How many classes this week?",
                    "Help me build a lesson plan"
                )
            }
        }
        return when (lang) {
            AppLanguage.RU -> listOf(
                "Что мне задали на дом?",
                "Какие уроки завтра?",
                "Добавь Математику на понедельник 09:00",
                "Задай Д/З по Истории: § 14",
                "Объясни теорему Пифагора просто"
            )
            AppLanguage.AZ -> listOf(
                "Ev tapşırıqlarım nələrdir?",
                "Sabah hansı dərslər var?",
                "Bazar ertəsi 09:00-a Riyaziyyat əlavə et",
                "Tarixdən tapşırıq yaz: § 14",
                "Pifaqor teoremini sadə izah et"
            )
            AppLanguage.EN -> listOf(
                "What is my homework?",
                "What classes do I have tomorrow?",
                "Add Math on Monday at 09:00",
                "Set History homework: Chapter 14",
                "Explain Pythagorean theorem simply"
            )
        }
    }
}
