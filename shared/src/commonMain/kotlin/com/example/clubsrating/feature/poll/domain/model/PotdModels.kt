package com.example.clubsrating.feature.poll.domain.model

data class PotdSession(
    val isActive: Boolean,
    val endTimeMs: Long,
    val potdId: String,
    val selectedParticipants: List<String>,
    val creatorPlayerName: String? = null,
)

data class PotdWinner(val playerName: String, val potdId: String, val voteCount: Int, val awardedAtMs: Long)
