package com.example.ofcapp.feature.team.presentation.invitation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ofcapp.feature.team.domain.invitation.CreatedInvitation
import com.example.ofcapp.feature.team.domain.invitation.InvitationTarget
import com.example.ofcapp.feature.team.domain.invitation.TeamInvitationException
import com.example.ofcapp.feature.team.domain.invitation.TeamInvitationRepository
import com.example.ofcapp.feature.team.domain.invitation.TeamRoster
import com.example.ofcapp.feature.team.domain.registration.EaClub
import com.example.ofcapp.feature.team.domain.registration.EaClubDirectory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal enum class InvitationMessage { PLAYER_EXISTS, PLAYER_CLAIMED, NOT_HOST, EA_UNAVAILABLE, EA_NOTHING_NEW, ERROR }

/** EA roster names offered for import; all are preselected. */
internal data class EaImportState(val candidates: List<String>, val selected: Set<String>)

internal data class TeamInvitationsState(
    val teamId: String = "",
    val teamName: String = "",
    val roster: TeamRoster = TeamRoster(emptyList(), emptyList()),
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
    val newPlayerName: String = "",
    // Shown once; the server only keeps a hash of the code.
    val createdInvitation: CreatedInvitation? = null,
    val createdForPlayer: String = "",
    val message: InvitationMessage? = null,
    val eaImport: EaImportState? = null,
    val importedCount: Int? = null,
)

internal sealed interface TeamInvitationsAction {
    data class NewPlayerNameChanged(val value: String) : TeamInvitationsAction
    data object AddPlayer : TeamInvitationsAction
    data class CreateFor(val playerId: String, val playerName: String) : TeamInvitationsAction
    data class Revoke(val invitationId: String) : TeamInvitationsAction
    data object DismissCode : TeamInvitationsAction
    data object LoadEaPlayers : TeamInvitationsAction
    data class ToggleEaPlayer(val name: String) : TeamInvitationsAction
    data object ConfirmEaImport : TeamInvitationsAction
    data object CancelEaImport : TeamInvitationsAction
}

internal class TeamInvitationsViewModel(private val repository: TeamInvitationRepository, private val directory: EaClubDirectory) : ViewModel() {
    private val mutableState = MutableStateFlow(TeamInvitationsState())
    val state = mutableState.asStateFlow()

    fun load(
        teamId: String,
        teamName: String,
    ) {
        if (state.value.teamId != teamId) mutableState.value = TeamInvitationsState(teamId = teamId, teamName = teamName)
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
            TeamInvitationsAction.LoadEaPlayers -> loadEaPlayers()
            is TeamInvitationsAction.ToggleEaPlayer -> mutableState.update { current ->
                val pending = current.eaImport ?: return@update current
                val selected = if (action.name in pending.selected) pending.selected - action.name else pending.selected + action.name
                current.copy(eaImport = pending.copy(selected = selected))
            }
            TeamInvitationsAction.ConfirmEaImport -> importEaPlayers()
            TeamInvitationsAction.CancelEaImport -> mutableState.update { it.copy(eaImport = null) }
        }
    }

    private fun loadEaPlayers() {
        val club = EaClub.fromTeamId(state.value.teamId, state.value.teamName)
        if (club == null) {
            mutableState.update { it.copy(message = InvitationMessage.EA_UNAVAILABLE) }
            return
        }
        mutableState.update { it.copy(isBusy = true, message = null, importedCount = null, eaImport = null) }
        viewModelScope.launch {
            val names = directory.playerNames(club).getOrDefault(emptyList())
            mutableState.update { current ->
                val missing = current.roster.missingPlayers(names)
                when {
                    names.isEmpty() -> current.copy(isBusy = false, message = InvitationMessage.EA_UNAVAILABLE)
                    missing.isEmpty() -> current.copy(isBusy = false, message = InvitationMessage.EA_NOTHING_NEW)
                    else -> current.copy(isBusy = false, eaImport = EaImportState(missing, missing.toSet()))
                }
            }
        }
    }

    private fun importEaPlayers() {
        val pending = state.value.eaImport ?: return
        val names = pending.candidates.filter { it in pending.selected }
        if (names.isEmpty()) return
        mutableState.update { it.copy(isBusy = true, message = null) }
        viewModelScope.launch {
            repository.importPlayers(state.value.teamId, names).fold(
                onSuccess = { imported ->
                    mutableState.update { it.copy(isBusy = false, eaImport = null, importedCount = imported.created) }
                    reload()
                },
                onFailure = { error -> mutableState.update { it.copy(isBusy = false, message = error.toMessage()) } },
            )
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
