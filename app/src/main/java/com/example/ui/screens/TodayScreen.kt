package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.data.Lesson
import com.example.data.weather.WeatherUiState
import com.example.ui.NavTab
import com.example.ui.ScheduleViewModel
import com.example.ui.components.AuroraGreetingBanner
import com.example.ui.components.CityPickerDialog
import com.example.ui.components.LessonCard
import com.example.ui.components.MascotEmotion
import com.example.ui.components.MascotSpeechBubble
import com.example.ui.components.SmartSearchHexAssistantPanel
import com.example.ui.components.StreaksAchievementsDialog
import com.example.ui.components.TabCoinDialog
import com.example.ui.components.TablicsMascot
import com.example.ui.components.UnifiedSmartSearchBar
import com.example.ui.components.nextSequentialEmotion
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.bubbleGlow
import com.example.ui.theme.bubbleGlowBorder

import com.example.ui.localization.AppL10nCore
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import androidx.compose.material.icons.filled.Settings
import kotlin.math.hypot

@Composable
fun TodayScreen(
    viewModel: ScheduleViewModel,
    onEditLesson: (Lesson) -> Unit,
    onAddLesson: () -> Unit,
    onScanSchedule: () -> Unit = {},
    mascotFrameTick: Int = 0,
    mascotEmotion: MascotEmotion = MascotEmotion.NEUTRAL,
    onMascotEmotionChange: (MascotEmotion) -> Unit = {},
    isMascotHiddenByGlobalOverlay: Boolean = false,
    returnToHomeSignal: Int = 0,
    onSeatPositionChanged: (Offset?) -> Unit = {},
    onOpenIdCard: () -> Unit = {},
    isIdCardExpanded: Boolean = false,
    modifier: Modifier = Modifier
) {
    val todayLessons by viewModel.todayLessons.collectAsState()
    val allLessons by viewModel.allLessons.collectAsState()
    val streakInfo by viewModel.streakInfo.collectAsState()
    val nowMinutes by viewModel.currentMinutesFromMidnight.collectAsState()
    val currentHour by viewModel.currentHour.collectAsState()
    val language by viewModel.language.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isSmartHexPanelVisible by viewModel.isSmartHexPanelVisible.collectAsState()
    val smartBarAiReply by viewModel.smartBarAiReply.collectAsState()
    val isAiThinking by viewModel.isAiThinking.collectAsState()
    val mascotSpeech by viewModel.mascotSpeech.collectAsState()
    val tabCoinBalance by viewModel.tabCoinBalance.collectAsState()
    val weatherState by viewModel.weatherState.collectAsState()
    val citySearchResults by viewModel.citySearchResults.collectAsState()
    val isSearchingCity by viewModel.isSearchingCity.collectAsState()

    var showSkinShopDialog by remember { mutableStateOf(false) }
    var showTabCoinDialog by remember { mutableStateOf(false) }
    var showStreaksDialog by remember { mutableStateOf(false) }
    var showCityPickerDialog by remember { mutableStateOf(false) }
    var homeworkLessonToEdit by remember { mutableStateOf<Lesson?>(null) }
    var bookSubjectToView by remember { mutableStateOf<String?>(null) }

    if (showCityPickerDialog) {
        CityPickerDialog(
            hasLocationPermission = viewModel.weatherRepository.hasLocationPermission(),
            searchResults = citySearchResults,
            isSearching = isSearchingCity,
            onSearchQueryChange = { viewModel.searchWeatherCities(it) },
            onSelectCity = { viewModel.selectManualCity(it) },
            onUseGeolocation = { viewModel.onLocationPermissionGranted() },
            onDismiss = { showCityPickerDialog = false },
            language = language
        )
    }

    if (bookSubjectToView != null) {
        com.example.ui.components.SubjectBookDialog(
            subject = bookSubjectToView!!,
            bookManager = viewModel.subjectBookManager,
            onDismiss = { bookSubjectToView = null }
        )
    }

    if (homeworkLessonToEdit != null) {
        com.example.ui.components.HomeworkDialog(
            lesson = homeworkLessonToEdit!!,
            language = language,
            onSaveHomework = { text, isDone, isControl, topic ->
                viewModel.updateLessonHomework(homeworkLessonToEdit!!.id, text, isDone, isControl, topic)
                homeworkLessonToEdit = null
            },
            onDismiss = { homeworkLessonToEdit = null }
        )
    }

    if (showStreaksDialog) {
        StreaksAchievementsDialog(
            viewModel = viewModel,
            language = language,
            onDismiss = { showStreaksDialog = false }
        )
    }

    if (showTabCoinDialog) {
        TabCoinDialog(
            viewModel = viewModel,
            language = language,
            onOpenSkinShop = {
                showTabCoinDialog = false
                showSkinShopDialog = true
            },
            onDismiss = { showTabCoinDialog = false }
        )
    }

    if (showSkinShopDialog) {
        com.example.ui.components.SkinShopDialog(
            viewModel = viewModel,
            onDismiss = { showSkinShopDialog = false }
        )
    }

    androidx.compose.runtime.LaunchedEffect(nowMinutes, todayLessons.size) {
        viewModel.autoCompleteEndedLessons()
    }

    // Filter lessons based on search query (memoized for low-end device performance)
    val filteredLessons = remember(todayLessons, searchQuery) {
        if (searchQuery.isBlank()) {
            todayLessons
        } else {
            todayLessons.filter {
                it.subject.contains(searchQuery, ignoreCase = true) ||
                    it.teacher.contains(searchQuery, ignoreCase = true) ||
                    it.homework.contains(searchQuery, ignoreCase = true) ||
                    it.note.contains(searchQuery, ignoreCase = true) ||
                    it.classroom.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    val todayIso = ScheduleViewModel.getTodayIsoDay()
    val otherDayMatches = remember(allLessons, searchQuery, todayIso) {
        if (searchQuery.isBlank()) {
            emptyList()
        } else {
            allLessons.filter {
                it.dayOfWeek != todayIso && (
                    it.subject.contains(searchQuery, ignoreCase = true) ||
                        it.teacher.contains(searchQuery, ignoreCase = true) ||
                        it.homework.contains(searchQuery, ignoreCase = true) ||
                        it.note.contains(searchQuery, ignoreCase = true) ||
                        it.classroom.contains(searchQuery, ignoreCase = true)
                    )
            }.sortedWith(compareBy({ it.dayOfWeek }, { it.startTime })).take(8)
        }
    }

    var currentLesson: Lesson? = null
    var nextLesson: Lesson? = null
    var minutesToNext = 0
    var minutesLeftInCurrent = 0

    for (lesson in todayLessons) {
        val startM = ScheduleViewModel.parseMinutes(lesson.startTime)
        val endM = ScheduleViewModel.parseMinutes(lesson.endTime)

        if (nowMinutes in startM..endM) {
            currentLesson = lesson
            minutesLeftInCurrent = endM - nowMinutes
            break
        } else if (startM > nowMinutes && nextLesson == null) {
            nextLesson = lesson
            minutesToNext = startM - nowMinutes
        }
    }

    val completedCount = todayLessons.count { it.isCompleted }
    val totalCount = todayLessons.size
    val progress = if (totalCount > 0) completedCount.toFloat() / totalCount else 0f

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var mascotJumpFrame by remember { mutableIntStateOf(0) }
    var isBeingDragged by remember { mutableStateOf(false) }
    var hasCustomPosition by remember { mutableStateOf(false) }
    var customPositionPx by remember { mutableStateOf(Offset.Zero) }
    var rootOffsetInRoot by remember { mutableStateOf(Offset.Zero) }
    var seatOffsetInRoot by remember { mutableStateOf(Offset.Zero) }
    var isSeatPositioned by remember { mutableStateOf(false) }

    LaunchedEffect(mascotFrameTick) {
        if (mascotJumpFrame > 0) {
            mascotJumpFrame = if (mascotJumpFrame >= 10) 0 else mascotJumpFrame + 1
        }
    }

    LaunchedEffect(returnToHomeSignal) {
        if (returnToHomeSignal > 0) {
            hasCustomPosition = false
            mascotJumpFrame = 1
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onSeatPositionChanged(null)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { rootOffsetInRoot = it.positionInRoot() }
    ) {
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }
        val containerWidthDp = maxWidth
        val mascotSizeDp = 104.dp
        val mascotSizePx = with(density) { mascotSizeDp.toPx() }

        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("today_screen_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val hasAttendedToday = (todayLessons.isNotEmpty() && todayLessons.any { it.isCompleted }) || streakInfo.isTodayPerfect
                        val capsuleBg = if (hasAttendedToday) Color(0xFFF2C479) else Color(0xFFE5E7EB)
                        val fireColor = if (hasAttendedToday) Color(0xFFEA580C) else Color(0xFF9CA3AF)
                        val streakTextColor = if (hasAttendedToday) Color(0xFFC2410C) else Color(0xFF6B7280)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                    // Compact Settings Bubble on the left (no duplicate greeting)
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        border = bubbleGlowBorder(alpha = 0.3f),
                        modifier = Modifier
                            .size(40.dp)
                            .bubbleGlow(shape = CircleShape, elevation = 6.dp, glowAlpha = 0.18f)
                            .clip(CircleShape)
                            .clickable { viewModel.selectTab(NavTab.SETTINGS) }
                            .testTag("today_settings_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = Strings.tabSettings(language),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // TabCoins Capsule (слева капсулы ударного режима) -> Opens TabCoins Wallet & Shop
                        Surface(
                            shape = BubbleShapes.Pill,
                            color = Color(0xFFFEF3C7),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFDE68A)),
                            modifier = Modifier
                                .bubbleGlow(shape = BubbleShapes.Pill, glowColor = Color(0xFFF59E0B), elevation = 6.dp, glowAlpha = 0.22f)
                                .clip(BubbleShapes.Pill)
                                .clickable { showTabCoinDialog = true }
                                .testTag("today_tabcoin_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_tabcoin),
                                    contentDescription = "TabCoins",
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "$tabCoinBalance",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp,
                                    color = Color(0xFF92400E)
                                )
                            }
                        }

                        // Streak Capsule (#f2c479 when active / light gray when inactive)
                        Surface(
                            shape = BubbleShapes.Pill,
                            color = capsuleBg,
                            modifier = Modifier
                                .bubbleGlow(shape = BubbleShapes.Pill, glowColor = fireColor, elevation = 6.dp, glowAlpha = 0.20f)
                                .clip(BubbleShapes.Pill)
                                .clickable { showStreaksDialog = true }
                                .testTag("today_streak_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = AppL10nCore.streakModeTitle(language),
                                    tint = fireColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${streakInfo.currentDayStreak}",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp,
                                    color = streakTextColor
                                )
                            }
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    com.example.ui.components.StudentIdCardPeekStrip(
                        onTap = onOpenIdCard,
                        isHidden = isIdCardExpanded,
                        language = language,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 136.dp, start = 18.dp, end = 18.dp)
                            .zIndex(1f)
                    )
                    AuroraGreetingBanner(
                        currentHour = currentHour,
                        language = language,
                        weatherState = weatherState,
                        onWeatherClick = { showCityPickerDialog = true },
                        modifier = Modifier.zIndex(2f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Strings.todaySchedule(language),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }



        // Perfect Day Celebration Card
        if (streakInfo.isTodayPerfect && totalCount > 0) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bubbleGlow(glowColor = Color(0xFF10B981), elevation = 8.dp, glowAlpha = 0.2f)
                        .clip(BubbleShapes.Card)
                        .clickable { showStreaksDialog = true }
                        .testTag("perfect_day_celebration_card"),
                    shape = BubbleShapes.Card,
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)),
                    border = bubbleGlowBorder(glowColor = Color(0xFF10B981), alpha = 0.35f)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF10B981),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppL10nCore.allTodayAttended(language),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(0xFF065F46)
                            )
                            Text(
                                text = AppL10nCore.streakContinuesOpenAchievements(streakInfo.currentDayStreak, language),
                                fontSize = 11.sp,
                                color = Color(0xFF047857)
                            )
                        }
                    }
                }
            }
        }

        // Hero Card
        item {
            HeroStatusCard(
                currentLesson = currentLesson,
                minutesLeftInCurrent = minutesLeftInCurrent,
                nextLesson = nextLesson,
                minutesToNext = minutesToNext,
                todayTotalLessons = totalCount,
                language = language
            )
        }

        // Unified Smart Search + Hex AI + Voice + Mascot's Home Seat right beside it
        item {
            DisposableEffect(Unit) {
                onDispose {
                    isSeatPositioned = false
                    onSeatPositionChanged(null)
                }
            }
            val maxAllowedSearchWidth = (containerWidthDp - 32.dp - mascotSizeDp - 10.dp).coerceAtLeast(156.dp)
            val searchCapsuleWidth = maxAllowedSearchWidth.coerceAtMost(320.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UnifiedSmartSearchBar(
                    query = searchQuery,
                    language = language,
                    isAiModeActive = isSmartHexPanelVisible || isAiThinking,
                    onQueryChange = { viewModel.setSearchQuery(it) },
                    onSubmitQuery = { queryText, isVoice ->
                        viewModel.submitSmartBarQuery(queryText, isVoice)
                    },
                    onToggleHexPanel = { viewModel.toggleSmartHexPanel() },
                    modifier = Modifier.width(searchCapsuleWidth)
                )

                // Mascot home seat right beside the search capsule
                Box(
                    modifier = Modifier
                        .size(mascotSizeDp)
                        .onGloballyPositioned {
                            val pos = it.positionInRoot()
                            seatOffsetInRoot = pos
                            isSeatPositioned = true
                            onSeatPositionChanged(pos)
                        }
                )
            }
        }

        // Expandable Hex AI smart search panel
        item {
            SmartSearchHexAssistantPanel(
                visible = isSmartHexPanelVisible,
                isThinking = isAiThinking,
                latestReply = smartBarAiReply,
                language = language,
                onOpenFullChat = {
                    viewModel.dismissSmartHexPanel()
                    viewModel.selectTab(NavTab.AI_ASSISTANT)
                },
                onNavigateToSchedule = {
                    viewModel.dismissSmartHexPanel()
                    viewModel.selectTab(NavTab.SCHEDULE)
                },
                onDismiss = { viewModel.dismissSmartHexPanel() }
            )
        }

        // Cross-day week search matches when filtering from Unified Smart Search
        if (searchQuery.isNotBlank() && otherDayMatches.isNotEmpty()) {
            item {
                Card(
                    shape = BubbleShapes.Card,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = bubbleGlowBorder(alpha = 0.25f),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bubbleGlow(shape = BubbleShapes.Card, elevation = 6.dp, glowAlpha = 0.12f)
                        .testTag("week_search_matches_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = AppL10nCore.foundThisWeek(otherDayMatches.size, language),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        otherDayMatches.forEach { match ->
                            Surface(
                                shape = BubbleShapes.Pill,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(BubbleShapes.Pill)
                                    .clickable {
                                        viewModel.selectDay(match.dayOfWeek)
                                        viewModel.selectTab(NavTab.SCHEDULE)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = match.subject,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (match.homework.isNotBlank()) {
                                            Text(
                                                text = match.homework,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${Strings.dayName(match.dayOfWeek, language)} • ${match.startTime}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Day Progress section
        if (totalCount > 0) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bubbleGlow(elevation = 6.dp, glowAlpha = 0.14f)
                        .clip(BubbleShapes.Card),
                    shape = BubbleShapes.Card,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = bubbleGlowBorder(alpha = 0.25f),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = Strings.dayProgress(language),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = Strings.completedOf(completedCount, totalCount, language),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(BubbleShapes.Pill),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }
        }

        // Control Works Mention / Alert Banner for Today
        val todayControlWorks = todayLessons.filter { it.isControlWork }
        if (todayControlWorks.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bubbleGlow(glowColor = Color(0xFFDC2626), elevation = 8.dp, glowAlpha = 0.18f)
                        .clip(BubbleShapes.Card)
                        .testTag("today_control_works_banner"),
                    shape = BubbleShapes.Card,
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, Color(0xFFFCA5A5)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFDC2626),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppL10nCore.testTodayBanner(language),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF991B1B)
                            )
                            Text(
                                text = todayControlWorks.joinToString(" • ") { cw ->
                                    if (cw.controlWorkTopic.isNotBlank()) "${cw.subject}: ${cw.controlWorkTopic}" else cw.subject
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFB91C1C)
                            )
                        }
                    }
                }
            }
        }

        // Header for lessons list
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${Strings.tabToday(language)} (${filteredLessons.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (todayLessons.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onAddLesson,
                        shape = BubbleShapes.Pill,
                        modifier = Modifier.testTag("today_quick_add_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(Strings.addLesson(language), fontSize = 12.sp)
                    }
                }
            }
        }

        // Empty state
        if (filteredLessons.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .bubbleGlow(shape = BubbleShapes.Card, elevation = 8.dp, glowAlpha = 0.14f)
                        .clip(BubbleShapes.Card),
                    shape = BubbleShapes.Card,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = bubbleGlowBorder(alpha = 0.28f),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(60.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (searchQuery.isNotBlank()) AppL10nCore.nothingFound(language) else Strings.noClassesToday(language),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (searchQuery.isNotBlank()) AppL10nCore.tryAnotherQuery(language) else Strings.noClassesTodaySub(language),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        } else {
            items(filteredLessons, key = { it.id }) { lesson ->
                val isCurrent = currentLesson?.id == lesson.id
                val isNext = nextLesson?.id == lesson.id

                LessonCard(
                    lesson = lesson,
                    isCurrent = isCurrent,
                    isNext = isNext,
                    isNotesLocked = false,
                    language = language,
                    bookManager = viewModel.subjectBookManager,
                    onOpenBookDialog = { bookSubjectToView = it },
                    onToggleCompleted = { viewModel.toggleLessonCompleted(lesson) },
                    onToggleHomeworkDone = { viewModel.toggleHomeworkDone(lesson) },
                    onOpenHomework = { homeworkLessonToEdit = lesson },
                    onRequestUnlock = {},
                    onEdit = { onEditLesson(lesson) },
                    onDelete = { viewModel.deleteLesson(lesson) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(60.dp))
        }
            }

            val homeSeatOffset = seatOffsetInRoot - rootOffsetInRoot
            val latestHomeSeat by rememberUpdatedState(homeSeatOffset)
            val latestEmotion by rememberUpdatedState(mascotEmotion)
            var lastMascotTapMs by remember { mutableLongStateOf(0L) }
            var bubbleSizePx by remember { mutableStateOf(IntSize.Zero) }

            if (!isMascotHiddenByGlobalOverlay && (isSeatPositioned || hasCustomPosition)) {
                val drawPos = if (hasCustomPosition) {
                    Offset(
                        x = customPositionPx.x.coerceIn(0f, (containerWidthPx - mascotSizePx).coerceAtLeast(0f)),
                        y = customPositionPx.y.coerceIn(0f, (containerHeightPx - mascotSizePx).coerceAtLeast(0f))
                    )
                } else {
                    homeSeatOffset
                }

                val effectiveMascotEmotion = mascotSpeech?.emotion ?: mascotEmotion

                Box(
                    modifier = Modifier
                        .zIndex(18f)
                        .size(mascotSizeDp)
                        .graphicsLayer {
                            translationX = drawPos.x
                            translationY = drawPos.y
                        }
                        .pointerInput(containerWidthPx, containerHeightPx) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val touchSlop = viewConfiguration.touchSlop
                                val startPos = if (hasCustomPosition) customPositionPx else latestHomeSeat
                                var currentPos = startPos
                                var totalMoved = 0f
                                var isDragging = false

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        change.consume()
                                        if (!isDragging && totalMoved < touchSlop) {
                                            val nowTap = System.currentTimeMillis()
                                            if (nowTap - lastMascotTapMs <= 360L) {
                                                viewModel.speakRandomMascotPhrase()
                                                lastMascotTapMs = 0L
                                            } else {
                                                lastMascotTapMs = nowTap
                                                onMascotEmotionChange(nextSequentialEmotion(latestEmotion))
                                            }
                                            mascotJumpFrame = 1
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        } else if (isDragging) {
                                            isBeingDragged = false
                                            val home = latestHomeSeat
                                            val distToHome = hypot(
                                                (customPositionPx.x - home.x).toDouble(),
                                                (customPositionPx.y - home.y).toDouble()
                                            )
                                            if (distToHome < mascotSizePx * 0.45) {
                                                hasCustomPosition = false
                                            }
                                        }
                                        break
                                    }

                                    val delta = change.positionChange()
                                    if (delta != Offset.Zero) {
                                        change.consume()
                                        totalMoved += hypot(delta.x.toDouble(), delta.y.toDouble()).toFloat()
                                        if (totalMoved > touchSlop) {
                                            isDragging = true
                                            isBeingDragged = true
                                            hasCustomPosition = true
                                            val maxX = (containerWidthPx - mascotSizePx).coerceAtLeast(0f)
                                            val maxY = (containerHeightPx - mascotSizePx).coerceAtLeast(0f)
                                            val nextX = (currentPos.x + delta.x).coerceIn(0f, maxX)
                                            val nextY = (currentPos.y + delta.y).coerceIn(0f, maxY)
                                            currentPos = Offset(nextX, nextY)
                                            customPositionPx = currentPos
                                        }
                                    }
                                }
                                isBeingDragged = false
                            }
                        }
                ) {
                    TablicsMascot(
                        emotion = effectiveMascotEmotion,
                        frameTick = mascotFrameTick,
                        size = mascotSizeDp,
                        jumpProgress = mascotJumpFrame / 10f,
                        isBeingDragged = isBeingDragged,
                        isSpeaking = mascotSpeech != null,
                        language = language
                    )
                }

                val defaultBubbleW = with(density) { 200.dp.toPx() }
                val defaultBubbleH = with(density) { 86.dp.toPx() }
                val bw = if (bubbleSizePx.width > 0) bubbleSizePx.width.toFloat() else defaultBubbleW
                val bh = if (bubbleSizePx.height > 0) bubbleSizePx.height.toFloat() else defaultBubbleH
                val marginPx = with(density) { 8.dp.toPx() }
                val gapPx = with(density) { 4.dp.toPx() }
                val bubbleX = (drawPos.x + mascotSizePx * 0.72f - bw)
                    .coerceIn(marginPx, (containerWidthPx - bw - marginPx).coerceAtLeast(marginPx))
                val preferredAboveY = drawPos.y - bh + gapPx
                val bubbleY = if (preferredAboveY >= marginPx) {
                    preferredAboveY
                } else {
                    (drawPos.y + mascotSizePx + gapPx)
                        .coerceAtMost((containerHeightPx - bh - marginPx).coerceAtLeast(marginPx))
                }

                MascotSpeechBubble(
                    speech = mascotSpeech,
                    onDismiss = { viewModel.dismissMascotSpeech() },
                    modifier = Modifier
                        .zIndex(20f)
                        .onSizeChanged { bubbleSizePx = it }
                        .graphicsLayer {
                            translationX = bubbleX
                            translationY = bubbleY
                        }
                )
            }
        }
    }
}

