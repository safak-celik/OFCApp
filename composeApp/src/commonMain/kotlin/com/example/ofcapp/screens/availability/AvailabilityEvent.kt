package com.example.ofcapp.screens.availability

import com.example.ofcapp.base.BaseEvent

sealed interface AvailabilityEvent : BaseEvent {
    data object ConsumeActionState : AvailabilityEvent
}
