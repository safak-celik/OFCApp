package com.example.ofcapp.feature.poll.domain.usecase.poll

import com.example.ofcapp.feature.poll.domain.model.PlayerRatingEntry
import com.example.ofcapp.feature.poll.domain.model.PlayerSummary
import com.example.ofcapp.feature.poll.domain.model.PollSession
import com.example.ofcapp.feature.poll.domain.model.VotingEndOption
import com.example.ofcapp.feature.poll.domain.repository.PollRepository
import kotlinx.coroutines.flow.Flow

class StartPollAsHostUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(
        durationMs: Long = VotingEndOption.AFTER_FIVE_MINUTES.durationMs,
        selectedParticipants: List<String>,
    ): Result<Long> = repository.startPollAsHost(durationMs, selectedParticipants)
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
