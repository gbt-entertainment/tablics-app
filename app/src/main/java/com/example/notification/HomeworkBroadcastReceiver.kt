package com.example.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.TablicsApplication
import com.example.data.homework.HomeworkHelper
import com.example.ui.ScheduleViewModel
import com.example.ui.localization.AppL10nServices
import com.example.ui.localization.Strings
import com.example.widget.TablicsWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class HomeworkBroadcastReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_HOMEWORK_REMINDER = "com.example.tablics.ACTION_HOMEWORK_REMINDER"
        const val ACTION_DAILY_3AM_RESET = "com.example.tablics.ACTION_DAILY_3AM_RESET"
        const val HOMEWORK_CHANNEL_ID = "tablics_homework_channel"
        const val HOMEWORK_CHANNEL_NAME = "Напоминания о домашнем задании"
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_HOMEWORK_REMINDER -> handleHomeworkReminder(context)
            ACTION_DAILY_3AM_RESET -> handleDaily3AmReset(context)
        }
    }

    private fun handleHomeworkReminder(context: Context) {
        NotificationHelper.createNotificationChannel(context)
        createHomeworkNotificationChannel(context)

        val app = context.applicationContext as? TablicsApplication
        val repository = app?.repository

        val mainIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            8888,
            mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        CoroutineScope(Dispatchers.IO).launch {
            val lessons = repository?.getLessonsSync() ?: emptyList()
            val todayIso = ScheduleViewModel.getTodayIsoDay()
            // Only remind about homework due for tomorrow / next school day,
            // NOT lessons that will be in 3 days!
            val pendingHomework = HomeworkHelper.getPendingHomeworkForUpcomingDay(lessons, todayIso)

            val lang = Strings.currentLanguage(context)
            val tomorrowIso = if (todayIso == 7) 1 else todayIso + 1
            val upcomingControlWorks = lessons.filter { it.isControlWork && it.dayOfWeek == tomorrowIso }
            val title = if (upcomingControlWorks.isNotEmpty()) {
                AppL10nServices.hwReceiverControlTitle(lang)
            } else {
                AppL10nServices.hwReceiverNormalTitle(lang)
            }

            val body = buildString {
                if (upcomingControlWorks.isNotEmpty()) {
                    append(AppL10nServices.hwReceiverControlPrefix(lang))
                    append(upcomingControlWorks.take(2).joinToString { cw ->
                        if (cw.controlWorkTopic.isNotBlank()) "${cw.subject} (${cw.controlWorkTopic})" else cw.subject
                    })
                    append(".\n")
                }
                if (pendingHomework.isNotEmpty()) {
                    val items = pendingHomework.take(3).joinToString("; ") { "${it.first}: ${it.second}" }
                    append(
                        if (pendingHomework.size > 3) {
                            AppL10nServices.hwReceiverMoreItems(items, pendingHomework.size - 3, lang)
                        } else {
                            items
                        }
                    )
                } else {
                    append(AppL10nServices.hwReceiverAllDone(lang))
                }
            }

            val notification = NotificationCompat.Builder(context, HOMEWORK_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            try {
                NotificationManagerCompat.from(context).notify(8888, notification)
            } catch (_: SecurityException) {
                // Permission not granted
            }

            // Reschedule for tomorrow
            val prefs = context.getSharedPreferences("tablics_prefs", Context.MODE_PRIVATE)
            val enabled = prefs.getBoolean("homework_reminder_enabled", true)
            val hour = prefs.getInt("homework_reminder_hour", 18)
            val minute = prefs.getInt("homework_reminder_minute", 0)
            if (enabled) {
                NotificationHelper.scheduleHomeworkDailyAlarm(context, hour, minute)
            }
        }
    }

    private fun handleDaily3AmReset(context: Context) {
        val app = context.applicationContext as? TablicsApplication
        val repository = app?.repository ?: return

        CoroutineScope(Dispatchers.IO).launch {
            val lessons = repository.getLessonsSync()
            var modified = false
            for (lesson in lessons) {
                if (lesson.homework.isNotBlank() && HomeworkHelper.isLessonHomeworkExpired(lesson)) {
                    repository.update(
                        lesson.copy(
                            homework = "",
                            isHomeworkDone = false,
                            homeworkUpdatedAt = 0L
                        )
                    )
                    modified = true
                }
            }
            val prefs = context.getSharedPreferences("tablics_prefs", Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            val lastResetKey = prefs.getString(HomeworkHelper.PREF_LAST_COMPLETED_RESET_KEY, null)
            val currentResetKey = HomeworkHelper.getLatestSundayResetKey(now)
            if (HomeworkHelper.shouldResetCompletedLessons(lastResetKey, now)) {
                if (repository.resetAllCompleted() > 0) {
                    modified = true
                }
            }
            if (lastResetKey != currentResetKey) {
                prefs.edit().putString(HomeworkHelper.PREF_LAST_COMPLETED_RESET_KEY, currentResetKey).apply()
            }

            if (modified) {
                TablicsWidgetProvider.updateAllWidgets(context)
            }

            // Re-schedule reset alarm for the next Sunday
            NotificationHelper.scheduleDaily3AmResetAlarm(context)
        }
    }

    private fun createHomeworkNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val lang = Strings.currentLanguage(context)
            val channel = android.app.NotificationChannel(
                HOMEWORK_CHANNEL_ID,
                AppL10nServices.hwChannelName(lang),
                android.app.NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = AppL10nServices.hwChannelDesc(lang)
                enableVibration(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            manager.createNotificationChannel(channel)
        }
    }
}
