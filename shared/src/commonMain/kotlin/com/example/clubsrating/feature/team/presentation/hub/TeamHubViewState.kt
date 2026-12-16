package com.example.clubsrating.feature.team.presentation.hub

import com.example.clubsrating.base.BaseViewState
import com.example.clubsrating.components.error.ActionFailure
import com.example.clubsrating.feature.team.domain.membership.TeamMembershipSummary

internal data class TeamHubViewState(
    val teams: List<TeamMembershipSummary> = emptyList(),
    val activeTeamId: String? = null,
    val isLoading: Boolean = true,
    val isSwitching: Boolean = false,
    val hasError: Boolean = false,
    val failure: ActionFailure? = null,
) : BaseViewState
