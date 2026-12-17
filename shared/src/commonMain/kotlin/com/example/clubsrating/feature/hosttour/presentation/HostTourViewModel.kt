package com.example.clubsrating.feature.hosttour.presentation

import com.example.clubsrating.base.BaseViewModel
import com.example.clubsrating.feature.hosttour.domain.HostTourRepository

class HostTourViewModel(private val repository: HostTourRepository) :
    BaseViewModel<HostTourViewState, HostTourEvent>(initialState = HostTourViewState()) {
    override fun onEvent(event: HostTourEvent) {
        when (event) {
            HostTourEvent.Offer -> if (state.step == null && repository.shouldOffer()) show(HostTourStep.WELCOME)
            HostTourEvent.Replay -> show(HostTourStep.OPEN_SETTINGS)
            HostTourEvent.Next -> next()
            HostTourEvent.Previous -> previous()
            HostTourEvent.Skip -> complete()
            HostTourEvent.Postpone -> postpone()
        }
    }

    private fun next() {
        val step = state.step ?: return
        val following = HostTourStep.entries.getOrNull(step.ordinal + 1)
        if (following == null) complete() else show(following)
    }

    private fun previous() {
        val step = state.step ?: return
        // The welcome step is an offer, not part of the way back.
        if (step.ordinal <= HostTourStep.OPEN_SETTINGS.ordinal) return
        show(HostTourStep.entries[step.ordinal - 1])
    }

    private fun complete() {
        if (state.step == null) return
        repository.markCompleted()
        show(null)
    }

    private fun postpone() {
        if (state.step == null) return
        repository.postpone()
        show(null)
    }

    private fun show(step: HostTourStep?) {
        updateState { copy(step = step) }
    }
}
