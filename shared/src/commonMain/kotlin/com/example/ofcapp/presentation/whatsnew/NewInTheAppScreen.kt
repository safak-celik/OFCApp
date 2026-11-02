package com.example.ofcapp.presentation.whatsnew

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.FeatureAnalyticsEvent
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.presentation.onboarding.PagerDotIndicator
import com.example.ofcapp.presentation.onboarding.TourPageImages
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ScreenPreviews
import com.example.ofcapp.utils.rememberKoinGet
import kotlinx.coroutines.launch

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
    val pagerState = rememberPagerState(pageCount = { state.pages.size })
    val coroutineScope = rememberCoroutineScope()

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Pager mit den Feature-Seiten
            HorizontalPager(
                state = pagerState,
                modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { pageIndex ->
                val isLastPage = pageIndex == state.pages.lastIndex
                NewFeaturePageContent(
                    page = state.pages[pageIndex],
                    buttonText = if (isLastPage) "Los geht's! 🚀" else "Weiter",
                    onButtonClick = {
                        if (!isLastPage) {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pageIndex + 1)
                            }
                        } else {
                            onDismiss()
                        }
                    },
                )
            }

            // Punkt-Indikator (nur anzeigen, wenn mehr als eine Seite)
            if (state.pages.size > 1) {
                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))
                PagerDotIndicator(
                    pagerState = pagerState,
                    pageCount = state.pages.size,
                    modifier = Modifier.padding(vertical = DimensionsImplementation.spacing.spacingS),
                )
            } else {
                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Inhalt einer einzelnen Feature-Seite
// ---------------------------------------------------------------------------

@Composable
private fun NewFeaturePageContent(
    page: NewFeaturePageUiModel,
    buttonText: String,
    onButtonClick: () -> Unit,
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
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingM))
        }

        // Titel
        Text(
            text = page.title,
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
        // Action-Button
        PrimaryButton(
            text = buttonText,
            onClick = onButtonClick,
            modifier = Modifier.fillMaxWidth().padding(horizontal = DimensionsImplementation.spacing.spacingS),
        )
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
            buttonText = "Weiter",
            onButtonClick = {},
        )
    }
}
