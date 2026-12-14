package com.example.ofcapp.application

import com.example.ofcapp.auth.TeamChoice
import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.demo.DemoTeam

data class TeamSessionViewState(
    val isLoggedIn: Boolean = false,
    val selectedPlayer: String = "",
    val selectedClubKey: String = "",
    val isPersonal: Boolean = false,
    val switcher: TeamSwitcherState = TeamSwitcherState(),
) : BaseViewState {
    val isDemo: Boolean get() = DemoTeam.isClub(selectedClubKey)
}

/** Team picker in the home top bar; teams are loaded when the menu opens. */
data class TeamSwitcherState(
    val teams: List<TeamChoice> = emptyList(),
    val isLoading: Boolean = false,
    val isSwitching: Boolean = false,
    val hasError: Boolean = false,
)
