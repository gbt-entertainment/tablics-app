package com.example.notification

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class TablicsMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title
            ?: message.data["title"]
            ?: "Объявление Tablics"
        val body = message.notification?.body
            ?: message.data["body"]
            ?: return

        NotificationHelper.showBroadcastNotification(
            context = this,
            title = title,
            body = body,
            url = message.data["url"].orEmpty(),
            notificationId = message.messageId?.hashCode() ?: (title + body).hashCode()
        )
    }
}
