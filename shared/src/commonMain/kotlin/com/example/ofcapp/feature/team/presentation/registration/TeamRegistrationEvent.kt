package com.example.ofcapp.feature.team.presentation.registration

import com.example.ofcapp.base.BaseEvent
import com.example.ofcapp.feature.team.domain.registration.EaClub

internal sealed interface TeamRegistrationEvent : BaseEvent {
    data class QueryChanged(val value: String) : TeamRegistrationEvent
    data class SelectClub(val club: EaClub) : TeamRegistrationEvent
    data class PlayerNameChanged(val value: String) : TeamRegistrationEvent
    data object Continue : TeamRegistrationEvent
    data object Submit : TeamRegistrationEvent
    data object OpenDispute : TeamRegistrationEvent
    data class DisputeMessageChanged(val value: String) : TeamRegistrationEvent
    data object SendDispute : TeamRegistrationEvent

    /** One step back inside the wizard; on the first step it requests leaving the registration. */
    data object Back : TeamRegistrationEvent
    data object Reset : TeamRegistrationEvent
    data object ConsumeExit : TeamRegistrationEvent
}
