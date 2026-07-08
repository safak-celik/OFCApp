package com.example.ofcapp.domain.usecase.potd

import com.example.ofcapp.domain.model.potd.PotdSession
import com.example.ofcapp.domain.model.potd.PotdWinner
import com.example.ofcapp.domain.repository.PotdRepository
import kotlinx.coroutines.flow.Flow

class StartPotdAsHostUseCase(private val repository: PotdRepository) {
    suspend operator fun invoke(
        durationMs: Long = DEFAULT_DURATION_MS,
        selectedParticipants: List<String>,
    ): Result<Long> = repository.startPotdAsHost(durationMs, selectedParticipants)

    private companion object {
        const val DEFAULT_DURATION_MS: Long = 3 * 60 * 1000
    }
}

class SubmitPotdVoteUseCase(private val repository: PotdRepository) {
    suspend operator fun invoke(selectedPlayerName: String): Result<Unit> = repository.submitVote(selectedPlayerName)
}

class EndPotdAsHostUseCase(private val repository: PotdRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.endPotdAsHost()
}

class HasUserVotedPotdUseCase(private val repository: PotdRepository) {
    suspend operator fun invoke(): Result<Boolean> = repository.hasUserVoted()
}

class IsCurrentUserHostPotdUseCase(private val repository: PotdRepository) {
    suspend operator fun invoke(): Result<Boolean> = repository.isCurrentUserHost()
}

class ObservePotdStateUseCase(private val repository: PotdRepository) {
    operator fun invoke(): Flow<Result<PotdSession>> = repository.observePotdState()
}

class LoadCurrentPotdWinnerUseCase(private val repository: PotdRepository) {
    suspend operator fun invoke(): Result<PotdWinner?> = repository.loadCurrentWinner()
}

class LoadPlayerPotdTitlesCountUseCase(private val repository: PotdRepository) {
    suspend operator fun invoke(playerName: String): Result<Int> = repository.loadPlayerPotdTitlesCount(playerName)
}
