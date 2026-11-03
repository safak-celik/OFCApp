package com.example.ofcapp.presentation.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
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
import ofcapp.composeapp.generated.resources.onboarding_button_to_login
import ofcapp.composeapp.generated.resources.onboarding_next_page
import ofcapp.composeapp.generated.resources.onboarding_page1_description
import ofcapp.composeapp.generated.resources.onboarding_page1_title
import ofcapp.composeapp.generated.resources.onboarding_page2_description
import ofcapp.composeapp.generated.resources.onboarding_page2_title
import ofcapp.composeapp.generated.resources.onboarding_page3_description
import ofcapp.composeapp.generated.resources.onboarding_page3_title
import ofcapp.composeapp.generated.resources.onboarding_page4_description
import ofcapp.composeapp.generated.resources.onboarding_page4_title
import ofcapp.composeapp.generated.resources.onboarding_page5_description
import ofcapp.composeapp.generated.resources.onboarding_page5_title
import ofcapp.composeapp.generated.resources.onboarding_page6_description
import ofcapp.composeapp.generated.resources.onboarding_page6_title
import ofcapp.composeapp.generated.resources.onboarding_page_progress
import ofcapp.composeapp.generated.resources.onboarding_previous_page
import ofcapp.composeapp.generated.resources.tour_calendar
import ofcapp.composeapp.generated.resources.tour_calendar_dark
import ofcapp.composeapp.generated.resources.tour_club_stats
import ofcapp.composeapp.generated.resources.tour_club_stats_dark
import ofcapp.composeapp.generated.resources.tour_lineup
import ofcapp.composeapp.generated.resources.tour_lineup_dark
import ofcapp.composeapp.generated.resources.tour_rating
import ofcapp.composeapp.generated.resources.tour_rating_dark
import ofcapp.composeapp.generated.resources.tour_search
import ofcapp.composeapp.generated.resources.tour_search_dark
import ofcapp.composeapp.generated.resources.tour_summary
import ofcapp.composeapp.generated.resources.tour_summary_dark
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

// ---------------------------------------------------------------------------
// Datenmodell für eine Tour-Seite
// ---------------------------------------------------------------------------

private const val TOUR_PAGE_DURATION_MILLIS = 7_000

private data class TourPageData(val title: String, val description: String, val image: DrawableResource)

@Composable
private fun rememberTourPages(darkTheme: Boolean = isSystemInDarkTheme()): List<TourPageData> = listOf(
    TourPageData(
        title = stringResource(Res.string.onboarding_page1_title),
        description = stringResource(Res.string.onboarding_page1_description),
        image = if (darkTheme) Res.drawable.tour_rating_dark else Res.drawable.tour_rating,
    ),
    TourPageData(
        title = stringResource(Res.string.onboarding_page2_title),
        description = stringResource(Res.string.onboarding_page2_description),
        image = if (darkTheme) Res.drawable.tour_summary_dark else Res.drawable.tour_summary,
    ),
    TourPageData(
        title = stringResource(Res.string.onboarding_page3_title),
        description = stringResource(Res.string.onboarding_page3_description),
        image = if (darkTheme) Res.drawable.tour_calendar_dark else Res.drawable.tour_calendar,
    ),
    TourPageData(
        title = stringResource(Res.string.onboarding_page4_title),
        description = stringResource(Res.string.onboarding_page4_description),
        image = if (darkTheme) Res.drawable.tour_club_stats_dark else Res.drawable.tour_club_stats,
    ),
    TourPageData(
        title = stringResource(Res.string.onboarding_page5_title),
        description = stringResource(Res.string.onboarding_page5_description),
        image = if (darkTheme) Res.drawable.tour_lineup_dark else Res.drawable.tour_lineup,
    ),
    TourPageData(
        title = stringResource(Res.string.onboarding_page6_title),
        description = stringResource(Res.string.onboarding_page6_description),
        image = if (darkTheme) Res.drawable.tour_search_dark else Res.drawable.tour_search,
    ),
)

// ---------------------------------------------------------------------------
// Haupt-Screen
// ---------------------------------------------------------------------------

