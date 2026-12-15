package com.example.ofcapp.notifications

import platform.Foundation.NSNotificationCenter

actual object PushNotificationsBridge {
    actual suspend fun requestNativeTokenSync() {
        NSNotificationCenter.defaultCenter.postNotificationName("SyncPushNotificationsToken", null)
    }
}
