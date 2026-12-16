package com.safakcelik.clubsrating.appcheck

import com.example.clubsrating.core.data.network.AppCheckTokenProvider
import com.google.firebase.appcheck.FirebaseAppCheck
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** App Check token for the callables, which run over Ktor instead of the Firebase Functions SDK. */
internal class FirebaseAppCheckTokenProvider : AppCheckTokenProvider {
    override suspend fun token(): String? = suspendCancellableCoroutine { continuation ->
        FirebaseAppCheck.getInstance().getAppCheckToken(false)
            .addOnSuccessListener { result -> if (continuation.isActive) continuation.resume(result.token) }
            .addOnFailureListener { if (continuation.isActive) continuation.resume(null) }
    }
}
