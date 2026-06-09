package com.example.ofcapp.screens.profile

import com.example.ofcapp.base.BaseEvent

sealed interface ProfileSettingsEvent : BaseEvent {
    data class SetThemeMode(val mode: ProfileThemeMode) : ProfileSettingsEvent
}
