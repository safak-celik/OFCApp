package com.example.clubsrating.feature.hosttour.presentation

import com.example.clubsrating.base.BaseEvent

sealed interface HostTourEvent : BaseEvent {
    /** A host is on the home screen; shows the welcome step if this account has not seen the tour. */
    data object Offer : HostTourEvent

    /** Started on purpose from the settings, also after it was completed. */
    data object Replay : HostTourEvent

    data object Next : HostTourEvent

    data object Previous : HostTourEvent

    data object Skip : HostTourEvent

    data object Postpone : HostTourEvent
}
