package com.example.clubsrating.auth

import com.example.clubsrating.feature.account.domain.ProviderCredential
import com.example.clubsrating.feature.account.domain.ProviderResult
import com.example.clubsrating.feature.account.domain.ProviderSignInLauncher
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Native provider flow implemented in Swift (`AppleSignIn.swift`, `GoogleSignIn.swift`).
 * Must call exactly one callback method on the main thread and must not change the Firebase session.
 */
interface NativeSignInBridge {
    fun request(callback: NativeSignInCallback)
}

interface NativeSignInCallback {
    fun onSuccess(credential: ProviderCredential)

    fun onCancelled()

    fun onFailure()
}

internal fun NativeSignInBridge.asLauncher(): ProviderSignInLauncher = ProviderSignInLauncher {
    suspendCancellableCoroutine { continuation ->
        fun complete(result: ProviderResult) {
            if (continuation.isActive) continuation.resume(result)
        }
        request(
            object : NativeSignInCallback {
                override fun onSuccess(credential: ProviderCredential) = complete(ProviderResult.Success(credential))

                override fun onCancelled() = complete(ProviderResult.Cancelled)

                override fun onFailure() = complete(ProviderResult.Failure)
            },
        )
    }
}
