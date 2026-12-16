package com.example.clubsrating.presentation.whatsnew

import com.example.clubsrating.base.BaseEvent

sealed interface NewInTheAppEvent : BaseEvent {
    /**
     * Nutzer hat den Screen geschlossen (letzter Button "Los geht's!").
     * Die aktuelle Version wird persistent als "gesehen" markiert.
     */
    data object DismissWhatsNew : NewInTheAppEvent
}
