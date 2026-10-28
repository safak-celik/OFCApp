package com.example.ofcapp.firebase

import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.domain.model.VotingEndOption

enum class PollAction {
    START_POLL,
    SUBMIT_RATINGS,
    OBSERVE_POLL,
    END_POLL,
    RESET_RATINGS,
}

data class PlayerSummary(val playerName: String, val displayName: String = playerName, val ratingCount: Int, val averageRating: Double)

data class PlayerRatingEntry(val playerName: String, val rating: Int, val voterId: String, val pollId: String, val createdAtMs: Long)

sealed interface PollActionState {
    data object Idle : PollActionState

    data class Loading(val action: PollAction) : PollActionState

    data class Success(val action: PollAction) : PollActionState

    data class Failure(val action: PollAction, val message: String) : PollActionState
}

/**
 * Aggregierter Abstimmungsstatus für die aktuelle Runde.
 * Verwaltet alle abstimmungsbezogenen Flags zentral.
 */
data class VotingStatus(val isVotingActive: Boolean, val hasUserVoted: Boolean, val isVoteStatusResolved: Boolean, val timeLeftSeconds: Int) {
    companion object {
        fun idle(): VotingStatus = VotingStatus(
            isVotingActive = false,
            hasUserVoted = false,
            isVoteStatusResolved = true,
            timeLeftSeconds = 0,
        )
    }
}

data class PollViewState(
    val currentPlayerName: String = "",
    val availableParticipants: List<String> = PlayerDirectory.playersForClub(LoginSessionStore.currentClubKey),
    val selectedParticipants: List<String> = PlayerDirectory.playersForClub(LoginSessionStore.currentClubKey),
    val endOption: VotingEndOption = VotingEndOption.AFTER_FIVE_MINUTES,
    val currentPollId: String? = null,
    val pollEndTimeMs: Long = 0L,
    val votingStatus: VotingStatus = VotingStatus.idle(),
    val isCurrentUserHost: Boolean = false,
    val isHostStatusResolved: Boolean = false,
    val hostStatusError: String? = null,
    val actionState: PollActionState = PollActionState.Idle,
    val lastErrorMessage: String? = null,
    val creatorPlayerName: String? = null,
) : BaseViewState {
    val canEditParticipants: Boolean
        get() = isHostStatusResolved &&
            hostStatusError == null &&
            isCurrentUserHost &&
            !votingStatus.isVotingActive &&
            actionState != PollActionState.Loading(PollAction.START_POLL)

    val isCurrentUserSelectedParticipant: Boolean
        get() = currentPlayerName.isNotBlank() && currentPlayerName in selectedParticipants
}
