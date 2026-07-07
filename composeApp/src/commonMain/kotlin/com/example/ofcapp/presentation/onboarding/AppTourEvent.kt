package com.example.ofcapp.presentation.onboarding

import com.example.ofcapp.base.BaseEvent

sealed interface AppTourEvent : BaseEvent {
    /** Nutzer hat die Tour abgeschlossen – Status persistent speichern. */
    data object MarkTourCompleted : AppTourEvent
}
