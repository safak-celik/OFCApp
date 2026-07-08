package com.example.ofcapp.domain.usecase.poll

import com.example.ofcapp.domain.model.poll.PlayerRatingEntry
import com.example.ofcapp.domain.model.poll.PlayerSummary
import com.example.ofcapp.domain.model.poll.PollSession
import com.example.ofcapp.domain.repository.PollRepository
import kotlinx.coroutines.flow.Flow

class StartPollAsHostUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(
        durationMs: Long = DEFAULT_DURATION_MS,
        selectedParticipants: List<String>,
    ): Result<Long> = repository.startPollAsHost(durationMs, selectedParticipants)

    private companion object {
        const val DEFAULT_DURATION_MS: Long = 3 * 60 * 1000
    }
}

class SubmitRatingsUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(ratingsMap: Map<String, Int>): Result<Unit> = repository.submitRatings(ratingsMap)
}

class EndPollUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.endPoll()
}

class ResetAllRatingsAsHostUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.resetAllRatingsAsHost()
}

class HasUserVotedUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(): Result<Boolean> = repository.hasUserVoted()
}

class IsCurrentUserHostUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(): Result<Boolean> = repository.isCurrentUserHost()
}

class ObservePollStateUseCase(private val repository: PollRepository) {
    operator fun invoke(): Flow<Result<PollSession>> = repository.observePollState()
}

class LoadCurrentPollSummaryUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(): Result<List<PlayerSummary>> = repository.loadCurrentPollSummary()
}

class LoadPlayerRatingsUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(playerName: String): Result<List<PlayerRatingEntry>> = repository.loadPlayerRatings(playerName)
}
