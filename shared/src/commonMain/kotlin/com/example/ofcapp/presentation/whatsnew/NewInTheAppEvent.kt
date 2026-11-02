package com.example.ofcapp.presentation.whatsnew

import com.example.ofcapp.base.BaseEvent

sealed interface NewInTheAppEvent : BaseEvent {
    /**
     * Nutzer hat den Screen geschlossen (letzter Button "Los geht's!").
     * Die aktuelle Version wird persistent als "gesehen" markiert.
     */
    data object DismissWhatsNew : NewInTheAppEvent
}
