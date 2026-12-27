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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.example.ui.components.NeonHighlightRibbon
import com.example.ui.components.WeeklySubjectDistributionChart
import com.example.ui.localization.AppL10nCore
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.bubbleGlow
import com.example.ui.theme.bubbleGlowBorder

@Composable
fun WeekOverviewScreen(
    viewModel: ScheduleViewModel,
    onNavigateToDay: (Int) -> Unit,
    onAddLesson: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val allLessons by viewModel.allLessons.collectAsState()
    val language by viewModel.language.collectAsState()
    val dayHighlights by viewModel.dayHighlights.collectAsState()
    val todayIso = ScheduleViewModel.getTodayIsoDay()

    val days = (1..7).map { it to Strings.dayName(it, language) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("week_overview_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Summary header card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .bubbleGlow(shape = BubbleShapes.Card, elevation = 10.dp, glowAlpha = 0.20f)
                    .clip(BubbleShapes.Card),
                shape = BubbleShapes.Card,
                border = bubbleGlowBorder(alpha = 0.30f),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = Strings.weekOverview(language),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Strings.totalLessons(allLessons.size, language),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        // Subject Time Distribution Bar Chart
        item {
            WeeklySubjectDistributionChart(
                lessons = allLessons,
                language = language
            )
        }

        // Each day container
        items(days) { (dayNum, dayName) ->
            val dayLessons = allLessons.filter { it.dayOfWeek == dayNum }.sortedBy { it.startTime }
            val isToday = dayNum == todayIso

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .bubbleGlow(shape = BubbleShapes.Card, elevation = 8.dp, glowAlpha = if (isToday) 0.20f else 0.12f)
                    .clip(BubbleShapes.Card)
                    .testTag("week_day_card_$dayNum"),
                shape = BubbleShapes.Card,
                border = bubbleGlowBorder(alpha = if (isToday) 0.36f else 0.24f),
                colors = CardDefaults.cardColors(
                    containerColor = if (isToday)
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
                    else
                        MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    val highlight = dayHighlights[dayNum]
                    if (highlight != null) {
                        NeonHighlightRibbon(
                            highlight = highlight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                        )
                    }

                    // Day header row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.selectDay(dayNum)
                                onNavigateToDay(dayNum)
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = dayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isToday) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface
                            )
                            if (isToday) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = BubbleShapes.Pill,
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        Strings.tabToday(language).uppercase(),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${dayLessons.size}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = AppL10nCore.openDayCd(language),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (dayLessons.isEmpty()) {
                        Text(
                            text = Strings.noClassesToday(language),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.height(10.dp))
                        dayLessons.forEach { lesson ->
                            WeekLessonRow(lesson = lesson, language = language)
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(60.dp))
        }
    }
}

@Composable
fun WeekLessonRow(lesson: Lesson, language: AppLanguage) {
    val parsedColor = try {
        Color(android.graphics.Color.parseColor(lesson.colorHex))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.primary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BubbleShapes.Inner)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(parsedColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${lesson.startTime} - ${lesson.endTime}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = lesson.subject,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            if (lesson.homework.isNotBlank()) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    Icons.Default.Assignment,
                    contentDescription = Strings.homework(language),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}
