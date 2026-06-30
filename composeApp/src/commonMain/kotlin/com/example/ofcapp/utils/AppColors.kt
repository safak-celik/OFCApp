package com.example.ofcapp.utils

import androidx.compose.ui.graphics.Color
import com.example.ofcapp.screens.settings.ProfileThemeColorMode

/**
 * Zentrale Farbpalette der App.
 * Verwende diese Konstanten statt direkter Color(0x...) Literale.
 */
object AppColors {
    private var currentThemeTokens: ThemeTokens = ThemeTokens.greenLight()

    fun applyTheme(
        colorMode: ProfileThemeColorMode,
        darkTheme: Boolean,
    ) {
        currentThemeTokens = when (colorMode) {
            ProfileThemeColorMode.GREEN -> if (darkTheme) ThemeTokens.greenDark() else ThemeTokens.greenLight()
            ProfileThemeColorMode.BLUE -> if (darkTheme) ThemeTokens.blueDark() else ThemeTokens.blueLight()
            ProfileThemeColorMode.ORANGE -> if (darkTheme) ThemeTokens.orangeDark() else ThemeTokens.orangeLight()
        }
    }

    val PrimaryGreen: Color
        get() = currentThemeTokens.primary

    val PrimaryGreenDark: Color
        get() = currentThemeTokens.primaryDark

    val PrimaryGreenDeep: Color
        get() = currentThemeTokens.primaryDeep

    val PrimaryGreenLight: Color
        get() = currentThemeTokens.primaryLight

    val PrimaryGreenContainer: Color
        get() = currentThemeTokens.primaryContainer

    val AccentColor: Color
        get() = currentThemeTokens.accentColor

    val WarningColor: Color
        get() = currentThemeTokens.warningColor

    // Deprecated: Diese Farben sind jetzt themendynamisch
    @Deprecated("Use AccentColor instead")
    val AccentBlue = Color(0xFF2196F3)
    @Deprecated("Use AccentColor instead")
    val AccentAmber = Color(0xFFFFC107)
    @Deprecated("Use WarningColor instead")
    val WarningOrange = Color(0xFFFFA726)

    val ErrorRed = Color(0xFFEF5350)
    val ErrorRedDark = Color(0xFFD32F2F)

    val NeutralGray = Color(0xFF9E9E9E)
    val NeutralCharcoal = Color(0xFF292929)

    val SoftGreen = PrimaryGreen
    val SoftOrange = WarningOrange
    val SoftRed = ErrorRed
}

private data class ThemeTokens(
    val primary: Color,
    val primaryDark: Color,
    val primaryDeep: Color,
    val primaryLight: Color,
    val primaryContainer: Color,
    val accentColor: Color,
    val warningColor: Color,
) {
    companion object {
        fun greenLight() = ThemeTokens(
            primary = Color(0xFF2E7D32),
            primaryDark = Color(0xFF1B5E20),
            primaryDeep = Color(0xFF0D3B13),
            primaryLight = Color(0xFF81C784),
            primaryContainer = Color(0xFFC8E6C9),
            accentColor = Color(0xFF66BB6A),  // Grüner Akzent
            warningColor = Color(0xFFFFA726),  // Warn-Orange
        )

        fun greenDark() = ThemeTokens(
            primary = Color(0xFF81C784),
            primaryDark = Color(0xFF4CAF50),
            primaryDeep = Color(0xFF0E2A11),
            primaryLight = Color(0xFFA5D6A7),
            primaryContainer = Color(0xFF1B5E20),
            accentColor = Color(0xFF81C784),  // Heller grüner Akzent
            warningColor = Color(0xFFFFB74D),  // Heller Warn-Orange
        )

        fun blueLight() = ThemeTokens(
            primary = Color(0xFF1565C0),
            primaryDark = Color(0xFF0D47A1),
            primaryDeep = Color(0xFF06213F),
            primaryLight = Color(0xFF64B5F6),
            primaryContainer = Color(0xFFBBDEFB),
            accentColor = Color(0xFF42A5F5),  // Blauer Akzent
            warningColor = Color(0xFFFFA726),  // Warn-Orange
        )

        fun blueDark() = ThemeTokens(
            primary = Color(0xFF90CAF9),
            primaryDark = Color(0xFF42A5F5),
            primaryDeep = Color(0xFF0A2F4A),
            primaryLight = Color(0xFFB3E5FC),
            primaryContainer = Color(0xFF0D47A1),
            accentColor = Color(0xFF64B5F6),  // Heller blauer Akzent
            warningColor = Color(0xFFFFB74D),  // Heller Warn-Orange
        )

        fun orangeLight() = ThemeTokens(
            primary = Color(0xFFE65100),
            primaryDark = Color(0xFFBF360C),
            primaryDeep = Color(0xFF4A1A05),
            primaryLight = Color(0xFFFFB74D),
            primaryContainer = Color(0xFFFFE0B2),
            accentColor = Color(0xFFFFB300),  // Oranger Akzent (ehemals für Feedback Stars)
            warningColor = Color(0xFFE65100),  // Dunkles Orange für Warnungen
        )

        fun orangeDark() = ThemeTokens(
            primary = Color(0xFFFFB74D),
            primaryDark = Color(0xFFFF9800),
            primaryDeep = Color(0xFF3D220C),
            primaryLight = Color(0xFFFFCC80),
            primaryContainer = Color(0xFFE65100),
            accentColor = Color(0xFFFFB74D),  // Heller oranger Akzent
            warningColor = Color(0xFFFFF59D),  // Helles Gelb für Warnungen
        )
    }
}

