package com.example.clubsrating.presentation.onboarding

import com.example.clubsrating.base.BaseViewState

data class AppTourViewState(
    /** True, solange der Nutzer die Tour noch nicht abgeschlossen hat. */
    val isFirstLaunch: Boolean,
) : BaseViewState {
    companion object {
        fun initial(isFirstLaunch: Boolean) = AppTourViewState(isFirstLaunch = isFirstLaunch)
    }
}
