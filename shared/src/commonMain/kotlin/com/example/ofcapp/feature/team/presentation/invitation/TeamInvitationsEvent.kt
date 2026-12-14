package com.example.ofcapp.feature.team.presentation.invitation

import com.example.ofcapp.base.BaseEvent

internal sealed interface TeamInvitationsEvent : BaseEvent {
    data class Load(val teamId: String, val teamName: String) : TeamInvitationsEvent
    data class NewPlayerNameChanged(val value: String) : TeamInvitationsEvent
    data object AddPlayer : TeamInvitationsEvent
    data class CreateFor(val playerId: String, val playerName: String) : TeamInvitationsEvent
    data class Revoke(val invitationId: String) : TeamInvitationsEvent
    data object DismissCode : TeamInvitationsEvent
    data object LoadEaPlayers : TeamInvitationsEvent
    data class ToggleEaPlayer(val name: String) : TeamInvitationsEvent
    data object ConfirmEaImport : TeamInvitationsEvent
    data object CancelEaImport : TeamInvitationsEvent
}
