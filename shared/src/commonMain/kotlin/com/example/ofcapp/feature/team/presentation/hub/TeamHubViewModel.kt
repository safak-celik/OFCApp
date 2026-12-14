package com.example.ofcapp.feature.team.presentation.hub

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ofcapp.feature.team.domain.membership.TeamMembershipRepository
import com.example.ofcapp.feature.team.domain.membership.TeamMembershipSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class TeamHubState(val teams: List<TeamMembershipSummary> = emptyList(), val isLoading: Boolean = true, val hasError: Boolean = false)

internal class TeamHubViewModel(private val repository: TeamMembershipRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(TeamHubState())
    val state = mutableState.asStateFlow()

    fun refresh() {
        mutableState.update { it.copy(isLoading = true, hasError = false) }
        viewModelScope.launch {
            repository.myTeams().fold(
                onSuccess = { teams -> mutableState.update { TeamHubState(teams = teams, isLoading = false) } },
                onFailure = { mutableState.update { it.copy(isLoading = false, hasError = true) } },
            )
        }
    }
}
