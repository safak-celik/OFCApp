package com.example.clubsrating.presentation.onboarding

import com.example.clubsrating.base.BaseEvent

sealed interface AppTourEvent : BaseEvent {
    /** Nutzer hat die Tour abgeschlossen – Status persistent speichern. */
    data object MarkTourCompleted : AppTourEvent
}
