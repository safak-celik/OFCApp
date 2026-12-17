package com.example.clubsrating.feature.guidedtour.presentation

import com.example.clubsrating.feature.guidedtour.domain.GuidedTour
import com.example.clubsrating.feature.guidedtour.domain.GuidedTourRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GuidedTourViewModelTest {
    private val repository = FakeGuidedTourRepository()
    private val viewModel = GuidedTourViewModel(repository)
    private val step get() = viewModel.state.step

    @Test
    fun aHostWhoHasNotSeenTheTourIsWelcomed() {
        viewModel.onEvent(GuidedTourEvent.Offer(GuidedTour.HOST))
        assertEquals(HostTourStep.WELCOME, step)
    }

    @Test
    fun nothingIsOfferedOnceTheRepositorySaysSo() {
        repository.offer = false
        viewModel.onEvent(GuidedTourEvent.Offer(GuidedTour.HOST))
        assertNull(step)
    }

    @Test
    fun aRepeatedOfferDoesNotRestartARunningTour() {
        viewModel.onEvent(GuidedTourEvent.Replay(GuidedTour.HOST))
        viewModel.onEvent(GuidedTourEvent.Next)
        viewModel.onEvent(GuidedTourEvent.Offer(GuidedTour.HOST))
        assertEquals(HostTourStep.OPEN_INVITATIONS, step)
    }

    @Test
    fun theStepsAreShownInOrderAndFinishingCompletesTheTour() {
        viewModel.onEvent(GuidedTourEvent.Offer(GuidedTour.HOST))
        HostTourStep.entries.forEach { expected ->
            assertEquals(expected, step)
            assertFalse(repository.completed)
            viewModel.onEvent(GuidedTourEvent.Next)
        }
        assertNull(step)
        assertTrue(repository.completed)
    }

    @Test
    fun skippingCompletesTheTour() {
        viewModel.onEvent(GuidedTourEvent.Replay(GuidedTour.HOST))
        viewModel.onEvent(GuidedTourEvent.Skip)
        assertNull(step)
        assertTrue(repository.completed)
    }

    @Test
    fun postponingDoesNotCompleteTheTour() {
        viewModel.onEvent(GuidedTourEvent.Offer(GuidedTour.HOST))
        viewModel.onEvent(GuidedTourEvent.Postpone)
        assertNull(step)
        assertFalse(repository.completed)
        assertTrue(repository.postponed)
    }

    @Test
    fun replayStartsWithTheFirstRealStepEvenAfterCompletion() {
        repository.offer = false
        viewModel.onEvent(GuidedTourEvent.Replay(GuidedTour.HOST))
        assertEquals(HostTourStep.OPEN_SETTINGS, step)
    }

    @Test
    fun goingBackStopsAtTheFirstRealStep() {
        viewModel.onEvent(GuidedTourEvent.Replay(GuidedTour.HOST))
        viewModel.onEvent(GuidedTourEvent.Next)
        viewModel.onEvent(GuidedTourEvent.Previous)
        assertEquals(HostTourStep.OPEN_SETTINGS, step)
        viewModel.onEvent(GuidedTourEvent.Previous)
        assertEquals(HostTourStep.OPEN_SETTINGS, step)
    }

    @Test
    fun eventsWithoutARunningTourChangeNothing() {
        listOf(GuidedTourEvent.Next, GuidedTourEvent.Previous, GuidedTourEvent.Skip, GuidedTourEvent.Postpone).forEach(viewModel::onEvent)
        assertNull(step)
        assertFalse(repository.completed)
        assertFalse(repository.postponed)
    }

    @Test
    fun thePlayerTourRunsFromItsWelcomeToTheSettingsButton() {
        viewModel.onEvent(GuidedTourEvent.Offer(GuidedTour.PLAYER))
        PlayerTourStep.entries.forEach { expected ->
            assertEquals(expected, step)
            viewModel.onEvent(GuidedTourEvent.Next)
        }
        assertNull(step)
        assertEquals(listOf(GuidedTour.PLAYER), repository.completedTours)
    }

    @Test
    fun skippingThePlayerTourLeavesTheHostTourOpen() {
        viewModel.onEvent(GuidedTourEvent.Replay(GuidedTour.PLAYER))
        viewModel.onEvent(GuidedTourEvent.Skip)
        assertEquals(listOf(GuidedTour.PLAYER), repository.completedTours)
    }

    @Test
    fun postponingThePlayerTourOnlyPostponesThatTour() {
        viewModel.onEvent(GuidedTourEvent.Offer(GuidedTour.PLAYER))
        viewModel.onEvent(GuidedTourEvent.Postpone)
        assertEquals(listOf(GuidedTour.PLAYER), repository.postponedTours)
    }

    @Test
    fun replayingThePlayerTourStartsAtTheHomeTabAndDoesNotGoBackToTheWelcome() {
        viewModel.onEvent(GuidedTourEvent.Replay(GuidedTour.PLAYER))
        assertEquals(PlayerTourStep.HOME, step)
        viewModel.onEvent(GuidedTourEvent.Previous)
        assertEquals(PlayerTourStep.HOME, step)
    }

    private class FakeGuidedTourRepository : GuidedTourRepository {
        var offer = true
        val completedTours = mutableListOf<GuidedTour>()
        val postponedTours = mutableListOf<GuidedTour>()
        val completed get() = completedTours.isNotEmpty()
        val postponed get() = postponedTours.isNotEmpty()

        override fun shouldOffer(tour: GuidedTour): Boolean = offer

        override fun markCompleted(tour: GuidedTour) {
            completedTours += tour
        }

        override fun postpone(tour: GuidedTour) {
            postponedTours += tour
        }
    }
}
