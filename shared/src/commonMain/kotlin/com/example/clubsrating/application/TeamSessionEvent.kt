package com.example.clubsrating.application

import com.example.clubsrating.auth.LoginSession
import com.example.clubsrating.base.BaseEvent

sealed interface TeamSessionEvent : BaseEvent {
    /** A team was opened (personal membership or demo); the main app starts in its context. */
    data class Enter(val session: LoginSession) : TeamSessionEvent

    /** The team picker opened. */
    data object LoadTeams : TeamSessionEvent

    /** Opens another team directly; the app shows the loading state while the new team is activated. */
    data class SwitchTeam(val teamId: String) : TeamSessionEvent

    data object DismissSwitchError : TeamSessionEvent

    /** Opens the bundled demo team without an account; demo repositories never touch Firebase. */
    data object StartDemo : TeamSessionEvent

    /** Leaves the team (personal accounts stay signed in and return to their team overview). */
    data object Logout : TeamSessionEvent
}
