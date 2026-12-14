package com.example.ofcapp.feature.team.presentation.registration

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.feature.team.domain.registration.EaClub
import com.example.ofcapp.feature.team.domain.registration.RegisteredTeam

internal enum class TeamRegistrationStep {
    SEARCH,
    PLAYER,
    CONFIRM,
    DONE,
    DISPUTE,
    DISPUTE_SENT,
}

internal enum class TeamRegistrationMessage {
    SEARCH_FAILED,
    NO_RESULTS,
    PLAYERS_UNAVAILABLE,
    TEAM_TAKEN,
    OWNER_TAKEN,
    UNAVAILABLE,
    CLUB_NOT_FOUND,
    NOT_VERIFIED,
    DISPUTE_LIMIT,
    INVALID,
    ERROR,
}

internal data class TeamRegistrationViewState(
    val step: TeamRegistrationStep = TeamRegistrationStep.SEARCH,
    val query: String = "",
    val results: List<EaClub> = emptyList(),
    val isSearching: Boolean = false,
    val selectedClub: EaClub? = null,
    val players: List<String> = emptyList(),
    val isLoadingPlayers: Boolean = false,
    val playerName: String = "",
    val disputeMessage: String = "",
    val registeredTeam: RegisteredTeam? = null,
    val isBusy: Boolean = false,
    val message: TeamRegistrationMessage? = null,
    /** Back was pressed on the first step: the caller leaves the registration. Consumed by the screen. */
    val isExitRequested: Boolean = false,
) : BaseViewState
