package com.example.clubsrating.core.data.network

import kotlin.concurrent.Volatile

/** Delivers a Firebase App Check token from the platform SDK, or null if none is available right now. */
fun interface AppCheckTokenProvider {
    suspend fun token(): String?
}

/**
 * Firestore and Auth attach App Check tokens themselves. Callables run over Ktor (see [FirebaseCallableClient]),
 * so they read the token from here; the platform entry points install the provider once at start.
 */
internal object AppCheckTokens {
    @Volatile
    var provider: AppCheckTokenProvider? = null
}

/** Called once by the platform entry point, after the App Check SDK has been set up. */
fun installAppCheckTokenProvider(provider: AppCheckTokenProvider) {
    AppCheckTokens.provider = provider
}
