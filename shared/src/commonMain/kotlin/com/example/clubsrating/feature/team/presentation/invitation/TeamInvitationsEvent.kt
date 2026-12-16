package com.example.clubsrating.feature.team.presentation.invitation

import com.example.clubsrating.base.BaseEvent

internal sealed interface TeamInvitationsEvent : BaseEvent {
    data class Load(val teamId: String, val teamName: String) : TeamInvitationsEvent
    data class CreateFor(val playerId: String, val playerName: String) : TeamInvitationsEvent
    data class Revoke(val invitationId: String) : TeamInvitationsEvent
    data object DismissCode : TeamInvitationsEvent
    data object LoadEaPlayers : TeamInvitationsEvent
    data class ToggleEaPlayer(val name: String) : TeamInvitationsEvent
    data object ConfirmEaImport : TeamInvitationsEvent
    data object CancelEaImport : TeamInvitationsEvent
    data object DismissError : TeamInvitationsEvent
}
