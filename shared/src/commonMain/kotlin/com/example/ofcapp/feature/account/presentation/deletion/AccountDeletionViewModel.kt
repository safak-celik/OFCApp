package com.example.ofcapp.feature.account.presentation.deletion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ofcapp.feature.account.domain.AccountDeletionPreview
import com.example.ofcapp.feature.account.domain.AccountDeletionRepository
import com.example.ofcapp.feature.account.domain.AppleTokenRevoker
import com.example.ofcapp.feature.account.domain.ProviderCredential
import com.example.ofcapp.feature.account.domain.ProviderFlowCancelledException
import com.example.ofcapp.feature.account.domain.ProviderResult
import com.example.ofcapp.feature.account.domain.ReauthMethod
import com.example.ofcapp.feature.account.domain.RecentSignInRequiredException
import com.example.ofcapp.feature.account.domain.SignInProvider
import com.example.ofcapp.feature.account.domain.SoleHostTeamsChangedException
import com.example.ofcapp.feature.account.domain.WrongPasswordException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal enum class AccountDeletionStep { REVIEW, REAUTHENTICATE, DONE }

internal enum class AccountDeletionMessage { WRONG_PASSWORD, SIGN_IN_AGAIN, TEAMS_CHANGED, ERROR }

internal data class AccountDeletionState(
    val step: AccountDeletionStep = AccountDeletionStep.REVIEW,
    val preview: AccountDeletionPreview? = null,
    val methods: List<ReauthMethod> = emptyList(),
    val confirmText: String = "",
    val password: String = "",
    val isBusy: Boolean = true,
    val message: AccountDeletionMessage? = null,
) {
    override fun toString(): String = "AccountDeletionState(step=$step, isBusy=$isBusy, message=$message)"
}

internal sealed interface AccountDeletionEvent {
    data class RequestProvider(val requestId: Long, val provider: SignInProvider) : AccountDeletionEvent
    data object Deleted : AccountDeletionEvent
}

/**
 * Review (what happens to which team) → explicit confirmation → fresh sign-in → server deletion.
 * Teams in which the account is the only host are deleted with it; the review lists them.
 */
internal class AccountDeletionViewModel(private val repository: AccountDeletionRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(AccountDeletionState())
    val state = mutableState.asStateFlow()
    private val eventChannel = Channel<AccountDeletionEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()
    private var nextRequestId = 0L
    private var pendingRequestId: Long? = null
    private var appleTokenRevoker: AppleTokenRevoker? = null

    init {
        load()
    }

    fun attachAppleTokenRevoker(revoker: AppleTokenRevoker?) {
        appleTokenRevoker = revoker
    }

    fun onConfirmTextChanged(value: String) = mutableState.update { it.copy(confirmText = value, message = null) }

    fun onPasswordChanged(value: String) = mutableState.update { it.copy(password = value, message = null) }

    /** The screen checks the typed confirmation word, which is localized. */
    fun continueToReauthentication() {
        if (state.value.isBusy || state.value.preview == null) return
        mutableState.update { it.copy(step = AccountDeletionStep.REAUTHENTICATE, message = null) }
    }

    fun deleteWithPassword() {
        val password = state.value.password
        if (state.value.isBusy || password.isEmpty()) return
        mutableState.update { it.copy(isBusy = true, message = null, password = "") }
        viewModelScope.launch {
            repository.reauthenticateWithPassword(password).fold(
                onSuccess = { delete() },
                onFailure = { fail(it) },
            )
        }
    }

    fun requestProvider(provider: SignInProvider) {
        if (state.value.isBusy) return
        val requestId = ++nextRequestId
        pendingRequestId = requestId
        mutableState.update { it.copy(isBusy = true, message = null) }
        viewModelScope.launch { eventChannel.send(AccountDeletionEvent.RequestProvider(requestId, provider)) }
    }

    fun onProviderResult(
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
            ProviderResult.Cancelled -> mutableState.update { it.copy(isBusy = false) }
            ProviderResult.Failure -> fail(IllegalStateException("Provider sign-in failed."))
        }
    }

    private fun load() {
        mutableState.update { it.copy(isBusy = true, message = null) }
        viewModelScope.launch {
            val preview = repository.preview()
            val methods = repository.reauthMethods()
            mutableState.update {
                it.copy(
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
        val teamIds = state.value.preview?.soleHostTeams.orEmpty().map { it.teamId }
        repository.deleteAccount(teamIds).fold(
            onSuccess = {
                mutableState.update { it.copy(step = AccountDeletionStep.DONE, isBusy = false) }
                eventChannel.send(AccountDeletionEvent.Deleted)
            },
            onFailure = { fail(it) },
        )
    }

    private fun fail(error: Throwable) {
        if (error is ProviderFlowCancelledException) {
            mutableState.update { it.copy(isBusy = false) }
            return
        }
        if (error is SoleHostTeamsChangedException) {
            // Another team lost its other hosts in the meantime: show the review again.
            mutableState.update {
                it.copy(step = AccountDeletionStep.REVIEW, confirmText = "", message = AccountDeletionMessage.TEAMS_CHANGED)
            }
            load()
            return
        }
        mutableState.update {
            it.copy(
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
