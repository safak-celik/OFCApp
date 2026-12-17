package com.example.clubsrating.feature.poll.domain.model

/** The published results: every player's summary, and the rounds they are made of. */
data class PollResults(val summaries: List<PlayerSummary>, val roundIds: Set<String> = emptySet())
