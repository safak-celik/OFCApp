package com.example.ofcapp.feature.account.presentation

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.feature.account.domain.SignInProvider

internal enum class PersonalAccountMode {
    RESTORE,
    SIGN_IN,
    REGISTER,
    RESET_PASSWORD,
    VERIFY_EMAIL,

    /** Typo in the email: delete the unverified account and register again. */
    CORRECT_EMAIL,
    SIGNED_IN,
    CONFIRM_LINK,
}

internal enum class PersonalAccountMessage {
    INVALID_EMAIL,
    MISSING_PASSWORD,
    PASSWORD_TOO_SHORT,
    INVALID_CREDENTIALS,
    WRONG_PASSWORD,
    EMAIL_CORRECTION_READY,
    WEAK_PASSWORD,
    TOO_MANY_ATTEMPTS,
    NETWORK,
    ERROR,
    REGISTRATION_UNKNOWN,
    REGISTRATION_RECOVERED,
    ACCOUNT_CONFLICT,
    RESET_SENT,
    VERIFICATION_SENT,
    NOT_VERIFIED,
    ACCOUNT_EXISTS,
    CREDENTIAL_IN_USE,
    LINKED,
}

internal data class PersonalAccountViewState(
    val mode: PersonalAccountMode = PersonalAccountMode.SIGN_IN,
    val email: String = "",
    val password: String = "",
    val isBusy: Boolean = false,
    val message: PersonalAccountMessage? = null,
    val isError: Boolean = false,
    val accountConflict: Boolean = false,
    // Provider waiting to be linked after the user signed in with the existing method.
    val pendingLink: SignInProvider? = null,
    /** Provider sign-in the screen has to run. Consumed by the screen. */
    val providerRequest: ProviderRequest? = null,
    /** The account is ready (verified); the caller continues its journey. Consumed by the screen. */
    val isAccountVerified: Boolean = false,
) : BaseViewState {
    override fun toString(): String = "PersonalAccountViewState(mode=$mode, email=[redacted], password=[redacted], isBusy=$isBusy, isError=$isError)"
}
