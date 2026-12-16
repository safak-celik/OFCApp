package com.example.clubsrating.feature.account.presentation

import com.example.clubsrating.base.BaseEvent
import com.example.clubsrating.feature.account.domain.ProviderResult

internal sealed interface PersonalAccountEvent : BaseEvent {
    class EmailChanged(val value: String) : PersonalAccountEvent {
        override fun toString(): String = "EmailChanged([redacted])"
    }

    class PasswordChanged(val value: String) : PersonalAccountEvent {
        override fun toString(): String = "PasswordChanged([redacted])"
    }

    class ConfirmPasswordChanged(val value: String) : PersonalAccountEvent {
        override fun toString(): String = "ConfirmPasswordChanged([redacted])"
    }

    data class ModeChanged(val mode: PersonalAccountMode) : PersonalAccountEvent
    data object Submit : PersonalAccountEvent
    data object Google : PersonalAccountEvent
    data object Apple : PersonalAccountEvent
    data object ResendVerification : PersonalAccountEvent
    data object SignOut : PersonalAccountEvent
    data object ConfirmLink : PersonalAccountEvent
    data object SkipLink : PersonalAccountEvent
    data object CancelLink : PersonalAccountEvent
    data object StartEmailCorrection : PersonalAccountEvent
    data object CancelEmailCorrection : PersonalAccountEvent

    data object StartEmailChange : PersonalAccountEvent

    data object CancelEmailChange : PersonalAccountEvent

    class NewEmailChanged(val value: String) : PersonalAccountEvent {
        override fun toString(): String = "NewEmailChanged([redacted])"
    }

    /** The app found the stored sign-in invalid at start and already signed out; explain why. */
    data object ShowSessionInvalid : PersonalAccountEvent

    /** Opens with "create account" or "sign in" depending on where the user came from. */
    data class PreferMode(val mode: PersonalAccountMode) : PersonalAccountEvent

    data class ProviderResultReceived(val requestId: Long, val result: ProviderResult) : PersonalAccountEvent

    /** Background check while the verification screen is visible. */
    data object CheckVerificationSilently : PersonalAccountEvent

    data object ConsumeProviderRequest : PersonalAccountEvent

    data object ConsumeAccountVerified : PersonalAccountEvent

    data object DismissError : PersonalAccountEvent
}
