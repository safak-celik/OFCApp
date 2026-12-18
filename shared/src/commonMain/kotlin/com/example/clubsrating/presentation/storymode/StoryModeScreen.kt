package com.example.clubsrating.presentation.storymode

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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.onboarding_next_page
import clubsrating.composeapp.generated.resources.onboarding_page_progress
import clubsrating.composeapp.generated.resources.onboarding_previous_page
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.dimensions.DimensionsImplementation
import kotlinx.coroutines.launch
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
                currentPage = pagerState.settledPage,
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
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    // Arrow keys turn the pages for people with a keyboard; the two halves stay the touch and Tab targets.
                    .onPreviewKeyEvent { event ->
                        val step = when (event.key) {
                            Key.DirectionLeft -> -1
                            Key.DirectionRight -> 1
                            else -> return@onPreviewKeyEvent false
                        }
                        val target = pagerState.settledPage + step
                        if (event.type != KeyEventType.KeyDown || target !in 0 until pageCount) return@onPreviewKeyEvent false
                        coroutineScope.launch { pagerState.animateScrollToPage(target) }
                        true
                    },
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
                            .focusRing(RectangleShape)
                            .clickable(
                                enabled = pagerState.settledPage > 0,
                                onClickLabel = previousPageLabel,
                                role = Role.Button,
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
                            .focusRing(RectangleShape)
                            .clickable(
                                enabled = pagerState.settledPage < pageCount - 1,
                                onClickLabel = nextPageLabel,
                                role = Role.Button,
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
internal fun StoryProgressIndicator(
    currentPage: Int,
    pageCount: Int,
    currentProgress: Float,
    modifier: Modifier = Modifier,
) {
    val progressDescription =
        stringResource(
            Res.string.onboarding_page_progress,
            currentPage + 1,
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
                    index < currentPage -> 1f
                    index > currentPage -> 0f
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
