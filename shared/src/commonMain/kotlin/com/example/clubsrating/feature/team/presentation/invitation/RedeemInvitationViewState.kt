package com.example.clubsrating.feature.team.presentation.invitation

import com.example.clubsrating.base.BaseViewState
import com.example.clubsrating.components.error.ActionFailure
import com.example.clubsrating.feature.team.domain.invitation.JoinedTeam

internal enum class RedeemMessage { INVALID_FORMAT, INVALID, EXPIRED, ALREADY_MEMBER, TOO_MANY_ATTEMPTS, ERROR }

internal data class RedeemInvitationViewState(
    val code: String = "",
    val isBusy: Boolean = false,
    val joinedTeam: JoinedTeam? = null,
    val message: RedeemMessage? = null,
    /** Belongs to [RedeemMessage.ERROR]. */
    val failure: ActionFailure? = null,
    /** No verified account yet: sign in or register first, then come back with this code. Consumed by the screen. */
    val accountRequiredCode: String? = null,
    /** Team the code belongs to, looked up before the account step so the user knows what they are joining. */
    val accountRequiredTeamName: String? = null,
    /** The joined team was opened (or could not be); the caller continues with the team overview. Consumed by the screen. */
    val isFinishRequested: Boolean = false,
) : BaseViewState

/** The format is checked on submit so the user gets a message instead of a silently disabled button. */
internal val RedeemInvitationViewState.canSubmit: Boolean
    get() = !isBusy && code.isNotBlank()
