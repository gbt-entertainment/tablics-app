package com.example.notification

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.ui.localization.AppL10nServices
import com.example.ui.localization.Strings

class ReminderBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val lang = Strings.currentLanguage(context)
        val lessonId = intent.getLongExtra("EXTRA_LESSON_ID", 0L)
        val subject = intent.getStringExtra("EXTRA_SUBJECT") ?: AppL10nServices.lessonReminderDefaultSubject(lang)
        val time = intent.getStringExtra("EXTRA_TIME") ?: ""
        val classroom = intent.getStringExtra("EXTRA_CLASSROOM") ?: ""
        val minutesBefore = intent.getIntExtra("EXTRA_MINUTES_BEFORE", 10)
        val dayOfWeek = intent.getIntExtra("EXTRA_DAY_OF_WEEK", 1)
        val startTime = intent.getStringExtra("EXTRA_START_TIME") ?: "08:30"

        NotificationHelper.createNotificationChannel(context)

        val mainIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAV_TO_DAY", dayOfWeek)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            lessonId.toInt(),
            mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = AppL10nServices.lessonReminderTitle(subject, lang)
        val body = AppL10nServices.lessonReminderBody(startTime, time, lang)

        val notification = NotificationCompat.Builder(context, NotificationHelper.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(lessonId.toInt(), notification)
        } catch (_: SecurityException) {
            // Permission not granted
        }

        // Reschedule for next week
        val nextTrigger = NotificationHelper.computeNextTriggerTime(dayOfWeek, startTime, minutesBefore)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager
        val selfPendingIntent = PendingIntent.getBroadcast(
            context,
            lessonId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            alarmManager?.setExactAndAllowWhileIdle(
                android.app.AlarmManager.RTC_WAKEUP,
                nextTrigger,
                selfPendingIntent
            )
        } catch (_: Exception) {
            alarmManager?.set(
                android.app.AlarmManager.RTC_WAKEUP,
                nextTrigger,
                selfPendingIntent
            )
        }
    }
}
