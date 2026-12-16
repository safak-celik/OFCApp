package com.example.clubsrating.notifications

import android.app.NotificationManager
import android.content.Context
import org.koin.core.context.GlobalContext

actual object PushNotificationsBridge {
    // Android reads the token in Kotlin (see PersonalPushRegistration).
    actual suspend fun requestNativeTokenSync() = Unit

    actual fun clearDeliveredNotifications() {
        val context: Context = GlobalContext.get().get()
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancelAll()
    }
}
