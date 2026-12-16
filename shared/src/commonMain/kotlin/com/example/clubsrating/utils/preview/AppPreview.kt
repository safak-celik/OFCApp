package com.example.clubsrating.utils.preview

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.clubsrating.application.LocalFloatingBottomBarInset
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.presentation.settings.ProfileThemeColorMode
import com.example.clubsrating.utils.AppTheme

@Target(AnnotationTarget.FUNCTION, AnnotationTarget.ANNOTATION_CLASS)
@Preview(name = "Light", widthDp = 390, heightDp = 844, uiMode = 0x10, locale = "de")
@Preview(name = "Dark", widthDp = 390, heightDp = 844, uiMode = 0x20, locale = "de")
internal annotation class ScreenPreviews

@Target(AnnotationTarget.FUNCTION, AnnotationTarget.ANNOTATION_CLASS)
@Preview(name = "Light", widthDp = 360, uiMode = 0x10, locale = "de")
@Preview(name = "Dark", widthDp = 360, uiMode = 0x20, locale = "de")
internal annotation class ComponentPreviews

@Composable
internal fun AppPreview(
    modifier: Modifier = Modifier,
    darkTheme: Boolean = isSystemInDarkTheme(),
    colorMode: ProfileThemeColorMode = ProfileThemeColorMode.GREEN,
    content: @Composable () -> Unit,
) {
    AppTheme(themeColorMode = colorMode, darkTheme = darkTheme) {
        CompositionLocalProvider(
            LocalInspectionMode provides true,
            LocalFloatingBottomBarInset provides 0.dp,
        ) {
            Surface(modifier = modifier, color = MaterialTheme.colorScheme.background) {
                Box { content() }
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun ThemePalettePreview() {
    Column {
        ProfileThemeColorMode.entries.forEach { colorMode ->
            AppPreview(colorMode = colorMode) {
                AppCard {
                    Column(
                        Modifier.padding(DimensionsImplementation.spacing.spacingXS),
                        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                    ) {
                        Text(colorMode.name, style = MaterialTheme.typography.titleMedium)
                        PrimaryButton(text = "Weiter", onClick = {})
                    }
                }
            }
        }
    }
}
