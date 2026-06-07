package com.example.ofcapp.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubCatalog
import com.example.ofcapp.config.ClubDefinition

data class LoginSession(val playerName: String, val isHost: Boolean, val clubKey: String)

object LoginSessionStore {
    private var sessionState by mutableStateOf<LoginSession?>(null)

    var currentSession: LoginSession?
        get() = sessionState
        set(value) {
            sessionState = value
        }

    val isLoggedIn: Boolean
        get() = currentSession != null

    val currentPlayerName: String
        get() = currentSession?.playerName.orEmpty()

    val currentClubKey: String
        get() = currentSession?.clubKey.orEmpty()

    val currentClub: ClubDefinition?
        get() = ClubCatalog.findByKey(currentClubKey) ?: currentSession?.let { ActiveClub.current }

    val currentClubDisplayName: String
        get() = currentClub?.displayName.orEmpty()

    val isCurrentUserHost: Boolean
        get() = currentSession?.isHost == true

    fun clear() {
        currentSession = null
    }
}
