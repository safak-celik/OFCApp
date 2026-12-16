package com.example.clubsrating.presentation.settings

import com.example.clubsrating.base.BaseEvent

sealed interface SettingsScreenEvent : BaseEvent {
    data class SetThemeMode(val mode: ProfileThemeMode) : SettingsScreenEvent

    data class SetThemeColorMode(val mode: ProfileThemeColorMode) : SettingsScreenEvent

    data class SetLiquidGlassEnabled(val enabled: Boolean) : SettingsScreenEvent
}
