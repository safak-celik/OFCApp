package com.example.clubsrating.feature.poll.domain.usecase.poll

import com.example.clubsrating.feature.poll.domain.model.PlayerRatingEntry
import com.example.clubsrating.feature.poll.domain.model.PlayerSummary
import com.example.clubsrating.feature.poll.domain.model.PollSession
import com.example.clubsrating.feature.poll.domain.repository.PollRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PollUseCasesTest {
    @Test
    fun startingPollValidatesDurationParticipantsAndHostInDomain() = runTest {
        val repository = FakePollRepository()
        val useCase = StartPollAsHostUseCase(repository)

        assertTrue(useCase(durationMs = -1, selectedParticipants = listOf("Alex")).isFailure)
        assertTrue(useCase(durationMs = 0, selectedParticipants = listOf(" ", "\t")).isFailure)
        assertEquals(0, repository.startCalls)

        repository.isHost = false
        assertTrue(useCase(durationMs = 0, selectedParticipants = listOf("Alex")).isFailure)
        assertEquals(0, repository.startCalls)

        repository.isHost = true
        assertTrue(useCase(durationMs = 0, selectedParticipants = listOf(" Alex ", "Alex", "")).isSuccess)
        assertEquals(listOf("Alex"), repository.selectedParticipants)
        assertEquals(1, repository.startCalls)
    }

    @Test
    fun hostOnlyOperationsAndEmptyRatingsAreRejectedBeforeDataCalls() = runTest {
        val repository = FakePollRepository()
        repository.isHost = false

        assertTrue(SubmitRatingsUseCase(repository)(emptyMap()).isFailure)
        assertTrue(EndPollUseCase(repository)().isFailure)
        assertTrue(ResetAllRatingsAsHostUseCase(repository)().isFailure)
        assertEquals(0, repository.submitCalls)
        assertEquals(0, repository.endCalls)
        assertEquals(0, repository.resetCalls)

        repository.isHost = true
        assertTrue(EndPollUseCase(repository)().isSuccess)
        assertTrue(ResetAllRatingsAsHostUseCase(repository)().isSuccess)
        assertEquals(1, repository.endCalls)
        assertEquals(1, repository.resetCalls)
    }

    @Test
    fun loadingRatingsRejectsBlankPlayerNamesBeforeDataCalls() = runTest {
        val repository = FakePollRepository()

        assertTrue(LoadPlayerRatingsUseCase(repository)("  ").isFailure)
        assertFalse(repository.loadRatingsCalled)
        assertTrue(LoadPlayerRatingsUseCase(repository)(" Alex ").isSuccess)
        assertEquals("Alex", repository.loadedPlayerName)
    }

    private class FakePollRepository : PollRepository {
        var isHost = true
        var startCalls = 0
        var submitCalls = 0
        var endCalls = 0
        var resetCalls = 0
        var loadRatingsCalled = false
        var selectedParticipants = emptyList<String>()
        var loadedPlayerName: String? = null

        override suspend fun startPollAsHost(
            durationMs: Long,
            selectedParticipants: List<String>,
        ): Result<Long> {
            startCalls++
            this.selectedParticipants = selectedParticipants
            return Result.success(durationMs)
        }

        override suspend fun submitRatings(ratingsMap: Map<String, Int>): Result<Unit> {
            submitCalls++
            return Result.success(Unit)
        }

        override suspend fun endPoll(): Result<Unit> {
            endCalls++
            return Result.success(Unit)
        }

        override suspend fun resetAllRatingsAsHost(): Result<Unit> {
            resetCalls++
            return Result.success(Unit)
        }

        override suspend fun hasUserVoted(): Result<Boolean> = Result.success(false)

        override suspend fun isCurrentUserHost(): Result<Boolean> = Result.success(isHost)

        override suspend fun loadCurrentPollSummary(): Result<List<PlayerSummary>> = Result.success(emptyList())

        override suspend fun loadPlayerRatings(playerName: String): Result<List<PlayerRatingEntry>> {
            loadRatingsCalled = true
            loadedPlayerName = playerName
            return Result.success(emptyList())
        }

        override fun observePollState(): Flow<Result<PollSession>> = emptyFlow()
    }
}
