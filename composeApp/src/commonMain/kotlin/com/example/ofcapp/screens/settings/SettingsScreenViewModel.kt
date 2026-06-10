package com.example.ofcapp.screens.settings

import com.example.ofcapp.base.BaseViewModel
import com.russhwolf.settings.Settings

class SettingsScreenViewModel(
    private val settings: Settings,
    initialState: ProfileSettingsViewState = ProfileSettingsViewState.initial(
        themeMode = settings.getString(KEY_THEME_MODE, ProfileThemeMode.SYSTEM.name).toThemeMode(),
    ),
) : BaseViewModel<ProfileSettingsViewState, SettingsScreenEvent>(initialState = initialState) {
    override fun onEvent(event: SettingsScreenEvent) {
        when (event) {
            is SettingsScreenEvent.SetThemeMode -> updateThemeMode(event.mode)
        }
    }

    private fun updateThemeMode(mode: ProfileThemeMode) {
        settings.putString(KEY_THEME_MODE, mode.name)
        updateState { copy(themeMode = mode) }
    }

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"

        fun String.toThemeMode(): ProfileThemeMode = ProfileThemeMode.entries.firstOrNull { it.name == this } ?: ProfileThemeMode.SYSTEM
    }
}
