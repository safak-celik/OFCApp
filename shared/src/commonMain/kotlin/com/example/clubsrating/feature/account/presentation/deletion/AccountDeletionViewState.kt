package com.example.clubsrating.feature.account.presentation.deletion

import com.example.clubsrating.base.BaseViewState
import com.example.clubsrating.components.error.ActionFailure
import com.example.clubsrating.feature.account.domain.AccountDeletionPreview
import com.example.clubsrating.feature.account.domain.ReauthMethod
import com.example.clubsrating.feature.account.presentation.ProviderRequest

internal enum class AccountDeletionStep { REVIEW, REAUTHENTICATE, DONE }

internal enum class AccountDeletionMessage { WRONG_PASSWORD, SIGN_IN_AGAIN, TEAMS_CHANGED, ERROR }

internal data class AccountDeletionViewState(
    val step: AccountDeletionStep = AccountDeletionStep.REVIEW,
    val preview: AccountDeletionPreview? = null,
    val methods: List<ReauthMethod> = emptyList(),
    val confirmText: String = "",
    val password: String = "",
    val isBusy: Boolean = true,
    val message: AccountDeletionMessage? = null,
    /** Belongs to [AccountDeletionMessage.ERROR]. */
    val failure: ActionFailure? = null,
    /** Provider sign-in the screen has to run for the re-authentication. Consumed by the screen. */
    val providerRequest: ProviderRequest? = null,
    /** The account is gone; the screen leaves the deletion flow. Consumed by the screen. */
    val isDeleted: Boolean = false,
) : BaseViewState {
    override fun toString(): String = "AccountDeletionViewState(step=$step, isBusy=$isBusy, message=$message)"
}

/** Continue only after the review loaded and the localized confirmation word was typed (case and spaces ignored). */
internal fun AccountDeletionViewState.canContinue(confirmWord: String): Boolean =
    !isBusy && preview != null && confirmText.trim().equals(confirmWord, ignoreCase = true)

internal val AccountDeletionViewState.offersPassword: Boolean
    get() = ReauthMethod.PASSWORD in methods

internal val AccountDeletionViewState.canDeleteWithPassword: Boolean
    get() = !isBusy && password.isNotEmpty()

/** A provider is offered when the account uses it and the platform can run its sign-in. */
internal fun AccountDeletionViewState.offersProvider(
    method: ReauthMethod,
    isPlatformAvailable: Boolean,
): Boolean = method != ReauthMethod.PASSWORD && method in methods && isPlatformAvailable
