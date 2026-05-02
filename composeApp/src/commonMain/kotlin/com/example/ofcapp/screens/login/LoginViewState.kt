package com.example.ofcapp.screens.login

import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.base.BaseViewState

data class LoginViewState(
    val players: List<String>,
    val selectedPlayer: String,
    val passwordInput: String,
    val isLoading: Boolean,
    val isSessionResolved: Boolean,
    val isLoggedIn: Boolean,
    val errorMessage: String?
) : BaseViewState {
    val canSubmit: Boolean
        get() = !isLoading && selectedPlayer.isNotBlank() && passwordInput.length == 6

    companion object {
        fun empty(): LoginViewState {
            val players = PlayerDirectory.players
            return LoginViewState(
                players = players,
                selectedPlayer = players.firstOrNull().orEmpty(),
                passwordInput = "",
                isLoading = false,
                isSessionResolved = false,
                isLoggedIn = false,
                errorMessage = null
            )
        }
    }
}

