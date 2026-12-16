package com.example.clubsrating.utils

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.clubsrating.presentation.settings.ProfileThemeColorMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppThemeTest {
    @Test
    fun textRolesHaveAccessibleContrastInEveryTheme() {
        ProfileThemeColorMode.entries.forEach { mode ->
            listOf(false, true).forEach { dark ->
                val colors = buildAppColorScheme(mode, dark)
                val pairs = mapOf(
                    "primary" to (colors.primary to colors.onPrimary),
                    "primaryContainer" to (colors.primaryContainer to colors.onPrimaryContainer),
                    "primaryText" to (colors.surfaceContainerLow to colors.primary),
                    "primaryFixed" to (colors.primaryFixed to colors.onPrimaryFixed),
                    "primaryFixedDim" to (colors.primaryFixedDim to colors.onPrimaryFixedVariant),
                    "secondary" to (colors.secondary to colors.onSecondary),
                    "secondaryContainer" to (colors.secondaryContainer to colors.onSecondaryContainer),
                    "secondaryFixed" to (colors.secondaryFixed to colors.onSecondaryFixed),
                    "secondaryFixedDim" to (colors.secondaryFixedDim to colors.onSecondaryFixedVariant),
                    "tertiaryFixed" to (colors.tertiaryFixed to colors.onTertiaryFixed),
                    "tertiaryFixedDim" to (colors.tertiaryFixedDim to colors.onTertiaryFixedVariant),
                    "background" to (colors.background to colors.onBackground),
                    "surface" to (colors.surface to colors.onSurface),
                    "surfaceVariant" to (colors.surfaceVariant to colors.onSurfaceVariant),
                    "surfaceContainerHighest" to (colors.surfaceContainerHighest to colors.onSurface),
                    "inverseSurface" to (colors.inverseSurface to colors.inverseOnSurface),
                    "error" to (colors.error to colors.onError),
                    "errorContainer" to (colors.errorContainer to colors.onErrorContainer),
                )
                pairs.forEach { (role, pair) ->
                    val (background, foreground) = pair
                    assertEquals(1f, background.alpha, "$mode / dark=$dark / $role must be opaque")
                    assertTrue(
                        contrast(background, foreground) >= 4.5f,
                        "$mode / dark=$dark / $role must have at least 4.5:1 text contrast",
                    )
                }
            }
        }
    }

    @Test
    fun materialRolesFollowTheSelectedPalette() {
        ProfileThemeColorMode.entries.forEach { mode ->
            listOf(false, true).forEach { dark ->
                val colors = buildAppColorScheme(mode, dark)
                assertEquals(AppColors.previewPalette(mode, dark).primary, colors.primary)
                assertEquals(colors.primary, colors.surfaceTint)
                assertEquals(colors.primary, colors.tertiary)
                assertEquals(AppColors.previewPalette(mode, !dark).primary, colors.inversePrimary)
                assertEquals(dark, colors.background.luminance() < 0.5f)
            }
        }
    }

    @Test
    fun buildingAnotherThemeDoesNotChangeAnExistingScheme() {
        val green = buildAppColorScheme(ProfileThemeColorMode.GREEN, false)
        buildAppColorScheme(ProfileThemeColorMode.CYBER, true)
        val repeated = buildAppColorScheme(ProfileThemeColorMode.GREEN, false)
        assertEquals(green.primary, repeated.primary)
        assertEquals(green.primaryContainer, repeated.primaryContainer)
        assertEquals(green.background, repeated.background)
        assertEquals(green.surface, repeated.surface)
        assertEquals(green.secondary, repeated.secondary)
    }

    private fun contrast(
        first: Color,
        second: Color,
    ): Float {
        val firstLuminance = first.luminance()
        val secondLuminance = second.luminance()
        return (maxOf(firstLuminance, secondLuminance) + 0.05f) / (minOf(firstLuminance, secondLuminance) + 0.05f)
    }
}
