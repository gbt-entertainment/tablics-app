package com.example.notification

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.data.Lesson
import com.example.data.homework.HomeworkHelper
import com.example.ui.localization.AppL10nServices
import com.example.ui.localization.Strings
import java.util.Calendar

object NotificationHelper {

    const val CHANNEL_ID = "tablics_reminders_channel"
    const val CHANNEL_NAME = "Напоминания о занятиях"
    const val ACTION_LESSON_REMINDER = "com.example.tablics.ACTION_LESSON_REMINDER"

    const val HOMEWORK_CHANNEL_ID = "tablics_homework_channel"
    const val HOMEWORK_CHANNEL_NAME = "Напоминания о домашнем задании"

    const val BROADCAST_CHANNEL_ID = "tablics_broadcast_channel"

    const val HOMEWORK_ALARM_REQ_CODE = 7777
    const val DAILY_3AM_ALARM_REQ_CODE = 3000

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val lang = Strings.currentLanguage(context)
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val lessonChannel = NotificationChannel(
                CHANNEL_ID,
                AppL10nServices.lessonChannelName(lang),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = AppL10nServices.lessonChannelDesc(lang)
                enableVibration(true)
            }
            manager.createNotificationChannel(lessonChannel)

            val hwChannel = NotificationChannel(
                HOMEWORK_CHANNEL_ID,
                AppL10nServices.hwChannelName(lang),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = AppL10nServices.hwChannelDesc(lang)
                enableVibration(true)
            }
            manager.createNotificationChannel(hwChannel)

            val broadcastChannel = NotificationChannel(
                BROADCAST_CHANNEL_ID,
                "Объявления Tablics",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Важные объявления и сообщения от администрации Tablics"
                enableVibration(true)
            }
            manager.createNotificationChannel(broadcastChannel)
        }
        LessonLiveTimerHelper.createLiveChannel(context)
    }

    fun showBroadcastNotification(
        context: Context,
        title: String,
        body: String,
        url: String = "",
        notificationId: Int = (title + body).hashCode()
    ) {
        createNotificationChannel(context)
        val intent = if (url.startsWith("https://")) {
            Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))
        } else {
            Intent(context, MainActivity::class.java)
        }.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, BROADCAST_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Android 13+ notification permission may be denied.
        }
    }

    fun showInstantTestNotification(context: Context) {
        createNotificationChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            9999,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val lang = Strings.currentLanguage(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(AppL10nServices.testNotifTitle(lang))
            .setContentText(AppL10nServices.testNotifBody(lang))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            val manager = NotificationManagerCompat.from(context)
            manager.notify(9999, notification)
        } catch (_: SecurityException) {
            // Handled if permission not granted
        }
    }

    fun showInstantHomeworkTestNotification(context: Context) {
        createNotificationChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            8888,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val lang = Strings.currentLanguage(context)
        val notification = NotificationCompat.Builder(context, HOMEWORK_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(AppL10nServices.hwTestNotifTitle(lang))
            .setContentText(AppL10nServices.hwTestNotifBody(lang))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            val manager = NotificationManagerCompat.from(context)
            manager.notify(8888, notification)
        } catch (_: SecurityException) {
            // Handled if permission not granted
        }
    }

    fun scheduleLessonAlarm(context: Context, lesson: Lesson, minutesBefore: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerTime = computeNextTriggerTime(lesson.dayOfWeek, lesson.startTime, minutesBefore)

        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            action = ACTION_LESSON_REMINDER
            putExtra("EXTRA_LESSON_ID", lesson.id)
            putExtra("EXTRA_SUBJECT", lesson.subject)
            putExtra("EXTRA_TIME", "${lesson.startTime} - ${lesson.endTime}")
            putExtra("EXTRA_CLASSROOM", lesson.classroom)
            putExtra("EXTRA_MINUTES_BEFORE", minutesBefore)
            putExtra("EXTRA_DAY_OF_WEEK", lesson.dayOfWeek)
            putExtra("EXTRA_START_TIME", lesson.startTime)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            lesson.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                triggerTime,
                pendingIntent
            )
        }
    }

    fun cancelLessonAlarm(context: Context, lessonId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            action = ACTION_LESSON_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            lessonId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun rescheduleAllAlarms(context: Context, lessons: List<Lesson>, minutesBefore: Int, enabled: Boolean) {
        if (!enabled) {
            for (lesson in lessons) {
                cancelLessonAlarm(context, lesson.id)
            }
            return
        }
        for (lesson in lessons) {
            scheduleLessonAlarm(context, lesson, minutesBefore)
        }
    }

    /**
     * Schedules daily homework reminder alarm at specified [hour] and [minute].
     */
    fun scheduleHomeworkDailyAlarm(context: Context, hour: Int, minute: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }

        val intent = Intent(context, HomeworkBroadcastReceiver::class.java).apply {
            action = HomeworkBroadcastReceiver.ACTION_HOMEWORK_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            HOMEWORK_ALARM_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    cal.timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    cal.timeInMillis,
                    pendingIntent
                )
            }
        } catch (_: Exception) {
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                pendingIntent
            )
        }
    }

    fun cancelHomeworkDailyAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, HomeworkBroadcastReceiver::class.java).apply {
            action = HomeworkBroadcastReceiver.ACTION_HOMEWORK_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            HOMEWORK_ALARM_REQ_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    /**
     * Schedules the automatic 3:00 AM reset alarm for homework.
     */
    fun scheduleDaily3AmResetAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerTime = HomeworkHelper.getNext3AmTriggerTime()

        val intent = Intent(context, HomeworkBroadcastReceiver::class.java).apply {
            action = HomeworkBroadcastReceiver.ACTION_DAILY_3AM_RESET
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            DAILY_3AM_ALARM_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
            }
        } catch (_: Exception) {
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                triggerTime,
                pendingIntent
            )
        }
    }

    /**
     * Calculates the timestamp (epoch millis) for the next occurrence of this class.
     */
    fun computeNextTriggerTime(dayOfWeek: Int, startTime: String, minutesBefore: Int): Long {
        val parts = startTime.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 8
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 30

        val targetCalendarDay = when (dayOfWeek) {
            1 -> Calendar.MONDAY
            2 -> Calendar.TUESDAY
            3 -> Calendar.WEDNESDAY
            4 -> Calendar.THURSDAY
            5 -> Calendar.FRIDAY
            6 -> Calendar.SATURDAY
            7 -> Calendar.SUNDAY
            else -> Calendar.MONDAY
        }

        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, targetCalendarDay)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, -minutesBefore)
        }

        val now = System.currentTimeMillis()
        if (cal.timeInMillis <= now) {
            cal.add(Calendar.DAY_OF_YEAR, 7)
        }

        return cal.timeInMillis
    }
}
