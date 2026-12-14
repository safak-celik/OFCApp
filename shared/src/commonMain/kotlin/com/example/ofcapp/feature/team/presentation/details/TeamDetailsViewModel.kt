package com.example.ofcapp.feature.team.presentation.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ofcapp.feature.team.domain.management.TeamManagementException
import com.example.ofcapp.feature.team.domain.management.TeamManagementRepository
import com.example.ofcapp.feature.team.domain.management.TeamMember
import com.example.ofcapp.feature.team.domain.membership.ActiveTeamRepository
import com.example.ofcapp.feature.team.domain.model.TeamRole
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal enum class TeamDetailsMessage { LAST_HOST, NOT_HOST, CONFIRMATION_MISMATCH, ERROR }

/** Destructive actions wait for an explicit confirmation in the UI. */
internal sealed interface PendingConfirmation {
    data class RemoveMember(val member: TeamMember) : PendingConfirmation
    data object Leave : PendingConfirmation
    data object DeleteTeam : PendingConfirmation
}

internal data class TeamDetailsState(
    val teamId: String = "",
    val teamName: String = "",
    val members: List<TeamMember> = emptyList(),
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
    val pending: PendingConfirmation? = null,
    val deleteConfirmName: String = "",
    val message: TeamDetailsMessage? = null,
) {
    val isHost: Boolean get() = members.any { it.isSelf && it.role == TeamRole.HOST }
}

internal sealed interface TeamDetailsAction {
    data class Promote(val member: TeamMember) : TeamDetailsAction
    data class Demote(val member: TeamMember) : TeamDetailsAction
    data class RequestRemove(val member: TeamMember) : TeamDetailsAction
    data object RequestLeave : TeamDetailsAction
    data object RequestDelete : TeamDetailsAction
    data class DeleteConfirmNameChanged(val value: String) : TeamDetailsAction
    data object Confirm : TeamDetailsAction
    data object Cancel : TeamDetailsAction
}

internal sealed interface TeamDetailsEvent {
    /** The account is no longer part of the team (left or deleted). */
    data object TeamClosed : TeamDetailsEvent
}

internal class TeamDetailsViewModel(private val repository: TeamManagementRepository, private val activeTeam: ActiveTeamRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(TeamDetailsState())
    val state = mutableState.asStateFlow()
    private val eventChannel = Channel<TeamDetailsEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    fun load(
        teamId: String,
        teamName: String,
    ) {
        if (state.value.teamId != teamId) mutableState.value = TeamDetailsState(teamId = teamId, teamName = teamName)
        reload()
    }

    fun onAction(action: TeamDetailsAction) {
        if (state.value.isBusy) return
        when (action) {
            is TeamDetailsAction.Promote -> perform { repository.setRole(state.value.teamId, action.member.accountId, TeamRole.HOST) }
            is TeamDetailsAction.Demote -> perform { repository.setRole(state.value.teamId, action.member.accountId, TeamRole.MEMBER) }
            is TeamDetailsAction.RequestRemove -> confirm(PendingConfirmation.RemoveMember(action.member))
            TeamDetailsAction.RequestLeave -> confirm(PendingConfirmation.Leave)
            TeamDetailsAction.RequestDelete -> confirm(PendingConfirmation.DeleteTeam)
            is TeamDetailsAction.DeleteConfirmNameChanged -> mutableState.update { it.copy(deleteConfirmName = action.value, message = null) }
            TeamDetailsAction.Cancel -> mutableState.update { it.copy(pending = null, deleteConfirmName = "") }
            TeamDetailsAction.Confirm -> when (val pending = state.value.pending) {
                is PendingConfirmation.RemoveMember -> perform { repository.removeMember(state.value.teamId, pending.member.accountId) }
                PendingConfirmation.Leave -> perform(closesTeam = true) { repository.leave(state.value.teamId) }
                PendingConfirmation.DeleteTeam -> perform(closesTeam = true) {
                    repository.deleteTeam(state.value.teamId, state.value.deleteConfirmName)
                }
                null -> Unit
            }
        }
    }

    private fun confirm(pending: PendingConfirmation) {
        mutableState.update { it.copy(pending = pending, deleteConfirmName = "", message = null) }
    }

    private fun reload() {
        viewModelScope.launch {
            repository.loadMembers(state.value.teamId).fold(
                onSuccess = { members -> mutableState.update { it.copy(members = members, isLoading = false) } },
                onFailure = { mutableState.update { it.copy(isLoading = false, message = TeamDetailsMessage.ERROR) } },
            )
        }
    }

    private fun perform(
        closesTeam: Boolean = false,
        operation: suspend () -> Result<Unit>,
    ) {
        mutableState.update { it.copy(isBusy = true, message = null) }
        viewModelScope.launch {
            operation().fold(
                onSuccess = {
                    mutableState.update { it.copy(isBusy = false, pending = null, deleteConfirmName = "") }
                    if (closesTeam) {
                        if (activeTeam.activeTeam.value?.teamId == state.value.teamId) activeTeam.clear()
                        eventChannel.send(TeamDetailsEvent.TeamClosed)
                    } else {
                        // Role changes of the own account must reach the active context as well.
                        if (activeTeam.activeTeam.value?.teamId == state.value.teamId) activeTeam.select(state.value.teamId)
                        reload()
                    }
                },
                onFailure = { error ->
                    mutableState.update {
                        it.copy(
                            isBusy = false,
                            message = when (error) {
                                is TeamManagementException.LastHost -> TeamDetailsMessage.LAST_HOST
                                is TeamManagementException.NotHost -> TeamDetailsMessage.NOT_HOST
                                is TeamManagementException.ConfirmationMismatch -> TeamDetailsMessage.CONFIRMATION_MISMATCH
                                else -> TeamDetailsMessage.ERROR
                            },
                        )
                    }
                },
            )
        }
    }
}
