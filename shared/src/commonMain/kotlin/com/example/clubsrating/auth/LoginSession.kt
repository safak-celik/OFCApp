package com.example.clubsrating.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Active team context. [isPersonal] sessions come from a personal-account membership (team_registry);
 * the others from the legacy player/PIN login with an anonymous Firebase user.
 */
data class LoginSession(val playerName: String, val isHost: Boolean, val clubKey: String, val isPersonal: Boolean = false)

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

    /** The active personal-account session, if any. */
    val personalSession: LoginSession?
        get() = currentSession?.takeIf { it.isPersonal }

    fun clear() {
        currentSession = null
    }
}
