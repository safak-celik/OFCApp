package com.example.ofcapp.presentation.settings

import com.example.ofcapp.base.BaseViewState

enum class ProfileThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class ProfileThemeColorMode {
    GREEN,
    BLUE,
    ORANGE,
    CYBER,
    STEALTH,
}

data class ProfileSettingsViewState(val themeMode: ProfileThemeMode, val themeColorMode: ProfileThemeColorMode) : BaseViewState {
    companion object {
        fun initial(
            themeMode: ProfileThemeMode,
            themeColorMode: ProfileThemeColorMode,
        ) = ProfileSettingsViewState(
            themeMode = themeMode,
            themeColorMode = themeColorMode,
        )
    }
}
