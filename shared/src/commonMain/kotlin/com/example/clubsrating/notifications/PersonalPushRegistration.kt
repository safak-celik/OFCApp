package com.example.clubsrating.notifications

import com.example.clubsrating.core.data.network.FirebaseCallableClient
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.time.Clock

/** FCM token of this installation, or null where the native app writes the device document itself (iOS). */
internal expect suspend fun platformPushToken(): String?

/** Stable id of this app installation; the same value is used by the native iOS code. */
internal expect fun platformDeviceId(): String?

internal expect fun rotatePlatformDeviceId()

internal expect val pushPlatformName: String

/**
 * Device registration for personal accounts (`account_push/{uid}/devices/{deviceId}`).
 */
object PersonalPushRegistration {
    fun renewDeviceId() = rotatePlatformDeviceId()

    suspend fun register() {
        val user = Firebase.auth.currentUser?.takeUnless { it.isAnonymous } ?: return
        if (!user.isEmailVerified) return
        val token = platformPushToken()?.trim()
        if (token == null) {
            PushNotificationsBridge.requestNativeTokenSync()
            return
        }
        if (token.isEmpty()) return
        val deviceId = platformDeviceId() ?: return
        Firebase.firestore.collection("account_push").document(user.uid).collection("devices").document(deviceId).set(
            mapOf("token" to token, "platform" to pushPlatformName, "updatedAtMs" to Clock.System.now().toEpochMilliseconds()),
        )
    }

    /** Wait for a server-confirmed revocation; a queued offline Firestore write is not sufficient. */
    suspend fun unregister(
        expectedAccountId: String,
        callable: FirebaseCallableClient,
    ) {
        check(Firebase.auth.currentUser?.uid == expectedAccountId) { "The signed-in account changed before push sign-out." }
        val deviceId = checkNotNull(platformDeviceId()) { "The push device ID is unavailable." }
        val removed = withTimeoutOrNull(15_000) {
            callable.call("unregisterPushDevice", buildJsonObject { put("deviceId", deviceId) })
                .jsonObject["removed"]?.jsonPrimitive?.booleanOrNull == true
        }
        check(removed == true) { "Push sign-out was not confirmed by the server." }
        check(Firebase.auth.currentUser?.uid == expectedAccountId) { "The signed-in account changed during push sign-out." }
    }
}

/** Synchronizes the push token of the signed-in personal account (no-op without one). */
suspend fun syncDeviceTokenForCurrentUser() {
    PersonalPushRegistration.register()
}
