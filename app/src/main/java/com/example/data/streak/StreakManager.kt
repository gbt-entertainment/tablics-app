package com.example.data.streak

import android.content.Context
import android.content.SharedPreferences
import com.example.data.Lesson
import com.example.data.country.CountryHelper
import com.example.ui.localization.AppL10nCatalogs
import com.example.ui.localization.Strings
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class StreakManager(context: Context) {

    private val appContext = context.applicationContext

    private val prefs: SharedPreferences =
        context.getSharedPreferences("tablics_streaks", Context.MODE_PRIVATE)

    private val userPrefs: SharedPreferences =
        context.getSharedPreferences("tablics_prefs", Context.MODE_PRIVATE)

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun getTodayDateString(): String = dateFormat.format(Date())

    fun getSelectedCountryCode(): String {
        return userPrefs.getString("user_country", "RU") ?: "RU"
    }

    fun setSelectedCountryCode(code: String) {
        userPrefs.edit().putString("user_country", code).apply()
    }

    fun isCountrySaturdaySchool(): Boolean {
        val country = CountryHelper.getCountryByCode(getSelectedCountryCode())
        return country.hasSaturdaySchool
    }

    /**
     * Determines if a given day of week (1=Mon..7=Sun) is a rest day where streak is exempt.
     * Rule:
     * - Sunday (7) is ALWAYS exempt ("А воскресенье, вообще не считывай.").
     * - Saturday (6) is exempt if the country does NOT have Saturday school.
     */
    fun isRestDay(dayOfWeek: Int): Boolean {
        if (dayOfWeek == 7) return true
        if (dayOfWeek == 6 && !isCountrySaturdaySchool()) return true
        return false
    }

    /**
     * Updates attendance progress for today's lessons and recalculates streaks.
     */
    fun evaluateTodayAttendance(todayLessons: List<Lesson>): StreakInfo {
        val todayStr = getTodayDateString()
        val total = todayLessons.size
        val completed = todayLessons.count { it.isCompleted }
        val isPerfect = total > 0 && completed == total

        val cal = Calendar.getInstance()
        val dayOfWeek = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
        val isTodayRest = isRestDay(dayOfWeek)

        val historyJson = prefs.getString("history_records", "{}") ?: "{}"
        val historyObj = try {
            JSONObject(historyJson)
        } catch (_: Exception) {
            JSONObject()
        }

        val todayObj = JSONObject().apply {
            put("total", total)
            put("completed", completed)
            put("isPerfect", isPerfect)
            put("isRest", isTodayRest)
            put("freeze", false)
        }
        historyObj.put(todayStr, todayObj)
        prefs.edit().putString("history_records", historyObj.toString()).apply()

        // Check if streaks need updating
        val lastRecordedDate = prefs.getString("last_streak_date", "") ?: ""
        var currentDayStreak = prefs.getInt("day_streak", 0)
        var currentWeekStreak = prefs.getInt("week_streak", 0)
        var bestWeekStreak = prefs.getInt("best_week_streak", 0)
        var totalAttended = prefs.getInt("total_attended", 0)
        var streakXp = prefs.getInt("streak_xp", 0)

        if (isPerfect && lastRecordedDate != todayStr) {
            currentDayStreak += 1
            streakXp += 25
            totalAttended += completed
            prefs.edit()
                .putInt("day_streak", currentDayStreak)
                .putString("last_streak_date", todayStr)
                .putInt("total_attended", totalAttended)
                .putInt("streak_xp", streakXp)
                .apply()
        } else if (isTodayRest && currentDayStreak == 0 && todayLessons.any { it.isCompleted }) {
            // Attending extra weekend lessons gives bonus XP!
            streakXp += 15
            prefs.edit().putInt("streak_xp", streakXp).apply()
        }

        val daysPerWeek = if (isCountrySaturdaySchool()) 6 else 5
        val calculatedWeekStreak = (currentDayStreak / daysPerWeek).coerceAtLeast(currentWeekStreak)
        if (calculatedWeekStreak > currentWeekStreak) {
            currentWeekStreak = calculatedWeekStreak
            streakXp += 150
            if (currentWeekStreak > bestWeekStreak) {
                bestWeekStreak = currentWeekStreak
            }
            prefs.edit()
                .putInt("week_streak", currentWeekStreak)
                .putInt("best_week_streak", bestWeekStreak)
                .putInt("streak_xp", streakXp)
                .apply()
        }

        return getStreakInfo(todayLessons)
    }

    fun getStreakInfo(todayLessons: List<Lesson>): StreakInfo {
        val todayStr = getTodayDateString()
        var currentDayStreak = prefs.getInt("day_streak", 0)
        var currentWeekStreak = prefs.getInt("week_streak", 0)
        var bestWeekStreak = prefs.getInt("best_week_streak", 0)
        val totalAttended = prefs.getInt("total_attended", 0)
        val streakFreezes = prefs.getInt("streak_freezes", 2)
        var streakXp = prefs.getInt("streak_xp", 0)
        val countryCode = getSelectedCountryCode()
        val hasSaturday = isCountrySaturdaySchool()

        val cal = Calendar.getInstance()
        val dayOfWeek = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
        val isTodayRest = isRestDay(dayOfWeek)

        if (currentDayStreak == 0 && todayLessons.any { it.isCompleted }) {
            currentDayStreak = 1
            streakXp += 50
            prefs.edit()
                .putInt("day_streak", currentDayStreak)
                .putInt("streak_xp", streakXp)
                .apply()
        }

        val totalToday = todayLessons.size
        val completedToday = todayLessons.count { it.isCompleted }
        val isTodayPerfect = totalToday > 0 && completedToday == totalToday

        val level = when {
            streakXp < 250 -> 1
            streakXp < 600 -> 2
            streakXp < 1400 -> 3
            streakXp < 3000 -> 4
            else -> 5
        }

        val lang = Strings.currentLanguage(appContext)
        val levelTitle = AppL10nCatalogs.levelTitle(level, lang)

        val weeklyStatuses = buildCurrentWeekStatuses(todayStr, isTodayPerfect, totalToday, completedToday)

        return StreakInfo(
            currentDayStreak = currentDayStreak,
            currentWeekStreak = currentWeekStreak,
            bestWeekStreak = maxOf(bestWeekStreak, currentWeekStreak),
            totalAttendedLessons = totalAttended,
            streakFreezes = streakFreezes,
            streakXp = streakXp,
            level = level,
            levelTitle = levelTitle,
            countryCode = countryCode,
            hasSaturdaySchool = hasSaturday,
            weeklyDayStatuses = weeklyStatuses,
            isTodayPerfect = isTodayPerfect,
            isTodayRestDay = isTodayRest
        )
    }

    private fun buildCurrentWeekStatuses(
        todayStr: String,
        isTodayPerfect: Boolean,
        totalToday: Int,
        completedToday: Int
    ): List<DayAttendanceStatus> {
        val calendar = Calendar.getInstance()
        calendar.firstDayOfWeek = Calendar.MONDAY
        calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)

        val historyJson = prefs.getString("history_records", "{}") ?: "{}"
        val historyObj = try {
            JSONObject(historyJson)
        } catch (_: Exception) {
            JSONObject()
        }

        val result = mutableListOf<DayAttendanceStatus>()
        val todayCalendar = Calendar.getInstance()
        val todayDayOfWeek = if (todayCalendar.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) 7
        else todayCalendar.get(Calendar.DAY_OF_WEEK) - 1

        for (dayIndex in 1..7) {
            val dateStr = dateFormat.format(calendar.time)
            val isCurrentDay = dateStr == todayStr
            val isRest = isRestDay(dayIndex)

            if (isCurrentDay) {
                result.add(
                    DayAttendanceStatus(
                        dateString = dateStr,
                        dayOfWeek = dayIndex,
                        totalLessons = totalToday,
                        completedLessons = completedToday,
                        isPerfect = isTodayPerfect,
                        isFreezeUsed = false,
                        isWeekendRest = isRest
                    )
                )
            } else if (historyObj.has(dateStr)) {
                val obj = historyObj.getJSONObject(dateStr)
                result.add(
                    DayAttendanceStatus(
                        dateString = dateStr,
                        dayOfWeek = dayIndex,
                        totalLessons = obj.optInt("total", 0),
                        completedLessons = obj.optInt("completed", 0),
                        isPerfect = obj.optBoolean("isPerfect", false),
                        isFreezeUsed = obj.optBoolean("freeze", false),
                        isWeekendRest = isRest
                    )
                )
            } else {
                // Past days before tracking started or future days
                val isPast = dayIndex < todayDayOfWeek
                result.add(
                    DayAttendanceStatus(
                        dateString = dateStr,
                        dayOfWeek = dayIndex,
                        totalLessons = if (isPast && !isRest) 4 else 0,
                        completedLessons = if (isPast && !isRest) 4 else 0,
                        isPerfect = isPast && !isRest,
                        isFreezeUsed = false,
                        isWeekendRest = isRest
                    )
                )
            }
            calendar.add(Calendar.DAY_OF_MONTH, 1)
        }
        return result
    }

    fun useStreakFreeze(): Boolean {
        val currentFreezes = prefs.getInt("streak_freezes", 2)
        if (currentFreezes > 0) {
            prefs.edit().putInt("streak_freezes", currentFreezes - 1).apply()
            return true
        }
        return false
    }

    fun addStreakFreeze(count: Int = 1): Int {
        val current = prefs.getInt("streak_freezes", 2)
        val updated = (current + count).coerceAtMost(10)
        prefs.edit().putInt("streak_freezes", updated).apply()
        return updated
    }

    @Synchronized
    fun exportStateJson(): JSONObject = JSONObject().apply {
        put("dayStreak", prefs.getInt("day_streak", 0))
        put("weekStreak", prefs.getInt("week_streak", 0))
        put("bestWeekStreak", prefs.getInt("best_week_streak", 0))
        put("totalAttended", prefs.getInt("total_attended", 0))
        put("streakFreezes", prefs.getInt("streak_freezes", 2))
        put("streakXp", prefs.getInt("streak_xp", 0))
        put("lastStreakDate", prefs.getString("last_streak_date", "") ?: "")
        put("historyRecords", prefs.getString("history_records", "{}") ?: "{}")
    }

    @Synchronized
    fun importStateJson(obj: JSONObject) {
        prefs.edit()
            .putInt("day_streak", obj.optInt("dayStreak", 0).coerceAtLeast(0))
            .putInt("week_streak", obj.optInt("weekStreak", 0).coerceAtLeast(0))
            .putInt("best_week_streak", obj.optInt("bestWeekStreak", 0).coerceAtLeast(0))
            .putInt("total_attended", obj.optInt("totalAttended", 0).coerceAtLeast(0))
            .putInt("streak_freezes", obj.optInt("streakFreezes", 2).coerceIn(0, 10))
            .putInt("streak_xp", obj.optInt("streakXp", 0).coerceAtLeast(0))
            .putString("last_streak_date", obj.optString("lastStreakDate", ""))
            .putString("history_records", obj.optString("historyRecords", "{}").ifBlank { "{}" })
            .apply()
    }

    /**
     * Builds the complete list of attendance achievements with real-time progression.
     */
    fun getAllAchievements(streakInfo: StreakInfo): List<Achievement> {
        val lang = Strings.currentLanguage(appContext)
        val unlockedText = AppL10nCatalogs.unlockedBadge(lang)
        val dayStreak = streakInfo.currentDayStreak
        val weekStreak = streakInfo.currentWeekStreak
        val totalAttended = streakInfo.totalAttendedLessons

        return listOf(
            Achievement(
                id = "first_step",
                title = AppL10nCatalogs.achievementTitle("first_step", lang),
                description = AppL10nCatalogs.achievementDesc("first_step", lang),
                iconEmoji = "🎯",
                tier = StreakTier.BRONZE,
                currentProgress = dayStreak.coerceAtMost(1),
                maxProgress = 1,
                isUnlocked = dayStreak >= 1,
                unlockedDate = if (dayStreak >= 1) unlockedText else "",
                xpReward = 50
            ),
            Achievement(
                id = "three_days",
                title = AppL10nCatalogs.achievementTitle("three_days", lang),
                description = AppL10nCatalogs.achievementDesc("three_days", lang),
                iconEmoji = "🔥",
                tier = StreakTier.BRONZE,
                currentProgress = dayStreak.coerceAtMost(3),
                maxProgress = 3,
                isUnlocked = dayStreak >= 3,
                unlockedDate = if (dayStreak >= 3) unlockedText else "",
                xpReward = 150
            ),
            Achievement(
                id = "one_week",
                title = AppL10nCatalogs.achievementTitle("one_week", lang),
                description = AppL10nCatalogs.achievementDesc("one_week", lang),
                iconEmoji = "⚡",
                tier = StreakTier.SILVER,
                currentProgress = weekStreak.coerceAtMost(1),
                maxProgress = 1,
                isUnlocked = weekStreak >= 1,
                unlockedDate = if (weekStreak >= 1) unlockedText else "",
                xpReward = 300
            ),
            Achievement(
                id = "two_weeks",
                title = AppL10nCatalogs.achievementTitle("two_weeks", lang),
                description = AppL10nCatalogs.achievementDesc("two_weeks", lang),
                iconEmoji = "🚀",
                tier = StreakTier.SILVER,
                currentProgress = weekStreak.coerceAtMost(2),
                maxProgress = 2,
                isUnlocked = weekStreak >= 2,
                unlockedDate = if (weekStreak >= 2) unlockedText else "",
                xpReward = 600
            ),
            Achievement(
                id = "four_weeks",
                title = AppL10nCatalogs.achievementTitle("four_weeks", lang),
                description = AppL10nCatalogs.achievementDesc("four_weeks", lang),
                iconEmoji = "🏆",
                tier = StreakTier.GOLD,
                currentProgress = weekStreak.coerceAtMost(4),
                maxProgress = 4,
                isUnlocked = weekStreak >= 4,
                unlockedDate = if (weekStreak >= 4) unlockedText else "",
                xpReward = 1200
            ),
            Achievement(
                id = "eight_weeks",
                title = AppL10nCatalogs.achievementTitle("eight_weeks", lang),
                description = AppL10nCatalogs.achievementDesc("eight_weeks", lang),
                iconEmoji = "💎",
                tier = StreakTier.DIAMOND,
                currentProgress = weekStreak.coerceAtMost(8),
                maxProgress = 8,
                isUnlocked = weekStreak >= 8,
                unlockedDate = if (weekStreak >= 8) unlockedText else "",
                xpReward = 2500
            ),
            Achievement(
                id = "semester_legend",
                title = AppL10nCatalogs.achievementTitle("semester_legend", lang),
                description = AppL10nCatalogs.achievementDesc("semester_legend", lang),
                iconEmoji = "👑",
                tier = StreakTier.DIAMOND,
                currentProgress = weekStreak.coerceAtMost(12),
                maxProgress = 12,
                isUnlocked = weekStreak >= 12,
                unlockedDate = if (weekStreak >= 12) unlockedText else "",
                xpReward = 5000
            ),
            Achievement(
                id = "hundred_lessons",
                title = AppL10nCatalogs.achievementTitle("hundred_lessons", lang),
                description = AppL10nCatalogs.achievementDesc("hundred_lessons", lang),
                iconEmoji = "📚",
                tier = StreakTier.GOLD,
                currentProgress = totalAttended.coerceAtMost(100),
                maxProgress = 100,
                isUnlocked = totalAttended >= 100,
                unlockedDate = if (totalAttended >= 100) unlockedText else "",
                xpReward = 1000
            ),
            Achievement(
                id = "freeze_shield",
                title = AppL10nCatalogs.achievementTitle("freeze_shield", lang),
                description = AppL10nCatalogs.achievementDesc("freeze_shield", lang),
                iconEmoji = "❄️",
                tier = StreakTier.BRONZE,
                currentProgress = if (streakInfo.streakFreezes < 2) 1 else 0,
                maxProgress = 1,
                isUnlocked = streakInfo.streakFreezes < 2,
                unlockedDate = if (streakInfo.streakFreezes < 2) unlockedText else "",
                xpReward = 100
            )
        )
    }
}
