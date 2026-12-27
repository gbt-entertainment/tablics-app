package com.example.ui.classroom

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.classroom.ClassSubTab
import com.example.data.classroom.FirestoreClassMember
import com.example.data.classroom.InviteCodeRotator
import com.example.data.classroom.ServerClock
import com.example.ui.NavTab
import com.example.ui.ScheduleViewModel
import com.example.ui.localization.AppL10nClass
import com.example.ui.localization.AppLanguage
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.bubbleGlowBorder
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyClassScreen(
    scheduleViewModel: ScheduleViewModel,
    classViewModel: ClassViewModel,
    modifier: Modifier = Modifier,
    onChatFullscreenChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val language by scheduleViewModel.language.collectAsState()
    val userName by scheduleViewModel.userName.collectAsState()
    val userSurname by scheduleViewModel.userSurname.collectAsState()
    val userRole by scheduleViewModel.userRole.collectAsState()
    val studentIdCardData by scheduleViewModel.studentIdCardData.collectAsState()

    val passportCardId by classViewModel.passportCardId.collectAsState()
    val activeClassId by classViewModel.activeClassId.collectAsState()
    val classroom by classViewModel.classroom.collectAsState()
    val members by classViewModel.members.collectAsState()
    val messages by classViewModel.messages.collectAsState()
    val ideas by classViewModel.ideas.collectAsState()
    val votedIdeaIds by classViewModel.votedIdeaIds.collectAsState()
    val memes by classViewModel.memes.collectAsState()
    val likedMemeIds by classViewModel.likedMemeIds.collectAsState()
    val memeComments by classViewModel.memeComments.collectAsState()
    val callRooms by classViewModel.callRooms.collectAsState()
    val roomParticipantsMap by classViewModel.roomParticipantsMap.collectAsState()
    val activeCallRoomId by classViewModel.activeCallRoomId.collectAsState()
    val isLoadingAction by classViewModel.isLoadingAction.collectAsState()
    val classError by classViewModel.classError.collectAsState()

    val resolvedDisplayName = remember(userName, userSurname, studentIdCardData) {
        val combined = listOf(userName, userSurname).filter { it.isNotBlank() }.joinToString(" ").trim()
        combined.ifBlank {
            studentIdCardData.displayFullName
                .takeIf { it != "NAME LASTNAME" && it.isNotBlank() }
                ?: "Student"
        }
    }

    LaunchedEffect(studentIdCardData.cardId, resolvedDisplayName, userRole) {
        classViewModel.setPassportIdentity(
            cardId = studentIdCardData.cardId,
            displayName = resolvedDisplayName,
            roleLabel = userRole.name
        )
    }

    var openSubTab by rememberSaveable(activeClassId) { mutableStateOf<ClassSubTab?>(null) }
    var lastSelectedSubTab by rememberSaveable(activeClassId) { mutableStateOf(ClassSubTab.CHAT) }
    var showMembersDialog by remember(activeClassId) { mutableStateOf(false) }
    var showLeaveDialog by remember(activeClassId) { mutableStateOf(false) }
    var showChangeCodeDialog by remember(activeClassId) { mutableStateOf(false) }

    val isChatFullscreen = passportCardId.isNotBlank() &&
        activeClassId.isNotBlank() &&
        openSubTab == ClassSubTab.CHAT

    LaunchedEffect(isChatFullscreen) {
        onChatFullscreenChanged(isChatFullscreen)
    }
    DisposableEffect(Unit) {
        onDispose { onChatFullscreenChanged(false) }
    }

    BackHandler(enabled = activeClassId.isNotBlank() && openSubTab != null) {
        openSubTab = null
    }

    LaunchedEffect(Unit) {
        classViewModel.toastEvents.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = if (isChatFullscreen) 0.dp else 6.dp)
    ) {
        classError?.let { err ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { classViewModel.clearError() }) {
                        Text(AppL10nClass.cancelBtn(language))
                    }
                }
            }
        }

        if (passportCardId.isBlank()) {
            // Case A: Passport ID fallback gate if no passport card ID exists yet
            PassportIdClassGate(
                language = language,
                onOpenPassportSettings = {
                    scheduleViewModel.selectTab(NavTab.SETTINGS)
                }
            )
        } else if (activeClassId.isBlank()) {
            // Case B: Join by 6-digit code OR Create a class via Student ID Passport
            JoinOrCreateClassScreen(
                language = language,
                passportCardId = passportCardId,
                passportCardNumber = studentIdCardData.cardNumber,
                displayName = resolvedDisplayName,
                isLoading = isLoadingAction,
                onJoinByCode = { code ->
                    classViewModel.joinClassByCode(code, resolvedDisplayName, userRole.name, language)
                },
                onCreateClass = { name, desc ->
                    classViewModel.createClass(name, desc, resolvedDisplayName, userRole.name, language)
                }
            )
        } else {
            // Case C: Class Workspace (keyed on activeClassId so switching resets UI & sub-tab states)
            key(activeClassId) {
                val currentClass = classroom?.takeIf { it.id == activeClassId }
                val currentMembers = if (currentClass != null) members else emptyList()
                val currentUid = passportCardId
                val isOwner = currentClass?.ownerId == currentUid
                val totalCallersCount = remember(roomParticipantsMap) {
                    roomParticipantsMap.values.sumOf { it.size }
                }

            val currentOpen = openSubTab
            if (currentOpen == null) {
            // Header Card on the 2x2 Tile Hub
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = BubbleShapes.Card,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                border = bubbleGlowBorder(alpha = 0.28f)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentClass?.name?.ifBlank { AppL10nClass.screenTitle(language) }
                                    ?: AppL10nClass.screenTitle(language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!currentClass?.description.isNullOrBlank()) {
                                Text(
                                    text = currentClass?.description.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = { showLeaveDialog = true },
                            modifier = Modifier.testTag("leave_class_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = AppL10nClass.leaveBtn(language),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val inviteCode = currentClass?.inviteCode.orEmpty()
                        if (inviteCode.isNotBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable {
                                        clipboard.setText(AnnotatedString(inviteCode))
                                        Toast.makeText(
                                            context,
                                            AppL10nClass.codeCopiedToast(inviteCode, language),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    .testTag("copy_invite_code_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = AppL10nClass.inviteCodeChip(inviteCode, language),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = AppL10nClass.codeCopiedToast(inviteCode, language),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            if (isOwner) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable { showChangeCodeDialog = true }
                                        .testTag("change_invite_code_btn")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = AppL10nClass.changeCodeBtn(language),
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        val membersCount = currentMembers.size.coerceAtLeast(currentClass?.memberCount ?: 1)
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable { showMembersDialog = true }
                                .testTag("class_members_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Groups,
                                    contentDescription = AppL10nClass.membersSheetTitle(language),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = AppL10nClass.membersCountBadge(membersCount, language),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    val codeExpiresAt = currentClass?.codeExpiresAtMs ?: 0L
                    if (currentClass?.inviteCode?.isNotBlank() == true) {
                        var nowTickMs by remember(currentClass.id) { mutableLongStateOf(ServerClock.nowMs()) }
                        LaunchedEffect(currentClass.id, codeExpiresAt) {
                            while (true) {
                                nowTickMs = ServerClock.nowMs()
                                delay(15_000L)
                            }
                        }
                        val remainingMs = if (codeExpiresAt > nowTickMs) {
                            codeExpiresAt - nowTickMs
                        } else {
                            InviteCodeRotator.remainingMs(nowTickMs)
                        }
                        val countdownText = InviteCodeRotator.formatCountdown(remainingMs, language)
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .testTag("invite_code_countdown")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = AppL10nClass.codeRotatesIn(countdownText, language),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2x2 Tile Grid matching reference screenshot
            ClassSubTabTileGrid(
                highlightedTab = lastSelectedSubTab,
                liveCallersCount = totalCallersCount,
                language = language,
                onSelectTab = { tab ->
                    lastSelectedSubTab = tab
                    openSubTab = tab
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
            } else if (currentOpen == ClassSubTab.CHAT) {
                ClassChatScreen(
                    messages = messages,
                    currentUid = currentUid,
                    isClassOwner = isOwner,
                    displayName = resolvedDisplayName,
                    language = language,
                    onBack = { openSubTab = null },
                    onSendMessage = { name, owner, text, reply ->
                        classViewModel.sendMessage(name, owner, text, reply)
                    },
                    onSendVoice = { name, owner, res, reply ->
                        classViewModel.sendVoiceMessage(name, owner, res, reply, language)
                    },
                    onSendPhoto = { name, owner, uri, caption, reply ->
                        classViewModel.sendChatPhoto(name, owner, uri, caption, reply, language)
                    },
                    onDeleteMessage = { classViewModel.deleteMessage(it) }
                )
            } else {
                // Clean centered back bar for Ideas / Memogram / Calls
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .padding(horizontal = 4.dp)
                ) {
                    IconButton(
                        onClick = { openSubTab = null },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .testTag("class_subscreen_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = AppL10nClass.backBtn(language),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Text(
                        text = AppL10nClass.subTabTitle(currentOpen, language),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                HorizontalDivider(
                    thickness = 0.8.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (currentOpen) {
                        ClassSubTab.IDEAS -> {
                            ClassIdeasTab(
                                ideas = ideas,
                                votedIdeaIds = votedIdeaIds,
                                currentUid = currentUid,
                                isClassOwner = isOwner,
                                displayName = resolvedDisplayName,
                                language = language,
                                onCreateIdea = { name, title, desc ->
                                    classViewModel.createIdea(name, title, desc)
                                },
                                onToggleVote = { classViewModel.toggleIdeaVote(it) },
                                onUpdateStatus = { id, status -> classViewModel.updateIdeaStatus(id, status) },
                                onDeleteIdea = { classViewModel.deleteIdea(it) }
                            )
                        }

                        ClassSubTab.MEMOGRAM -> {
                            ClassMemogramTab(
                                memes = memes,
                                likedMemeIds = likedMemeIds,
                                memeComments = memeComments,
                                currentUid = currentUid,
                                isClassOwner = isOwner,
                                displayName = resolvedDisplayName,
                                roleLabel = userRole.name,
                                isPosting = isLoadingAction,
                                language = language,
                                onCreateMeme = { name, role, cap, uri, cb ->
                                    classViewModel.createMeme(name, role, cap, uri, language, cb)
                                },
                                onToggleLike = { classViewModel.toggleMemeLike(it) },
                                onDeleteMeme = { classViewModel.deleteMeme(it) },
                                onOpenComments = { classViewModel.openMemeComments(it) },
                                onAddComment = { mId, author, text ->
                                    classViewModel.addMemeComment(mId, author, text)
                                }
                            )
                        }

                        ClassSubTab.CALLS -> {
                            DiscordCallsLobby(
                                rooms = callRooms,
                                roomParticipantsMap = roomParticipantsMap,
                                activeCallRoomId = activeCallRoomId,
                                displayName = resolvedDisplayName,
                                language = language,
                                onCreateRoom = { classViewModel.createCallRoom(it) },
                                onJoinCall = { room, name -> classViewModel.joinCall(room, name) },
                                onReturnToCall = { classViewModel.setCallMinimized(false) }
                            )
                        }

                        ClassSubTab.CHAT -> Unit
                    }
                }
            }
            }
        }
    }

    if (showMembersDialog) {
        val dialogMembers = if (classroom?.id == activeClassId) members else emptyList()
        MembersListDialog(
            members = dialogMembers,
            language = language,
            onDismiss = { showMembersDialog = false }
        )
    }

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text(AppL10nClass.leaveClassTitle(language)) },
            text = {
                Text(
                    AppL10nClass.leaveClassBody(
                        classroom?.name.orEmpty().ifBlank { AppL10nClass.screenTitle(language) },
                        language
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLeaveDialog = false
                        classViewModel.leaveCurrentClass()
                    },
                    modifier = Modifier.testTag("confirm_leave_class_btn")
                ) {
                    Text(AppL10nClass.leaveBtn(language))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) {
                    Text(AppL10nClass.cancelBtn(language))
                }
            }
        )
    }

    if (showChangeCodeDialog) {
        val currentCode = classroom?.takeIf { it.id == activeClassId }?.inviteCode.orEmpty()
        ChangeClassCodeDialog(
            currentCode = currentCode,
            isLoading = isLoadingAction,
            language = language,
            onDismiss = { showChangeCodeDialog = false },
            onSaveCustomCode = { newCode ->
                classViewModel.changeClassCode(newCode, language) {
                    showChangeCodeDialog = false
                }
            },
            onGenerateRandom = {
                classViewModel.changeClassCode(null, language) {
                    showChangeCodeDialog = false
                }
            }
        )
    }
}

@Composable
private fun PassportIdClassGate(
    language: AppLanguage,
    onOpenPassportSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = BubbleShapes.Card,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = bubbleGlowBorder(alpha = 0.35f)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Badge,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Text(
                    text = AppL10nClass.authGateTitle(language),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = AppL10nClass.authGateDesc(language),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onOpenPassportSettings,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("class_open_passport_btn")
                ) {
                    Text(
                        text = AppL10nClass.authGateBtn(language),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun JoinOrCreateClassScreen(
    language: AppLanguage,
    passportCardId: String,
    passportCardNumber: String,
    displayName: String,
    isLoading: Boolean,
    onJoinByCode: (String) -> Unit,
    onCreateClass: (String, String) -> Unit
) {
    var joinCode by remember { mutableStateOf("") }
    var className by remember { mutableStateOf("") }
    var classDesc by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = AppL10nClass.screenTitle(language),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = AppL10nClass.joinOrCreateSubtitle(language),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Student ID Passport identity badge
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("class_passport_badge"),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            border = bubbleGlowBorder(alpha = 0.25f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Badge,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppL10nClass.passportBadgeLabel(passportCardId, displayName, language),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (passportCardNumber.isNotBlank()) {
                        Text(
                            text = passportCardNumber,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                        )
                    }
                }
            }
        }

        // Join by 6-digit code Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = BubbleShapes.Card,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            border = bubbleGlowBorder(alpha = 0.3f)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Key,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = AppL10nClass.joinClassTitle(language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = AppL10nClass.joinClassDesc(language),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = joinCode,
                    onValueChange = { raw ->
                        joinCode = raw.filter { it.isDigit() }.take(6)
                    },
                    label = { Text(AppL10nClass.codeLabel(language)) },
                    placeholder = { Text("123456") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 4.sp
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("join_class_code_input")
                )
                Button(
                    onClick = { onJoinByCode(joinCode) },
                    enabled = !isLoading && joinCode.length == 6,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("join_class_submit_btn")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(AppL10nClass.joinBtn(language), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Create Class Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = BubbleShapes.Card,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            border = bubbleGlowBorder(alpha = 0.25f)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AddCircleOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = AppL10nClass.createClassTitle(language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = AppL10nClass.createClassDesc(language),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = className,
                    onValueChange = { if (it.length <= 80) className = it },
                    label = { Text(AppL10nClass.classNameLabel(language)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_class_name_input")
                )
                OutlinedTextField(
                    value = classDesc,
                    onValueChange = { if (it.length <= 300) classDesc = it },
                    label = { Text(AppL10nClass.classDescLabel(language)) },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_class_desc_input")
                )
                Button(
                    onClick = { onCreateClass(className, classDesc) },
                    enabled = !isLoading && className.isNotBlank(),
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("create_class_submit_btn")
                ) {
                    Text(AppL10nClass.createBtn(language), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ClassSubTabTileGrid(
    highlightedTab: ClassSubTab,
    liveCallersCount: Int,
    language: AppLanguage,
    onSelectTab: (ClassSubTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val rows = remember {
        listOf(
            listOf(ClassSubTab.CHAT, ClassSubTab.IDEAS),
            listOf(ClassSubTab.MEMOGRAM, ClassSubTab.CALLS)
        )
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        rows.forEach { rowTabs ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                rowTabs.forEach { tab ->
                    val highlighted = tab == highlightedTab
                    val icon = when (tab) {
                        ClassSubTab.CHAT -> Icons.Default.Forum
                        ClassSubTab.IDEAS -> Icons.Default.Lightbulb
                        ClassSubTab.MEMOGRAM -> Icons.Default.Image
                        ClassSubTab.CALLS -> Icons.Default.Videocam
                    }
                    val tileBg = if (highlighted) {
                        MaterialTheme.colorScheme.primary
                    } else if (isDark) {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
                    } else {
                        Color(0xFFEEEBFC)
                    }
                    val tileFg = if (highlighted) {
                        MaterialTheme.colorScheme.onPrimary
                    } else if (isDark) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        Color(0xFF3E4A5E)
                    }

                    Surface(
                        onClick = { onSelectTab(tab) },
                        shape = RoundedCornerShape(28.dp),
                        color = tileBg,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1.02f)
                            .testTag("class_tile_${tab.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                        ) {
                            if (tab == ClassSubTab.CALLS && liveCallersCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF23A55A),
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Text(
                                        text = liveCallersCount.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = AppL10nClass.subTabTitle(tab, language),
                                    tint = tileFg,
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = AppL10nClass.subTabTitle(tab, language),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = tileFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MembersListDialog(
    members: List<FirestoreClassMember>,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(AppL10nClass.membersSheetTitle(language)) },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(members, key = { it.userId }) { m ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = m.displayName.ifBlank { "Student" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "ID: ${m.userId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (m.isOwner) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = AppL10nClass.ownerBadge(language),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(AppL10nClass.cancelBtn(language))
            }
        }
    )
}

@Composable
private fun ChangeClassCodeDialog(
    currentCode: String,
    isLoading: Boolean,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSaveCustomCode: (String) -> Unit,
    onGenerateRandom: () -> Unit
) {
    var codeInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text(AppL10nClass.changeCodeDialogTitle(language)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = AppL10nClass.changeCodeDialogDesc(language),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { raw ->
                        codeInput = raw.filter { it.isDigit() }.take(6)
                    },
                    label = { Text(AppL10nClass.codeLabel(language)) },
                    placeholder = { Text(currentCode.ifBlank { "123456" }) },
                    singleLine = true,
                    enabled = !isLoading,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 4.sp
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_class_code_input")
                )
                OutlinedButton(
                    onClick = onGenerateRandom,
                    enabled = !isLoading,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("generate_random_class_code_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(AppL10nClass.generateNewCodeBtn(language))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveCustomCode(codeInput) },
                enabled = !isLoading && codeInput.length == 6,
                modifier = Modifier.testTag("save_custom_class_code_btn")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(AppL10nClass.saveCodeBtn(language))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading
            ) {
                Text(AppL10nClass.cancelBtn(language))
            }
        }
    )
}
