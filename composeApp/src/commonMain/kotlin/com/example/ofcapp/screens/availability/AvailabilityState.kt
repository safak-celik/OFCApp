package com.example.ofcapp.screens.availability

import com.example.ofcapp.base.BaseViewState

enum class AvailabilityAction {
    OBSERVE_AVAILABILITY,
}

sealed interface AvailabilityActionState {
    data object Idle : AvailabilityActionState

    data class Success(val action: AvailabilityAction) : AvailabilityActionState

    data class Failure(val action: AvailabilityAction, val message: String) : AvailabilityActionState
}

/**
 * Abstimmungsstatus für die Verfügbarkeitsprüfung.
 * Verwaltet alle abstimmungsbezogenen Flags zentral.
 */
data class VotingAvailabilityStatus(
    val isAvailabilityActive: Boolean,
    val hasUserVoted: Boolean,
    val userVote: Boolean?,
    val yesVoterNames: List<String>,
    val noVoterNames: List<String>,
) {
    companion object {
        fun idle(): VotingAvailabilityStatus = VotingAvailabilityStatus(
            isAvailabilityActive = false,
            hasUserVoted = false,
            userVote = null,
            yesVoterNames = emptyList(),
            noVoterNames = emptyList(),
        )
    }
}

data class AvailabilityViewState(
    val currentRoundId: String? = null,
    val votingStatus: VotingAvailabilityStatus = VotingAvailabilityStatus.idle(),
    val actionState: AvailabilityActionState = AvailabilityActionState.Idle,
    val lastErrorMessage: String? = null,
) : BaseViewState
