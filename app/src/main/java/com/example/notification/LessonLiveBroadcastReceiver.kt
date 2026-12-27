package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class LessonLiveBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            LessonLiveTimerHelper.ACTION_STOP_LIVE_TIMER,
            LessonLiveTimerHelper.ACTION_DISMISS_LIVE_TIMER -> {
                val key = intent.getStringExtra(LessonLiveTimerHelper.EXTRA_LESSON_KEY) ?: ""
                if (key.isNotBlank()) {
                    LessonLiveTimerHelper.markDismissed(context, key)
                }
                LessonLiveTimerHelper.stopLiveTimer(context)
            }

            LessonLiveTimerHelper.ACTION_LESSON_LIVE_START,
            LessonLiveTimerHelper.ACTION_LESSON_LIVE_END -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val enabled = LessonLiveTimerHelper.isEnabled(context)
                        val lessons = AppDatabase.getInstance(context).lessonDao().getLessonsSync()
                        val active = LessonLiveTimerHelper.findActiveLessonNow(lessons)
                        if (enabled && active != null && !LessonLiveTimerHelper.isDismissed(context, active.key)) {
                            LessonLiveTimerHelper.postFallbackNotification(context, active)
                            LessonLiveTimerHelper.scheduleLiveEndAlarm(context, active.endMillis)
                        } else if (!LessonLiveTimerService.isTestRunning) {
                            LessonLiveTimerHelper.stopLiveTimer(context)
                        }
                        LessonLiveTimerHelper.scheduleLessonLiveAlarms(context, lessons, enabled)
                    } catch (_: Exception) {
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
