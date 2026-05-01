package com.example.ofcapp.firebase

import com.example.ofcapp.base.BaseViewState

enum class PollAction {
    START_POLL,
    SUBMIT_RATINGS,
    OBSERVE_POLL,
    END_POLL,
    LOAD_SUMMARY,
    LOAD_PLAYER_RATINGS,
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

data class PollViewState(
    val isVotingActive: Boolean = false,
    val currentPollId: String? = null,
    val timeLeftSeconds: Int = 0,
    val hasUserVoted: Boolean = false,
    val isVoteStatusResolved: Boolean = false,
    val isCurrentUserHost: Boolean = false,
    val isHostStatusResolved: Boolean = false,
    val summaryEntries: List<PlayerSummary> = emptyList(),
    val playerRatingEntries: List<PlayerRatingEntry> = emptyList(),
    val actionState: PollActionState = PollActionState.Idle,
    val lastErrorMessage: String? = null
) : BaseViewState