package com.example.ofcapp.presentation.login.register

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.config.ClubDefinition

data class RegisterTeamScreenViewState(
    val clubs: List<ClubDefinition>,
    val selectedClubKey: String,
    val teamSearchQuery: String,
    val isTeamsLoading: Boolean,
    val searchError: String?,
) : BaseViewState {
    val selectedClub: ClubDefinition?
        get() = clubs.firstOrNull { club -> club.key == selectedClubKey }

    val canContinue: Boolean
        get() = selectedClub != null && !isTeamsLoading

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
            isTeamsLoading = false,
            searchError = null,
        )
    }
}
