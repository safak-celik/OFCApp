package com.example.clubsrating.feature.poll.presentation.playeroftheday

import com.example.clubsrating.auth.LoginSessionStore
import com.example.clubsrating.auth.PlayerDirectory
import com.example.clubsrating.base.BaseViewState
import com.example.clubsrating.components.error.ActionFailure
import com.example.clubsrating.feature.poll.domain.model.VotingEndOption

enum class PotdAction {
    START_POTD,
    SUBMIT_VOTE,
    OBSERVE_POTD,
    END_POTD,
}

sealed interface PotdActionState {
    data object Idle : PotdActionState

    data class Loading(val action: PotdAction) : PotdActionState

    data class Success(val action: PotdAction) : PotdActionState

    data class Failure(val action: PotdAction) : PotdActionState
}

/** An action that failed and has not been shown to the user yet. */
data class FailedPotdAction(val action: PotdAction, val failure: ActionFailure)

data class PotdViewState(
    val currentPlayerName: String = "",
    val availableParticipants: List<String> = PlayerDirectory.playersForClub(LoginSessionStore.currentClubKey),
    val selectedParticipants: List<String> = PlayerDirectory.playersForClub(LoginSessionStore.currentClubKey),
    val endOption: VotingEndOption = VotingEndOption.AFTER_FIVE_MINUTES,
    val voteCandidates: List<String> = emptyList(),
    val selectedCandidate: String? = null,
    val isVotingActive: Boolean = false,
    val currentPotdId: String? = null,
    val potdEndTimeMs: Long = 0L,
    val hasUserVoted: Boolean = false,
    val isVoteStatusResolved: Boolean = false,
    val isCurrentUserHost: Boolean = false,
    val isHostStatusResolved: Boolean = false,
    val actionState: PotdActionState = PotdActionState.Idle,
    val failedAction: FailedPotdAction? = null,
    val creatorPlayerName: String? = null,
    /** Players of the team with an account. Empty until known. */
    val registeredPlayers: List<String> = emptyList(),
) : BaseViewState {
    /** Only hosts see who is registered, and only once that is known. */
    val showsRegistrationStatus: Boolean
        get() = isCurrentUserHost && registeredPlayers.isNotEmpty()

    val canEditParticipants: Boolean
        get() = isHostStatusResolved &&
            isCurrentUserHost &&
            !isVotingActive &&
            actionState != PotdActionState.Loading(PotdAction.START_POTD)

    val isCurrentUserSelectedParticipant: Boolean
        get() = currentPlayerName.isNotBlank() && currentPlayerName in selectedParticipants

    val canSubmitVote: Boolean
        get() = selectedCandidate != null && !hasUserVoted && isCurrentUserSelectedParticipant
}
