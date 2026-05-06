package com.example.ofcapp.screens.survey

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.user.User

enum class SurveyNavigationTarget {
    POLL_SCREEN,
    SUMMARY_SCREEN,
}

data class SurveyScreenViewState(
    val users: List<User>,
    val allowedParticipantNames: List<String>,
    val currentRatings: Map<String, Int>,
    val currentPollId: String?,
    val isVotingActive: Boolean,
    val timeLeftSeconds: Int,
    val hasUserVoted: Boolean,
    val isVoteStatusResolved: Boolean,
    val isCurrentUserEligibleForCurrentPoll: Boolean,
    val isCurrentUserHost: Boolean,
    val isHostStatusResolved: Boolean,
    val isSubmitLoading: Boolean,
    val isEndLoading: Boolean,
    val snackbarMessage: String?,
    val navigationTarget: SurveyNavigationTarget?,
) : BaseViewState {
    val canSubmit: Boolean
        get() =
            !isSubmitLoading &&
                !hasUserVoted &&
                isVoteStatusResolved &&
                isVotingActive &&
                timeLeftSeconds > 0 &&
                isCurrentUserEligibleForCurrentPoll

    val shouldShowThankYouState: Boolean
        get() = !isVotingActive || (isVotingActive && hasUserVoted)

    companion object {
        fun empty(users: List<User> = emptyList()): SurveyScreenViewState {
            return SurveyScreenViewState(
                users = users,
                allowedParticipantNames = emptyList(),
                currentRatings = emptyMap(),
                currentPollId = null,
                isVotingActive = false,
                timeLeftSeconds = 0,
                hasUserVoted = false,
                isVoteStatusResolved = false,
                isCurrentUserEligibleForCurrentPoll = true,
                isCurrentUserHost = false,
                isHostStatusResolved = false,
                isSubmitLoading = false,
                isEndLoading = false,
                snackbarMessage = null,
                navigationTarget = null,
            )
        }
    }
}
