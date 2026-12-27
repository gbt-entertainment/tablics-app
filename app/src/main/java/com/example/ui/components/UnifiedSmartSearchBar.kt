package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.remember
import com.example.ui.ai.AssistantAction
import com.example.ui.ai.ChatMessage
import com.example.ui.ai.parseHexMarkdown
import com.example.ui.localization.AppL10nAuthAi
import com.example.ui.localization.AppL10nExtras
import com.example.ui.localization.AppL10nExtras2
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.bubbleGlow
import com.example.ui.theme.bubbleGlowBorder

private val HexBlue = Color(0xFF4285F4)
private val HexCyan = Color(0xFF06B6D4)
private val HexPurple = Color(0xFF8B5CF6)
private val HexAccentBrush = Brush.linearGradient(listOf(HexBlue, HexCyan, HexPurple))

@Composable
fun UnifiedSmartSearchBar(
    query: String,
    language: AppLanguage,
    isAiModeActive: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String, Boolean) -> Unit,
    onToggleHexPanel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                onSubmitQuery(spoken, true)
            }
        }
    }

    val borderBrush = if (isAiModeActive || query.isNotBlank()) {
        HexAccentBrush
    } else {
        SolidColor(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    }

    Surface(
        modifier = modifier
            .height(54.dp)
            .bubbleGlow(
                shape = BubbleShapes.Pill,
                glowColor = if (isAiModeActive) HexBlue else MaterialTheme.colorScheme.primary,
                elevation = 8.dp,
                glowAlpha = if (isAiModeActive) 0.24f else 0.14f
            )
            .testTag("unified_smart_search_bar"),
        shape = BubbleShapes.Pill,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.3.dp, borderBrush)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Hex AI + Search unified indicator button
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (isAiModeActive) HexAccentBrush else Brush.linearGradient(listOf(HexBlue.copy(alpha = 0.14f), HexPurple.copy(alpha = 0.14f))))
                    .clickable {
                        if (query.isNotBlank()) {
                            keyboardController?.hide()
                            onSubmitQuery(query, false)
                        } else {
                            onToggleHexPanel()
                        }
                    }
                    .testTag("smart_search_hex_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isAiModeActive) Icons.Default.AutoAwesome else Icons.Default.Search,
                    contentDescription = AppL10nExtras.searchOrAiHint(language),
                    tint = if (isAiModeActive) Color.White else HexBlue,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Compact inline text input
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = AppL10nAuthAi.smartBarPlaceholder(language),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (query.isNotBlank()) {
                                keyboardController?.hide()
                                onSubmitQuery(query, false)
                            }
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("schedule_search_input")
                )
            }

            if (query.isNotBlank()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier
                        .size(30.dp)
                        .testTag("smart_search_clear_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = AppL10nExtras.chatClearCd(language),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Voice command & search button
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(HexBlue.copy(alpha = 0.12f))
                    .clickable {
                        try {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                )
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE,
                                    Strings.speechLocaleTag(language)
                                )
                                putExtra(
                                    RecognizerIntent.EXTRA_PROMPT,
                                    AppL10nAuthAi.voicePrompt(language)
                                )
                            }
                            speechLauncher.launch(intent)
                        } catch (_: Exception) {
                            Toast.makeText(
                                context,
                                AppL10nAuthAi.micUnavailableToast(language),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                    .testTag("smart_search_mic_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = AppL10nExtras.voiceInputCd(language),
                    tint = HexBlue,
                    modifier = Modifier.size(18.dp)
                )
            }

            if (query.isNotBlank()) {
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(HexAccentBrush)
                        .clickable {
                            keyboardController?.hide()
                            onSubmitQuery(query, false)
                        }
                        .testTag("smart_search_ask_hex_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = AppL10nExtras.sendCd(language),
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SmartSearchHexAssistantPanel(
    visible: Boolean,
    isThinking: Boolean,
    latestReply: ChatMessage?,
    language: AppLanguage,
    onOpenFullChat: () -> Unit,
    onNavigateToSchedule: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        Card(
            shape = BubbleShapes.Card,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.3.dp, HexAccentBrush),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .bubbleGlow(shape = BubbleShapes.Card, glowColor = HexBlue, elevation = 10.dp, glowAlpha = 0.22f)
                .animateContentSize(spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                .testTag("smart_search_hex_panel")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(HexAccentBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column {
                            Text(
                                text = AppL10nExtras.smartSearchTitle(language),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = AppL10nExtras.smartSearchSub(language),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("smart_search_hex_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = AppL10nExtras2.hideBtn(language),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (isThinking) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 6.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = HexBlue
                        )
                        Text(
                            text = AppL10nAuthAi.smartBarProcessing(language),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = HexBlue
                        )
                    }
                } else if (latestReply != null) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = bubbleGlowBorder(alpha = 0.20f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val formattedReply = remember(latestReply.text) { parseHexMarkdown(latestReply.text) }
                            Text(
                                text = formattedReply,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 19.sp
                            )

                            val action = latestReply.action
                            if (action != null) {
                                val actionSummary = when (action) {
                                    is AssistantAction.LessonAdded -> AppL10nExtras.smartActionAdded(action.lesson.subject, action.lesson.startTime, language)
                                    is AssistantAction.LessonDeleted -> AppL10nExtras.smartActionDeleted(action.lesson.subject, language)
                                    is AssistantAction.HomeworkUpdated -> AppL10nExtras.smartActionHw(action.subject, language)
                                    is AssistantAction.HomeworkCompleted -> AppL10nExtras.smartActionDone(action.subject, language)
                                    is AssistantAction.ScheduleCleared -> AppL10nExtras.aiActionClearedTitle(language)
                                }
                                Surface(
                                    shape = BubbleShapes.Pill,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .clip(BubbleShapes.Pill)
                                        .clickable { onNavigateToSchedule() }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarMonth,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = actionSummary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onOpenFullChat,
                        modifier = Modifier.testTag("smart_search_open_full_chat_btn")
                    ) {
                        Text(
                            text = AppL10nAuthAi.smartBarOpenFullChat(language),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}
