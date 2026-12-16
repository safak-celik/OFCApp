package com.example.clubsrating.feature.account.presentation.deletion

import androidx.lifecycle.viewModelScope
import com.example.clubsrating.analytics.AnalyticsAuthMethod
import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.AnalyticsParamKey
import com.example.clubsrating.analytics.AuthAnalyticsEvent
import com.example.clubsrating.analytics.trackAuthFlow
import com.example.clubsrating.base.BaseViewModel
import com.example.clubsrating.components.error.ActionFailure
import com.example.clubsrating.core.error.toAppError
import com.example.clubsrating.feature.account.domain.AccountDeletionRepository
import com.example.clubsrating.feature.account.domain.AppleTokenRevoker
import com.example.clubsrating.feature.account.domain.ProviderCredential
import com.example.clubsrating.feature.account.domain.ProviderFlowCancelledException
import com.example.clubsrating.feature.account.domain.ProviderResult
import com.example.clubsrating.feature.account.domain.RecentSignInRequiredException
import com.example.clubsrating.feature.account.domain.SignInProvider
import com.example.clubsrating.feature.account.domain.SoleHostTeamsChangedException
import com.example.clubsrating.feature.account.domain.WrongPasswordException
import com.example.clubsrating.feature.account.presentation.ProviderRequest
import com.example.clubsrating.feature.account.presentation.analyticsMethod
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

    // Method of the current re-authentication, for the result events.
    private var reauthMethod: AnalyticsAuthMethod? = null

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
            AccountDeletionEvent.DismissError -> updateState { copy(message = null, failure = null) }
            AccountDeletionEvent.RetryLoad -> if (!state.isBusy) load()
        }
    }

    private fun continueToReauthentication() {
        val preview = state.preview
        if (state.isBusy || preview == null) return
        // Only the number of teams deleted with the account, never their names.
        AnalyticsManager.logEvent(
            AuthAnalyticsEvent.ACCOUNT_DELETION_CONFIRMED,
            mapOf(AnalyticsParamKey.COUNT to preview.soleHostTeams.size.coerceIn(0, 100)),
        )
        updateState { copy(step = AccountDeletionStep.REAUTHENTICATE, message = null) }
    }

    private fun deleteWithPassword() {
        val password = state.password
        if (state.isBusy || password.isEmpty()) return
        reauthMethod = AnalyticsAuthMethod.PASSWORD
        updateState { copy(isBusy = true, message = null, password = "") }
        launchAction {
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
        reauthMethod = provider.analyticsMethod
        updateState { copy(isBusy = true, message = null, providerRequest = ProviderRequest(requestId, provider)) }
    }

    private fun onProviderResult(
        requestId: Long,
        result: ProviderResult,
    ) {
        if (pendingRequestId != requestId) return
        pendingRequestId = null
        when (result) {
            is ProviderResult.Success -> launchAction {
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

    /** [notice] stays visible after reloading, e.g. why the review is shown again. */
    private fun load(notice: AccountDeletionMessage? = null) {
        updateState { copy(isBusy = true, message = notice) }
        viewModelScope.launch {
            val preview = repository.preview()
            val methods = repository.reauthMethods()
            val loadError = preview.exceptionOrNull() ?: methods.exceptionOrNull()
            updateState {
                copy(
                    preview = preview.getOrNull(),
                    methods = methods.getOrDefault(emptyList()),
                    isBusy = false,
                    message = if (loadError != null) AccountDeletionMessage.ERROR else notice,
                    failure = loadError?.let(::failureOf),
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
                trackAuthFlow(AuthAnalyticsEvent.ACCOUNT_DELETED, method = reauthMethod)
                updateState { copy(step = AccountDeletionStep.DONE, isBusy = false, isDeleted = true) }
            },
            onFailure = { fail(it) },
        )
    }

    private var failureCount = 0

    private fun failureOf(error: Throwable) = ActionFailure(error.toAppError(), ++failureCount)

    private fun fail(error: Throwable) {
        if (error is ProviderFlowCancelledException) {
            updateState { copy(isBusy = false) }
            return
        }
        if (error is SoleHostTeamsChangedException) {
            trackAuthFlow(AuthAnalyticsEvent.ACCOUNT_DELETION_FAILED, method = reauthMethod, reason = AccountDeletionMessage.TEAMS_CHANGED)
            // Another team lost its other hosts in the meantime: show the review again.
            updateState { copy(step = AccountDeletionStep.REVIEW, confirmText = "") }
            load(notice = AccountDeletionMessage.TEAMS_CHANGED)
            return
        }
        val message = when (error) {
            is WrongPasswordException -> AccountDeletionMessage.WRONG_PASSWORD
            is RecentSignInRequiredException -> AccountDeletionMessage.SIGN_IN_AGAIN
            else -> AccountDeletionMessage.ERROR
        }
        trackAuthFlow(AuthAnalyticsEvent.ACCOUNT_DELETION_FAILED, method = reauthMethod, reason = message)
        updateState { copy(isBusy = false, message = message, failure = failureOf(error)) }
    }
}
