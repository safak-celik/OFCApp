package com.example.ofcapp.presentation.settings

import com.example.ofcapp.base.BaseViewModel
import com.russhwolf.settings.Settings

class SettingsScreenViewModel(
    private val settings: Settings,
    initialState: ProfileSettingsViewState = ProfileSettingsViewState.initial(
        themeMode = settings.getString(KEY_THEME_MODE, ProfileThemeMode.SYSTEM.name).toThemeMode(),
        themeColorMode = settings.getString(KEY_THEME_COLOR_MODE, ProfileThemeColorMode.GREEN.name).toThemeColorMode(),
        isLiquidGlassEnabled = settings.getBoolean(KEY_LIQUID_GLASS_ENABLED, true),
    ),
) : BaseViewModel<ProfileSettingsViewState, SettingsScreenEvent>(initialState = initialState) {
    override fun onEvent(event: SettingsScreenEvent) {
        when (event) {
            is SettingsScreenEvent.SetThemeMode -> updateThemeMode(event.mode)
            is SettingsScreenEvent.SetThemeColorMode -> updateThemeColorMode(event.mode)
            is SettingsScreenEvent.SetLiquidGlassEnabled -> updateLiquidGlassEnabled(event.enabled)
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

    private fun updateLiquidGlassEnabled(enabled: Boolean) {
        settings.putBoolean(KEY_LIQUID_GLASS_ENABLED, enabled)
        updateState { copy(isLiquidGlassEnabled = enabled) }
    }

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_THEME_COLOR_MODE = "theme_color_mode"
        const val KEY_LIQUID_GLASS_ENABLED = "liquid_glass_enabled"

        fun String.toThemeMode(): ProfileThemeMode = ProfileThemeMode.entries.firstOrNull { it.name == this } ?: ProfileThemeMode.SYSTEM

        fun String.toThemeColorMode(): ProfileThemeColorMode =
            ProfileThemeColorMode.entries.firstOrNull { it.name == this } ?: ProfileThemeColorMode.GREEN
    }
}
