package com.example.myrhythm

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class RhythmMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)

        // Токен нужен для тестовой отправки из Firebase Console.
        Log.d("MyRhythmPush", "FCM_TOKEN=$token")
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val title = message.notification?.title
            ?: message.data["title"]
            ?: "Мой ритм"

        val body = message.notification?.body
            ?: message.data["body"]
            ?: return

        PushNotifications.show(
            context = this,
            title = title,
            body = body
        )
    }
}