package com.example.clubsrating.presentation.settings

import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsScreenViewModelTest {
    @Test
    fun theThemeModeSurvivesARestart() {
        val settings = MapSettings()
        ProfileThemeMode.entries.forEach { mode ->
            SettingsScreenViewModel(settings).onEvent(SettingsScreenEvent.SetThemeMode(mode))
            assertEquals(mode, SettingsScreenViewModel(settings).state.themeMode)
        }
    }

    @Test
    fun theThemeColorSurvivesARestart() {
        val settings = MapSettings()
        ProfileThemeColorMode.entries.forEach { mode ->
            SettingsScreenViewModel(settings).onEvent(SettingsScreenEvent.SetThemeColorMode(mode))
            assertEquals(mode, SettingsScreenViewModel(settings).state.themeColorMode)
        }
    }

    @Test
    fun aStoredThemeThatNoLongerExistsFallsBackToTheDefault() {
        val settings = MapSettings().apply {
            putString("theme_mode", "SEPIA")
            putString("theme_color_mode", "PLAID")
        }
        val state = SettingsScreenViewModel(settings).state
        assertEquals(ProfileThemeMode.SYSTEM, state.themeMode)
        assertEquals(ProfileThemeColorMode.GREEN, state.themeColorMode)
    }

    @Test
    fun liquidGlassDefaultsToDisabledAndResetsExistingPreferenceOnce() {
        val settings = MapSettings().apply {
            putBoolean("liquid_glass_enabled", true)
        }

        val viewModel = SettingsScreenViewModel(settings)

        assertFalse(viewModel.state.isLiquidGlassEnabled)
        assertFalse(settings.getBoolean("liquid_glass_enabled", true))

        viewModel.onEvent(SettingsScreenEvent.SetLiquidGlassEnabled(true))
        val relaunchedViewModel = SettingsScreenViewModel(settings)

        assertTrue(relaunchedViewModel.state.isLiquidGlassEnabled)
    }

    @Test
    fun freshInstallDefaultsToDisabled() {
        val settings = MapSettings()

        val viewModel = SettingsScreenViewModel(settings)

        assertFalse(viewModel.state.isLiquidGlassEnabled)
    }
}
