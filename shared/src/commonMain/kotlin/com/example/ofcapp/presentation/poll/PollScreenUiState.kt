package com.example.ofcapp.presentation.poll

internal data class PollScreenUiState(
    val actionState: PollActionState,
    val isHostStatusResolved: Boolean,
    val isVotingActive: Boolean,
    val isVoteStatusResolved: Boolean,
    val hasUserVoted: Boolean,
    val isCurrentUserSelectedParticipant: Boolean,
)

internal fun PollViewState.toPollScreenUiState() = PollScreenUiState(
    actionState = actionState,
    isHostStatusResolved = isHostStatusResolved,
    isVotingActive = votingStatus.isVotingActive,
    isVoteStatusResolved = votingStatus.isVoteStatusResolved,
    hasUserVoted = votingStatus.hasUserVoted,
    isCurrentUserSelectedParticipant = isCurrentUserSelectedParticipant,
)
