package com.example.clubsrating.feature.poll.domain.repository

import com.example.clubsrating.feature.poll.domain.model.PotdSession
import com.example.clubsrating.feature.poll.domain.model.PotdWinner
import kotlinx.coroutines.flow.Flow

interface PotdRepository {
    suspend fun startPotdAsHost(
        durationMs: Long,
        selectedParticipants: List<String>,
    ): Result<Long>

    suspend fun submitVote(selectedPlayerName: String): Result<Unit>

    suspend fun endPotdAsHost(): Result<Unit>

    suspend fun hasUserVoted(): Result<Boolean>

    suspend fun isCurrentUserHost(): Result<Boolean>

    /** The current winner, or null. Emits again when the server has counted the votes of another round. */
    fun observeCurrentWinner(): Flow<Result<PotdWinner?>>

    suspend fun loadPlayerPotdTitlesCount(playerName: String): Result<Int>

    fun observePotdState(): Flow<Result<PotdSession>>
}
