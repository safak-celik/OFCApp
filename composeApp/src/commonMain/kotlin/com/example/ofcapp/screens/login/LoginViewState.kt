package com.example.ofcapp.screens.login

import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.base.BaseViewState

data class LoginViewState(
    val players: List<String>,
    val selectedPlayer: String,
    val passwordInput: String,
    val failedAttempts: Int,
    val lockoutRound: Int,
    val lockoutSecondsRemaining: Int,
    val isLoading: Boolean,
    val isSessionResolved: Boolean,
    val isLoggedIn: Boolean,
    val errorMessage: String?
) : BaseViewState {
    val isLockedOut: Boolean
        get() = lockoutSecondsRemaining > 0

    val canSubmit: Boolean
        get() = !isLoading && !isLockedOut && selectedPlayer.isNotBlank() && passwordInput.length == 6

    companion object {
        fun empty(): LoginViewState {
            val players = PlayerDirectory.players
            return LoginViewState(
                players = players,
                selectedPlayer = players.firstOrNull().orEmpty(),
                passwordInput = "",
                failedAttempts = 0,
                lockoutRound = 0,
                lockoutSecondsRemaining = 0,
                isLoading = false,
                isSessionResolved = false,
                isLoggedIn = false,
                errorMessage = null
            )
        }
    }
}

