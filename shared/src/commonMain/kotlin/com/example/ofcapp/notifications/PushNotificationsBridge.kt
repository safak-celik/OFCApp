package com.example.ofcapp.notifications

import com.example.ofcapp.core.auth.withLegacyFirebaseGate
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth

expect object PushNotificationsBridge {
    suspend fun syncDeviceTokenToSession()
}

suspend fun syncLegacyDeviceTokenToSession() {
    val user = Firebase.auth.currentUser ?: return
    if (!user.isAnonymous) return
    val uid = user.uid
    withLegacyFirebaseGate {
        val current = Firebase.auth.currentUser
        if (current != null && current.isAnonymous && current.uid == uid) {
            PushNotificationsBridge.syncDeviceTokenToSession()
        }
    }
}
