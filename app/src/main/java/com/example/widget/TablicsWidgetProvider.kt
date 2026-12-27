package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import com.example.data.Lesson
import com.example.ui.localization.AppL10nServices
import com.example.ui.localization.Strings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar

class TablicsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisWidget = ComponentName(context, TablicsWidgetProvider::class.java)
            val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
            for (appWidgetId in allWidgetIds) {
                updateAppWidget(context, appWidgetManager, appWidgetId)
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.tablics.ACTION_REFRESH_WIDGET"

        fun updateAllWidgets(context: Context) {
            val intent = Intent(context, TablicsWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            context.sendBroadcast(intent)
            BubblesCompactWidgetProvider.updateAllWidgets(context)
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_tablics)

            // Setup click intent to open main activity
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            // Asynchronously fetch today's lessons
            CoroutineScope(Dispatchers.IO).launch {
                val lang = Strings.currentLanguage(context)
                val locale = Strings.localeFor(lang)
                try {
                    val cal = Calendar.getInstance()
                    val isoDay = when (cal.get(Calendar.DAY_OF_WEEK)) {
                        Calendar.MONDAY -> 1
                        Calendar.TUESDAY -> 2
                        Calendar.WEDNESDAY -> 3
                        Calendar.THURSDAY -> 4
                        Calendar.FRIDAY -> 5
                        Calendar.SATURDAY -> 6
                        Calendar.SUNDAY -> 7
                        else -> 1
                    }

                    val dayFormat = SimpleDateFormat("EEEE, d MMMM", locale)
                    val formattedDate = dayFormat.format(cal.time).replaceFirstChar {
                        if (it.isLowerCase()) it.titlecase(locale) else it.toString()
                    }

                    val db = AppDatabase.getInstance(context)
                    val todayLessons = db.lessonDao().getLessonsForDaySync(isoDay)

                    val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

                    // Find current or next lesson
                    var currentLesson: Lesson? = null
                    var nextLesson: Lesson? = null

                    for (lesson in todayLessons) {
                        val startMin = parseTimeToMinutes(lesson.startTime)
                        val endMin = parseTimeToMinutes(lesson.endTime)

                        if (nowMinutes in startMin..endMin) {
                            currentLesson = lesson
                            break
                        } else if (startMin > nowMinutes && nextLesson == null) {
                            nextLesson = lesson
                        }
                    }

                    views.setTextViewText(R.id.widget_day_name, formattedDate)
                    views.setTextViewText(R.id.widget_lesson_count, AppL10nServices.widgetLessonsCount(todayLessons.size, lang))
                    views.setTextViewText(R.id.widget_tap_hint, AppL10nServices.widgetTapHint(lang))

                    when {
                        currentLesson != null -> {
                            views.setTextViewText(R.id.widget_status_label, AppL10nServices.widgetNowRunning(lang))
                            views.setTextViewText(R.id.widget_subject, currentLesson.subject)
                            views.setTextViewText(
                                R.id.widget_time,
                                "${currentLesson.startTime} - ${currentLesson.endTime}"
                            )
                            val hwText = if (currentLesson.homework.isNotBlank()) " 📝 " + currentLesson.homework else ""
                            views.setTextViewText(R.id.widget_teacher, (currentLesson.teacher + hwText).trim())
                        }
                        nextLesson != null -> {
                            val waitMin = parseTimeToMinutes(nextLesson.startTime) - nowMinutes
                            views.setTextViewText(R.id.widget_status_label, AppL10nServices.widgetNextIn(waitMin, lang))
                            views.setTextViewText(R.id.widget_subject, nextLesson.subject)
                            views.setTextViewText(
                                R.id.widget_time,
                                "${nextLesson.startTime} - ${nextLesson.endTime}"
                            )
                            val hwText = if (nextLesson.homework.isNotBlank()) " 📝 " + nextLesson.homework else ""
                            views.setTextViewText(R.id.widget_teacher, (nextLesson.teacher + hwText).trim())
                        }
                        todayLessons.isNotEmpty() -> {
                            views.setTextViewText(R.id.widget_status_label, AppL10nServices.widgetAllDoneStatus(lang))
                            views.setTextViewText(R.id.widget_subject, AppL10nServices.widgetAllDoneSubject(lang))
                            views.setTextViewText(R.id.widget_time, AppL10nServices.widgetAllDoneTotal(todayLessons.size, lang))
                            views.setTextViewText(R.id.widget_teacher, AppL10nServices.widgetAllDoneTip(lang))
                        }
                        else -> {
                            views.setTextViewText(R.id.widget_status_label, AppL10nServices.widgetDayOffStatus(lang))
                            views.setTextViewText(R.id.widget_subject, AppL10nServices.widgetDayOffSubject(lang))
                            views.setTextViewText(R.id.widget_time, "--:--")
                            views.setTextViewText(R.id.widget_teacher, AppL10nServices.widgetDayOffTip(lang))
                        }
                    }

                    appWidgetManager.updateAppWidget(appWidgetId, views)
                } catch (_: Exception) {
                    // Fallback
                    views.setTextViewText(R.id.widget_day_name, "Tablics")
                    views.setTextViewText(R.id.widget_subject, AppL10nServices.widgetOpenHint(lang))
                    views.setTextViewText(R.id.widget_tap_hint, AppL10nServices.widgetTapHint(lang))
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            }
        }

        private fun parseTimeToMinutes(timeStr: String): Int {
            val parts = timeStr.split(":")
            val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
            val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
            return h * 60 + m
        }
    }
}
