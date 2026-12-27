package com.example.notification

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.example.ui.localization.AppL10nServices
import com.example.ui.localization.Strings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class LessonLiveTimerService : Service() {

    companion object {
        const val ACTION_START_OR_UPDATE = "com.example.tablics.LIVE_SERVICE_START"
        const val ACTION_STOP = "com.example.tablics.LIVE_SERVICE_STOP"

        @Volatile
        var isRunning: Boolean = false

        @Volatile
        var isTestRunning: Boolean = false
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null
    private var currentSignature: String = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || intent.action == ACTION_STOP) {
            stopServiceCleanly()
            return START_NOT_STICKY
        }

        val lessonKey = intent.getStringExtra(LessonLiveTimerHelper.EXTRA_LESSON_KEY) ?: ""
        val subject = intent.getStringExtra(LessonLiveTimerHelper.EXTRA_SUBJECT)
            ?: AppL10nServices.defaultLessonSubject(Strings.currentLanguage(this))
        val startTime = intent.getStringExtra(LessonLiveTimerHelper.EXTRA_START_TIME) ?: ""
        val endTime = intent.getStringExtra(LessonLiveTimerHelper.EXTRA_END_TIME) ?: ""
        val classroom = intent.getStringExtra(LessonLiveTimerHelper.EXTRA_CLASSROOM) ?: ""
        val colorHex = intent.getStringExtra(LessonLiveTimerHelper.EXTRA_COLOR_HEX) ?: "#4F46E5"
        val startMillis = intent.getLongExtra(LessonLiveTimerHelper.EXTRA_START_MILLIS, System.currentTimeMillis())
        val endMillis = intent.getLongExtra(LessonLiveTimerHelper.EXTRA_END_MILLIS, System.currentTimeMillis() + 60_000L)
        val isTest = intent.getBooleanExtra(LessonLiveTimerHelper.EXTRA_IS_TEST, false)

        if (endMillis <= System.currentTimeMillis()) {
            stopServiceCleanly()
            return START_NOT_STICKY
        }

        val signature = "$lessonKey|$subject|$classroom|$colorHex|$startMillis|$endMillis"
        // Skip redundant restarts for the exact same active lesson if already ticking
        if (isRunning && !isTest && !isTestRunning && currentSignature.isNotBlank() && currentSignature == signature) {
            return START_NOT_STICKY
        }

        currentSignature = signature
        isRunning = true
        isTestRunning = isTest

        val initialNotification = LessonLiveTimerHelper.buildLiveNotification(
            context = this,
            subject = subject,
            startTime = startTime,
            endTime = endTime,
            classroom = classroom,
            colorHex = colorHex,
            startMillis = startMillis,
            endMillis = endMillis,
            lessonKey = lessonKey,
            nowMillis = System.currentTimeMillis(),
            isTestMode = isTest,
            includeShortCriticalText = true
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                LessonLiveTimerHelper.LIVE_NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(LessonLiveTimerHelper.LIVE_NOTIFICATION_ID, initialNotification)
        }

        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            while (isActive) {
                delay(1000L)
                val now = System.currentTimeMillis()
                if (now >= endMillis) {
                    stopServiceCleanly()
                    break
                }
                val updated = LessonLiveTimerHelper.buildLiveNotification(
                    context = this@LessonLiveTimerService,
                    subject = subject,
                    startTime = startTime,
                    endTime = endTime,
                    classroom = classroom,
                    colorHex = colorHex,
                    startMillis = startMillis,
                    endMillis = endMillis,
                    lessonKey = lessonKey,
                    nowMillis = now,
                    isTestMode = isTest,
                    includeShortCriticalText = true
                )
                try {
                    NotificationManagerCompat.from(this@LessonLiveTimerService)
                        .notify(LessonLiveTimerHelper.LIVE_NOTIFICATION_ID, updated)
                } catch (_: SecurityException) {
                    stopServiceCleanly()
                    break
                }
            }
        }

        return START_NOT_STICKY
    }

    private fun stopServiceCleanly() {
        tickerJob?.cancel()
        tickerJob = null
        isRunning = false
        isTestRunning = false
        currentSignature = ""
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {}
        try {
            NotificationManagerCompat.from(this).cancel(LessonLiveTimerHelper.LIVE_NOTIFICATION_ID)
        } catch (_: Exception) {}
        stopSelf()
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        isRunning = false
        isTestRunning = false
        serviceScope.cancel()
        super.onDestroy()
    }
}
