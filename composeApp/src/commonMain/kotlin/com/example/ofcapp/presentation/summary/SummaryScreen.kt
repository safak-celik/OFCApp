package com.example.ofcapp.presentation.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.components.AppStateHeader
import com.example.ofcapp.components.PlayerSummaryBar
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.domain.model.poll.PlayerSummary
import com.example.ofcapp.domain.model.potd.PotdWinner
import com.example.ofcapp.presentation.summary.components.PotdWinnerBanner
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ScreenPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.summary_empty_desc
import ofcapp.composeapp.generated.resources.summary_empty_title
import ofcapp.composeapp.generated.resources.summary_info
import org.jetbrains.compose.resources.stringResource

@Composable
fun SummaryScreen(
    currentPlayerName: String,
    onNavigateToPlayerDetails: (String) -> Unit,
    viewModel: SummaryViewModel,
) {
    TrackScreenView(AnalyticsScreen.SUMMARY)

    val state = viewModel.state
    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            viewModel.onEvent(SummaryScreenEvent.ConsumeErrorMessage)
        }
    }

    SummaryScreenContent(state, currentPlayerName, onNavigateToPlayerDetails) {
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
                when {
                    state.isLoading && state.summaryEntries.isEmpty() -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
                        }
                    }

                    state.summaryEntries.isEmpty() -> {
                        EmptySummaryScreenComponent()
                    }

                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 312.dp),
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(bottom = floatingBottomBarInset),
                            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
                            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
                        ) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                PotdWinnerBanner(winner = state.currentPotdWinner)
                            }

                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Text(
                                    text = stringResource(Res.string.summary_info),
                                    modifier = Modifier.fillMaxWidth(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            itemsIndexed(
                                items = state.summaryEntries,
                                key = { _, summaryEntry -> summaryEntry.playerName },
                            ) { index, summaryEntry ->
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
