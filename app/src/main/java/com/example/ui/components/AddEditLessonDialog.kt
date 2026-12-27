package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.LessonTemplate
import com.example.ui.localization.AppL10nCatalogs
import com.example.ui.localization.AppL10nCore
import com.example.ui.localization.AppL10nDialogs
import com.example.ui.localization.AppL10nDialogsExtra
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.LessonThemeHelper
import com.example.ui.theme.PRESET_LESSON_COLORS
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditLessonDialog(
    initialLesson: Lesson? = null,
    defaultDay: Int = 1,
    language: AppLanguage = AppLanguage.EN,
    templates: List<LessonTemplate> = emptyList(),
    bellOffsetMinutes: Int = 0,
    onSaveAsTemplate: ((LessonTemplate) -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onSave: (Lesson) -> Unit,
    onDismiss: () -> Unit
) {
    var subject by remember { mutableStateOf(initialLesson?.subject ?: "") }
    var teacher by remember { mutableStateOf(initialLesson?.teacher ?: "") }
    var classroom by remember { mutableStateOf(initialLesson?.classroom ?: "") }
    var dayOfWeek by remember { mutableIntStateOf(initialLesson?.dayOfWeek ?: defaultDay) }
    val defaultStart = initialLesson?.startTime ?: "08:30"
    val defaultEnd = initialLesson?.endTime ?: "09:15"
    var startTime by remember { mutableStateOf(defaultStart) }
    var endTime by remember { mutableStateOf(defaultEnd) }
    val initialMinutes = remember(startTime) {
        val parts = startTime.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 8
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 30
        h * 60 + m
    }
    var selectedShift by remember {
        mutableStateOf(if (initialMinutes >= 13 * 60) com.example.data.SchoolShift.SECOND else com.example.data.SchoolShift.FIRST)
    }
    var lessonType by remember { mutableStateOf(initialLesson?.type ?: "Урок") }
    var selectedColorHex by remember { mutableStateOf(initialLesson?.colorHex ?: "#4F46E5") }
    var selectedIcon by remember { mutableStateOf(initialLesson?.iconName ?: "book") }
    var homework by remember { mutableStateOf(initialLesson?.homework ?: "") }
    var isHomeworkDone by remember { mutableStateOf(initialLesson?.isHomeworkDone ?: false) }
    var note by remember { mutableStateOf(initialLesson?.note ?: "") }
    var saveAsTemplateChecked by remember { mutableStateOf(false) }

    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val days = (1..7).map { it to Strings.dayShortName(it, language) }

    fun addMinutesToTime(start: String, durationMinutes: Int): String {
        val parts = start.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 8
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 30
        val totalM = (h * 60 + m + durationMinutes) % (24 * 60)
        val endH = totalM / 60
        val endM = totalM % 60
        return String.format(Locale.getDefault(), "%02d:%02d", endH, endM)
    }

    if (showStartTimePicker) {
        ExpressiveTimePickerDialog(
            title = "${Strings.startTime(language)}:",
            initialTime = startTime,
            bellOffsetMinutes = bellOffsetMinutes,
            language = language,
            onTimeSelected = {
                startTime = it
                endTime = addMinutesToTime(it, 45)
                showStartTimePicker = false
            },
            onDismiss = { showStartTimePicker = false }
        )
    }

    if (showEndTimePicker) {
        ExpressiveTimePickerDialog(
            title = "${Strings.endTime(language)}:",
            initialTime = endTime,
            bellOffsetMinutes = bellOffsetMinutes,
            language = language,
            onTimeSelected = {
                endTime = it
                showEndTimePicker = false
            },
            onDismiss = { showEndTimePicker = false }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = BubbleShapes.Card,
        title = {
            Text(
                text = if (initialLesson == null) Strings.addLesson(language) else Strings.editLesson(language),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Templates quick selection
                if (templates.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = AppL10nDialogsExtra.quickInsertTemplate(language),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            templates.forEach { t ->
                                Surface(
                                    shape = BubbleShapes.Pill,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .clip(BubbleShapes.Pill)
                                        .clickable {
                                            subject = t.subject
                                            if (t.teacher.isNotBlank()) teacher = t.teacher
                                            lessonType = t.type
                                            selectedColorHex = t.colorHex
                                            selectedIcon = t.iconName
                                            if (t.classroom.isNotBlank()) classroom = t.classroom
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(LessonThemeHelper.getIconEmoji(t.iconName), fontSize = 16.sp)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(t.subject, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Day of Week Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    days.forEach { (num, name) ->
                        val isSelected = dayOfWeek == num
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 2.dp)
                                .clip(BubbleShapes.Pill)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable { dayOfWeek = num }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = name,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Subject Name Input
                OutlinedTextField(
                    value = subject,
                    onValueChange = {
                        subject = it
                        errorText = null
                    },
                    label = { Text(Strings.subjectName(language)) },
                    singleLine = true,
                    shape = BubbleShapes.Inner,
                    leadingIcon = {
                        Text(
                            text = LessonThemeHelper.getIconEmoji(selectedIcon),
                            fontSize = 20.sp,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lesson_subject_input")
                )

                // Lesson Type chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = AppL10nDialogsExtra.lessonTypeHeader(language),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Урок", "Лекция", "Практика", "Лабораторная", "Семинар", "Консультация", "Факультатив").forEach { typeName ->
                            FilterChip(
                                selected = lessonType.equals(typeName, ignoreCase = true),
                                onClick = { lessonType = typeName },
                                label = { Text(AppL10nDialogs.localizeLessonType(typeName, language), fontSize = 12.sp) }
                            )
                        }
                    }
                }

                // School Shift Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = AppL10nCore.studyShiftLabel(language),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(com.example.data.SchoolShift.FIRST, com.example.data.SchoolShift.SECOND).forEach { shift ->
                                val isSelected = selectedShift == shift
                                val shiftIdx = if (shift == com.example.data.SchoolShift.SECOND) 2 else 1
                                Surface(
                                    shape = BubbleShapes.Pill,
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                    modifier = Modifier
                                        .clip(BubbleShapes.Pill)
                                        .clickable { selectedShift = shift }
                                ) {
                                    Text(
                                        text = AppL10nCatalogs.shiftTitle(shiftIdx, language),
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Quick Bell Chips for the selected shift
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        com.example.data.SchoolShift.getBellsForShift(selectedShift).forEach { slot ->
                            val isCurrentSlot = startTime == slot.start && endTime == slot.end
                            Surface(
                                shape = BubbleShapes.Pill,
                                color = if (isCurrentSlot) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .clip(BubbleShapes.Pill)
                                    .clickable {
                                        startTime = slot.start
                                        endTime = slot.end
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = AppL10nCatalogs.lessonSlotLabel(slot.lessonNum, language),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCurrentSlot) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "(${slot.start})",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isCurrentSlot) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Time Pickers Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showStartTimePicker = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("start_time_btn"),
                        shape = BubbleShapes.Pill
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                Strings.startTime(language),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                startTime,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { showEndTimePicker = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("end_time_btn"),
                        shape = BubbleShapes.Pill
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                Strings.endTime(language),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                endTime,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Teacher
                OutlinedTextField(
                    value = teacher,
                    onValueChange = { teacher = it },
                    label = { Text(Strings.teacher(language)) },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    singleLine = true,
                    shape = BubbleShapes.Inner,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lesson_teacher_input")
                )

                // --- HOMEWORK SECTION ---
                Surface(
                    shape = BubbleShapes.Inner,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Assignment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = Strings.homework(language),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (homework.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(BubbleShapes.Pill)
                                        .clickable { isHomeworkDone = !isHomeworkDone }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isHomeworkDone) Icons.Default.CheckCircle
                                        else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (isHomeworkDone) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = Strings.homeworkDone(language),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = homework,
                            onValueChange = { homework = it },
                            placeholder = { Text(Strings.homeworkPlaceholder(language), fontSize = 12.sp) },
                            maxLines = 3,
                            shape = BubbleShapes.Inner,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lesson_homework_input")
                        )
                    }
                }

                // --- NOTES SECTION ---
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(Strings.notes(language)) },
                    placeholder = { Text(Strings.notesPlaceholder(language)) },
                    leadingIcon = { Icon(Icons.Default.Notes, contentDescription = null) },
                    maxLines = 2,
                    shape = BubbleShapes.Inner,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lesson_note_input")
                )

                // --- ICON SELECTION ---
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        AppL10nDialogsExtra.lessonIconLabel(language),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LessonThemeHelper.availableIcons.forEach { iconItem ->
                            val isSelected = selectedIcon == iconItem.id
                            Surface(
                                shape = BubbleShapes.Pill,
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier
                                    .clip(BubbleShapes.Pill)
                                    .clickable { selectedIcon = iconItem.id }
                            ) {
                                Text(
                                    text = iconItem.emoji,
                                    fontSize = 20.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // --- COLOR SELECTION ---
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        Strings.color(language),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LessonThemeHelper.availableColors.forEach { hex ->
                            val isSelected = selectedColorHex.equals(hex, ignoreCase = true)
                            val color = try {
                                Color(android.graphics.Color.parseColor(hex))
                            } catch (_: Exception) {
                                MaterialTheme.colorScheme.primary
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColorHex = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Save as template checkbox
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(BubbleShapes.Pill)
                        .clickable { saveAsTemplateChecked = !saveAsTemplateChecked },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = saveAsTemplateChecked,
                        onCheckedChange = { saveAsTemplateChecked = it }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(AppL10nDialogsExtra.saveAsTemplateLabel(language), style = MaterialTheme.typography.bodySmall)
                }

                if (errorText != null) {
                    Text(
                        text = errorText ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (initialLesson != null && onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        shape = BubbleShapes.Pill,
                        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lesson_dialog_delete_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = AppL10nDialogsExtra.deleteLessonBtn(language),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = AppL10nDialogsExtra.deleteLessonBtn(language),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (subject.isBlank()) {
                        errorText = AppL10nDialogsExtra.enterSubjectError(language)
                        return@Button
                    }
                    val lesson = Lesson(
                        id = initialLesson?.id ?: 0,
                        subject = subject.trim(),
                        teacher = teacher.trim(),
                        classroom = classroom.trim(),
                        dayOfWeek = dayOfWeek,
                        startTime = startTime,
                        endTime = endTime,
                        type = lessonType.trim().ifBlank { "Урок" },
                        colorHex = selectedColorHex,
                        homework = homework.trim(),
                        isHomeworkDone = isHomeworkDone,
                        note = note.trim(),
                        iconName = selectedIcon,
                        weekType = initialLesson?.weekType ?: 0,
                        isCompleted = initialLesson?.isCompleted ?: false
                    )
                    onSave(lesson)

                    if (saveAsTemplateChecked && onSaveAsTemplate != null) {
                        onSaveAsTemplate(
                            LessonTemplate(
                                subject = subject.trim(),
                                teacher = teacher.trim(),
                                type = lessonType.trim().ifBlank { "Урок" },
                                classroom = classroom.trim(),
                                colorHex = selectedColorHex,
                                iconName = selectedIcon
                            )
                        )
                    }
                },
                shape = BubbleShapes.Pill,
                modifier = Modifier.testTag("lesson_save_btn")
            ) {
                Text(Strings.save(language))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("lesson_cancel_btn")
            ) {
                Text(Strings.cancel(language))
            }
        }
    )
}
