package com.example.ofcapp.presentation.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import com.example.ofcapp.utils.preview.ScreenPreviews
import kotlinx.coroutines.launch
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.onboarding_1_0
import ofcapp.composeapp.generated.resources.onboarding_1_1
import ofcapp.composeapp.generated.resources.onboarding_2_0
import ofcapp.composeapp.generated.resources.onboarding_2_1
import ofcapp.composeapp.generated.resources.onboarding_3_0
import ofcapp.composeapp.generated.resources.onboarding_3_1
import ofcapp.composeapp.generated.resources.onboarding_3_2
import ofcapp.composeapp.generated.resources.onboarding_4_0
import ofcapp.composeapp.generated.resources.onboarding_button_next
import ofcapp.composeapp.generated.resources.onboarding_button_to_login
import ofcapp.composeapp.generated.resources.onboarding_page1_description
import ofcapp.composeapp.generated.resources.onboarding_page1_title
import ofcapp.composeapp.generated.resources.onboarding_page2_description
import ofcapp.composeapp.generated.resources.onboarding_page2_title
import ofcapp.composeapp.generated.resources.onboarding_page3_description
import ofcapp.composeapp.generated.resources.onboarding_page3_title
import ofcapp.composeapp.generated.resources.onboarding_page4_description
import ofcapp.composeapp.generated.resources.onboarding_page4_title
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

// ---------------------------------------------------------------------------
// Datenmodell für eine Tour-Seite
// ---------------------------------------------------------------------------

private data class TourPageData(val title: String, val description: String, val images: List<DrawableResource>, val buttonText: String)

@Composable
private fun rememberTourPages(): List<TourPageData> = listOf(
    TourPageData(
        title = stringResource(Res.string.onboarding_page1_title),
        description = stringResource(Res.string.onboarding_page1_description),
        images =
        listOf(
            Res.drawable.onboarding_1_0,
            Res.drawable.onboarding_1_1,
        ),
        buttonText = stringResource(Res.string.onboarding_button_next),
    ),
    TourPageData(
        title = stringResource(Res.string.onboarding_page2_title),
        description = stringResource(Res.string.onboarding_page2_description),
        images =
        listOf(
            Res.drawable.onboarding_2_0,
            Res.drawable.onboarding_2_1,
        ),
        buttonText = stringResource(Res.string.onboarding_button_next),
    ),
    TourPageData(
        title = stringResource(Res.string.onboarding_page3_title),
        description = stringResource(Res.string.onboarding_page3_description),
        images =
        listOf(
            Res.drawable.onboarding_3_0,
            Res.drawable.onboarding_3_1,
            Res.drawable.onboarding_3_2,
        ),
        buttonText = stringResource(Res.string.onboarding_button_next),
    ),
    TourPageData(
        title = stringResource(Res.string.onboarding_page4_title),
        description = stringResource(Res.string.onboarding_page4_description),
        images = listOf(Res.drawable.onboarding_4_0),
        buttonText = stringResource(Res.string.onboarding_button_to_login),
    ),
)

// ---------------------------------------------------------------------------
// Haupt-Screen
// ---------------------------------------------------------------------------

@Composable
fun AppTourScreen(onFinishTour: () -> Unit) {
    val tourPages = rememberTourPages()
    val pagerState = rememberPagerState(pageCount = { tourPages.size })
    val coroutineScope = rememberCoroutineScope()

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HorizontalPager(
                state = pagerState,
                modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { pageIndex ->
                TourPageContent(
                    page = tourPages[pageIndex],
                    onButtonClick = {
                        if (pageIndex < tourPages.lastIndex) {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pageIndex + 1)
                            }
                        } else {
                            onFinishTour()
                        }
                    },
                )
            }

            // Seiten-Indikator-Punkte
            PagerDotIndicator(
                pagerState = pagerState,
                pageCount = tourPages.size,
                modifier = Modifier.padding(vertical = DimensionsImplementation.spacing.spacingS),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Inhalt einer einzelnen Tour-Seite
// ---------------------------------------------------------------------------

@Composable
private fun TourPageContent(
    page: TourPageData,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(DimensionsImplementation.spacing.spacingS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        // Titel
        Text(
            text = page.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground,
        )

        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))

        // Beschreibung
        Text(
            text = page.description,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
        )

        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))

        // Screenshot-Bereich – nimmt den meisten verfügbaren Platz ein
        TourPageImages(
            images = page.images,
            modifier =
            Modifier
                .weight(0.75f)
                .fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))

        // Action-Button
        PrimaryButton(
            text = page.buttonText,
            onClick = onButtonClick,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

// ---------------------------------------------------------------------------
// Screenshot-Layout (1 / 2 / 3 Bilder)
// ---------------------------------------------------------------------------

@Composable
fun TourPageImages(
    images: List<DrawableResource>,
    modifier: Modifier = Modifier,
) {
    when (images.size) {
        1 -> {
            // Einzelnes Bild – zentriert, volle Breite
            Image(
                painter = painterResource(images[0]),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = modifier.padding(horizontal = DimensionsImplementation.spacing.spacingXXS),
            )
        }

        2 -> {
            // Zwei Bilder nebeneinander
            Row(
                modifier = modifier,
                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                images.forEach { imageRes ->
                    Image(
                        painter = painterResource(imageRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(DimensionsImplementation.spacing.spacing3XS),
                    )
                }
            }
        }

        3 -> {
            // Erstes Bild oben (volle Breite), zwei weitere unten nebeneinander
            Column(
                modifier = modifier,
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    images.take(2).forEach { imageRes ->
                        Image(
                            painter = painterResource(imageRes),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }

                Image(
                    painter = painterResource(images[2]),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = DimensionsImplementation.spacing.spacingXXS),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Pager-Punkt-Indikator
// ---------------------------------------------------------------------------

@Composable
fun PagerDotIndicator(
    pagerState: PagerState,
    pageCount: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { index ->
            val isSelected = pagerState.currentPage == index
            val width by animateDpAsState(if (isSelected) 28.dp else 8.dp, label = "PagerIndicatorWidth")
            val color by animateColorAsState(
                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                label = "PagerIndicatorColor",
            )
            Box(
                modifier =
                Modifier
                    .padding(horizontal = DimensionsImplementation.spacing.spacing3XS)
                    .width(width)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            if (index < pageCount - 1) Spacer(modifier = Modifier.width(DimensionsImplementation.spacing.spacing3XS))
        }
    }
}

@ScreenPreviews
@Composable
private fun AppTourScreenPreview() {
    AppPreview { AppTourScreen(onFinishTour = {}) }
}

@ScreenPreviews
@Composable
private fun TourPageContentPreview() {
    AppPreview { TourPageContent(rememberTourPages().last(), {}) }
}

@ComponentPreviews
@Composable
private fun PagerDotIndicatorPreview() {
    AppPreview { PagerDotIndicator(rememberPagerState(initialPage = 1) { 4 }, 4) }
}

@ComponentPreviews
@Composable
private fun TourPageImagesPreview() {
    AppPreview { TourPageImages(rememberTourPages().first().images) }
}
