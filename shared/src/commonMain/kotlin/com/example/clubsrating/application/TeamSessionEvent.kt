package com.example.clubsrating.application

import com.example.clubsrating.auth.LoginSession
import com.example.clubsrating.base.BaseEvent

sealed interface TeamSessionEvent : BaseEvent {
    /** A team was opened (personal membership); the main app starts in its context. */
    data class Enter(val session: LoginSession) : TeamSessionEvent

    /** The team picker opened. */
    data object LoadTeams : TeamSessionEvent

    /** Opens another team directly; the app shows the loading state while the new team is activated. */
    data class SwitchTeam(val teamId: String) : TeamSessionEvent

    data object DismissSwitchError : TeamSessionEvent

    /** The selected membership changed: left or deleted ([teamId] is null) or re-read with a possibly new role. */
    data class ActiveTeamChanged(val teamId: String?, val isHost: Boolean) : TeamSessionEvent

    /** Players or members may have changed in the team settings. */
    data object RefreshSquad : TeamSessionEvent

    /** Leaves the team (personal accounts stay signed in and return to their team overview). */
    data object Logout : TeamSessionEvent
}
