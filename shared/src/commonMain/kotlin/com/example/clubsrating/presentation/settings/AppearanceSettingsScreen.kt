package com.example.clubsrating.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.settings_experimental_description
import clubsrating.composeapp.generated.resources.settings_experimental_title
import clubsrating.composeapp.generated.resources.settings_theme_card_title
import clubsrating.composeapp.generated.resources.settings_theme_color_card_title
import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.AnalyticsParamKey
import com.example.clubsrating.analytics.SettingsAnalyticsEvent
import com.example.clubsrating.application.LocalFloatingBottomBarInset
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource

/** App design, colour theme and the experimental features, reached from the settings. */
@Composable
fun AppearanceSettingsScreen(
    selectedThemeMode: ProfileThemeMode,
    selectedThemeColorMode: ProfileThemeColorMode,
    onThemeModeChanged: (ProfileThemeMode) -> Unit,
    onThemeColorModeChanged: (ProfileThemeColorMode) -> Unit,
    onNavigateToExperimental: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = DimensionsImplementation.spacing.spacingS,
            bottom = LocalFloatingBottomBarInset.current,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
    ) {
        item {
            ProfileThemeModeItem(
                title = stringResource(Res.string.settings_theme_card_title),
                selectedMode = selectedThemeMode,
                onModeChanged = { mode ->
                    AnalyticsManager.logEvent(
                        SettingsAnalyticsEvent.THEME_MODE_CHANGED,
                        mapOf(AnalyticsParamKey.THEME_MODE to mode.name.lowercase()),
                    )
                    onThemeModeChanged(mode)
                },
            )
        }
        item {
            ProfileThemeColorModeItem(
                title = stringResource(Res.string.settings_theme_color_card_title),
                selectedThemeMode = selectedThemeMode,
                selectedMode = selectedThemeColorMode,
                onModeChanged = { mode ->
                    AnalyticsManager.logEvent(
                        SettingsAnalyticsEvent.THEME_COLOR_MODE_CHANGED,
                        mapOf(AnalyticsParamKey.THEME_COLOR_MODE to mode.name.lowercase()),
                    )
                    onThemeColorModeChanged(mode)
                },
            )
        }
        item {
            ActionCard(
                title = stringResource(Res.string.settings_experimental_title),
                description = stringResource(Res.string.settings_experimental_description),
                onClick = onNavigateToExperimental,
            )
        }
    }
}

@ScreenPreviews
@Composable
private fun AppearanceSettingsPreview() {
    AppPreview {
        AppearanceSettingsScreen(
            selectedThemeMode = ProfileThemeMode.SYSTEM,
            selectedThemeColorMode = ProfileThemeColorMode.GREEN,
            onThemeModeChanged = {},
            onThemeColorModeChanged = {},
            onNavigateToExperimental = {},
        )
    }
}
