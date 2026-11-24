// ==========================================
// File: FawrikaFirebaseMessagingService.kt
// ==========================================

package com.example.fawrikapl.core.notification


import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class FawrikaFirebaseMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val title = message.data["title"] ?: message.notification?.title
        val body = message.data["body"] ?: message.notification?.body
        val token = message.data["token"] ?: "${title}_${System.currentTimeMillis()}"

        FplAlertManager.showNotification(
            context = applicationContext,
            uniqueKey = token,
            title = title,
            body = body
        )
    }

}
