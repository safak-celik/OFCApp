package com.example.ofcapp.presentation.whatsnew

import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.config.getDisplayAppVersionName
import com.russhwolf.settings.Settings

/**
 * ViewModel für den "What's New after Update"-Screen (MVI).
 *
 * State:  [NewInTheAppViewState]
 * Events: [NewInTheAppEvent]
 *
 * ## Logik
 * Beim Erstellen des ViewModels wird geprüft:
 * 1. Was ist die aktuell installierte Version? → [getDisplayAppVersionName]
 * 2. Welche Version hat der Nutzer zuletzt "bestätigt"? → [Settings] key [KEY_LAST_SEEN_VERSION]
 * 3. Ist die aktuelle Version **höher** als die zuletzt gesehene?
 * 4. Gibt es für die aktuelle Version definierte Release-Notes?
 *
 * Sind alle vier Punkte erfüllt, wird [NewInTheAppViewState.shouldShow] auf `true` gesetzt
 * und der Screen angezeigt. Sobald der Nutzer auf "Los geht's!" tippt
 * ([NewInTheAppEvent.DismissWhatsNew]), wird die aktuelle Version als gesehen persistiert.
 *
 * Plattformverhalten der Settings:
 *  - Android  → SharedPreferences
 *  - iOS      → NSUserDefaults
 *  - Desktop  → Java Preferences API
 */
class NewInTheAppViewModel(private val settings: Settings) :
    BaseViewModel<NewInTheAppViewState, NewInTheAppEvent>(
        initialState = buildInitialState(settings),
    ) {

    override fun onEvent(event: NewInTheAppEvent) {
        when (event) {
            NewInTheAppEvent.DismissWhatsNew -> dismissWhatsNew()
        }
    }

    /**
     * Persistiert die aktuelle Version als "gesehen" und blendet den Screen aus.
     */
    private fun dismissWhatsNew() {
        settings.putString(KEY_LAST_SEEN_VERSION, state.currentVersion)
        updateState { copy(shouldShow = false) }
    }

    companion object {
        internal const val KEY_LAST_SEEN_VERSION = "whats_new_last_seen_version"

        /**
         * Berechnet den Initialzustand synchron, damit kein asynchroner LaunchedEffect nötig ist.
         * Identisch zum Pattern aus [com.example.ofcapp.presentation.onboarding.AppTourViewModel].
         */
        private fun buildInitialState(settings: Settings): NewInTheAppViewState {
            val currentVersion = getDisplayAppVersionName()
            val lastSeenVersion = settings.getString(KEY_LAST_SEEN_VERSION, defaultValue = "")

            // Nur anzeigen, wenn die aktuelle Version wirklich höher ist.
            // "-" (Desktop-Fallback) wird bewusst übersprungen.
            if (currentVersion == "-") return NewInTheAppViewState.hidden

            val isNewerVersion = compareVersions(currentVersion, lastSeenVersion) > 0
            if (!isNewerVersion) return NewInTheAppViewState.hidden

            val pages = WhatsNewReleaseNotes.getPagesForVersion(currentVersion)
                ?: return NewInTheAppViewState.hidden

            return NewInTheAppViewState(
                shouldShow = true,
                currentVersion = currentVersion,
                pages = pages,
            )
        }
    }
}
