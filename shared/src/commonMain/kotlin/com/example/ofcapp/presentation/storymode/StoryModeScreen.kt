package com.example.ofcapp.presentation.storymode

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.appDesignStyle
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import kotlinx.coroutines.launch
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.onboarding_next_page
import ofcapp.composeapp.generated.resources.onboarding_page_progress
import ofcapp.composeapp.generated.resources.onboarding_previous_page
import org.jetbrains.compose.resources.stringResource

private const val STORY_PAGE_DURATION_MILLIS = 7_000

@Composable
internal fun StoryModeScreen(
    pageCount: Int,
    finishButtonText: String,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    pageContent: @Composable (Int) -> Unit,
) {
    if (pageCount <= 0) return
    val style = appDesignStyle()

    val pagerState = rememberPagerState(pageCount = { pageCount })
    val coroutineScope = rememberCoroutineScope()
    val pageProgress = remember { Animatable(0f) }
    val previousPageLabel = stringResource(Res.string.onboarding_previous_page)
    val nextPageLabel = stringResource(Res.string.onboarding_next_page)

    LaunchedEffect(pagerState.settledPage) {
        val page = pagerState.settledPage
        pageProgress.snapTo(0f)
        pageProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = STORY_PAGE_DURATION_MILLIS),
        )
        if (page < pageCount - 1) {
            pagerState.animateScrollToPage(page + 1)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().background(style.backgroundBrush).padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StoryProgressIndicator(
                pagerState = pagerState,
                pageCount = pageCount,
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
                modifier = Modifier.fillMaxWidth().weight(1f),
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                ) { pageIndex ->
                    pageContent(pageIndex)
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
                                    enabled = pagerState.settledPage < pageCount - 1,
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

            val isLastPage = pagerState.currentPage == pageCount - 1
            PrimaryButton(
                text = finishButtonText,
                enabled = isLastPage,
                onClick = onFinish,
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
                modifier = Modifier.weight(1f).height(4.dp).clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Butt,
                drawStopIndicator = {},
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun StoryModeScreenPreview(
    pageCount: Int = 3,
    finishButtonText: String = "Finish",
    onFinish: () -> Unit = {},
) {
    StoryModeScreen(
        pageCount = pageCount,
        finishButtonText = finishButtonText,
        onFinish = onFinish,
    ) { pageIndex ->
        Text(
            text = "Page ${pageIndex + 1}",
            style = MaterialTheme.typography.headlineLarge,
        )
    }
}
