package com.example.ofcapp.utils

import androidx.compose.ui.graphics.Color
import com.example.ofcapp.presentation.settings.ProfileThemeColorMode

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
            ProfileThemeColorMode.CYBER -> if (darkTheme) ThemeTokens.cyberDark() else ThemeTokens.cyberLight()
            ProfileThemeColorMode.STEALTH -> if (darkTheme) ThemeTokens.stealthDark() else ThemeTokens.stealthLight()
        }
    }

    val PrimaryColor: Color
        get() = currentThemeTokens.primary

    val PrimaryDarkColor: Color
        get() = currentThemeTokens.primaryDark

    val PrimaryDeepColor: Color
        get() = currentThemeTokens.primaryDeep

    val PrimaryLightColor: Color
        get() = currentThemeTokens.primaryLight

    val PrimaryContainerColor: Color
        get() = currentThemeTokens.primaryContainer

    val AccentColor: Color
        get() = currentThemeTokens.accentColor

    val WarningColor: Color
        get() = currentThemeTokens.warningColor

    val AccentBlue = Color(0xFF2196F3)

    val AccentAmber = Color(0xFFFFC107)

    val WarningOrange = Color(0xFFFFA726)

    val ErrorRed = Color(0xFFEF5350)
    val ErrorRedDark = Color(0xFFD32F2F)

    val NeutralGray = Color(0xFF9E9E9E)
    val NeutralCharcoal = Color(0xFF292929)

    val SoftGreen = PrimaryColor
    val SoftOrange = WarningOrange
    val SoftRed = ErrorRed

    data class ThemePalettePreview(val primary: Color, val primaryDark: Color, val primaryDeep: Color, val primaryLight: Color)

    fun previewPalette(
        colorMode: ProfileThemeColorMode,
        darkTheme: Boolean,
    ): ThemePalettePreview {
        val tokens = when (colorMode) {
            ProfileThemeColorMode.GREEN -> if (darkTheme) ThemeTokens.greenDark() else ThemeTokens.greenLight()
            ProfileThemeColorMode.BLUE -> if (darkTheme) ThemeTokens.blueDark() else ThemeTokens.blueLight()
            ProfileThemeColorMode.ORANGE -> if (darkTheme) ThemeTokens.orangeDark() else ThemeTokens.orangeLight()
            ProfileThemeColorMode.CYBER -> if (darkTheme) ThemeTokens.cyberDark() else ThemeTokens.cyberLight()
            ProfileThemeColorMode.STEALTH -> if (darkTheme) ThemeTokens.stealthDark() else ThemeTokens.stealthLight()
        }
        return ThemePalettePreview(
            primary = tokens.primary,
            primaryDark = tokens.primaryDark,
            primaryDeep = tokens.primaryDeep,
            primaryLight = tokens.primaryLight,
        )
    }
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

        // ==========================================
        // 1. GREEN (Standard Pro Club Vibe)
        // ==========================================
        fun greenLight() = ThemeTokens(
            primary = Color(0xFF2E7D32),
            primaryDark = Color(0xFF1B5E20),
            primaryDeep = Color(0xFF0D3B13),
            primaryLight = Color(0xFF81C784),
            primaryContainer = Color(0xFFC8E6C9),
            accentColor = Color(0xFF00E676), // 🟢 Neon-Grün als Eyecatcher
            warningColor = Color(0xFFF57C00), // 🟠 Deutlicheres Warn-Orange
        )

        fun greenDark() = ThemeTokens(
            primary = Color(0xFF81C784),
            primaryDark = Color(0xFF4CAF50),
            primaryDeep = Color(0xFF0E2A11),
            primaryLight = Color(0xFFA5D6A7),
            primaryContainer = Color(0xFF1B5E20),
            accentColor = Color(0xFF69F0AE), // 🟢 Helles Neon-Grün
            warningColor = Color(0xFFFFB74D),
        )

        // ==========================================
        // 2. BLUE (Champions League / Elegant)
        // ==========================================
        fun blueLight() = ThemeTokens(
            primary = Color(0xFF1565C0),
            primaryDark = Color(0xFF0D47A1),
            primaryDeep = Color(0xFF06213F),
            primaryLight = Color(0xFF64B5F6),
            primaryContainer = Color(0xFFBBDEFB),
            accentColor = Color(0xFFFFC107), // 🟡 Gold/Gelber Akzent
            warningColor = Color(0xFFF57C00),
        )

        fun blueDark() = ThemeTokens(
            primary = Color(0xFF90CAF9),
            primaryDark = Color(0xFF42A5F5),
            primaryDeep = Color(0xFF0A2F4A),
            primaryLight = Color(0xFFB3E5FC),
            primaryContainer = Color(0xFF0D47A1),
            accentColor = Color(0xFFFFD54F), // 🟡 Helles Gold
            warningColor = Color(0xFFFFB74D),
        )

        // ==========================================
        // 3. ORANGE (Aggressiv / Sportlich)
        // ==========================================
        fun orangeLight() = ThemeTokens(
            primary = Color(0xFFE65100),
            primaryDark = Color(0xFFBF360C),
            primaryDeep = Color(0xFF4A1A05),
            primaryLight = Color(0xFFFFB74D),
            primaryContainer = Color(0xFFFFE0B2),
            accentColor = Color(0xFF29B6F6), // 🔵 Blauer Kontrast
            warningColor = Color(0xFFD32F2F), // 🔴 Rotes Warning (Wichtig bei Orange!)
        )

        fun orangeDark() = ThemeTokens(
            primary = Color(0xFFFFB74D),
            primaryDark = Color(0xFFFF9800),
            primaryDeep = Color(0xFF3D220C),
            primaryLight = Color(0xFFFFCC80),
            primaryContainer = Color(0xFFE65100),
            accentColor = Color(0xFF4FC3F7), // 🔵 Heller Blau-Akzent
            warningColor = Color(0xFFEF5350), // 🔴 Helles Rot
        )

        // ==========================================
        // 4. CYBER (E-Sports / Twitch Vibe)
        // ==========================================
        fun cyberLight() = ThemeTokens(
            primary = Color(0xFF6200EA),
            primaryDark = Color(0xFF311B92),
            primaryDeep = Color(0xFF1A0A40),
            primaryLight = Color(0xFFB388FF),
            primaryContainer = Color(0xFFEDE7F6),
            accentColor = Color(0xFF00B8D4), // 🩵 Knalliges Neon-Cyan
            warningColor = Color(0xFFFF1744), // 💖 Neon-Pink/Rot für Warnungen
        )

        fun cyberDark() = ThemeTokens(
            primary = Color(0xFFB388FF),
            primaryDark = Color(0xFF7C4DFF),
            primaryDeep = Color(0xFF0F0524),
            primaryLight = Color(0xFFD1B2FF),
            primaryContainer = Color(0xFF311B92),
            accentColor = Color(0xFF18FFFF), // 🩵 Grelle Cyan-Highlights
            warningColor = Color(0xFFFF5252),
        )

        // ==========================================
        // 5. STEALTH (Monochrom / Clean)
        // ==========================================
        fun stealthLight() = ThemeTokens(
            primary = Color(0xFF212121),
            primaryDark = Color(0xFF000000),
            primaryDeep = Color(0xFF000000),
            primaryLight = Color(0xFF757575),
            primaryContainer = Color(0xFFEEEEEE),
            accentColor = Color(0xFF000000), // 🖤 Hartes Schwarz
            warningColor = Color(0xFFD32F2F), // 🔴 Nur Warnungen stechen farblich heraus
        )

        fun stealthDark() = ThemeTokens(
            primary = Color(0xFFE0E0E0),
            primaryDark = Color(0xFF9E9E9E),
            primaryDeep = Color(0xFF000000),
            primaryLight = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFF212121),
            accentColor = Color(0xFFFFFFFF), // 🤍 Reines Weiß
            warningColor = Color(0xFFEF5350),
        )
    }
}
