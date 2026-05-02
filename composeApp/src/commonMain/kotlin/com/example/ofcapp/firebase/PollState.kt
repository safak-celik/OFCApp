package com.example.ofcapp.firebase

import com.example.ofcapp.base.BaseViewState

enum class PollAction {
    START_POLL,
    SUBMIT_RATINGS,
    OBSERVE_POLL,
    END_POLL,
    RESET_RATINGS
}

data class PlayerSummary(
    val playerName: String,
    val ratingCount: Int,
    val averageRating: Double
)

data class PlayerRatingEntry(
    val playerName: String,
    val rating: Int,
    val voterId: String,
    val pollId: String,
    val createdAtMs: Long
)

sealed interface PollActionState {
    data object Idle : PollActionState
    data class Loading(val action: PollAction) : PollActionState
    data class Success(val action: PollAction) : PollActionState
    data class Failure(val action: PollAction, val message: String) : PollActionState
}

enum class PollUiStage {
    HOST_PERMISSION_LOADING,
    HOST_IDLE_CONTROL,
    USER_IDLE_WAITING,
    VOTE_SUBMITTED_WAITING,
    HOST_ACTIVE_CONTROL,
    USER_VOTE_STATUS_LOADING
}

data class PollViewState(
    val isVotingActive: Boolean = false,
    val currentPollId: String? = null,
    val timeLeftSeconds: Int = 0,
    val hasUserVoted: Boolean = false,
    val isVoteStatusResolved: Boolean = false,
    val isCurrentUserHost: Boolean = false,
    val isHostStatusResolved: Boolean = false,
    val actionState: PollActionState = PollActionState.Idle,
    val lastErrorMessage: String? = null
) : BaseViewState {
    val uiStage: PollUiStage
        get() = when {
            !isHostStatusResolved -> PollUiStage.HOST_PERMISSION_LOADING
            !isVotingActive && isCurrentUserHost -> PollUiStage.HOST_IDLE_CONTROL
            !isVotingActive -> PollUiStage.USER_IDLE_WAITING
            hasUserVoted -> PollUiStage.VOTE_SUBMITTED_WAITING
            isCurrentUserHost -> PollUiStage.HOST_ACTIVE_CONTROL
            else -> PollUiStage.USER_VOTE_STATUS_LOADING
        }
}
