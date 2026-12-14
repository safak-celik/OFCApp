package com.example.ofcapp.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class LoginSession(val playerName: String, val isHost: Boolean, val clubKey: String)

object LoginSessionStore {
    private var sessionState by mutableStateOf<LoginSession?>(null)

    internal var revision: Long = 0
        private set

    var currentSession: LoginSession?
        get() = sessionState
        set(value) {
            if (sessionState != value) revision++
            sessionState = value
        }

    val isLoggedIn: Boolean
        get() = currentSession != null

    val currentPlayerName: String
        get() = currentSession?.playerName.orEmpty()

    val currentClubKey: String
        get() = currentSession?.clubKey.orEmpty()

    val isCurrentUserHost: Boolean
        get() = currentSession?.isHost == true

    fun clear() {
        currentSession = null
    }
}
