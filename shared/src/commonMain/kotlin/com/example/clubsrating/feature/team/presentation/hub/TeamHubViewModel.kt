package com.example.clubsrating.feature.team.presentation.hub

import androidx.lifecycle.viewModelScope
import com.example.clubsrating.analytics.AnalyticsSource
import com.example.clubsrating.analytics.trackTeamSelected
import com.example.clubsrating.base.BaseViewModel
import com.example.clubsrating.components.error.ActionFailure
import com.example.clubsrating.core.error.toAppError
import com.example.clubsrating.feature.team.domain.membership.ActiveTeamRepository
import com.example.clubsrating.feature.team.domain.membership.TeamMembershipRepository
import kotlinx.coroutines.launch

internal class TeamHubViewModel(private val memberships: TeamMembershipRepository, private val activeTeam: ActiveTeamRepository) :
    BaseViewModel<TeamHubViewState, TeamHubEvent>(initialState = TeamHubViewState()) {
    override fun onEvent(event: TeamHubEvent) {
        when (event) {
            TeamHubEvent.Refresh -> refresh(keepError = false)
            is TeamHubEvent.Select -> select(event.teamId)
            TeamHubEvent.DismissError -> updateState { copy(failure = null) }
        }
    }

    /** [keepError] keeps the error of a failed switch visible next to the reloaded teams. */
    private fun refresh(keepError: Boolean) {
        updateState { copy(isLoading = true, hasError = keepError, failure = failure.takeIf { keepError }) }
        viewModelScope.launch {
            val restored = activeTeam.restore().getOrNull()
            memberships.myTeams().fold(
                onSuccess = { teams ->
                    updateState {
                        TeamHubViewState(
                            teams = teams,
                            activeTeamId = restored?.teamId,
                            isLoading = false,
                            hasError = keepError,
                            failure = failure.takeIf { keepError },
                        )
                    }
                },
                onFailure = { error -> updateState { copy(isLoading = false, hasError = true, failure = failureOf(error)) } },
            )
        }
    }

    private var failureCount = 0

    private fun failureOf(error: Throwable) = ActionFailure(error.toAppError(), ++failureCount)

    private fun select(teamId: String) {
        if (state.isSwitching || state.activeTeamId == teamId) return
        updateState { copy(isSwitching = true, hasError = false) }
        launchAction {
            activeTeam.select(teamId).fold(
                onSuccess = { team ->
                    trackTeamSelected(AnalyticsSource.TEAM_HUB)
                    updateState { copy(activeTeamId = team.teamId, isSwitching = false) }
                },
                onFailure = { error ->
                    updateState { copy(isSwitching = false, failure = failureOf(error)) }
                    refresh(keepError = true)
                },
            )
        }
    }
}
