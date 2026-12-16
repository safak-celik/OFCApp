package com.example.clubsrating.feature.account.presentation.deletion

import com.example.clubsrating.base.BaseEvent
import com.example.clubsrating.feature.account.domain.AppleTokenRevoker
import com.example.clubsrating.feature.account.domain.ProviderResult
import com.example.clubsrating.feature.account.domain.SignInProvider

internal sealed interface AccountDeletionEvent : BaseEvent {
    /** Platform hook that revokes the Apple token after an Apple re-authentication (iOS only). */
    class AttachAppleTokenRevoker(val revoker: AppleTokenRevoker?) : AccountDeletionEvent

    data class ConfirmTextChanged(val value: String) : AccountDeletionEvent

    class PasswordChanged(val value: String) : AccountDeletionEvent {
        override fun toString(): String = "PasswordChanged([redacted])"
    }

    /** The screen checks the typed confirmation word, which is localized. */
    data object ContinueToReauthentication : AccountDeletionEvent

    data object DeleteWithPassword : AccountDeletionEvent

    data class DeleteWithProvider(val provider: SignInProvider) : AccountDeletionEvent

    data class ProviderResultReceived(val requestId: Long, val result: ProviderResult) : AccountDeletionEvent

    data object ConsumeProviderRequest : AccountDeletionEvent

    data object ConsumeDeleted : AccountDeletionEvent

    data object DismissError : AccountDeletionEvent

    data object RetryLoad : AccountDeletionEvent
}
