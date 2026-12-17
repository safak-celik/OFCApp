package com.example.clubsrating.feature.poll.presentation

import com.example.clubsrating.auth.LoginSessionStore
import com.example.clubsrating.auth.PlayerDirectory
import com.example.clubsrating.base.BaseViewState
import com.example.clubsrating.components.error.ActionFailure
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.feature.poll.domain.model.VotingEndOption

enum class PollAction {
    START_POLL,
    SUBMIT_RATINGS,
    OBSERVE_POLL,
    END_POLL,
    RESET_RATINGS,
}

sealed interface PollActionState {
    data object Idle : PollActionState

    data class Loading(val action: PollAction) : PollActionState

    data class Success(val action: PollAction) : PollActionState

    data class Failure(val action: PollAction) : PollActionState
}

/** An action that failed and has not been shown to the user yet. */
data class FailedPollAction(val action: PollAction, val failure: ActionFailure)

/**
 * Aggregierter Abstimmungsstatus für die aktuelle Runde.
 * Verwaltet alle abstimmungsbezogenen Flags zentral.
 */
data class VotingStatus(val isVotingActive: Boolean, val hasUserVoted: Boolean, val isVoteStatusResolved: Boolean) {
    companion object {
        fun idle(): VotingStatus = VotingStatus(
            isVotingActive = false,
            hasUserVoted = false,
            isVoteStatusResolved = true,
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
    val hostStatusFailure: AppError? = null,
    val actionState: PollActionState = PollActionState.Idle,
    val failedAction: FailedPollAction? = null,
    val creatorPlayerName: String? = null,
    /** Players of the team with an account. Empty until known. */
    val registeredPlayers: List<String> = emptyList(),
) : BaseViewState {
    /** Only hosts see who is registered, and only once that is known. */
    val showsRegistrationStatus: Boolean
        get() = isCurrentUserHost && registeredPlayers.isNotEmpty()

    val canEditParticipants: Boolean
        get() = isHostStatusResolved &&
            hostStatusFailure == null &&
            isCurrentUserHost &&
            !votingStatus.isVotingActive &&
            actionState != PollActionState.Loading(PollAction.START_POLL)

    val isCurrentUserSelectedParticipant: Boolean
        get() = currentPlayerName.isNotBlank() && currentPlayerName in selectedParticipants
}
