package com.example.clubsrating.feature.team.presentation.registration

import com.example.clubsrating.base.BaseViewState
import com.example.clubsrating.components.error.ActionFailure
import com.example.clubsrating.feature.team.domain.registration.EaClub
import com.example.clubsrating.feature.team.domain.registration.RegisteredTeam
import com.example.clubsrating.feature.team.domain.registration.RegistrationQuota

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
    /** Somebody registered the selected club already; the user can report a conflict instead of going on. */
    val isClubTaken: Boolean = false,
    /** How many more teams the account may register; null while unknown (the server enforces it either way). */
    val quota: RegistrationQuota? = null,
    val isBusy: Boolean = false,
    val message: TeamRegistrationMessage? = null,
    /** Belongs to [TeamRegistrationMessage.ERROR]. */
    val failure: ActionFailure? = null,
    /** Back was pressed on the first step: the caller leaves the registration. Consumed by the screen. */
    val isExitRequested: Boolean = false,
    /** The registered team was opened (or could not be); the caller continues with the team overview. Consumed by the screen. */
    val isFinishRequested: Boolean = false,
) : BaseViewState
