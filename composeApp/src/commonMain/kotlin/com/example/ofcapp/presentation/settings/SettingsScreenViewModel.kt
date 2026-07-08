package com.example.ofcapp.presentation.settings

import com.example.ofcapp.base.BaseViewModel
import com.russhwolf.settings.Settings

class SettingsScreenViewModel(
    private val settings: Settings,
    initialState: ProfileSettingsViewState = ProfileSettingsViewState.initial(
        themeMode = settings.getString(KEY_THEME_MODE, ProfileThemeMode.SYSTEM.name).toThemeMode(),
        themeColorMode = settings.getString(KEY_THEME_COLOR_MODE, ProfileThemeColorMode.GREEN.name).toThemeColorMode(),
    ),
) : BaseViewModel<ProfileSettingsViewState, SettingsScreenEvent>(initialState = initialState) {
    override fun onEvent(event: SettingsScreenEvent) {
        when (event) {
            is SettingsScreenEvent.SetThemeMode -> updateThemeMode(event.mode)
            is SettingsScreenEvent.SetThemeColorMode -> updateThemeColorMode(event.mode)
        }
    }

    private fun updateThemeMode(mode: ProfileThemeMode) {
        settings.putString(KEY_THEME_MODE, mode.name)
        updateState { copy(themeMode = mode) }
    }

    private fun updateThemeColorMode(mode: ProfileThemeColorMode) {
        settings.putString(KEY_THEME_COLOR_MODE, mode.name)
        updateState { copy(themeColorMode = mode) }
    }

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_THEME_COLOR_MODE = "theme_color_mode"

        fun String.toThemeMode(): ProfileThemeMode = ProfileThemeMode.entries.firstOrNull { it.name == this } ?: ProfileThemeMode.SYSTEM

        fun String.toThemeColorMode(): ProfileThemeColorMode =
            ProfileThemeColorMode.entries.firstOrNull { it.name == this } ?: ProfileThemeColorMode.GREEN
    }
}
