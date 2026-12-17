package com.example.clubsrating.presentation.survey

import com.example.clubsrating.base.BaseViewState
import com.example.clubsrating.components.error.ActionFailure
import com.example.clubsrating.domain.model.user.User

enum class SurveyNavigationTarget {
    SUMMARY_SCREEN,

    /** The time ran out before the ballot was sent. */
    TIME_UP,

    /** A host ended the poll before the ballot was sent. */
    ENDED_BY_HOST,
}

private const val ENDING_SOON_SECONDS = 30

data class SurveyScreenViewState(
    val users: List<User>,
    val allowedParticipantNames: List<String>,
    val currentRatings: Map<String, Int>,
    val currentPollId: String?,
    val isVotingActive: Boolean,
    val timeLeftSeconds: Int,
    val timeLimitSeconds: Int,
    val hasUserVoted: Boolean,
    val isVoteStatusResolved: Boolean,
    val isCurrentUserEligibleForCurrentPoll: Boolean,
    val isCurrentUserHost: Boolean,
    val isHostStatusResolved: Boolean,
    val isSubmitLoading: Boolean,
    val isEndLoading: Boolean,
    val navigationTarget: SurveyNavigationTarget?,
    val isEligibilityResolved: Boolean = false,
    val submitFailure: ActionFailure? = null,
    val endFailure: ActionFailure? = null,
) : BaseViewState {
    val isEndingSoon: Boolean
        get() = isVotingActive && timeLimitSeconds > 0 && timeLeftSeconds in 1..ENDING_SOON_SECONDS

    val hasSubmitFailed: Boolean
        get() = submitFailure != null

    val hasAtLeastOneRating: Boolean
        get() = currentRatings.values.any { it > 0 }

    val ratedCount: Int
        get() = users.count { (currentRatings[it.name] ?: 0) > 0 }

    val canSubmit: Boolean
        get() =
            !isSubmitLoading &&
                !hasUserVoted &&
                isVoteStatusResolved &&
                isVotingActive &&
                isEligibilityResolved &&
                isCurrentUserEligibleForCurrentPoll &&
                hasAtLeastOneRating

    companion object {
        fun empty(users: List<User> = emptyList()): SurveyScreenViewState = SurveyScreenViewState(
            users = users,
            allowedParticipantNames = emptyList(),
            currentRatings = emptyMap(),
            currentPollId = null,
            isVotingActive = false,
            timeLeftSeconds = 0,
            timeLimitSeconds = 0,
            hasUserVoted = false,
            isVoteStatusResolved = false,
            isCurrentUserEligibleForCurrentPoll = true,
            isCurrentUserHost = false,
            isHostStatusResolved = false,
            isSubmitLoading = false,
            isEndLoading = false,
            navigationTarget = null,
        )
    }
}
