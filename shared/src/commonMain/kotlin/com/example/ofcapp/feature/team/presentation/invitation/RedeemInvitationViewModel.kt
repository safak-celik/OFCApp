package com.example.ofcapp.feature.team.presentation.invitation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ofcapp.feature.team.domain.invitation.InvitationCode
import com.example.ofcapp.feature.team.domain.invitation.JoinedTeam
import com.example.ofcapp.feature.team.domain.invitation.TeamInvitationException
import com.example.ofcapp.feature.team.domain.invitation.TeamInvitationRepository
import com.example.ofcapp.feature.team.domain.membership.VerifiedAccountCheck
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal enum class RedeemMessage { INVALID_FORMAT, INVALID, EXPIRED, ALREADY_MEMBER, TOO_MANY_ATTEMPTS, ERROR }

internal data class RedeemInvitationState(
    val code: String = "",
    val isBusy: Boolean = false,
    val joinedTeam: JoinedTeam? = null,
    val message: RedeemMessage? = null,
)

internal sealed interface RedeemInvitationEvent {
    /** No verified account yet: sign in or register first, then come back with this code. */
    data class AccountRequired(val code: String) : RedeemInvitationEvent
}

internal class RedeemInvitationViewModel(private val repository: TeamInvitationRepository, private val accountCheck: VerifiedAccountCheck) :
    ViewModel() {
    private val mutableState = MutableStateFlow(RedeemInvitationState())
    val state = mutableState.asStateFlow()
    private val eventChannel = Channel<RedeemInvitationEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    fun onCodeChanged(value: String) {
        if (state.value.isBusy) return
        mutableState.update { it.copy(code = value.uppercase().take(InvitationCode.LENGTH + 2), message = null) }
    }

    /** Continues a redemption that was interrupted by sign-in or registration. */
    fun resume(code: String) {
        mutableState.value = RedeemInvitationState(code = InvitationCode.format(code))
        submit()
    }

    fun reset() {
        mutableState.value = RedeemInvitationState()
    }

    fun submit() {
        val current = state.value
        if (current.isBusy || current.joinedTeam != null) return
        val code = InvitationCode.normalize(current.code)
        if (code == null) {
            mutableState.update { it.copy(message = RedeemMessage.INVALID_FORMAT) }
            return
        }
        mutableState.update { it.copy(isBusy = true, message = null) }
        viewModelScope.launch {
            if (!accountCheck.hasVerifiedAccount()) {
                mutableState.update { it.copy(isBusy = false) }
                eventChannel.send(RedeemInvitationEvent.AccountRequired(code))
                return@launch
            }
            repository.redeem(code).fold(
                onSuccess = { team -> mutableState.update { it.copy(isBusy = false, joinedTeam = team) } },
                onFailure = { error ->
                    if (error is TeamInvitationException.AccountNotVerified) {
                        mutableState.update { it.copy(isBusy = false) }
                        eventChannel.send(RedeemInvitationEvent.AccountRequired(code))
                    } else {
                        mutableState.update { it.copy(isBusy = false, message = error.toRedeemMessage()) }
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
