package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Lesson
import com.example.ui.ScheduleViewModel
import com.example.ui.localization.AppL10nCore
import com.example.ui.localization.AppL10nExtras2
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.LessonThemeHelper
import com.example.ui.theme.bubbleGlow
import com.example.ui.theme.bubbleGlowBorder

data class SubjectTimeStat(
    val subject: String,
    val totalMinutes: Int,
    val lessonCount: Int,
    val colorHex: String,
    val iconName: String,
    val percentage: Float
)

@Composable
fun WeeklySubjectDistributionChart(
    lessons: List<Lesson>,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }

    // Aggregate time per subject
    val stats = remember(lessons) {
        if (lessons.isEmpty()) {
            emptyList()
        } else {
            val grouped = lessons.groupBy { it.subject.trim() }
            val computed = grouped.map { (subject, subjectLessons) ->
                var totalMin = 0
                for (l in subjectLessons) {
                    val s = ScheduleViewModel.parseMinutes(l.startTime)
                    val e = ScheduleViewModel.parseMinutes(l.endTime)
                    val dur = if (e > s) e - s else 45
                    totalMin += dur
                }
                val first = subjectLessons.first()
                SubjectTimeStat(
                    subject = subject,
                    totalMinutes = totalMin,
                    lessonCount = subjectLessons.size,
                    colorHex = first.colorHex,
                    iconName = first.iconName,
                    percentage = 0f
                )
            }.sortedByDescending { it.totalMinutes }

            val totalAllMins = computed.sumOf { it.totalMinutes }.coerceAtLeast(1)
            computed.map {
                it.copy(percentage = (it.totalMinutes.toFloat() / totalAllMins.toFloat()) * 100f)
            }
        }
    }

    val totalWeekMins = stats.sumOf { it.totalMinutes }
    val totalHours = totalWeekMins / 60
    val remainingMins = totalWeekMins % 60
    val maxMinutes = stats.maxOfOrNull { it.totalMinutes }?.coerceAtLeast(1) ?: 1

    Card(
        modifier = modifier
            .fillMaxWidth()
            .bubbleGlow(shape = BubbleShapes.Card)
            .testTag("weekly_subject_distribution_chart"),
        shape = BubbleShapes.Card,
        border = bubbleGlowBorder(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = Strings.subjectTimeDistribution(language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = Strings.weeklyTotalTime(totalHours, remainingMins, language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (stats.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = Strings.noLessonsForChart(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val displayedStats = if (isExpanded || stats.size <= 5) stats else stats.take(5)

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    displayedStats.forEach { stat ->
                        SubjectBarRow(
                            stat = stat,
                            maxMinutes = maxMinutes,
                            language = language
                        )
                    }
                }

                if (stats.size > 5) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(BubbleShapes.Pill)
                            .clickable { isExpanded = !isExpanded }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isExpanded) AppL10nCore.collapse(language) else AppL10nCore.showAllCount(stats.size, language),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectBarRow(
    stat: SubjectTimeStat,
    maxMinutes: Int,
    language: AppLanguage
) {
    val parsedColor = try {
        Color(android.graphics.Color.parseColor(stat.colorHex))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.primary
    }

    val barFraction = (stat.totalMinutes.toFloat() / maxMinutes.toFloat()).coerceIn(0.05f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = barFraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "bar_progress_${stat.subject}"
    )

    val hours = stat.totalMinutes / 60
    val mins = stat.totalMinutes % 60
    val timeLabel = when {
        hours > 0 && mins > 0 -> AppL10nCore.hoursMinutesShort(hours, mins, language)
        hours > 0 -> AppL10nCore.hoursShortUnit(hours, language)
        else -> AppL10nExtras2.minutesShortUnit(mins, language)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = LessonThemeHelper.getIconEmoji(stat.iconName),
                    fontSize = 16.sp,
                    modifier = Modifier.padding(end = 6.dp)
                )
                Text(
                    text = stat.subject,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = BubbleShapes.Pill,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Text(
                        text = Strings.lessonsCountShort(stat.lessonCount, language),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = timeLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${stat.percentage.toInt()}%",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Simple Bar Chart Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(BubbleShapes.Pill)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .fillMaxHeight()
                    .clip(BubbleShapes.Pill)
                    .background(parsedColor)
            )
        }
    }
}
