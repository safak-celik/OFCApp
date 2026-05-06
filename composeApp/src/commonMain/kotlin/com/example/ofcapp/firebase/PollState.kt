package com.example.ofcapp.firebase

import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.base.BaseViewState

enum class PollAction {
    START_POLL,
    SUBMIT_RATINGS,
    OBSERVE_POLL,
    END_POLL,
    RESET_RATINGS,
}

data class PlayerSummary(
    val playerName: String,
    val displayName: String = playerName,
    val ratingCount: Int,
    val averageRating: Double,
)

data class PlayerRatingEntry(
    val playerName: String,
    val rating: Int,
    val voterId: String,
    val pollId: String,
    val createdAtMs: Long,
)

sealed interface PollActionState {
    data object Idle : PollActionState

    data class Loading(val action: PollAction) : PollActionState

    data class Success(val action: PollAction) : PollActionState

    data class Failure(val action: PollAction, val message: String) : PollActionState
}

data class PollViewState(
    val currentPlayerName: String = LoginSessionStore.currentSession?.playerName.orEmpty(),
    val availableParticipants: List<String> = PlayerDirectory.players,
    val selectedParticipants: List<String> = PlayerDirectory.players,
    val isVotingActive: Boolean = false,
    val currentPollId: String? = null,
    val timeLeftSeconds: Int = 0,
    val hasUserVoted: Boolean = false,
    val isVoteStatusResolved: Boolean = false,
    val isCurrentUserHost: Boolean = false,
    val isHostStatusResolved: Boolean = false,
    val actionState: PollActionState = PollActionState.Idle,
    val lastErrorMessage: String? = null,
) : BaseViewState {
    val isCurrentUserSelectedParticipant: Boolean
        get() = currentPlayerName.isNotBlank() && currentPlayerName in selectedParticipants
}
