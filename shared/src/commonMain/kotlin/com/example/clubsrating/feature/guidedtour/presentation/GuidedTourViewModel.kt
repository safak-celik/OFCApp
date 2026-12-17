package com.example.clubsrating.feature.guidedtour.presentation

import com.example.clubsrating.base.BaseViewModel
import com.example.clubsrating.feature.guidedtour.domain.GuidedTourRepository

class GuidedTourViewModel(private val repository: GuidedTourRepository) :
    BaseViewModel<GuidedTourViewState, GuidedTourEvent>(initialState = GuidedTourViewState()) {
    override fun onEvent(event: GuidedTourEvent) {
        when (event) {
            is GuidedTourEvent.Offer -> if (state.step == null && repository.shouldOffer(event.tour)) show(event.tour.steps.first())
            // A replay skips the welcome step: the user has already said yes.
            is GuidedTourEvent.Replay -> show(event.tour.steps[1])
            GuidedTourEvent.Next -> next()
            GuidedTourEvent.Previous -> previous()
            GuidedTourEvent.Skip -> complete()
            GuidedTourEvent.Postpone -> postpone()
        }
    }

    private fun next() {
        val step = state.step ?: return
        val steps = step.tour.steps
        val following = steps.getOrNull(steps.indexOf(step) + 1)
        if (following == null) complete() else show(following)
    }

    private fun previous() {
        val step = state.step ?: return
        val steps = step.tour.steps
        val index = steps.indexOf(step)
        // The welcome step is an offer, not part of the way back.
        if (index <= 1) return
        show(steps[index - 1])
    }

    private fun complete() {
        val step = state.step ?: return
        repository.markCompleted(step.tour)
        show(null)
    }

    private fun postpone() {
        val step = state.step ?: return
        repository.postpone(step.tour)
        show(null)
    }

    private fun show(step: TourStep?) {
        updateState { copy(step = step) }
    }
}
