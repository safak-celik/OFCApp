package com.example.clubsrating.feature.account.presentation

import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.account_change_email_title
import clubsrating.composeapp.generated.resources.account_correct_email_title
import clubsrating.composeapp.generated.resources.account_error_sign_out
import clubsrating.composeapp.generated.resources.account_link_title
import clubsrating.composeapp.generated.resources.account_reset_title
import clubsrating.composeapp.generated.resources.account_verify_title
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.base.BaseViewState
import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.feature.account.domain.SignInProvider
import org.jetbrains.compose.resources.StringResource

internal enum class PersonalAccountMode {
    RESTORE,
    SIGN_IN,
    REGISTER,
    RESET_PASSWORD,
    VERIFY_EMAIL,

    /** Typo in the email: delete the unverified account and register again. */
    CORRECT_EMAIL,

    /** Signed in with a password: request a new email address, confirmed by a link sent to it. */
    CHANGE_EMAIL,
    SIGNED_IN,
    CONFIRM_LINK,
}

internal enum class PersonalAccountMessage {
    INVALID_EMAIL,
    MISSING_PASSWORD,
    PASSWORD_TOO_SHORT,
    PASSWORD_MISMATCH,
    INVALID_CREDENTIALS,
    WRONG_PASSWORD,
    SESSION_INVALID,
    EMAIL_UNCHANGED,
    EMAIL_IN_USE,
    EMAIL_CHANGE_SENT,
    EMAIL_CORRECTION_READY,
    WEAK_PASSWORD,
    TOO_MANY_ATTEMPTS,
    NETWORK,
    SIGN_OUT_FAILED,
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
    /** Second entry of the new password on registration. */
    val confirmPassword: String = "",
    val isBusy: Boolean = false,
    val message: PersonalAccountMessage? = null,
    val isError: Boolean = false,
    /** Changes with every failure, so that the same one twice in a row is reported twice. */
    val failureId: Int = 0,
    val accountConflict: Boolean = false,
    // Provider waiting to be linked after the user signed in with the existing method.
    val pendingLink: SignInProvider? = null,
    /** New address typed while changing the email of a signed-in account. */
    val newEmail: String = "",
    /** The account signs in with a password, so its email address can be changed. */
    val canChangeEmail: Boolean = false,
    /** Provider sign-in the screen has to run. Consumed by the screen. */
    val providerRequest: ProviderRequest? = null,
    /** The account is ready (verified); the caller continues its journey. Consumed by the screen. */
    val isAccountVerified: Boolean = false,
    /** Seconds until the verification email may be requested again; 0 when it may be sent. */
    val resendCooldownSeconds: Int = 0,
) : BaseViewState {
    override fun toString(): String = "PersonalAccountViewState(mode=$mode, email=[redacted], password=[redacted], isBusy=$isBusy, isError=$isError)"
}

/** Email field: every form that asks for the address; hidden once an account is shown or being confirmed. */
internal val PersonalAccountViewState.showsEmailField: Boolean
    get() = mode == PersonalAccountMode.SIGN_IN || mode == PersonalAccountMode.REGISTER || mode == PersonalAccountMode.RESET_PASSWORD

/** Password field: sign-in and registration, plus the confirmation before deleting a mistyped account. */
internal val PersonalAccountViewState.showsPasswordField: Boolean
    get() = mode == PersonalAccountMode.SIGN_IN ||
        mode == PersonalAccountMode.REGISTER ||
        mode == PersonalAccountMode.CORRECT_EMAIL ||
        mode == PersonalAccountMode.CHANGE_EMAIL

/** Repeats the new password; only when creating an account, where a typo would lock the user out. */
internal val PersonalAccountViewState.showsConfirmPasswordField: Boolean
    get() = mode == PersonalAccountMode.REGISTER

/** New address field, only while changing the email. */
internal val PersonalAccountViewState.showsNewEmailField: Boolean
    get() = mode == PersonalAccountMode.CHANGE_EMAIL

/** Changing the address is offered to signed-in password accounts (Google/Apple own their addresses). */
internal val PersonalAccountViewState.canOfferEmailChange: Boolean
    get() = mode == PersonalAccountMode.SIGNED_IN && canChangeEmail

/** Google/Apple buttons on the sign-in and registration form, if the platform offers at least one of them. */
internal fun PersonalAccountViewState.showsProviderButtons(
    isGoogleAvailable: Boolean,
    isAppleAvailable: Boolean,
): Boolean = (mode == PersonalAccountMode.SIGN_IN || mode == PersonalAccountMode.REGISTER) && (isGoogleAvailable || isAppleAvailable)

/** Signed-in accounts, verified or not, can always delete themselves; not while another account is active. */
internal val PersonalAccountViewState.canOfferAccountDeletion: Boolean
    get() = (mode == PersonalAccountMode.SIGNED_IN || mode == PersonalAccountMode.VERIFY_EMAIL) && !accountConflict

