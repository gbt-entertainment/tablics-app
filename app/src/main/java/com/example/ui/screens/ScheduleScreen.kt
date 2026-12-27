package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.draw.rotate
import com.example.ui.components.NeonHighlightRibbon
import com.example.ui.components.NeonMarkerPaletteDialog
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Lesson
import com.example.ui.ScheduleViewModel
import com.example.ui.components.LessonCard
import com.example.ui.localization.AppL10nCatalogs
import com.example.ui.localization.AppL10nCore
import com.example.ui.localization.Strings
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.bubbleGlow
import com.example.ui.theme.bubbleGlowBorder

@Composable
fun ScheduleScreen(
    viewModel: ScheduleViewModel,
    onEditLesson: (Lesson) -> Unit,
    onAddLesson: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedDay by viewModel.selectedDay.collectAsState()
    val lessons by viewModel.selectedDayLessons.collectAsState()
    val allLessons by viewModel.allLessons.collectAsState()
    val language by viewModel.language.collectAsState()
    val activeShift by viewModel.activeShift.collectAsState()
    var homeworkLessonToEdit by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Lesson?>(null) }
    var bookSubjectToView by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }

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

    val todayIso = ScheduleViewModel.getTodayIsoDay()
    val dayHighlights by viewModel.dayHighlights.collectAsState()
    var isMarkerPaletteOpen by remember { mutableStateOf(false) }

    val days = (1..7).map { dayNum ->
        Triple(dayNum, Strings.dayName(dayNum, language), Strings.dayShortName(dayNum, language))
    }

    if (isMarkerPaletteOpen) {
        val currentDayName = days.firstOrNull { it.first == selectedDay }?.second ?: ""
        val currentHighlight = dayHighlights[selectedDay]
        NeonMarkerPaletteDialog(
            dayName = currentDayName,
            currentHighlight = currentHighlight,
            onSave = { color, label ->
                viewModel.setDayHighlight(selectedDay, color, label)
                isMarkerPaletteOpen = false
            },
            onRemove = {
                viewModel.removeDayHighlight(selectedDay)
                isMarkerPaletteOpen = false
            },
            onDismiss = { isMarkerPaletteOpen = false }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Day selector row
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .bubbleGlow(
                    shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
                    elevation = 8.dp,
                    glowAlpha = 0.14f
                ),
            shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
            color = MaterialTheme.colorScheme.surface,
            border = bubbleGlowBorder(alpha = 0.22f),
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                days.forEach { (dayNum, _, shortName) ->
                    val isSelected = selectedDay == dayNum
                    val isToday = todayIso == dayNum
                    val dayLessonCount = allLessons.count { it.dayOfWeek == dayNum }
                    val highlight = dayHighlights[dayNum]

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp)
                            .clip(RoundedCornerShape(66.dp))
                            .background(
                                when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    highlight != null -> highlight.color.previewColor.copy(alpha = 0.5f)
                                    isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                }
                            )
                            .then(
                                if (highlight != null && !isSelected) {
                                    Modifier.border(1.5.dp, highlight.color.previewColor, RoundedCornerShape(66.dp))
                                } else Modifier
                            )
                            .clickable { viewModel.selectDay(dayNum) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = shortName,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected || isToday || highlight != null) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                    highlight != null -> Color.Black
                                    isToday -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$dayLessonCount",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                    highlight != null -> Color.Black.copy(alpha = 0.75f)
                                    isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Main content list
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("schedule_lessons_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Selected Day Header with Shift Switcher
            item {
                val currentDayName = days.firstOrNull { it.first == selectedDay }?.second ?: ""
                val currentHighlight = dayHighlights[selectedDay]

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (currentHighlight != null) {
                                NeonHighlightRibbon(
                                    color = currentHighlight.color,
                                    modifier = Modifier
                                        .fillMaxWidth(0.92f)
                                        .height(34.dp)
                                        .rotate(-0.8f)
                                )
                            }
                            Column {
                                Text(
                                    text = currentDayName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (currentHighlight != null) Color.Black else MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (selectedDay == todayIso) "${Strings.tabToday(language)} • ${Strings.totalLessons(lessons.size, language)}"
                                        else Strings.totalLessons(lessons.size, language),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (currentHighlight != null) Color(0xFF1F2937) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (currentHighlight != null && currentHighlight.label.isNotBlank()) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = BubbleShapes.Pill,
                                            color = Color.White.copy(alpha = 0.9f),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, currentHighlight.color.previewColor)
                                        ) {
                                            Text(
                                                text = "📌 ${currentHighlight.label}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.Black,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Neon Marker Button
                        FilledTonalIconButton(
                            onClick = { isMarkerPaletteOpen = true },
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("schedule_neon_marker_btn"),
                            shape = RoundedCornerShape(66.dp),
                            colors = if (currentHighlight != null) {
                                IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = currentHighlight.color.previewColor.copy(alpha = 0.35f),
                                    contentColor = Color.Black
                                )
                            } else {
                                IconButtonDefaults.filledTonalIconButtonColors()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.BorderColor,
                                contentDescription = AppL10nCore.neonMarker(language),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        FilledTonalIconButton(
                            onClick = { onAddLesson(selectedDay) },
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("schedule_add_lesson_btn"),
                            shape = RoundedCornerShape(66.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = Strings.addLesson(language),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Shift Switcher Pill
                    Surface(
                        shape = BubbleShapes.Card,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = bubbleGlowBorder(alpha = 0.22f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bubbleGlow(shape = BubbleShapes.Card, elevation = 4.dp, glowAlpha = 0.10f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = AppL10nCore.studyShiftLabel(language),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(com.example.data.SchoolShift.FIRST, com.example.data.SchoolShift.SECOND).forEach { shift ->
                                    val isSelected = activeShift == shift
                                    Surface(
                                        shape = BubbleShapes.Pill,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        modifier = Modifier
                                            .clip(BubbleShapes.Pill)
                                            .clickable { viewModel.setSchoolShift(shift) }
                                    ) {
                                        Text(
                                            text = AppL10nCatalogs.shiftTitle(shift.id, language),
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Empty state
            if (lessons.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                            .bubbleGlow(shape = BubbleShapes.Card, elevation = 8.dp, glowAlpha = 0.14f)
                            .clip(BubbleShapes.Card),
                        shape = BubbleShapes.Card,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = bubbleGlowBorder(alpha = 0.28f),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = if (selectedDay == ScheduleViewModel.getTodayIsoDay()) Strings.noClassesToday(language) else Strings.noClassesForDay(language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = Strings.noClassesTodaySub(language),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            } else {
                items(lessons, key = { it.id }) { lesson ->
                    LessonCard(
                        lesson = lesson,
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
        }
    }
}
