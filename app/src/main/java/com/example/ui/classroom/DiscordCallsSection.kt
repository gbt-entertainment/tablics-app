package com.example.ui.classroom

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.SurfaceTexture
import android.view.TextureView
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.HeadsetOff
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.data.classroom.FirestoreCallParticipant
import com.example.data.classroom.FirestoreCallRoom
import com.example.ui.localization.AppL10nClass
import com.example.ui.localization.AppLanguage
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.bubbleGlowBorder
import org.webrtc.EglBase
import org.webrtc.EglRenderer
import org.webrtc.GlRectDrawer
import org.webrtc.VideoFrame
import org.webrtc.VideoSink
import org.webrtc.VideoTrack
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

private object DiscordPalette {
    val BgDark = Color(0xFF1E1F22)
    val CardDark = Color(0xFF2B2D31)
    val TileBorderIdle = Color(0xFF3F4147)
    val EmeraldLive = Color(0xFF23A55A)
    val HangupRed = Color(0xFFDA373C)
    val TextPrimary = Color(0xFFF2F3F5)
    val TextMuted = Color(0xFFB5BAC1)
    val ControlIdle = Color(0xFF313338)
}

@Composable
fun DiscordCallsLobby(
    rooms: List<FirestoreCallRoom>,
    roomParticipantsMap: Map<String, List<FirestoreCallParticipant>>,
    activeCallRoomId: String?,
    displayName: String,
    language: AppLanguage,
    onCreateRoom: (title: String) -> Unit,
    onJoinCall: (room: FirestoreCallRoom, displayName: String) -> Unit,
    onReturnToCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingRoom by remember { mutableStateOf<FirestoreCallRoom?>(null) }
    var showNewChannelDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val audioOk = results[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val target = pendingRoom
        pendingRoom = null
        if (audioOk && target != null) {
            onJoinCall(target, displayName)
        } else {
            Toast.makeText(context, AppL10nClass.permissionsNeededToast(language), Toast.LENGTH_LONG).show()
        }
    }

    fun requestPermissionsAndJoin(room: FirestoreCallRoom) {
        if (activeCallRoomId == room.id) {
            onReturnToCall()
            return
        }
        val audioOk = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val camOk = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (audioOk && camOk) {
            onJoinCall(room, displayName)
        } else {
            pendingRoom = room
            permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA))
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = AppL10nClass.callsLobbyHeader(language),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = { showNewChannelDialog = true },
                shape = CircleShape,
                modifier = Modifier.testTag("new_call_channel_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(AppL10nClass.newCallRoomBtn(language))
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(rooms, key = { it.id }) { room ->
                val callers = roomParticipantsMap[room.id].orEmpty()
                val isJoinedHere = activeCallRoomId == room.id

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = BubbleShapes.Card,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp,
                    border = bubbleGlowBorder(
                        glowColor = if (callers.isNotEmpty() || isJoinedHere) DiscordPalette.EmeraldLive
                        else MaterialTheme.colorScheme.primary,
                        alpha = if (callers.isNotEmpty() || isJoinedHere) 0.45f else 0.2f
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (callers.isNotEmpty()) DiscordPalette.EmeraldLive.copy(alpha = 0.16f)
                                        else MaterialTheme.colorScheme.primaryContainer
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Videocam,
                                    contentDescription = null,
                                    tint = if (callers.isNotEmpty()) DiscordPalette.EmeraldLive
                                    else MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Tag,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Text(
                                        text = room.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (callers.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(DiscordPalette.EmeraldLive)
                                        )
                                    }
                                    Text(
                                        text = AppL10nClass.liveCountLabel(callers.size, language),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (callers.isNotEmpty()) DiscordPalette.EmeraldLive
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Button(
                                onClick = { requestPermissionsAndJoin(room) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DiscordPalette.EmeraldLive,
                                    contentColor = Color.White
                                ),
                                shape = CircleShape,
                                modifier = Modifier.testTag("join_call_${room.id}")
                            ) {
                                Text(
                                    text = if (isJoinedHere) AppL10nClass.tapToReturnToCall(language)
                                    else AppL10nClass.joinCallBtn(language),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (callers.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(callers, key = { it.userId }) { p ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                    ) {
                                        Text(
                                            text = p.displayName.ifBlank { "Student" },
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewChannelDialog) {
        var title by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewChannelDialog = false },
            title = { Text(AppL10nClass.newCallRoomBtn(language)) },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 60) title = it },
                    label = { Text(AppL10nClass.newCallRoomTitle(language)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_call_channel_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onCreateRoom(title)
                            showNewChannelDialog = false
                        }
                    },
                    enabled = title.isNotBlank()
                ) {
                    Text(AppL10nClass.createBtn(language))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewChannelDialog = false }) {
                    Text(AppL10nClass.cancelBtn(language))
                }
            }
        )
    }
}

@Composable
fun DiscordCallStageOverlay(
    classViewModel: ClassViewModel,
    displayName: String,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val roomTitle by classViewModel.activeCallRoomTitle.collectAsState()
    val participantsRaw by classViewModel.callParticipants.collectAsState()
    val localUid by classViewModel.passportCardId.collectAsState()
    val isMicOn by classViewModel.isMicOn.collectAsState()
    val isCameraOn by classViewModel.isCameraOn.collectAsState()
    val isDeafened by classViewModel.isDeafened.collectAsState()
    val isFrontCamera by classViewModel.isFrontCamera.collectAsState()
    val focusedUid by classViewModel.focusedParticipantUid.collectAsState()
    val localTrack by classViewModel.localVideoTrack.collectAsState()
    val remoteTracks by classViewModel.remoteVideoTracks.collectAsState()

    val participants = remember(participantsRaw, localUid, displayName, isMicOn, isCameraOn, isDeafened) {
        val uid = localUid
        if (uid.isBlank()) {
            participantsRaw
        } else if (participantsRaw.none { it.userId == uid }) {
            listOf(
                FirestoreCallParticipant(
                    id = uid,
                    userId = uid,
                    displayName = displayName,
                    micOn = isMicOn,
                    cameraOn = isCameraOn,
                    deafened = isDeafened,
                    speaking = false
                )
            ) + participantsRaw
        } else {
            participantsRaw.map { p ->
                if (p.userId == uid) {
                    p.copy(
                        micOn = isMicOn,
                        cameraOn = isCameraOn,
                        deafened = isDeafened
                    )
                } else {
                    p
                }
            }
        }
    }

    val focusedParticipant = participants.firstOrNull { it.userId == focusedUid }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DiscordPalette.BgDark)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Discord Stage Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { classViewModel.setCallMinimized(true) },
                modifier = Modifier.testTag("discord_minimize_call_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = AppL10nClass.tapToReturnToCall(language),
                    tint = DiscordPalette.TextPrimary
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Tag,
                        contentDescription = null,
                        tint = DiscordPalette.TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = roomTitle.ifBlank { AppL10nClass.defaultGeneralRoomTitle(language) },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DiscordPalette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = AppL10nClass.liveCountLabel(participants.size, language),
                    style = MaterialTheme.typography.labelSmall,
                    color = DiscordPalette.EmeraldLive
                )
            }

            Surface(
                shape = CircleShape,
                color = DiscordPalette.EmeraldLive.copy(alpha = 0.2f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Groups,
                        contentDescription = null,
                        tint = DiscordPalette.EmeraldLive,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = participants.size.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = DiscordPalette.EmeraldLive
                    )
                }
            }
        }

        // Notice emphasizing group multi-person call when < 2 users are in the room
        AnimatedVisibility(visible = participants.size < 2) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                color = DiscordPalette.CardDark
            ) {
                Text(
                    text = AppL10nClass.waitingForGroupNotice(language),
                    style = MaterialTheme.typography.bodySmall,
                    color = DiscordPalette.TextMuted,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        // Video Stage / Discord Grid
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            val isWide = maxWidth >= 600.dp

            if (focusedParticipant != null && participants.size > 1) {
                val others = participants.filter { it.userId != focusedParticipant.userId }
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isMe = focusedParticipant.userId == localUid
                    val track = if (isMe) localTrack else remoteTracks[focusedParticipant.userId]
                    DiscordParticipantTile(
                        participant = focusedParticipant,
                        isLocal = isMe,
                        videoTrack = track,
                        eglContext = classViewModel.eglContext,
                        mirrorVideo = isMe && isFrontCamera,
                        language = language,
                        onClick = { classViewModel.toggleFocusParticipant(focusedParticipant.userId) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )

                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(128.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(others, key = { it.userId }) { p ->
                            val tileMe = p.userId == localUid
                            val tileTrack = if (tileMe) localTrack else remoteTracks[p.userId]
                            DiscordParticipantTile(
                                participant = p,
                                isLocal = tileMe,
                                videoTrack = tileTrack,
                                eglContext = classViewModel.eglContext,
                                mirrorVideo = tileMe && isFrontCamera,
                                language = language,
                                onClick = { classViewModel.toggleFocusParticipant(p.userId) },
                                modifier = Modifier
                                    .width(156.dp)
                                    .height(128.dp)
                            )
                        }
                    }
                }
            } else {
                val columns = when {
                    participants.size <= 1 -> 1
                    participants.size == 2 && !isWide -> 1
                    isWide && participants.size >= 5 -> 3
                    else -> 2
                }
                val tileHeight = when {
                    participants.size <= 1 -> (maxHeight - 8.dp).coerceAtLeast(240.dp)
                    participants.size == 2 && !isWide -> ((maxHeight - 16.dp) / 2f).coerceAtLeast(180.dp)
                    participants.size <= 4 -> ((maxHeight - 18.dp) / 2f).coerceAtLeast(168.dp)
                    else -> 190.dp
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(participants, key = { it.userId }) { p ->
                        val isMe = p.userId == localUid
                        val track = if (isMe) localTrack else remoteTracks[p.userId]
                        DiscordParticipantTile(
                            participant = p,
                            isLocal = isMe,
                            videoTrack = track,
                            eglContext = classViewModel.eglContext,
                            mirrorVideo = isMe && isFrontCamera,
                            language = language,
                            onClick = { classViewModel.toggleFocusParticipant(p.userId) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(tileHeight)
                        )
                    }
                }
            }
        }

        // Bottom Discord Call Control Dock
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            shape = RoundedCornerShape(28.dp),
            color = DiscordPalette.CardDark,
            tonalElevation = 6.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DiscordControlButton(
                    icon = if (isCameraOn) Icons.Default.Videocam else Icons.Default.VideocamOff,
                    active = isCameraOn,
                    onClick = { classViewModel.toggleCamera() },
                    testTag = "discord_cam_btn"
                )
                DiscordControlButton(
                    icon = Icons.Default.Cameraswitch,
                    active = false,
                    onClick = { classViewModel.switchCamera() },
                    testTag = "discord_flip_cam_btn"
                )
                DiscordControlButton(
                    icon = if (isMicOn) Icons.Default.Mic else Icons.Default.MicOff,
                    active = isMicOn,
                    onClick = { classViewModel.toggleMic() },
                    testTag = "discord_mic_btn"
                )
                DiscordControlButton(
                    icon = if (isDeafened) Icons.Default.HeadsetOff else Icons.Default.Headphones,
                    active = isDeafened,
                    activeColor = DiscordPalette.HangupRed,
                    onClick = { classViewModel.toggleDeafen() },
                    testTag = "discord_deafen_btn"
                )

                Surface(
                    onClick = { classViewModel.leaveCall() },
                    shape = CircleShape,
                    color = DiscordPalette.HangupRed,
                    modifier = Modifier
                        .size(width = 64.dp, height = 50.dp)
                        .testTag("discord_hangup_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.CallEnd,
                            contentDescription = AppL10nClass.leaveBtn(language),
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscordControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    activeColor: Color = DiscordPalette.TextPrimary,
    onClick: () -> Unit,
    testTag: String
) {
    val bg = if (active && activeColor == DiscordPalette.HangupRed) {
        DiscordPalette.HangupRed.copy(alpha = 0.25f)
    } else if (active) {
        Color.White.copy(alpha = 0.14f)
    } else {
        DiscordPalette.ControlIdle
    }
    val fg = if (active) activeColor else DiscordPalette.TextMuted

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bg,
        modifier = Modifier
            .size(50.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun DiscordParticipantTile(
    participant: FirestoreCallParticipant,
    isLocal: Boolean,
    videoTrack: VideoTrack?,
    eglContext: EglBase.Context,
    mirrorVideo: Boolean,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSpeaking = participant.speaking && participant.micOn && !participant.deafened
    val borderColor = if (isSpeaking) DiscordPalette.EmeraldLive else DiscordPalette.TileBorderIdle
    val borderWidth = if (isSpeaking) 2.5.dp else 1.dp
    val initial = participant.displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
    val label = if (isLocal) {
        AppL10nClass.youSuffix(participant.displayName.ifBlank { "Student" }, language)
    } else {
        participant.displayName.ifBlank { "Student" }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(DiscordPalette.CardDark)
            .border(borderWidth, borderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("discord_tile_${participant.userId}")
    ) {
        if (participant.cameraOn && videoTrack != null) {
            WebRtcVideoSurface(
                videoTrack = videoTrack,
                eglContext = eglContext,
                mirror = mirrorVideo,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // Bottom participant name + mic/deafen pill
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp),
            shape = RoundedCornerShape(10.dp),
            color = Color.Black.copy(alpha = 0.62f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = DiscordPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!participant.micOn) {
                    Icon(
                        imageVector = Icons.Default.MicOff,
                        contentDescription = null,
                        tint = DiscordPalette.HangupRed,
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (participant.deafened) {
                    Icon(
                        imageVector = Icons.Default.HeadsetOff,
                        contentDescription = null,
                        tint = DiscordPalette.HangupRed,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WebRtcVideoSurface(
    videoTrack: VideoTrack,
    eglContext: EglBase.Context,
    mirror: Boolean,
    modifier: Modifier = Modifier
) {
    key(eglContext) {
        AndroidView(
            modifier = modifier,
            factory = { ctx ->
                TextureVideoRenderer(ctx).apply {
                    init(eglContext)
                    setMirror(mirror)
                    attachTrack(videoTrack)
                }
            },
            update = { renderer ->
                renderer.setMirror(mirror)
                renderer.attachTrack(videoTrack)
            },
            onRelease = { renderer ->
                renderer.release()
            }
        )
    }
}

private class TextureVideoRenderer(context: Context) :
    TextureView(context),
    TextureView.SurfaceTextureListener,
    VideoSink {

    private val eglRenderer = EglRenderer("TablicsTextureVideo")
    private var isInitialized = false
    private var currentTrack: VideoTrack? = null

    init {
        isOpaque = false
        surfaceTextureListener = this
    }

    fun init(sharedContext: EglBase.Context) {
        if (isInitialized) return
        isInitialized = true
        eglRenderer.init(sharedContext, EglBase.CONFIG_PLAIN, GlRectDrawer())
        surfaceTexture?.let { tex ->
            if (width > 0 && height > 0) {
                eglRenderer.setLayoutAspectRatio(width.toFloat() / height.toFloat())
            }
            eglRenderer.createEglSurface(tex)
        }
    }

    fun setMirror(mirror: Boolean) {
        if (isInitialized) {
            eglRenderer.setMirror(mirror)
        }
    }

    fun attachTrack(track: VideoTrack?) {
        if (currentTrack == track) return
        try {
            currentTrack?.removeSink(this)
        } catch (_: Exception) {
        }
        currentTrack = track
        if (track != null) {
            try {
                track.addSink(this)
            } catch (_: Exception) {
            }
        } else if (isInitialized) {
            eglRenderer.clearImage()
        }
    }

    override fun onFrame(frame: VideoFrame) {
        if (isInitialized) {
            eglRenderer.onFrame(frame)
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (isInitialized && w > 0 && h > 0) {
            eglRenderer.setLayoutAspectRatio(w.toFloat() / h.toFloat())
        }
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        if (!isInitialized) return
        if (width > 0 && height > 0) {
            eglRenderer.setLayoutAspectRatio(width.toFloat() / height.toFloat())
        }
        eglRenderer.createEglSurface(surface)
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        if (isInitialized && width > 0 && height > 0) {
            eglRenderer.setLayoutAspectRatio(width.toFloat() / height.toFloat())
        }
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        if (isInitialized) {
            val latch = CountDownLatch(1)
            eglRenderer.releaseEglSurface { latch.countDown() }
            try {
                latch.await(500, TimeUnit.MILLISECONDS)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    fun release() {
        surfaceTextureListener = null
        attachTrack(null)
        if (isInitialized) {
            isInitialized = false
            try {
                val latch = CountDownLatch(1)
                eglRenderer.releaseEglSurface { latch.countDown() }
                latch.await(500, TimeUnit.MILLISECONDS)
            } catch (_: Exception) {
            }
            try {
                eglRenderer.release()
            } catch (_: Exception) {
            }
        }
    }
}

@Composable
fun DiscordMinimizedCallBanner(
    roomTitle: String,
    participantCount: Int,
    language: AppLanguage,
    onReturnToCall: () -> Unit,
    onHangUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clickable(onClick = onReturnToCall)
            .testTag("discord_minimized_call_banner"),
        shape = RoundedCornerShape(20.dp),
        color = DiscordPalette.BgDark,
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(DiscordPalette.EmeraldLive)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = AppL10nClass.callConnectedBanner(
                    roomTitle.ifBlank { AppL10nClass.defaultGeneralRoomTitle(language) },
                    participantCount.coerceAtLeast(1),
                    language
                ),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = DiscordPalette.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onReturnToCall,
                modifier = Modifier.testTag("discord_banner_expand_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.OpenInFull,
                    contentDescription = AppL10nClass.tapToReturnToCall(language),
                    tint = DiscordPalette.EmeraldLive
                )
            }
            IconButton(
                onClick = onHangUp,
                modifier = Modifier.testTag("discord_banner_hangup_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.CallEnd,
                    contentDescription = AppL10nClass.leaveBtn(language),
                    tint = DiscordPalette.HangupRed
                )
            }
        }
    }
}
