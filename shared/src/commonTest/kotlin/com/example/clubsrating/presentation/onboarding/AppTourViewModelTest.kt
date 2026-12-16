package com.example.clubsrating.presentation.onboarding

import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppTourViewModelTest {
    private val settings = MapSettings()

    @Test
    fun aFreshInstallStartsWithTheTour() {
        assertTrue(AppTourViewModel(settings).state.isFirstLaunch)
    }

    @Test
    fun completingTheTourHidesIt() {
        val viewModel = AppTourViewModel(settings)
        viewModel.onEvent(AppTourEvent.MarkTourCompleted)
        assertFalse(viewModel.state.isFirstLaunch)
    }

    @Test
    fun aCompletedTourStaysHiddenAfterARestart() {
        AppTourViewModel(settings).onEvent(AppTourEvent.MarkTourCompleted)
        assertFalse(AppTourViewModel(settings).state.isFirstLaunch)
    }

    @Test
    fun aTourThatWasNotCompletedIsShownAgain() {
        AppTourViewModel(settings)
        assertTrue(AppTourViewModel(settings).state.isFirstLaunch)
    }
}
