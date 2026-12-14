package com.example.ofcapp.feature.team.presentation.invitation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ofcapp.feature.team.domain.invitation.CreatedInvitation
import com.example.ofcapp.feature.team.domain.invitation.InvitationTarget
import com.example.ofcapp.feature.team.domain.invitation.TeamInvitationException
import com.example.ofcapp.feature.team.domain.invitation.TeamInvitationRepository
import com.example.ofcapp.feature.team.domain.invitation.TeamRoster
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal enum class InvitationMessage { PLAYER_EXISTS, PLAYER_CLAIMED, NOT_HOST, ERROR }

internal data class TeamInvitationsState(
    val teamId: String = "",
    val roster: TeamRoster = TeamRoster(emptyList(), emptyList()),
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
    val newPlayerName: String = "",
    // Shown once; the server only keeps a hash of the code.
    val createdInvitation: CreatedInvitation? = null,
    val createdForPlayer: String = "",
    val message: InvitationMessage? = null,
)

internal sealed interface TeamInvitationsAction {
    data class NewPlayerNameChanged(val value: String) : TeamInvitationsAction
    data object AddPlayer : TeamInvitationsAction
    data class CreateFor(val playerId: String, val playerName: String) : TeamInvitationsAction
    data class Revoke(val invitationId: String) : TeamInvitationsAction
    data object DismissCode : TeamInvitationsAction
}

internal class TeamInvitationsViewModel(private val repository: TeamInvitationRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(TeamInvitationsState())
    val state = mutableState.asStateFlow()

    fun load(teamId: String) {
        if (state.value.teamId != teamId) mutableState.value = TeamInvitationsState(teamId = teamId)
        reload()
    }

    fun onAction(action: TeamInvitationsAction) {
        if (state.value.isBusy) return
        when (action) {
            is TeamInvitationsAction.NewPlayerNameChanged -> mutableState.update { it.copy(newPlayerName = action.value, message = null) }
            TeamInvitationsAction.AddPlayer -> {
                val name = state.value.newPlayerName.trim()
                if (name.isNotEmpty()) create(InvitationTarget.NewPlayer(name), name)
            }
            is TeamInvitationsAction.CreateFor -> create(InvitationTarget.ExistingPlayer(action.playerId), action.playerName)
            is TeamInvitationsAction.Revoke -> revoke(action.invitationId)
            TeamInvitationsAction.DismissCode -> mutableState.update { it.copy(createdInvitation = null, createdForPlayer = "") }
        }
    }

    private fun reload() {
        val teamId = state.value.teamId
        viewModelScope.launch {
            repository.loadRoster(teamId).fold(
                onSuccess = { roster -> mutableState.update { it.copy(roster = roster, isLoading = false) } },
                onFailure = { error -> mutableState.update { it.copy(isLoading = false, message = error.toMessage()) } },
            )
        }
    }

    private fun create(
        target: InvitationTarget,
        playerName: String,
    ) {
        mutableState.update { it.copy(isBusy = true, message = null, createdInvitation = null) }
        viewModelScope.launch {
            repository.create(state.value.teamId, target).fold(
                onSuccess = { created ->
                    mutableState.update {
                        it.copy(
                            isBusy = false,
                            createdInvitation = created,
                            createdForPlayer = playerName,
                            newPlayerName = if (target is InvitationTarget.NewPlayer) "" else it.newPlayerName,
                        )
                    }
                    reload()
                },
                onFailure = { error -> mutableState.update { it.copy(isBusy = false, message = error.toMessage()) } },
            )
        }
    }

    private fun revoke(invitationId: String) {
        mutableState.update { it.copy(isBusy = true, message = null) }
        viewModelScope.launch {
            repository.revoke(state.value.teamId, invitationId).fold(
                onSuccess = {
                    mutableState.update { it.copy(isBusy = false) }
                    reload()
                },
                onFailure = { error -> mutableState.update { it.copy(isBusy = false, message = error.toMessage()) } },
            )
        }
    }
}

private fun Throwable.toMessage(): InvitationMessage = when (this) {
    is TeamInvitationException.PlayerExists -> InvitationMessage.PLAYER_EXISTS
    is TeamInvitationException.PlayerAlreadyClaimed -> InvitationMessage.PLAYER_CLAIMED
    is TeamInvitationException.NotHost -> InvitationMessage.NOT_HOST
    else -> InvitationMessage.ERROR
}
