package com.example.clubsrating.feature.hosttour.presentation

import com.example.clubsrating.feature.hosttour.domain.HostTourRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HostTourViewModelTest {
    private val repository = FakeHostTourRepository()
    private val viewModel = HostTourViewModel(repository)
    private val step get() = viewModel.state.step

    @Test
    fun aHostWhoHasNotSeenTheTourIsWelcomed() {
        viewModel.onEvent(HostTourEvent.Offer)
        assertEquals(HostTourStep.WELCOME, step)
    }

    @Test
    fun nothingIsOfferedOnceTheRepositorySaysSo() {
        repository.offer = false
        viewModel.onEvent(HostTourEvent.Offer)
        assertNull(step)
    }

    @Test
    fun aRepeatedOfferDoesNotRestartARunningTour() {
        viewModel.onEvent(HostTourEvent.Replay)
        viewModel.onEvent(HostTourEvent.Next)
        viewModel.onEvent(HostTourEvent.Offer)
        assertEquals(HostTourStep.OPEN_INVITATIONS, step)
    }

    @Test
    fun theStepsAreShownInOrderAndFinishingCompletesTheTour() {
        viewModel.onEvent(HostTourEvent.Offer)
        HostTourStep.entries.forEach { expected ->
            assertEquals(expected, step)
            assertFalse(repository.completed)
            viewModel.onEvent(HostTourEvent.Next)
        }
        assertNull(step)
        assertTrue(repository.completed)
    }

    @Test
    fun skippingCompletesTheTour() {
        viewModel.onEvent(HostTourEvent.Replay)
        viewModel.onEvent(HostTourEvent.Skip)
        assertNull(step)
        assertTrue(repository.completed)
    }

    @Test
    fun postponingDoesNotCompleteTheTour() {
        viewModel.onEvent(HostTourEvent.Offer)
        viewModel.onEvent(HostTourEvent.Postpone)
        assertNull(step)
        assertFalse(repository.completed)
        assertTrue(repository.postponed)
    }

    @Test
    fun replayStartsWithTheFirstRealStepEvenAfterCompletion() {
        repository.offer = false
        viewModel.onEvent(HostTourEvent.Replay)
        assertEquals(HostTourStep.OPEN_SETTINGS, step)
    }

    @Test
    fun goingBackStopsAtTheFirstRealStep() {
        viewModel.onEvent(HostTourEvent.Replay)
        viewModel.onEvent(HostTourEvent.Next)
        viewModel.onEvent(HostTourEvent.Previous)
        assertEquals(HostTourStep.OPEN_SETTINGS, step)
        viewModel.onEvent(HostTourEvent.Previous)
        assertEquals(HostTourStep.OPEN_SETTINGS, step)
    }

    @Test
    fun eventsWithoutARunningTourChangeNothing() {
        listOf(HostTourEvent.Next, HostTourEvent.Previous, HostTourEvent.Skip, HostTourEvent.Postpone).forEach(viewModel::onEvent)
        assertNull(step)
        assertFalse(repository.completed)
        assertFalse(repository.postponed)
    }

    private class FakeHostTourRepository : HostTourRepository {
        var offer = true
        var completed = false
        var postponed = false

        override fun shouldOffer(): Boolean = offer

        override fun markCompleted() {
            completed = true
        }

        override fun postpone() {
            postponed = true
        }
    }
}
