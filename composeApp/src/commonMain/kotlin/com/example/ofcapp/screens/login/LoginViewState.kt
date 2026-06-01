package com.example.ofcapp.screens.login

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
    val isSessionResolved: Boolean,
    val isLoggedIn: Boolean,
    val errorMessage: String?,
) : BaseViewState {
    val selectedClub: ClubDefinition?
        get() = clubs.firstOrNull { it.key == selectedClubKey }

    val isLockedOut: Boolean
        get() = lockoutSecondsRemaining > 0

    val canSubmit: Boolean
        get() = !isLoading && !isPlayersLoading && !isLockedOut && selectedPlayer.isNotBlank() && passwordInput.length == 6

    companion object {
        fun empty(): LoginViewState {
            return LoginViewState(
                clubs = ClubCatalog.all,
                selectedClubKey = "",
                players = emptyList(),
                selectedPlayer = "",
                passwordInput = "",
                failedAttempts = 0,
                lockoutRound = 0,
                lockoutSecondsRemaining = 0,
                isLoading = false,
                isPlayersLoading = false,
                isSessionResolved = false,
                isLoggedIn = false,
                errorMessage = null,
            )
        }
    }
}
