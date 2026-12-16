package com.example.clubsrating.presentation.settings

import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsScreenViewModelTest {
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
