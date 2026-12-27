package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.Lesson
import com.example.ui.components.AddEditLessonDialog
import com.example.ui.components.CornerPeekingMascotOverlay
import com.example.ui.components.CsvBackupDialog
import com.example.ui.components.MASCOT_FPS_DELAY_MS
import com.example.ui.components.MascotCorner
import com.example.ui.components.MascotEmotion
import com.example.ui.components.NfcReceivedDialog
import com.example.ui.components.StudentIdCardFullscreenOverlay
import com.example.ui.localization.Strings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.classroom.ClassViewModel
import com.example.ui.classroom.DiscordCallStageOverlay
import com.example.ui.classroom.DiscordMinimizedCallBanner
import com.example.ui.classroom.MyClassScreen
import com.example.ui.components.TabletLeftDock
import com.example.data.mcp.OAuthBrowserLauncher
import com.example.ui.localization.AppL10nMcp
import com.example.ui.screens.HomeworkScreen
import com.example.ui.screens.OAuthConsentScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SyncSettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.WeekOverviewScreen
import com.example.ui.screens.ChatGptScreen
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TablicsApp(
    viewModel: ScheduleViewModel,
    modifier: Modifier = Modifier
) {
    val isOnboardingCompleted by viewModel.isOnboardingCompleted.collectAsState()
    val isCardLoggedIn by viewModel.isCardLoggedIn.collectAsState()
    val preferLoginOnAuthScreen by viewModel.preferLoginOnAuthScreen.collectAsState()
    val activeTab by viewModel.activeTab.collectAsState()
    val language by viewModel.language.collectAsState()
    val templates by viewModel.allTemplates.collectAsState()
    val nfcIncomingLessons by viewModel.nfcIncomingLessons.collectAsState()
    val studentIdCardData by viewModel.studentIdCardData.collectAsState()
    val oauthConsentState by viewModel.oauthConsentState.collectAsState()
    val context = LocalContext.current

    oauthConsentState?.let { consent ->
        OAuthConsentScreen(
            state = consent,
            defaultIdentifier = studentIdCardData.cardId,
            language = language,
            onApprove = { identifier, password ->
                viewModel.approveOAuthConsent(identifier, password) { redirectUrl ->
                    if (!OAuthBrowserLauncher.openExternalUrl(context, redirectUrl)) {
                        Toast.makeText(context, AppL10nMcp.consentReturnFailed(language), Toast.LENGTH_LONG).show()
                    }
                }
            },
            onCancel = {
                viewModel.denyOAuthConsent { redirectUrl ->
                    OAuthBrowserLauncher.openExternalUrl(context, redirectUrl)
                }
            },
            onDismiss = { viewModel.dismissOAuthConsent() },
            onOpenInBrowser = consent.rawAuthorizeUrl?.let { rawUrl ->
                {
                    if (OAuthBrowserLauncher.openExternalUrl(context, rawUrl)) {
                        viewModel.dismissOAuthConsent()
                    } else {
                        Toast.makeText(context, AppL10nMcp.consentReturnFailed(language), Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
        return
    }

    if (!isOnboardingCompleted || !isCardLoggedIn) {
        OnboardingScreen(
            viewModel = viewModel,
            startInLoginMode = preferLoginOnAuthScreen || (isOnboardingCompleted && !isCardLoggedIn),
            onFinished = { viewModel.completeOnboarding() }
        )
        return
    }

    var editingLesson by remember { mutableStateOf<Lesson?>(null) }
    var isAddingLesson by remember { mutableStateOf(false) }
    var targetAddDay by remember { mutableStateOf(ScheduleViewModel.getTodayIsoDay()) }
    var showCsvDialog by remember { mutableStateOf(false) }
    var isIdCardExpanded by remember { mutableStateOf(false) }
    var isClassChatFullscreen by remember { mutableStateOf(false) }

    val idCardPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.updateStudentIdPhoto(uri)
        }
    }

    val backgroundBlurRadius by animateDpAsState(
        targetValue = if (isIdCardExpanded) 20.dp else 0.dp,
        animationSpec = tween(durationMillis = 460),
        label = "id_card_bg_blur"
    )

    // Request notification permission on Android 13+
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val classViewModel: ClassViewModel = viewModel()
    val activeCallRoomId by classViewModel.activeCallRoomId.collectAsState()
    val activeCallRoomTitle by classViewModel.activeCallRoomTitle.collectAsState()
    val isCallMinimized by classViewModel.isCallMinimized.collectAsState()
    val callParticipants by classViewModel.callParticipants.collectAsState()
    val userName by viewModel.userName.collectAsState()
    val userSurname by viewModel.userSurname.collectAsState()
    val userRole by viewModel.userRole.collectAsState()
    val resolvedCallDisplayName = remember(userName, userSurname, studentIdCardData) {
        listOf(userName, userSurname).filter { it.isNotBlank() }.joinToString(" ").trim()
            .ifBlank {
                studentIdCardData.displayFullName
                    .takeIf { it != "NAME LASTNAME" && it.isNotBlank() }
                    ?: "Student"
            }
    }

    LaunchedEffect(studentIdCardData.cardId, resolvedCallDisplayName, userRole) {
        classViewModel.setPassportIdentity(
            cardId = studentIdCardData.cardId,
            displayName = resolvedCallDisplayName,
            roleLabel = userRole.name
        )
    }

    // Handle back button: minimize full-screen call first, or go back to TODAY tab
    BackHandler(enabled = (activeCallRoomId != null && !isCallMinimized) || activeTab != NavTab.TODAY) {
        if (activeCallRoomId != null && !isCallMinimized) {
            classViewModel.setCallMinimized(true)
        } else {
            viewModel.selectTab(NavTab.TODAY)
        }
    }

    var isTabletDockExpanded by remember { mutableStateOf(false) }

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var mascotFrameTick by remember { mutableIntStateOf(0) }
    var mascotEmotion by remember { mutableStateOf(MascotEmotion.NEUTRAL) }
    var peekingCorner by remember { mutableStateOf<MascotCorner?>(null) }
    var peekFrame by remember { mutableIntStateOf(0) }
    var returnToHomeSignal by remember { mutableIntStateOf(0) }
    var appRootOffsetInRoot by remember { mutableStateOf(Offset.Zero) }
    var todaySeatOffsetInRoot by remember { mutableStateOf<Offset?>(null) }

    val latestActiveTab by rememberUpdatedState(activeTab)
    val latestTodaySeatOffset by rememberUpdatedState(todaySeatOffsetInRoot)

    LaunchedEffect(activeTab) {
        if (activeTab != NavTab.TODAY) {
            todaySeatOffsetInRoot = null
        }
    }

    LaunchedEffect(Unit) {
        viewModel.coinEvents.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(MASCOT_FPS_DELAY_MS) // 15 FPS global mascot loop
            mascotFrameTick++

            val activePeek = peekingCorner
            if (activePeek != null) {
                val seatAvailable = (latestActiveTab == NavTab.TODAY && latestTodaySeatOffset != null)
                val maxPeekFrame = if (seatAvailable) 42 else 40
                if (peekFrame >= maxPeekFrame) {
                    peekingCorner = null
                    peekFrame = 0
                    if (seatAvailable) {
                        returnToHomeSignal++
                    }
                } else {
                    peekFrame++
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { appRootOffsetInRoot = it.positionInRoot() }
    ) {
        val isTablet = maxWidth >= 600.dp
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }
        val mascotSizePx = with(density) { 104.dp.toPx() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backgroundBlurRadius > 0.dp) {
                        Modifier.blur(backgroundBlurRadius)
                    } else {
                        Modifier
                    }
                )
                .pointerInput(containerWidthPx, containerHeightPx) {
                    awaitPointerEventScope {
                        var wasTwoFingersDown = false
                        var activeCorner: MascotCorner? = null
                        var lastTapCorner: MascotCorner? = null
                        var lastTapTimeMs = 0L

                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.size >= 2) {
                                if (!wasTwoFingersDown) {
                                    wasTwoFingersDown = true
                                    val avgX = pressed.map { it.position.x }.average().toFloat()
                                    val avgY = pressed.map { it.position.y }.average().toFloat()
                                    val isLeft = avgX < containerWidthPx * 0.38f
                                    val isRight = avgX > containerWidthPx * 0.62f
                                    val isTop = avgY < containerHeightPx * 0.36f
                                    val isBottom = avgY > containerHeightPx * 0.64f
                                    activeCorner = when {
                                        isLeft && isTop -> MascotCorner.TOP_LEFT
                                        isRight && isTop -> MascotCorner.TOP_RIGHT
                                        isLeft && isBottom -> MascotCorner.BOTTOM_LEFT
                                        isRight && isBottom -> MascotCorner.BOTTOM_RIGHT
                                        else -> null
                                    }
                                }
                            } else if (pressed.isEmpty() && wasTwoFingersDown) {
                                wasTwoFingersDown = false
                                val corner = activeCorner
                                activeCorner = null
                                if (corner != null) {
                                    val now = System.currentTimeMillis()
                                    if (lastTapCorner == corner && (now - lastTapTimeMs) <= 700L) {
                                        lastTapCorner = null
                                        lastTapTimeMs = 0L
                                        peekingCorner = corner
                                        peekFrame = 0
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    } else {
                                        lastTapCorner = corner
                                        lastTapTimeMs = now
                                    }
                                }
                            }
                        }
                    }
                }
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
            topBar = {},
            bottomBar = {},
            floatingActionButton = {
                if (isTablet) {
                    AnimatedVisibility(
                        visible = activeTab == NavTab.TODAY || activeTab == NavTab.SCHEDULE,
                        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                    ) {
                        FloatingActionButton(
                            onClick = {
                                targetAddDay = if (activeTab == NavTab.SCHEDULE) {
                                    viewModel.selectedDay.value
                                } else {
                                    ScheduleViewModel.getTodayIsoDay()
                                }
                                isAddingLesson = true
                            },
                            shape = CircleShape,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .padding(bottom = 20.dp)
                                .testTag("fab_add_lesson")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = Strings.addLesson(language))
                        }
                    }
                }
            }
        ) { innerPadding ->
            if (isTablet) {
                // Tablet & Chromebook layout: Left Dock + Centered Content
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    TabletLeftDock(
                        activeTab = activeTab,
                        language = language,
                        isExpanded = isTabletDockExpanded,
                        onToggleExpanded = { isTabletDockExpanded = !isTabletDockExpanded },
                        onTabSelected = { selectedTab ->
                            viewModel.selectTab(selectedTab)
                            // Auto-minimize when tab selected
                            isTabletDockExpanded = false
                        }
                    )

                    // Content Pane: clicking here minimizes the dock if expanded, centered up to 1100.dp for Chromebooks
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (isTabletDockExpanded) {
                                    isTabletDockExpanded = false
                                }
                            },
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 1100.dp)
                        ) {
                            when (activeTab) {
                                NavTab.TODAY -> {
                                    TodayScreen(
                                        viewModel = viewModel,
                                        onEditLesson = { editingLesson = it },
                                        onAddLesson = {
                                            targetAddDay = ScheduleViewModel.getTodayIsoDay()
                                            isAddingLesson = true
                                        },
                                        mascotFrameTick = mascotFrameTick,
                                        mascotEmotion = mascotEmotion,
                                        onMascotEmotionChange = { mascotEmotion = it },
                                        isMascotHiddenByGlobalOverlay = (peekingCorner != null),
                                        returnToHomeSignal = returnToHomeSignal,
                                        onSeatPositionChanged = { todaySeatOffsetInRoot = it },
                                        onOpenIdCard = { isIdCardExpanded = true },
                                        isIdCardExpanded = isIdCardExpanded
                                    )
                                }

                                NavTab.SCHEDULE -> {
                                    ScheduleScreen(
                                        viewModel = viewModel,
                                        onEditLesson = { editingLesson = it },
                                        onAddLesson = { day ->
                                            targetAddDay = day
                                            isAddingLesson = true
                                        }
                                    )
                                }

                                NavTab.WEEK -> {
                                    WeekOverviewScreen(
                                        viewModel = viewModel,
                                        onNavigateToDay = { day ->
                                            viewModel.selectDay(day)
                                            viewModel.selectTab(NavTab.SCHEDULE)
                                        },
                                        onAddLesson = { day ->
                                            targetAddDay = day
                                            isAddingLesson = true
                                        }
                                    )
                                }

                                NavTab.HOMEWORK -> {
                                    HomeworkScreen(viewModel = viewModel)
                                }

                                NavTab.SETTINGS -> {
                                    SyncSettingsScreen(viewModel = viewModel)
                                }

                                NavTab.AI_ASSISTANT -> {
                                    ChatGptScreen(viewModel = viewModel)
                                }

                                NavTab.MY_CLASS -> {
                                    MyClassScreen(
                                        scheduleViewModel = viewModel,
                                        classViewModel = classViewModel,
                                        onChatFullscreenChanged = { isClassChatFullscreen = it }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Phone / compact layout: Content + Floating Bottom Dock
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    when (activeTab) {
                        NavTab.TODAY -> {
                            TodayScreen(
                                viewModel = viewModel,
                                onEditLesson = { editingLesson = it },
                                onAddLesson = {
                                    targetAddDay = ScheduleViewModel.getTodayIsoDay()
                                    isAddingLesson = true
                                },
                                mascotFrameTick = mascotFrameTick,
                                mascotEmotion = mascotEmotion,
                                onMascotEmotionChange = { mascotEmotion = it },
                                isMascotHiddenByGlobalOverlay = (peekingCorner != null),
                                returnToHomeSignal = returnToHomeSignal,
                                onSeatPositionChanged = { todaySeatOffsetInRoot = it },
                                onOpenIdCard = { isIdCardExpanded = true },
                                isIdCardExpanded = isIdCardExpanded
                            )
                        }

                        NavTab.SCHEDULE -> {
                            ScheduleScreen(
                                viewModel = viewModel,
                                onEditLesson = { editingLesson = it },
                                onAddLesson = { day ->
                                    targetAddDay = day
                                    isAddingLesson = true
                                }
                            )
                        }

                        NavTab.WEEK -> {
                            WeekOverviewScreen(
                                viewModel = viewModel,
                                onNavigateToDay = { day ->
                                    viewModel.selectDay(day)
                                    viewModel.selectTab(NavTab.SCHEDULE)
                                },
                                onAddLesson = { day ->
                                    targetAddDay = day
                                    isAddingLesson = true
                                }
                            )
                        }

                        NavTab.HOMEWORK -> {
                            HomeworkScreen(viewModel = viewModel)
                        }

                        NavTab.SETTINGS -> {
                            SyncSettingsScreen(viewModel = viewModel)
                        }

                        NavTab.AI_ASSISTANT -> {
                            ChatGptScreen(viewModel = viewModel)
                        }

                        NavTab.MY_CLASS -> {
                            MyClassScreen(
                                scheduleViewModel = viewModel,
                                classViewModel = classViewModel,
                                onChatFullscreenChanged = { isClassChatFullscreen = it }
                            )
                        }
                    }

                    // Bottom Dock bar + separate Plus button side-by-side (hidden inside full-screen class chat)
                    if (!(activeTab == NavTab.MY_CLASS && isClassChatFullscreen)) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(bottom = 12.dp, start = 8.dp, end = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        com.example.ui.components.ExpressiveBottomDock(
                            activeTab = activeTab,
                            language = language,
                            onTabSelected = { viewModel.selectTab(it) }
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        // Compact Plus button next to the dock
                        Surface(
                            onClick = {
                                targetAddDay = if (activeTab == NavTab.SCHEDULE) {
                                    viewModel.selectedDay.value
                                } else {
                                    ScheduleViewModel.getTodayIsoDay()
                                }
                                isAddingLesson = true
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shadowElevation = 12.dp,
                            tonalElevation = 6.dp,
                            modifier = Modifier
                                .size(50.dp)
                                .testTag("fab_add_lesson")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = Strings.addLesson(language),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                    }
                }
            }
        }

            // Global corner-peeking overlay (works on Today, Schedule, Homework, AI, Week, Settings)
            val activePeekCorner = peekingCorner
            if (activePeekCorner != null) {
                val seatInContainer = if (activeTab == NavTab.TODAY) {
                    todaySeatOffsetInRoot?.minus(appRootOffsetInRoot)
                } else {
                    null
                }
                CornerPeekingMascotOverlay(
                    corner = activePeekCorner,
                    peekFrame = peekFrame,
                    containerWidthPx = containerWidthPx,
                    containerHeightPx = containerHeightPx,
                    seatOffsetInContainer = seatInContainer,
                    mascotSizePx = mascotSizePx,
                    emotion = mascotEmotion,
                    language = language
                )
            }
        }

        // Full-screen Student ID Card overlay with 3D flip & blurred background
        StudentIdCardFullscreenOverlay(
            isExpanded = isIdCardExpanded,
            data = studentIdCardData,
            language = language,
            onDismiss = { isIdCardExpanded = false },
            onPickPhoto = {
                idCardPhotoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onClearPhoto = { viewModel.clearStudentIdPhoto() },
            onUpdateNameSurname = { firstName, surname ->
                viewModel.updateStudentIdName(firstName, surname)
            }
        )

        // Floating Discord Active Call Banner when minimized
        if (activeCallRoomId != null && isCallMinimized) {
            DiscordMinimizedCallBanner(
                roomTitle = activeCallRoomTitle,
                participantCount = callParticipants.size,
                language = language,
                onReturnToCall = { classViewModel.setCallMinimized(false) },
                onHangUp = { classViewModel.leaveCall() },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
            )
        }

        // Fullscreen Discord-style Group Video Call Stage
        if (activeCallRoomId != null && !isCallMinimized) {
            DiscordCallStageOverlay(
                classViewModel = classViewModel,
                displayName = resolvedCallDisplayName,
                language = language
            )
        }
    }

    // Add Lesson Dialog
    if (isAddingLesson) {
        AddEditLessonDialog(
            initialLesson = null,
            defaultDay = targetAddDay,
            language = language,
            templates = templates,
            onSaveAsTemplate = { viewModel.addTemplate(it) },
            onSave = { newLesson ->
                viewModel.addLesson(newLesson)
                isAddingLesson = false
            },
            onDismiss = { isAddingLesson = false }
        )
    }

    // Edit Lesson Dialog
    editingLesson?.let { lesson ->
        AddEditLessonDialog(
            initialLesson = lesson,
            defaultDay = lesson.dayOfWeek,
            language = language,
            templates = templates,
            onSaveAsTemplate = { viewModel.addTemplate(it) },
            onDelete = {
                viewModel.deleteLesson(lesson)
                editingLesson = null
            },
            onSave = { updated ->
                viewModel.updateLesson(updated)
                editingLesson = null
            },
            onDismiss = { editingLesson = null }
        )
    }

    // CSV Backup Dialog
    if (showCsvDialog) {
        CsvBackupDialog(
            viewModel = viewModel,
            language = language,
            onDismiss = { showCsvDialog = false }
        )
    }

    // NFC Received Schedule Dialog
    nfcIncomingLessons?.let { incoming ->
        NfcReceivedDialog(
            lessons = incoming,
            language = language,
            onReplace = {
                viewModel.applyQrLessons(incoming)
                viewModel.clearNfcIncomingLessons()
            },
            onMerge = {
                viewModel.mergeLessons(incoming)
                viewModel.clearNfcIncomingLessons()
            },
            onDismiss = {
                viewModel.clearNfcIncomingLessons()
            }
        )
    }
}
