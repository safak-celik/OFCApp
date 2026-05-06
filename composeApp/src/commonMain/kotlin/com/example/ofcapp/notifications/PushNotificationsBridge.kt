package com.example.ofcapp.notifications

expect object PushNotificationsBridge {
    suspend fun syncDeviceTokenToSession()
}

