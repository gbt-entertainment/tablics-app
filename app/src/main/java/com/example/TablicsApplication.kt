package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.LessonRepository
import com.example.notification.NotificationHelper
import com.example.widget.TablicsWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class TablicsApplication : Application() {

    lateinit var repository: LessonRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = AppDatabase.getInstance(this)
        repository = LessonRepository(database.lessonDao(), database.lessonTemplateDao(), this)

        NotificationHelper.createNotificationChannel(this)

        // Poll Cloudflare for new announcements; no push provider or extra app is required.
        val pollingConstraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val pollingRequest = PeriodicWorkRequestBuilder<BroadcastPollingWorker>(15, TimeUnit.MINUTES)
            .setConstraints(pollingConstraints)
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "tablics_broadcast_polling",
            ExistingPeriodicWorkPolicy.KEEP,
            pollingRequest
        )
        com.example.data.billing.RuStoreBillingManager.init(this)

        CoroutineScope(Dispatchers.IO).launch {
            // Do not add any lessons automatically from ourselves!
            TablicsWidgetProvider.updateAllWidgets(this@TablicsApplication)
        }
    }
}
