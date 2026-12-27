package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.NavTab
import com.example.ui.ScheduleViewModel
import com.example.ui.ai.AssistantAction
import com.example.ui.ai.ChatMessage
import com.example.ui.ai.MessageSender
import com.example.ui.ai.parseHexMarkdown
import com.example.ui.localization.AppL10nAuthAi
import com.example.ui.localization.AppL10nExtras
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.bubbleGlow
import com.example.ui.theme.bubbleGlowBorder

// Gemini + ChatGPT hybrid gradient theme
private val GeminiBlue = Color(0xFF4285F4)
private val GeminiCyan = Color(0xFF06B6D4)
private val GeminiPurple = Color(0xFF8B5CF6)
private val HexGradient = Brush.linearGradient(
    listOf(GeminiBlue, GeminiCyan, GeminiPurple)
)

@Composable
fun ChatGptScreen(
    viewModel: ScheduleViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val messages by viewModel.chatMessages.collectAsState()
    val isThinking by viewModel.isAiThinking.collectAsState()
    val language by viewModel.language.collectAsState()
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    // Speech-to-Text launcher for voice input
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                inputText = spokenText
                viewModel.sendAiMessage(spokenText)
            }
        }
    }

    // Auto-scroll on new message
    LaunchedEffect(messages.size, isThinking) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
            .testTag("chatgpt_screen")
    ) {
        // --- TOP HEADER BAR (Bubble surface with soft glow) ---
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .bubbleGlow(
                    shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
                    elevation = 10.dp,
                    glowAlpha = 0.16f
                ),
            shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            border = bubbleGlowBorder(alpha = 0.28f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(HexGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Hex",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = BubbleShapes.Pill,
                                color = Color(0xFFEEF2FF),
                                border = BorderStroke(1.dp, Color(0xFFC7D2FE))
                            ) {
                                Text(
                                    text = "AI",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF4338CA),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = AppL10nAuthAi.aiHeaderSubtitle(language),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = { viewModel.clearChatHistory() },
                    modifier = Modifier.testTag("chatgpt_clear_chat")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = AppL10nExtras.chatClearCd(language),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // --- MESSAGES LIST ---
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                MessageBubble(
                    message = msg,
                    language = language,
                    onNavigateToSchedule = { viewModel.selectTab(NavTab.SCHEDULE) }
                )
            }

            if (isThinking) {
                item {
                    ThinkingIndicator(language = language)
                }
            }

            // Bottom spacer so dock doesn't obscure last message
            item {
                Spacer(modifier = Modifier.height(72.dp))
            }
        }

        // --- INPUT BAR (Bubble Capsule with Voice Input & Send) ---
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 82.dp)
                .bubbleGlow(shape = BubbleShapes.Pill, elevation = 10.dp, glowAlpha = 0.20f),
            shape = BubbleShapes.Pill,
            color = MaterialTheme.colorScheme.surface,
            border = bubbleGlowBorder(alpha = 0.32f),
            shadowElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Voice Input Microphone Button (48dp touch target, circular visual)
                IconButton(
                    onClick = {
                        try {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Strings.speechLocaleTag(language))
                                putExtra(RecognizerIntent.EXTRA_PROMPT, AppL10nAuthAi.voicePrompt(language))
                            }
                            speechLauncher.launch(intent)
                        } catch (_: Exception) {
                            Toast.makeText(context, AppL10nAuthAi.micUnavailableToast(language), Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.testTag("voice_input_mic_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEEF2FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = AppL10nExtras.voiceInputCd(language),
                            tint = GeminiBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = AppL10nAuthAi.aiChatPlaceholder(language),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chatgpt_input_field"),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )

                // Send Button (48dp touch target, circular visual)
                IconButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            viewModel.sendAiMessage(inputText)
                            inputText = ""
                        }
                    },
                    enabled = inputText.isNotBlank(),
                    modifier = Modifier.testTag("chatgpt_send_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (inputText.isNotBlank()) HexGradient
                                else Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = AppL10nExtras.sendCd(language),
                            tint = if (inputText.isNotBlank()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MessageBubble(
    message: ChatMessage,
    language: AppLanguage,
    onNavigateToSchedule: () -> Unit
) {
    val isUser = message.sender == MessageSender.USER

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(HexGradient),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier.fillMaxWidth(if (isUser) 0.82f else 0.88f),
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
        ) {
            // Bubble chatbox with distinctive 32dp rounded corners & soft glow
            val bubbleShape = if (isUser) {
                RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomStart = 32.dp, bottomEnd = 10.dp)
            } else {
                RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomStart = 10.dp, bottomEnd = 32.dp)
            }
            Surface(
                modifier = Modifier.bubbleGlow(shape = bubbleShape, elevation = 6.dp, glowAlpha = if (isUser) 0.22f else 0.12f),
                shape = bubbleShape,
                color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = if (isUser) bubbleGlowBorder(glowColor = Color.White, alpha = 0.30f) else bubbleGlowBorder(alpha = 0.25f),
                shadowElevation = 0.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (isUser) {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            lineHeight = 21.sp
                        )
                    } else {
                        val formatted = remember(message.text) { parseHexMarkdown(message.text) }
                        Text(
                            text = formatted,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 21.sp
                        )
                    }

                    // Optional Action Banner (if lesson was added or deleted)
                    val action = message.action
                    if (action != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        when (action) {
                            is AssistantAction.LessonAdded -> {
                                ActionCard(
                                    title = AppL10nExtras.aiActionAddedTitle(language),
                                    subtitle = "${action.lesson.subject} • ${action.lesson.startTime}–${action.lesson.endTime}",
                                    badge = AppL10nExtras.aiActionAddedBadge(Strings.dayShortName(action.lesson.dayOfWeek, language), language),
                                    onActionClick = onNavigateToSchedule
                                )
                            }
                            is AssistantAction.LessonDeleted -> {
                                ActionCard(
                                    title = AppL10nExtras.aiActionDeletedTitle(language),
                                    subtitle = "${action.lesson.subject} (${action.lesson.startTime})",
                                    badge = AppL10nExtras.aiActionDeletedBadge(language),
                                    onActionClick = onNavigateToSchedule
                                )
                            }
                            is AssistantAction.HomeworkUpdated -> {
                                ActionCard(
                                    title = AppL10nExtras.aiActionHwUpdatedTitle(language),
                                    subtitle = "${action.subject}: ${action.homework}",
                                    badge = AppL10nExtras.aiActionHwSavedBadge(language),
                                    onActionClick = onNavigateToSchedule
                                )
                            }
                            is AssistantAction.HomeworkCompleted -> {
                                ActionCard(
                                    title = AppL10nExtras.aiActionHwDoneTitle(language),
                                    subtitle = action.subject,
                                    badge = AppL10nExtras.aiActionDoneBadge(language),
                                    onActionClick = onNavigateToSchedule
                                )
                            }
                            is AssistantAction.ScheduleCleared -> {
                                ActionCard(
                                    title = AppL10nExtras.aiActionClearedTitle(language),
                                    subtitle = AppL10nExtras.aiActionClearedSub(language),
                                    badge = AppL10nExtras.aiActionClearedBadge(language),
                                    onActionClick = onNavigateToSchedule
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
fun ActionCard(
    title: String,
    subtitle: String,
    badge: String,
    onActionClick: () -> Unit
) {
    Card(
        shape = BubbleShapes.Inner,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(BubbleShapes.Inner)
            .clickable { onActionClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(text = title, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(text = subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Surface(
                shape = BubbleShapes.Pill,
                color = MaterialTheme.colorScheme.primary
            ) {
                Text(
                    text = badge,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun ThinkingIndicator(language: AppLanguage) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Row(
        modifier = Modifier.padding(start = 42.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = GeminiBlue.copy(alpha = alpha)
        )
        Text(
            text = AppL10nAuthAi.aiThinking(language),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = GeminiBlue.copy(alpha = alpha)
        )
    }
}
