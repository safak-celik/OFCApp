package com.example.clubsrating.notifications

import platform.Foundation.NSNotificationCenter

actual object PushNotificationsBridge {
    actual suspend fun requestNativeTokenSync() {
        NSNotificationCenter.defaultCenter.postNotificationName("SyncPushNotificationsToken", null)
    }

    actual fun clearDeliveredNotifications() {
        NSNotificationCenter.defaultCenter.postNotificationName("ClearDeliveredPushNotifications", null)
    }
}
