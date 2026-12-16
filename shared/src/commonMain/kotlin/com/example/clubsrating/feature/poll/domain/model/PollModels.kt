package com.example.clubsrating.feature.poll.domain.model

data class PollSession(
    val isActive: Boolean,
    val endTimeMs: Long,
    val pollId: String,
    val selectedParticipants: List<String>,
    val creatorPlayerName: String? = null,
)

data class PlayerSummary(
    val playerName: String,
    val displayName: String = playerName,
    val ratingCount: Int,
    val averageRating: Double,
    val totalRatingCount: Int = ratingCount,
)

data class PlayerRatingEntry(val playerName: String, val rating: Int, val voterId: String, val pollId: String, val createdAtMs: Long)
