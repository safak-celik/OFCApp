package com.example.ofcapp.presentation.login.register

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.config.ClubDefinition

data class RegisterTeamScreenViewState(
    val clubs: List<ClubDefinition>,
    val selectedClubKey: String,
    val teamSearchQuery: String,
    val players: List<String>,
    val selectedHostPlayers: Set<String>,
    val email: String,
    val isTeamsLoading: Boolean,
    val isPlayersLoading: Boolean,
    val isRegistering: Boolean,
    val isRegistrationComplete: Boolean,
    val searchError: String?,
    val registrationError: String?,
) : BaseViewState {
    val selectedClub: ClubDefinition?
        get() = clubs.firstOrNull { club -> club.key == selectedClubKey }

    val canContinue: Boolean
        get() = selectedClub != null && !isTeamsLoading

    val canSubmitRegistration: Boolean
        get() =
            selectedClub != null &&
                players.isNotEmpty() &&
                selectedHostPlayers.isNotEmpty() &&
                email.trim().contains("@") &&
                !isTeamsLoading &&
                !isPlayersLoading &&
                !isRegistering

    val filteredClubs: List<ClubDefinition>
        get() {
            val query = teamSearchQuery.trim()
            if (query.isBlank()) return clubs
            return clubs.filter { club -> club.displayName.contains(query, ignoreCase = true) }
        }

    companion object {
        fun empty(): RegisterTeamScreenViewState = RegisterTeamScreenViewState(
            clubs = emptyList(),
            selectedClubKey = "",
            teamSearchQuery = "",
            players = emptyList(),
            selectedHostPlayers = emptySet(),
            email = "",
            isTeamsLoading = false,
            isPlayersLoading = false,
            isRegistering = false,
            isRegistrationComplete = false,
            searchError = null,
            registrationError = null,
        )
    }
}
