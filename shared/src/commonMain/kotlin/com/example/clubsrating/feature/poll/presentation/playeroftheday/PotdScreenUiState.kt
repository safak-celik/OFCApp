package com.example.clubsrating.feature.poll.presentation.playeroftheday

internal data class PotdScreenUiState(
    val actionState: PotdActionState,
    val isHostStatusResolved: Boolean,
    val hasUserVoted: Boolean,
    val isVotingActive: Boolean,
    val isCurrentUserHost: Boolean,
    val isVoteStatusResolved: Boolean,
    val isCurrentUserSelectedParticipant: Boolean,
)

internal fun PotdViewState.toPotdScreenUiState() = PotdScreenUiState(
    actionState = actionState,
    isHostStatusResolved = isHostStatusResolved,
    hasUserVoted = hasUserVoted,
    isVotingActive = isVotingActive,
    isCurrentUserHost = isCurrentUserHost,
    isVoteStatusResolved = isVoteStatusResolved,
    isCurrentUserSelectedParticipant = isCurrentUserSelectedParticipant,
)
