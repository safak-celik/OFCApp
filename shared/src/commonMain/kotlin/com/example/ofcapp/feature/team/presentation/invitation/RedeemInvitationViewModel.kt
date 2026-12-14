package com.example.ofcapp.feature.team.presentation.invitation

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.feature.team.domain.invitation.InvitationCode
import com.example.ofcapp.feature.team.domain.invitation.TeamInvitationException
import com.example.ofcapp.feature.team.domain.invitation.TeamInvitationRepository
import com.example.ofcapp.feature.team.domain.membership.VerifiedAccountCheck
import kotlinx.coroutines.launch

internal class RedeemInvitationViewModel(private val repository: TeamInvitationRepository, private val accountCheck: VerifiedAccountCheck) :
    BaseViewModel<RedeemInvitationViewState, RedeemInvitationEvent>(initialState = RedeemInvitationViewState()) {
    override fun onEvent(event: RedeemInvitationEvent) {
        when (event) {
            is RedeemInvitationEvent.CodeChanged -> changeCode(event.value)
            RedeemInvitationEvent.Submit -> submit()
            is RedeemInvitationEvent.Resume -> {
                updateState { RedeemInvitationViewState(code = InvitationCode.format(event.code)) }
                submit()
            }
            RedeemInvitationEvent.Reset -> updateState { RedeemInvitationViewState() }
            RedeemInvitationEvent.ConsumeAccountRequired -> updateState { copy(accountRequiredCode = null) }
        }
    }

    private fun changeCode(value: String) {
        if (state.isBusy) return
        updateState { copy(code = value.uppercase().take(InvitationCode.LENGTH + 2), message = null) }
    }

    private fun submit() {
        val current = state
        if (current.isBusy || current.joinedTeam != null) return
        val code = InvitationCode.normalize(current.code)
        if (code == null) {
            updateState { copy(message = RedeemMessage.INVALID_FORMAT) }
            return
        }
        updateState { copy(isBusy = true, message = null) }
        viewModelScope.launch {
            if (!accountCheck.hasVerifiedAccount()) {
                updateState { copy(isBusy = false, accountRequiredCode = code) }
                return@launch
            }
            repository.redeem(code).fold(
                onSuccess = { team -> updateState { copy(isBusy = false, joinedTeam = team) } },
                onFailure = { error ->
                    if (error is TeamInvitationException.AccountNotVerified) {
                        updateState { copy(isBusy = false, accountRequiredCode = code) }
                    } else {
                        updateState { copy(isBusy = false, message = error.toRedeemMessage()) }
                    }
                },
            )
        }
    }
}

private fun Throwable.toRedeemMessage(): RedeemMessage = when (this) {
    is TeamInvitationException.InvalidCode -> RedeemMessage.INVALID
    is TeamInvitationException.Expired -> RedeemMessage.EXPIRED
    is TeamInvitationException.AlreadyMember -> RedeemMessage.ALREADY_MEMBER
    is TeamInvitationException.TooManyAttempts -> RedeemMessage.TOO_MANY_ATTEMPTS
    else -> RedeemMessage.ERROR
}
