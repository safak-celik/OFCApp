package com.safakcelik.ofcapp.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.ofcapp.notifications.PushNotificationsBridge
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.safakcelik.ofcapp.MainActivity
import com.safakcelik.ofcapp.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private const val CHANNEL_ID = "availability_updates"
private const val CHANNEL_NAME = "Team-Updates"
private const val CHANNEL_DESCRIPTION = "Benachrichtigungen zu Availability-Umfragen deines Teams."
private const val NOTIFICATION_ID = 1001

class ClubsFirebaseMessagingService : FirebaseMessagingService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        ensureAvailabilityNotificationChannel(this)
    }

    override fun onNewToken(token: String) {
        serviceScope.launch {
            runCatching { PushNotificationsBridge.syncDeviceTokenToSession() }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title ?: message.data["title"] ?: "Salih"
        val body = message.notification?.body ?: message.data["body"]
            ?: "Senin Amk."
        val openAvailabilityTab = message.data["type"] == "availability_started"
        showNotification(title = title, body = body, openAvailabilityTab = openAvailabilityTab)
    }

    private fun showNotification(
        title: String,
        body: String,
        openAvailabilityTab: Boolean,
    ) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return
        }

        val launchIntent =
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (openAvailabilityTab) {
                    putExtra(EXTRA_OPEN_AVAILABILITY, true)
                }
            }
        val pendingIntent =
            PendingIntent.getActivity(
                this,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        val notification =
            NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

        @SuppressLint("MissingPermission")
        NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification)
    }
}

fun ensureAvailabilityNotificationChannel(context: Context) {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    val channel =
        NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH).apply {
            description = CHANNEL_DESCRIPTION
        }
    manager.createNotificationChannel(channel)
}
