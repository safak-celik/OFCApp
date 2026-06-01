package com.example.ofcapp.screens.summary.details

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.BottomSheet
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.screens.summary.components.PlayerMatchSummaryCard
import com.example.ofcapp.screens.summary.components.PollAverageLineChart
import com.example.ofcapp.utils.AppColors.SoftGreen
import com.example.ofcapp.utils.AppTextStyles
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.player_ratings_invalid_info_message
import ofcapp.composeapp.generated.resources.player_ratings_invalid_info_title
import ofcapp.composeapp.generated.resources.player_ratings_last_match
import ofcapp.composeapp.generated.resources.player_ratings_matches
import ofcapp.composeapp.generated.resources.player_ratings_no_data
import ofcapp.composeapp.generated.resources.player_ratings_overview
import ofcapp.composeapp.generated.resources.player_ratings_potd
import ofcapp.composeapp.generated.resources.player_ratings_potd_subtitle
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerRatingsDetailScreen(viewModel: PlayerRatingsDetailViewModel) {
    val state = viewModel.state
    val allEntries = state.monthGroups.flatMap { it.entries }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            viewModel.onEvent(PlayerRatingsDetailScreenEvent.ConsumeErrorMessage)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Lade- und Leerzustände (vereinfacht dargestellt)
        if (state.isLoading && state.monthGroups.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = SoftGreen)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = DimensionsImplementation.spacing.spacingS),
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
            ) {
                // 1. STATS DASHBOARD (Zwei Karten nebeneinander)
                item {
                    Column {
                        Text(
                            modifier = Modifier.fillMaxWidth(),
                            text = stringResource(Res.string.player_ratings_overview),
                            textAlign = TextAlign.Start,
                            style = AppTextStyles.bodyLargeBold(),
                        )
                        Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
                        ) {
                            StatCard(
                                title = stringResource(Res.string.player_ratings_matches),
                                value = state.statistics.pollCount.toString(),
                                modifier = Modifier.weight(1f),
                            )
                            StatCard(
                                title = stringResource(Res.string.player_ratings_potd),
                                value = state.statistics.potdTitleCount.toString(),
                                subtitle = stringResource(Res.string.player_ratings_potd_subtitle),
                                color = SoftGreen,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // 2. HIGHLIGHT CARD SLIDER (Letzten 3 Matches mit HorizontalPager)
                item {
                    Column {
                        Text(
                            modifier = Modifier.fillMaxWidth(),
                            text = stringResource(Res.string.player_ratings_last_match),
                            textAlign = TextAlign.Start,
                            style = AppTextStyles.bodyLargeBold(),
                        )
                        Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))
                        val recentMatches = allEntries
                            .distinctBy { it.pollId } // Nur einzigartige Umfragen
                            .take(3)
                        if (recentMatches.isEmpty()) {
                            // Fallback wenn keine Matches vorhanden sind
                            PlayerMatchSummaryCard(
                                matchDate = stringResource(Res.string.player_ratings_no_data),
                                matchAverage = 0.0,
                                individualRatings = emptyList(),
                                onInfoClick = { viewModel.onEvent(PlayerRatingsDetailScreenEvent.OnOpenInvalidRatingBottomSheet) },
                            )
                        } else {
                            val pagerState = rememberPagerState { recentMatches.size }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                HorizontalPager(
                                    pageSpacing = DimensionsImplementation.spacing.spacingL,
                                    contentPadding = PaddingValues(horizontal = DimensionsImplementation.spacing.spacing3XS),
                                    state = pagerState,
                                    modifier = Modifier.fillMaxWidth(),
                                ) { pageIndex ->
                                    val entry = recentMatches[pageIndex]
                                    PlayerMatchSummaryCard(
                                        matchDate = entry.createdAtLabel,
                                        matchAverage = entry.average,
                                        individualRatings = entry.ratings,
                                        onInfoClick = { viewModel.onEvent(PlayerRatingsDetailScreenEvent.OnOpenInvalidRatingBottomSheet) },
                                    )
                                }
                                // Seite Indikator Dots
                                Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = DimensionsImplementation.spacing.spacingXS),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    repeat(recentMatches.size) { index ->
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .background(
                                                    color = if (index ==
                                                        pagerState.currentPage
                                                    ) {
                                                        SoftGreen
                                                    } else {
                                                        MaterialTheme.colorScheme.outlineVariant
                                                    },
                                                    shape = CircleShape,
                                                ),
                                        )
                                        if (index < recentMatches.size - 1) {
                                            Spacer(Modifier.width(6.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                // 3. CHART (fest eingebunden)
                item {
                    Column {
                        PollAverageLineChart(entries = allEntries)
                    }
                }
            }
        }
    }
    if (state.showInfoInvalidBottomSheet) {
        BottomSheet(
            onDismissRequest = { viewModel.onEvent(PlayerRatingsDetailScreenEvent.OnCloseInvalidRatingBottomSheet) },
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(Res.string.player_ratings_invalid_info_title),
                    style = AppTextStyles.bodyLargeBold(),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))
                Text(
                    text = stringResource(Res.string.player_ratings_invalid_info_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))
                PlayerMatchSummaryCard(
                    matchDate = "Match Day",
                    matchAverage = 8.5,
                    individualRatings =
                    listOf(
                        IndividualRatingUi(9, true),
                        IndividualRatingUi(8, true),
                        IndividualRatingUi(1, false),
                    ),
                    isClickable = false,
                    onInfoClick = {},
                )
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    color: Color = Color.Unspecified,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth().fillMaxHeight(),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = DimensionsImplementation.spacing.spacing3XS,
    ) {
        Column(Modifier.padding(DimensionsImplementation.spacing.spacingS)) {
            Text(
                title.uppercase(),
                style = AppTextStyles.labelSmallBold(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            subtitle?.let {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(DimensionsImplementation.spacing.spacingXXS))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    value,
                    style = AppTextStyles.headlineSmallBlack(),
                    color = color,
                )
            }
        }
    }
}
