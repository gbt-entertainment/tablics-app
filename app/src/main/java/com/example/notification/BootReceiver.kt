package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.AppDatabase
import com.example.widget.TablicsWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = AppDatabase.getInstance(context)
                    val lessons = db.lessonDao().getLessonsSync()
                    val prefs = context.getSharedPreferences("tablics_prefs", Context.MODE_PRIVATE)
                    val enabled = prefs.getBoolean("reminders_enabled", true)
                    val minutesBefore = prefs.getInt("reminders_offset_min", 10)

                    NotificationHelper.rescheduleAllAlarms(context, lessons, minutesBefore, enabled)
                    LessonLiveTimerHelper.scheduleLessonLiveAlarms(
                        context,
                        lessons,
                        LessonLiveTimerHelper.isEnabled(context)
                    )

                    // Reschedule homework reminder and 3 AM reset
                    val hwEnabled = prefs.getBoolean("homework_reminder_enabled", true)
                    val hwHour = prefs.getInt("homework_reminder_hour", 18)
                    val hwMinute = prefs.getInt("homework_reminder_minute", 0)
                    if (hwEnabled) {
                        NotificationHelper.scheduleHomeworkDailyAlarm(context, hwHour, hwMinute)
                    }
                    NotificationHelper.scheduleDaily3AmResetAlarm(context)

                    TablicsWidgetProvider.updateAllWidgets(context)
                } catch (_: Exception) {
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
