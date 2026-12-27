package com.example.notification

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.Lesson
import com.example.ui.localization.AppL10nServices
import com.example.ui.localization.Strings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class ActiveLessonWindow(
    val lesson: Lesson,
    val startMillis: Long,
    val endMillis: Long,
    val key: String
)

object LessonLiveTimerHelper {

    const val LIVE_CHANNEL_ID = "tablics_live_lesson_channel"
    const val LIVE_CHANNEL_NAME = "Текущий урок (Now Bar и пилюля)"
    const val LIVE_NOTIFICATION_ID = 4242

    const val PREF_LIVE_BAR_ENABLED = "live_lesson_bar_enabled"
    private const val PREF_DISMISSED_KEY = "live_dismissed_lesson_key"

    const val ACTION_LESSON_LIVE_START = "com.example.tablics.ACTION_LESSON_LIVE_START"
    const val ACTION_LESSON_LIVE_END = "com.example.tablics.ACTION_LESSON_LIVE_END"
    const val ACTION_STOP_LIVE_TIMER = "com.example.tablics.ACTION_STOP_LIVE_TIMER"
    const val ACTION_DISMISS_LIVE_TIMER = "com.example.tablics.ACTION_DISMISS_LIVE_TIMER"

    const val EXTRA_LESSON_KEY = "EXTRA_LIVE_LESSON_KEY"
    const val EXTRA_SUBJECT = "EXTRA_LIVE_SUBJECT"
    const val EXTRA_START_TIME = "EXTRA_LIVE_START_TIME"
    const val EXTRA_END_TIME = "EXTRA_LIVE_END_TIME"
    const val EXTRA_CLASSROOM = "EXTRA_LIVE_CLASSROOM"
    const val EXTRA_COLOR_HEX = "EXTRA_LIVE_COLOR_HEX"
    const val EXTRA_START_MILLIS = "EXTRA_LIVE_START_MILLIS"
    const val EXTRA_END_MILLIS = "EXTRA_LIVE_END_MILLIS"
    const val EXTRA_IS_TEST = "EXTRA_LIVE_IS_TEST"

    private const val REQ_CODE_OPEN_APP = 42401
    private const val REQ_CODE_STOP = 42402
    private const val REQ_CODE_DISMISS = 42403
    private const val REQ_CODE_END_ALARM = 42404
    private const val START_ALARM_BASE_CODE = 100_000

