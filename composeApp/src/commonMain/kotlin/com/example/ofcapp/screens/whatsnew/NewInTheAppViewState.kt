package com.example.ofcapp.screens.whatsnew

import com.example.ofcapp.base.BaseViewState

/**
 * UI-State für den "What's New"-Screen.
 *
 * @param shouldShow    True, wenn der Screen angezeigt werden soll.
 * @param currentVersion Die aktuelle App-Version, für die Release-Notes geladen wurden.
 * @param pages          Die anzuzeigenden Feature-Seiten.
 */
data class NewInTheAppViewState(
    val shouldShow: Boolean,
    val currentVersion: String,
    val pages: List<NewFeaturePageUiModel>,
) : BaseViewState {
    companion object {
        /** Initialer Hidden-State – der Screen ist standardmäßig nicht sichtbar. */
        val hidden =
            NewInTheAppViewState(
                shouldShow = false,
                currentVersion = "",
                pages = emptyList(),
            )
    }
}

