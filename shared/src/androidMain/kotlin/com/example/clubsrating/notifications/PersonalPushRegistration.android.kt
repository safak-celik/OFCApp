package com.example.clubsrating.notifications

import com.google.firebase.messaging.FirebaseMessaging
import com.russhwolf.settings.Settings
import kotlinx.coroutines.tasks.await
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

internal actual suspend fun platformPushToken(): String? = FirebaseMessaging.getInstance().token.await()

@OptIn(ExperimentalUuidApi::class)
internal actual fun platformDeviceId(): String? {
    val settings = Settings()
    return settings.getStringOrNull(DEVICE_ID_KEY) ?: Uuid.random().toString().also { settings.putString(DEVICE_ID_KEY, it) }
}

@OptIn(ExperimentalUuidApi::class)
internal actual fun rotatePlatformDeviceId() {
    Settings().putString(DEVICE_ID_KEY, Uuid.random().toString())
}

internal actual val pushPlatformName: String = "android"

private const val DEVICE_ID_KEY = "push_device_id"
