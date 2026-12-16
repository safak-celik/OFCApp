package com.example.clubsrating.feature.team.presentation.details

import androidx.lifecycle.viewModelScope
import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.AnalyticsParamKey
import com.example.clubsrating.analytics.AnalyticsParamValue
import com.example.clubsrating.analytics.TeamAnalyticsEvent
import com.example.clubsrating.base.BaseViewModel
import com.example.clubsrating.components.error.ActionFailure
import com.example.clubsrating.core.error.toAppError
import com.example.clubsrating.feature.team.domain.management.TeamManagementException
import com.example.clubsrating.feature.team.domain.management.TeamManagementRepository
import com.example.clubsrating.feature.team.domain.membership.ActiveTeamRepository
import com.example.clubsrating.feature.team.domain.model.TeamRole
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
            TeamDetailsEvent.DismissError -> {
                updateState { copy(message = null, failure = null) }
                return
            }
            else -> Unit
        }
        if (state.isBusy) return
        when (event) {
            is TeamDetailsEvent.Load, TeamDetailsEvent.ConsumeTeamClosed, TeamDetailsEvent.DismissError -> Unit
            is TeamDetailsEvent.Promote -> perform(TeamAnalyticsEvent.MEMBER_ROLE_CHANGED, roleParams(AnalyticsParamValue.HOST)) {
                repository.setRole(state.teamId, event.member.accountId, TeamRole.HOST)
            }
            is TeamDetailsEvent.Demote -> perform(TeamAnalyticsEvent.MEMBER_ROLE_CHANGED, roleParams(AnalyticsParamValue.PLAYER)) {
                repository.setRole(state.teamId, event.member.accountId, TeamRole.MEMBER)
            }
            is TeamDetailsEvent.RequestRemove -> confirm(PendingConfirmation.RemoveMember(event.member))
            TeamDetailsEvent.RequestLeave -> confirm(PendingConfirmation.Leave)
            TeamDetailsEvent.RequestDelete -> confirm(PendingConfirmation.DeleteTeam)
            is TeamDetailsEvent.DeleteConfirmNameChanged -> updateState { copy(deleteConfirmName = event.value, message = null) }
            TeamDetailsEvent.Cancel -> updateState { copy(pending = null, deleteConfirmName = "") }
            TeamDetailsEvent.Confirm -> when (val pending = state.pending) {
                is PendingConfirmation.RemoveMember -> perform(TeamAnalyticsEvent.MEMBER_REMOVED) {
                    repository.removeMember(state.teamId, pending.member.accountId)
                }
                PendingConfirmation.Leave -> perform(TeamAnalyticsEvent.TEAM_LEFT, closesTeam = true) { repository.leave(state.teamId) }
                PendingConfirmation.DeleteTeam -> perform(TeamAnalyticsEvent.TEAM_DELETED, closesTeam = true) {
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
                onFailure = { updateState { copy(isLoading = false, message = TeamDetailsMessage.ERROR, failure = failureOf(it)) } },
            )
        }
    }

    private var failureCount = 0

    private fun failureOf(error: Throwable) = ActionFailure(error.toAppError(), ++failureCount)

    private fun roleParams(role: String): Map<String, Any> = mapOf(AnalyticsParamKey.ROLE to role)

    /** Runs a management operation; [analyticsEvent] is logged once it succeeded. */
    private fun perform(
        analyticsEvent: TeamAnalyticsEvent,
        analyticsParams: Map<String, Any>? = null,
        closesTeam: Boolean = false,
        operation: suspend () -> Result<Unit>,
    ) {
        updateState { copy(isBusy = true, message = null) }
        launchAction {
            operation().fold(
                onSuccess = {
                    AnalyticsManager.logEvent(analyticsEvent, analyticsParams)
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
                            // Nothing to confirm any more, and the error sheet must not open over the confirmation.
                            pending = pending.takeIf { error is TeamManagementException && error !is TeamManagementException.FounderProtected },
                            failure = failureOf(error),
                            message = when (error) {
                                is TeamManagementException.LastHost -> TeamDetailsMessage.LAST_HOST
                                is TeamManagementException.NotHost -> TeamDetailsMessage.NOT_HOST
                                is TeamManagementException.FounderProtected -> TeamDetailsMessage.FOUNDER_PROTECTED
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
