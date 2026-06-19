package com.example.ofcapp.screens.availability

import com.example.ofcapp.base.BaseEvent

sealed interface AvailabilityEvent : BaseEvent {
    data class SetTime(val hour: Int, val minute: Int) : AvailabilityEvent

    data class SetDate(val utcDateMillis: Long) : AvailabilityEvent

    data class SetNotificationBody(val value: String) : AvailabilityEvent

    data object StartAvailabilityAsHost : AvailabilityEvent

    data object SubmitYesVote : AvailabilityEvent

    data object SubmitNoVote : AvailabilityEvent

    data object EndAvailabilityAsHost : AvailabilityEvent

    data object ConsumeActionState : AvailabilityEvent
}
