package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Lesson
import com.example.ui.localization.AppL10nDialogsExtra
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.LessonThemeHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeworkDialog(
    lesson: Lesson,
    language: AppLanguage,
    onSaveHomework: (homeworkText: String, isDone: Boolean, isControlWork: Boolean, controlWorkTopic: String) -> Unit,
    onDismiss: () -> Unit
) {
    var homeworkText by remember { mutableStateOf(lesson.homework) }
    var isDone by remember { mutableStateOf(lesson.isHomeworkDone) }
    var isControlWork by remember { mutableStateOf(lesson.isControlWork) }
    var controlWorkTopic by remember { mutableStateOf(lesson.controlWorkTopic) }

    val parsedColor = try {
        Color(android.graphics.Color.parseColor(lesson.colorHex))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.primary
    }

    val quickTemplates = remember(language) { AppL10nDialogsExtra.hwQuickTemplates(language) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = BubbleShapes.Card,
        modifier = Modifier.testTag("homework_dialog"),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = parsedColor.copy(alpha = 0.2f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = LessonThemeHelper.getIconEmoji(lesson.iconName),
                                fontSize = 20.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "${AppL10nDialogsExtra.hwShortPrefix(language)} • ${lesson.subject}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${Strings.dayName(lesson.dayOfWeek, language)} • ${lesson.startTime}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Checkbox: Marked as completed (Сделано / Не сделано)
                Surface(
                    shape = BubbleShapes.Inner,
                    color = if (isDone) Color(0xFFDCFCE7) else Color(0xFFF1F5F9),
                    border = BorderStroke(1.2.dp, if (isDone) Color(0xFF22C55E) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(BubbleShapes.Inner)
                        .clickable { isDone = !isDone }
                        .testTag("homework_done_toggle")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isDone) Icons.Default.AssignmentTurnedIn else Icons.AutoMirrored.Filled.Assignment,
                                contentDescription = null,
                                tint = if (isDone) Color(0xFF15803D) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (isDone) AppL10nDialogsExtra.statusDone(language) else AppL10nDialogsExtra.statusNotDone(language),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDone) Color(0xFF15803D) else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isDone) AppL10nDialogsExtra.doneCheckSub(language) else AppL10nDialogsExtra.notDoneCheckSub(language),
                                    fontSize = 11.sp,
                                    color = if (isDone) Color(0xFF166534) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Checkbox(
                            checked = isDone,
                            onCheckedChange = { isDone = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = Color(0xFF16A34A),
                                uncheckedColor = MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.testTag("homework_checkbox")
                        )
                    }
                }

                // Control Work (Контрольная работа) Toggle & Mention
                Surface(
                    shape = BubbleShapes.Inner,
                    color = if (isControlWork) Color(0xFFFEF2F2) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, if (isControlWork) Color(0xFFEF4444) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("homework_control_work_toggle")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(BubbleShapes.Pill)
                                .clickable { isControlWork = !isControlWork },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = if (isControlWork) Color(0xFFDC2626) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = AppL10nDialogsExtra.controlWorkTitle(language),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isControlWork) Color(0xFFB91C1C) else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = AppL10nDialogsExtra.controlWorkSub(language),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Switch(
                                checked = isControlWork,
                                onCheckedChange = { isControlWork = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Color(0xFFDC2626)
                                )
                            )
                        }

                        if (isControlWork) {
                            OutlinedTextField(
                                value = controlWorkTopic,
                                onValueChange = { controlWorkTopic = it },
                                label = { Text(AppL10nDialogsExtra.controlWorkTopicLabel(language)) },
                                placeholder = { Text(AppL10nDialogsExtra.controlWorkTopicPlaceholder(language)) },
                                singleLine = true,
                                shape = BubbleShapes.Inner,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("control_work_topic_input")
                            )
                        }
                    }
                }

                // Input Field for Homework
                OutlinedTextField(
                    value = homeworkText,
                    onValueChange = { homeworkText = it },
                    label = { Text(AppL10nDialogsExtra.hwTextLabel(language)) },
                    placeholder = { Text(AppL10nDialogsExtra.hwTextPlaceholder(language)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("homework_input_field"),
                    minLines = 3,
                    maxLines = 5,
                    shape = BubbleShapes.Inner,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )

                // Quick Suggestion Chips
                Text(
                    text = AppL10nDialogsExtra.quickTemplatesLabel(language),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickTemplates.forEach { template ->
                        Surface(
                            shape = BubbleShapes.Pill,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .clip(BubbleShapes.Pill)
                                .clickable {
                                    homeworkText = if (homeworkText.isBlank()) {
                                        template
                                    } else {
                                        "$homeworkText, $template"
                                    }
                                }
                        ) {
                            Text(
                                text = template,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Auto-reset info banner
                Surface(
                    shape = BubbleShapes.Inner,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = AppL10nDialogsExtra.hwAutoResetBanner(language),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveHomework(homeworkText.trim(), isDone, isControlWork, controlWorkTopic.trim())
                    onDismiss()
                },
                shape = BubbleShapes.Pill,
                modifier = Modifier.testTag("save_homework_btn")
            ) {
                Text(Strings.save(language), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (lesson.homework.isNotBlank() || lesson.isControlWork) {
                    TextButton(
                        onClick = {
                            onSaveHomework("", false, false, "")
                            onDismiss()
                        }
                    ) {
                        Text(AppL10nDialogsExtra.clearBtn(language), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(Strings.cancel(language))
                }
            }
        }
    )
}
