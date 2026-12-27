package com.example.data.streak

enum class StreakTier(val label: String, val colorHex: String) {
    BRONZE("Бронза", "#CD7F32"),
    SILVER("Серебро", "#94A3B8"),
    GOLD("Золото", "#F59E0B"),
    DIAMOND("Алмаз", "#06B6D4")
}

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val iconEmoji: String,
    val tier: StreakTier,
    val currentProgress: Int,
    val maxProgress: Int,
    val isUnlocked: Boolean = false,
    val unlockedDate: String = "",
    val xpReward: Int = 100
) {
    val progressFraction: Float
        get() = if (maxProgress > 0) (currentProgress.toFloat() / maxProgress).coerceIn(0f, 1f) else 0f
}

data class DayAttendanceStatus(
    val dateString: String,
    val dayOfWeek: Int, // 1 = Mon .. 7 = Sun
    val totalLessons: Int,
    val completedLessons: Int,
    val isPerfect: Boolean,
    val isFreezeUsed: Boolean = false,
    val isWeekendRest: Boolean = false
)

data class StreakInfo(
    val currentDayStreak: Int = 0,
    val currentWeekStreak: Int = 0,
    val bestWeekStreak: Int = 0,
    val totalAttendedLessons: Int = 0,
    val streakFreezes: Int = 2,
    val streakXp: Int = 0,
    val level: Int = 1,
    val levelTitle: String = "Новичок",
    val countryCode: String = "RU",
    val hasSaturdaySchool: Boolean = false,
    val weeklyDayStatuses: List<DayAttendanceStatus> = emptyList(),
    val isTodayPerfect: Boolean = false,
    val isTodayRestDay: Boolean = false
)
