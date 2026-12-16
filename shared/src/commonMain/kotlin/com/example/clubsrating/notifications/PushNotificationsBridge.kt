package com.example.clubsrating.notifications

/** Platform hook for native push-token handling. */
expect object PushNotificationsBridge {
    /** Asks the native app to write this device's FCM token (iOS); a no-op where Kotlin has the token (Android). */
    suspend fun requestNativeTokenSync()

    fun clearDeliveredNotifications()
}
