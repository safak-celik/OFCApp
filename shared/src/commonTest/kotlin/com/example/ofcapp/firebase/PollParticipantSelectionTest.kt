package com.example.ofcapp.firebase

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.ViewModelStore
import com.example.ofcapp.analytics.AnalyticsRecorder
import com.example.ofcapp.analytics.PollAnalyticsEvent
import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubCatalog
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.domain.model.auth.LoginSession
import com.example.ofcapp.domain.repository.LoginRepository
import com.example.ofcapp.domain.usecase.login.RestoreSessionUseCase
import com.example.ofcapp.feature.poll.domain.model.PlayerRatingEntry
import com.example.ofcapp.feature.poll.domain.model.PlayerSummary
import com.example.ofcapp.feature.poll.domain.model.PollSession
import com.example.ofcapp.feature.poll.domain.model.VotingEndOption
import com.example.ofcapp.feature.poll.domain.repository.PollRepository
import com.example.ofcapp.feature.poll.domain.usecase.poll.EndPollUseCase
import com.example.ofcapp.feature.poll.domain.usecase.poll.HasUserVotedUseCase
import com.example.ofcapp.feature.poll.domain.usecase.poll.IsCurrentUserHostUseCase
import com.example.ofcapp.feature.poll.domain.usecase.poll.ObservePollStateUseCase
import com.example.ofcapp.feature.poll.domain.usecase.poll.ResetAllRatingsAsHostUseCase
import com.example.ofcapp.feature.poll.domain.usecase.poll.StartPollAsHostUseCase
import com.example.ofcapp.feature.poll.domain.usecase.poll.SubmitRatingsUseCase
import com.example.ofcapp.feature.poll.presentation.PollEvent
import com.example.ofcapp.feature.poll.presentation.PollViewModel
import com.example.ofcapp.presentation.survey.SurveyScreenViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class PollParticipantSelectionTest {
    private val club = ClubDefinition("poll_selection_test", "123", "common-gen5", "Example United")
    private val originalClub = ActiveClub.current
    private val originalSession = LoginSessionStore.currentSession
    private val originalHosts = (ClubCatalog.all + club).associate { it.key to PlayerDirectory.hostContactsForClub(it.key) }
    private val viewModels = ViewModelStore()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        ActiveClub.setCurrent(club)
        LoginSessionStore.currentSession = com.example.ofcapp.auth.LoginSession("Alex", false, club.key)
        PlayerDirectory.applyHostOverrides(originalHosts + (club.key to emptyList()))
        PlayerDirectory.syncPlayersFromServer(club.key, listOf("Alex", "Sam"))
        Snapshot.sendApplyNotifications()
    }

    @AfterTest
    fun tearDown() {
        viewModels.clear()
        PlayerDirectory.applyHostOverrides(originalHosts)
        LoginSessionStore.currentSession = originalSession
        ActiveClub.setCurrent(originalClub)
        Snapshot.sendApplyNotifications()
        Dispatchers.resetMain()
    }

    @Test
    fun surveyWaitsForRestoredPlayerBeforeResolvingEligibility() = runTest {
        val restoredSession = CompletableDeferred<Result<LoginSession?>>()
        val repository = FakePollRepository().apply {
            poll.value = Result.success(PollSession(true, 0L, "active", listOf("Alex", "Sam")))
        }
        val loginRepository = object : LoginRepository {
            override suspend fun restoreSession(): Result<LoginSession?> = restoredSession.await()
            override suspend fun login(
                playerName: String,
                password: String,
            ): Result<LoginSession> = error("Unexpected login")
            override suspend fun logout(): Result<Unit> = error("Unexpected logout")
        }
        val viewModel = SurveyScreenViewModel(
            RestoreSessionUseCase(loginRepository),
            SubmitRatingsUseCase(repository),
            ObservePollStateUseCase(repository),
            EndPollUseCase(repository),
            HasUserVotedUseCase(repository),
            IsCurrentUserHostUseCase(repository),
        ).also { viewModels.put("survey", it) }

        runCurrent()
        assertTrue(viewModel.state.isVotingActive)
        assertTrue(viewModel.state.isVoteStatusResolved)
        assertFalse(viewModel.state.isEligibilityResolved)
        assertFalse(viewModel.state.canSubmit)

        restoredSession.complete(Result.success(LoginSession("Alex", false, club.key)))
        runCurrent()
        assertTrue(viewModel.state.isEligibilityResolved)
        assertTrue(viewModel.state.isCurrentUserEligibleForCurrentPoll)
        assertEquals(listOf("Sam"), viewModel.state.users.map { it.name })

        repository.poll.value = Result.success(PollSession(true, 0L, "next", listOf("Sam", "Jordan")))
        runCurrent()
        assertTrue(viewModel.state.isEligibilityResolved)
        assertFalse(viewModel.state.isCurrentUserEligibleForCurrentPoll)
        assertFalse(viewModel.state.canSubmit)
    }

    @Test
    fun surveyWaitsForPollAfterPlayerHasBeenRestored() = runTest {
        val pollReady = CompletableDeferred<Unit>()
        val repository = FakePollRepository().apply {
            observationGate = pollReady
            poll.value = Result.success(PollSession(true, 0L, "active", listOf("Alex", "Sam")))
        }
        val viewModel = SurveyScreenViewModel(
            RestoreSessionUseCase(FakeLoginRepository()),
            SubmitRatingsUseCase(repository),
            ObservePollStateUseCase(repository),
            EndPollUseCase(repository),
            HasUserVotedUseCase(repository),
            IsCurrentUserHostUseCase(repository),
        ).also { viewModels.put("survey", it) }
        assertFalse(viewModel.state.isEligibilityResolved)
        runCurrent()
        assertFalse(viewModel.state.isEligibilityResolved)
        pollReady.complete(Unit)
        runCurrent()
        assertTrue(viewModel.state.isEligibilityResolved)
        assertTrue(viewModel.state.isCurrentUserEligibleForCurrentPoll)
    }

    @Test
    fun observedRoundKeepsItsCreatorForInvitationFiltering() = runTest {
        val repository = FakePollRepository().apply {
            poll.value = Result.success(PollSession(true, 0L, "created-round", listOf("Alex", "Sam"), creatorPlayerName = "Alex"))
        }
        val viewModel = createViewModel(repository)
        runCurrent()
        assertEquals("Alex", viewModel.state.creatorPlayerName)
        repository.poll.value = Result.success(PollSession(true, 0L, "other-round", listOf("Alex", "Sam"), creatorPlayerName = "Sam"))
        runCurrent()
        assertEquals("Sam", viewModel.state.creatorPlayerName)
    }

    @Test
    fun lateHostDirectoryUpdateUnlocksSelectionEvenWhenPlayerListDoesNotChange() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertTrue(viewModel.state.isHostStatusResolved)
        assertFalse(viewModel.state.isCurrentUserHost)
        assertEquals(emptyList(), viewModel.state.selectedParticipants)
        val playersBefore = viewModel.state.availableParticipants

        PlayerDirectory.registerHostPlayersForClub(club.key, listOf("Alex"))
        advanceUntilIdle()

        assertEquals(playersBefore, viewModel.state.availableParticipants)
        assertTrue(viewModel.state.canEditParticipants)
        viewModel.onEvent(PollEvent.SelectAllParticipants)
        assertEquals(listOf("Alex", "Sam"), viewModel.state.selectedParticipants)
        viewModel.onEvent(PollEvent.ToggleParticipantSelection("Sam"))
        assertEquals(listOf("Alex"), viewModel.state.selectedParticipants)
        viewModel.onEvent(PollEvent.ClearParticipantSelection)
        assertTrue(viewModel.state.selectedParticipants.isEmpty())
    }

    @Test
    fun refreshedSessionUpdatesHostStatusWithoutRecreatingViewModel() = runTest {
        val repository = FakePollRepository().apply {
            hostCheck = { Result.success(LoginSessionStore.isCurrentUserHost) }
        }
        val viewModel = createViewModel(repository)
        advanceUntilIdle()
        assertFalse(viewModel.state.canEditParticipants)

        LoginSessionStore.currentSession = LoginSessionStore.currentSession?.copy(isHost = true)
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()

        assertTrue(viewModel.state.canEditParticipants)
    }

    @Test
    fun participantListStaysInLoggedInClubWhenActiveClubChanges() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        val expectedPlayers = viewModel.state.availableParticipants
        val otherClub = club.copy(key = "another_poll_club")

        ActiveClub.setCurrent(otherClub)
        PlayerDirectory.syncPlayersFromServer(otherClub.key, listOf("Other Player"))
        advanceUntilIdle()

        assertEquals(expectedPlayers, viewModel.state.availableParticipants)
        assertEquals(listOf("Alex", "Sam"), expectedPlayers)
    }

    @Test
    fun switchingTheSessionClubRevalidatesPermission() = runTest {
        val repository = FakePollRepository().apply {
            hostCheck = { Result.success(LoginSessionStore.currentClubKey == club.key) }
        }
        val viewModel = createViewModel(repository)
        advanceUntilIdle()
        assertTrue(viewModel.state.canEditParticipants)

        PlayerDirectory.syncPlayersFromServer("different_club", listOf("Other Player"))
        ActiveClub.setCurrent(club.copy(key = "different_club"))
        LoginSessionStore.currentSession = LoginSessionStore.currentSession?.copy(clubKey = "different_club")
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()

        assertFalse(viewModel.state.canEditParticipants)
        assertTrue(viewModel.state.isHostStatusResolved)
        assertEquals(listOf("Other Player"), viewModel.state.availableParticipants)
    }

    @Test
    fun failedCheckIsVisibleAndRetryRestoresSelectionWithoutLosingTheDraft() = runTest {
        val repository = FakePollRepository().apply { hostCheck = { Result.success(true) } }
        val viewModel = createViewModel(repository)
        advanceUntilIdle()
        viewModel.onEvent(PollEvent.ToggleParticipantSelection("Alex"))

        repository.hostCheck = { Result.failure(IllegalStateException("Offline")) }
        viewModel.onEvent(PollEvent.RefreshHostStatus)
        assertFalse(viewModel.state.isHostStatusResolved)
        assertFalse(viewModel.state.canEditParticipants)
        advanceUntilIdle()
        assertEquals("Offline", viewModel.state.hostStatusError)
        viewModel.onEvent(PollEvent.SelectAllParticipants)
        assertEquals(listOf("Alex"), viewModel.state.selectedParticipants)

        repository.hostCheck = { Result.success(true) }
        viewModel.onEvent(PollEvent.RefreshHostStatus)
        advanceUntilIdle()
        assertTrue(viewModel.state.canEditParticipants)
        assertNull(viewModel.state.hostStatusError)
        assertEquals(listOf("Alex"), viewModel.state.selectedParticipants)
    }

    @Test
    fun openingSelectionRechecksAnEarlierNegativeHostResult() = runTest {
        val repository = FakePollRepository().apply { hostCheck = { Result.success(false) } }
        val viewModel = createViewModel(repository)
        advanceUntilIdle()
        repository.hostCheck = { Result.success(true) }

        viewModel.onEvent(PollEvent.RefreshHostStatus)
        advanceUntilIdle()

        assertTrue(viewModel.state.canEditParticipants)
        viewModel.onEvent(PollEvent.SelectAllParticipants)
        assertEquals(viewModel.state.availableParticipants, viewModel.state.selectedParticipants)
    }

    @Test
    fun obsoleteSlowCheckCannotOverrideNewerHostResult() = runTest {
        val repository = FakePollRepository().apply {
            hostCheck = {
                withContext(NonCancellable) { delay(1_000.milliseconds) }
                Result.success(false)
            }
        }
        val viewModel = createViewModel(repository)
        runCurrent()
        assertFalse(viewModel.state.isHostStatusResolved)
        repository.hostCheck = { Result.success(true) }
        viewModel.onEvent(PollEvent.RefreshHostStatus)
        runCurrent()
        assertTrue(viewModel.state.canEditParticipants)
        advanceUntilIdle()
        assertTrue(viewModel.state.canEditParticipants)
    }

    @Test
    fun revokedHostRoleDisablesSelectionAndCannotStartAPoll() = runTest {
        PlayerDirectory.registerHostPlayersForClub(club.key, listOf("Alex"))
        val repository = FakePollRepository()
        val viewModel = createViewModel(repository)
        advanceUntilIdle()
        viewModel.onEvent(PollEvent.ToggleParticipantSelection("Alex"))
        PlayerDirectory.applyHostOverrides(originalHosts + (club.key to emptyList()))
        advanceUntilIdle()

        assertFalse(viewModel.state.canEditParticipants)
        viewModel.onEvent(PollEvent.SelectAllParticipants)
        assertEquals(listOf("Alex"), viewModel.state.selectedParticipants)
        viewModel.onEvent(PollEvent.StartPollAsHost)
        advanceUntilIdle()
        assertEquals(0, repository.startCalls)
    }

    @Test
    fun hostSelectedEndOptionDeterminesPollDuration() = runTest {
        val repository = FakePollRepository().apply { hostCheck = { Result.success(true) } }
        val viewModel = createViewModel(repository)
        advanceUntilIdle()
        viewModel.onEvent(PollEvent.SelectAllParticipants)
        assertEquals(VotingEndOption.AFTER_FIVE_MINUTES, viewModel.state.endOption)

        for (option in VotingEndOption.entries) {
            viewModel.onEvent(PollEvent.SelectEndOption(option))
            viewModel.onEvent(PollEvent.StartPollAsHost)
            advanceUntilIdle()
        }

        assertEquals(VotingEndOption.entries.map { it.durationMs }, repository.startDurations)
        assertEquals(VotingEndOption.WHEN_ALL_VOTED, viewModel.state.endOption)
        viewModel.onEvent(PollEvent.ResetEndOption)
        assertEquals(VotingEndOption.AFTER_FIVE_MINUTES, viewModel.state.endOption)
    }

    @Test
    fun expiredRoundIsInactiveButUntimedRoundStaysActive() = runTest {
        val repository = FakePollRepository()
        val viewModel = createViewModel(repository)
        advanceUntilIdle()

        val deadline = kotlin.time.Clock.System.now().toEpochMilliseconds() + 60_000L
        repository.poll.value = Result.success(PollSession(true, deadline, "timed", listOf("Alex")))
        runCurrent()
        assertEquals(deadline, viewModel.state.pollEndTimeMs)

        repository.poll.value = Result.success(PollSession(true, 1L, "expired", listOf("Alex")))
        runCurrent()
        assertFalse(viewModel.state.votingStatus.isVotingActive)
        assertEquals(0L, viewModel.state.pollEndTimeMs)

        repository.poll.value = Result.success(PollSession(true, 0L, "untimed", listOf("Alex")))
        runCurrent()
        assertTrue(viewModel.state.votingStatus.isVotingActive)
        assertEquals(0L, viewModel.state.pollEndTimeMs)
    }

    @Test
    fun activeRoundAndPendingStartDisableParticipantEdits() = runTest {
        val pendingStart = CompletableDeferred<Result<Long>>()
        val repository = FakePollRepository().apply {
            hostCheck = { Result.success(true) }
            start = { pendingStart.await() }
        }
        val viewModel = createViewModel(repository)
        advanceUntilIdle()
        viewModel.onEvent(PollEvent.ToggleParticipantSelection("Alex"))
        viewModel.onEvent(PollEvent.StartPollAsHost)
        runCurrent()
        assertFalse(viewModel.state.canEditParticipants)
        viewModel.onEvent(PollEvent.SelectAllParticipants)
        assertEquals(listOf("Alex"), viewModel.state.selectedParticipants)
        pendingStart.complete(Result.failure(IllegalStateException("Start failed")))
        advanceUntilIdle()
        assertTrue(viewModel.state.canEditParticipants)

        repository.poll.value = Result.success(PollSession(true, 0L, "active", listOf("Sam")))
        runCurrent()
        assertFalse(viewModel.state.canEditParticipants)
        viewModel.onEvent(PollEvent.ClearParticipantSelection)
        assertEquals(listOf("Sam"), viewModel.state.selectedParticipants)
    }

    @Test
    fun sessionRestoreFailureIsReportedWithoutGrantingHostPermission() = runTest {
        val repository = FakePollRepository().apply { hostCheck = { Result.success(true) } }
        val viewModel = createViewModel(repository, FakeLoginRepository().apply { failRestore = true })
        advanceUntilIdle()
        assertFalse(viewModel.state.canEditParticipants)
        assertNotNull(viewModel.state.hostStatusError)
    }

    @Test
    fun analyticsTracksConfirmedLocalStartButNotFailureObservationOrStateConsumption() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            val repository = FakePollRepository().apply {
                hostCheck = { Result.success(true) }
                start = { Result.failure(IllegalStateException("private backend error")) }
            }
            val viewModel = createViewModel(repository)
            advanceUntilIdle()
            viewModel.onEvent(PollEvent.SelectAllParticipants)
            viewModel.onEvent(PollEvent.StartPollAsHost)
            advanceUntilIdle()
            assertTrue(recorder.events.isEmpty())
            viewModel.onEvent(PollEvent.ConsumeActionState)
            repository.start = { Result.success(1L) }
            viewModel.onEvent(PollEvent.StartPollAsHost)
            advanceUntilIdle()
            assertEquals(listOf(PollAnalyticsEvent.ROUND_STARTED.value), recorder.events.map { it.first })
            assertNull(recorder.events.single().second)
            viewModel.onEvent(PollEvent.ConsumeActionState)
            repository.poll.value = Result.success(PollSession(true, 0L, "remote-round", listOf("Alex", "Sam")))
            runCurrent()
            repository.poll.value = Result.success(PollSession(false, 0L, "remote-round", listOf("Alex", "Sam")))
            runCurrent()
            assertEquals(1, recorder.events.size)
        } finally {
            recorder.restore()
        }
    }

    private fun createViewModel(
        repository: FakePollRepository = FakePollRepository(),
        loginRepository: FakeLoginRepository = FakeLoginRepository(),
    ): PollViewModel = PollViewModel(
        RestoreSessionUseCase(loginRepository),
        StartPollAsHostUseCase(repository),
        SubmitRatingsUseCase(repository),
        ObservePollStateUseCase(repository),
        EndPollUseCase(repository),
        ResetAllRatingsAsHostUseCase(repository),
        HasUserVotedUseCase(repository),
        IsCurrentUserHostUseCase(repository),
    ).also { viewModels.put("poll", it) }

    private class FakeLoginRepository : LoginRepository {
        var failRestore = false

        override suspend fun restoreSession(): Result<LoginSession?> = if (failRestore) {
            Result.failure(IllegalStateException("Session unavailable"))
        } else {
            Result.success(LoginSessionStore.currentSession?.let { LoginSession(it.playerName, it.isHost, it.clubKey) })
        }

        override suspend fun login(
            playerName: String,
            password: String,
        ): Result<LoginSession> = error("Unexpected login")
        override suspend fun logout(): Result<Unit> = error("Unexpected logout")
    }

    private class FakePollRepository : PollRepository {
        val poll = MutableStateFlow(Result.success(PollSession(false, 0L, "", emptyList())))
        var observationGate: CompletableDeferred<Unit>? = null
        var hostCheck: suspend () -> Result<Boolean> = {
            Result.success(PlayerDirectory.isHost(LoginSessionStore.currentPlayerName))
        }
        var start: suspend () -> Result<Long> = { Result.success(1L) }
        var startCalls = 0
        val startDurations = mutableListOf<Long>()

        override suspend fun isCurrentUserHost(): Result<Boolean> = hostCheck()
        override fun observePollState() = if (observationGate == null) {
            poll
        } else {
            flow {
                observationGate?.await()
                emitAll(poll)
            }
        }
        override suspend fun hasUserVoted(): Result<Boolean> = Result.success(false)
        override suspend fun startPollAsHost(
            durationMs: Long,
            selectedParticipants: List<String>,
        ): Result<Long> {
            startCalls++
            startDurations += durationMs
            return start()
        }
        override suspend fun submitRatings(ratingsMap: Map<String, Int>): Result<Unit> = error("Unexpected submit")
        override suspend fun endPoll(): Result<Unit> = error("Unexpected end")
        override suspend fun resetAllRatingsAsHost(): Result<Unit> = error("Unexpected reset")
        override suspend fun loadCurrentPollSummary(): Result<List<PlayerSummary>> = error("Unexpected summary")
        override suspend fun loadPlayerRatings(playerName: String): Result<List<PlayerRatingEntry>> = error("Unexpected ratings")
    }
}
