package com.example.clubsrating.core

import com.example.clubsrating.core.data.network.AppCheckTokenProvider
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Firebase App Check token from Swift (`AppCheck.swift`); must call the callback exactly once. */
interface AppCheckTokenBridge {
    fun requestToken(callback: AppCheckTokenCallback)
}

interface AppCheckTokenCallback {
    fun onToken(token: String?)
}

internal fun AppCheckTokenBridge.asProvider(): AppCheckTokenProvider = AppCheckTokenProvider {
    suspendCancellableCoroutine { continuation ->
        requestToken(
            object : AppCheckTokenCallback {
                override fun onToken(token: String?) {
                    if (continuation.isActive) continuation.resume(token)
                }
            },
        )
    }
}
