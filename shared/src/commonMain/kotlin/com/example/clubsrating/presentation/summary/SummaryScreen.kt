package com.example.clubsrating.presentation.summary

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.summary_empty_desc
import clubsrating.composeapp.generated.resources.summary_empty_title
import clubsrating.composeapp.generated.resources.summary_loading
import clubsrating.composeapp.generated.resources.summary_status_calculating
import clubsrating.composeapp.generated.resources.summary_status_waiting_text
import clubsrating.composeapp.generated.resources.summary_status_waiting_title
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.application.LocalFloatingBottomBarInset
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.components.PlayerSummaryBar
import com.example.clubsrating.components.SkeletonBlock
import com.example.clubsrating.components.error.LocalAppErrorSheet
import com.example.clubsrating.components.error.ReportScreenError
import com.example.clubsrating.components.rememberSkeletonColor
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.feature.poll.domain.model.PlayerSummary
import com.example.clubsrating.feature.poll.domain.model.PotdWinner
import com.example.clubsrating.presentation.summary.components.PotdWinnerBanner
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource

@Composable
fun SummaryScreen(
    currentPlayerName: String,
    onNavigateToPlayerDetails: (String) -> Unit,
    viewModel: SummaryViewModel,
) {
    TrackScreenView(AnalyticsScreen.SUMMARY)

    val state = viewModel.state
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(state.hasResultArrived) {
        if (!state.hasResultArrived) return@LaunchedEffect
        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
        viewModel.onEvent(SummaryScreenEvent.ConsumeResultArrived)
    }
    val errorSheet = LocalAppErrorSheet.current
    ReportScreenError(
        key = "summary",
        error = state.screenError,
        isLoading = state.isLoading,
        onRetry = { viewModel.onEvent(SummaryScreenEvent.RefreshSummaryScreen) },
    )

    SummaryScreenContent(state, currentPlayerName, onNavigateToPlayerDetails) {
        errorSheet.onUserRetry("summary")
        viewModel.onEvent(SummaryScreenEvent.RefreshSummaryScreen)
    }
}

internal fun isSummaryCurrentPlayer(
    playerName: String,
    currentPlayerName: String,
): Boolean = playerName.equals(currentPlayerName, ignoreCase = true)

