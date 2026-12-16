package com.example.clubsrating.feature.team.presentation.registration

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.ViewModelStore
import com.example.clubsrating.analytics.AnalyticsRecorder
import com.example.clubsrating.analytics.AuthAnalyticsEvent
import com.example.clubsrating.analytics.TeamAnalyticsEvent
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.AppFailureException
import com.example.clubsrating.feature.team.domain.registration.RegistrationQuota
import com.example.clubsrating.feature.team.domain.registration.TeamRegistrationException
import com.example.clubsrating.feature.team.presentation.FakeActiveTeamRepository
import com.example.clubsrating.feature.team.presentation.FakeEaClubDirectory
import com.example.clubsrating.feature.team.presentation.FakeTeamRegistrationRepository
import com.example.clubsrating.feature.team.presentation.TEAM_ID
import com.example.clubsrating.feature.team.presentation.eaClub
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TeamRegistrationViewModelTest {
    private val store = ViewModelStore()
    private val directory = FakeEaClubDirectory()
    private val repository = FakeTeamRegistrationRepository()
    private val activeTeam = FakeActiveTeamRepository()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        store.clear()
        Snapshot.sendApplyNotifications()
        Dispatchers.resetMain()
    }

    @Test
    fun aRegistrationWithoutConnectionIsReportedWithThatReason() = runTest {
        repository.registerResult = Result.failure(AppFailureException(AppError.NO_INTERNET, "offline"))
        val vm = confirmed()
        vm.onEvent(TeamRegistrationEvent.Submit)
        advanceUntilIdle()
        assertEquals(TeamRegistrationMessage.ERROR, vm.state.message)
        assertEquals(AppError.NO_INTERNET, vm.state.failure?.error)
        assertFalse(vm.state.isBusy)
    }

    @Test
    fun dismissingARegistrationErrorStaysOnTheConfirmation() = runTest {
        repository.registerResult = Result.failure(IllegalStateException("broken"))
        val vm = confirmed()
        vm.onEvent(TeamRegistrationEvent.Submit)
        advanceUntilIdle()

        vm.onEvent(TeamRegistrationEvent.DismissError)

        assertNull(vm.state.message)
        assertNull(vm.state.failure)
        assertEquals(TeamRegistrationStep.CONFIRM, vm.state.step)
    }

    @Test
    fun shortQueriesDoNotSearch() = runTest {
        val vm = viewModel()
        vm.onEvent(TeamRegistrationEvent.QueryChanged("Pr"))
        advanceUntilIdle()
        assertTrue(directory.queries.isEmpty())
        assertTrue(vm.state.results.isEmpty())
    }

    @Test
    fun searchWaitsUntilTypingPausesAndUsesTheLatestQuery() = runTest {
        val vm = viewModel()
        vm.onEvent(TeamRegistrationEvent.QueryChanged("Pro"))
        vm.onEvent(TeamRegistrationEvent.QueryChanged("Pro C "))
        advanceUntilIdle()

        assertEquals(listOf("Pro C"), directory.queries)
        assertEquals(listOf(eaClub), vm.state.results)
        assertFalse(vm.state.isSearching)
    }

    @Test
    fun emptyOrFailedSearchIsExplained() = runTest {
        directory.clubs = Result.success(emptyList())
        val vm = viewModel()
        vm.onEvent(TeamRegistrationEvent.QueryChanged("Nobody"))
        advanceUntilIdle()
        assertEquals(TeamRegistrationMessage.NO_RESULTS, vm.state.message)

        directory.clubs = Result.failure(IllegalStateException("EA down"))
        vm.onEvent(TeamRegistrationEvent.QueryChanged("Nobody FC"))
        advanceUntilIdle()
        assertEquals(TeamRegistrationMessage.SEARCH_FAILED, vm.state.message)
    }

    @Test
    fun selectedClubOffersItsPlayersSortedWithoutDuplicates() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            val vm = withSelectedClub()
            assertEquals(TeamRegistrationStep.PLAYER, vm.state.step)
            assertEquals(listOf("Alex", "Kim", "Sam"), vm.state.players)
            assertEquals(listOf(TeamAnalyticsEvent.REGISTRATION_CLUB_SELECTED.value), recorder.events.map { it.first })
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun withoutEaPlayersTheNameCanBeTypedManually() = runTest {
        directory.players = Result.failure(IllegalStateException("EA 403"))
        val vm = withSelectedClub()
        assertEquals(TeamRegistrationMessage.PLAYERS_UNAVAILABLE, vm.state.message)

        vm.onEvent(TeamRegistrationEvent.Continue)
        assertEquals(TeamRegistrationStep.PLAYER, vm.state.step)
        vm.onEvent(TeamRegistrationEvent.PlayerNameChanged("Alex"))
        vm.onEvent(TeamRegistrationEvent.Continue)
        assertEquals(TeamRegistrationStep.CONFIRM, vm.state.step)
    }

    @Test
    fun aTakenClubLeadsStraightToTheConflictReport() = runTest {
        repository.availabilityResult = Result.success(false)
        val vm = withSelectedClub()

        assertTrue(vm.state.isClubTaken)
        assertEquals(TeamRegistrationStep.PLAYER, vm.state.step)

        vm.onEvent(TeamRegistrationEvent.OpenDispute)
        assertEquals(TeamRegistrationStep.DISPUTE, vm.state.step)
        // Back returns to the club, not to a confirmation the user never saw.
        vm.onEvent(TeamRegistrationEvent.Back)
        assertEquals(TeamRegistrationStep.PLAYER, vm.state.step)
        vm.onEvent(TeamRegistrationEvent.Back)
        assertEquals(TeamRegistrationStep.SEARCH, vm.state.step)

        // Picking another club starts from a clean slate.
        repository.availabilityResult = Result.success(true)
        vm.onEvent(TeamRegistrationEvent.SelectClub(eaClub))
        advanceUntilIdle()
        assertFalse(vm.state.isClubTaken)
    }

    @Test
    fun aFailedAvailabilityCheckDoesNotBlockTheRegistration() = runTest {
        repository.availabilityResult = Result.failure(IllegalStateException("offline"))
        val vm = withSelectedClub()
        assertFalse(vm.state.isClubTaken)
        assertEquals(TeamRegistrationStep.PLAYER, vm.state.step)
    }

    @Test
    fun theRemainingPlacesAreKnownBeforeTheWizardStarts() = runTest {
        repository.quotaResult = Result.success(RegistrationQuota(used = 1, max = 2))
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(RegistrationQuota(used = 1, max = 2), vm.state.quota)
        assertEquals(1, vm.state.quota?.remaining)
        assertFalse(vm.state.quota?.isFull ?: true)

        // After a registration the numbers are read again.
        repository.quotaResult = Result.success(RegistrationQuota(used = 2, max = 2))
        vm.onEvent(TeamRegistrationEvent.Reset)
        advanceUntilIdle()
        assertTrue(vm.state.quota?.isFull == true)
    }

    @Test
    fun anUnknownQuotaDoesNotBlockTheRegistration() = runTest {
        repository.quotaResult = Result.failure(IllegalStateException("offline"))
        val vm = viewModel()
        advanceUntilIdle()
        assertNull(vm.state.quota)
        vm.onEvent(TeamRegistrationEvent.QueryChanged("pro"))
        assertEquals("pro", vm.state.query)
    }

    @Test
    fun openingTheRegisteredTeamSelectsItAndFinishesTheRegistration() = runTest {
        val vm = confirmed()
        vm.onEvent(TeamRegistrationEvent.Submit)
        advanceUntilIdle()

        vm.onEvent(TeamRegistrationEvent.OpenTeam)
        advanceUntilIdle()

        assertEquals(listOf(TEAM_ID), activeTeam.selected)
        assertEquals(TEAM_ID, activeTeam.activeTeam.value?.teamId)
        assertTrue(vm.state.isFinishRequested)
        assertFalse(vm.state.isBusy)

        vm.onEvent(TeamRegistrationEvent.ConsumeFinish)
        assertFalse(vm.state.isFinishRequested)
    }

    @Test
    fun theRegistrationFinishesEvenWhenOpeningTheTeamFails() = runTest {
        activeTeam.selectFailure = IllegalStateException("offline")
        val vm = confirmed()
        vm.onEvent(TeamRegistrationEvent.Submit)
        advanceUntilIdle()

        vm.onEvent(TeamRegistrationEvent.OpenTeam)
        advanceUntilIdle()

        assertNull(activeTeam.activeTeam.value)
        assertTrue(vm.state.isFinishRequested)
    }

    @Test
    fun confirmedRegistrationMakesTheAccountHostAndIsTracked() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            val vm = confirmed()
            vm.onEvent(TeamRegistrationEvent.Submit)
            advanceUntilIdle()

            assertEquals(TeamRegistrationStep.DONE, vm.state.step)
            assertEquals(TEAM_ID, vm.state.registeredTeam?.teamId)
            assertEquals(listOf(eaClub to "Alex"), repository.registrations)
            assertEquals(
                listOf(AuthAnalyticsEvent.REGISTER_SUBMIT_CLICKED.value, AuthAnalyticsEvent.REGISTER_SUCCEEDED.value),
                recorder.events.map { it.first }.takeLast(2),
            )
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun alreadyRegisteredClubCanBeDisputed() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            repository.registerResult = Result.failure(TeamRegistrationException.TeamAlreadyRegistered())
            val vm = confirmed()
            vm.onEvent(TeamRegistrationEvent.Submit)
            advanceUntilIdle()
            assertEquals(TeamRegistrationMessage.TEAM_TAKEN, vm.state.message)
            assertEquals(
                AuthAnalyticsEvent.REGISTER_FAILED.value to mapOf<String, Any>("reason" to "team_taken"),
                recorder.events.last(),
            )

            vm.onEvent(TeamRegistrationEvent.OpenDispute)
            vm.onEvent(TeamRegistrationEvent.DisputeMessageChanged("too short"))
            vm.onEvent(TeamRegistrationEvent.SendDispute)
            assertEquals(TeamRegistrationMessage.INVALID, vm.state.message)
            assertTrue(repository.disputes.isEmpty())

            vm.onEvent(TeamRegistrationEvent.DisputeMessageChanged("I am the captain of this club since 2023."))
            vm.onEvent(TeamRegistrationEvent.SendDispute)
            advanceUntilIdle()
            assertEquals(TeamRegistrationStep.DISPUTE_SENT, vm.state.step)
            assertEquals(1, repository.disputes.size)
            assertEquals(TeamAnalyticsEvent.DISPUTE_SENT.value, recorder.events.last().first)
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun backWalksThroughTheStepsAndRequestsLeavingOnTheFirstOne() = runTest {
        val vm = confirmed()
        vm.onEvent(TeamRegistrationEvent.Back)
        assertEquals(TeamRegistrationStep.PLAYER, vm.state.step)
        vm.onEvent(TeamRegistrationEvent.Back)
        assertEquals(TeamRegistrationStep.SEARCH, vm.state.step)
        assertFalse(vm.state.isExitRequested)

        vm.onEvent(TeamRegistrationEvent.Back)
        assertTrue(vm.state.isExitRequested)
        vm.onEvent(TeamRegistrationEvent.ConsumeExit)
        assertFalse(vm.state.isExitRequested)

        vm.onEvent(TeamRegistrationEvent.Reset)
        assertEquals(TeamRegistrationViewState(), vm.state)
    }

    private fun viewModel(): TeamRegistrationViewModel = TeamRegistrationViewModel(directory, repository, activeTeam).also {
        store.put("registration", it)
    }

    private fun TestScope.withSelectedClub(): TeamRegistrationViewModel {
        val vm = viewModel()
        vm.onEvent(TeamRegistrationEvent.SelectClub(eaClub))
        advanceUntilIdle()
        return vm
    }

    private fun TestScope.confirmed(): TeamRegistrationViewModel {
        val vm = withSelectedClub()
        vm.onEvent(TeamRegistrationEvent.PlayerNameChanged("Alex"))
        vm.onEvent(TeamRegistrationEvent.Continue)
        return vm
    }
}
