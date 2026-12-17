package com.example.clubsrating.feature.guidedtour.presentation

import com.example.clubsrating.base.BaseEvent
import com.example.clubsrating.feature.guidedtour.domain.GuidedTour

sealed interface GuidedTourEvent : BaseEvent {
    /** The home screen is free; shows the welcome step if this account has not seen the [tour]. */
    data class Offer(val tour: GuidedTour) : GuidedTourEvent

    /** Started on purpose from the settings, also after it was completed. */
    data class Replay(val tour: GuidedTour) : GuidedTourEvent

    data object Next : GuidedTourEvent

    data object Previous : GuidedTourEvent

    data object Skip : GuidedTourEvent

    data object Postpone : GuidedTourEvent
}
