package com.example.ofcapp.feature.account.presentation.deletion

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.feature.account.domain.AccountDeletionPreview
import com.example.ofcapp.feature.account.domain.ReauthMethod
import com.example.ofcapp.feature.account.presentation.ProviderRequest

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
    /** Provider sign-in the screen has to run for the re-authentication. Consumed by the screen. */
    val providerRequest: ProviderRequest? = null,
    /** The account is gone; the screen leaves the deletion flow. Consumed by the screen. */
    val isDeleted: Boolean = false,
) : BaseViewState {
    override fun toString(): String = "AccountDeletionViewState(step=$step, isBusy=$isBusy, message=$message)"
}
