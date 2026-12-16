package com.example.clubsrating.feature.poll.domain.model

enum class VotingEndOption(val durationMs: Long) {
    AFTER_FIVE_MINUTES(5 * 60 * 1000L),
    WHEN_ALL_VOTED(0L),
}

fun isVotingSessionActive(
    isActive: Boolean,
    endTimeMs: Long,
    nowMs: Long,
): Boolean = isActive && (endTimeMs == 0L || endTimeMs > nowMs)
