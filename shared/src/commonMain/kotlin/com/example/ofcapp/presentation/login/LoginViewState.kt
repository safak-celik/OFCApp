package com.example.ofcapp.presentation.login

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.config.ClubCatalog
import com.example.ofcapp.config.ClubDefinition

data class LoginViewState(
    val clubs: List<ClubDefinition>,
    val selectedClubKey: String,
    val players: List<String>,
    val selectedPlayer: String,
    val passwordInput: String,
    val failedAttempts: Int,
    val lockoutRound: Int,
    val lockoutSecondsRemaining: Int,
    val isLoading: Boolean,
    val isPlayersLoading: Boolean,
    val playerNamesError: String?,
    val isSessionResolved: Boolean,
    val isLoggedIn: Boolean,
    val errorMessage: String?,
    val clubSearchQuery: String,
    val playerSearchQuery: String,
    val blockedClubKeys: Set<String>,
) : BaseViewState {
    val isLockedOut: Boolean
        get() = lockoutSecondsRemaining > 0

    val isSelectedClubBlocked: Boolean
        get() = selectedClubKey.trim().lowercase() in blockedClubKeys

    val canSubmit: Boolean
        get() =
            !isLoading &&
                (!isPlayersLoading || players.isNotEmpty()) &&
                !isLockedOut &&
                !isSelectedClubBlocked &&
                selectedPlayer in players &&
                passwordInput.length == 6

    val filteredClubs: List<ClubDefinition>
        get() {
            val query = clubSearchQuery.trim()
            if (query.isBlank()) return clubs
            return clubs.filter { club -> club.displayName.contains(query, ignoreCase = true) }
        }

    val filteredPlayers: List<String>
        get() {
            val sortedPlayers = players.sortedBy { it.trim().lowercase() }
            val query = playerSearchQuery.trim()
            if (query.isBlank() || query == selectedPlayer) return sortedPlayers
            return sortedPlayers.filter { player -> player.contains(query, ignoreCase = true) }
        }

    companion object {
        fun empty(): LoginViewState = LoginViewState(
            clubs = ClubCatalog.registeredClubs,
            selectedClubKey = "",
            players = emptyList(),
            selectedPlayer = "",
            passwordInput = "",
            failedAttempts = 0,
            lockoutRound = 0,
            lockoutSecondsRemaining = 0,
            isLoading = false,
            isPlayersLoading = false,
            playerNamesError = null,
            isSessionResolved = false,
            isLoggedIn = false,
            errorMessage = null,
            clubSearchQuery = "",
            playerSearchQuery = "",
            blockedClubKeys = emptySet(),
        )
    }
}
