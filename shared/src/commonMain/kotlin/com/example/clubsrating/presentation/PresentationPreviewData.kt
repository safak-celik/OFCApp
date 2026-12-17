package com.example.clubsrating.presentation

import com.example.clubsrating.feature.poll.presentation.PollViewState
import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdViewState
import com.example.clubsrating.presentation.summary.details.IndividualRatingUi
import com.example.clubsrating.presentation.summary.details.PlayerRatingEntryUi

internal fun previewPollState() = PollViewState(
    currentPlayerName = "Alex",
    availableParticipants = listOf("Alex", "Sam", "Jordan"),
    selectedParticipants = listOf("Alex", "Sam"),
    registeredPlayers = listOf("Alex", "Sam"),
    isCurrentUserHost = true,
    isHostStatusResolved = true,
)

internal fun previewPotdState() = PotdViewState(
    currentPlayerName = "Alex",
    availableParticipants = listOf("Alex", "Sam", "Jordan"),
    selectedParticipants = listOf("Alex", "Sam", "Jordan"),
    voteCandidates = listOf("Sam", "Jordan"),
    selectedCandidate = "Sam",
    isVotingActive = true,
    isVoteStatusResolved = true,
    isHostStatusResolved = true,
    isCurrentUserHost = true,
    registeredPlayers = listOf("Alex", "Sam"),
)

internal fun previewRatingEntries() = listOf(8.0, 7.5, 9.0, 8.5, 8.0).mapIndexed { index, average ->
    PlayerRatingEntryUi(
        pollId = "preview-$index",
        createdAtLabel = "${20 - index * 2}.10.2026",
        ratingLabel = average.toString(),
        showDividerBelow = index < 4,
        ratings = listOf(IndividualRatingUi(8, true), IndividualRatingUi(9, true), IndividualRatingUi(1, false)),
        average = average,
        isValid = true,
        invalidReason = null,
    )
}
