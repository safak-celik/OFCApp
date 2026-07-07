package com.example.ofcapp.presentation.onboarding

import com.example.ofcapp.base.BaseViewModel
import com.russhwolf.settings.Settings

/**
 * ViewModel für den App-Tour-Onboarding-Screen (MVI).
 *
 * State:  [AppTourViewState]
 * Events: [AppTourEvent]
 *
 * Liest aus [Settings] (multiplatform-settings), ob der Nutzer die Tour
 * bereits abgeschlossen hat, und persistiert den Abschluss über [AppTourEvent.MarkTourCompleted].
 *
 * Plattformverhalten der no-arg Settings:
 *  - Android  → SharedPreferences
 *  - iOS      → NSUserDefaults
 *  - Desktop  → Java Preferences API
 */
class AppTourViewModel(
    private val settings: Settings,
    initialState: AppTourViewState = AppTourViewState.initial(
        isFirstLaunch = !settings.getBoolean(KEY_TOUR_COMPLETED, defaultValue = false),
    ),
) : BaseViewModel<AppTourViewState, AppTourEvent>(initialState = initialState) {

    override fun onEvent(event: AppTourEvent) {
        when (event) {
            AppTourEvent.MarkTourCompleted -> markTourCompleted()
        }
    }

    private fun markTourCompleted() {
        settings.putBoolean(KEY_TOUR_COMPLETED, true)
        updateState { copy(isFirstLaunch = false) }
    }

    private companion object {
        const val KEY_TOUR_COMPLETED = "app_tour_completed"
    }
}
