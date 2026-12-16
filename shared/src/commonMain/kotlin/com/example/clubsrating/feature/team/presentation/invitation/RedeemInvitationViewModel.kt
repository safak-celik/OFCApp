package com.example.clubsrating.feature.team.presentation.invitation

import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.AnalyticsSource
import com.example.clubsrating.analytics.TeamAnalyticsEvent
import com.example.clubsrating.analytics.trackAuthFlow
import com.example.clubsrating.analytics.trackTeamSelected
import com.example.clubsrating.base.BaseViewModel
import com.example.clubsrating.components.error.ActionFailure
import com.example.clubsrating.core.error.toAppError
import com.example.clubsrating.feature.team.domain.invitation.InvitationCode
import com.example.clubsrating.feature.team.domain.invitation.TeamInvitationException
import com.example.clubsrating.feature.team.domain.invitation.TeamInvitationRepository
import com.example.clubsrating.feature.team.domain.membership.ActiveTeamRepository
import com.example.clubsrating.feature.team.domain.membership.VerifiedAccountCheck

internal class RedeemInvitationViewModel(
    private val repository: TeamInvitationRepository,
    private val accountCheck: VerifiedAccountCheck,
    private val activeTeam: ActiveTeamRepository,
) : BaseViewModel<RedeemInvitationViewState, RedeemInvitationEvent>(initialState = RedeemInvitationViewState()) {
    override fun onEvent(event: RedeemInvitationEvent) {
        when (event) {
            is RedeemInvitationEvent.CodeChanged -> changeCode(event.value)
            RedeemInvitationEvent.Submit -> submit()
            is RedeemInvitationEvent.Resume -> {
                updateState { RedeemInvitationViewState(code = InvitationCode.format(event.code)) }
                submit()
            }
            RedeemInvitationEvent.Reset -> updateState { RedeemInvitationViewState() }
            RedeemInvitationEvent.ConsumeAccountRequired -> updateState { copy(accountRequiredCode = null, accountRequiredTeamName = null) }
            RedeemInvitationEvent.OpenTeam -> openTeam()
            RedeemInvitationEvent.DismissError -> updateState { copy(message = null, failure = null) }
            RedeemInvitationEvent.ConsumeFinish -> updateState { copy(isFinishRequested = false) }
        }
    }

    /** Opens the joined team right away; if that fails the user continues in the team overview and taps it there. */
    private fun openTeam() {
        val team = state.joinedTeam ?: return
        if (state.isBusy) return
        updateState { copy(isBusy = true) }
        launchAction {
            activeTeam.select(team.teamId).onSuccess { trackTeamSelected(AnalyticsSource.TEAM_HUB) }
            updateState { copy(isBusy = false, isFinishRequested = true) }
        }
    }

    private var failureCount = 0

    private fun failureOf(error: Throwable) = ActionFailure(error.toAppError(), ++failureCount)

    private fun changeCode(value: String) {
        if (state.isBusy) return
        updateState { copy(code = value.uppercase().take(InvitationCode.LENGTH + 2), message = null) }
    }

    private fun submit() {
        val current = state
        if (current.isBusy || current.joinedTeam != null) return
        AnalyticsManager.logEvent(TeamAnalyticsEvent.INVITATION_REDEEM_CLICKED)
        val code = InvitationCode.normalize(current.code)
        if (code == null) {
            trackAuthFlow(TeamAnalyticsEvent.INVITATION_REDEEM_FAILED, reason = RedeemMessage.INVALID_FORMAT)
            updateState { copy(message = RedeemMessage.INVALID_FORMAT) }
            return
        }
        updateState { copy(isBusy = true, message = null) }
        launchAction {
            if (!accountCheck.hasVerifiedAccount()) {
                // No account yet: check the code now, so a wrong or expired code is found before anyone signs up for it.
                repository.previewTeamName(code).fold(
                    onSuccess = { teamName ->
                        AnalyticsManager.logEvent(TeamAnalyticsEvent.INVITATION_ACCOUNT_REQUIRED)
                        updateState { copy(isBusy = false, accountRequiredCode = code, accountRequiredTeamName = teamName) }
                    },
                    onFailure = { error ->
                        val message = error.toRedeemMessage()
                        trackAuthFlow(TeamAnalyticsEvent.INVITATION_REDEEM_FAILED, reason = message)
                        updateState { copy(isBusy = false, message = message, failure = failureOf(error)) }
                    },
                )
                return@launchAction
            }
            repository.redeem(code).fold(
                onSuccess = { team ->
                    AnalyticsManager.logEvent(TeamAnalyticsEvent.INVITATION_REDEEMED)
                    updateState { copy(isBusy = false, joinedTeam = team) }
                },
                onFailure = { error ->
                    if (error is TeamInvitationException.AccountNotVerified) {
                        AnalyticsManager.logEvent(TeamAnalyticsEvent.INVITATION_ACCOUNT_REQUIRED)
                        updateState { copy(isBusy = false, accountRequiredCode = code) }
                    } else {
                        val message = error.toRedeemMessage()
                        trackAuthFlow(TeamAnalyticsEvent.INVITATION_REDEEM_FAILED, reason = message)
                        updateState { copy(isBusy = false, message = message, failure = failureOf(error)) }
                    }
                },
            )
        }
    }
}

private fun Throwable.toRedeemMessage(): RedeemMessage = when (this) {
    is TeamInvitationException.InvalidCode -> RedeemMessage.INVALID
    is TeamInvitationException.Expired -> RedeemMessage.EXPIRED
    is TeamInvitationException.AlreadyMember -> RedeemMessage.ALREADY_MEMBER
    is TeamInvitationException.TooManyAttempts -> RedeemMessage.TOO_MANY_ATTEMPTS
    else -> RedeemMessage.ERROR
}
