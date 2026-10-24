package com.example.ofcapp.presentation.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.application.withAdditionalBottomPadding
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
import ofcapp.composeapp.generated.resources.summary_loading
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

internal fun summaryColumnCount(availableWidth: Dp): Int = when {
    availableWidth >= 1080.dp -> 3
    availableWidth >= 720.dp -> 2
    else -> 1
}

internal fun isSummaryCurrentPlayer(
    playerName: String,
    currentPlayerName: String,
): Boolean = playerName.equals(currentPlayerName, ignoreCase = true)

@Composable
private fun SummaryScreenContent(
    state: SummaryViewState,
    currentPlayerName: String,
    onNavigateToPlayerDetails: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    val pullToRefreshState = rememberPullToRefreshState()
    val floatingBottomBarInset = LocalFloatingBottomBarInset.current
    val isRefreshing = state.isLoading && state.summaryEntries.isNotEmpty()

    Box(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            state = pullToRefreshState,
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
                            Text(stringResource(Res.string.summary_loading))
                        }
                    }

                    state.summaryEntries.isEmpty() -> {
                        EmptySummaryScreenComponent()
                    }

                    else -> {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val desktopColumnCount = summaryColumnCount(maxWidth)
                            val rows = remember(state.summaryEntries, desktopColumnCount) {
                                if (desktopColumnCount > 1) state.summaryEntries.chunked(desktopColumnCount) else emptyList()
                            }

                            LazyColumn(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                contentPadding =
                                PaddingValues(vertical = DimensionsImplementation.spacing.spacingS)
                                    .withAdditionalBottomPadding(floatingBottomBarInset),
                                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
                            ) {
                                item {
                                    PotdWinnerBanner(winner = state.currentPotdWinner)
                                }

                                item {
                                    Text(
                                        text = stringResource(Res.string.summary_info),
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Center,
                                    )
                                }

                                if (desktopColumnCount > 1) {
                                    itemsIndexed(
                                        items = rows,
                                        key = { rowIndex, row -> "$rowIndex-${row.first().playerName}" },
                                    ) { rowIndex, row ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
                                        ) {
                                            row.forEachIndexed { columnIndex, summaryEntry ->
                                                val absoluteIndex = rowIndex * desktopColumnCount + columnIndex
                                                Box(modifier = Modifier.weight(1f)) {
                                                    PlayerSummaryBar(
                                                        summary = summaryEntry,
                                                        isHighlighted = isSummaryCurrentPlayer(summaryEntry.playerName, currentPlayerName),
                                                        onClick = { onNavigateToPlayerDetails(summaryEntry.playerName) },
                                                        place = absoluteIndex + 1,
                                                    )
                                                }
                                            }

                                            repeat(desktopColumnCount - row.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                } else {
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
    }
}

@Composable
fun EmptySummaryScreenComponent() {
    Box(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center,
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
