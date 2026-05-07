package com.example.ofcapp.notifications

import platform.Foundation.NSNotificationCenter

actual object PushNotificationsBridge {
    actual suspend fun syncDeviceTokenToSession() {
        NSNotificationCenter.defaultCenter.postNotificationName("SyncPushNotificationsToken", null)
    }
}


