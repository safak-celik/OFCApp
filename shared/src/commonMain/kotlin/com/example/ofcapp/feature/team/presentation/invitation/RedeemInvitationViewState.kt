package com.example.ofcapp.feature.team.presentation.invitation

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.feature.team.domain.invitation.JoinedTeam

internal enum class RedeemMessage { INVALID_FORMAT, INVALID, EXPIRED, ALREADY_MEMBER, TOO_MANY_ATTEMPTS, ERROR }

internal data class RedeemInvitationViewState(
    val code: String = "",
    val isBusy: Boolean = false,
    val joinedTeam: JoinedTeam? = null,
    val message: RedeemMessage? = null,
    /** No verified account yet: sign in or register first, then come back with this code. Consumed by the screen. */
    val accountRequiredCode: String? = null,
) : BaseViewState

/** The format is checked on submit so the user gets a message instead of a silently disabled button. */
internal val RedeemInvitationViewState.canSubmit: Boolean
    get() = !isBusy && code.isNotBlank()
