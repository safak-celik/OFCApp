package com.example.clubsrating.utils

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.clubsrating.presentation.settings.ProfileThemeColorMode

internal val LocalLiquidGlassEnabled = compositionLocalOf { false }

internal fun buildAppColorScheme(
    colorMode: ProfileThemeColorMode,
    darkTheme: Boolean,
    liquidGlassEnabled: Boolean = false,
): ColorScheme {
    val palette = AppColors.palette(colorMode, darkTheme)
    val lightPalette = AppColors.palette(colorMode, false)
    val secondaryFixed = lerp(Color.White, lightPalette.accentColor, 0.18f)
    val secondaryFixedDim = lerp(Color.White, lightPalette.accentColor, 0.35f)
    val background =
        if (liquidGlassEnabled) {
            if (darkTheme) Color(0xFF191B1F) else Color(0xFFF4F6F9)
        } else {
            lerp(
                if (darkTheme) Color(0xFF101114) else Color(0xFFF6F7F9),
                palette.primary,
                if (darkTheme) 0.025f else 0.015f,
            )
        }
    val surface =
        if (liquidGlassEnabled) {
            if (darkTheme) Color(0xFF212429) else Color(0xFFF8F9FB)
        } else {
            lerp(
                if (darkTheme) Color(0xFF191B20) else Color.White,
                palette.primary,
                if (darkTheme) 0.025f else 0.006f,
            )
        }
    val onSurface = if (darkTheme) Color(0xFFF0F1F4) else Color(0xFF1B1D23)
    val onSurfaceVariant = if (darkTheme) Color(0xFFBFC3CD) else Color(0xFF535966)
    val primaryContainer = palette.primaryContainer.compositeOver(surface)
    val secondaryContainer = lerp(surface, palette.accentColor, if (darkTheme) 0.18f else 0.12f)
    val error = if (darkTheme) Color(0xFFFFB4AB) else Color(0xFFBA1A1A)
    val errorContainer = if (darkTheme) Color(0xFF571B18) else Color(0xFFFFDAD6)
    val base = if (darkTheme) darkColorScheme() else lightColorScheme()

    // Fill every Material surface role so default controls never inherit a purple fallback palette.
    return base.copy(
        primary = palette.primary,
        onPrimary = contrastingContentColor(palette.primary),
        primaryContainer = primaryContainer,
        onPrimaryContainer = contrastingContentColor(primaryContainer),
        primaryFixed = lightPalette.primaryContainer,
        primaryFixedDim = lightPalette.primaryLight,
        onPrimaryFixed = Color.Black,
        onPrimaryFixedVariant = Color.Black,
        inversePrimary = AppColors.palette(colorMode, !darkTheme).primary,
        secondary = palette.accentColor,
        onSecondary = contrastingContentColor(palette.accentColor),
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = contrastingContentColor(secondaryContainer),
        secondaryFixed = secondaryFixed,
        secondaryFixedDim = secondaryFixedDim,
        onSecondaryFixed = Color.Black,
        onSecondaryFixedVariant = Color.Black,
        tertiary = palette.primary,
        onTertiary = contrastingContentColor(palette.primary),
        tertiaryContainer = primaryContainer,
        onTertiaryContainer = contrastingContentColor(primaryContainer),
        tertiaryFixed = lightPalette.primaryContainer,
        tertiaryFixedDim = lightPalette.primaryLight,
        onTertiaryFixed = Color.Black,
        onTertiaryFixedVariant = Color.Black,
        background = background,
        onBackground = onSurface,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = lerp(surface, palette.primary, if (darkTheme) 0.12f else 0.08f),
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = palette.primary,
        surfaceBright = lerp(surface, Color.White, if (darkTheme) 0.09f else 0f),
        surfaceDim = lerp(surface, Color.Black, if (darkTheme) 0.2f else 0.08f),
        surfaceContainerLowest = if (darkTheme) background else Color.White,
        surfaceContainerLow = lerp(background, surface, 0.7f),
        surfaceContainer = lerp(surface, palette.primary, if (darkTheme) 0.045f else 0.025f),
        surfaceContainerHigh = lerp(surface, palette.primary, if (darkTheme) 0.08f else 0.05f),
        surfaceContainerHighest = lerp(surface, palette.primary, if (darkTheme) 0.12f else 0.08f),
        outline = if (darkTheme) Color(0xFF858B97) else Color(0xFF737985),
        outlineVariant = lerp(surface, onSurface, if (darkTheme) 0.18f else 0.13f),
        inverseSurface = if (darkTheme) Color(0xFFE8EAF0) else Color(0xFF292C34),
        inverseOnSurface = if (darkTheme) Color(0xFF292C34) else Color(0xFFE8EAF0),
        error = error,
        onError = contrastingContentColor(error),
        errorContainer = errorContainer,
        onErrorContainer = contrastingContentColor(errorContainer),
        scrim = Color.Black,
    )
}

internal fun contrastingContentColor(background: Color): Color = if (background.luminance() > 0.179f) Color.Black else Color.White

private val AppTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = (-1).sp,
    ),
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 38.sp, letterSpacing = (-0.6).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 34.sp, letterSpacing = (-0.5).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 30.sp, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AppTheme(
    themeColorMode: ProfileThemeColorMode,
    darkTheme: Boolean = isSystemInDarkTheme(),
    liquidGlassEnabled: Boolean = false,
    content: @Composable () -> Unit,
) {
    AppColors.applyTheme(themeColorMode, darkTheme)
    val colorScheme = remember(themeColorMode, darkTheme, liquidGlassEnabled) {
        buildAppColorScheme(themeColorMode, darkTheme, liquidGlassEnabled)
    }
    CompositionLocalProvider(LocalLiquidGlassEnabled provides liquidGlassEnabled) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}

@Composable
fun isAppInDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f
