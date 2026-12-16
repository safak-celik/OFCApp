package com.example.clubsrating.feature.team.presentation.invitation

import com.example.clubsrating.base.BaseEvent

internal sealed interface RedeemInvitationEvent : BaseEvent {
    class CodeChanged(val value: String) : RedeemInvitationEvent {
        override fun toString(): String = "CodeChanged([redacted])"
    }

    data object Submit : RedeemInvitationEvent

    /** Continues a redemption that was interrupted by sign-in or registration. */
    class Resume(val code: String) : RedeemInvitationEvent {
        override fun toString(): String = "Resume([redacted])"
    }

    data object Reset : RedeemInvitationEvent

    /** Opens the team that was just joined; the caller leaves the code screen afterwards. */
    data object OpenTeam : RedeemInvitationEvent
    data object DismissError : RedeemInvitationEvent

    data object ConsumeFinish : RedeemInvitationEvent

    data object ConsumeAccountRequired : RedeemInvitationEvent
}
