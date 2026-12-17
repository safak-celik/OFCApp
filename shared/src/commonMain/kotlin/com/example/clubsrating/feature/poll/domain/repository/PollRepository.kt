package com.example.clubsrating.feature.poll.domain.repository

import com.example.clubsrating.feature.poll.domain.model.PlayerRatingEntry
import com.example.clubsrating.feature.poll.domain.model.PollResults
import com.example.clubsrating.feature.poll.domain.model.PollSession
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

    /** The results of all finished rounds. Emits again when the server publishes the result of another round. */
    fun observePollResults(): Flow<Result<PollResults>>

    suspend fun loadPlayerRatings(playerName: String): Result<List<PlayerRatingEntry>>

    fun observePollState(): Flow<Result<PollSession>>
}
