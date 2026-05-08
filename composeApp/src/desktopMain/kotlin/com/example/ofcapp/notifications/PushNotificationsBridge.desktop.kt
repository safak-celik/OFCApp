package com.example.ofcapp.notifications

actual object PushNotificationsBridge {
    actual suspend fun syncDeviceTokenToSession() {
        // Push notifications not supported on Desktop
        // This is a no-op implementation
    }
}