/** Each mode is its own step for the user, so it is tracked as its own screen; restoring is not a screen. */
internal val PersonalAccountMode.analyticsScreen: AnalyticsScreen?
    get() = when (this) {
        PersonalAccountMode.RESTORE -> null
        PersonalAccountMode.SIGN_IN -> AnalyticsScreen.ACCOUNT_SIGN_IN
        PersonalAccountMode.REGISTER -> AnalyticsScreen.ACCOUNT_REGISTER
        PersonalAccountMode.RESET_PASSWORD -> AnalyticsScreen.ACCOUNT_RESET_PASSWORD
        PersonalAccountMode.VERIFY_EMAIL -> AnalyticsScreen.ACCOUNT_VERIFY_EMAIL
        PersonalAccountMode.CORRECT_EMAIL -> AnalyticsScreen.ACCOUNT_CORRECT_EMAIL
        PersonalAccountMode.SIGNED_IN -> AnalyticsScreen.ACCOUNT
        PersonalAccountMode.CONFIRM_LINK -> AnalyticsScreen.ACCOUNT_LINK_PROVIDER
        PersonalAccountMode.CHANGE_EMAIL -> AnalyticsScreen.ACCOUNT_CHANGE_EMAIL
    }

/**
 * Where system back leads inside the account screen; null leaves the screen. Sign-in and registration switch
 * back to the form the user came for ([entryMode]); confirmations return to the screen they were opened from.
 */
internal fun PersonalAccountMode.backTarget(entryMode: PersonalAccountMode): PersonalAccountMode? = when (this) {
    PersonalAccountMode.SIGN_IN, PersonalAccountMode.REGISTER -> entryMode.takeIf {
        it != this && (it == PersonalAccountMode.SIGN_IN || it == PersonalAccountMode.REGISTER)
    }
    PersonalAccountMode.RESET_PASSWORD -> PersonalAccountMode.SIGN_IN
    PersonalAccountMode.CORRECT_EMAIL -> PersonalAccountMode.VERIFY_EMAIL
    PersonalAccountMode.CHANGE_EMAIL -> PersonalAccountMode.SIGNED_IN
    PersonalAccountMode.RESTORE, PersonalAccountMode.VERIFY_EMAIL, PersonalAccountMode.SIGNED_IN, PersonalAccountMode.CONFIRM_LINK -> null
}

/**
 * Title of a sub-step (reset, verify, correct, change, link) for the top bar of the host screen; null on the main steps.
 * The screen then leaves the title out of its own header, so it is not shown twice.
 */
internal val PersonalAccountMode.stepTitle: StringResource?
    get() = when (this) {
        PersonalAccountMode.RESET_PASSWORD -> Res.string.account_reset_title
        PersonalAccountMode.VERIFY_EMAIL -> Res.string.account_verify_title
        PersonalAccountMode.CORRECT_EMAIL -> Res.string.account_correct_email_title
        PersonalAccountMode.CHANGE_EMAIL -> Res.string.account_change_email_title
        PersonalAccountMode.CONFIRM_LINK -> Res.string.account_link_title
        PersonalAccountMode.RESTORE, PersonalAccountMode.SIGN_IN, PersonalAccountMode.REGISTER, PersonalAccountMode.SIGNED_IN -> null
    }

/** Forms get a compact text header; status steps (verification, signed in, linking) keep the icon header. */
internal val PersonalAccountMode.isForm: Boolean
    get() = this == PersonalAccountMode.SIGN_IN ||
        this == PersonalAccountMode.REGISTER ||
        this == PersonalAccountMode.RESET_PASSWORD ||
        this == PersonalAccountMode.CORRECT_EMAIL ||
        this == PersonalAccountMode.CHANGE_EMAIL

/** Failures that have nothing to do with the input are shown in the app-wide error sheet. */
internal val PersonalAccountViewState.sheetError: ScreenError?
    get() {
        if (!isError) return null
        return when (message) {
            PersonalAccountMessage.NETWORK -> ScreenError(AppError.NO_INTERNET)
            PersonalAccountMessage.ERROR -> ScreenError(AppError.UNKNOWN)
            PersonalAccountMessage.SIGN_OUT_FAILED -> ScreenError(AppError.UNKNOWN, description = Res.string.account_error_sign_out)
            else -> null
        }
    }

internal enum class AccountField { EMAIL, NEW_EMAIL, PASSWORD, CONFIRM_PASSWORD }

/** Input errors are shown at the field they concern; everything else stays a message below the form. */
internal val PersonalAccountViewState.errorField: AccountField?
    get() {
        if (!isError) return null
        val field = when (message) {
            PersonalAccountMessage.INVALID_EMAIL -> if (mode == PersonalAccountMode.CHANGE_EMAIL) AccountField.NEW_EMAIL else AccountField.EMAIL
            PersonalAccountMessage.EMAIL_UNCHANGED, PersonalAccountMessage.EMAIL_IN_USE -> AccountField.NEW_EMAIL
            PersonalAccountMessage.MISSING_PASSWORD,
            PersonalAccountMessage.PASSWORD_TOO_SHORT,
            PersonalAccountMessage.WEAK_PASSWORD,
            PersonalAccountMessage.WRONG_PASSWORD,
            -> AccountField.PASSWORD
            PersonalAccountMessage.PASSWORD_MISMATCH -> AccountField.CONFIRM_PASSWORD
            else -> null
        }
        val isVisible = when (field) {
            AccountField.EMAIL -> showsEmailField
            AccountField.NEW_EMAIL -> showsNewEmailField
            AccountField.PASSWORD -> showsPasswordField
            AccountField.CONFIRM_PASSWORD -> showsConfirmPasswordField
            null -> false
        }
        return field.takeIf { isVisible }
    }
