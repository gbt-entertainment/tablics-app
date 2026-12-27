package com.example.ui.classroom

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.classroom.ChatMediaParser
import com.example.data.classroom.ChatMessagePayload
import com.example.data.classroom.ClassSubTab
import com.example.data.classroom.ClassVoicePlayer
import com.example.data.classroom.ClassVoiceRecorder
import com.example.data.classroom.ClassVoiceStorage
import com.example.data.classroom.FirestoreClassMessage
import com.example.data.classroom.MemeImageHelper
import com.example.ui.localization.AppL10nClass
import com.example.ui.localization.AppLanguage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ChatAccentBlue = Color(0xFF007AFF)
private val QUICK_EMOJIS = listOf(
    "😂", "🔥", "👍", "❤️", "😭", "😎", "🤩", "🙏", "🎉", "💯", "🤔", "👀", "👏", "✨", "😅", "😴"
)

@Composable
fun ClassChatScreen(
    messages: List<FirestoreClassMessage>,
    currentUid: String,
    isClassOwner: Boolean,
    displayName: String,
    language: AppLanguage,
    onBack: () -> Unit,
    onSendMessage: (authorName: String, authorIsOwner: Boolean, text: String, replyTo: FirestoreClassMessage?) -> Unit,
    onSendVoice: (authorName: String, authorIsOwner: Boolean, result: ClassVoiceRecorder.RecordingResult, replyTo: FirestoreClassMessage?) -> Unit,
    onSendPhoto: (authorName: String, authorIsOwner: Boolean, uri: Uri, caption: String, replyTo: FirestoreClassMessage?) -> Unit,
    onDeleteMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = isSystemInDarkTheme()

    val screenBg = if (isDark) MaterialTheme.colorScheme.background else Color.White
    val incomingBg = if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFECEFF4)
    val incomingText = if (isDark) MaterialTheme.colorScheme.onSurface else Color(0xFF111827)
    val incomingMeta = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f) else Color(0xFF8B93A1)
    val dividerColor = if (isDark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f) else Color(0xFFE7EAF0)
    val composerBorder = if (isDark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f) else Color(0xFFE1E5EC)

    var inputText by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<FirestoreClassMessage?>(null) }
    var showEmojiRow by remember { mutableStateOf(false) }

    // Voice recording & playback lifecycle
    val recorder = remember(context) { ClassVoiceRecorder(context) }
    val player = remember { ClassVoicePlayer() }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSec by remember { mutableIntStateOf(0) }
    var playingObjectId by remember { mutableStateOf<String?>(null) }
    var playingProgress by remember { mutableFloatStateOf(0f) }
    var playingPositionSec by remember { mutableIntStateOf(0) }
    var loadingVoiceId by remember { mutableStateOf<String?>(null) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }

    DisposableEffect(Unit) {
        onDispose {
            recorder.stopAndDiscard()
            player.stop()
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            val startedAt = System.currentTimeMillis()
            while (isRecording) {
                recorder.sampleAmplitude()
                recordingSec = ((System.currentTimeMillis() - startedAt) / 1000L).toInt()
                if (recordingSec >= 59) {
                    val res = recorder.stopAndBuildResult()
                    isRecording = false
                    if (res != null) {
                        onSendVoice(displayName, isClassOwner, res, replyingTo)
                        replyingTo = null
                    }
                    break
                }
                delay(120)
            }
        } else {
            recordingSec = 0
        }
    }

    LaunchedEffect(playingObjectId) {
        while (playingObjectId != null && player.isPlaying) {
            playingProgress = player.progressFraction()
            playingPositionSec = player.positionSec()
            delay(80)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (recorder.start()) {
                player.stop()
                playingObjectId = null
                isRecording = true
                showEmojiRow = false
            } else {
                Toast.makeText(context, AppL10nClass.voiceTooShortOrFailed(language), Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, AppL10nClass.micPermissionNeeded(language), Toast.LENGTH_SHORT).show()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val cap = inputText.trim()
            onSendPhoto(displayName, isClassOwner, uri, cap, replyingTo)
            inputText = ""
            replyingTo = null
            showEmojiRow = false
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    fun startVoiceRecording() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            if (recorder.start()) {
                player.stop()
                playingObjectId = null
                isRecording = true
                showEmojiRow = false
            } else {
                Toast.makeText(context, AppL10nClass.voiceTooShortOrFailed(language), Toast.LENGTH_SHORT).show()
            }
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun handleToggleVoice(objectId: String, seekFraction: Float? = null) {
        if (playingObjectId == objectId && player.isPlaying && seekFraction == null) {
            player.pause()
            playingObjectId = null
            return
        }
        scope.launch {
            loadingVoiceId = objectId
            val file = ClassVoiceStorage.loadAudioFile(context, objectId)
            loadingVoiceId = null
            if (file == null) {
                Toast.makeText(context, AppL10nClass.voiceTooShortOrFailed(language), Toast.LENGTH_SHORT).show()
                return@launch
            }
            val startFrac = seekFraction ?: if (player.activeObjectId == objectId) player.progressFraction() else 0f
            val ok = player.play(objectId, file, playbackSpeed, startFrac) {
                playingObjectId = null
                playingProgress = 0f
                playingPositionSec = 0
            }
            if (ok) {
                playingObjectId = objectId
                playingProgress = startFrac
            }
        }
    }

    fun cycleSpeed() {
        playbackSpeed = when {
            playbackSpeed < 1.25f -> 1.5f
            playbackSpeed < 1.75f -> 2f
            else -> 1f
        }
        player.setSpeed(playbackSpeed)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(screenBg)
            .imePadding()
    ) {
        // Minimalist Top Bar matching reference screenshot
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(screenBg)
                .padding(horizontal = 4.dp)
        ) {
            IconButton(
                onClick = {
                    player.stop()
                    recorder.stopAndDiscard()
                    onBack()
                },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .testTag("class_chat_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = AppL10nClass.backBtn(language),
                    tint = if (isDark) MaterialTheme.colorScheme.onSurface else Color(0xFF111827),
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = AppL10nClass.subTabTitle(ClassSubTab.CHAT, language),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = if (isDark) MaterialTheme.colorScheme.onSurface else Color(0xFF111827),
                modifier = Modifier.align(Alignment.Center)
            )
        }
        HorizontalDivider(thickness = 0.8.dp, color = dividerColor)

        // Messages area
        if (messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Forum,
                        contentDescription = null,
                        tint = ChatAccentBlue.copy(alpha = 0.55f),
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = AppL10nClass.chatEmpty(language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = incomingMeta
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(messages, key = { _, m -> m.id }) { idx, msg ->
                    val isMine = msg.authorId == currentUid
                    val canDelete = isMine || isClassOwner
                    val prev = messages.getOrNull(idx - 1)
                    val showSenderLabel = !isMine && (prev == null || prev.authorId != msg.authorId)
                    val extraTopGap = if (prev != null && prev.authorId != msg.authorId) 6.dp else 0.dp

                    Column(modifier = Modifier.padding(top = extraTopGap)) {
                        if (showSenderLabel) {
                            Text(
                                text = msg.authorName.ifBlank { "Student" },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = ChatAccentBlue,
                                modifier = Modifier.padding(start = 14.dp, bottom = 2.dp)
                            )
                        }
                        CleanChatBubble(
                            message = msg,
                            isMine = isMine,
                            canDelete = canDelete,
                            incomingBg = incomingBg,
                            incomingText = incomingText,
                            incomingMeta = incomingMeta,
                            playingObjectId = playingObjectId,
                            loadingVoiceId = loadingVoiceId,
                            playingProgress = playingProgress,
                            playingPositionSec = playingPositionSec,
                            playbackSpeed = playbackSpeed,
                            language = language,
                            onPlayVoice = { objId, seek -> handleToggleVoice(objId, seek) },
                            onCycleSpeed = ::cycleSpeed,
                            onReply = { replyingTo = msg },
                            onDelete = { onDeleteMessage(msg.id) }
                        )
                    }
                }
            }
        }

        // Reply preview strip
        AnimatedVisibility(visible = replyingTo != null) {
            replyingTo?.let { target ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else Color(0xFFF6F7FA))
                        .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(28.dp)
                            .clip(CircleShape)
                            .background(ChatAccentBlue)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = AppL10nClass.replyingToPrefix(target.authorName, language),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ChatAccentBlue
                        )
                        Text(
                            text = ChatMediaParser.previewText(target.text),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = incomingMeta
                        )
                    }
                    IconButton(
                        onClick = { replyingTo = null },
                        modifier = Modifier.testTag("chat_cancel_reply_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = AppL10nClass.cancelBtn(language),
                            tint = incomingMeta
                        )
                    }
                }
            }
        }

        // Compact Emoji Picker Row
        AnimatedVisibility(visible = showEmojiRow && !isRecording) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isDark) MaterialTheme.colorScheme.surface else Color(0xFFF8F9FB))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                QUICK_EMOJIS.forEach { emoji ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { inputText += emoji }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = emoji, fontSize = 22.sp)
                    }
                }
            }
        }

        HorizontalDivider(thickness = 0.8.dp, color = dividerColor)

        // Bottom Composer Bar matching reference screenshot
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(screenBg)
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isRecording) {
                val pulseTransition = rememberInfiniteTransition(label = "rec_pulse")
                val dotAlpha by pulseTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = 0.25f,
                    animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
                    label = "rec_dot"
                )
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = CircleShape,
                    color = incomingBg,
                    border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .alpha(dotAlpha)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444))
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "${AppL10nClass.recordingLabel(language)} ${ChatMediaParser.formatDuration(recordingSec)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = incomingText,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                recorder.stopAndDiscard()
                                isRecording = false
                            },
                            modifier = Modifier.testTag("chat_voice_cancel_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = AppL10nClass.cancelBtn(language),
                                tint = Color(0xFFEF4444)
                            )
                        }
                    }
                }
                Surface(
                    onClick = {
                        val res = recorder.stopAndBuildResult()
                        isRecording = false
                        if (res != null) {
                            onSendVoice(displayName, isClassOwner, res, replyingTo)
                            replyingTo = null
                        } else {
                            Toast.makeText(context, AppL10nClass.voiceTooShortOrFailed(language), Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = CircleShape,
                    color = ChatAccentBlue,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_voice_send_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = AppL10nClass.sendBtn(language),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            } else {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = screenBg,
                    border = BorderStroke(1.dp, composerBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (inputText.isEmpty()) {
                                Text(
                                    text = AppL10nClass.chatPlaceholder(language),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                    color = incomingMeta
                                )
                            }
                            BasicTextField(
                                value = inputText,
                                onValueChange = { if (it.length <= 2000) inputText = it },
                                textStyle = TextStyle(
                                    fontSize = 16.sp,
                                    color = incomingText
                                ),
                                cursorBrush = SolidColor(ChatAccentBlue),
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("class_chat_input")
                            )
                        }

                        IconButton(
                            onClick = { showEmojiRow = !showEmojiRow },
                            modifier = Modifier.testTag("class_chat_emoji_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SentimentSatisfied,
                                contentDescription = AppL10nClass.emojiBtn(language),
                                tint = if (showEmojiRow) ChatAccentBlue else incomingText.copy(alpha = 0.78f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("class_chat_attach_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddCircleOutline,
                                contentDescription = AppL10nClass.attachPhotoBtn(language),
                                tint = incomingText.copy(alpha = 0.78f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                val hasText = inputText.isNotBlank()
                Surface(
                    onClick = {
                        if (hasText) {
                            val trimmed = inputText.trim()
                            onSendMessage(displayName, isClassOwner, trimmed, replyingTo)
                            inputText = ""
                            replyingTo = null
                            showEmojiRow = false
                        } else {
                            startVoiceRecording()
                        }
                    },
                    shape = CircleShape,
                    color = ChatAccentBlue,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag(if (hasText) "class_chat_send_btn" else "class_chat_mic_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (hasText) Icons.AutoMirrored.Filled.Send else Icons.Default.Mic,
                            contentDescription = if (hasText) AppL10nClass.sendBtn(language)
                            else AppL10nClass.voiceRecordBtn(language),
                            tint = Color.White,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CleanChatBubble(
    message: FirestoreClassMessage,
    isMine: Boolean,
    canDelete: Boolean,
    incomingBg: Color,
    incomingText: Color,
    incomingMeta: Color,
    playingObjectId: String?,
    loadingVoiceId: String?,
    playingProgress: Float,
    playingPositionSec: Int,
    playbackSpeed: Float,
    language: AppLanguage,
    onPlayVoice: (String, Float?) -> Unit,
    onCycleSpeed: () -> Unit,
    onReply: () -> Unit,
    onDelete: () -> Unit
) {
    val payload = remember(message.text) { ChatMediaParser.parse(message.text) }
    val timeStr = remember(message.createdAtMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.createdAtMs))
    }
    var menuExpanded by remember { mutableStateOf(false) }

    val bubbleBg = if (isMine) ChatAccentBlue else incomingBg
    val fgColor = if (isMine) Color.White else incomingText
    val metaColor = if (isMine) Color.White.copy(alpha = 0.78f) else incomingMeta

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Box {
            Surface(
                modifier = Modifier
                    .widthIn(max = 316.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .pointerInput(message.id) {
                        detectTapGestures(
                            onTap = {
                                if (payload !is ChatMessagePayload.Voice) {
                                    menuExpanded = true
                                }
                            },
                            onLongPress = { menuExpanded = true }
                        )
                    },
                shape = RoundedCornerShape(22.dp),
                color = bubbleBg
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
                    if (!message.replyToPreview.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isMine) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.05f),
                            modifier = Modifier.padding(bottom = 6.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                Text(
                                    text = message.replyToAuthor.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isMine) Color.White else ChatAccentBlue
                                )
                                Text(
                                    text = message.replyToPreview.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = fgColor.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    when (payload) {
                        is ChatMessagePayload.Text -> {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = payload.text,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 16.sp,
                                        lineHeight = 21.sp
                                    ),
                                    color = fgColor,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                MessageTimestampAndTicks(
                                    timeStr = timeStr,
                                    isMine = isMine,
                                    metaColor = metaColor
                                )
                            }
                        }

                        is ChatMessagePayload.Voice -> {
                            val isThisPlaying = playingObjectId == payload.objectId
                            val isThisLoading = loadingVoiceId == payload.objectId
                            VoiceMessageContent(
                                payload = payload,
                                isMine = isMine,
                                isPlaying = isThisPlaying,
                                isLoading = isThisLoading,
                                progress = if (isThisPlaying) playingProgress else 0f,
                                displaySec = if (isThisPlaying) playingPositionSec else payload.durationSec,
                                playbackSpeed = playbackSpeed,
                                timeStr = timeStr,
                                metaColor = metaColor,
                                language = language,
                                onTogglePlay = { onPlayVoice(payload.objectId, null) },
                                onSeek = { frac -> onPlayVoice(payload.objectId, frac) },
                                onCycleSpeed = onCycleSpeed
                            )
                        }

                        is ChatMessagePayload.Image -> {
                            ChatImageContent(
                                payload = payload,
                                isMine = isMine,
                                fgColor = fgColor,
                                metaColor = metaColor,
                                timeStr = timeStr,
                                language = language
                            )
                        }
                    }
                }
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(AppL10nClass.replyingToPrefix(message.authorName, language)) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onReply()
                    }
                )
                if (canDelete) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = AppL10nClass.deleteBtn(language),
                                color = MaterialTheme.colorScheme.error
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageTimestampAndTicks(
    timeStr: String,
    isMine: Boolean,
    metaColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = timeStr,
            fontSize = 11.sp,
            color = metaColor,
            maxLines = 1
        )
        if (isMine) {
            Icon(
                imageVector = Icons.Default.DoneAll,
                contentDescription = null,
                tint = metaColor,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun VoiceMessageContent(
    payload: ChatMessagePayload.Voice,
    isMine: Boolean,
    isPlaying: Boolean,
    isLoading: Boolean,
    progress: Float,
    displaySec: Int,
    playbackSpeed: Float,
    timeStr: String,
    metaColor: Color,
    language: AppLanguage,
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit,
    onCycleSpeed: () -> Unit
) {
    val playBg = if (isMine) Color.White else ChatAccentBlue
    val playFg = if (isMine) ChatAccentBlue else Color.White
    val activeBar = if (isMine) Color.White else ChatAccentBlue
    val inactiveBar = if (isMine) Color.White.copy(alpha = 0.42f) else Color(0xFFC7CDD6)
    val speedBg = if (isMine) Color.White.copy(alpha = 0.24f) else Color.White
    val speedFg = if (isMine) Color.White else Color(0xFF1F2937)
    val speedLabel = when {
        playbackSpeed >= 1.9f -> if (isMine) "2X" else "2x"
        playbackSpeed >= 1.4f -> if (isMine) "1.5X" else "1.5x"
        else -> if (isMine) "1X" else "1x"
    }

    Row(
        modifier = Modifier.widthIn(min = 232.dp, max = 278.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .clip(CircleShape)
                .background(playBg)
                .clickable(onClick = onTogglePlay)
                .testTag("voice_play_btn_${payload.objectId}"),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = playFg
                )
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) AppL10nClass.voicePauseCd(language)
                    else AppL10nClass.voicePlayCd(language),
                    tint = playFg,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .pointerInput(payload.objectId) {
                            detectTapGestures { offset ->
                                val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 0.99f)
                                onSeek(frac)
                            }
                        }
                ) {
                    val bars = payload.bars
                    val count = bars.size.coerceAtLeast(1)
                    val step = size.width / count
                    val barW = (step * 0.56f).coerceIn(2.dp.toPx(), 3.2.dp.toPx())
                    val playedCount = if (progress > 0f) (progress * count).toInt() else -1
                    bars.forEachIndexed { idx, amp ->
                        val frac = (amp / 100f).coerceIn(0.16f, 1f)
                        val barH = size.height * frac
                        val x = idx * step + (step - barW) / 2f
                        val y = (size.height - barH) / 2f
                        drawRoundRect(
                            color = if (idx <= playedCount) activeBar else inactiveBar,
                            topLeft = Offset(x, y),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(speedBg)
                        .clickable(onClick = onCycleSpeed)
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                        .testTag("voice_speed_btn_${payload.objectId}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = speedLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = speedFg,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = ChatMediaParser.formatDuration(displaySec),
                    fontSize = 11.sp,
                    color = metaColor
                )
                MessageTimestampAndTicks(
                    timeStr = timeStr,
                    isMine = isMine,
                    metaColor = metaColor
                )
            }
        }
    }
}

@Composable
private fun ChatImageContent(
    payload: ChatMessagePayload.Image,
    isMine: Boolean,
    fgColor: Color,
    metaColor: Color,
    timeStr: String,
    language: AppLanguage
) {
    val context = LocalContext.current
    var bitmap by remember(payload.objectId) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(payload.objectId) {
        bitmap = MemeImageHelper.loadMemeBitmap(
            context = context,
            cacheKey = "chat_img_${payload.objectId}",
            inlineBase64 = null,
            imageObjectId = payload.objectId
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .widthIn(min = 180.dp, max = 260.dp)
                .heightIn(min = 120.dp, max = 280.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            val bmp = bitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = AppL10nClass.chatPhotoLabel(language),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = if (isMine) Color.White else ChatAccentBlue
                )
            }
        }
        if (payload.caption.isNotBlank()) {
            Text(
                text = payload.caption,
                style = MaterialTheme.typography.bodyMedium,
                color = fgColor
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            MessageTimestampAndTicks(
                timeStr = timeStr,
                isMine = isMine,
                metaColor = metaColor
            )
        }
    }
}
