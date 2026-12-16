package com.example.clubsrating.presentation.settings

import com.example.clubsrating.base.BaseViewState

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
    CRIMSON,
}

data class ProfileSettingsViewState(val themeMode: ProfileThemeMode, val themeColorMode: ProfileThemeColorMode, val isLiquidGlassEnabled: Boolean) :
    BaseViewState {
    companion object {
        fun initial(
            themeMode: ProfileThemeMode,
            themeColorMode: ProfileThemeColorMode,
            isLiquidGlassEnabled: Boolean,
        ) = ProfileSettingsViewState(
            themeMode = themeMode,
            themeColorMode = themeColorMode,
            isLiquidGlassEnabled = isLiquidGlassEnabled,
        )
    }
}
