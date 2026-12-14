package com.example.ofcapp.feature.account.presentation.deletion

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.feature.account.domain.AccountDeletionRepository
import com.example.ofcapp.feature.account.domain.AppleTokenRevoker
import com.example.ofcapp.feature.account.domain.ProviderCredential
import com.example.ofcapp.feature.account.domain.ProviderFlowCancelledException
import com.example.ofcapp.feature.account.domain.ProviderResult
import com.example.ofcapp.feature.account.domain.RecentSignInRequiredException
import com.example.ofcapp.feature.account.domain.SignInProvider
import com.example.ofcapp.feature.account.domain.SoleHostTeamsChangedException
import com.example.ofcapp.feature.account.domain.WrongPasswordException
import com.example.ofcapp.feature.account.presentation.ProviderRequest
import kotlinx.coroutines.launch

/**
 * Review (what happens to which team) → explicit confirmation → fresh sign-in → server deletion.
 * Teams in which the account is the only host are deleted with it; the review lists them.
 */
internal class AccountDeletionViewModel(private val repository: AccountDeletionRepository) :
    BaseViewModel<AccountDeletionViewState, AccountDeletionEvent>(initialState = AccountDeletionViewState()) {
    private var nextRequestId = 0L
    private var pendingRequestId: Long? = null
    private var appleTokenRevoker: AppleTokenRevoker? = null

    init {
        load()
    }

    override fun onEvent(event: AccountDeletionEvent) {
        when (event) {
            is AccountDeletionEvent.AttachAppleTokenRevoker -> appleTokenRevoker = event.revoker
            is AccountDeletionEvent.ConfirmTextChanged -> updateState { copy(confirmText = event.value, message = null) }
            is AccountDeletionEvent.PasswordChanged -> updateState { copy(password = event.value, message = null) }
            AccountDeletionEvent.ContinueToReauthentication -> continueToReauthentication()
            AccountDeletionEvent.DeleteWithPassword -> deleteWithPassword()
            is AccountDeletionEvent.DeleteWithProvider -> requestProvider(event.provider)
            is AccountDeletionEvent.ProviderResultReceived -> onProviderResult(event.requestId, event.result)
            AccountDeletionEvent.ConsumeProviderRequest -> updateState { copy(providerRequest = null) }
            AccountDeletionEvent.ConsumeDeleted -> updateState { copy(isDeleted = false) }
        }
    }

    private fun continueToReauthentication() {
        if (state.isBusy || state.preview == null) return
        updateState { copy(step = AccountDeletionStep.REAUTHENTICATE, message = null) }
    }

    private fun deleteWithPassword() {
        val password = state.password
        if (state.isBusy || password.isEmpty()) return
        updateState { copy(isBusy = true, message = null, password = "") }
        viewModelScope.launch {
            repository.reauthenticateWithPassword(password).fold(
                onSuccess = { delete() },
                onFailure = { fail(it) },
            )
        }
    }

    private fun requestProvider(provider: SignInProvider) {
        if (state.isBusy) return
        val requestId = ++nextRequestId
        pendingRequestId = requestId
        updateState { copy(isBusy = true, message = null, providerRequest = ProviderRequest(requestId, provider)) }
    }

    private fun onProviderResult(
        requestId: Long,
        result: ProviderResult,
    ) {
        if (pendingRequestId != requestId) return
        pendingRequestId = null
        when (result) {
            is ProviderResult.Success -> viewModelScope.launch {
                repository.reauthenticate(result.credential).fold(
                    onSuccess = {
                        revokeAppleToken(result.credential)
                        delete()
                    },
                    onFailure = { fail(it) },
                )
            }
            ProviderResult.Cancelled -> updateState { copy(isBusy = false) }
            ProviderResult.Failure -> fail(IllegalStateException("Provider sign-in failed."))
        }
    }

    private fun load() {
        updateState { copy(isBusy = true, message = null) }
        viewModelScope.launch {
            val preview = repository.preview()
            val methods = repository.reauthMethods()
            updateState {
                copy(
                    preview = preview.getOrNull(),
                    methods = methods.getOrDefault(emptyList()),
                    isBusy = false,
                    message = if (preview.isFailure || methods.isFailure) AccountDeletionMessage.ERROR else null,
                )
            }
        }
    }

    // Best effort: Apple requires revoking the token; a failed revocation must not block the deletion.
    private suspend fun revokeAppleToken(credential: ProviderCredential) {
        val code = (credential as? ProviderCredential.Apple)?.authorizationCode ?: return
        runCatching { appleTokenRevoker?.revoke(code) }
    }

    private suspend fun delete() {
        val teamIds = state.preview?.soleHostTeams.orEmpty().map { it.teamId }
        repository.deleteAccount(teamIds).fold(
            onSuccess = {
                updateState { copy(step = AccountDeletionStep.DONE, isBusy = false, isDeleted = true) }
            },
            onFailure = { fail(it) },
        )
    }

    private fun fail(error: Throwable) {
        if (error is ProviderFlowCancelledException) {
            updateState { copy(isBusy = false) }
            return
        }
        if (error is SoleHostTeamsChangedException) {
            // Another team lost its other hosts in the meantime: show the review again.
            updateState {
                copy(step = AccountDeletionStep.REVIEW, confirmText = "", message = AccountDeletionMessage.TEAMS_CHANGED)
            }
            load()
            return
        }
        updateState {
            copy(
                isBusy = false,
                message = when (error) {
                    is WrongPasswordException -> AccountDeletionMessage.WRONG_PASSWORD
                    is RecentSignInRequiredException -> AccountDeletionMessage.SIGN_IN_AGAIN
                    else -> AccountDeletionMessage.ERROR
                },
            )
        }
    }
}
