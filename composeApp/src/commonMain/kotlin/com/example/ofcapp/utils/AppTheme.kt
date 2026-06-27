package com.example.ofcapp.utils

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

private val LightAppColorScheme: ColorScheme =
    lightColorScheme(
        primary = AppColors.PrimaryGreen,
        onPrimary = Color.White,
        primaryContainer = AppColors.PrimaryGreenContainer,
        onPrimaryContainer = Color(0xFF103617),
        secondary = AppColors.AccentBlue,
        onSecondary = Color.White,
        background = Color(0xFFF7F9F8),
        onBackground = AppColors.NeutralCharcoal,
        surface = Color.White,
        onSurface = AppColors.NeutralCharcoal,
        surfaceVariant = Color(0xFFE9ECEA),
        onSurfaceVariant = Color(0xFF3E4941),
        outline = Color(0xFF6F7B72),
        error = AppColors.ErrorRed,
        onError = Color.White,
    )

private val DarkAppColorScheme: ColorScheme =
    darkColorScheme(
        primary = Color(0xFF7CD67F),
        onPrimary = Color(0xFF0E2A11),
        primaryContainer = AppColors.PrimaryGreenContainer,
        onPrimaryContainer = Color(0xFFC7F5C8),
        secondary = Color(0xFF81C7FF),
        onSecondary = Color(0xFF0A2F4A),
        background = Color(0xFF111414),
        onBackground = Color(0xFFE2E3E2),
        surface = Color(0xFF171B1A),
        onSurface = Color(0xFFE2E3E2),
        surfaceVariant = Color(0xFF2B322E),
        onSurfaceVariant = Color(0xFFC0C9C2),
        outline = Color(0xFF8A948C),
        error = Color(0xFFFF8A80),
        onError = Color(0xFF3D0F0A),
    )

@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkAppColorScheme else LightAppColorScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = content,
    )
}

@Composable
fun isAppInDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f
