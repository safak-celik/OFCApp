package com.safakcelik.clubsrating.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.clubsrating.notifications.syncDeviceTokenForCurrentUser
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.safakcelik.clubsrating.MainActivity
import com.safakcelik.clubsrating.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import androidx.core.net.toUri

private const val CHANNEL_ID = "availability_updates"
private const val CHANNEL_NAME = "Team-Updates"
private const val CHANNEL_DESCRIPTION = "Benachrichtigungen zu Availability-Umfragen deines Teams."
private const val NOTIFICATION_ID = 1001
private const val FAVORITE_MATCH_CHANNEL_ID = "favorite_match_updates"

class ClubsFirebaseMessagingService : FirebaseMessagingService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        ensureAvailabilityNotificationChannel(this)
    }

    override fun onNewToken(token: String) {
        serviceScope.launch {
            runCatching { syncDeviceTokenForCurrentUser() }
                .onFailure { Log.w("PushNotifications", "Device token synchronization failed", it) }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title ?: message.data["title"] ?: ""
        val body = message.notification?.body ?: message.data["body"] ?: ""
        val openAvailabilityTab = message.data["type"] == "availability_started"
        val favoriteMatch = isFavoriteNotificationType(message.data["type"])
        val calendarEvent = message.data["type"] == TEAM_EVENT_TYPE
        showNotification(
            title = title,
            body = body,
            openAvailabilityTab = openAvailabilityTab,
            favoriteMatchData = if (favoriteMatch) message.data else null,
            calendarEventData = if (calendarEvent) message.data else null,
        )
    }

    private fun showNotification(
        title: String,
        body: String,
        openAvailabilityTab: Boolean,
        favoriteMatchData: Map<String, String>?,
        calendarEventData: Map<String, String>?,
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
                favoriteMatchData?.let { payload ->
                    listOf("type", "clubId", "platform", "displayName").forEach { key -> putExtra(key, payload[key]) }
                    data = "ofcapp://favorite-match/${payload["notificationId"].orEmpty()}".toUri()
                }
                calendarEventData?.let { payload ->
                    listOf("type", "clubId", "eventId").forEach { key -> putExtra(key, payload[key]) }
                    data = Uri.Builder().scheme("clubsrating").authority("team-event")
                        .appendPath(payload["clubId"].orEmpty()).appendPath(payload["eventId"].orEmpty()).build()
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
            NotificationCompat.Builder(this, if (favoriteMatchData == null) CHANNEL_ID else FAVORITE_MATCH_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

        @SuppressLint("MissingPermission")
        if (calendarEventData != null) {
            NotificationManagerCompat.from(this).notify("team-event:${calendarEventData["clubId"]}:${calendarEventData["eventId"]}", 0, notification)
        } else if (favoriteMatchData == null) {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification)
        } else {
            NotificationManagerCompat.from(this).notify(favoriteMatchData["notificationId"], 0, notification)
        }
    }
}

fun ensureAvailabilityNotificationChannel(context: Context) {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    val channel =
        NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH).apply {
            description = CHANNEL_DESCRIPTION
        }
    manager.createNotificationChannel(channel)
    manager.createNotificationChannel(
        NotificationChannel(
            FAVORITE_MATCH_CHANNEL_ID,
            context.getString(R.string.favorite_match_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.favorite_match_channel_description)
        },
    )
}
