package com.example.clubsrating.notifications

actual object PushNotificationsBridge {
    // Android reads the token in Kotlin (see PersonalPushRegistration).
    actual suspend fun requestNativeTokenSync() = Unit
}