@Composable
fun HeroStatusCard(
    currentLesson: Lesson?,
    minutesLeftInCurrent: Int,
    nextLesson: Lesson?,
    minutesToNext: Int,
    todayTotalLessons: Int,
    language: AppLanguage
) {
    val gradientBrush = remember(currentLesson != null, nextLesson != null, todayTotalLessons > 0) {
        when {
            currentLesson != null -> Brush.linearGradient(
                colors = listOf(Color(0xFF4F46E5), Color(0xFF06B6D4))
            )
            nextLesson != null -> Brush.linearGradient(
                colors = listOf(Color(0xFF312E81), Color(0xFF4338CA))
            )
            todayTotalLessons > 0 -> Brush.linearGradient(
                colors = listOf(Color(0xFF065F46), Color(0xFF047857))
            )
            else -> Brush.linearGradient(
                colors = listOf(Color(0xFF1E1B4B), Color(0xFF312E81))
            )
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .bubbleGlow(shape = BubbleShapes.Card, elevation = 10.dp, glowAlpha = 0.24f)
            .testTag("today_hero_card"),
        shape = BubbleShapes.Card,
        border = bubbleGlowBorder(glowColor = Color.White, width = 1.dp, alpha = 0.35f),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradientBrush)
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            when {
                currentLesson != null -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Surface(
                                shape = BubbleShapes.Pill,
                                color = Color.White.copy(alpha = 0.25f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Timer,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = Strings.inProgress(language),
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = currentLesson.subject,
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${currentLesson.startTime} - ${currentLesson.endTime}",
                                color = Color.White.copy(alpha = 0.95f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = Strings.timeLeft(minutesLeftInCurrent, language),
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                nextLesson != null -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Surface(
                                shape = BubbleShapes.Pill,
                                color = Color.White.copy(alpha = 0.2f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.HourglassTop,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = Strings.nextIn(minutesToNext, language),
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = nextLesson.subject,
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${nextLesson.startTime} - ${nextLesson.endTime}",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                todayTotalLessons > 0 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = Strings.allCompleted(language),
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = Color(0xFFFDE047),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = Strings.noClassesToday(language),
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