@Composable
internal fun SummaryScreenContent(
    state: SummaryViewState,
    currentPlayerName: String,
    onNavigateToPlayerDetails: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    val floatingBottomBarInset = LocalFloatingBottomBarInset.current
    val isRefreshing = state.isLoading && state.summaryEntries.isNotEmpty()

    Box(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            state = rememberPullToRefreshState(),
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
            ) {
                RoundStatus(state.roundStatus)
                when {
                    // Only while there is nothing to show yet: a refresh keeps the list and uses the pull indicator.
                    state.isLoading && state.summaryEntries.isEmpty() -> SummarySkeleton()

                    state.summaryEntries.isEmpty() -> {
                        EmptySummaryScreenComponent()
                    }

                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 312.dp),
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(
                                top = DimensionsImplementation.spacing.spacingS,
                                bottom = floatingBottomBarInset,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
                            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
                        ) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                PotdWinnerBanner(winner = state.currentPotdWinner)
                            }

                            itemsIndexed(
                                items = state.summaryEntries,
                                key = { _, summaryEntry -> summaryEntry.playerName },
                            ) { index, summaryEntry ->
                                // Cards glide to their new place when a result changes the ranking.
                                Box(Modifier.animateItem()) {
                                    PlayerSummaryBar(
                                        summary = summaryEntry,
                                        isHighlighted = isSummaryCurrentPlayer(summaryEntry.playerName, currentPlayerName),
                                        onClick = { onNavigateToPlayerDetails(summaryEntry.playerName) },
                                        place = index + 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Says what is still going to happen to the results below, and folds away once it has. */
@Composable
private fun RoundStatus(status: SummaryRoundStatus?) {
    // Kept while the card folds away, when [status] is already null.
    var shown by remember { mutableStateOf(status) }
    if (status != null) shown = status
    AnimatedVisibility(
        visible = status != null,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        shown?.let { RoundStatusCard(it) }
    }
}

@Composable
private fun RoundStatusCard(status: SummaryRoundStatus) {
    val spacing = DimensionsImplementation.spacing
    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = spacing.spacingS)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(spacing.spacingXS),
        ) {
            when (status) {
                SummaryRoundStatus.WAITING_FOR_OTHERS -> Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.spacingXS),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(Res.string.summary_status_waiting_title), style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = stringResource(Res.string.summary_status_waiting_text),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                SummaryRoundStatus.CALCULATING -> {
                    Text(stringResource(Res.string.summary_status_calculating), style = MaterialTheme.typography.titleMedium)
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                }
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun SummaryWaitingPreview() {
    AppPreview {
        SummaryScreenContent(
            SummaryViewState.empty().copy(
                summaryEntries = listOf(PlayerSummary("Alex", ratingCount = 24, averageRating = 8.7)),
                roundStatus = SummaryRoundStatus.WAITING_FOR_OTHERS,
            ),
            "Alex",
            {},
            {},
        )
    }
}

@ScreenPreviews
@Composable
private fun SummaryCalculatingPreview() {
    AppPreview {
        SummaryScreenContent(
            SummaryViewState.empty().copy(
                summaryEntries = listOf(PlayerSummary("Alex", ratingCount = 24, averageRating = 8.7)),
                roundStatus = SummaryRoundStatus.CALCULATING,
            ),
            "Alex",
            {},
            {},
        )
    }
}

/** Placeholders in the shape of the winner banner and the player cards. */
@Composable
private fun SummarySkeleton() {
    val spacing = DimensionsImplementation.spacing
    val label = stringResource(Res.string.summary_loading)
    val color = rememberSkeletonColor()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState(), enabled = false)
            .padding(top = spacing.spacingS)
            .clearAndSetSemantics {
                contentDescription = label
                liveRegion = LiveRegionMode.Polite
            },
        verticalArrangement = Arrangement.spacedBy(spacing.spacingS),
    ) {
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(spacing.spacingS),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.spacingXXS),
            ) {
                SkeletonBlock(color, Modifier.fillMaxWidth(0.55f).height(26.dp))
                SkeletonBlock(color, Modifier.fillMaxWidth(0.25f).height(20.dp))
            }
        }
        repeat(5) {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(spacing.spacingS),
                    verticalArrangement = Arrangement.spacedBy(spacing.spacingXS),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SkeletonBlock(color, Modifier.size(32.dp))
                        Spacer(Modifier.width(spacing.spacingXXS))
                        SkeletonBlock(color, Modifier.width(120.dp).height(20.dp))
                        Spacer(Modifier.weight(1f))
                        SkeletonBlock(color, Modifier.width(44.dp).height(28.dp))
                    }
                    SkeletonBlock(color, Modifier.fillMaxWidth().height(spacing.spacingXS))
                }
            }
        }
    }
}

@Composable
fun EmptySummaryScreenComponent() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        AppStateHeader(
            title = stringResource(Res.string.summary_empty_title),
            description = stringResource(Res.string.summary_empty_desc),
            icon = Icons.Outlined.Info,
        )
    }
}

@Composable
@ScreenPreviews
fun EmptySummaryScreenComponentPreview() {
    AppPreview {
        EmptySummaryScreenComponent()
    }
}

@ScreenPreviews
@Composable
private fun SummaryScreenPreview() {
    AppPreview {
        SummaryScreenContent(
            SummaryViewState.empty().copy(
                summaryEntries =
                listOf(
                    PlayerSummary("Alex", ratingCount = 24, averageRating = 8.7),
                    PlayerSummary("Sam", ratingCount = 18, averageRating = 8.2),
                    PlayerSummary("Jordan", ratingCount = 21, averageRating = 7.9),
                ),
                currentPotdWinner = PotdWinner("Alex", "preview", 5, 1792454400000L),
            ),
            "Alex",
            {},
            {},
        )
    }
}

@ScreenPreviews
@Composable
private fun SummaryLoadingPreview() {
    AppPreview { SummaryScreenContent(SummaryViewState.empty().copy(isLoading = true), "Alex", {}, {}) }
}
