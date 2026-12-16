package com.example.clubsrating.notifications

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException
import kotlin.time.Clock

/** FCM token of this installation, or null where the native app writes the device document itself (iOS). */
internal expect suspend fun platformPushToken(): String?

/** Stable id of this app installation; the same value is used by the native iOS code. */
internal expect fun platformDeviceId(): String?

internal expect val pushPlatformName: String

/**
 * Device registration for personal accounts (`account_push/{uid}/devices/{deviceId}`). Cloud Functions subscribe
 * the token to the topics of all active memberships, so notifications follow memberships, not the active team.
 */
object PersonalPushRegistration {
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

    /** Best effort before sign-out, so the device stops receiving the account's team notifications. */
    suspend fun unregister() {
        val user = Firebase.auth.currentUser?.takeUnless { it.isAnonymous } ?: return
        val deviceId = platformDeviceId() ?: return
        try {
            Firebase.firestore.collection("account_push").document(user.uid).collection("devices").document(deviceId).delete()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
        }
    }
}

/** Synchronizes the push token of the signed-in personal account (no-op without one). */
suspend fun syncDeviceTokenForCurrentUser() {
    PersonalPushRegistration.register()
}
