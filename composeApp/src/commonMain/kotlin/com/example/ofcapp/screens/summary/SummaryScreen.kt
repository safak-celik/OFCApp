package com.example.ofcapp.screens.summary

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.components.PlayerSummaryBar
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.screens.summary.components.PotdWinnerBanner
import com.example.ofcapp.utils.AppTextStyles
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
    val pullToRefreshState = rememberPullToRefreshState()

    // Pull-to-Refresh-Spinner nur zeigen, wenn bereits Daten vorhanden sind (Refresh)
    // Beim initialen Laden (keine Daten) zeigt der Screen-eigene Spinner
    val isRefreshing = state.isLoading && state.summaryEntries.isNotEmpty()

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            viewModel.onEvent(SummaryScreenEvent.ConsumeErrorMessage)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            state = pullToRefreshState,
            isRefreshing = isRefreshing,
            onRefresh = { viewModel.onEvent(SummaryScreenEvent.RefreshSummaryScreen) },
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier =
                Modifier
                    .fillMaxSize(),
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
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = stringResource(Res.string.summary_empty_title),
                                style = AppTextStyles.titleMediumSemiBold(),
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                            Text(
                                text = stringResource(Res.string.summary_empty_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingM))
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    else -> {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val desktopColumnCount = viewModel.calculateDesktopColumnCount(maxWidth)

                            LazyColumn(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                contentPadding = PaddingValues(vertical = DimensionsImplementation.spacing.spacingS),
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
                                    val rows = state.summaryEntries.chunked(desktopColumnCount)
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
                                                        isHighlighted = viewModel.isCurrentPlayer(summaryEntry.playerName, currentPlayerName),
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
                                            isHighlighted = viewModel.isCurrentPlayer(summaryEntry.playerName, currentPlayerName),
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
