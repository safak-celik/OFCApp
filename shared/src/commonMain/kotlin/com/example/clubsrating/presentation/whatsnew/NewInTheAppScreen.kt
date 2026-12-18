package com.example.clubsrating.presentation.whatsnew

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.FeatureAnalyticsEvent
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.dimensions.VerticalSpacerM
import com.example.clubsrating.presentation.onboarding.TourPageImages
import com.example.clubsrating.presentation.storymode.StoryModeScreen
import com.example.clubsrating.utils.AppTextStyles
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import com.example.clubsrating.utils.rememberKoinGet

// ---------------------------------------------------------------------------
// Einstiegspunkt – holt das ViewModel via Koin
// ---------------------------------------------------------------------------

@Composable
fun NewInTheAppScreen(onDismiss: () -> Unit) {
    TrackScreenView(AnalyticsScreen.WHATS_NEW)
    val viewModel: NewInTheAppViewModel = rememberKoinGet()
    NewInTheAppScreenContent(
        state = viewModel.state,
        onDismiss = {
            AnalyticsManager.logEvent(FeatureAnalyticsEvent.WHATS_NEW_DISMISSED)
            viewModel.onEvent(NewInTheAppEvent.DismissWhatsNew)
            onDismiss()
        },
    )
}

// ---------------------------------------------------------------------------
// Reine UI-Funktion (einfach testbar ohne ViewModel)
// ---------------------------------------------------------------------------

@Composable
internal fun NewInTheAppScreenContent(
    state: NewInTheAppViewState,
    onDismiss: () -> Unit,
) {
    StoryModeScreen(
        pageCount = state.pages.size,
        finishButtonText = "Los geht's! 🚀",
        onFinish = onDismiss,
    ) { pageIndex ->
        NewFeaturePageContent(page = state.pages[pageIndex])
    }
}

// ---------------------------------------------------------------------------
// Inhalt einer einzelnen Feature-Seite
// ---------------------------------------------------------------------------

@Composable
private fun NewFeaturePageContent(
    page: NewFeaturePageUiModel,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingM),
    ) {
        // Image
        if (page.images != null) {
            TourPageImages(
                images = page.images,
                modifier = Modifier.fillMaxSize(0.6f),
            )
        } else {
            VerticalSpacerM()
        }

        // Titel
        Text(
            text = page.title,
            modifier = Modifier.semantics { heading() },
            style = AppTextStyles.headlineSmallBold(),
            textAlign = TextAlign.Center,
        )

        // Beschreibung
        Text(
            text = page.description,
            style = AppTextStyles.bodyMedium(),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
        )
        Spacer(modifier = Modifier.weight(1f))
    }
}

@ScreenPreviews
@Composable
private fun NewInTheAppScreenContentPreview() {
    AppPreview {
        NewInTheAppScreenContent(
            state =
            NewInTheAppViewState(
                shouldShow = true,
                currentVersion = "2.1.1",
                pages =
                listOf(
                    NewFeaturePageUiModel(
                        title = "Version 2.1.1 ist da! 🎉",
                        description = "Performance- und UI-Verbesserungen für euer Team.",
                    ),
                    NewFeaturePageUiModel(
                        title = "Bessere Navigation",
                        description = "Wichtige Bereiche sind jetzt schneller erreichbar.",
                    ),
                ),
            ),
            onDismiss = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun NewFeaturePagePreview() {
    AppPreview {
        NewFeaturePageContent(
            page = NewFeaturePageUiModel("Teamkalender", "Plane gemeinsame Spieltage und sieh, wer dabei ist."),
        )
    }
}
