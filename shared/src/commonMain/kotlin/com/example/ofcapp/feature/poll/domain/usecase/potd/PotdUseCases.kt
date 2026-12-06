package com.example.ofcapp.feature.poll.domain.usecase.potd

import com.example.ofcapp.feature.poll.domain.model.PotdSession
import com.example.ofcapp.feature.poll.domain.model.PotdWinner
import com.example.ofcapp.feature.poll.domain.model.VotingEndOption
import com.example.ofcapp.feature.poll.domain.repository.PotdRepository
import kotlinx.coroutines.flow.Flow

class StartPotdAsHostUseCase(private val repository: PotdRepository) {
    suspend operator fun invoke(
        durationMs: Long = VotingEndOption.AFTER_FIVE_MINUTES.durationMs,
        selectedParticipants: List<String>,
    ): Result<Long> = repository.startPotdAsHost(durationMs, selectedParticipants)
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
