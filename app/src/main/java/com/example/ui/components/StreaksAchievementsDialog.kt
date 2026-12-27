package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.country.CountryHelper
import com.example.data.streak.Achievement
import com.example.data.streak.StreakTier
import com.example.ui.ScheduleViewModel
import com.example.ui.localization.AppL10nCatalogs
import com.example.ui.localization.AppL10nCore
import com.example.ui.localization.AppL10nDialogs
import com.example.ui.localization.AppL10nDialogsUi
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.bubbleGlow
import com.example.ui.theme.bubbleGlowBorder

enum class StreakMenuTab(val icon: String) {
    STREAK_DAY("🔥"),
    ACHIEVEMENTS("🏆"),
    FREEZES("❄️"),
    SETTINGS("⚙️")
}

enum class AchievementFilter {
    ALL,
    UNLOCKED,
    IN_PROGRESS
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StreaksAchievementsDialog(
    viewModel: ScheduleViewModel,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val streakInfo by viewModel.streakInfo.collectAsState()
    val achievements by viewModel.allAchievements.collectAsState()
    val selectedCountry by viewModel.selectedCountry.collectAsState()
    val todayLessons by viewModel.todayLessons.collectAsState()

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var achFilter by remember { mutableStateOf(AchievementFilter.ALL) }

    val infiniteTransition = rememberInfiniteTransition(label = "flame_pulse")
    val flameScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame_scale"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .height(680.dp)
                .bubbleGlow(shape = BubbleShapes.Card, glowColor = Color(0xFFEA580C))
                .testTag("streaks_menu_dialog"),
            shape = BubbleShapes.Card,
            border = bubbleGlowBorder(glowColor = Color(0xFFEA580C)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFF2C479),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = Color(0xFFEA580C),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = AppL10nCore.streakModeTitle(language),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${selectedCountry.flag} ${AppL10nCatalogs.countryName(selectedCountry.code, language)} • ${AppL10nDialogsUi.streakWeeksUnitShort(selectedCountry.hasSaturdaySchool, language)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = AppL10nDialogs.closeBtn(language))
                    }
                }

                // 4 Navigation Tabs
                TabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(BubbleShapes.Pill)
                ) {
                    StreakMenuTab.entries.forEachIndexed { index, tab ->
                        Tab(
                            selected = selectedTabIndex == index,
                            onClick = { selectedTabIndex = index },
                            text = {
                                Text(
                                    text = "${tab.icon} ${AppL10nDialogsUi.streakTabTitle(index, language)}",
                                    fontSize = 11.sp,
                                    fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }

                // Content for selected tab
                when (selectedTabIndex) {
                    0 -> StreakDaySection(
                        streakInfo = streakInfo,
                        selectedCountry = selectedCountry,
                        todayLessonsCount = todayLessons.size,
                        completedLessonsCount = todayLessons.count { it.isCompleted },
                        flameScale = flameScale,
                        language = language
                    )

                    1 -> AchievementsSection(
                        achievements = achievements,
                        achFilter = achFilter,
                        language = language,
                        onFilterChanged = { achFilter = it }
                    )

                    2 -> FreezesSection(
                        streakInfo = streakInfo,
                        language = language,
                        onUseFreeze = {
                            val success = viewModel.useStreakFreeze()
                            if (success) {
                                Toast.makeText(context, AppL10nDialogsUi.freezeActivatedToast(language), Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, AppL10nDialogsUi.noFreezesToast(language), Toast.LENGTH_SHORT).show()
                            }
                        },
                        onAddFreeze = {
                            viewModel.addStreakFreeze()
                            Toast.makeText(context, AppL10nDialogsUi.freezeAddedToast(language), Toast.LENGTH_SHORT).show()
                        }
                    )

                    3 -> StreakSettingsSection(
                        selectedCountry = selectedCountry,
                        language = language,
                        onSelectCountry = { country ->
                            viewModel.setSelectedCountry(country.code)
                            val localizedCountry = "${AppL10nCatalogs.countryName(country.code, language)} (${AppL10nDialogsUi.streakWeeksUnitShort(country.hasSaturdaySchool, language)})"
                            Toast.makeText(context, AppL10nDialogsUi.countryUpdatedToast(localizedCountry, language), Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StreakDaySection(
    streakInfo: com.example.data.streak.StreakInfo,
    selectedCountry: com.example.data.country.CountryInfo,
    todayLessonsCount: Int,
    completedLessonsCount: Int,
    flameScale: Float,
    language: AppLanguage
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = BubbleShapes.Inner,
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF312E81),
                                    Color(0xFF4F46E5),
                                    Color(0xFF7C3AED)
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier
                                        .size(38.dp)
                                        .scale(flameScale)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = AppL10nDialogsUi.daysInStreakText(streakInfo.currentDayStreak, language),
                                        color = Color.White,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 22.sp
                                    )
                                    Text(
                                        text = AppL10nDialogsUi.streakHeroWeeksSub(streakInfo.currentWeekStreak, language),
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Surface(
                                shape = BubbleShapes.Pill,
                                color = Color.White.copy(alpha = 0.18f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.AcUnit,
                                        contentDescription = null,
                                        tint = Color(0xFF67E8F9),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = AppL10nDialogsUi.shieldCountLabel(streakInfo.streakFreezes, language),
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Level & XP Bar
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = AppL10nDialogsUi.levelAndTitleLabel(
                                        streakInfo.level,
                                        AppL10nCatalogs.levelTitle(streakInfo.level, language),
                                        language
                                    ),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${streakInfo.streakXp} XP",
                                    color = Color(0xFFFDE68A),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { ((streakInfo.streakXp % 600) / 600f).coerceIn(0.1f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(BubbleShapes.Pill),
                                color = Color(0xFFFBBF24),
                                trackColor = Color.White.copy(alpha = 0.2f)
                            )
                        }

                        // Weekly Mon-Sun Days Circles (Sunday & Saturday country rules!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val dayLabels = remember(language) {
                                (1..7).map { Strings.dayShortName(it, language) }
                            }
                            streakInfo.weeklyDayStatuses.take(7).forEachIndexed { index, dayStatus ->
                                val label = dayLabels.getOrElse(index) { "?" }
                                val isWeekendRest = dayStatus.isWeekendRest

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = when {
                                            dayStatus.isPerfect -> Color(0xFF10B981)
                                            dayStatus.isFreezeUsed -> Color(0xFF06B6D4)
                                            isWeekendRest -> Color(0xFF6366F1).copy(alpha = 0.7f)
                                            dayStatus.completedLessons > 0 -> Color(0xFFF59E0B)
                                            else -> Color.White.copy(alpha = 0.2f)
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            when {
                                                dayStatus.isPerfect -> {
                                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                                }
                                                dayStatus.isFreezeUsed -> {
                                                    Icon(Icons.Default.AcUnit, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                                }
                                                isWeekendRest -> {
                                                    Text(text = "☕", fontSize = 11.sp)
                                                }
                                                else -> {
                                                    Text(
                                                        text = label,
                                                        fontSize = 10.sp,
                                                        color = Color.White.copy(alpha = 0.8f),
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = label,
                                        fontSize = 10.sp,
                                        color = if (isWeekendRest) Color(0xFFFDE68A) else Color.White.copy(alpha = 0.85f),
                                        fontWeight = if (isWeekendRest) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Today Status Card
        item {
            Surface(
                shape = BubbleShapes.Inner,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = AppL10nDialogsUi.todayStatusHeader(language),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (streakInfo.isTodayRestDay) {
                        Text(
                            text = AppL10nDialogsUi.todayRestFullMsg(selectedCountry.hasSaturdaySchool, language),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            lineHeight = 16.sp
                        )
                    } else if (todayLessonsCount == 0) {
                        Text(
                            text = AppL10nDialogsUi.todayNoLessonsKeepMsg(language),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (completedLessonsCount == todayLessonsCount) {
                        Text(
                            text = AppL10nDialogsUi.todayPerfectXpMsg(todayLessonsCount, language),
                            fontSize = 12.sp,
                            color = Color(0xFF047857),
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = AppL10nDialogsUi.todayProgressPromptMsg(completedLessonsCount, todayLessonsCount, language),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Rule summary Card
        item {
            Surface(
                shape = BubbleShapes.Inner,
                color = Color(0xFFFEF3C7).copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = Color(0xFFD97706),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = AppL10nDialogsUi.countingRulesTitle(language),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF92400E)
                        )
                        Text(
                            text = "${AppL10nDialogsUi.ruleSunRest(language)}\n${AppL10nDialogsUi.ruleSatCountry(AppL10nCatalogs.countryName(selectedCountry.code, language), selectedCountry.hasSaturdaySchool, language)}",
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = Color(0xFF78350F)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AchievementsSection(
    achievements: List<Achievement>,
    achFilter: AchievementFilter,
    language: AppLanguage,
    onFilterChanged: (AchievementFilter) -> Unit
) {
    val filtered = when (achFilter) {
        AchievementFilter.ALL -> achievements
        AchievementFilter.UNLOCKED -> achievements.filter { it.isUnlocked }
        AchievementFilter.IN_PROGRESS -> achievements.filter { !it.isUnlocked }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = achFilter == AchievementFilter.ALL,
                onClick = { onFilterChanged(AchievementFilter.ALL) },
                label = { Text(AppL10nDialogsUi.filterAllCount(achievements.size, language), fontSize = 11.sp) }
            )
            FilterChip(
                selected = achFilter == AchievementFilter.UNLOCKED,
                onClick = { onFilterChanged(AchievementFilter.UNLOCKED) },
                label = { Text(AppL10nDialogsUi.filterUnlockedCount(achievements.count { it.isUnlocked }, language), fontSize = 11.sp) }
            )
            FilterChip(
                selected = achFilter == AchievementFilter.IN_PROGRESS,
                onClick = { onFilterChanged(AchievementFilter.IN_PROGRESS) },
                label = { Text(AppL10nDialogsUi.filterInProgress(language), fontSize = 11.sp) }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.id }) { item ->
                AchievementItemCard(achievement = item, language = language)
            }
        }
    }
}

@Composable
private fun FreezesSection(
    streakInfo: com.example.data.streak.StreakInfo,
    language: AppLanguage,
    onUseFreeze: () -> Unit,
    onAddFreeze: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = BubbleShapes.Inner,
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE0F2FE))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF0284C7),
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.AcUnit, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                    }

                    Text(
                        text = AppL10nDialogsUi.freezesCountHeader(streakInfo.streakFreezes, language),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0369A1)
                    )

                    Text(
                        text = AppL10nDialogsUi.freezesHeroDesc(language),
                        fontSize = 12.sp,
                        color = Color(0xFF075985),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        lineHeight = 17.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onUseFreeze,
                            enabled = streakInfo.streakFreezes > 0,
                            shape = BubbleShapes.Pill,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7))
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(AppL10nDialogsUi.useFreezeBtn(language), fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = onAddFreeze,
                            shape = BubbleShapes.Pill,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(AppL10nDialogsUi.addFreezeBtn(language), fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StreakSettingsSection(
    selectedCountry: com.example.data.country.CountryInfo,
    language: AppLanguage,
    onSelectCountry: (com.example.data.country.CountryInfo) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = AppL10nDialogsUi.countryAndScheduleTitle(language),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = AppL10nDialogsUi.countryAndScheduleSub(language),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CountryHelper.allCountries.forEach { country ->
                    val isSelected = selectedCountry.code == country.code
                    Surface(
                        shape = BubbleShapes.Pill,
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .clip(BubbleShapes.Pill)
                            .clickable { onSelectCountry(country) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = country.flag, fontSize = 16.sp)
                            Text(
                                text = AppL10nCatalogs.countryName(country.code, language),
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AchievementItemCard(
    achievement: Achievement,
    language: AppLanguage
) {
    val tierColor = when (achievement.tier) {
        StreakTier.BRONZE -> Color(0xFFCD7F32)
        StreakTier.SILVER -> Color(0xFF94A3B8)
        StreakTier.GOLD -> Color(0xFFF59E0B)
        StreakTier.DIAMOND -> Color(0xFF06B6D4)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("achievement_card_${achievement.id}"),
        shape = BubbleShapes.Inner,
        colors = CardDefaults.cardColors(
            containerColor = if (achievement.isUnlocked)
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            else
                MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (achievement.isUnlocked) 2.dp else 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (achievement.isUnlocked) tierColor.copy(alpha = 0.2f) else Color.LightGray.copy(alpha = 0.2f),
                modifier = Modifier
                    .size(44.dp)
                    .border(
                        width = 1.5.dp,
                        color = if (achievement.isUnlocked) tierColor else Color.Transparent,
                        shape = CircleShape
                    )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = achievement.iconEmoji, fontSize = 20.sp)
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = AppL10nCatalogs.achievementTitle(achievement.id, language),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall
                    )

                    Surface(
                        shape = BubbleShapes.Pill,
                        color = tierColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = AppL10nCatalogs.streakTier(achievement.tier, language),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = tierColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = AppL10nCatalogs.achievementDesc(achievement.id, language),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 15.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                if (achievement.isUnlocked) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = AppL10nDialogsUi.unlockedWithXp(achievement.xpReward, language),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { achievement.progressFraction },
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(BubbleShapes.Pill),
                            color = tierColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Text(
                            text = "${achievement.currentProgress} / ${achievement.maxProgress}",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
