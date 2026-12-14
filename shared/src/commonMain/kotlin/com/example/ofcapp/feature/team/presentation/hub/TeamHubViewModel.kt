package com.example.ofcapp.feature.team.presentation.hub

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ofcapp.feature.team.domain.membership.ActiveTeamRepository
import com.example.ofcapp.feature.team.domain.membership.TeamMembershipRepository
import com.example.ofcapp.feature.team.domain.membership.TeamMembershipSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class TeamHubState(
    val teams: List<TeamMembershipSummary> = emptyList(),
    val activeTeamId: String? = null,
    val isLoading: Boolean = true,
    val isSwitching: Boolean = false,
    val hasError: Boolean = false,
)

internal class TeamHubViewModel(private val memberships: TeamMembershipRepository, private val activeTeam: ActiveTeamRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(TeamHubState())
    val state = mutableState.asStateFlow()

    fun refresh() {
        mutableState.update { it.copy(isLoading = true, hasError = false) }
        viewModelScope.launch {
            val restored = activeTeam.restore().getOrNull()
            memberships.myTeams().fold(
                onSuccess = { teams ->
                    mutableState.update { TeamHubState(teams = teams, activeTeamId = restored?.teamId, isLoading = false) }
                },
                onFailure = { mutableState.update { it.copy(isLoading = false, hasError = true) } },
            )
        }
    }

    /** Switches the active team; the membership is re-read so role and player are current. */
    fun select(teamId: String) {
        if (state.value.isSwitching || state.value.activeTeamId == teamId) return
        mutableState.update { it.copy(isSwitching = true, hasError = false) }
        viewModelScope.launch {
            activeTeam.select(teamId).fold(
                onSuccess = { team -> mutableState.update { it.copy(activeTeamId = team.teamId, isSwitching = false) } },
                onFailure = { refreshAfterFailure() },
            )
        }
    }

    private fun refreshAfterFailure() {
        mutableState.update { it.copy(isSwitching = false, hasError = true) }
        refresh()
    }
}
