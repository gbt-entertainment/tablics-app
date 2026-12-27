package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Lesson
import com.example.ui.ScheduleViewModel
import com.example.ui.components.HomeworkDialog
import com.example.ui.localization.AppL10nCore
import com.example.ui.localization.AppL10nExtras
import com.example.ui.localization.AppL10nHwSettings
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.LessonThemeHelper
import com.example.ui.theme.bubbleGlow
import com.example.ui.theme.bubbleGlowBorder

enum class HomeworkFilter {
    ALL, PENDING, COMPLETED, CONTROL_WORKS
}

@Composable
fun HomeworkScreen(
    viewModel: ScheduleViewModel,
    modifier: Modifier = Modifier
) {
    val allLessons by viewModel.allLessons.collectAsState()
    val language by viewModel.language.collectAsState()

    var activeFilter by remember { mutableStateOf(HomeworkFilter.ALL) }
    var lessonToEditHomework by remember { mutableStateOf<Lesson?>(null) }

    // Dialog to edit homework or control work
    lessonToEditHomework?.let { lesson ->
        HomeworkDialog(
            lesson = lesson,
            language = language,
            onSaveHomework = { text, isDone, isControl, topic ->
                viewModel.updateLessonHomework(lesson.id, text, isDone, isControl, topic)
                lessonToEditHomework = null
            },
            onDismiss = { lessonToEditHomework = null }
        )
    }

    // Filter all lessons with homework or control works
    val homeworkLessons = remember(allLessons) {
        allLessons.filter { it.homework.isNotBlank() || it.isControlWork }
    }

    val controlWorksList = remember(allLessons) {
        allLessons.filter { it.isControlWork }
    }

    val totalCount = homeworkLessons.size
    val completedCount = homeworkLessons.count { it.isHomeworkDone }
    val pendingCount = totalCount - completedCount

    val filteredList = remember(homeworkLessons, activeFilter) {
        when (activeFilter) {
            HomeworkFilter.ALL -> homeworkLessons
            HomeworkFilter.PENDING -> homeworkLessons.filter { !it.isHomeworkDone }
            HomeworkFilter.COMPLETED -> homeworkLessons.filter { it.isHomeworkDone }
            HomeworkFilter.CONTROL_WORKS -> homeworkLessons.filter { it.isControlWork }
        }
    }

    val todayIso = ScheduleViewModel.getTodayIsoDay()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("homework_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Title & Header Summary Card
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = AppL10nHwSettings.hwHeaderTitle(language),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                if (totalCount > 0) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bubbleGlow(shape = BubbleShapes.Card, elevation = 8.dp, glowAlpha = 0.14f)
                            .clip(BubbleShapes.Card),
                        shape = BubbleShapes.Card,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = bubbleGlowBorder(alpha = 0.28f),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = AppL10nExtras.hwProgressTitle(language),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = AppL10nHwSettings.hwCompletedProgress(completedCount, totalCount, language),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (completedCount == totalCount) Color(0xFF16A34A) else MaterialTheme.colorScheme.primary
                                )
                            }

                            val progress = if (totalCount > 0) completedCount.toFloat() / totalCount else 0f
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(BubbleShapes.Pill),
                                color = if (completedCount == totalCount) Color(0xFF16A34A) else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )

                            if (controlWorksList.isNotEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = Color(0xFFDC2626),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = AppL10nHwSettings.hwWarningTests(controlWorksList.size, language),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFB91C1C)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                Text(
                                    text = AppL10nHwSettings.hwResetSundayBadge(language),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // Mention of Control Works (Упоминания контрольных работ) Banner
        if (controlWorksList.isNotEmpty() && (activeFilter == HomeworkFilter.ALL || activeFilter == HomeworkFilter.CONTROL_WORKS)) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bubbleGlow(shape = BubbleShapes.Card, glowColor = Color(0xFFDC2626), elevation = 8.dp, glowAlpha = 0.18f)
                        .clip(BubbleShapes.Card),
                    shape = BubbleShapes.Card,
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
                    border = bubbleGlowBorder(glowColor = Color(0xFFEF4444), alpha = 0.38f),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFDC2626),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = AppL10nHwSettings.hwTestsSoon(language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF991B1B)
                            )
                        }

                        controlWorksList.forEach { cw ->
                            Surface(
                                shape = BubbleShapes.Inner,
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFFECACA)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(BubbleShapes.Inner)
                                    .clickable { lessonToEditHomework = cw }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = LessonThemeHelper.getIconEmoji(cw.iconName),
                                                fontSize = 16.sp,
                                                modifier = Modifier.padding(end = 6.dp)
                                            )
                                            Text(
                                                text = cw.subject,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp,
                                                color = Color(0xFF1E293B)
                                            )
                                        }
                                        if (cw.controlWorkTopic.isNotBlank()) {
                                            Text(
                                                text = AppL10nHwSettings.hwTopicPrefix(cw.controlWorkTopic, language),
                                                fontSize = 12.sp,
                                                color = Color(0xFFB91C1C),
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        Text(
                                            text = "${Strings.dayName(cw.dayOfWeek, language)} • ${cw.startTime}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Surface(
                                        shape = BubbleShapes.Pill,
                                        color = Color(0xFFFEE2E2)
                                    ) {
                                        Text(
                                            text = AppL10nHwSettings.hwTestChip(language),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFDC2626),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Filter Pills Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val filters = listOf(
                    HomeworkFilter.ALL to "${AppL10nHwSettings.hwFilterAll(language)} ($totalCount)",
                    HomeworkFilter.PENDING to "${AppL10nHwSettings.hwFilterPending(language)} ($pendingCount)",
                    HomeworkFilter.COMPLETED to "${AppL10nHwSettings.hwFilterDone(language)} ($completedCount)",
                    HomeworkFilter.CONTROL_WORKS to "${AppL10nHwSettings.hwFilterTests(language)} (${controlWorksList.size})"
                )

                filters.forEach { (filter, title) ->
                    val isSelected = activeFilter == filter
                    Surface(
                        shape = BubbleShapes.Pill,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = if (isSelected) null else bubbleGlowBorder(alpha = 0.25f),
                        modifier = Modifier
                            .then(if (isSelected) Modifier.bubbleGlow(shape = BubbleShapes.Pill, elevation = 6.dp, glowAlpha = 0.22f) else Modifier)
                            .clip(BubbleShapes.Pill)
                            .clickable { activeFilter = filter }
                    ) {
                        Text(
                            text = title,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // Empty State
        if (filteredList.isEmpty()) {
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
                            imageVector = Icons.Default.SentimentSatisfiedAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = when (activeFilter) {
                                HomeworkFilter.PENDING -> AppL10nExtras.hwAllDoneCongrats(language)
                                HomeworkFilter.COMPLETED -> AppL10nHwSettings.hwEmptyDoneTitle(language)
                                HomeworkFilter.CONTROL_WORKS -> AppL10nHwSettings.hwEmptyTestsTitle(language)
                                else -> AppL10nHwSettings.hwEmptyAllTitle(language)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = AppL10nHwSettings.hwEmptyAllSub(language),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        } else {
            // List of Homework Cards with галочка "Сделано / Не сделано"
            items(filteredList, key = { it.id }) { lesson ->
                val isDone = lesson.isHomeworkDone

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bubbleGlow(
                            shape = BubbleShapes.Card,
                            glowColor = if (lesson.isControlWork) Color(0xFFEF4444) else if (isDone) Color(0xFF22C55E) else MaterialTheme.colorScheme.primary,
                            elevation = 8.dp,
                            glowAlpha = 0.15f
                        )
                        .clip(BubbleShapes.Card)
                        .testTag("homework_item_${lesson.id}"),
                    shape = BubbleShapes.Card,
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDone) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.surface
                    ),
                    border = bubbleGlowBorder(
                        glowColor = if (lesson.isControlWork) Color(0xFFEF4444) else if (isDone) Color(0xFF22C55E) else MaterialTheme.colorScheme.primary,
                        alpha = if (lesson.isControlWork || isDone) 0.42f else 0.26f
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Top Row: Day/Time + Due Timing + Control Work Badge + Edit Icon
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val daysUntil = (lesson.dayOfWeek - todayIso + 7) % 7
                                val dueLabel = when (daysUntil) {
                                    0 -> AppL10nHwSettings.hwDueToday(language)
                                    1 -> AppL10nHwSettings.hwDueTomorrow(language)
                                    else -> AppL10nHwSettings.hwDueInDays(daysUntil, language)
                                }

                                Surface(
                                    shape = BubbleShapes.Pill,
                                    color = when (daysUntil) {
                                        1 -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                                        0 -> Color(0xFFFEF08A)
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    }
                                ) {
                                    Text(
                                        text = "$dueLabel • ${Strings.dayShortName(lesson.dayOfWeek, language)}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when (daysUntil) {
                                            1 -> MaterialTheme.colorScheme.primary
                                            0 -> Color(0xFF854D0E)
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }

                                if (lesson.isControlWork) {
                                    Surface(
                                        shape = BubbleShapes.Pill,
                                        color = Color(0xFFFEE2E2)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = Color(0xFFDC2626),
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = AppL10nCore.testWorkLabel(language),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFFDC2626)
                                            )
                                        }
                                    }
                                }
                            }

                            IconButton(
                                onClick = { lessonToEditHomework = lesson },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = AppL10nExtras.hwEditCd(language),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Subject & Icon
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = LessonThemeHelper.getIconEmoji(lesson.iconName),
                                fontSize = 18.sp,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lesson.subject,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (lesson.isControlWork && lesson.controlWorkTopic.isNotBlank()) {
                                    Text(
                                        text = AppL10nHwSettings.hwTestTopicFull(lesson.controlWorkTopic, language),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFB91C1C)
                                    )
                                }
                            }
                        }

                        // Homework Text Box
                        if (lesson.homework.isNotBlank()) {
                            Surface(
                                shape = BubbleShapes.Inner,
                                color = if (isDone) Color(0xFFDCFCE7).copy(alpha = 0.5f) else Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, if (isDone) Color(0xFF86EFAC) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = lesson.homework,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textDecoration = if (isDone) TextDecoration.LineThrough else null,
                                    color = if (isDone) Color(0xFF166534) else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(14.dp),
                                    lineHeight = 20.sp
                                )
                            }
                        }

                        // Interactive Checkbox Row: "Сделано / Не сделано"
                        Surface(
                            shape = BubbleShapes.Inner,
                            color = if (isDone) Color(0xFFDCFCE7) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.2.dp, if (isDone) Color(0xFF22C55E) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(BubbleShapes.Inner)
                                .clickable { viewModel.toggleHomeworkDone(lesson) }
                                .testTag("toggle_done_row_${lesson.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Checkbox(
                                        checked = isDone,
                                        onCheckedChange = { viewModel.toggleHomeworkDone(lesson) },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = Color(0xFF16A34A),
                                            uncheckedColor = MaterialTheme.colorScheme.outline
                                        ),
                                        modifier = Modifier.testTag("homework_checkbox_${lesson.id}")
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Column {
                                        Text(
                                            text = if (isDone) AppL10nHwSettings.hwStatusDone(language) else AppL10nHwSettings.hwStatusPending(language),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = if (isDone) Color(0xFF15803D) else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (isDone) AppL10nHwSettings.hwCheckmarkMeaning(language) else AppL10nHwSettings.hwEmptyDoneSub(language),
                                            fontSize = 11.sp,
                                            color = if (isDone) Color(0xFF166534) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Surface(
                                    shape = BubbleShapes.Pill,
                                    color = if (isDone) Color(0xFFBBF7D0) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                ) {
                                    Text(
                                        text = if (isDone) AppL10nHwSettings.hwDoneChip(language) else AppL10nHwSettings.hwInProgressChip(language),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDone) Color(0xFF14532D) else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(70.dp))
        }
    }
}
