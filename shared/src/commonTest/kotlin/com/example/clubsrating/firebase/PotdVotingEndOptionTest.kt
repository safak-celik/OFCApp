package com.example.clubsrating.firebase

import androidx.lifecycle.ViewModelStore
import com.example.clubsrating.analytics.AnalyticsRecorder
import com.example.clubsrating.analytics.PotdAnalyticsEvent
import com.example.clubsrating.auth.LoginSessionStore
import com.example.clubsrating.auth.PlayerDirectory
import com.example.clubsrating.config.ActiveClub
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.domain.model.auth.LoginSession
import com.example.clubsrating.domain.repository.LoginRepository
import com.example.clubsrating.domain.usecase.login.RestoreSessionUseCase
import com.example.clubsrating.feature.poll.domain.model.PotdSession
import com.example.clubsrating.feature.poll.domain.model.PotdWinner
import com.example.clubsrating.feature.poll.domain.model.VotingEndOption
import com.example.clubsrating.feature.poll.domain.repository.PotdRepository
import com.example.clubsrating.feature.poll.domain.usecase.potd.EndPotdAsHostUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.HasUserVotedPotdUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.IsCurrentUserHostPotdUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.ObservePotdStateUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.StartPotdAsHostUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.SubmitPotdVoteUseCase
import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdEvent
import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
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
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PotdVotingEndOptionTest {
    private val originalClub = ActiveClub.current
    private val originalSession = LoginSessionStore.currentSession
    private val club = ClubDefinition("potd_duration_test", "321", "common-gen5", "Example United")
    private val viewModels = ViewModelStore()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        ActiveClub.setCurrent(club)
        LoginSessionStore.currentSession = com.example.clubsrating.auth.LoginSession("Alex", true, club.key)
        PlayerDirectory.syncPlayersFromServer(club.key, listOf("Alex", "Sam"))
    }

    @AfterTest
    fun tearDown() {
        viewModels.clear()
        LoginSessionStore.currentSession = originalSession
        ActiveClub.setCurrent(originalClub)
        Dispatchers.resetMain()
    }

    @Test
    fun hostSelectedEndOptionDeterminesPotdDuration() = runTest {
        val repository = FakePotdRepository()
        val loginRepository = object : LoginRepository {
            override suspend fun restoreSession(): Result<LoginSession?> = Result.success(LoginSession("Alex", true, club.key))
        }
        val viewModel = PotdViewModel(
            RestoreSessionUseCase(loginRepository),
            StartPotdAsHostUseCase(repository),
            SubmitPotdVoteUseCase(repository),
            ObservePotdStateUseCase(repository),
            EndPotdAsHostUseCase(repository),
            HasUserVotedPotdUseCase(repository),
            IsCurrentUserHostPotdUseCase(repository),
        ).also { viewModels.put("potd", it) }
        advanceUntilIdle()
        viewModel.onEvent(PotdEvent.SelectAllParticipants)
        assertEquals(VotingEndOption.AFTER_FIVE_MINUTES, viewModel.state.endOption)

        for (option in VotingEndOption.entries) {
            viewModel.onEvent(PotdEvent.SelectEndOption(option))
            viewModel.onEvent(PotdEvent.StartPotdAsHost)
            advanceUntilIdle()
        }

        assertEquals(VotingEndOption.entries.map { it.durationMs }, repository.startDurations)
        assertEquals(VotingEndOption.WHEN_ALL_VOTED, viewModel.state.endOption)
        viewModel.onEvent(PotdEvent.ResetEndOption)
        assertEquals(VotingEndOption.AFTER_FIVE_MINUTES, viewModel.state.endOption)

        val deadline = kotlin.time.Clock.System.now().toEpochMilliseconds() + 60_000L
        repository.session.value = Result.success(PotdSession(true, deadline, "timed", listOf("Alex", "Sam")))
        runCurrent()
        assertEquals(deadline, viewModel.state.potdEndTimeMs)

        repository.session.value = Result.success(PotdSession(true, 1L, "expired", listOf("Alex", "Sam")))
        runCurrent()
        assertFalse(viewModel.state.isVotingActive)
        assertEquals(0L, viewModel.state.potdEndTimeMs)
        repository.session.value = Result.success(PotdSession(true, 0L, "untimed", listOf("Alex", "Sam"), creatorPlayerName = "Alex"))
        runCurrent()
        assertTrue(viewModel.state.isVotingActive)
        assertEquals(0L, viewModel.state.potdEndTimeMs)
        assertEquals("Alex", viewModel.state.creatorPlayerName)
    }

    @Test
    fun participantListStaysInLoggedInClubWhenActiveClubChanges() = runTest {
        val repository = FakePotdRepository()
        val loginRepository = object : LoginRepository {
            override suspend fun restoreSession(): Result<LoginSession?> = Result.success(LoginSession("Alex", true, club.key))
        }
        val viewModel = PotdViewModel(
            RestoreSessionUseCase(loginRepository),
            StartPotdAsHostUseCase(repository),
            SubmitPotdVoteUseCase(repository),
            ObservePotdStateUseCase(repository),
            EndPotdAsHostUseCase(repository),
            HasUserVotedPotdUseCase(repository),
            IsCurrentUserHostPotdUseCase(repository),
        ).also { viewModels.put("potd-roster", it) }
        advanceUntilIdle()
        val expectedPlayers = viewModel.state.availableParticipants

        val otherClub = club.copy(key = "another_potd_club")
        ActiveClub.setCurrent(otherClub)
        PlayerDirectory.syncPlayersFromServer(otherClub.key, listOf("Other Player"))
        advanceUntilIdle()

        assertEquals(expectedPlayers, viewModel.state.availableParticipants)
        assertEquals(listOf("Alex", "Sam"), expectedPlayers)
    }

    @Test
    fun analyticsTracksConfirmedStartAndVoteNotFailuresOrRemoteSessions() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            val repository = FakePotdRepository()
            val loginRepository = object : LoginRepository {
                override suspend fun restoreSession(): Result<LoginSession?> = Result.success(LoginSession("Alex", true, club.key))
            }
            val viewModel = PotdViewModel(
                RestoreSessionUseCase(loginRepository),
                StartPotdAsHostUseCase(repository),
                SubmitPotdVoteUseCase(repository),
                ObservePotdStateUseCase(repository),
                EndPotdAsHostUseCase(repository),
                HasUserVotedPotdUseCase(repository),
                IsCurrentUserHostPotdUseCase(repository),
            ).also { viewModels.put("potd-analytics", it) }
            advanceUntilIdle()
            repository.session.value = Result.success(PotdSession(true, 0L, "remote", listOf("Alex", "Sam")))
            advanceUntilIdle()
            assertTrue(recorder.events.isEmpty())
            viewModel.onEvent(PotdEvent.SelectAllParticipants)
            repository.startResult = Result.failure(IllegalStateException("private error"))
            viewModel.onEvent(PotdEvent.StartPotdAsHost)
            advanceUntilIdle()
            assertTrue(recorder.events.isEmpty())
            repository.startResult = Result.success(0L)
            viewModel.onEvent(PotdEvent.StartPotdAsHost)
            advanceUntilIdle()
            assertEquals(listOf(PotdAnalyticsEvent.ROUND_STARTED.value), recorder.events.map { it.first })
            viewModel.onEvent(PotdEvent.ConsumeActionState)
            viewModel.onEvent(PotdEvent.SelectCandidate("Sam"))
            viewModel.onEvent(PotdEvent.SubmitVote)
            advanceUntilIdle()
            assertEquals(
                listOf(PotdAnalyticsEvent.ROUND_STARTED.value, PotdAnalyticsEvent.VOTE_SUBMIT_CLICKED.value),
                recorder.events.map { it.first },
            )
            repository.voteResult = Result.success(Unit)
            viewModel.onEvent(PotdEvent.SubmitVote)
            advanceUntilIdle()
            assertEquals(
                listOf(
                    PotdAnalyticsEvent.ROUND_STARTED.value,
                    PotdAnalyticsEvent.VOTE_SUBMIT_CLICKED.value,
                    PotdAnalyticsEvent.VOTE_SUBMIT_CLICKED.value,
                    PotdAnalyticsEvent.VOTE_SUCCEEDED.value,
                ),
                recorder.events.map { it.first },
            )
            viewModel.onEvent(PotdEvent.ConsumeActionState)
            viewModel.onEvent(PotdEvent.SubmitVote)
            advanceUntilIdle()
            repository.session.value = Result.success(PotdSession(false, 0L, "remote", listOf("Alex", "Sam")))
            advanceUntilIdle()
            assertEquals(5, recorder.events.size)
            assertEquals(PotdAnalyticsEvent.VOTE_SUBMIT_CLICKED.value, recorder.events.last().first)
            assertTrue(recorder.events.all { it.second == null })
        } finally {
            recorder.restore()
        }
    }

    private class FakePotdRepository : PotdRepository {
        val startDurations = mutableListOf<Long>()
        var startResult: Result<Long>? = null
        var voteResult: Result<Unit> = Result.failure(IllegalStateException("Vote rejected"))
        val session = MutableStateFlow(Result.success(PotdSession(false, 0L, "", emptyList())))

        override fun observePotdState() = session
        override suspend fun isCurrentUserHost(): Result<Boolean> = Result.success(true)
        override suspend fun startPotdAsHost(
            durationMs: Long,
            selectedParticipants: List<String>,
        ): Result<Long> {
            startDurations += durationMs
            return startResult ?: Result.success(durationMs)
        }
        override suspend fun submitVote(selectedPlayerName: String): Result<Unit> = voteResult
        override suspend fun endPotdAsHost(): Result<Unit> = error("Unexpected end")
        override suspend fun hasUserVoted(): Result<Boolean> = Result.success(false)
        override fun observeCurrentWinner(): Flow<Result<PotdWinner?>> = error("Not expected in this test")
        override suspend fun loadPlayerPotdTitlesCount(playerName: String): Result<Int> = error("Unexpected title count")
    }
}
