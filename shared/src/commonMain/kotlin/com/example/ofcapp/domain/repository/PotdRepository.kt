package com.example.ofcapp.domain.repository

import com.example.ofcapp.domain.model.potd.PotdSession
import com.example.ofcapp.domain.model.potd.PotdWinner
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

    suspend fun loadCurrentWinner(): Result<PotdWinner?>

    suspend fun loadPlayerPotdTitlesCount(playerName: String): Result<Int>

    fun observePotdState(): Flow<Result<PotdSession>>
}
