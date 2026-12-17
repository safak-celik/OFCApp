package com.example.clubsrating.presentation.survey

import androidx.lifecycle.ViewModelStore
import com.example.clubsrating.analytics.AnalyticsRecorder
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.AppFailureException
import com.example.clubsrating.domain.model.auth.LoginSession
import com.example.clubsrating.domain.repository.LoginRepository
import com.example.clubsrating.domain.usecase.login.RestoreSessionUseCase
import com.example.clubsrating.feature.poll.data.repository.SettingsRatingDraftRepository
import com.example.clubsrating.feature.poll.domain.model.PlayerRatingEntry
import com.example.clubsrating.feature.poll.domain.model.PlayerSummary
import com.example.clubsrating.feature.poll.domain.model.PollSession
import com.example.clubsrating.feature.poll.domain.repository.PollRepository
import com.example.clubsrating.feature.poll.domain.repository.RatingDraftKey
import com.example.clubsrating.feature.poll.domain.usecase.poll.EndPollUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.HasUserVotedUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.IsCurrentUserHostUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.ObservePollStateUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.SubmitRatingsUseCase
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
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

@OptIn(ExperimentalCoroutinesApi::class)
class SurveyScreenViewModelTest {
    private val viewModels = ViewModelStore()
    private val repository = FakePollRepository()
    private val settings = MapSettings()
    private val drafts = SettingsRatingDraftRepository(settings)
    private val draftKey = RatingDraftKey(teamId = "test", pollId = "round1", playerName = "Alex")
    private lateinit var analytics: AnalyticsRecorder

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        analytics = AnalyticsRecorder()
    }

    @AfterTest
    fun tearDown() {
        viewModels.clear()
        analytics.restore()
        Dispatchers.resetMain()
    }

    @Test
    fun aFailedVoteStatusLookupDoesNotLockTheUserOut() = runTest {
        repository.hasVoted = Result.failure(IllegalStateException("offline"))
        val viewModel = createViewModel()
        advanceTimeBy(5_000)
        runCurrent()

        assertFalse(viewModel.state.hasUserVoted)
        assertFalse(viewModel.state.isVoteStatusResolved)

        repository.hasVoted = Result.success(false)
        advanceUntilIdle()

        assertFalse(viewModel.state.hasUserVoted)
        assertTrue(viewModel.state.isVoteStatusResolved)
    }

    @Test
    fun theRetriesStopWhenTheViewModelIsCleared() = runTest {
        repository.hasVoted = Result.failure(IllegalStateException("signed out"))
        createViewModel()
        advanceTimeBy(30_000)
        runCurrent()
        val lookupsBefore = repository.lookups
        assertTrue(lookupsBefore > 1)

        viewModels.clear()
        advanceTimeBy(600_000)
        runCurrent()

        assertEquals(lookupsBefore, repository.lookups)
    }

    @Test
    fun aFailedSubmitIsShownAndCanBeRetried() = runTest {
        repository.submitResult = Result.failure(IllegalStateException("offline"))
        val viewModel = readyToSubmit()

        viewModel.onEvent(SurveyScreenEvent.SubmitRatings)
        advanceUntilIdle()

        assertTrue(viewModel.state.hasSubmitFailed)
        assertTrue(viewModel.state.canSubmit)
        assertNull(viewModel.state.navigationTarget)

        repository.submitResult = Result.success(Unit)
        viewModel.onEvent(SurveyScreenEvent.SubmitRatings)
        advanceUntilIdle()

        assertFalse(viewModel.state.hasSubmitFailed)
        assertEquals(SurveyNavigationTarget.SUMMARY_SCREEN, viewModel.state.navigationTarget)
    }

    @Test
    fun theSameFailureTwiceIsReportedTwice() = runTest {
        repository.submitResult = Result.failure(AppFailureException(AppError.NO_INTERNET, "offline"))
        val viewModel = readyToSubmit()
        viewModel.onEvent(SurveyScreenEvent.SubmitRatings)
        advanceUntilIdle()
        val first = viewModel.state.submitFailure
        assertEquals(AppError.NO_INTERNET, first?.error)

        viewModel.onEvent(SurveyScreenEvent.DismissSubmitError)
        viewModel.onEvent(SurveyScreenEvent.SubmitRatings)
        advanceUntilIdle()

        assertEquals(AppError.NO_INTERNET, viewModel.state.submitFailure?.error)
        assertTrue(viewModel.state.submitFailure?.id != first?.id)
    }

    @Test
    fun aQueuedBallotIsNotTreatedAsSentAlthoughTheLocalCacheHasIt() = runTest {
        repository.submitResult = Result.failure(AppFailureException(AppError.SEND_PENDING, "queued"))
        val viewModel = readyToSubmit()
        repository.hasVoted = Result.success(true)

        viewModel.onEvent(SurveyScreenEvent.SubmitRatings)
        advanceUntilIdle()

        assertEquals(AppError.SEND_PENDING, viewModel.state.submitFailure?.error)
        assertNull(viewModel.state.navigationTarget)
    }

    @Test
    fun changingARatingClearsTheError() = runTest {
        repository.submitResult = Result.failure(IllegalStateException("offline"))
        val viewModel = readyToSubmit()
        viewModel.onEvent(SurveyScreenEvent.SubmitRatings)
        advanceUntilIdle()

        viewModel.onEvent(SurveyScreenEvent.OnRatingChanged("Sam", 4))

        assertFalse(viewModel.state.hasSubmitFailed)
    }

    @Test
    fun aBallotThatArrivedDespiteTheErrorCountsAsSent() = runTest {
        repository.submitResult = Result.failure(IllegalStateException("response lost"))
        val viewModel = readyToSubmit()
        repository.hasVoted = Result.success(true)

        viewModel.onEvent(SurveyScreenEvent.SubmitRatings)
        advanceUntilIdle()

        assertFalse(viewModel.state.hasSubmitFailed)
        assertTrue(viewModel.state.hasUserVoted)
        assertEquals(SurveyNavigationTarget.SUMMARY_SCREEN, viewModel.state.navigationTarget)
    }

    @Test
    fun ratingsAreStillThereWhenTheScreenIsOpenedAgain() = runTest {
        readyToSubmit()
        viewModels.clear()

        val reopened = createViewModel()
        advanceUntilIdle()

        assertEquals(mapOf("Sam" to 8), reopened.state.currentRatings)
        assertEquals(1, reopened.state.ratedCount)
    }

    @Test
    fun theDraftOfAnotherPollIsNotUsed() = runTest {
        drafts.save(draftKey.copy(pollId = "round0"), mapOf("Sam" to 3))
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertTrue(viewModel.state.currentRatings.isEmpty())
    }

    @Test
    fun theDraftOfAnotherTeamIsNotUsed() = runTest {
        drafts.save(draftKey.copy(teamId = "other"), mapOf("Sam" to 3))
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertTrue(viewModel.state.currentRatings.isEmpty())
    }

    @Test
    fun theDraftOfAnotherPlayerIsNotUsed() = runTest {
        drafts.save(draftKey.copy(playerName = "Kim"), mapOf("Sam" to 3))
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertTrue(viewModel.state.currentRatings.isEmpty())
    }

    @Test
    fun onlyRatingsOfCurrentParticipantsAreRestored() = runTest {
        drafts.save(draftKey, mapOf("Sam" to 6, "Gone" to 9, "Alex" to 10))
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(mapOf("Sam" to 6), viewModel.state.currentRatings)
    }

    @Test
    fun theDraftIsDeletedOnceTheBallotIsSent() = runTest {
        val viewModel = readyToSubmit()
        viewModel.onEvent(SurveyScreenEvent.SubmitRatings)
        advanceUntilIdle()

        assertTrue(drafts.load(draftKey).isEmpty())
    }

    @Test
    fun theDraftSurvivesAFailedSubmit() = runTest {
        repository.submitResult = Result.failure(IllegalStateException("offline"))
        val viewModel = readyToSubmit()
        viewModel.onEvent(SurveyScreenEvent.SubmitRatings)
        advanceUntilIdle()

        assertEquals(mapOf("Sam" to 8), drafts.load(draftKey))
    }

    @Test
    fun aQueuedBallotKeepsItsDraft() = runTest {
        repository.submitResult = Result.failure(AppFailureException(AppError.SEND_PENDING, "queued"))
        val viewModel = readyToSubmit()
        viewModel.onEvent(SurveyScreenEvent.SubmitRatings)
        advanceUntilIdle()

        assertEquals(mapOf("Sam" to 8), drafts.load(draftKey))
    }

    @Test
    fun anUnreadableDraftIsIgnored() {
        settings.putString("poll_rating_draft", "not json")
        assertTrue(drafts.load(draftKey).isEmpty())
    }

    private fun TestScope.readyToSubmit(): SurveyScreenViewModel {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onEvent(SurveyScreenEvent.OnRatingChanged("Sam", 8))
        assertTrue(viewModel.state.canSubmit)
        return viewModel
    }

    private fun createViewModel(): SurveyScreenViewModel = SurveyScreenViewModel(
        restoreSessionUseCase = RestoreSessionUseCase(
            object : LoginRepository {
                override suspend fun restoreSession() = Result.success<LoginSession?>(LoginSession("Alex", false, "test"))
            },
        ),
        submitRatingsUseCase = SubmitRatingsUseCase(repository),
        observePollStateUseCase = ObservePollStateUseCase(repository),
        endPollUseCase = EndPollUseCase(repository),
        hasUserVotedUseCase = HasUserVotedUseCase(repository),
        isCurrentUserHostUseCase = IsCurrentUserHostUseCase(repository),
        ratingDrafts = drafts,
    ).also { viewModels.put("survey", it) }

    private class FakePollRepository : PollRepository {
        var hasVoted: Result<Boolean> = Result.success(false)
        var lookups = 0
        var submitResult: Result<Unit> = Result.success(Unit)
        private val session = MutableStateFlow(
            PollSession(isActive = true, endTimeMs = 0L, pollId = "round1", selectedParticipants = listOf("Alex", "Sam"), creatorPlayerName = null),
        )

        override fun observePollState() = session.map { Result.success(it) }

        override suspend fun hasUserVoted(): Result<Boolean> {
            lookups++
            return hasVoted
        }

        override suspend fun submitRatings(ratingsMap: Map<String, Int>) = submitResult

        override suspend fun isCurrentUserHost() = Result.success(false)

        override suspend fun startPollAsHost(
            durationMs: Long,
            selectedParticipants: List<String>,
        ): Result<Long> = error("not used")

        override suspend fun endPoll(): Result<Unit> = error("not used")

        override suspend fun resetAllRatingsAsHost(): Result<Unit> = error("not used")

        override suspend fun loadCurrentPollSummary(): Result<List<PlayerSummary>> = error("not used")

        override suspend fun loadPlayerRatings(playerName: String): Result<List<PlayerRatingEntry>> = error("not used")
    }
}
