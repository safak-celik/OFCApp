package com.example.ofcapp.screens.settings

import com.example.ofcapp.base.BaseViewState

enum class ProfileThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

data class ProfileSettingsViewState(val themeMode: ProfileThemeMode) : BaseViewState {
    companion object {
        fun initial(themeMode: ProfileThemeMode) = ProfileSettingsViewState(themeMode = themeMode)
    }
}
