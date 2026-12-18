package com.example.clubsrating.application

import androidx.lifecycle.viewModelScope
import com.example.clubsrating.analytics.AnalyticsSource
import com.example.clubsrating.analytics.trackTeamSelected
import com.example.clubsrating.auth.LoginSession
import com.example.clubsrating.auth.LoginSessionStore
import com.example.clubsrating.auth.PersonalSquadRefresher
import com.example.clubsrating.auth.PersonalTeamExit
import com.example.clubsrating.auth.PersonalTeamSwitcher
import com.example.clubsrating.base.BaseViewModel
import com.example.clubsrating.components.error.ActionFailure
import com.example.clubsrating.config.ActiveClub
import com.example.clubsrating.core.error.toAppError
import kotlinx.coroutines.launch

/**
 * The team the main app currently works in: a personal-account membership.
 * The session objects themselves live in LoginSessionStore and ActiveClub, which the features read.
 */
class TeamSessionViewModel(
    private val personalTeamExit: PersonalTeamExit,
    private val teamSwitcher: PersonalTeamSwitcher? = null,
    private val squadRefresher: PersonalSquadRefresher? = null,
) : BaseViewModel<TeamSessionViewState, TeamSessionEvent>(initialState = TeamSessionViewState()) {
    override fun onEvent(event: TeamSessionEvent) {
        when (event) {
            is TeamSessionEvent.Enter -> enter(event.session)
            TeamSessionEvent.LoadTeams -> loadTeams()
            is TeamSessionEvent.SwitchTeam -> switchTeam(event.teamId)
            TeamSessionEvent.DismissSwitchError -> updateSwitcher { copy(switchFailure = null) }
            is TeamSessionEvent.ActiveTeamChanged -> onActiveTeamChanged(event.teamId, event.isHost)
            TeamSessionEvent.RefreshSquad -> refreshSquad()
            TeamSessionEvent.Logout -> logout()
        }
    }

    private fun onActiveTeamChanged(
        teamId: String?,
        isHost: Boolean,
    ) {
        val session = LoginSessionStore.personalSession ?: return
        if (!state.isLoggedIn) return
        if (teamId == null) {
            logout()
            return
        }
        // Another id means a team switch is running; that path opens the new team itself.
        if (teamId != session.clubKey || isHost == session.isHost) return
        LoginSessionStore.currentSession = session.copy(isHost = isHost)
        updateState { copy(isHost = isHost) }
        refreshSquad()
    }

    private fun refreshSquad() {
        val source = squadRefresher ?: return
        if (!state.isLoggedIn || !state.isPersonal || state.isSquadRefreshing) return
        updateState { copy(isSquadRefreshing = true) }
        launchAction {
            try {
                source.refreshSquad()
            } finally {
                updateState { copy(isSquadRefreshing = false) }
            }
        }
    }

    private fun enter(session: LoginSession) {
        updateState {
            TeamSessionViewState(
                isLoggedIn = true,
                selectedPlayer = session.playerName,
                selectedClubKey = session.clubKey,
                isPersonal = session.isPersonal,
                isHost = session.isHost,
                // Keeps the known teams, so the picker does not blink away while the list reloads.
                switcher = TeamSwitcherState(teams = state.switcher.teams),
            )
        }
        loadTeams()
    }

    private fun loadTeams() {
        val source = teamSwitcher ?: return
        val switcher = state.switcher
        if (!state.isPersonal || switcher.isLoading || switcher.isSwitching) return
        updateSwitcher { copy(isLoading = true, hasError = false) }
        viewModelScope.launch {
            source.teams().fold(
                onSuccess = { teams -> updateSwitcher { copy(teams = teams, isLoading = false) } },
                onFailure = { updateSwitcher { copy(isLoading = false, hasError = true) } },
            )
        }
    }

    private var failureCount = 0

    private fun switchTeam(teamId: String) {
        val source = teamSwitcher ?: return
        if (state.switcher.isSwitching || teamId == state.selectedClubKey) return
        updateSwitcher { copy(isSwitching = true, hasError = false, switchFailure = null) }
        launchAction {
            source.switchTo(teamId).fold(
                // The session closes; the switcher keeps its state until the new team is entered.
                onSuccess = {
                    trackTeamSelected(AnalyticsSource.NAVIGATION)
                    updateState { TeamSessionViewState(switcher = switcher) }
                },
                onFailure = { error ->
                    updateSwitcher { copy(isSwitching = false, hasError = true, switchFailure = ActionFailure(error.toAppError(), ++failureCount)) }
                },
            )
        }
    }

    private fun logout() {
        launchAction {
            if (LoginSessionStore.personalSession != null) {
                personalTeamExit.exit()
            } else {
                LoginSessionStore.clear()
                ActiveClub.resetToDefault()
            }
            updateState { TeamSessionViewState() }
        }
    }

    private fun updateSwitcher(update: TeamSwitcherState.() -> TeamSwitcherState) {
        updateState { copy(switcher = switcher.update()) }
    }
}
