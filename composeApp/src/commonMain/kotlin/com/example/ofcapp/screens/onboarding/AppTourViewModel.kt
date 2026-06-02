package com.example.ofcapp.screens.onboarding

import androidx.lifecycle.ViewModel
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ViewModel für den App-Tour-Onboarding-Screen.
 *
 * Liest aus [Settings] (multiplatform-settings), ob der Nutzer die Tour
 * bereits abgeschlossen hat, und schreibt diesen Wert nach Abschluss zurück.
 *
 * Plattformverhalten:
 *  - Android  → SharedPreferences
 *  - iOS      → NSUserDefaults
 *  - Desktop  → Java Preferences API
 */
class AppTourViewModel(
    private val settings: Settings,
) : ViewModel() {

    private val _isFirstLaunch = MutableStateFlow(
        value = !settings.getBoolean(KEY_TOUR_COMPLETED, defaultValue = false),
    )

    /** True, solange der Nutzer die Tour noch nicht abgeschlossen hat. */
    val isFirstLaunch: StateFlow<Boolean> = _isFirstLaunch.asStateFlow()

    /**
     * Wird aufgerufen, sobald der Nutzer auf "Zum Login" tippt.
     * Persistiert den Abschluss-Status und aktualisiert den State.
     */
    fun markTourCompleted() {
        settings.putBoolean(KEY_TOUR_COMPLETED, true)
        _isFirstLaunch.value = false
    }

    companion object {
        private const val KEY_TOUR_COMPLETED = "app_tour_completed"
    }
}