@Composable
fun AppTourScreen(
    onFinishTour: () -> Unit,
    darkTheme: Boolean = isSystemInDarkTheme(),
) {
    val tourPages = rememberTourPages(darkTheme)
    val pagerState = rememberPagerState(pageCount = { tourPages.size })
    val coroutineScope = rememberCoroutineScope()
    val pageProgress = remember { Animatable(0f) }
    val previousPageLabel = stringResource(Res.string.onboarding_previous_page)
    val nextPageLabel = stringResource(Res.string.onboarding_next_page)

    LaunchedEffect(pagerState.settledPage) {
        val page = pagerState.settledPage
        pageProgress.snapTo(0f)
        pageProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = TOUR_PAGE_DURATION_MILLIS),
        )
        if (page < tourPages.lastIndex) {
            pagerState.animateScrollToPage(page + 1)
        }
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StoryProgressIndicator(
                pagerState = pagerState,
                pageCount = tourPages.size,
                currentProgress = pageProgress.value,
                modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = DimensionsImplementation.spacing.spacingS,
                        vertical = DimensionsImplementation.spacing.spacingS,
                    ),
            )

            Box(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                ) { pageIndex ->
                    TourPageContent(page = tourPages[pageIndex])
                }

                Row(Modifier.fillMaxSize()) {
                    Box(
                        modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                enabled = pagerState.settledPage > 0,
                                onClickLabel = previousPageLabel,
                                interactionSource = null,
                                indication = null,
                            ) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.settledPage - 1)
                                }
                            },
                    )
                    Box(
                        modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                enabled = pagerState.settledPage < tourPages.lastIndex,
                                onClickLabel = nextPageLabel,
                                interactionSource = null,
                                indication = null,
                            ) {
                                val page = pagerState.settledPage
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(page + 1)
                                }
                            },
                    )
                }
            }

            val isLastPage = pagerState.currentPage == tourPages.lastIndex
            PrimaryButton(
                text = stringResource(Res.string.onboarding_button_to_login),
                enabled = isLastPage,
                onClick = onFinishTour,
                modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = DimensionsImplementation.spacing.spacingS,
                        vertical = DimensionsImplementation.spacing.spacingS,
                    )
                    .alpha(if (isLastPage) 1f else 0f)
                    .then(if (isLastPage) Modifier else Modifier.clearAndSetSemantics {}),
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
        TourPageImage(
            image = page.image,
            modifier =
            Modifier
                .weight(0.75f)
                .fillMaxWidth(),
        )
    }
}

// ---------------------------------------------------------------------------
// Screenshot
// ---------------------------------------------------------------------------

@Composable
fun TourPageImage(
    image: DrawableResource,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(image),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.padding(horizontal = DimensionsImplementation.spacing.spacingXXS),
    )
}

@Composable
fun TourPageImages(
    images: List<DrawableResource>,
    modifier: Modifier = Modifier,
) {
    when (images.size) {
        1 -> TourPageImage(images[0], modifier)
        2 -> Row(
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
        3 -> Column(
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

@Composable
private fun StoryProgressIndicator(
    pagerState: PagerState,
    pageCount: Int,
    currentProgress: Float,
    modifier: Modifier = Modifier,
) {
    val progressDescription =
        stringResource(
            Res.string.onboarding_page_progress,
            pagerState.settledPage + 1,
            pageCount,
        )
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = progressDescription },
        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { index ->
            val progress =
                when {
                    index < pagerState.settledPage -> 1f
                    index > pagerState.settledPage -> 0f
                    else -> currentProgress
                }
            LinearProgressIndicator(
                progress = { progress },
                modifier =
                Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Butt,
                drawStopIndicator = {},
            )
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
    AppPreview { TourPageContent(rememberTourPages().last()) }
}

@ComponentPreviews
@Composable
private fun PagerDotIndicatorPreview() {
    AppPreview { PagerDotIndicator(rememberPagerState(initialPage = 1) { 4 }, 4) }
}

@ComponentPreviews
@Composable
private fun TourPageImagePreview() {
    AppPreview { TourPageImage(rememberTourPages().first().image) }
}
