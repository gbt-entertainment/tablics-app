package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.LessonRepository
import com.example.notification.NotificationHelper
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.example.widget.TablicsWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TablicsApplication : Application() {

    lateinit var repository: LessonRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = AppDatabase.getInstance(this)
        repository = LessonRepository(database.lessonDao(), database.lessonTemplateDao(), this)

        NotificationHelper.createNotificationChannel(this)

        // Subscribe to public school-wide announcements when Firebase is configured.
        if (FirebaseApp.getApps(this).isNotEmpty()) {
            FirebaseMessaging.getInstance().subscribeToTopic("tablics_all")
        }
        com.example.data.billing.RuStoreBillingManager.init(this)

        CoroutineScope(Dispatchers.IO).launch {
            // Do not add any lessons automatically from ourselves!
            TablicsWidgetProvider.updateAllWidgets(this@TablicsApplication)
        }
    }
}
