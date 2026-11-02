package com.example.ofcapp.presentation.login.register

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.config.ClubDefinition

data class RegisterTeamScreenViewState(
    val clubs: List<ClubDefinition>,
    val registeredClubKeys: Set<String>,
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

    val selectedClubAlreadyRegistered: Boolean
        get() = selectedClubKey in registeredClubKeys

    val canSubmitRegistration: Boolean
        get() =
            selectedClub != null &&
                !selectedClubAlreadyRegistered &&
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

    val canContactAboutMissingTeam: Boolean
        get() = teamSearchQuery.trim().length >= 3 && !isTeamsLoading && clubs.isEmpty() && searchError != null

    companion object {
        fun empty(): RegisterTeamScreenViewState = RegisterTeamScreenViewState(
            clubs = emptyList(),
            registeredClubKeys = emptySet(),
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
