package com.example.clubsrating.feature.poll.presentation

import androidx.lifecycle.ViewModelStore
import com.example.clubsrating.auth.LoginSessionStore
import com.example.clubsrating.auth.PlayerDirectory
import com.example.clubsrating.config.ActiveClub
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.AppFailureException
import com.example.clubsrating.domain.model.auth.LoginSession
import com.example.clubsrating.domain.repository.LoginRepository
import com.example.clubsrating.domain.usecase.login.RestoreSessionUseCase
import com.example.clubsrating.feature.poll.UnusedPollRepository
import com.example.clubsrating.feature.poll.domain.model.PollSession
import com.example.clubsrating.feature.poll.domain.repository.PollRepository
import com.example.clubsrating.feature.poll.domain.usecase.poll.EndPollUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.HasUserVotedUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.IsCurrentUserHostUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.ObservePollStateUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.ResetAllRatingsAsHostUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.StartPollAsHostUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.SubmitRatingsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** Actions and round handling. Choosing participants is covered by PollParticipantSelectionTest. */
@OptIn(ExperimentalCoroutinesApi::class)
class PollViewModelTest {
    private val originalClub = ActiveClub.current
    private val originalSession = LoginSessionStore.currentSession
    private val club = ClubDefinition("poll_viewmodel_test", "655", "common-gen5", "Example United")
    private val store = ViewModelStore()
    private val repository = FakePollRepository()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        ActiveClub.setCurrent(club)
        LoginSessionStore.currentSession = com.example.clubsrating.auth.LoginSession("Alex", true, club.key)
        PlayerDirectory.syncPlayersFromServer(club.key, listOf("Alex", "Sam"))
    }

    @AfterTest
    fun tearDown() {
        store.clear()
        LoginSessionStore.currentSession = originalSession
        ActiveClub.setCurrent(originalClub)
        Dispatchers.resetMain()
    }

    private var serverMembers = listOf("Alex")

    @Test
    fun openingTheSelectionLoadsWhoIsRegistered() = runTest {
        PlayerDirectory.syncRegisteredPlayers(club.key, listOf("Alex"))
        val viewModel = viewModel()
        assertEquals(listOf("Alex"), viewModel.state.registeredPlayers)

        serverMembers = listOf("Alex", "Sam")
        send(viewModel, PollEvent.RefreshRegisteredPlayers)

        assertEquals(listOf("Alex", "Sam"), viewModel.state.registeredPlayers)
    }

    private fun TestScope.viewModel(): PollViewModel {
        val login = object : LoginRepository {
            override suspend fun restoreSession(): Result<LoginSession?> = Result.success(LoginSession("Alex", true, club.key))
        }
        return PollViewModel(
            RestoreSessionUseCase(login),
            StartPollAsHostUseCase(repository),
            SubmitRatingsUseCase(repository),
            ObservePollStateUseCase(repository),
            EndPollUseCase(repository),
            ResetAllRatingsAsHostUseCase(repository),
            HasUserVotedUseCase(repository),
            IsCurrentUserHostUseCase(repository),
            { PlayerDirectory.syncRegisteredPlayers(club.key, serverMembers) },
        ).also {
            store.put("poll", it)
            advanceUntilIdle()
        }
    }

    private fun TestScope.send(
        viewModel: PollViewModel,
        event: PollEvent,
    ) {
        viewModel.onEvent(event)
        advanceUntilIdle()
    }

    private fun TestScope.round(
        id: String = "round1",
        active: Boolean = true,
        endTimeMs: Long = 0L,
        creator: String? = null,
    ) {
        repository.session.value = Result.success(PollSession(active, endTimeMs, id, listOf("Alex", "Sam"), creator))
        advanceUntilIdle()
    }

    private val submit = PollEvent.SubmitRatings(mapOf("Sam" to 8))

    @Test
    fun theHostEndsTheRound() = runTest {
        val viewModel = viewModel()
        send(viewModel, PollEvent.EndPollAsHost)
        assertEquals(1, repository.ended)
        assertEquals(PollActionState.Success(PollAction.END_POLL), viewModel.state.actionState)
    }

    @Test
    fun anEndThatFailsIsReportedWithItsReason() = runTest {
        repository.endResult = Result.failure(AppFailureException(AppError.NO_INTERNET, "offline"))
        val viewModel = viewModel()
        send(viewModel, PollEvent.EndPollAsHost)
        assertEquals(PollAction.END_POLL, viewModel.state.failedAction?.action)
        assertEquals(AppError.NO_INTERNET, viewModel.state.failedAction?.failure?.error)
    }

    @Test
    fun aMemberCannotEndTheRound() = runTest {
        repository.host = Result.success(false)
        val viewModel = viewModel()
        send(viewModel, PollEvent.EndPollAsHost)
        assertEquals(0, repository.ended)
        assertEquals(AppError.NO_PERMISSION, viewModel.state.failedAction?.failure?.error)
    }

    @Test
    fun theHostDeletesAllRatings() = runTest {
        val viewModel = viewModel()
        send(viewModel, PollEvent.ResetAllRatingsAsHost)
        assertEquals(1, repository.resets)
        assertEquals(PollActionState.Success(PollAction.RESET_RATINGS), viewModel.state.actionState)
    }

    @Test
    fun aMemberCannotDeleteAllRatings() = runTest {
        repository.host = Result.success(false)
        val viewModel = viewModel()
        send(viewModel, PollEvent.ResetAllRatingsAsHost)
        assertEquals(0, repository.resets)
        assertEquals(AppError.NO_PERMISSION, viewModel.state.failedAction?.failure?.error)
    }

    @Test
    fun deletingThatFailsIsReported() = runTest {
        repository.resetResult = Result.failure(AppFailureException(AppError.TIMEOUT, "slow"))
        val viewModel = viewModel()
        send(viewModel, PollEvent.ResetAllRatingsAsHost)
        assertEquals(PollAction.RESET_RATINGS, viewModel.state.failedAction?.action)
    }

    @Test
    fun startingWithoutParticipantsSendsNothingAndIsNotASheetError() = runTest {
        val viewModel = viewModel()
        send(viewModel, PollEvent.ClearParticipantSelection)

        send(viewModel, PollEvent.StartPollAsHost)

        assertEquals(0, repository.started)
        assertEquals(PollActionState.Failure(PollAction.START_POLL), viewModel.state.actionState)
        assertNull(viewModel.state.failedAction)
    }

    @Test
    fun aStartThatFailsIsReported() = runTest {
        repository.startResult = Result.failure(AppFailureException(AppError.SERVER_UNAVAILABLE, "down"))
        val viewModel = viewModel()
        send(viewModel, PollEvent.StartPollAsHost)
        assertEquals(AppError.SERVER_UNAVAILABLE, viewModel.state.failedAction?.failure?.error)
    }

    @Test
    fun aMemberCannotStartARound() = runTest {
        repository.host = Result.success(false)
        val viewModel = viewModel()
        send(viewModel, PollEvent.StartPollAsHost)
        assertEquals(0, repository.started)
        assertEquals(AppError.NO_PERMISSION, viewModel.state.failedAction?.failure?.error)
    }

    @Test
    fun dismissingRemovesTheReport() = runTest {
        repository.endResult = Result.failure(IllegalStateException("broken"))
        val viewModel = viewModel()
        send(viewModel, PollEvent.EndPollAsHost)
        send(viewModel, PollEvent.DismissActionError)
        assertNull(viewModel.state.failedAction)
    }

    @Test
    fun ratingsAreSentAndCountAsVoted() = runTest {
        val viewModel = viewModel()
        round()
        send(viewModel, submit)
        assertEquals(listOf(mapOf("Sam" to 8)), repository.ballots)
        assertTrue(viewModel.state.votingStatus.hasUserVoted)
    }

    @Test
    fun aSecondBallotIsNotSent() = runTest {
        val viewModel = viewModel()
        round()
        send(viewModel, submit)
        send(viewModel, submit)
        assertEquals(1, repository.ballots.size)
    }

    @Test
    fun ratingsThatFailDoNotCountAsVoted() = runTest {
        repository.submitResult = Result.failure(AppFailureException(AppError.NO_INTERNET, "offline"))
        val viewModel = viewModel()
        round()
        send(viewModel, submit)
        assertFalse(viewModel.state.votingStatus.hasUserVoted)
        assertEquals(PollAction.SUBMIT_RATINGS, viewModel.state.failedAction?.action)
    }

    @Test
    fun ratingsAreNotSentBeforeItIsKnownWhetherTheUserVoted() = runTest {
        repository.hasVoted = Result.failure(IllegalStateException("offline"))
        val viewModel = viewModel()
        repository.session.value = Result.success(PollSession(true, 0L, "round1", listOf("Alex", "Sam"), null))
        advanceTimeBy(3.seconds)

        viewModel.onEvent(submit)
        runCurrent()

        assertTrue(repository.ballots.isEmpty())
        assertFalse(viewModel.state.votingStatus.isVoteStatusResolved)
        store.clear()
    }

    @Test
    fun anotherSnapshotOfTheSameRoundKeepsTheVote() = runTest {
        val viewModel = viewModel()
        round()
        send(viewModel, submit)
        repository.hasVoted = Result.success(true)

        repository.session.value = Result.success(PollSession(true, 0L, "round1", listOf("Alex", "Sam"), "Sam"))
        runCurrent()

        assertTrue(viewModel.state.votingStatus.hasUserVoted)
    }

    @Test
    fun aNewRoundStartsWithoutAVote() = runTest {
        val viewModel = viewModel()
        round()
        send(viewModel, submit)

        round(id = "round2")

        assertFalse(viewModel.state.votingStatus.hasUserVoted)
        assertEquals("round2", viewModel.state.currentPollId)
    }

    @Test
    fun anEndedRoundResetsTheVotingStatus() = runTest {
        val viewModel = viewModel()
        round()
        round(active = false)
        assertEquals(VotingStatus.idle(), viewModel.state.votingStatus)
    }

    @Test
    fun aRoundWhoseTimeIsUpIsNotActive() = runTest {
        val viewModel = viewModel()
        round(id = "old", endTimeMs = 1L)
        assertFalse(viewModel.state.votingStatus.isVotingActive)
    }

    @Test
    fun aListenerThatFailsIsReported() = runTest {
        val viewModel = viewModel()
        repository.session.value = Result.failure(AppFailureException(AppError.NO_PERMISSION, "denied"))
        advanceUntilIdle()
        assertEquals(PollAction.OBSERVE_POLL, viewModel.state.failedAction?.action)
    }

    @Test
    fun refreshingTheVoteStatusWithoutARoundResolvesToNotVoted() = runTest {
        val viewModel = viewModel()
        send(viewModel, PollEvent.RefreshVoteStatus)
        assertEquals(VotingStatus.idle(), viewModel.state.votingStatus)
    }

    @Test
    fun refreshingTheVoteStatusDuringARoundAsksTheServer() = runTest {
        val viewModel = viewModel()
        round()
        repository.hasVoted = Result.success(true)

        send(viewModel, PollEvent.RefreshVoteStatus)

        assertTrue(viewModel.state.votingStatus.hasUserVoted)
    }

    private class FakePollRepository : PollRepository by UnusedPollRepository {
        // Nothing is emitted until a test sets a session: a stored round brings its own participants.
        val session = MutableStateFlow<Result<PollSession>?>(null)
        var host: Result<Boolean> = Result.success(true)
        var hasVoted: Result<Boolean> = Result.success(false)
        var startResult: Result<Long> = Result.success(1L)
        var endResult: Result<Unit> = Result.success(Unit)
        var resetResult: Result<Unit> = Result.success(Unit)
        var submitResult: Result<Unit> = Result.success(Unit)
        val ballots = mutableListOf<Map<String, Int>>()
        var started = 0
        var ended = 0
        var resets = 0

        override fun observePollState() = session.filterNotNull()

        override suspend fun isCurrentUserHost() = host

        override suspend fun hasUserVoted() = hasVoted

        override suspend fun startPollAsHost(
            durationMs: Long,
            selectedParticipants: List<String>,
        ): Result<Long> {
            if (startResult.isSuccess) started++
            return startResult
        }

        override suspend fun endPoll(): Result<Unit> {
            if (endResult.isSuccess) ended++
            return endResult
        }

        override suspend fun resetAllRatingsAsHost(): Result<Unit> {
            if (resetResult.isSuccess) resets++
            return resetResult
        }

        override suspend fun submitRatings(ratingsMap: Map<String, Int>): Result<Unit> {
            if (submitResult.isSuccess) ballots += ratingsMap
            return submitResult
        }
    }
}
