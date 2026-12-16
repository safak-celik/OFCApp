package com.example.clubsrating.auth

import com.example.clubsrating.feature.account.domain.AppleTokenRevoker
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Implemented in Swift with Auth.auth().revokeToken(withAuthorizationCode:); calls the callback exactly once. */
interface AppleTokenRevokeBridge {
    fun revoke(
        authorizationCode: String,
        callback: AppleTokenRevokeCallback,
    )
}

interface AppleTokenRevokeCallback {
    fun onComplete(success: Boolean)
}

internal fun AppleTokenRevokeBridge.asRevoker(): AppleTokenRevoker = AppleTokenRevoker { code ->
    suspendCancellableCoroutine { continuation ->
        revoke(
            code,
            object : AppleTokenRevokeCallback {
                override fun onComplete(success: Boolean) {
                    if (continuation.isActive) continuation.resume(success)
                }
            },
        )
    }
}
