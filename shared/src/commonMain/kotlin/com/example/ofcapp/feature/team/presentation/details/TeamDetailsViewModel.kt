package com.example.ofcapp.feature.team.presentation.details

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.feature.team.domain.management.TeamManagementException
import com.example.ofcapp.feature.team.domain.management.TeamManagementRepository
import com.example.ofcapp.feature.team.domain.membership.ActiveTeamRepository
import com.example.ofcapp.feature.team.domain.model.TeamRole
import kotlinx.coroutines.launch

internal class TeamDetailsViewModel(private val repository: TeamManagementRepository, private val activeTeam: ActiveTeamRepository) :
    BaseViewModel<TeamDetailsViewState, TeamDetailsEvent>(initialState = TeamDetailsViewState()) {

    private fun load(
        teamId: String,
        teamName: String,
    ) {
        if (state.teamId != teamId) updateState { TeamDetailsViewState(teamId = teamId, teamName = teamName) }
        reload()
    }

    override fun onEvent(event: TeamDetailsEvent) {
        when (event) {
            is TeamDetailsEvent.Load -> {
                load(event.teamId, event.teamName)
                return
            }
            TeamDetailsEvent.ConsumeTeamClosed -> {
                updateState { copy(isTeamClosed = false) }
                return
            }
            else -> Unit
        }
        if (state.isBusy) return
        when (event) {
            is TeamDetailsEvent.Load, TeamDetailsEvent.ConsumeTeamClosed -> Unit
            is TeamDetailsEvent.Promote -> perform { repository.setRole(state.teamId, event.member.accountId, TeamRole.HOST) }
            is TeamDetailsEvent.Demote -> perform { repository.setRole(state.teamId, event.member.accountId, TeamRole.MEMBER) }
            is TeamDetailsEvent.RequestRemove -> confirm(PendingConfirmation.RemoveMember(event.member))
            TeamDetailsEvent.RequestLeave -> confirm(PendingConfirmation.Leave)
            TeamDetailsEvent.RequestDelete -> confirm(PendingConfirmation.DeleteTeam)
            is TeamDetailsEvent.DeleteConfirmNameChanged -> updateState { copy(deleteConfirmName = event.value, message = null) }
            TeamDetailsEvent.Cancel -> updateState { copy(pending = null, deleteConfirmName = "") }
            TeamDetailsEvent.Confirm -> when (val pending = state.pending) {
                is PendingConfirmation.RemoveMember -> perform { repository.removeMember(state.teamId, pending.member.accountId) }
                PendingConfirmation.Leave -> perform(closesTeam = true) { repository.leave(state.teamId) }
                PendingConfirmation.DeleteTeam -> perform(closesTeam = true) {
                    repository.deleteTeam(state.teamId, state.deleteConfirmName)
                }
                null -> Unit
            }
        }
    }

    private fun confirm(pending: PendingConfirmation) {
        updateState { copy(pending = pending, deleteConfirmName = "", message = null) }
    }

    private fun reload() {
        viewModelScope.launch {
            repository.loadMembers(state.teamId).fold(
                onSuccess = { members -> updateState { copy(members = members, isLoading = false) } },
                onFailure = { updateState { copy(isLoading = false, message = TeamDetailsMessage.ERROR) } },
            )
        }
    }

    private fun perform(
        closesTeam: Boolean = false,
        operation: suspend () -> Result<Unit>,
    ) {
        updateState { copy(isBusy = true, message = null) }
        viewModelScope.launch {
            operation().fold(
                onSuccess = {
                    updateState { copy(isBusy = false, pending = null, deleteConfirmName = "") }
                    if (closesTeam) {
                        if (activeTeam.activeTeam.value?.teamId == state.teamId) activeTeam.clear()
                        updateState { copy(isTeamClosed = true) }
                    } else {
                        // Role changes of the own account must reach the active context as well.
                        if (activeTeam.activeTeam.value?.teamId == state.teamId) activeTeam.select(state.teamId)
                        reload()
                    }
                },
                onFailure = { error ->
                    updateState {
                        copy(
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
