package com.example.ofcapp.screens.profile.hostpasswordoverview

import com.example.ofcapp.base.BaseEvent

sealed interface HostPasswordOverviewEvent : BaseEvent {
    data object LoadData : HostPasswordOverviewEvent
    data class MarkPasswordCopied(val playerName: String?) : HostPasswordOverviewEvent
}
