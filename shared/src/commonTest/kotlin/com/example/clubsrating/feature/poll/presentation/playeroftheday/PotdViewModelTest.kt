package com.example.clubsrating.feature.poll.presentation.playeroftheday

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
import com.example.clubsrating.feature.poll.UnusedPotdRepository
import com.example.clubsrating.feature.poll.domain.model.PotdSession
import com.example.clubsrating.feature.poll.domain.model.VotingEndOption
import com.example.clubsrating.feature.poll.domain.repository.PotdRepository
import com.example.clubsrating.feature.poll.domain.usecase.potd.EndPotdAsHostUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.HasUserVotedPotdUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.IsCurrentUserHostPotdUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.ObservePotdStateUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.StartPotdAsHostUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.SubmitPotdVoteUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PotdViewModelTest {
    private val originalClub = ActiveClub.current
    private val originalSession = LoginSessionStore.currentSession
    private val club = ClubDefinition("potd_viewmodel_test", "654", "common-gen5", "Example United")
    private val store = ViewModelStore()
    private val repository = FakePotdRepository()
    private var sessionGate: CompletableDeferred<Unit>? = null

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        ActiveClub.setCurrent(club)
        LoginSessionStore.currentSession = com.example.clubsrating.auth.LoginSession("Alex", true, club.key)
        PlayerDirectory.syncPlayersFromServer(club.key, listOf("Alex", "Sam", "Kim"))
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
        send(viewModel, PotdEvent.RefreshRegisteredPlayers)

        assertEquals(listOf("Alex", "Sam"), viewModel.state.registeredPlayers)
    }

    private fun TestScope.viewModel(): PotdViewModel {
        val login = object : LoginRepository {
            override suspend fun restoreSession(): Result<LoginSession?> {
                sessionGate?.await()
                return Result.success(LoginSession("Alex", true, club.key))
            }
        }
        return PotdViewModel(
            RestoreSessionUseCase(login),
            StartPotdAsHostUseCase(repository),
            SubmitPotdVoteUseCase(repository),
            ObservePotdStateUseCase(repository),
            EndPotdAsHostUseCase(repository),
            HasUserVotedPotdUseCase(repository),
            IsCurrentUserHostPotdUseCase(repository),
            { PlayerDirectory.syncRegisteredPlayers(club.key, serverMembers) },
        ).also {
            store.put("potd", it)
            advanceUntilIdle()
        }
    }

    private fun TestScope.send(
        viewModel: PotdViewModel,
        event: PotdEvent,
    ) {
        viewModel.onEvent(event)
        advanceUntilIdle()
    }

    private fun TestScope.startRound(
        participants: List<String> = listOf("Alex", "Sam", "Kim"),
        creator: String? = null,
    ) {
        repository.session.value = Result.success(PotdSession(true, 0L, "round1", participants, creator))
        advanceUntilIdle()
    }

    // region participants

    @Test
    fun theWholeRosterIsSelectedAtFirst() = runTest {
        assertEquals(listOf("Alex", "Sam", "Kim"), viewModel().state.selectedParticipants)
    }

    @Test
    fun aParticipantCanBeDeselectedAndComesBackInRosterOrder() = runTest {
        val viewModel = viewModel()
        send(viewModel, PotdEvent.ToggleParticipantSelection("Sam"))
        assertEquals(listOf("Alex", "Kim"), viewModel.state.selectedParticipants)

        send(viewModel, PotdEvent.ToggleParticipantSelection("Sam"))
        assertEquals(listOf("Alex", "Sam", "Kim"), viewModel.state.selectedParticipants)
    }

    @Test
    fun someoneOutsideTheRosterCannotBeSelected() = runTest {
        val viewModel = viewModel()
        send(viewModel, PotdEvent.ToggleParticipantSelection("Stranger"))
        assertFalse("Stranger" in viewModel.state.selectedParticipants)
    }

    @Test
    fun theSelectionCanBeClearedAndFilledAgain() = runTest {
        val viewModel = viewModel()
        send(viewModel, PotdEvent.ClearParticipantSelection)
        assertTrue(viewModel.state.selectedParticipants.isEmpty())

        send(viewModel, PotdEvent.SelectAllParticipants)
        assertEquals(listOf("Alex", "Sam", "Kim"), viewModel.state.selectedParticipants)
    }

    @Test
    fun aMemberCannotChangeTheParticipants() = runTest {
        repository.host = Result.success(false)
        val viewModel = viewModel()
        send(viewModel, PotdEvent.ClearParticipantSelection)
        send(viewModel, PotdEvent.ToggleParticipantSelection("Sam"))
        assertEquals(listOf("Alex", "Sam", "Kim"), viewModel.state.selectedParticipants)
    }

    @Test
    fun participantsAreLockedWhileARoundIsRunning() = runTest {
        val viewModel = viewModel()
        startRound()
        send(viewModel, PotdEvent.ClearParticipantSelection)
        assertEquals(listOf("Alex", "Sam", "Kim"), viewModel.state.selectedParticipants)
    }

    @Test
    fun theEndOptionCanBeChangedAndReset() = runTest {
        val viewModel = viewModel()
        val other = VotingEndOption.entries.first { it != VotingEndOption.AFTER_FIVE_MINUTES }

        send(viewModel, PotdEvent.SelectEndOption(other))
        assertEquals(other, viewModel.state.endOption)

        send(viewModel, PotdEvent.ResetEndOption)
        assertEquals(VotingEndOption.AFTER_FIVE_MINUTES, viewModel.state.endOption)
    }

    @Test
    fun aMemberCannotChangeTheEndOption() = runTest {
        repository.host = Result.success(false)
        val viewModel = viewModel()
        val other = VotingEndOption.entries.first { it != VotingEndOption.AFTER_FIVE_MINUTES }
        send(viewModel, PotdEvent.SelectEndOption(other))
        assertEquals(VotingEndOption.AFTER_FIVE_MINUTES, viewModel.state.endOption)
    }

    // endregion
    // region host actions

    @Test
    fun aFailedHostLookupTreatsTheUserAsMember() = runTest {
        repository.host = Result.failure(IllegalStateException("offline"))
        val viewModel = viewModel()
        assertTrue(viewModel.state.isHostStatusResolved)
        assertFalse(viewModel.state.isCurrentUserHost)
    }

    @Test
    fun theHostStartsARoundWithTheSelectedParticipants() = runTest {
        val viewModel = viewModel()
        send(viewModel, PotdEvent.ToggleParticipantSelection("Kim"))

        send(viewModel, PotdEvent.StartPotdAsHost)

        assertEquals(listOf(listOf("Alex", "Sam")), repository.startedWith)
        assertEquals(PotdActionState.Success(PotdAction.START_POTD), viewModel.state.actionState)
    }

    @Test
    fun aRoundNeedsAtLeastTwoParticipantsAndThatIsNotASheetError() = runTest {
        val viewModel = viewModel()
        send(viewModel, PotdEvent.ClearParticipantSelection)
        send(viewModel, PotdEvent.ToggleParticipantSelection("Sam"))

        send(viewModel, PotdEvent.StartPotdAsHost)

        assertTrue(repository.startedWith.isEmpty())
        assertEquals(PotdActionState.Failure(PotdAction.START_POTD), viewModel.state.actionState)
        assertNull(viewModel.state.failedAction)
    }

    @Test
    fun aMemberCannotStartARound() = runTest {
        repository.host = Result.success(false)
        val viewModel = viewModel()

        send(viewModel, PotdEvent.StartPotdAsHost)

        assertTrue(repository.startedWith.isEmpty())
        assertEquals(AppError.NO_PERMISSION, viewModel.state.failedAction?.failure?.error)
    }

    @Test
    fun aStartThatFailsIsReportedWithItsReason() = runTest {
        repository.startResult = Result.failure(AppFailureException(AppError.NO_INTERNET, "offline"))
        val viewModel = viewModel()

        send(viewModel, PotdEvent.StartPotdAsHost)

        assertEquals(PotdAction.START_POTD, viewModel.state.failedAction?.action)
        assertEquals(AppError.NO_INTERNET, viewModel.state.failedAction?.failure?.error)
    }

    @Test
    fun theSameFailureTwiceIsTwoDifferentReports() = runTest {
        repository.startResult = Result.failure(AppFailureException(AppError.NO_INTERNET, "offline"))
        val viewModel = viewModel()

        send(viewModel, PotdEvent.StartPotdAsHost)
        val first = viewModel.state.failedAction
        send(viewModel, PotdEvent.StartPotdAsHost)

        assertNotEquals(first, viewModel.state.failedAction)
    }

    @Test
    fun dismissingRemovesTheReport() = runTest {
        repository.startResult = Result.failure(IllegalStateException("broken"))
        val viewModel = viewModel()
        send(viewModel, PotdEvent.StartPotdAsHost)

        send(viewModel, PotdEvent.DismissActionError)

        assertNull(viewModel.state.failedAction)
    }

    @Test
    fun aNewAttemptThatSucceedsRemovesTheOldReport() = runTest {
        repository.startResult = Result.failure(IllegalStateException("broken"))
        val viewModel = viewModel()
        send(viewModel, PotdEvent.StartPotdAsHost)

        repository.startResult = Result.success(1L)
        send(viewModel, PotdEvent.StartPotdAsHost)

        assertNull(viewModel.state.failedAction)
    }

    @Test
    fun theHostEndsARound() = runTest {
        val viewModel = viewModel()
        send(viewModel, PotdEvent.EndPotdAsHost)
        assertEquals(1, repository.ended)
        assertEquals(PotdActionState.Success(PotdAction.END_POTD), viewModel.state.actionState)
    }

    @Test
    fun aMemberCannotEndARound() = runTest {
        repository.host = Result.success(false)
        val viewModel = viewModel()
        send(viewModel, PotdEvent.EndPotdAsHost)
        assertEquals(0, repository.ended)
        assertEquals(AppError.NO_PERMISSION, viewModel.state.failedAction?.failure?.error)
    }

    @Test
    fun anEndThatFailsIsReported() = runTest {
        repository.endResult = Result.failure(AppFailureException(AppError.TIMEOUT, "slow"))
        val viewModel = viewModel()
        send(viewModel, PotdEvent.EndPotdAsHost)
        assertEquals(PotdAction.END_POTD, viewModel.state.failedAction?.action)
        assertEquals(AppError.TIMEOUT, viewModel.state.failedAction?.failure?.error)
    }

    @Test
    fun consumingTheActionStateMakesItIdle() = runTest {
        val viewModel = viewModel()
        send(viewModel, PotdEvent.EndPotdAsHost)
        send(viewModel, PotdEvent.ConsumeActionState)
        assertEquals(PotdActionState.Idle, viewModel.state.actionState)
    }

    // endregion
    // region observing the round

    @Test
    fun aRunningRoundIsShownWithoutOneselfAsCandidate() = runTest {
        val viewModel = viewModel()
        startRound()
        assertTrue(viewModel.state.isVotingActive)
        assertEquals(listOf("Sam", "Kim"), viewModel.state.voteCandidates)
    }

    @Test
    fun oneselfIsNoCandidateEvenIfTheRoundArrivesBeforeTheSession() = runTest {
        sessionGate = CompletableDeferred()
        val viewModel = viewModel()
        startRound()

        sessionGate?.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf("Sam", "Kim"), viewModel.state.voteCandidates)
    }

    @Test
    fun anEndedRoundIsNotActive() = runTest {
        val viewModel = viewModel()
        startRound()
        repository.session.value = Result.success(PotdSession(false, 0L, "round1", listOf("Alex", "Sam")))
        advanceUntilIdle()
        assertFalse(viewModel.state.isVotingActive)
        assertEquals(0L, viewModel.state.potdEndTimeMs)
    }

    @Test
    fun aRoundWhoseTimeIsUpIsNotActive() = runTest {
        val viewModel = viewModel()
        repository.session.value = Result.success(PotdSession(true, 1L, "old", listOf("Alex", "Sam")))
        advanceUntilIdle()
        assertFalse(viewModel.state.isVotingActive)
    }

    @Test
    fun anEarlierVoteIsRecognised() = runTest {
        repository.hasVoted = Result.success(true)
        val viewModel = viewModel()
        startRound()
        assertTrue(viewModel.state.hasUserVoted)
        assertTrue(viewModel.state.isVoteStatusResolved)
    }

    @Test
    fun aListenerThatFailsIsReported() = runTest {
        val viewModel = viewModel()
        repository.session.value = Result.failure(AppFailureException(AppError.NO_PERMISSION, "denied"))
        advanceUntilIdle()
        assertEquals(PotdAction.OBSERVE_POTD, viewModel.state.failedAction?.action)
        assertEquals(AppError.NO_PERMISSION, viewModel.state.failedAction?.failure?.error)
    }

    // endregion
    // region voting

    @Test
    fun aCandidateCanBeSelected() = runTest {
        val viewModel = viewModel()
        startRound()
        send(viewModel, PotdEvent.SelectCandidate("Sam"))
        assertEquals("Sam", viewModel.state.selectedCandidate)
        assertTrue(viewModel.state.canSubmitVote)
    }

    @Test
    fun oneselfCannotBeSelected() = runTest {
        val viewModel = viewModel()
        startRound()
        send(viewModel, PotdEvent.SelectCandidate("Alex"))
        assertNull(viewModel.state.selectedCandidate)
    }

    @Test
    fun nobodyCanBeSelectedWithoutARunningRound() = runTest {
        val viewModel = viewModel()
        send(viewModel, PotdEvent.SelectCandidate("Sam"))
        assertNull(viewModel.state.selectedCandidate)
    }

    @Test
    fun someoneWhoIsNotPartOfTheRoundCannotSelect() = runTest {
        val viewModel = viewModel()
        startRound(participants = listOf("Sam", "Kim"))
        send(viewModel, PotdEvent.SelectCandidate("Sam"))
        assertNull(viewModel.state.selectedCandidate)
    }

    @Test
    fun nobodyCanBeSelectedAfterVoting() = runTest {
        repository.hasVoted = Result.success(true)
        val viewModel = viewModel()
        startRound()
        send(viewModel, PotdEvent.SelectCandidate("Sam"))
        assertNull(viewModel.state.selectedCandidate)
    }

    @Test
    fun anotherSnapshotOfTheSameRoundKeepsTheSelectedCandidate() = runTest {
        val viewModel = viewModel()
        startRound()
        send(viewModel, PotdEvent.SelectCandidate("Sam"))

        startRound(creator = "Kim")

        assertEquals("Sam", viewModel.state.selectedCandidate)
    }

    @Test
    fun aNewRoundStartsWithoutASelection() = runTest {
        val viewModel = viewModel()
        startRound()
        send(viewModel, PotdEvent.SelectCandidate("Sam"))

        repository.session.value = Result.success(PotdSession(true, 0L, "round2", listOf("Alex", "Sam", "Kim")))
        advanceUntilIdle()

        assertNull(viewModel.state.selectedCandidate)
    }

    @Test
    fun aCandidateWhoLeavesTheRoundIsDeselected() = runTest {
        val viewModel = viewModel()
        startRound()
        send(viewModel, PotdEvent.SelectCandidate("Sam"))

        startRound(participants = listOf("Alex", "Kim"))

        assertNull(viewModel.state.selectedCandidate)
    }

    @Test
    fun aVoteIsSentForTheSelectedCandidate() = runTest {
        val viewModel = viewModel()
        startRound()
        send(viewModel, PotdEvent.SelectCandidate("Sam"))

        send(viewModel, PotdEvent.SubmitVote)

        assertEquals(listOf("Sam"), repository.votes)
        assertTrue(viewModel.state.hasUserVoted)
        assertFalse(viewModel.state.canSubmitVote)
    }

    @Test
    fun votingWithoutACandidateSendsNothingAndIsNotASheetError() = runTest {
        val viewModel = viewModel()
        startRound()
        send(viewModel, PotdEvent.SubmitVote)
        assertTrue(repository.votes.isEmpty())
        assertNull(viewModel.state.failedAction)
    }

    @Test
    fun aSecondVoteIsNotSent() = runTest {
        val viewModel = viewModel()
        startRound()
        send(viewModel, PotdEvent.SelectCandidate("Sam"))
        send(viewModel, PotdEvent.SubmitVote)
        send(viewModel, PotdEvent.SubmitVote)
        assertEquals(listOf("Sam"), repository.votes)
    }

    @Test
    fun aVoteThatFailsDoesNotCountAsVoted() = runTest {
        repository.voteResult = Result.failure(AppFailureException(AppError.SERVER_UNAVAILABLE, "down"))
        val viewModel = viewModel()
        startRound()
        send(viewModel, PotdEvent.SelectCandidate("Sam"))

        send(viewModel, PotdEvent.SubmitVote)

        assertFalse(viewModel.state.hasUserVoted)
        assertEquals(AppError.SERVER_UNAVAILABLE, viewModel.state.failedAction?.failure?.error)
    }

    @Test
    fun aVoteThatIsOnlyQueuedIsReportedAsPending() = runTest {
        repository.voteResult = Result.failure(AppFailureException(AppError.SEND_PENDING, "queued"))
        val viewModel = viewModel()
        startRound()
        send(viewModel, PotdEvent.SelectCandidate("Sam"))

        send(viewModel, PotdEvent.SubmitVote)

        assertFalse(viewModel.state.hasUserVoted)
        assertEquals(AppError.SEND_PENDING, viewModel.state.failedAction?.failure?.error)
    }

    // endregion

    private class FakePotdRepository : PotdRepository by UnusedPotdRepository {
        // Nothing is emitted until a test sets a session: a stored round brings its own participants.
        val session = MutableStateFlow<Result<PotdSession>?>(null)
        var host: Result<Boolean> = Result.success(true)
        var hasVoted: Result<Boolean> = Result.success(false)
        var startResult: Result<Long> = Result.success(1L)
        var endResult: Result<Unit> = Result.success(Unit)
        var voteResult: Result<Unit> = Result.success(Unit)
        val startedWith = mutableListOf<List<String>>()
        val votes = mutableListOf<String>()
        var ended = 0

        override fun observePotdState() = session.filterNotNull()

        override suspend fun isCurrentUserHost() = host

        override suspend fun hasUserVoted() = hasVoted

        override suspend fun startPotdAsHost(
            durationMs: Long,
            selectedParticipants: List<String>,
        ): Result<Long> {
            if (startResult.isSuccess) startedWith += selectedParticipants
            return startResult
        }

        override suspend fun endPotdAsHost(): Result<Unit> {
            if (endResult.isSuccess) ended++
            return endResult
        }

        override suspend fun submitVote(selectedPlayerName: String): Result<Unit> {
            if (voteResult.isSuccess) votes += selectedPlayerName
            return voteResult
        }
    }
}
