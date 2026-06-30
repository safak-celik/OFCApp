package com.example.ofcapp.utils

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.ofcapp.screens.settings.ProfileThemeColorMode

private fun buildLightColorScheme(): ColorScheme =
    lightColorScheme(
        primary = AppColors.PrimaryGreen,
        onPrimary = Color.White,
        primaryContainer = AppColors.PrimaryGreenContainer,
        onPrimaryContainer = Color(0xFF103617),
        secondary = AppColors.AccentColor,
        onSecondary = Color.White,
        background = when (currentThemeMode) {
            ProfileThemeColorMode.GREEN -> Color(0xFFF6FAF7)
            ProfileThemeColorMode.BLUE -> Color(0xFFF4F8FC)
            ProfileThemeColorMode.ORANGE -> Color(0xFFFCF7F2)
        },
        onBackground = AppColors.NeutralCharcoal,
        surface = when (currentThemeMode) {
            ProfileThemeColorMode.GREEN -> Color(0xFFFDFEFE)
            ProfileThemeColorMode.BLUE -> Color(0xFFFDFEFF)
            ProfileThemeColorMode.ORANGE -> Color(0xFFFEFCFA)
        },
        onSurface = AppColors.NeutralCharcoal,
        surfaceVariant = when (currentThemeMode) {
            ProfileThemeColorMode.GREEN -> Color(0xFFE7ECE8)
            ProfileThemeColorMode.BLUE -> Color(0xFFE5EEF8)
            ProfileThemeColorMode.ORANGE -> Color(0xFFF1E5D8)
        },
        onSurfaceVariant = when (currentThemeMode) {
            ProfileThemeColorMode.GREEN -> Color(0xFF3E4941)
            ProfileThemeColorMode.BLUE -> Color(0xFF3A4A5A)
            ProfileThemeColorMode.ORANGE -> Color(0xFF5A4A3B)
        },
        outline = when (currentThemeMode) {
            ProfileThemeColorMode.GREEN -> Color(0xFF6F7B72)
            ProfileThemeColorMode.BLUE -> Color(0xFF6D7B88)
            ProfileThemeColorMode.ORANGE -> Color(0xFF8A7767)
        },
        error = AppColors.ErrorRed,
        onError = Color.White,
    )

private fun buildDarkColorScheme(): ColorScheme =
    darkColorScheme(
        primary = AppColors.PrimaryGreen,
        onPrimary = Color(0xFF08180B),
        primaryContainer = AppColors.PrimaryGreenContainer,
        onPrimaryContainer = Color(0xFFE7F7E8),
        secondary = AppColors.AccentColor,
        onSecondary = Color(0xFF061A27),
        background = when (currentThemeMode) {
            ProfileThemeColorMode.GREEN -> Color(0xFF111614)
            ProfileThemeColorMode.BLUE -> Color(0xFF10151A)
            ProfileThemeColorMode.ORANGE -> Color(0xFF17120F)
        },
        onBackground = Color(0xFFE2E7E3),
        surface = when (currentThemeMode) {
            ProfileThemeColorMode.GREEN -> Color(0xFF171C19)
            ProfileThemeColorMode.BLUE -> Color(0xFF161B20)
            ProfileThemeColorMode.ORANGE -> Color(0xFF1E1712)
        },
        onSurface = Color(0xFFE2E7E3),
        surfaceVariant = when (currentThemeMode) {
            ProfileThemeColorMode.GREEN -> Color(0xFF2A332D)
            ProfileThemeColorMode.BLUE -> Color(0xFF26313A)
            ProfileThemeColorMode.ORANGE -> Color(0xFF35281F)
        },
        onSurfaceVariant = when (currentThemeMode) {
            ProfileThemeColorMode.GREEN -> Color(0xFFC0C9C2)
            ProfileThemeColorMode.BLUE -> Color(0xFFBDD0E4)
            ProfileThemeColorMode.ORANGE -> Color(0xFFF0C6A3)
        },
        outline = when (currentThemeMode) {
            ProfileThemeColorMode.GREEN -> Color(0xFF8A948C)
            ProfileThemeColorMode.BLUE -> Color(0xFF7D90A6)
            ProfileThemeColorMode.ORANGE -> Color(0xFFA88A72)
        },
        error = Color(0xFFFF8A80),
        onError = Color(0xFF3D0F0A),
    )

@Composable
fun AppTheme(
    themeColorMode: ProfileThemeColorMode,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    AppColors.applyTheme(themeColorMode, darkTheme)
    currentThemeMode = themeColorMode

    MaterialTheme(
        colorScheme = if (darkTheme) buildDarkColorScheme() else buildLightColorScheme(),
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = content,
    )
}

@Composable
fun isAppInDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

private var currentThemeMode: ProfileThemeColorMode = ProfileThemeColorMode.GREEN

