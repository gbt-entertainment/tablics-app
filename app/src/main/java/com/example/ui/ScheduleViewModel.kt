package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.TablicsApplication
import com.example.data.Lesson
import com.example.data.LessonRepository
import com.example.data.LessonTemplate
import com.example.data.SchoolShift
import com.example.data.auth.CardAccountServerService
import com.example.data.auth.EmailVerificationErrorKind
import com.example.data.auth.EmailVerificationException
import com.example.data.auth.EmailVerificationService
import com.example.data.auth.PasswordCryptoHelper
import com.example.data.auth.ServerAccountRecord
import com.example.data.book.SubjectBookManager
import com.example.data.classroom.ServerClock
import com.example.data.coin.TabCoinManager
import com.example.data.coin.TabCoinTransaction
import com.example.data.firebase.FirestoreLesson
import com.example.data.firebase.FirestoreScheduleRepository
import com.example.data.firebase.FirestoreUserProfile
import com.example.data.highlighter.NeonColor
import com.example.data.idcard.StudentIdCardData
import com.example.data.idcard.StudentIdCardManager
import com.example.data.mcp.McpConnectedToken
import com.example.data.mcp.McpDirectTokenResult
import com.example.data.mcp.McpIntegrationClient
import com.example.data.mcp.McpLinkCodeResult
import com.example.data.mcp.OAuthAppLinkParser
import com.example.data.mcp.OAuthAuthorizationRequest
import com.example.data.mcp.OAuthAuthorizeClient
import com.example.data.mcp.OAuthCallbackResult
import com.example.data.mcp.OAuthParseResult
import com.example.data.mcp.SchoolEvent
import com.example.data.streak.Achievement
import com.example.data.streak.StreakInfo
import com.example.data.streak.StreakManager
import com.example.data.sync.CloudSyncService
import com.example.data.sync.TransferCodeManager
import com.example.data.sync.WorkerKvSyncClient
import com.example.data.sync.WorkerNotReadyException
import com.example.data.weather.CitySearchResult
import com.example.data.weather.WeatherRepository
import com.example.data.weather.WeatherUiState
import com.example.notification.LessonLiveTimerHelper
import com.example.notification.NotificationHelper
import com.example.ui.ai.AssistantAction
import com.example.ui.ai.ChatGptEngine
import com.example.ui.ai.ChatMessage
import com.example.ui.ai.MessageSender
import com.example.ui.components.MascotPhraseBank
import com.example.ui.components.MascotSpeechEvent
import com.example.ui.localization.AppL10nAuth
import com.example.ui.localization.AppL10nCatalogs
import com.example.ui.localization.AppL10nOnboarding
import com.example.ui.localization.AppL10nServices
import com.example.ui.localization.AppL10nVm
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import com.example.ui.theme.AppSkin
import com.example.ui.theme.AppSkins
import com.example.ui.theme.ThemeMode
import com.example.widget.TablicsWidgetProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

enum class NavTab {
    TODAY, SCHEDULE, WEEK, HOMEWORK, SETTINGS, AI_ASSISTANT, MY_CLASS
}

sealed class CloudSyncState {
    object Idle : CloudSyncState()
    object Loading : CloudSyncState()
    data class Success(val syncId: String, val message: String) : CloudSyncState()
    data class Error(val error: String) : CloudSyncState()
}

sealed class CardAuthUiState {
    object Idle : CardAuthUiState()
    data class Loading(val message: String) : CardAuthUiState()
    data class Error(val error: String) : CardAuthUiState()
    data class Success(val message: String) : CardAuthUiState()
}

data class EmailVerificationUiState(
    val email: String = "",
    val code: String = "",
    val codeSent: Boolean = false,
    val resendSecondsLeft: Int = 0,
    val isSending: Boolean = false,
    val isVerifying: Boolean = false,
    val isVerified: Boolean = false,
    val verifiedEmail: String = "",
    val verifiedAtMs: Long = 0L,
    val error: String? = null
)

data class PendingLoginVerification(
    val record: ServerAccountRecord,
    val loadedFromServer: Boolean,
    val previousCardId: String,
    val requiresEmailVerification: Boolean,
    val isLegacyUnverified: Boolean
)

data class McpUiState(
    val isLoading: Boolean = false,
    val linkCode: McpLinkCodeResult? = null,
    val directToken: McpDirectTokenResult? = null,
    val tokens: List<McpConnectedToken> = emptyList(),
    val sessionsLoaded: Boolean = false,
    val error: String? = null
)

data class OAuthConsentUiState(
    val request: OAuthAuthorizationRequest? = null,
    val rawAuthorizeUrl: String? = null,
    val clientName: String = "ChatGPT",
    val scopes: List<String> = emptyList(),
    val sessionId: String? = null,
    val csrfToken: String? = null,
    val csrfFieldName: String = "csrf_token",
    val isLoadingSession: Boolean = false,
    val isSubmitting: Boolean = false,
    val sessionRejected: Boolean = false,
    val error: String? = null
)

enum class UserRole {
    STUDENT,
    TEACHER
}

class ScheduleViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: LessonRepository =
        (application as TablicsApplication).repository
    private val cloudSyncService = CloudSyncService(application)
    private val workerKvSyncClient = WorkerKvSyncClient(application)
    private val firestoreRepo = FirestoreScheduleRepository(application)
    private val prefs = application.getSharedPreferences("tablics_prefs", Context.MODE_PRIVATE)

    // Current navigation tab
    private val _activeTab = MutableStateFlow(NavTab.TODAY)
    val activeTab: StateFlow<NavTab> = _activeTab.asStateFlow()

    // Selected day of week in Schedule tab (1 = Monday .. 7 = Sunday)
    private val _selectedDay = MutableStateFlow(getTodayIsoDay())
    val selectedDay: StateFlow<Int> = _selectedDay.asStateFlow()

    // Language setting
    private val _language = MutableStateFlow(loadLanguage())
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    // Onboarding & User Profile
    private val _isOnboardingCompleted = MutableStateFlow(prefs.getBoolean("onboarding_completed", false))
    val isOnboardingCompleted: StateFlow<Boolean> = _isOnboardingCompleted.asStateFlow()

    val cardAccountServerService = CardAccountServerService(application)

    private val _isCardLoggedIn = MutableStateFlow(loadInitialCardLoggedIn())
    val isCardLoggedIn: StateFlow<Boolean> = _isCardLoggedIn.asStateFlow()

    private val _preferLoginOnAuthScreen = MutableStateFlow(false)
    val preferLoginOnAuthScreen: StateFlow<Boolean> = _preferLoginOnAuthScreen.asStateFlow()

    private val _authUiState = MutableStateFlow<CardAuthUiState>(CardAuthUiState.Idle)
    val authUiState: StateFlow<CardAuthUiState> = _authUiState.asStateFlow()

    private val emailVerificationService = EmailVerificationService()
    private val _emailVerificationState = MutableStateFlow(EmailVerificationUiState())
    val emailVerificationState: StateFlow<EmailVerificationUiState> = _emailVerificationState.asStateFlow()

    private val _pendingLoginVerification = MutableStateFlow<PendingLoginVerification?>(null)
    val pendingLoginVerification: StateFlow<PendingLoginVerification?> = _pendingLoginVerification.asStateFlow()

    private var resendTimerJob: Job? = null

    private val mcpClient = McpIntegrationClient()
    private val _mcpUiState = MutableStateFlow(McpUiState())
    val mcpUiState: StateFlow<McpUiState> = _mcpUiState.asStateFlow()

    private val oauthAuthorizeClient = OAuthAuthorizeClient()
    private val _oauthConsentState = MutableStateFlow<OAuthConsentUiState?>(null)
    val oauthConsentState: StateFlow<OAuthConsentUiState?> = _oauthConsentState.asStateFlow()

    @Volatile
    private var ephemeralMcpPassword: String = ""
    private val _hasEphemeralMcpPassword = MutableStateFlow(false)
    val hasEphemeralMcpPassword: StateFlow<Boolean> = _hasEphemeralMcpPassword.asStateFlow()

    fun clearEphemeralMcpPassword() {
        ephemeralMcpPassword = ""
        _hasEphemeralMcpPassword.value = false
    }

    internal fun setEphemeralMcpPassword(password: String) {
        ephemeralMcpPassword = password
        _hasEphemeralMcpPassword.value = password.isNotEmpty()
    }

    private val _schoolEvents = MutableStateFlow(loadLocalSchoolEvents())
    val schoolEvents: StateFlow<List<SchoolEvent>> = _schoolEvents.asStateFlow()

    private val _userName = MutableStateFlow(prefs.getString("user_name", "") ?: "")
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _userSurname = MutableStateFlow(prefs.getString("user_surname", "") ?: "")
    val userSurname: StateFlow<String> = _userSurname.asStateFlow()

    private val _userGrade = MutableStateFlow(prefs.getInt("user_grade", 5))
    val userGrade: StateFlow<Int> = _userGrade.asStateFlow()

    private val _userRole = MutableStateFlow(loadUserRole())
    val userRole: StateFlow<UserRole> = _userRole.asStateFlow()

    // Student ID Card
    val studentIdCardManager = StudentIdCardManager(application)
    val studentIdCardData: StateFlow<StudentIdCardData> = studentIdCardManager.cardData

    private val _accountServerStatus = MutableStateFlow(computeInitialAccountServerStatus())
    val accountServerStatus: StateFlow<String> = _accountServerStatus.asStateFlow()

    private var autoSyncJob: Job? = null
    private var workerSaveJob: Job? = null
    private var lastWorkerSavedToastMs: Long = 0L
    private var lastWorkerErrorToastMs: Long = 0L
    @Volatile
    private var isApplyingRemoteState = false

    // --- Hex AI Assistant ---
    private val chatGptEngine = ChatGptEngine(
        onAddLesson = { lesson ->
            repository.insert(lesson)
            onScheduleChanged()
        },
        onDeleteLesson = { lesson ->
            repository.delete(lesson)
            onScheduleChanged()
        },
        onUpdateHomework = { subject, homework ->
            val lesson = repository.getLessonsSync().firstOrNull { it.subject.equals(subject, ignoreCase = true) }
            if (lesson != null) {
                repository.update(lesson.copy(homework = homework, isHomeworkDone = false))
                onScheduleChanged()
                true
            } else false
        },
        onMarkHomeworkDone = { subject ->
            val lesson = repository.getLessonsSync().firstOrNull { it.subject.equals(subject, ignoreCase = true) }
            if (lesson != null) {
                repository.update(lesson.copy(isHomeworkDone = true))
                onScheduleChanged()
                true
            } else false
        },
        onClearSchedule = {
            repository.clearAll()
            onScheduleChanged()
        }
    )

    private fun createAiWelcomeMessage(lang: AppLanguage = _language.value) = ChatMessage(
        sender = MessageSender.AI,
        text = AppL10nVm.aiWelcomeMessage(lang)
    )

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(listOf(createAiWelcomeMessage()))
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isAiThinking = MutableStateFlow(false)
    val isAiThinking: StateFlow<Boolean> = _isAiThinking.asStateFlow()

    fun sendAiMessage(prompt: String) {
        if (prompt.isBlank()) return
        val historySnapshot = _chatMessages.value.drop(1).takeLast(10)
        val userMsg = ChatMessage(sender = MessageSender.USER, text = prompt.trim())
        _chatMessages.value = _chatMessages.value + userMsg
        val lang = _language.value

        viewModelScope.launch {
            _isAiThinking.value = true
            try {
                val (responseHtml, action) = chatGptEngine.processQuery(
                    prompt = prompt,
                    allLessons = allLessons.value,
                    todayIso = getTodayIsoDay(),
                    nowMinutes = getCurrentMinutes(),
                    language = lang,
                    history = historySnapshot
                )
                val aiMsg = ChatMessage(
                    sender = MessageSender.AI,
                    text = responseHtml,
                    action = action
                )
                _chatMessages.value = _chatMessages.value + aiMsg
            } catch (e: Exception) {
                _chatMessages.value = _chatMessages.value + ChatMessage(
                    sender = MessageSender.AI,
                    text = AppL10nVm.aiQueryError(
                        e.localizedMessage ?: AppL10nVm.unknownError(lang),
                        lang
                    )
                )
            } finally {
                _isAiThinking.value = false
            }
        }
    }

    fun clearChatHistory() {
        _chatMessages.value = listOf(createAiWelcomeMessage())
    }

    // Unified Smart Search + Hex AI inline state
    private val _isSmartHexPanelVisible = MutableStateFlow(false)
    val isSmartHexPanelVisible: StateFlow<Boolean> = _isSmartHexPanelVisible.asStateFlow()

    private val _smartBarAiReply = MutableStateFlow<ChatMessage?>(null)
    val smartBarAiReply: StateFlow<ChatMessage?> = _smartBarAiReply.asStateFlow()

    fun toggleSmartHexPanel() {
        _isSmartHexPanelVisible.value = !_isSmartHexPanelVisible.value
    }

    fun dismissSmartHexPanel() {
        _isSmartHexPanelVisible.value = false
    }

    fun submitSmartBarQuery(rawInput: String, isVoiceCommand: Boolean = false) {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return
        val lower = trimmed.lowercase()

        // Voice / text navigation & search shortcuts
        val searchPrefixes = listOf(
            "найди ", "найти ", "поиск ", "search ", "find ", "axtar "
        )
        val matchedSearchPrefix = searchPrefixes.firstOrNull { lower.startsWith(it) }
        if (matchedSearchPrefix != null) {
            val subjectFilter = trimmed.substring(matchedSearchPrefix.length).trim()
            _searchQuery.value = subjectFilter
            _isSmartHexPanelVisible.value = false
            return
        }

        when {
            lower == "открой расписание" || lower == "покажи расписание" ||
                lower == "open schedule" || lower == "show schedule" ||
                lower == "cədvəli aç" || lower == "cədvəli göstər" -> {
                _activeTab.value = NavTab.SCHEDULE
                return
            }
            lower == "открой домашку" || lower == "открой дз" || lower == "open homework" ||
                lower == "tapşırığı aç" || lower == "ev tapşırığını aç" -> {
                _activeTab.value = NavTab.HOMEWORK
                return
            }
            lower == "открой настройки" || lower == "open settings" ||
                lower == "tənzimləmələri aç" || lower == "ayarları aç" -> {
                _activeTab.value = NavTab.SETTINGS
                return
            }
        }

        val cleanPrompt = trimmed
            .replace(Regex("^(спроси\\s+|ask\\s+)?(гекс|hex)[,:]?\\s*", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { trimmed }

        val matchesAnyLesson = allLessons.value.any {
            it.subject.contains(cleanPrompt, ignoreCase = true) ||
                it.teacher.contains(cleanPrompt, ignoreCase = true) ||
                it.homework.contains(cleanPrompt, ignoreCase = true) ||
                it.note.contains(cleanPrompt, ignoreCase = true)
        }

        val isExplicitAi = isAiIntentQuery(cleanPrompt) || trimmed.lowercase().startsWith("гекс") || trimmed.lowercase().startsWith("hex")
        if (!isExplicitAi && matchesAnyLesson && !isVoiceCommand) {
            _searchQuery.value = cleanPrompt
            _isSmartHexPanelVisible.value = false
            return
        }
        if (!isExplicitAi && matchesAnyLesson && isVoiceCommand && cleanPrompt.split(" ").size <= 2) {
            _searchQuery.value = cleanPrompt
            _isSmartHexPanelVisible.value = false
            return
        }

        // Dispatch to Hex AI Engine & show inline answer card + keep synced in full Hex chat
        val historySnapshot = _chatMessages.value.drop(1).takeLast(10)
        val userMsg = ChatMessage(sender = MessageSender.USER, text = cleanPrompt)
        _chatMessages.value = _chatMessages.value + userMsg
        _isSmartHexPanelVisible.value = true
        val lang = _language.value

        viewModelScope.launch {
            _isAiThinking.value = true
            try {
                val (responseText, action) = chatGptEngine.processQuery(
                    prompt = cleanPrompt,
                    allLessons = allLessons.value,
                    todayIso = getTodayIsoDay(),
                    nowMinutes = getCurrentMinutes(),
                    language = lang,
                    history = historySnapshot
                )
                val aiMsg = ChatMessage(
                    sender = MessageSender.AI,
                    text = responseText,
                    action = action
                )
                _chatMessages.value = _chatMessages.value + aiMsg
                _smartBarAiReply.value = aiMsg
            } catch (e: Exception) {
                val errMsg = ChatMessage(
                    sender = MessageSender.AI,
                    text = AppL10nVm.hexAiError(
                        e.localizedMessage ?: AppL10nVm.unknownError(lang),
                        lang
                    )
                )
                _chatMessages.value = _chatMessages.value + errMsg
                _smartBarAiReply.value = errMsg
            } finally {
                _isAiThinking.value = false
            }
        }
    }

    private fun isAiIntentQuery(text: String): Boolean {
        val lower = text.trim().lowercase()
        if (lower.contains("?")) return true
        val aiKeywords = listOf(
            "добав", "созда", "постав", "удал", "сотри", "запиш", "задай",
            "очист", "озвуч", "скажи", "что ", "какой", "какая", "какие",
            "когда ", "сколько", "почему", "как ", "кто ", "где ",
            "объясн", "помог", "расскаж", "формул", "закон", "правил",
            "дискриминант", "пифагор", "ньютон", "контрольн", "домашк", "д/з",
            "следующ", "сегодня", "завтра", "понедельник", "вторник",
            "среда", "среду", "четверг", "пятниц", "суббот", "воскресен",
            "add ", "delete ", "remove ", "what ", "which ", "when ", "how ",
            "explain", "help", "formula", "homework", "schedule", "today", "tomorrow", "next ",
            "əlavə", "yarat", "sil", "təmizlə", "yaz", "oxu", "nə ", "hansı",
            "nə vaxt", "niyə", "necə", "izah", "kömək", "düstur", "qanun", "qayda",
            "diskriminant", "pifaqor", "nyuton", "yoxlama", "tapşır", "növbəti",
            "bu gün", "bugün", "sabah"
        )
        return aiKeywords.any { lower.contains(it) }
    }

    // Mascot Random Speech Bubble (20–40 sec interval)
    private val _mascotSpeech = MutableStateFlow<MascotSpeechEvent?>(null)
    val mascotSpeech: StateFlow<MascotSpeechEvent?> = _mascotSpeech.asStateFlow()
    private var mascotSpeechDismissJob: Job? = null
    private var lastMascotPhraseText: String? = null

    fun speakRandomMascotPhrase() {
        val event = MascotPhraseBank.pickRandomPhrase(
            language = _language.value,
            lastPhrase = lastMascotPhraseText
        )
        lastMascotPhraseText = event.text
        _mascotSpeech.value = event
        mascotSpeechDismissJob?.cancel()
        mascotSpeechDismissJob = viewModelScope.launch {
            delay(9_000L)
            if (_mascotSpeech.value?.id == event.id) {
                _mascotSpeech.value = null
            }
        }
    }

    fun dismissMascotSpeech() {
        mascotSpeechDismissJob?.cancel()
        _mascotSpeech.value = null
    }

    private fun startMascotSpeechScheduler() {
        viewModelScope.launch {
            var nextSpeechAt = prefs.getLong("mascot_next_speech_at_ms", 0L)
            val nowInit = System.currentTimeMillis()
            if (nextSpeechAt <= 0L || nextSpeechAt - nowInit > MascotPhraseBank.MAX_INTERVAL_MS) {
                nextSpeechAt = nowInit + MascotPhraseBank.nextRandomDelayMs()
                prefs.edit().putLong("mascot_next_speech_at_ms", nextSpeechAt).apply()
            }
            while (isActive) {
                val now = System.currentTimeMillis()
                val waitMs = nextSpeechAt - now
                if (waitMs > 0L) {
                    delay(waitMs)
                }
                speakRandomMascotPhrase()
                nextSpeechAt = System.currentTimeMillis() + MascotPhraseBank.nextRandomDelayMs()
                prefs.edit().putLong("mascot_next_speech_at_ms", nextSpeechAt).apply()
            }
        }
    }

    // Lesson Templates from Room
    val allTemplates: StateFlow<List<LessonTemplate>> = repository.allTemplates
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // All lessons from Room database
    val allLessons: StateFlow<List<Lesson>> = repository.allLessons
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Filtered lessons for selected day
    val selectedDayLessons: StateFlow<List<Lesson>> = combine(allLessons, _selectedDay) { lessons, day ->
        lessons.filter { it.dayOfWeek == day }.sortedBy { it.startTime }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Today's lessons
    val todayLessons: StateFlow<List<Lesson>> = combine(allLessons, _selectedDay) { lessons, _ ->
        val today = getTodayIsoDay()
        lessons.filter { it.dayOfWeek == today }.sortedBy { it.startTime }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Current time ticker (minutes from midnight and current hour)
    private val _currentMinutesFromMidnight = MutableStateFlow(getCurrentMinutes())
    val currentMinutesFromMidnight: StateFlow<Int> = _currentMinutesFromMidnight.asStateFlow()

    private val _currentHour = MutableStateFlow(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
    val currentHour: StateFlow<Int> = _currentHour.asStateFlow()

    // Settings
    private val _themeMode = MutableStateFlow(loadThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(prefs.getBoolean("reminders_enabled", true))
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _remindersOffset = MutableStateFlow(prefs.getInt("reminders_offset_min", 10))
    val remindersOffset: StateFlow<Int> = _remindersOffset.asStateFlow()

    val weatherRepository = WeatherRepository(application)
    private val _weatherState = MutableStateFlow<WeatherUiState>(
        weatherRepository.getCachedWeatherOrNull()?.let { WeatherUiState.Ready(it) }
            ?: WeatherUiState.Loading
    )
    val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()

    private val _citySearchResults = MutableStateFlow<List<CitySearchResult>>(emptyList())
    val citySearchResults: StateFlow<List<CitySearchResult>> = _citySearchResults.asStateFlow()

    private val _isSearchingCity = MutableStateFlow(false)
    val isSearchingCity: StateFlow<Boolean> = _isSearchingCity.asStateFlow()

    // Homework Reminder Settings
    private val _homeworkReminderEnabled = MutableStateFlow(prefs.getBoolean("homework_reminder_enabled", true))
    val homeworkReminderEnabled: StateFlow<Boolean> = _homeworkReminderEnabled.asStateFlow()

    private val _homeworkReminderHour = MutableStateFlow(prefs.getInt("homework_reminder_hour", 18))
    val homeworkReminderHour: StateFlow<Int> = _homeworkReminderHour.asStateFlow()

    private val _homeworkReminderMinute = MutableStateFlow(prefs.getInt("homework_reminder_minute", 0))
    val homeworkReminderMinute: StateFlow<Int> = _homeworkReminderMinute.asStateFlow()

    // Cloud Sync
    private val _syncId = MutableStateFlow(prefs.getString("cloud_sync_id", "") ?: "")
    val syncId: StateFlow<String> = _syncId.asStateFlow()

    private val _syncState = MutableStateFlow<CloudSyncState>(CloudSyncState.Idle)
    val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    val subjectBookManager = SubjectBookManager(application)

    // School Shift (1st / 2nd)
    private val _activeShift = MutableStateFlow(loadSchoolShift())
    val activeShift: StateFlow<SchoolShift> = _activeShift.asStateFlow()

    fun setSchoolShift(shift: SchoolShift) {
        _activeShift.value = shift
        prefs.edit().putInt("school_shift_id", shift.id).apply()
        scheduleAutoAccountSync()
    }

    private fun loadSchoolShift(): SchoolShift {
        val id = prefs.getInt("school_shift_id", 1)
        return SchoolShift.fromId(id)
    }

    // App Skins & Theme
    private val _currentSkin = MutableStateFlow(loadCurrentSkin())
    val currentSkin: StateFlow<AppSkin> = _currentSkin.asStateFlow()

    private val _purchasedSkinIds = MutableStateFlow(loadPurchasedSkinIds())
    val purchasedSkinIds: StateFlow<Set<String>> = _purchasedSkinIds.asStateFlow()

    private fun loadCurrentSkin(): AppSkin {
        val id = prefs.getString("active_skin_id", AppSkins.CLASSIC_INDIGO.id) ?: AppSkins.CLASSIC_INDIGO.id
        return AppSkins.getSkinById(id)
    }

    private fun loadPurchasedSkinIds(): Set<String> {
        val set = prefs.getStringSet("purchased_skin_ids", null)
        return set ?: setOf(AppSkins.CLASSIC_INDIGO.id)
    }

    fun buySkin(skin: AppSkin): Boolean {
        if (skin.priceCoins <= 0) {
            equipSkin(skin)
            return true
        }
        val currentSet = _purchasedSkinIds.value.toMutableSet()
        if (currentSet.contains(skin.id)) {
            equipSkin(skin)
            return true
        }
        val lang = _language.value
        val success = tabCoinManager.spendCoins(
            amount = skin.priceCoins,
            title = AppL10nVm.buySkinTitle(AppL10nCatalogs.skinName(skin.id, lang), lang),
            description = AppL10nVm.buySkinDesc(AppL10nCatalogs.skinRarity(skin.rarity, lang), lang)
        )
        if (success) {
            currentSet.add(skin.id)
            prefs.edit().putStringSet("purchased_skin_ids", currentSet).apply()
            _purchasedSkinIds.value = currentSet
            equipSkin(skin)
        }
        return success
    }

    fun equipSkin(skin: AppSkin) {
        _currentSkin.value = skin
        prefs.edit().putString("active_skin_id", skin.id).apply()
        com.example.widget.BubblesCompactWidgetProvider.updateAllWidgets(getApplication())
        scheduleAutoAccountSync()
    }

    // RuStore Pay & Premium billing
    val isPremium = com.example.data.billing.RuStoreBillingManager.isPremium
    val isPurchasing = com.example.data.billing.RuStoreBillingManager.isPurchasing
    val isPaymentAvailable = com.example.data.billing.RuStoreBillingManager.isPaymentAvailable
    val billingStatusMessage = com.example.data.billing.RuStoreBillingManager.billingStatusMessage

    fun purchasePremium(
        activity: android.app.Activity,
        onComplete: ((Boolean, String) -> Unit)? = null
    ) {
        com.example.data.billing.RuStoreBillingManager.purchase(activity, onComplete = onComplete)
    }

    fun restorePurchases(
        context: android.content.Context,
        onComplete: ((Boolean, String) -> Unit)? = null
    ) {
        com.example.data.billing.RuStoreBillingManager.restorePurchases(context, onComplete = onComplete)
    }

    fun clearBillingStatusMessage() {
        com.example.data.billing.RuStoreBillingManager.clearStatusMessage()
    }

    // 16-character Transfer Code & Offline Backup
    private val _transferCode = MutableStateFlow(prefs.getString("tablics_transfer_code", "") ?: "")
    val transferCode: StateFlow<String> = _transferCode.asStateFlow()

    fun export16CharCode() {
        val lang = _language.value
        viewModelScope.launch {
            _syncState.value = CloudSyncState.Loading
            try {
                val bundlePayload = buildFullSyncBundleJson()
                val currentCode = _transferCode.value.ifBlank { null }
                val result = TransferCodeManager.exportViaTransferCode(
                    cloudSyncService = cloudSyncService,
                    bundleOrScheduleJson = bundlePayload,
                    schoolShift = _activeShift.value.name,
                    existingCode = currentCode,
                    language = lang
                )
                result.fold(
                    onSuccess = { newCode ->
                        _transferCode.value = newCode
                        prefs.edit().putString("tablics_transfer_code", newCode).apply()
                        _syncState.value = CloudSyncState.Success(
                            newCode,
                            AppL10nVm.transferCodeReady(newCode, lang)
                        )
                    },
                    onFailure = { err ->
                        _syncState.value = CloudSyncState.Error(
                            AppL10nVm.exportError(err.localizedMessage ?: AppL10nVm.networkFailure(lang), lang)
                        )
                    }
                )
            } catch (e: Exception) {
                _syncState.value = CloudSyncState.Error(e.localizedMessage ?: AppL10nVm.unknownError(lang))
            }
        }
    }

    fun import16CharCode(inputCode: String) {
        val lang = _language.value
        val trimmed = inputCode.trim()
        if (trimmed.isBlank()) {
            _syncState.value = CloudSyncState.Error(AppL10nVm.enter16CharOrBackup(lang))
            return
        }
        viewModelScope.launch {
            _syncState.value = CloudSyncState.Loading
            try {
                val result = TransferCodeManager.importViaTransferCode(cloudSyncService, trimmed, lang)
                result.fold(
                    onSuccess = { (bundleJson, shiftName) ->
                        val importedCount = applyFullSyncBundleJson(
                            rawJson = bundleJson,
                            fallbackShiftName = shiftName,
                            clearLessonsIfEmpty = true
                        )
                        val formattedCode = TransferCodeManager.formatCodeWithHyphens(TransferCodeManager.cleanCode(trimmed))
                        if (formattedCode.length == 19) {
                            _transferCode.value = formattedCode
                            prefs.edit().putString("tablics_transfer_code", formattedCode).apply()
                        }
                        scheduleAutoAccountSync()
                        _syncState.value = CloudSyncState.Success(
                            trimmed,
                            AppL10nVm.transferSuccess(importedCount, lang)
                        )
                    },
                    onFailure = { err ->
                        _syncState.value = CloudSyncState.Error(err.localizedMessage ?: AppL10nVm.codeNotFound(lang))
                    }
                )
            } catch (e: Exception) {
                _syncState.value = CloudSyncState.Error(e.localizedMessage ?: AppL10nVm.transferError(lang))
            }
        }
    }

    fun getOfflineBackupString(): String {
        val bundlePayload = buildFullSyncBundleJsonSync(allLessons.value, allTemplates.value)
        return TransferCodeManager.createOfflineEncryptedBackup(bundlePayload, _activeShift.value.name)
    }

    // Country of Residence & Weekend Rules
    private val _selectedCountry = MutableStateFlow(
        com.example.data.country.CountryHelper.getCountryByCode(
            prefs.getString("user_country", "RU") ?: "RU"
        )
    )
    val selectedCountry: StateFlow<com.example.data.country.CountryInfo> = _selectedCountry.asStateFlow()

    fun setSelectedCountry(countryCode: String) {
        val country = com.example.data.country.CountryHelper.getCountryByCode(countryCode)
        _selectedCountry.value = country
        prefs.edit().putString("user_country", country.code).apply()
        streakManager.setSelectedCountryCode(country.code)
        val updated = streakManager.evaluateTodayAttendance(todayLessons.value)
        _streakInfo.value = updated
        _allAchievements.value = streakManager.getAllAchievements(updated)
        scheduleAutoAccountSync()
    }

    // Attendance Streaks & Achievements
    val streakManager = StreakManager(application)
    private val _streakInfo = MutableStateFlow(streakManager.getStreakInfo(emptyList()))
    val streakInfo: StateFlow<StreakInfo> = _streakInfo.asStateFlow()

    private val _allAchievements = MutableStateFlow(streakManager.getAllAchievements(_streakInfo.value))
    val allAchievements: StateFlow<List<Achievement>> = _allAchievements.asStateFlow()

    // TabCoins Economy
    val tabCoinManager = TabCoinManager(application)
    val tabCoinBalance: StateFlow<Int> = tabCoinManager.balance
    val tabCoinTransactions: StateFlow<List<TabCoinTransaction>> = tabCoinManager.transactions

    private val _coinEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val coinEvents: SharedFlow<String> = _coinEvents.asSharedFlow()

    fun buyTwoStreakFreezes(): Boolean {
        val success = tabCoinManager.buyTwoStreakFreezes(streakManager)
        if (success) {
            val updated = streakManager.getStreakInfo(todayLessons.value)
            _streakInfo.value = updated
            _allAchievements.value = streakManager.getAllAchievements(updated)
            scheduleAutoAccountSync()
        }
        return success
    }

    // Security & Biometric / PIN Lock (Disabled per user request)
    val securityManager = com.example.data.security.SecurityManager(application)
    val neonHighlighterManager = com.example.data.highlighter.NeonHighlighterManager(application)
    val dayHighlights: StateFlow<Map<Int, com.example.data.highlighter.DayHighlight>> = neonHighlighterManager.highlights

    fun setDayHighlight(dayOfWeek: Int, color: NeonColor, label: String = "") {
        neonHighlighterManager.setHighlight(dayOfWeek, color, label)
        scheduleAutoAccountSync()
    }

    fun removeDayHighlight(dayOfWeek: Int) {
        neonHighlighterManager.removeHighlight(dayOfWeek)
        scheduleAutoAccountSync()
    }
    private val _isSecurityEnabled = MutableStateFlow(false)
    val isSecurityEnabled: StateFlow<Boolean> = _isSecurityEnabled.asStateFlow()

    private val _isBiometricEnabled = MutableStateFlow(false)
    val isBiometricEnabled: StateFlow<Boolean> = _isBiometricEnabled.asStateFlow()

    private val _isNotesLockEnabled = MutableStateFlow(false)
    val isNotesLockEnabled: StateFlow<Boolean> = _isNotesLockEnabled.asStateFlow()

    private val _isGradesLockEnabled = MutableStateFlow(false)
    val isGradesLockEnabled: StateFlow<Boolean> = _isGradesLockEnabled.asStateFlow()

    private val _isSessionUnlocked = MutableStateFlow(true)
    val isSessionUnlocked: StateFlow<Boolean> = _isSessionUnlocked.asStateFlow()

    fun refreshSecurityState() {
        _isSecurityEnabled.value = false
        _isBiometricEnabled.value = false
        _isNotesLockEnabled.value = false
        _isGradesLockEnabled.value = false
        _isSessionUnlocked.value = true
    }

    fun setSecurityEnabled(enabled: Boolean) {}
    fun setBiometricEnabled(enabled: Boolean) {}
    fun setNotesLockEnabled(enabled: Boolean) {}
    fun setGradesLockEnabled(enabled: Boolean) {}
    fun unlockSession() { _isSessionUnlocked.value = true }
    fun lockSession() { _isSessionUnlocked.value = true }

    init {
        // Attendance listener to update streak in real-time and sync live Now Bar timer
        viewModelScope.launch {
            todayLessons.collect { lessons ->
                val updatedStreak = streakManager.evaluateTodayAttendance(lessons)
                _streakInfo.value = updatedStreak
                _allAchievements.value = streakManager.getAllAchievements(updatedStreak)
                LessonLiveTimerHelper.syncLiveTimer(
                    getApplication(),
                    lessons,
                    true
                )
            }
        }

        // Initial live timer & alarm sync + initial weather load
        viewModelScope.launch(Dispatchers.IO) {
            val lessons = repository.getLessonsSync()
            LessonLiveTimerHelper.scheduleLessonLiveAlarms(
                application,
                lessons,
                true
            )
            LessonLiveTimerHelper.syncLiveTimer(
                application,
                lessons,
                true
            )
            refreshWeather(forceRefresh = false)

            // Automatic GET load from Cloudflare Worker KV (Tablics) on app open
            loadFromWorkerKvOnStart()

            // Background server sync when logged into a Card-ID account
            val cardId = studentIdCardData.value.cardId
            if (_isCardLoggedIn.value && cardAccountServerService.hasPasswordForCard(cardId)) {
                if (cardAccountServerService.isPendingServerSync(cardId)) {
                    performAutoAccountSync()
                } else {
                    val localRecord = cardAccountServerService.getLocalAccountRecord(cardId)
                    val remoteRes = cardAccountServerService.fetchLatestRemoteAccount(cardId, preferRemote = false)
                    remoteRes.onSuccess { outcome ->
                        val localUpdatedAt = localRecord?.updatedAt ?: 0L
                        if (outcome.loadedFromServer && outcome.record.updatedAt > localUpdatedAt + 1500L) {
                            applyServerAccountRecord(outcome.record, replaceEmptySchedule = true)
                            _accountServerStatus.value = AppL10nVm.statusSyncedWithServer(_language.value)
                        }
                    }
                }
            }
        }

        // Check expired homework and schedule daily alarms
        checkAndResetExpiredHomework()
        NotificationHelper.scheduleDaily3AmResetAlarm(application)
        if (_homeworkReminderEnabled.value) {
            NotificationHelper.scheduleHomeworkDailyAlarm(
                application,
                _homeworkReminderHour.value,
                _homeworkReminderMinute.value
            )
        }

        // Clock ticker for active countdowns, greetings and auto-completing ended lessons
        viewModelScope.launch(Dispatchers.Default) {
            var lastWidgetMinute = -1
            while (isActive) {
                val nowMin = getCurrentMinutes()
                _currentMinutesFromMidnight.value = nowMin
                _currentHour.value = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                checkAndResetExpiredHomework()
                autoCompleteEndedLessons()
                LessonLiveTimerHelper.syncLiveTimer(
                    getApplication(),
                    todayLessons.value,
                    true
                )
                if (nowMin != lastWidgetMinute) {
                    lastWidgetMinute = nowMin
                    com.example.widget.BubblesCompactWidgetProvider.updateAllWidgets(getApplication())
                }
                delay(15000)
            }
        }

        // Schedule starts clean. Do not auto-generate mock lessons.
        viewModelScope.launch(Dispatchers.IO) {
            val cleaned = prefs.getBoolean("cleared_mock_lessons_v4", false)
            if (!cleaned) {
                val mockSubjects = setOf(
                    "Математика", "Русский язык", "Литература", "История", "Физика", "Английский язык",
                    "Алгебра", "Геометрия", "Биология", "Физкультура", "Информатика",
                    "География", "Химия", "Обществознание", "Технология", "ОБЖ"
                )
                val existing = repository.getLessonsSync()
                // If existing lessons were all generated by the mock template (empty teacher, empty homework, empty note, and template subject)
                val isLikelyAutoMock = existing.isNotEmpty() && existing.all {
                    it.teacher.isEmpty() && it.homework.isEmpty() && it.note.isEmpty() && it.subject in mockSubjects
                }
                if (isLikelyAutoMock) {
                    repository.clearAll()
                    onScheduleChanged()
                }
                prefs.edit().putBoolean("cleared_mock_lessons_v4", true).apply()
            }
        }

        startMascotSpeechScheduler()
    }

    fun autoCompleteEndedLessons() {
        val now = getCurrentMinutes()
        val todayIso = getTodayIsoDay()
        val currentLessons = allLessons.value
        val toUpdate = currentLessons.filter { lesson ->
            lesson.dayOfWeek == todayIso &&
            !lesson.isCompleted &&
            parseMinutes(lesson.endTime) <= now
        }
        if (toUpdate.isNotEmpty()) {
            viewModelScope.launch {
                toUpdate.forEach { lesson ->
                    repository.update(lesson.copy(isCompleted = true))
                }
                val updatedList = repository.getLessonsSync()
                    .filter { it.dayOfWeek == todayIso }
                    .sortedBy { it.startTime }
                val updated = streakManager.evaluateTodayAttendance(updatedList)
                _streakInfo.value = updated
                _allAchievements.value = streakManager.getAllAchievements(updated)
                if (tabCoinManager.rewardSchoolAttendance()) {
                    _coinEvents.tryEmit(AppL10nVm.coinRewardAttendance(_language.value))
                }
                TablicsWidgetProvider.updateAllWidgets(getApplication())
                scheduleAutoAccountSync()
            }
        }
    }

    fun selectTab(tab: NavTab) {
        if (_activeTab.value == NavTab.SETTINGS && tab != NavTab.SETTINGS) {
            clearEphemeralMcpPassword()
        }
        _activeTab.value = tab
    }

    fun selectDay(day: Int) {
        _selectedDay.value = day
    }

    fun setLanguage(lang: AppLanguage) {
        _language.value = lang
        prefs.edit().putString("app_language", lang.code).apply()
        _accountServerStatus.value = computeInitialAccountServerStatus(lang)
        val currentMsgs = _chatMessages.value
        if (currentMsgs.size == 1 && currentMsgs.first().sender == MessageSender.AI) {
            _chatMessages.value = listOf(createAiWelcomeMessage(lang))
        }
        NotificationHelper.createNotificationChannel(getApplication())
        TablicsWidgetProvider.updateAllWidgets(getApplication())
        scheduleAutoAccountSync()
    }

    private fun loadLanguage(): AppLanguage {
        val saved = prefs.getString("app_language", null)
        if (saved != null) {
            return AppLanguage.fromCode(saved)
        }
        val systemLang = java.util.Locale.getDefault().language.lowercase()
        return AppLanguage.fromCode(systemLang)
    }

    private fun loadUserRole(): UserRole {
        val saved = prefs.getString("user_role", UserRole.STUDENT.name)
        return try {
            UserRole.valueOf(saved ?: UserRole.STUDENT.name)
        } catch (_: Exception) {
            UserRole.STUDENT
        }
    }

    fun addLesson(lesson: Lesson) {
        viewModelScope.launch {
            repository.insert(lesson)
            onScheduleChanged()
        }
    }

    fun updateLesson(lesson: Lesson) {
        viewModelScope.launch {
            repository.update(lesson)
            onScheduleChanged()
        }
    }

    fun deleteLesson(lesson: Lesson) {
        viewModelScope.launch {
            repository.delete(lesson)
            NotificationHelper.cancelLessonAlarm(getApplication(), lesson.id)
            onScheduleChanged()
        }
    }

    fun toggleLessonCompleted(lesson: Lesson) {
        viewModelScope.launch {
            val newCompleted = !lesson.isCompleted
            repository.update(lesson.copy(isCompleted = newCompleted))
            val updatedList = repository.getLessonsSync()
                .filter { it.dayOfWeek == getTodayIsoDay() }
                .sortedBy { it.startTime }
            val updated = streakManager.evaluateTodayAttendance(updatedList)
            _streakInfo.value = updated
            _allAchievements.value = streakManager.getAllAchievements(updated)
            if (newCompleted && tabCoinManager.rewardSchoolAttendance()) {
                _coinEvents.tryEmit(AppL10nVm.coinRewardAttendance(_language.value))
            }
            onScheduleChanged()
        }
    }

    fun useStreakFreeze(): Boolean {
        val success = streakManager.useStreakFreeze()
        if (success) {
            val updated = streakManager.getStreakInfo(todayLessons.value)
            _streakInfo.value = updated
            _allAchievements.value = streakManager.getAllAchievements(updated)
            scheduleAutoAccountSync()
        }
        return success
    }

    fun toggleHomeworkDone(lesson: Lesson) {
        viewModelScope.launch {
            val newDone = !lesson.isHomeworkDone
            val hwTimestamp = if (lesson.homework.isNotBlank() && lesson.homeworkUpdatedAt == 0L) {
                System.currentTimeMillis()
            } else {
                lesson.homeworkUpdatedAt
            }
            repository.update(
                lesson.copy(
                    isHomeworkDone = newDone,
                    homeworkUpdatedAt = hwTimestamp
                )
            )
            if (newDone && tabCoinManager.rewardHomeworkCompleted(
                    lessonId = lesson.id,
                    subject = lesson.subject,
                    homeworkText = lesson.homework,
                    assignmentVersion = hwTimestamp
                )
            ) {
                _coinEvents.tryEmit(AppL10nVm.coinRewardHomework(_language.value))
            }
            onScheduleChanged()
        }
    }

    fun updateLessonHomework(
        lessonId: Long,
        homeworkText: String,
        isDone: Boolean,
        isControlWork: Boolean = false,
        controlWorkTopic: String = ""
    ) {
        viewModelScope.launch {
            val lesson = repository.getLessonById(lessonId) ?: return@launch
            val wasDone = lesson.isHomeworkDone
            val textChanged = homeworkText.trim() != lesson.homework.trim()
            val updatedAt = when {
                homeworkText.isBlank() -> 0L
                textChanged || lesson.homeworkUpdatedAt == 0L -> System.currentTimeMillis()
                else -> lesson.homeworkUpdatedAt
            }
            repository.update(
                lesson.copy(
                    homework = homeworkText,
                    isHomeworkDone = isDone,
                    homeworkUpdatedAt = updatedAt,
                    isControlWork = isControlWork,
                    controlWorkTopic = controlWorkTopic
                )
            )
            if (!wasDone && isDone && tabCoinManager.rewardHomeworkCompleted(
                    lessonId = lesson.id,
                    subject = lesson.subject,
                    homeworkText = homeworkText,
                    assignmentVersion = updatedAt
                )
            ) {
                _coinEvents.tryEmit(AppL10nVm.coinRewardHomework(_language.value))
            }
            onScheduleChanged()
        }
    }

    fun toggleControlWork(lesson: Lesson) {
        viewModelScope.launch {
            repository.update(lesson.copy(isControlWork = !lesson.isControlWork))
            onScheduleChanged()
        }
    }

    fun checkAndResetExpiredHomework() {
        viewModelScope.launch(Dispatchers.IO) {
            val lessons = repository.getLessonsSync()
            var modified = false
            for (lesson in lessons) {
                if (lesson.homework.isNotBlank() && com.example.data.homework.HomeworkHelper.isLessonHomeworkExpired(lesson)) {
                    repository.update(
                        lesson.copy(
                            homework = "",
                            isHomeworkDone = false,
                            homeworkUpdatedAt = 0L
                        )
                    )
                    modified = true
                }
            }
            val now = System.currentTimeMillis()
            val lastResetKey = prefs.getString(
                com.example.data.homework.HomeworkHelper.PREF_LAST_COMPLETED_RESET_KEY,
                null
            )
            val currentResetKey = com.example.data.homework.HomeworkHelper.getLatestSundayResetKey(now)
            if (com.example.data.homework.HomeworkHelper.shouldResetCompletedLessons(lastResetKey, now)) {
                if (repository.resetAllCompleted() > 0) {
                    modified = true
                }
            }
            if (lastResetKey != currentResetKey) {
                prefs.edit().putString(
                    com.example.data.homework.HomeworkHelper.PREF_LAST_COMPLETED_RESET_KEY,
                    currentResetKey
                ).apply()
            }
            if (modified) {
                onScheduleChanged()
            }
        }
    }

    fun setHomeworkReminderEnabled(enabled: Boolean) {
        _homeworkReminderEnabled.value = enabled
        prefs.edit().putBoolean("homework_reminder_enabled", enabled).apply()
        if (enabled) {
            NotificationHelper.scheduleHomeworkDailyAlarm(
                getApplication(),
                _homeworkReminderHour.value,
                _homeworkReminderMinute.value
            )
        } else {
            NotificationHelper.cancelHomeworkDailyAlarm(getApplication())
        }
    }

    fun setHomeworkReminderTime(hour: Int, minute: Int) {
        _homeworkReminderHour.value = hour
        _homeworkReminderMinute.value = minute
        prefs.edit().putInt("homework_reminder_hour", hour).putInt("homework_reminder_minute", minute).apply()
        if (_homeworkReminderEnabled.value) {
            NotificationHelper.scheduleHomeworkDailyAlarm(getApplication(), hour, minute)
        }
    }

    fun triggerHomeworkTestNotification() {
        NotificationHelper.showInstantHomeworkTestNotification(getApplication())
    }

    fun clearAllSchedule() {
        viewModelScope.launch {
            repository.clearAll()
            onScheduleChanged()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString("theme_mode", mode.name).apply()
        com.example.widget.BubblesCompactWidgetProvider.updateAllWidgets(getApplication())
        scheduleAutoAccountSync()
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        _notificationsEnabled.value = enabled
        prefs.edit().putBoolean("reminders_enabled", enabled).apply()
        viewModelScope.launch {
            val lessons = repository.getLessonsSync()
            NotificationHelper.rescheduleAllAlarms(
                getApplication(),
                lessons,
                _remindersOffset.value,
                enabled
            )
        }
    }

    fun setRemindersOffset(minutes: Int) {
        _remindersOffset.value = minutes
        prefs.edit().putInt("reminders_offset_min", minutes).apply()
        viewModelScope.launch {
            val lessons = repository.getLessonsSync()
            NotificationHelper.rescheduleAllAlarms(
                getApplication(),
                lessons,
                minutes,
                _notificationsEnabled.value
            )
        }
    }

    fun triggerTestNotification() {
        NotificationHelper.showInstantTestNotification(getApplication())
    }

    fun triggerTestLiveBar() {
        LessonLiveTimerHelper.startTestLiveTimer(getApplication())
    }

    fun stopLiveBar() {
        LessonLiveTimerHelper.stopLiveTimer(getApplication())
    }

    fun refreshWeather(forceRefresh: Boolean = true) {
        viewModelScope.launch {
            if (forceRefresh && _weatherState.value !is WeatherUiState.Ready) {
                _weatherState.value = WeatherUiState.Loading
            }
            _weatherState.value = weatherRepository.loadWeather(forceRefresh = forceRefresh)
        }
    }

    fun onLocationPermissionGranted() {
        weatherRepository.enableAutoLocationMode()
        refreshWeather(forceRefresh = true)
    }

    fun selectManualCity(city: CitySearchResult) {
        weatherRepository.saveManualCity(city)
        _weatherState.value = WeatherUiState.Loading
        refreshWeather(forceRefresh = true)
    }

    fun searchWeatherCities(query: String) {
        if (query.trim().length < 2) {
            _citySearchResults.value = emptyList()
            _isSearchingCity.value = false
            return
        }
        viewModelScope.launch {
            _isSearchingCity.value = true
            _citySearchResults.value = weatherRepository.searchCities(query)
            _isSearchingCity.value = false
        }
    }

    // --- Cloud Sync ---

    fun uploadToCloud() {
        val lang = _language.value
        viewModelScope.launch {
            _syncState.value = CloudSyncState.Loading
            try {
                val bundlePayload = buildFullSyncBundleJson()
                val currentCode = _syncId.value.ifBlank { null }

                val result = cloudSyncService.uploadSchedule(bundlePayload, currentCode)
                result.fold(
                    onSuccess = { newId ->
                        _syncId.value = newId
                        prefs.edit().putString("cloud_sync_id", newId).apply()
                        _syncState.value = CloudSyncState.Success(
                            newId,
                            AppL10nVm.cloudSavedSuccess(newId, lang)
                        )
                    },
                    onFailure = { error ->
                        _syncState.value = CloudSyncState.Error(
                            AppL10nVm.cloudError(error.localizedMessage ?: AppL10nVm.opFailed(lang), lang)
                        )
                    }
                )
            } catch (e: Exception) {
                _syncState.value = CloudSyncState.Error(e.localizedMessage ?: AppL10nVm.unknownError(lang))
            }
        }
    }

    fun downloadFromCloud(inputSyncId: String) {
        val lang = _language.value
        if (inputSyncId.isBlank()) {
            _syncState.value = CloudSyncState.Error(AppL10nVm.enterSyncCode(lang))
            return
        }
        viewModelScope.launch {
            _syncState.value = CloudSyncState.Loading
            try {
                val result = cloudSyncService.downloadSchedule(inputSyncId)
                result.fold(
                    onSuccess = { jsonString ->
                        val importedCount = applyFullSyncBundleJson(
                            rawJson = jsonString,
                            clearLessonsIfEmpty = true
                        )
                        _syncId.value = inputSyncId
                        prefs.edit().putString("cloud_sync_id", inputSyncId).apply()
                        scheduleAutoAccountSync()
                        _syncState.value = CloudSyncState.Success(
                            inputSyncId,
                            AppL10nVm.cloudDownloadedSuccess(importedCount, lang)
                        )
                    },
                    onFailure = { error ->
                        _syncState.value = CloudSyncState.Error(
                            error.localizedMessage ?: AppL10nVm.invalidCode(lang)
                        )
                    }
                )
            } catch (e: Exception) {
                _syncState.value = CloudSyncState.Error(e.localizedMessage ?: AppL10nVm.unknownError(lang))
            }
        }
    }

    fun syncWithFirestore() {
        val lang = _language.value
        viewModelScope.launch {
            _syncState.value = CloudSyncState.Loading
            try {
                val user = Firebase.auth.currentUser
                if (user == null) {
                    _syncState.value = CloudSyncState.Error(AppL10nVm.googleSignInRequired(lang))
                    return@launch
                }
                val lessons = repository.getLessonsSync()
                val profile = FirestoreUserProfile(
                    userId = user.uid,
                    email = user.email,
                    displayName = user.displayName,
                    schoolShift = _activeShift.value.name,
                    bellOffsetMinutes = 0,
                    themeMode = _themeMode.value.name,
                    language = _language.value.name
                )
                firestoreRepo.saveUserProfile(profile)

                lessons.forEachIndexed { index, lesson ->
                    val fLesson = FirestoreLesson(
                        id = "lesson_${lesson.dayOfWeek}_${index + 1}_${lesson.id}",
                        userId = user.uid,
                        dayOfWeek = lesson.dayOfWeek,
                        lessonNumber = index + 1,
                        subjectName = lesson.subject,
                        teacherName = lesson.teacher,
                        roomNumber = lesson.classroom,
                        startTime = lesson.startTime,
                        endTime = lesson.endTime,
                        colorHex = lesson.colorHex,
                        isCompleted = lesson.isCompleted,
                        homework = lesson.homework,
                        notes = lesson.note
                    )
                    firestoreRepo.saveLesson(fLesson)
                }

                val jsonPayload = repository.exportToJson(lessons)
                firestoreRepo.saveBackup(AppL10nVm.backupLabel(lang), jsonPayload, lessons.size)

                _syncState.value = CloudSyncState.Success(
                    user.email ?: user.uid,
                    AppL10nVm.firestoreSynced(lessons.size, lang)
                )
            } catch (e: Exception) {
                _syncState.value = CloudSyncState.Error(e.localizedMessage ?: AppL10nVm.firestoreSyncError(lang))
            }
        }
    }

    fun restoreFromFirestore() {
        val lang = _language.value
        viewModelScope.launch {
            _syncState.value = CloudSyncState.Loading
            try {
                val user = Firebase.auth.currentUser
                if (user == null) {
                    _syncState.value = CloudSyncState.Error(AppL10nVm.googleSignInRequired(lang))
                    return@launch
                }

                val profile = firestoreRepo.observeUserProfile().first()
                if (profile != null) {
                    try {
                        val shift = SchoolShift.valueOf(profile.schoolShift)
                        setSchoolShift(shift)
                    } catch (_: Exception) {}
                }

                val fLessons = firestoreRepo.observeLessons().first()
                if (fLessons.isNotEmpty()) {
                    val domainLessons = fLessons.map { fl ->
                        Lesson(
                            subject = fl.subjectName,
                            teacher = fl.teacherName ?: "",
                            classroom = fl.roomNumber ?: "",
                            dayOfWeek = fl.dayOfWeek,
                            startTime = fl.startTime,
                            endTime = fl.endTime,
                            colorHex = fl.colorHex ?: "#3B82F6",
                            isCompleted = fl.isCompleted,
                            homework = fl.homework ?: "",
                            note = fl.notes ?: ""
                        )
                    }
                    repository.replaceAll(domainLessons)
                    onScheduleChanged()
                    _syncState.value = CloudSyncState.Success(
                        user.email ?: user.uid,
                        AppL10nVm.firestoreLoaded(domainLessons.size, lang)
                    )
                } else {
                    _syncState.value = CloudSyncState.Error(AppL10nVm.firestoreNoLessons(lang))
                }
            } catch (e: Exception) {
                _syncState.value = CloudSyncState.Error(e.localizedMessage ?: AppL10nVm.firestoreLoadError(lang))
            }
        }
    }

    fun applyQrLessons(lessons: List<Lesson>) {
        if (lessons.isEmpty()) return
        viewModelScope.launch {
            repository.replaceAll(lessons)
            onScheduleChanged()
        }
    }

    // NFC Incoming Schedule State
    private val _nfcIncomingLessons = MutableStateFlow<List<Lesson>?>(null)
    val nfcIncomingLessons: StateFlow<List<Lesson>?> = _nfcIncomingLessons.asStateFlow()

    fun setNfcIncomingLessons(lessons: List<Lesson>) {
        if (lessons.isNotEmpty()) {
            _nfcIncomingLessons.value = lessons
        }
    }

    fun clearNfcIncomingLessons() {
        _nfcIncomingLessons.value = null
    }

    fun mergeLessons(incoming: List<Lesson>) {
        if (incoming.isEmpty()) return
        viewModelScope.launch {
            val current = allLessons.value
            val toAdd = incoming.filter { inc ->
                current.none { cur ->
                    cur.dayOfWeek == inc.dayOfWeek &&
                    cur.startTime == inc.startTime &&
                    cur.subject.equals(inc.subject, ignoreCase = true)
                }
            }
            val combined = current + toAdd
            repository.replaceAll(combined)
            onScheduleChanged()
        }
    }

    fun getExportJsonString(): String {
        return buildFullSyncBundleJsonSync(allLessons.value, allTemplates.value)
    }

    fun importFromJsonString(jsonString: String): Boolean {
        return try {
            val trimmed = jsonString.trim()
            if (trimmed.isBlank()) return false
            val root = JSONObject(trimmed)
            val hasBundleFields = root.has("lessons") ||
                root.has("bundleVersion") ||
                root.has("themeMode") ||
                root.has("tabCoinsState") ||
                root.has("streakState") ||
                root.has("templates")
            if (hasBundleFields) {
                viewModelScope.launch {
                    applyFullSyncBundleJson(trimmed, clearLessonsIfEmpty = false)
                    scheduleAutoAccountSync()
                }
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    // Search query for filtering lessons & homework
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun exportToCsv(): String {
        return com.example.data.csv.CsvHelper.exportToCsv(allLessons.value)
    }

    fun importFromCsv(csvText: String): Int {
        val parsed = com.example.data.csv.CsvHelper.parseFromCsv(csvText)
        if (parsed.isNotEmpty()) {
            viewModelScope.launch {
                repository.replaceAll(parsed)
                onScheduleChanged()
            }
        }
        return parsed.size
    }

    fun setUserProfile(
        name: String,
        surname: String = _userSurname.value,
        grade: Int = 5,
        role: UserRole = UserRole.STUDENT,
        taughtSubjects: List<String> = emptyList(),
        countryCode: String = "RU"
    ) {
        _userName.value = name
        _userSurname.value = surname
        _userGrade.value = grade
        _userRole.value = role
        setSelectedCountry(countryCode)
        prefs.edit()
            .putString("user_name", name)
            .putString("user_surname", surname)
            .putInt("user_grade", grade)
            .putString("user_role", role.name)
            .putStringSet("taught_subjects", taughtSubjects.toSet())
            .apply()
        studentIdCardManager.refreshFromPrefs()
        scheduleAutoAccountSync()
    }

    fun updateStudentIdName(firstName: String, surname: String) {
        val cleanName = firstName.trim()
        val cleanSurname = surname.trim()
        _userName.value = cleanName
        _userSurname.value = cleanSurname
        studentIdCardManager.updateNameAndSurname(cleanName, cleanSurname)
        scheduleAutoAccountSync()
    }

    fun updateStudentIdPhoto(uri: Uri) {
        viewModelScope.launch {
            studentIdCardManager.savePhotoFromUri(uri)
        }
    }

    fun clearStudentIdPhoto() {
        studentIdCardManager.clearPhoto()
    }

    fun addStreakFreeze() {
        streakManager.addStreakFreeze()
        val updated = streakManager.getStreakInfo(todayLessons.value)
        _streakInfo.value = updated
        _allAchievements.value = streakManager.getAllAchievements(updated)
        scheduleAutoAccountSync()
    }

    fun populateTeacherTemplates(teacherName: String, subjects: List<String>) {
        val templates = subjects.map { subjectName ->
            val theme = com.example.ui.theme.LessonThemeHelper.guessThemeForSubject(subjectName)
            LessonTemplate(
                subject = subjectName,
                teacher = teacherName,
                type = "Урок",
                colorHex = theme.first,
                iconName = theme.second
            )
        }
        viewModelScope.launch {
            repository.insertTemplates(templates)
            scheduleAutoAccountSync()
        }
    }

    fun clearAuthUiState() {
        _authUiState.value = CardAuthUiState.Idle
    }

    fun hasCardPasswordSet(): Boolean =
        cardAccountServerService.hasPasswordForCard(studentIdCardData.value.cardId)

    fun regenerateSignupCardId() {
        studentIdCardManager.regenerateCardId()
    }

    fun startNewAccountSignup() {
        studentIdCardManager.prepareFreshCardForSignup()
        _authUiState.value = CardAuthUiState.Idle
        _pendingLoginVerification.value = null
        resetEmailVerification()
        _preferLoginOnAuthScreen.value = false
    }

    fun resetEmailVerification(prefillEmail: String = "") {
        resendTimerJob?.cancel()
        resendTimerJob = null
        _emailVerificationState.value = EmailVerificationUiState(email = prefillEmail)
    }

    fun updateVerificationEmail(raw: String) {
        val pending = _pendingLoginVerification.value
        if (pending != null && pending.requiresEmailVerification) return
        val current = _emailVerificationState.value
        val normalizedNew = EmailVerificationService.normalizeEmail(raw)
        val shouldResetVerification = current.isVerified && normalizedNew != current.verifiedEmail
        val shouldResetCode = current.codeSent && normalizedNew != EmailVerificationService.normalizeEmail(current.email)
        if (shouldResetCode) {
            resendTimerJob?.cancel()
            resendTimerJob = null
        }
        _emailVerificationState.value = current.copy(
            email = raw,
            code = if (shouldResetCode || shouldResetVerification) "" else current.code,
            codeSent = if (shouldResetCode || shouldResetVerification) false else current.codeSent,
            resendSecondsLeft = if (shouldResetCode || shouldResetVerification) 0 else current.resendSecondsLeft,
            isVerified = if (shouldResetVerification) false else current.isVerified,
            verifiedEmail = if (shouldResetVerification) "" else current.verifiedEmail,
            verifiedAtMs = if (shouldResetVerification) 0L else current.verifiedAtMs,
            error = null
        )
    }

    fun updateVerificationCode(raw: String) {
        val digits = raw.filter { it in '0'..'9' }.take(EmailVerificationService.CODE_LENGTH)
        _emailVerificationState.value = _emailVerificationState.value.copy(code = digits, error = null)
    }

    fun sendEmailVerificationCode() {
        val current = _emailVerificationState.value
        if (current.isSending || current.isVerifying || current.resendSecondsLeft > 0) return
        val lang = _language.value
        val email = EmailVerificationService.normalizeEmail(current.email)
        if (!EmailVerificationService.isValidEmail(email)) {
            _emailVerificationState.value = current.copy(error = AppL10nAuth.errInvalidEmail(lang))
            return
        }
        viewModelScope.launch {
            _emailVerificationState.value = _emailVerificationState.value.copy(
                email = email,
                isSending = true,
                error = null
            )
            val result = emailVerificationService.sendCode(email)
            result.fold(
                onSuccess = {
                    _emailVerificationState.value = _emailVerificationState.value.copy(
                        email = email,
                        codeSent = true,
                        isSending = false,
                        resendSecondsLeft = EmailVerificationService.RESEND_COOLDOWN_SEC,
                        error = null
                    )
                    startResendTimer()
                },
                onFailure = { err ->
                    _emailVerificationState.value = _emailVerificationState.value.copy(
                        isSending = false,
                        error = mapEmailVerificationError(err, lang)
                    )
                }
            )
        }
    }

    fun verifyEmailCode(onVerifiedForLogin: () -> Unit = {}) {
        val current = _emailVerificationState.value
        if (current.isVerifying || current.isSending) return
        val lang = _language.value
        val email = EmailVerificationService.normalizeEmail(current.email)
        val code = current.code.trim()
        if (!EmailVerificationService.isValidEmail(email)) {
            _emailVerificationState.value = current.copy(error = AppL10nAuth.errInvalidEmail(lang))
            return
        }
        if (!EmailVerificationService.isValidSixDigitCode(code)) {
            _emailVerificationState.value = current.copy(error = AppL10nAuth.errInvalidCode(lang))
            return
        }
        val pending = _pendingLoginVerification.value
        val cardHash = pending?.record?.cardId?.let { CardAccountServerService.hashCardId(it) }
        viewModelScope.launch {
            _emailVerificationState.value = _emailVerificationState.value.copy(
                isVerifying = true,
                error = null
            )
            val result = emailVerificationService.verifyCode(email, code, cardHash)
            result.fold(
                onSuccess = { verified ->
                    if (!verified.verified) {
                        _emailVerificationState.value = _emailVerificationState.value.copy(
                            isVerifying = false,
                            error = AppL10nAuth.errInvalidCode(lang)
                        )
                        return@fold
                    }
                    resendTimerJob?.cancel()
                    resendTimerJob = null
                    _emailVerificationState.value = _emailVerificationState.value.copy(
                        email = verified.email,
                        code = "",
                        isVerifying = false,
                        isVerified = true,
                        verifiedEmail = verified.email,
                        verifiedAtMs = verified.emailVerifiedAtMs,
                        resendSecondsLeft = 0,
                        error = null
                    )
                    if (pending != null) {
                        val updatedRecord = pending.record.copy(
                            email = verified.email,
                            emailVerified = true,
                            emailVerifiedAtMs = verified.emailVerifiedAtMs,
                            updatedAt = maxOf(pending.record.updatedAt, System.currentTimeMillis())
                        )
                        cardAccountServerService.cacheVerifiedEmailLocally(updatedRecord)
                        completePendingLogin(
                            pending.copy(record = updatedRecord),
                            onSuccess = onVerifiedForLogin
                        )
                    }
                },
                onFailure = { err ->
                    _emailVerificationState.value = _emailVerificationState.value.copy(
                        isVerifying = false,
                        error = mapEmailVerificationError(err, lang)
                    )
                }
            )
        }
    }

    fun skipLegacyEmailVerification(onSuccess: () -> Unit = {}) {
        val pending = _pendingLoginVerification.value ?: return
        if (!pending.isLegacyUnverified) return
        viewModelScope.launch {
            completePendingLogin(pending, onSuccess = onSuccess)
        }
    }

    fun cancelPendingLoginVerification() {
        _pendingLoginVerification.value = null
        resetEmailVerification()
        _authUiState.value = CardAuthUiState.Idle
    }

    private fun startResendTimer() {
        resendTimerJob?.cancel()
        resendTimerJob = viewModelScope.launch {
            var remaining = EmailVerificationService.RESEND_COOLDOWN_SEC
            while (remaining > 0) {
                delay(1000L)
                remaining -= 1
                _emailVerificationState.value = _emailVerificationState.value.copy(
                    resendSecondsLeft = remaining
                )
            }
        }
    }

    private fun mapEmailVerificationError(err: Throwable, lang: AppLanguage): String {
        val kind = (err as? EmailVerificationException)?.kind ?: EmailVerificationErrorKind.UNKNOWN
        return when (kind) {
            EmailVerificationErrorKind.INVALID_EMAIL -> AppL10nAuth.errInvalidEmail(lang)
            EmailVerificationErrorKind.INVALID_CODE -> AppL10nAuth.errInvalidCode(lang)
            EmailVerificationErrorKind.CODE_EXPIRED -> AppL10nAuth.errCodeExpired(lang)
            EmailVerificationErrorKind.RATE_LIMITED -> AppL10nAuth.errRateLimited(lang)
            EmailVerificationErrorKind.SEND_FAILED -> AppL10nAuth.errEmailSendFailed(lang)
            EmailVerificationErrorKind.NETWORK -> AppL10nAuth.errEmailNetwork(lang)
            EmailVerificationErrorKind.UNKNOWN -> AppL10nAuth.errEmailUnknown(
                err.localizedMessage?.takeIf { it.isNotBlank() } ?: "error",
                lang
            )
        }
    }

    private suspend fun completePendingLogin(
        pending: PendingLoginVerification,
        onSuccess: () -> Unit
    ) {
        val rec = pending.record
        val shouldClearSchedule = pending.loadedFromServer ||
            !pending.previousCardId.equals(rec.cardId, ignoreCase = true)
        applyServerAccountRecord(rec, replaceEmptySchedule = shouldClearSchedule)

        prefs.edit()
            .putBoolean("is_card_logged_in", true)
            .putBoolean("onboarding_completed", true)
            .apply()
        _isCardLoggedIn.value = true
        _isOnboardingCompleted.value = true
        _preferLoginOnAuthScreen.value = false
        _pendingLoginVerification.value = null
        resetEmailVerification()
        val activeLang = _language.value
        _accountServerStatus.value = if (pending.loadedFromServer) {
            AppL10nVm.statusLoadedFromServer(activeLang)
        } else {
            AppL10nVm.statusAuthOffline(activeLang)
        }
        _authUiState.value = CardAuthUiState.Success(
            AppL10nVm.welcomeBackCard(rec.firstName.ifBlank { rec.cardId }, activeLang)
        )
        onSuccess()
    }

    fun registerCardAccount(
        firstName: String,
        surname: String,
        password: String,
        role: UserRole,
        grade: Int,
        countryCode: String,
        taughtSubjects: List<String> = emptyList(),
        onComplete: () -> Unit = {}
    ) {
        val lang = _language.value
        val cleanName = firstName.trim()
        val cleanSurname = surname.trim()
        if (cleanName.isBlank()) {
            _authUiState.value = CardAuthUiState.Error(AppL10nVm.errEnterNameForCard(lang))
            return
        }
        if (password.length < 6) {
            _authUiState.value = CardAuthUiState.Error(AppL10nAuth.errPasswordMin6(lang))
            return
        }
        val ev = _emailVerificationState.value
        val verifiedEmail = EmailVerificationService.normalizeEmail(ev.verifiedEmail)
        if (!ev.isVerified ||
            !EmailVerificationService.isValidEmail(verifiedEmail) ||
            EmailVerificationService.normalizeEmail(ev.email) != verifiedEmail
        ) {
            _authUiState.value = CardAuthUiState.Error(AppL10nAuth.errVerifyEmailFirst(lang))
            return
        }

        setUserProfile(
            name = cleanName,
            surname = cleanSurname,
            grade = if (role == UserRole.TEACHER) 0 else grade,
            role = role,
            taughtSubjects = taughtSubjects,
            countryCode = countryCode
        )
        if (role == UserRole.TEACHER && taughtSubjects.isNotEmpty()) {
            populateTeacherTemplates(cleanName, taughtSubjects)
        }

        viewModelScope.launch {
            _authUiState.value = CardAuthUiState.Loading(AppL10nVm.savingAccountProgress(lang))
            try {
                val card = studentIdCardData.value
                val passwordHash = PasswordCryptoHelper.hashPassword(password)
                val record = buildServerAccountRecord(
                    card = card,
                    passwordHash = passwordHash,
                    firstName = cleanName,
                    surname = cleanSurname,
                    roleName = role.name,
                    grade = if (role == UserRole.TEACHER) 0 else grade,
                    countryCode = countryCode,
                    email = verifiedEmail,
                    emailVerified = true,
                    emailVerifiedAtMs = ev.verifiedAtMs
                )
                val result = cardAccountServerService.registerOrUpdateAccount(record)
                result.fold(
                    onSuccess = { outcome ->
                        prefs.edit()
                            .putBoolean("is_card_logged_in", true)
                            .putBoolean("onboarding_completed", true)
                            .apply()
                        _isCardLoggedIn.value = true
                        _isOnboardingCompleted.value = true
                        _preferLoginOnAuthScreen.value = false
                        resetEmailVerification()
                        _accountServerStatus.value = if (outcome.savedOnServer) {
                            AppL10nVm.statusBoundToCloud(lang)
                        } else {
                            AppL10nVm.statusSavedLocally(lang)
                        }
                        _authUiState.value = CardAuthUiState.Success(
                            if (outcome.savedOnServer) {
                                AppL10nVm.cardSavedOnServer(outcome.record.cardId, lang)
                            } else {
                                AppL10nVm.cardCreatedAndSaved(outcome.record.cardId, lang)
                            }
                        )
                        onComplete()
                    },
                    onFailure = { err ->
                        _authUiState.value = CardAuthUiState.Error(
                            err.localizedMessage ?: AppL10nVm.registerFailed(lang)
                        )
                    }
                )
            } catch (e: Exception) {
                _authUiState.value = CardAuthUiState.Error(
                    e.localizedMessage ?: AppL10nVm.registerError(lang)
                )
            }
        }
    }

    fun loginWithCardId(
        rawCardId: String,
        password: String
    ) {
        val lang = _language.value
        viewModelScope.launch {
            _authUiState.value = CardAuthUiState.Loading(AppL10nVm.checkingCardOnServer(lang))
            try {
                val previousCardId = studentIdCardData.value.cardId
                val result = cardAccountServerService.loginWithCardId(rawCardId, password)
                result.fold(
                    onSuccess = { outcome ->
                        val rec = outcome.record
                        val hasVerifiedEmail = rec.emailVerified && EmailVerificationService.isValidEmail(rec.email)
                        _pendingLoginVerification.value = PendingLoginVerification(
                            record = rec,
                            loadedFromServer = outcome.loadedFromServer,
                            previousCardId = previousCardId,
                            requiresEmailVerification = hasVerifiedEmail,
                            isLegacyUnverified = !hasVerifiedEmail
                        )
                        resetEmailVerification(
                            prefillEmail = if (hasVerifiedEmail) rec.email else ""
                        )
                        _authUiState.value = CardAuthUiState.Idle
                    },
                    onFailure = { err ->
                        _authUiState.value = CardAuthUiState.Error(
                            err.localizedMessage ?: AppL10nVm.invalidCardOrPwd(lang)
                        )
                    }
                )
            } catch (e: Exception) {
                _authUiState.value = CardAuthUiState.Error(
                    e.localizedMessage ?: AppL10nVm.serverConnError(lang)
                )
            }
        }
    }

    fun syncAccountToServer() {
        val lang = _language.value
        viewModelScope.launch {
            val card = studentIdCardData.value
            val existing = cardAccountServerService.getLocalAccountRecord(card.cardId)
            if (existing == null) {
                _syncState.value = CloudSyncState.Error(AppL10nVm.setPwdToBindServer(lang))
                return@launch
            }
            _syncState.value = CloudSyncState.Loading
            try {
                val updated = buildServerAccountRecord(
                    existing = existing,
                    card = card,
                    passwordHash = existing.passwordHash
                )
                val res = cardAccountServerService.registerOrUpdateAccount(updated)
                res.fold(
                    onSuccess = { outcome ->
                        _accountServerStatus.value = if (outcome.savedOnServer) {
                            AppL10nVm.statusBoundToCloud(lang)
                        } else {
                            AppL10nVm.statusSavedLocally(lang)
                        }
                        _syncState.value = CloudSyncState.Success(
                            outcome.record.cardId,
                            if (outcome.savedOnServer) {
                                AppL10nVm.uploadedToServerMsg(lang)
                            } else {
                                AppL10nVm.serverUnavailableSavedLocal(lang)
                            }
                        )
                    },
                    onFailure = { err ->
                        _syncState.value = CloudSyncState.Error(
                            err.localizedMessage ?: AppL10nVm.accountSyncError(lang)
                        )
                    }
                )
            } catch (e: Exception) {
                _syncState.value = CloudSyncState.Error(e.localizedMessage ?: AppL10nVm.serverError(lang))
            }
        }
    }

    fun pullAccountFromServer() {
        val lang = _language.value
        viewModelScope.launch {
            val card = studentIdCardData.value
            if (card.cardId.isBlank()) {
                _syncState.value = CloudSyncState.Error(AppL10nVm.cardIdNotFound(lang))
                return@launch
            }
            _syncState.value = CloudSyncState.Loading
            try {
                val res = cardAccountServerService.fetchLatestRemoteAccount(
                    rawCardId = card.cardId,
                    preferRemote = true
                )
                res.fold(
                    onSuccess = { outcome ->
                        applyServerAccountRecord(outcome.record, replaceEmptySchedule = outcome.loadedFromServer)
                        val activeLang = _language.value
                        _accountServerStatus.value = if (outcome.loadedFromServer) {
                            AppL10nVm.statusLoadedFromServer(activeLang)
                        } else {
                            AppL10nVm.statusLocalUpToDate(activeLang)
                        }
                        _syncState.value = CloudSyncState.Success(
                            outcome.record.cardId,
                            if (outcome.loadedFromServer) {
                                AppL10nVm.pulledFromServerMsg(activeLang)
                            } else {
                                AppL10nVm.localAlreadyUpToDate(activeLang)
                            }
                        )
                    },
                    onFailure = { err ->
                        _syncState.value = CloudSyncState.Error(
                            err.localizedMessage ?: AppL10nVm.pullFailedMsg(lang)
                        )
                    }
                )
            } catch (e: Exception) {
                _syncState.value = CloudSyncState.Error(e.localizedMessage ?: AppL10nVm.pullFailedMsg(lang))
            }
        }
    }

    fun createPasswordForCurrentAccount(newPassword: String) {
        val lang = _language.value
        if (newPassword.length < 6) {
            _authUiState.value = CardAuthUiState.Error(AppL10nAuth.errPasswordMin6(lang))
            return
        }
        viewModelScope.launch {
            _authUiState.value = CardAuthUiState.Loading(AppL10nVm.bindingPwdToServer(lang))
            try {
                val card = studentIdCardData.value
                val record = buildServerAccountRecord(
                    card = card,
                    passwordHash = PasswordCryptoHelper.hashPassword(newPassword)
                )
                val res = cardAccountServerService.registerOrUpdateAccount(record)
                res.fold(
                    onSuccess = { outcome ->
                        _accountServerStatus.value = if (outcome.savedOnServer) {
                            AppL10nVm.statusBoundToCloud(lang)
                        } else {
                            AppL10nVm.statusSavedLocally(lang)
                        }
                        _authUiState.value = CardAuthUiState.Success(
                            AppL10nVm.pwdSavedOnServer(card.cardId, lang)
                        )
                    },
                    onFailure = { err ->
                        _authUiState.value = CardAuthUiState.Error(
                            err.localizedMessage ?: AppL10nVm.saveError(lang)
                        )
                    }
                )
            } catch (e: Exception) {
                _authUiState.value = CardAuthUiState.Error(e.localizedMessage ?: AppL10nVm.saveError(lang))
            }
        }
    }

    fun changeAccountPassword(oldPassword: String, newPassword: String) {
        val lang = _language.value
        viewModelScope.launch {
            _authUiState.value = CardAuthUiState.Loading(AppL10nVm.updatingPwdOnServer(lang))
            val cardId = studentIdCardData.value.cardId
            val res = cardAccountServerService.changePassword(cardId, oldPassword, newPassword)
            res.fold(
                onSuccess = { outcome ->
                    _accountServerStatus.value = if (outcome.savedOnServer) {
                        AppL10nVm.statusBoundToCloud(lang)
                    } else {
                        AppL10nVm.statusSavedLocally(lang)
                    }
                    _authUiState.value = CardAuthUiState.Success(AppL10nVm.pwdChangedSuccess(lang))
                },
                onFailure = { err ->
                    _authUiState.value = CardAuthUiState.Error(
                        err.localizedMessage ?: AppL10nVm.pwdChangeFailed(lang)
                    )
                }
            )
        }
    }

    fun logoutCardAccount() {
        val card = studentIdCardData.value
        val existing = cardAccountServerService.getLocalAccountRecord(card.cardId)
        if (existing != null) {
            val snapName = _userName.value.trim()
            val snapSurname = _userSurname.value.trim()
            val snapRole = _userRole.value.name
            val snapGrade = _userGrade.value
            val snapCountry = _selectedCountry.value.code
            val snapShift = _activeShift.value.name
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val record = buildServerAccountRecord(
                        existing = existing,
                        card = card,
                        passwordHash = existing.passwordHash,
                        firstName = snapName,
                        surname = snapSurname,
                        roleName = snapRole,
                        grade = snapGrade,
                        countryCode = snapCountry,
                        schoolShiftName = snapShift
                    )
                    cardAccountServerService.registerOrUpdateAccount(record)
                } catch (_: Exception) {
                }
            }
        }
        prefs.edit().putBoolean("is_card_logged_in", false).apply()
        _isCardLoggedIn.value = false
        _preferLoginOnAuthScreen.value = true
        _authUiState.value = CardAuthUiState.Idle
        _activeTab.value = NavTab.TODAY
    }

    private fun _tabCoinBalanceForSync(): Int = tabCoinManager.balance.value

    private fun loadInitialCardLoggedIn(): Boolean {
        if (prefs.contains("is_card_logged_in")) {
            return prefs.getBoolean("is_card_logged_in", false)
        }
        val completedBefore = prefs.getBoolean("onboarding_completed", false)
        if (completedBefore) {
            prefs.edit().putBoolean("is_card_logged_in", true).apply()
            return true
        }
        return false
    }

    private fun computeInitialAccountServerStatus(lang: AppLanguage = _language.value): String {
        val cardId = prefs.getString("student_id_code", "") ?: ""
        val local = cardAccountServerService.getLocalAccountRecord(cardId)
        return when {
            local == null -> AppL10nVm.statusNotBound(lang)
            cardAccountServerService.isPendingServerSync(cardId) -> AppL10nVm.statusSavedLocally(lang)
            else -> AppL10nVm.statusBoundToCloud(lang)
        }
    }

    fun completeOnboarding() {
        _isOnboardingCompleted.value = true
        _isCardLoggedIn.value = true
        prefs.edit()
            .putBoolean("onboarding_completed", true)
            .putBoolean("is_card_logged_in", true)
            .apply()
    }

    fun resetOnboarding() {
        _isOnboardingCompleted.value = false
        _preferLoginOnAuthScreen.value = false
        _authUiState.value = CardAuthUiState.Idle
        prefs.edit().putBoolean("onboarding_completed", false).apply()
    }

    fun addTemplate(template: LessonTemplate) {
        viewModelScope.launch {
            repository.insertTemplate(template)
            scheduleAutoAccountSync()
        }
    }

    fun deleteTemplate(template: LessonTemplate) {
        viewModelScope.launch {
            repository.deleteTemplate(template)
            scheduleAutoAccountSync()
        }
    }

    fun populateDefaultTemplates(grade: Int) {
        val lang = _language.value
        val list = when {
            grade <= 4 -> listOf(
                LessonTemplate(subject = AppL10nOnboarding.subj("math", lang), type = "Урок", colorHex = "#4F46E5", iconName = "math"),
                LessonTemplate(subject = AppL10nOnboarding.subj("native_lang", lang), type = "Урок", colorHex = "#06B6D4", iconName = "book"),
                LessonTemplate(subject = AppL10nOnboarding.subj("reading", lang), type = "Урок", colorHex = "#10B981", iconName = "literature"),
                LessonTemplate(subject = AppL10nOnboarding.subj("world", lang), type = "Урок", colorHex = "#F59E0B", iconName = "geography"),
                LessonTemplate(subject = AppL10nOnboarding.subj("english", lang), type = "Урок", colorHex = "#8B5CF6", iconName = "language"),
                LessonTemplate(subject = AppL10nOnboarding.subj("pe", lang), type = "Урок", colorHex = "#EF4444", iconName = "sports"),
                LessonTemplate(subject = AppL10nOnboarding.subj("art", lang), type = "Урок", colorHex = "#EC4899", iconName = "art"),
                LessonTemplate(subject = AppL10nOnboarding.subj("music", lang), type = "Урок", colorHex = "#F97316", iconName = "music")
            )
            grade in 5..9 -> listOf(
                LessonTemplate(subject = AppL10nOnboarding.subj("algebra", lang), type = "Урок", colorHex = "#4F46E5", iconName = "math"),
                LessonTemplate(subject = AppL10nOnboarding.subj("geometry", lang), type = "Урок", colorHex = "#3B82F6", iconName = "math"),
                LessonTemplate(subject = AppL10nOnboarding.subj("native_lang", lang), type = "Урок", colorHex = "#06B6D4", iconName = "book"),
                LessonTemplate(subject = AppL10nOnboarding.subj("literature", lang), type = "Урок", colorHex = "#10B981", iconName = "literature"),
                LessonTemplate(subject = AppL10nOnboarding.subj("history", lang), type = "Урок", colorHex = "#F59E0B", iconName = "history"),
                LessonTemplate(subject = AppL10nOnboarding.subj("social", lang), type = "Урок", colorHex = "#6366F1", iconName = "book"),
                LessonTemplate(subject = AppL10nOnboarding.subj("geography", lang), type = "Урок", colorHex = "#14B8A6", iconName = "geography"),
                LessonTemplate(subject = AppL10nOnboarding.subj("biology", lang), type = "Урок", colorHex = "#84CC16", iconName = "biology"),
                LessonTemplate(subject = AppL10nOnboarding.subj("physics", lang), type = "Урок", colorHex = "#F97316", iconName = "physics"),
                LessonTemplate(subject = AppL10nOnboarding.subj("chemistry", lang), type = "Урок", colorHex = "#EC4899", iconName = "chemistry"),
                LessonTemplate(subject = AppL10nOnboarding.subj("cs", lang), type = "Урок", colorHex = "#8B5CF6", iconName = "computer"),
                LessonTemplate(subject = AppL10nOnboarding.subj("english", lang), type = "Урок", colorHex = "#6366F1", iconName = "language"),
                LessonTemplate(subject = AppL10nOnboarding.subj("pe", lang), type = "Урок", colorHex = "#EF4444", iconName = "sports")
            )
            else -> listOf(
                LessonTemplate(subject = AppL10nOnboarding.subj("calculus", lang), type = "Урок", colorHex = "#4F46E5", iconName = "math"),
                LessonTemplate(subject = AppL10nOnboarding.subj("geometry", lang), type = "Урок", colorHex = "#3B82F6", iconName = "math"),
                LessonTemplate(subject = AppL10nOnboarding.subj("native_lang", lang), type = "Урок", colorHex = "#06B6D4", iconName = "book"),
                LessonTemplate(subject = AppL10nOnboarding.subj("literature", lang), type = "Урок", colorHex = "#10B981", iconName = "literature"),
                LessonTemplate(subject = AppL10nOnboarding.subj("history", lang), type = "Урок", colorHex = "#F59E0B", iconName = "history"),
                LessonTemplate(subject = AppL10nOnboarding.subj("social", lang), type = "Урок", colorHex = "#6366F1", iconName = "book"),
                LessonTemplate(subject = AppL10nOnboarding.subj("physics", lang), type = "Урок", colorHex = "#F97316", iconName = "physics"),
                LessonTemplate(subject = AppL10nOnboarding.subj("chemistry", lang), type = "Урок", colorHex = "#EC4899", iconName = "chemistry"),
                LessonTemplate(subject = AppL10nOnboarding.subj("biology", lang), type = "Урок", colorHex = "#84CC16", iconName = "biology"),
                LessonTemplate(subject = AppL10nOnboarding.subj("cs", lang), type = "Урок", colorHex = "#8B5CF6", iconName = "computer"),
                LessonTemplate(subject = AppL10nOnboarding.subj("foreign", lang), type = "Урок", colorHex = "#6366F1", iconName = "language"),
                LessonTemplate(subject = AppL10nOnboarding.subj("pe", lang), type = "Урок", colorHex = "#EF4444", iconName = "sports")
            )
        }
        viewModelScope.launch {
            repository.insertTemplates(list)
            scheduleAutoAccountSync()
        }
    }

    fun dismissSyncState() {
        _syncState.value = CloudSyncState.Idle
    }

    private fun scheduleAutoAccountSync() {
        if (isApplyingRemoteState) return
        scheduleWorkerKvAutoSave()
        val cardId = studentIdCardData.value.cardId
        if (!_isCardLoggedIn.value || !cardAccountServerService.hasPasswordForCard(cardId)) return
        autoSyncJob?.cancel()
        autoSyncJob = viewModelScope.launch(Dispatchers.IO) {
            delay(1500)
            performAutoAccountSync()
        }
    }

    private fun scheduleWorkerKvAutoSave() {
        if (isApplyingRemoteState) return
        workerSaveJob?.cancel()
        workerSaveJob = viewModelScope.launch(Dispatchers.IO) {
            delay(1200)
            performWorkerKvSave()
        }
    }

    private suspend fun performWorkerKvSave() {
        try {
            val scopeKey = workerKvSyncClient.resolveScopeKey(studentIdCardData.value.cardId)
            val payload = buildFullSyncBundleJson()
            val nowMs = ServerClock.nowMs()
            val res = workerKvSyncClient.saveState(scopeKey, payload, nowMs)
            res.fold(
                onSuccess = { outcome ->
                    prefs.edit().putLong("worker_kv_updated_at_ms", outcome.updatedAtMs).apply()
                    showWorkerToast(AppL10nServices.workerSaved(_language.value), isError = false)
                },
                onFailure = { err ->
                    val msg = if (err is WorkerNotReadyException) {
                        AppL10nServices.workerNotReady(_language.value)
                    } else {
                        AppL10nServices.workerError(_language.value)
                    }
                    showWorkerToast(msg, isError = true)
                }
            )
        } catch (_: Exception) {
            showWorkerToast(AppL10nServices.workerError(_language.value), isError = true)
        }
    }

    private suspend fun loadFromWorkerKvOnStart() {
        try {
            val scopeKey = workerKvSyncClient.resolveScopeKey(studentIdCardData.value.cardId)
            val res = workerKvSyncClient.loadState(scopeKey)
            res.fold(
                onSuccess = { outcome ->
                    val localTs = prefs.getLong("worker_kv_updated_at_ms", 0L)
                    if (outcome.found && outcome.dataJson.isNotBlank() && outcome.updatedAtMs > localTs + 1500L) {
                        isApplyingRemoteState = true
                        try {
                            applyFullSyncBundleJson(outcome.dataJson, clearLessonsIfEmpty = false)
                            prefs.edit().putLong("worker_kv_updated_at_ms", outcome.updatedAtMs).apply()
                        } finally {
                            isApplyingRemoteState = false
                        }
                        showWorkerToast(AppL10nServices.workerLoaded(_language.value), isError = false)
                    }
                },
                onFailure = { err ->
                    val msg = if (err is WorkerNotReadyException) {
                        AppL10nServices.workerNotReady(_language.value)
                    } else {
                        AppL10nServices.workerError(_language.value)
                    }
                    showWorkerToast(msg, isError = true)
                }
            )
        } catch (_: Exception) {
            showWorkerToast(AppL10nServices.workerError(_language.value), isError = true)
        }
    }

    private fun showWorkerToast(message: String, isError: Boolean) {
        val now = System.currentTimeMillis()
        if (isError) {
            if (now - lastWorkerErrorToastMs < 30_000L) return
            lastWorkerErrorToastMs = now
        } else {
            if (now - lastWorkerSavedToastMs < 4_000L) return
            lastWorkerSavedToastMs = now
        }
        viewModelScope.launch(Dispatchers.Main) {
            Toast.makeText(getApplication(), message, Toast.LENGTH_SHORT).show()
        }
    }

    private suspend fun performAutoAccountSync() {
        val card = studentIdCardData.value
        val existing = cardAccountServerService.getLocalAccountRecord(card.cardId) ?: return
        try {
            val record = buildServerAccountRecord(
                existing = existing,
                card = card,
                passwordHash = existing.passwordHash
            )
            val res = cardAccountServerService.registerOrUpdateAccount(record)
            res.onSuccess { outcome ->
                val lang = _language.value
                _accountServerStatus.value = if (outcome.savedOnServer) {
                    AppL10nVm.statusBoundToCloud(lang)
                } else {
                    AppL10nVm.statusSavedLocally(lang)
                }
            }
        } catch (_: Exception) {
        }
    }

    private suspend fun buildServerAccountRecord(
        existing: ServerAccountRecord? = null,
        card: StudentIdCardData = studentIdCardData.value,
        passwordHash: String,
        firstName: String = _userName.value.trim(),
        surname: String = _userSurname.value.trim(),
        roleName: String = _userRole.value.name,
        grade: Int = _userGrade.value,
        countryCode: String = _selectedCountry.value.code,
        schoolShiftName: String = _activeShift.value.name,
        email: String = existing?.email.orEmpty(),
        emailVerified: Boolean = existing?.emailVerified ?: false,
        emailVerifiedAtMs: Long = existing?.emailVerifiedAtMs ?: 0L
    ): ServerAccountRecord {
        val lessons = repository.getLessonsSync()
        val templates = repository.getTemplatesSync()
        val scheduleJson = repository.exportToJson(lessons, templates)
        val templatesJson = repository.templatesToJsonArray(templates).toString()
        val purchasedSkinsJson = JSONArray().apply {
            _purchasedSkinIds.value.forEach { put(it) }
        }.toString()
        val tabCoinsStateJson = tabCoinManager.exportStateJson().toString()
        val streakStateJson = streakManager.exportStateJson().toString()
        val highlightsJson = neonHighlighterManager.exportJsonString()

        return ServerAccountRecord(
            cardId = card.cardId,
            cardNumber = card.cardNumber,
            firstName = firstName,
            surname = surname,
            createdDate = card.createdDate,
            roleName = roleName,
            grade = grade,
            countryCode = countryCode,
            schoolShiftName = schoolShiftName,
            passwordHash = passwordHash,
            scheduleJson = scheduleJson,
            tabCoins = _tabCoinBalanceForSync(),
            themeMode = _themeMode.value.name,
            activeSkinId = _currentSkin.value.id,
            purchasedSkinsJson = purchasedSkinsJson,
            tabCoinsStateJson = tabCoinsStateJson,
            streakStateJson = streakStateJson,
            templatesJson = templatesJson,
            highlightsJson = highlightsJson,
            languageCode = _language.value.code,
            serverObjectId = existing?.serverObjectId.orEmpty(),
            email = email,
            emailVerified = emailVerified,
            emailVerifiedAtMs = emailVerifiedAtMs,
            updatedAt = System.currentTimeMillis()
        )
    }

    private suspend fun applyServerAccountRecord(
        rec: ServerAccountRecord,
        replaceEmptySchedule: Boolean
    ) {
        isApplyingRemoteState = true
        try {
            studentIdCardManager.restoreAccountCard(
                cardId = rec.cardId,
                cardNumber = rec.cardNumber,
                createdDate = rec.createdDate,
                firstName = rec.firstName,
                surname = rec.surname
            )

            val restoredRole = try {
                UserRole.valueOf(rec.roleName)
            } catch (_: Exception) {
                UserRole.STUDENT
            }
            val restoredShift = try {
                SchoolShift.valueOf(rec.schoolShiftName)
            } catch (_: Exception) {
                SchoolShift.FIRST
            }

            _userName.value = rec.firstName
            _userSurname.value = rec.surname
            _userGrade.value = rec.grade
            _userRole.value = restoredRole
            prefs.edit()
                .putString("user_name", rec.firstName)
                .putString("user_surname", rec.surname)
                .putInt("user_grade", rec.grade)
                .putString("user_role", restoredRole.name)
                .apply()
            studentIdCardManager.refreshFromPrefs()

            val country = com.example.data.country.CountryHelper.getCountryByCode(rec.countryCode)
            _selectedCountry.value = country
            prefs.edit().putString("user_country", country.code).apply()
            streakManager.setSelectedCountryCode(country.code)

            _activeShift.value = restoredShift
            prefs.edit().putInt("school_shift_id", restoredShift.id).apply()

            if (rec.languageCode.isNotBlank()) {
                val lang = AppLanguage.fromCode(rec.languageCode)
                _language.value = lang
                prefs.edit().putString("app_language", lang.code).apply()
            }

            applyThemeAndSkinsFromStrings(
                themeModeName = rec.themeMode,
                activeSkinId = rec.activeSkinId,
                purchasedSkinsJson = rec.purchasedSkinsJson
            )

            if (rec.tabCoinsStateJson.isNotBlank()) {
                try {
                    tabCoinManager.importStateJson(JSONObject(rec.tabCoinsStateJson))
                } catch (_: Exception) {
                    tabCoinManager.syncBalanceFromServer(rec.tabCoins)
                }
            } else {
                tabCoinManager.syncBalanceFromServer(rec.tabCoins)
            }

            if (rec.scheduleJson.isNotBlank()) {
                val restoredLessons = repository.parseFromJson(rec.scheduleJson)
                repository.replaceAll(restoredLessons)
                val embeddedTemplates = repository.parseTemplatesFromJson(rec.scheduleJson)
                if (embeddedTemplates.isNotEmpty()) {
                    repository.replaceTemplates(embeddedTemplates)
                }
            } else if (replaceEmptySchedule) {
                repository.replaceAll(emptyList())
            }

            if (rec.templatesJson.isNotBlank() && rec.templatesJson != "[]") {
                try {
                    val parsedTemplates = repository.parseTemplatesArray(JSONArray(rec.templatesJson))
                    if (parsedTemplates.isNotEmpty() || replaceEmptySchedule) {
                        repository.replaceTemplates(parsedTemplates)
                    }
                } catch (_: Exception) {
                }
            } else if (replaceEmptySchedule && rec.scheduleJson.isBlank()) {
                repository.replaceTemplates(emptyList())
            }

            if (rec.highlightsJson.isNotBlank()) {
                neonHighlighterManager.importJsonString(rec.highlightsJson)
            }

            if (rec.streakStateJson.isNotBlank()) {
                try {
                    streakManager.importStateJson(JSONObject(rec.streakStateJson))
                } catch (_: Exception) {
                }
            }

            val todayIso = getTodayIsoDay()
            val refreshedToday = repository.getLessonsSync()
                .filter { it.dayOfWeek == todayIso }
                .sortedBy { it.startTime }
            val updatedStreak = streakManager.getStreakInfo(refreshedToday)
            _streakInfo.value = updatedStreak
            _allAchievements.value = streakManager.getAllAchievements(updatedStreak)
            onScheduleChanged(triggerAutoSync = false)
        } finally {
            isApplyingRemoteState = false
        }
    }

    private fun applyThemeAndSkinsFromStrings(
        themeModeName: String?,
        activeSkinId: String?,
        purchasedSkinsJson: String?
    ) {
        if (!themeModeName.isNullOrBlank()) {
            val mode = try {
                ThemeMode.valueOf(themeModeName)
            } catch (_: Exception) {
                ThemeMode.SYSTEM
            }
            _themeMode.value = mode
            prefs.edit().putString("theme_mode", mode.name).apply()
        }

        val skinSet = mutableSetOf(AppSkins.CLASSIC_INDIGO.id)
        if (!purchasedSkinsJson.isNullOrBlank()) {
            try {
                val arr = JSONArray(purchasedSkinsJson)
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i, "").trim()
                    if (item.isNotBlank()) skinSet.add(item)
                }
            } catch (_: Exception) {
            }
        }
        val activeSkin = if (!activeSkinId.isNullOrBlank()) {
            AppSkins.getSkinById(activeSkinId)
        } else {
            _currentSkin.value
        }
        skinSet.add(activeSkin.id)
        prefs.edit()
            .putStringSet("purchased_skin_ids", skinSet.toSet())
            .putString("active_skin_id", activeSkin.id)
            .apply()
        _purchasedSkinIds.value = skinSet.toSet()
        _currentSkin.value = activeSkin
        com.example.widget.BubblesCompactWidgetProvider.updateAllWidgets(getApplication())
    }

    private suspend fun buildFullSyncBundleJson(): String {
        val lessons = repository.getLessonsSync()
        val templates = repository.getTemplatesSync()
        return buildFullSyncBundleJsonSync(lessons, templates)
    }

    private fun buildFullSyncBundleJsonSync(
        lessons: List<Lesson>,
        templates: List<LessonTemplate>
    ): String {
        val lessonsRoot = JSONObject(repository.exportToJson(lessons, templates))
        return JSONObject().apply {
            put("app", "Tablics")
            put("bundleVersion", 2)
            put("timestamp", System.currentTimeMillis())
            put("lessons", lessonsRoot.optJSONArray("lessons") ?: JSONArray())
            put("templates", repository.templatesToJsonArray(templates))
            put("highlights", neonHighlighterManager.exportJsonString())
            put("themeMode", _themeMode.value.name)
            put("activeSkinId", _currentSkin.value.id)
            put("purchasedSkinIds", JSONArray().apply {
                _purchasedSkinIds.value.forEach { put(it) }
            })
            put("tabCoinsState", tabCoinManager.exportStateJson())
            put("tabCoins", tabCoinManager.balance.value)
            put("streakState", streakManager.exportStateJson())
            put("countryCode", _selectedCountry.value.code)
            put("schoolShift", _activeShift.value.name)
            put("languageCode", _language.value.code)
            put("schoolEvents", SchoolEvent.toJsonArray(_schoolEvents.value))
        }.toString()
    }

    fun mcpEndpointUrl(): String = mcpClient.mcpEndpointUrl()

    fun handleOAuthAppLink(uri: Uri?): Boolean {
        if (!OAuthAppLinkParser.isOAuthAppLink(uri)) return false
        when (val parsed = OAuthAppLinkParser.parseUri(uri)) {
            is OAuthParseResult.Invalid -> {
                clearEphemeralMcpPassword()
                _oauthConsentState.value = OAuthConsentUiState(
                    request = null,
                    rawAuthorizeUrl = null,
                    sessionRejected = true,
                    error = parsed.reason
                )
            }
            is OAuthParseResult.Valid -> {
                val req = parsed.request
                _oauthConsentState.value = OAuthConsentUiState(
                    request = req,
                    rawAuthorizeUrl = uri?.toString(),
                    clientName = "ChatGPT",
                    scopes = req.scopes,
                    isLoadingSession = true,
                    error = null
                )
                viewModelScope.launch {
                    val infoResult = oauthAuthorizeClient.fetchSessionInfo(req)
                    val current = _oauthConsentState.value
                    if (current?.request?.state != req.state || current.request.clientId != req.clientId) return@launch
                    infoResult.fold(
                        onSuccess = { info ->
                            val hasValidSession = !info.sessionId.isNullOrBlank() && !info.csrfToken.isNullOrBlank()
                            if (!hasValidSession) {
                                clearEphemeralMcpPassword()
                                _oauthConsentState.value = current.copy(
                                    clientName = info.clientName,
                                    scopes = info.scopes,
                                    sessionId = null,
                                    csrfToken = null,
                                    isLoadingSession = false,
                                    sessionRejected = true,
                                    error = "OAuth session is invalid or missing. Please restart authorization."
                                )
                            } else {
                                _oauthConsentState.value = current.copy(
                                    clientName = info.clientName,
                                    scopes = info.scopes,
                                    sessionId = info.sessionId,
                                    csrfToken = info.csrfToken,
                                    csrfFieldName = info.csrfFieldName,
                                    isLoadingSession = false,
                                    sessionRejected = false,
                                    error = null
                                )
                            }
                        },
                        onFailure = { err ->
                            clearEphemeralMcpPassword()
                            _oauthConsentState.value = current.copy(
                                isLoadingSession = false,
                                sessionRejected = true,
                                error = err.localizedMessage ?: "Authorization error"
                            )
                        }
                    )
                }
            }
        }
        return true
    }

    fun approveOAuthConsent(
        identifier: String,
        password: String,
        onRedirect: (String) -> Unit
    ) {
        val current = _oauthConsentState.value ?: return
        val req = current.request ?: return
        if (current.isSubmitting) return
        if (req.isExpired()) {
            clearEphemeralMcpPassword()
            _oauthConsentState.value = current.copy(sessionRejected = true, error = "Authorization session expired.")
            return
        }
        if (current.sessionId.isNullOrBlank() || current.csrfToken.isNullOrBlank()) {
            clearEphemeralMcpPassword()
            _oauthConsentState.value = current.copy(
                sessionRejected = true,
                error = "OAuth session is invalid or missing. Please restart authorization."
            )
            return
        }
        viewModelScope.launch {
            _oauthConsentState.value = current.copy(isSubmitting = true, error = null)
            when (
                val result = oauthAuthorizeClient.submitDecision(
                    request = req,
                    approve = true,
                    identifier = identifier,
                    password = password,
                    sessionId = current.sessionId,
                    csrfToken = current.csrfToken,
                    csrfFieldName = current.csrfFieldName
                )
            ) {
                is OAuthCallbackResult.Approved -> {
                    clearEphemeralMcpPassword()
                    _oauthConsentState.value = null
                    onRedirect(result.redirectUrl)
                }
                is OAuthCallbackResult.Denied -> {
                    clearEphemeralMcpPassword()
                    _oauthConsentState.value = null
                    onRedirect(result.redirectUrl)
                }
                is OAuthCallbackResult.Error -> {
                    _oauthConsentState.value = _oauthConsentState.value?.let { latest ->
                        val nextSessionId = result.updatedSessionId ?: latest.sessionId
                        val nextCsrfToken = result.updatedCsrfToken ?: latest.csrfToken
                        val sessionInvalid = nextSessionId.isNullOrBlank() ||
                            nextCsrfToken.isNullOrBlank() ||
                            result.httpCode == 400 ||
                            result.httpCode == 403
                        val canRetryWithPassword = result.httpCode == 401 && !sessionInvalid
                        if (!canRetryWithPassword) {
                            clearEphemeralMcpPassword()
                        }
                        latest.copy(
                            isSubmitting = false,
                            sessionId = nextSessionId,
                            csrfToken = nextCsrfToken,
                            csrfFieldName = result.updatedCsrfFieldName ?: latest.csrfFieldName,
                            sessionRejected = sessionInvalid,
                            error = result.message
                        )
                    }
                }
            }
        }
    }

    fun denyOAuthConsent(onRedirect: (String) -> Unit) {
        val current = _oauthConsentState.value ?: return
        val req = current.request
        if (req == null) {
            clearEphemeralMcpPassword()
            _oauthConsentState.value = null
            return
        }
        if (current.isSubmitting) return
        viewModelScope.launch {
            _oauthConsentState.value = current.copy(isSubmitting = true, error = null)
            val result = oauthAuthorizeClient.submitDecision(
                request = req,
                approve = false,
                sessionId = current.sessionId,
                csrfToken = current.csrfToken,
                csrfFieldName = current.csrfFieldName
            )
            clearEphemeralMcpPassword()
            _oauthConsentState.value = null
            val targetUrl = when (result) {
                is OAuthCallbackResult.Denied -> result.redirectUrl
                is OAuthCallbackResult.Approved -> result.redirectUrl
                is OAuthCallbackResult.Error -> OAuthAppLinkParser.buildDenyFallbackUrl(req)
            }
            onRedirect(targetUrl)
        }
    }

    fun dismissOAuthConsent() {
        clearEphemeralMcpPassword()
        _oauthConsentState.value = null
    }

    fun clearMcpTransientSecret() {
        _mcpUiState.value = _mcpUiState.value.copy(linkCode = null, directToken = null, error = null)
    }

    fun generateMcpLinkCode(password: String, label: String) {
        val cardId = studentIdCardData.value.cardId
        viewModelScope.launch {
            _mcpUiState.value = _mcpUiState.value.copy(isLoading = true, linkCode = null, directToken = null, error = null)
            val res = mcpClient.createLinkCode(cardId, password, label)
            res.fold(
                onSuccess = { code ->
                    _mcpUiState.value = _mcpUiState.value.copy(isLoading = false, linkCode = code, error = null)
                },
                onFailure = { err ->
                    clearEphemeralMcpPassword()
                    _mcpUiState.value = _mcpUiState.value.copy(isLoading = false, error = err.localizedMessage ?: "Error")
                }
            )
        }
    }

    fun generateMcpDirectToken(password: String, label: String) {
        val cardId = studentIdCardData.value.cardId
        viewModelScope.launch {
            _mcpUiState.value = _mcpUiState.value.copy(isLoading = true, linkCode = null, directToken = null, error = null)
            val res = mcpClient.createDirectToken(cardId, password, label)
            res.fold(
                onSuccess = { tok ->
                    _mcpUiState.value = _mcpUiState.value.copy(isLoading = false, directToken = tok, error = null)
                },
                onFailure = { err ->
                    clearEphemeralMcpPassword()
                    _mcpUiState.value = _mcpUiState.value.copy(isLoading = false, error = err.localizedMessage ?: "Error")
                }
            )
        }
    }

    fun loadMcpTokens(password: String) {
        val cardId = studentIdCardData.value.cardId
        viewModelScope.launch {
            _mcpUiState.value = _mcpUiState.value.copy(isLoading = true, error = null)
            val res = mcpClient.listTokens(cardId, password)
            res.fold(
                onSuccess = { list ->
                    if (list.isNotEmpty()) {
                        setEphemeralMcpPassword(password)
                    } else {
                        clearEphemeralMcpPassword()
                    }
                    _mcpUiState.value = _mcpUiState.value.copy(isLoading = false, tokens = list, sessionsLoaded = true, error = null)
                },
                onFailure = { err ->
                    clearEphemeralMcpPassword()
                    _mcpUiState.value = _mcpUiState.value.copy(isLoading = false, error = err.localizedMessage ?: "Error")
                }
            )
        }
    }

    fun revokeMcpTokenWithSession(tokenId: String?, revokeAll: Boolean) {
        val pwd = ephemeralMcpPassword
        if (pwd.isEmpty()) return
        revokeMcpToken(pwd, tokenId, revokeAll)
    }

    fun revokeMcpToken(password: String, tokenId: String?, revokeAll: Boolean) {
        val cardId = studentIdCardData.value.cardId
        viewModelScope.launch {
            _mcpUiState.value = _mcpUiState.value.copy(isLoading = true, error = null)
            val res = mcpClient.revokeTokens(cardId, password, tokenId = tokenId, revokeAll = revokeAll)
            res.fold(
                onSuccess = {
                    val refreshed = mcpClient.listTokens(cardId, password).getOrDefault(
                        if (revokeAll) emptyList() else _mcpUiState.value.tokens.filter { it.tokenId != tokenId }
                    )
                    if (revokeAll || refreshed.isEmpty()) {
                        clearEphemeralMcpPassword()
                    }
                    _mcpUiState.value = _mcpUiState.value.copy(isLoading = false, tokens = refreshed, sessionsLoaded = true, error = null)
                },
                onFailure = { err ->
                    clearEphemeralMcpPassword()
                    _mcpUiState.value = _mcpUiState.value.copy(isLoading = false, error = err.localizedMessage ?: "Error")
                }
            )
        }
    }

    fun addSchoolEvent(event: SchoolEvent) {
        val updated = (_schoolEvents.value + event)
            .sortedWith(compareBy({ it.date }, { it.startTime.ifBlank { "99:99" } }))
        saveLocalSchoolEvents(updated)
        scheduleAutoAccountSync()
    }

    fun deleteSchoolEvent(eventId: String) {
        val updated = _schoolEvents.value.filterNot { it.id == eventId }
        saveLocalSchoolEvents(updated)
        scheduleAutoAccountSync()
    }

    private fun loadLocalSchoolEvents(): List<SchoolEvent> = try {
        SchoolEvent.parseJsonArray(JSONArray(prefs.getString("school_events_json", "[]") ?: "[]"))
    } catch (_: Exception) {
        emptyList()
    }

    private fun saveLocalSchoolEvents(events: List<SchoolEvent>) {
        _schoolEvents.value = events
        prefs.edit().putString("school_events_json", SchoolEvent.toJsonArray(events).toString()).apply()
    }

    private suspend fun applyFullSyncBundleJson(
        rawJson: String,
        fallbackShiftName: String? = null,
        clearLessonsIfEmpty: Boolean = false
    ): Int {
        isApplyingRemoteState = true
        try {
            val outer = JSONObject(rawJson)
            val root = when {
                outer.has("bundle") -> outer.getJSONObject("bundle")
                outer.has("data") -> outer.getJSONObject("data")
                else -> outer
            }
            val rootStr = root.toString()

            val importedLessons = repository.parseFromJson(rootStr)
            if (importedLessons.isNotEmpty() || clearLessonsIfEmpty) {
                repository.replaceAll(importedLessons)
            }

            val templatesArr = root.optJSONArray("templates")
            if (templatesArr != null) {
                val parsedTemplates = repository.parseTemplatesArray(templatesArr)
                if (parsedTemplates.isNotEmpty() || clearLessonsIfEmpty) {
                    repository.replaceTemplates(parsedTemplates)
                }
            }

            val highlightsStr = root.optString("highlights", "")
            if (highlightsStr.isNotBlank()) {
                neonHighlighterManager.importJsonString(highlightsStr)
            }

            val purchasedSkinsArr = root.optJSONArray("purchasedSkinIds")
            applyThemeAndSkinsFromStrings(
                themeModeName = root.optString("themeMode", "").takeIf { it.isNotBlank() },
                activeSkinId = root.optString("activeSkinId", "").takeIf { it.isNotBlank() },
                purchasedSkinsJson = purchasedSkinsArr?.toString()
            )

            val coinsObj = root.optJSONObject("tabCoinsState")
            if (coinsObj != null) {
                tabCoinManager.importStateJson(coinsObj)
            } else if (root.has("tabCoins")) {
                tabCoinManager.syncBalanceFromServer(root.optInt("tabCoins", tabCoinManager.balance.value))
            }

            val countryCode = root.optString("countryCode", "").takeIf { it.isNotBlank() }
            if (countryCode != null) {
                val country = com.example.data.country.CountryHelper.getCountryByCode(countryCode)
                _selectedCountry.value = country
                prefs.edit().putString("user_country", country.code).apply()
                streakManager.setSelectedCountryCode(country.code)
            }

            val shiftName = root.optString("schoolShift", "").ifBlank { fallbackShiftName.orEmpty() }
            if (shiftName.isNotBlank()) {
                try {
                    val shift = SchoolShift.valueOf(shiftName)
                    _activeShift.value = shift
                    prefs.edit().putInt("school_shift_id", shift.id).apply()
                } catch (_: Exception) {
                }
            }

            val langCode = root.optString("languageCode", "")
            if (langCode.isNotBlank()) {
                val lang = AppLanguage.fromCode(langCode)
                _language.value = lang
                prefs.edit().putString("app_language", lang.code).apply()
            }

            val streakObj = root.optJSONObject("streakState")
            if (streakObj != null) {
                streakManager.importStateJson(streakObj)
            }

            if (root.has("schoolEvents")) {
                saveLocalSchoolEvents(SchoolEvent.parseJsonArray(root.optJSONArray("schoolEvents")))
            }

            val todayIso = getTodayIsoDay()
            val refreshedToday = repository.getLessonsSync()
                .filter { it.dayOfWeek == todayIso }
                .sortedBy { it.startTime }
            val updatedStreak = streakManager.getStreakInfo(refreshedToday)
            _streakInfo.value = updatedStreak
            _allAchievements.value = streakManager.getAllAchievements(updatedStreak)
            onScheduleChanged(triggerAutoSync = false)
            return importedLessons.size
        } finally {
            isApplyingRemoteState = false
        }
    }

    private fun onScheduleChanged(triggerAutoSync: Boolean = true) {
        viewModelScope.launch {
            val lessons = repository.getLessonsSync()
            NotificationHelper.rescheduleAllAlarms(
                getApplication(),
                lessons,
                _remindersOffset.value,
                _notificationsEnabled.value
            )
            LessonLiveTimerHelper.scheduleLessonLiveAlarms(
                getApplication(),
                lessons,
                true
            )
            LessonLiveTimerHelper.syncLiveTimer(
                getApplication(),
                lessons,
                true
            )
            TablicsWidgetProvider.updateAllWidgets(getApplication())
        }
        if (triggerAutoSync) {
            scheduleAutoAccountSync()
        }
    }

    private fun loadThemeMode(): ThemeMode {
        val saved = prefs.getString("theme_mode", ThemeMode.SYSTEM.name)
        return try {
            ThemeMode.valueOf(saved ?: ThemeMode.SYSTEM.name)
        } catch (_: Exception) {
            ThemeMode.SYSTEM
        }
    }


    override fun onCleared() {
        clearEphemeralMcpPassword()
        super.onCleared()
    }

    companion object {
        fun getTodayIsoDay(): Int {
            val cal = Calendar.getInstance()
            return when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 1
                Calendar.TUESDAY -> 2
                Calendar.WEDNESDAY -> 3
                Calendar.THURSDAY -> 4
                Calendar.FRIDAY -> 5
                Calendar.SATURDAY -> 6
                Calendar.SUNDAY -> 7
                else -> 1
            }
        }

        fun getCurrentMinutes(): Int {
            val cal = Calendar.getInstance()
            return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        }

        fun parseMinutes(timeStr: String): Int {
            val parts = timeStr.split(":")
            val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
            val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
            return h * 60 + m
        }
    }
}