    fun isEnabled(context: Context): Boolean {
        return true
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences("tablics_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean(PREF_LIVE_BAR_ENABLED, true)
            .apply()
    }

    fun markDismissed(context: Context, key: String) {
        if (key.isBlank()) return
        context.getSharedPreferences("tablics_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString(PREF_DISMISSED_KEY, key)
            .apply()
    }

    fun clearDismissed(context: Context) {
        context.getSharedPreferences("tablics_prefs", Context.MODE_PRIVATE)
            .edit()
            .remove(PREF_DISMISSED_KEY)
            .apply()
    }

    fun isDismissed(context: Context, key: String): Boolean {
        if (key.isBlank()) return false
        val saved = context.getSharedPreferences("tablics_prefs", Context.MODE_PRIVATE)
            .getString(PREF_DISMISSED_KEY, null)
        return saved == key
    }

    fun createLiveChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val lang = Strings.currentLanguage(context)
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                LIVE_CHANNEL_ID,
                AppL10nServices.liveChannelName(lang),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = AppL10nServices.liveChannelDesc(lang)
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun canPostPromotedNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 36) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            return try {
                manager.canPostPromotedNotifications()
            } catch (_: Throwable) {
                true
            }
        }
        return true
    }

    fun openPromotedSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= 36) {
            Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
    }

    fun findActiveLessonNow(
        lessons: List<Lesson>,
        nowMillis: Long = System.currentTimeMillis()
    ): ActiveLessonWindow? {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val todayIso = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))

        for (lesson in lessons) {
            if (lesson.dayOfWeek != todayIso) continue
            val startMillis = parseTodayTimeMillis(cal, lesson.startTime) ?: continue
            val endMillis = parseTodayTimeMillis(cal, lesson.endTime) ?: continue
            if (endMillis <= startMillis) continue
            if (nowMillis in startMillis until endMillis) {
                val key = "${todayStr}_${lesson.id}_${lesson.startTime}_${lesson.endTime}"
                return ActiveLessonWindow(
                    lesson = lesson,
                    startMillis = startMillis,
                    endMillis = endMillis,
                    key = key
                )
            }
        }
        return null
    }

    private fun parseTodayTimeMillis(baseCal: Calendar, timeStr: String): Long? {
        val parts = timeStr.trim().split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return (baseCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun buildLiveNotification(
        context: Context,
        subject: String,
        startTime: String,
        endTime: String,
        classroom: String,
        colorHex: String,
        startMillis: Long,
        endMillis: Long,
        lessonKey: String,
        nowMillis: Long = System.currentTimeMillis(),
        isTestMode: Boolean = false,
        includeShortCriticalText: Boolean = true
    ): Notification {
        createLiveChannel(context)

        val remainingMs = (endMillis - nowMillis).coerceAtLeast(0L)
        val totalSeconds = ((endMillis - startMillis) / 1000L).toInt().coerceAtLeast(1)
        val remainingTotalSeconds = ((remainingMs + 999L) / 1000L).toInt().coerceAtLeast(0)
        val elapsedSeconds = (totalSeconds - remainingTotalSeconds).coerceIn(0, totalSeconds)

        val mins = remainingTotalSeconds / 60
        val secs = remainingTotalSeconds % 60
        val mmSs = String.format(Locale.US, "%02d:%02d", mins, secs)

        val lang = Strings.currentLanguage(context)
        val timeRemainingLine = if (mins > 0) {
            AppL10nServices.liveRemainingMinSec(mins, String.format(Locale.US, "%02d", secs), lang)
        } else {
            AppL10nServices.liveRemainingSec(secs, lang)
        }
        val contentText = if (classroom.isNotBlank()) {
            "$timeRemainingLine • $classroom"
        } else {
            timeRemainingLine
        }

        val subText = if (isTestMode) {
            AppL10nServices.liveTestSubtext(lang)
        } else {
            "$startTime – $endTime"
        }

        val accentColorInt = try {
            Color.parseColor(colorHex)
        } catch (_: Exception) {
            0xFF4F46E5.toInt()
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            REQ_CODE_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, LessonLiveBroadcastReceiver::class.java).apply {
            action = ACTION_STOP_LIVE_TIMER
            putExtra(EXTRA_LESSON_KEY, lessonKey)
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            context,
            REQ_CODE_STOP,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, LessonLiveBroadcastReceiver::class.java).apply {
            action = ACTION_DISMISS_LIVE_TIMER
            putExtra(EXTRA_LESSON_KEY, lessonKey)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            REQ_CODE_DISMISS,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= 36) {
            val progressStyle = Notification.ProgressStyle()
                .setStyledByProgress(true)
                .setProgress(elapsedSeconds)
                .setProgressSegments(
                    listOf(
                        Notification.ProgressStyle.Segment(totalSeconds)
                            .setColor(accentColorInt)
                    )
                )

            val builder = Notification.Builder(context, LIVE_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_lesson)
                .setContentTitle(subject)
                .setContentText(contentText)
                .setSubText(subText)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setCategory(Notification.CATEGORY_PROGRESS)
                .setColor(accentColorInt)
                .setWhen(endMillis)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setRequestPromotedOngoing(true)
                .setStyle(progressStyle)
                .setContentIntent(openPendingIntent)
                .setDeleteIntent(dismissPendingIntent)
                .addAction(
                    Notification.Action.Builder(
                        null as Icon?,
                        AppL10nServices.liveHideAction(lang),
                        stopPendingIntent
                    ).build()
                )

            if (includeShortCriticalText) {
                builder.setShortCriticalText(mmSs)
            }
            return builder.build()
        } else {
            val extras = Bundle().apply {
                putBoolean("android.requestPromotedOngoing", true)
                if (includeShortCriticalText) {
                    putString("android.shortCriticalText", mmSs)
                }
            }
            return NotificationCompat.Builder(context, LIVE_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_lesson)
                .setContentTitle(subject)
                .setContentText(contentText)
                .setSubText(subText)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setColor(accentColorInt)
                .setWhen(endMillis)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setProgress(totalSeconds, elapsedSeconds, false)
                .addExtras(extras)
                .setContentIntent(openPendingIntent)
                .setDeleteIntent(dismissPendingIntent)
                .addAction(0, AppL10nServices.liveHideAction(lang), stopPendingIntent)
                .build()
        }
    }

    fun syncLiveTimer(
        context: Context,
        lessons: List<Lesson>,
        enabled: Boolean,
        forceShow: Boolean = false
    ) {
        if (LessonLiveTimerService.isTestRunning && !forceShow) {
            return
        }
        val active = findActiveLessonNow(lessons)
        if (!enabled || active == null) {
            if (!LessonLiveTimerService.isTestRunning) {
                stopLiveTimer(context)
            }
            return
        }

        if (forceShow) {
            clearDismissed(context)
        } else if (isDismissed(context, active.key)) {
            return
        }

        scheduleLiveEndAlarm(context, active.endMillis)

        val serviceIntent = Intent(context, LessonLiveTimerService::class.java).apply {
            action = LessonLiveTimerService.ACTION_START_OR_UPDATE
            putExtra(EXTRA_LESSON_KEY, active.key)
            putExtra(EXTRA_SUBJECT, active.lesson.subject)
            putExtra(EXTRA_START_TIME, active.lesson.startTime)
            putExtra(EXTRA_END_TIME, active.lesson.endTime)
            putExtra(EXTRA_CLASSROOM, active.lesson.classroom)
            putExtra(EXTRA_COLOR_HEX, active.lesson.colorHex)
            putExtra(EXTRA_START_MILLIS, active.startMillis)
            putExtra(EXTRA_END_MILLIS, active.endMillis)
            putExtra(EXTRA_IS_TEST, false)
        }

        try {
            ContextCompat.startForegroundService(context, serviceIntent)
        } catch (_: Throwable) {
            // Android 12+ background FGS restriction fallback:
            // Post promoted ongoing notification with native SystemUI Chronometer countdown (MM:SS)
            postFallbackNotification(context, active)
        }
    }

    fun postFallbackNotification(context: Context, active: ActiveLessonWindow) {
        val notification = buildLiveNotification(
            context = context,
            subject = active.lesson.subject,
            startTime = active.lesson.startTime,
            endTime = active.lesson.endTime,
            classroom = active.lesson.classroom,
            colorHex = active.lesson.colorHex,
            startMillis = active.startMillis,
            endMillis = active.endMillis,
            lessonKey = active.key,
            nowMillis = System.currentTimeMillis(),
            isTestMode = false,
            includeShortCriticalText = false
        )
        try {
            NotificationManagerCompat.from(context).notify(LIVE_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted
        }
    }

    fun startTestLiveTimer(context: Context) {
        clearDismissed(context)
        val lang = Strings.currentLanguage(context)
        val testSubject = AppL10nServices.liveTestSubject(lang)
        val testRoom = AppL10nServices.liveTestRoom(lang)
        val now = System.currentTimeMillis()
        val end = now + 15 * 60 * 1000L
        val serviceIntent = Intent(context, LessonLiveTimerService::class.java).apply {
            action = LessonLiveTimerService.ACTION_START_OR_UPDATE
            putExtra(EXTRA_LESSON_KEY, "")
            putExtra(EXTRA_SUBJECT, testSubject)
            putExtra(EXTRA_START_TIME, "09:00")
            putExtra(EXTRA_END_TIME, "09:45")
            putExtra(EXTRA_CLASSROOM, testRoom)
            putExtra(EXTRA_COLOR_HEX, "#4F46E5")
            putExtra(EXTRA_START_MILLIS, now - 30 * 60 * 1000L)
            putExtra(EXTRA_END_MILLIS, end)
            putExtra(EXTRA_IS_TEST, true)
        }
        try {
            ContextCompat.startForegroundService(context, serviceIntent)
        } catch (_: Throwable) {
            val notification = buildLiveNotification(
                context = context,
                subject = testSubject,
                startTime = "09:00",
                endTime = "09:45",
                classroom = testRoom,
                colorHex = "#4F46E5",
                startMillis = now - 30 * 60 * 1000L,
                endMillis = end,
                lessonKey = "",
                nowMillis = now,
                isTestMode = true,
                includeShortCriticalText = true
            )
            try {
                NotificationManagerCompat.from(context).notify(LIVE_NOTIFICATION_ID, notification)
            } catch (_: SecurityException) {}
        }
    }

    fun stopLiveTimer(context: Context) {
        LessonLiveTimerService.isTestRunning = false
        try {
            val stopIntent = Intent(context, LessonLiveTimerService::class.java).apply {
                action = LessonLiveTimerService.ACTION_STOP
            }
            context.stopService(stopIntent)
        } catch (_: Exception) {}
        try {
            NotificationManagerCompat.from(context).cancel(LIVE_NOTIFICATION_ID)
        } catch (_: Exception) {}
    }

    fun scheduleLessonLiveAlarms(context: Context, lessons: List<Lesson>, enabled: Boolean) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        if (!enabled) {
            for (lesson in lessons) {
                cancelLiveStartAlarm(context, alarmManager, lesson.id)
            }
            return
        }
        for (lesson in lessons) {
            val triggerTime = NotificationHelper.computeNextTriggerTime(lesson.dayOfWeek, lesson.startTime, 0)
            val intent = Intent(context, LessonLiveBroadcastReceiver::class.java).apply {
                action = ACTION_LESSON_LIVE_START
            }
            val reqCode = START_ALARM_BASE_CODE + (lesson.id.toInt() and 0x0FFF_FFFF)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            scheduleExactSafe(alarmManager, triggerTime, pendingIntent)
        }
    }

    private fun cancelLiveStartAlarm(context: Context, alarmManager: AlarmManager, lessonId: Long) {
        val intent = Intent(context, LessonLiveBroadcastReceiver::class.java).apply {
            action = ACTION_LESSON_LIVE_START
        }
        val reqCode = START_ALARM_BASE_CODE + (lessonId.toInt() and 0x0FFF_FFFF)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun scheduleLiveEndAlarm(context: Context, endMillis: Long) {
        if (endMillis <= System.currentTimeMillis()) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, LessonLiveBroadcastReceiver::class.java).apply {
            action = ACTION_LESSON_LIVE_END
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQ_CODE_END_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactSafe(alarmManager, endMillis + 500L, pendingIntent)
    }

    private fun scheduleExactSafe(alarmManager: AlarmManager, triggerAtMillis: Long, pendingIntent: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }
}
