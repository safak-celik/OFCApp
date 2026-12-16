package com.example.clubsrating.feature.team.presentation.hub

import com.example.clubsrating.base.BaseEvent

internal sealed interface TeamHubEvent : BaseEvent {
    data object Refresh : TeamHubEvent
    data object DismissError : TeamHubEvent

    /** Switches the active team; the membership is re-read so role and player are current. */
    data class Select(val teamId: String) : TeamHubEvent
}
