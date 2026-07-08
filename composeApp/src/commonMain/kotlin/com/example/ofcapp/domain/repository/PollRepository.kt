package com.example.ofcapp.domain.repository

import com.example.ofcapp.domain.model.poll.PlayerRatingEntry
import com.example.ofcapp.domain.model.poll.PlayerSummary
import com.example.ofcapp.domain.model.poll.PollSession
import kotlinx.coroutines.flow.Flow

interface PollRepository {
    suspend fun startPollAsHost(
        durationMs: Long,
        selectedParticipants: List<String>,
    ): Result<Long>

    suspend fun submitRatings(ratingsMap: Map<String, Int>): Result<Unit>

    suspend fun endPoll(): Result<Unit>

    suspend fun resetAllRatingsAsHost(): Result<Unit>

    suspend fun hasUserVoted(): Result<Boolean>

    suspend fun isCurrentUserHost(): Result<Boolean>

    suspend fun loadCurrentPollSummary(): Result<List<PlayerSummary>>

    suspend fun loadPlayerRatings(playerName: String): Result<List<PlayerRatingEntry>>

    fun observePollState(): Flow<Result<PollSession>>
}
