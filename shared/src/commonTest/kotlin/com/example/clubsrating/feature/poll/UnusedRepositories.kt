package com.example.clubsrating.feature.poll

import com.example.clubsrating.feature.poll.domain.model.PlayerRatingEntry
import com.example.clubsrating.feature.poll.domain.model.PollResults
import com.example.clubsrating.feature.poll.domain.model.PollSession
import com.example.clubsrating.feature.poll.domain.model.PotdSession
import com.example.clubsrating.feature.poll.domain.model.PotdWinner
import com.example.clubsrating.feature.poll.domain.repository.PollRepository
import com.example.clubsrating.feature.poll.domain.repository.PotdRepository
import kotlinx.coroutines.flow.Flow

/** Base for fakes that only answer a few calls; any other call fails the test. */
internal object UnusedPollRepository : PollRepository {
    private fun unused(): Nothing = error("Not expected in this test")

    override suspend fun startPollAsHost(
        durationMs: Long,
        selectedParticipants: List<String>,
    ): Result<Long> = unused()

    override suspend fun submitRatings(ratingsMap: Map<String, Int>): Result<Unit> = unused()
    override suspend fun endPoll(): Result<Unit> = unused()
    override suspend fun resetAllRatingsAsHost(): Result<Unit> = unused()
    override suspend fun hasUserVoted(): Result<Boolean> = unused()
    override suspend fun isCurrentUserHost(): Result<Boolean> = unused()
    override fun observePollResults(): Flow<Result<PollResults>> = error("Not expected in this test")
    override suspend fun loadPlayerRatings(playerName: String): Result<List<PlayerRatingEntry>> = unused()
    override fun observePollState(): Flow<Result<PollSession>> = unused()
}

/** Base for fakes that only answer a few calls; any other call fails the test. */
internal object UnusedPotdRepository : PotdRepository {
    private fun unused(): Nothing = error("Not expected in this test")

    override suspend fun startPotdAsHost(
        durationMs: Long,
        selectedParticipants: List<String>,
    ): Result<Long> = unused()

    override suspend fun submitVote(selectedPlayerName: String): Result<Unit> = unused()
    override suspend fun endPotdAsHost(): Result<Unit> = unused()
    override suspend fun hasUserVoted(): Result<Boolean> = unused()
    override suspend fun isCurrentUserHost(): Result<Boolean> = unused()
    override fun observeCurrentWinner(): Flow<Result<PotdWinner?>> = error("Not expected in this test")
    override suspend fun loadPlayerPotdTitlesCount(playerName: String): Result<Int> = unused()
    override fun observePotdState(): Flow<Result<PotdSession>> = unused()
}
