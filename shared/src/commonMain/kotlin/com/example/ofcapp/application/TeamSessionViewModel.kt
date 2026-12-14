package com.example.ofcapp.application

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ofcapp.auth.LoginSession
import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.auth.PersonalTeamExit
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.demo.DemoTeam
import kotlinx.coroutines.launch

data class TeamSessionState(val isLoggedIn: Boolean = false, val selectedPlayer: String = "", val selectedClubKey: String = "") {
    val isDemo: Boolean get() = DemoTeam.isClub(selectedClubKey)
}

/**
 * The team the main app currently works in: a personal-account membership or the local demo team.
 * The session objects themselves live in LoginSessionStore and ActiveClub, which the features read.
 */
class TeamSessionViewModel(private val personalTeamExit: PersonalTeamExit) : ViewModel() {
    var state by mutableStateOf(TeamSessionState())
        private set

    fun enter(session: LoginSession) {
        state = TeamSessionState(isLoggedIn = true, selectedPlayer = session.playerName, selectedClubKey = session.clubKey)
    }

    /** Opens the bundled demo team without an account; demo repositories never touch Firebase. */
    fun startDemo() {
        if (!DemoTeam.enabled) return
        ActiveClub.setCurrent(DemoTeam.club)
        val session = LoginSession(playerName = DemoTeam.HOST, isHost = true, clubKey = DemoTeam.club.key)
        LoginSessionStore.currentSession = session
        PlayerDirectory.notifyClubContextChanged()
        enter(session)
    }

    /** Leaves the team (personal accounts stay signed in and return to their team overview). */
    fun logout() {
        viewModelScope.launch {
            if (LoginSessionStore.personalSession != null) {
                personalTeamExit.exit()
            } else {
                LoginSessionStore.clear()
                ActiveClub.resetToDefault()
            }
            state = TeamSessionState()
        }
    }
}
