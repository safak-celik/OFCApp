package com.example.clubsrating.feature.team.presentation.details

import com.example.clubsrating.base.BaseEvent
import com.example.clubsrating.feature.team.domain.management.TeamMember

internal sealed interface TeamDetailsEvent : BaseEvent {
    data class Load(val teamId: String, val teamName: String) : TeamDetailsEvent
    data class Promote(val member: TeamMember) : TeamDetailsEvent
    data class Demote(val member: TeamMember) : TeamDetailsEvent
    data class RequestRemove(val member: TeamMember) : TeamDetailsEvent
    data object RequestLeave : TeamDetailsEvent
    data object RequestDelete : TeamDetailsEvent
    data class DeleteConfirmNameChanged(val value: String) : TeamDetailsEvent
    data object Confirm : TeamDetailsEvent
    data object Cancel : TeamDetailsEvent
    data object ConsumeTeamClosed : TeamDetailsEvent
    data object DismissError : TeamDetailsEvent
}
