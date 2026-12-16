package com.example.clubsrating.presentation.whatsnew

import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NewInTheAppViewModelTest {
    private val settings = MapSettings()

    private fun viewModel(version: String) = NewInTheAppViewModel(settings, currentVersion = version)

    private fun seen(version: String) = settings.putString(NewInTheAppViewModel.KEY_LAST_SEEN_VERSION, version)

    @Test
    fun releaseNotesAreShownWhenNoVersionWasSeenYet() {
        val viewModel = viewModel("3.0.0")

        assertTrue(viewModel.state.shouldShow)
        assertEquals("3.0.0", viewModel.state.currentVersion)
        assertTrue(viewModel.state.pages.isNotEmpty())
    }

    @Test
    fun releaseNotesAreShownAfterAnUpdate() {
        seen("2.2.0")
        assertTrue(viewModel("3.0.0").state.shouldShow)
    }

    @Test
    fun releaseNotesAreNotShownTwiceForTheSameVersion() {
        seen("3.0.0")
        assertFalse(viewModel("3.0.0").state.shouldShow)
    }

    @Test
    fun aDowngradeShowsNothing() {
        seen("3.0.0")
        assertFalse(viewModel("2.2.0").state.shouldShow)
    }

    @Test
    fun aVersionWithoutReleaseNotesShowsNothing() {
        assertFalse(viewModel("999.0.0").state.shouldShow)
    }

    @Test
    fun dismissingRemembersTheVersionForTheNextStart() {
        val viewModel = viewModel("3.0.0")

        viewModel.onEvent(NewInTheAppEvent.DismissWhatsNew)

        assertFalse(viewModel.state.shouldShow)
        assertFalse(viewModel("3.0.0").state.shouldShow)
    }

    @Test
    fun closingTheAppWithoutDismissingShowsTheNotesAgain() {
        viewModel("3.0.0")
        assertTrue(viewModel("3.0.0").state.shouldShow)
    }
}
