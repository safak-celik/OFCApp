package com.example.ofcapp.notifications

import com.google.firebase.messaging.FirebaseMessaging
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.tasks.await
import kotlin.time.Clock

actual object PushNotificationsBridge {
    actual suspend fun syncDeviceTokenToSession() {
        val userId = Firebase.auth.currentUser?.uid ?: return
        val token = FirebaseMessaging.getInstance().token.await().trim()
        if (token.isEmpty()) return

        val sessionDoc = Firebase.firestore.collection("app_sessions").document(userId)
        val sessionSnapshot = sessionDoc.get()
        if (!sessionSnapshot.exists) return

        sessionDoc.updateFields {
            "fcmToken" to token
            "platform" to "android"
            "fcmTokenUpdatedAt" to Clock.System.now().toEpochMilliseconds()
        }
    }
}



