package com.example.clubsrating.presentation.summary.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.player_ratings_ea_section_title
import clubsrating.composeapp.generated.resources.player_ratings_invalid_info_message
import clubsrating.composeapp.generated.resources.player_ratings_invalid_info_title
import clubsrating.composeapp.generated.resources.player_ratings_last_match
import clubsrating.composeapp.generated.resources.player_ratings_no_data
import clubsrating.composeapp.generated.resources.player_ratings_overview
import clubsrating.composeapp.generated.resources.player_ratings_potd
import clubsrating.composeapp.generated.resources.player_ratings_potd_subtitle
import clubsrating.composeapp.generated.resources.player_ratings_rating_rounds
import clubsrating.composeapp.generated.resources.player_ratings_team_section_title
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.application.LocalFloatingBottomBarInset
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.BottomSheet
import com.example.clubsrating.components.LineChart
import com.example.clubsrating.components.LoadingSpinner
import com.example.clubsrating.components.StatsSectionHeader
import com.example.clubsrating.components.error.ReportScreenError
import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.dimensions.VerticalSpacer4XS
import com.example.clubsrating.dimensions.VerticalSpacerM
import com.example.clubsrating.dimensions.VerticalSpacerS
import com.example.clubsrating.dimensions.VerticalSpacerXS
import com.example.clubsrating.dimensions.VerticalSpacerXXS
import com.example.clubsrating.feature.clubstats.presentation.components.RecentMatchStatsChart
import com.example.clubsrating.presentation.onboarding.PagerDotIndicator
import com.example.clubsrating.presentation.previewRatingEntries
import com.example.clubsrating.presentation.summary.components.PlayerMatchSummaryCard
import com.example.clubsrating.utils.AppColors
import com.example.clubsrating.utils.AppTextStyles
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

@Composable
fun PlayerRatingsDetailScreen(viewModel: PlayerRatingsDetailViewModel) {
    TrackScreenView(AnalyticsScreen.PLAYER_RATINGS_DETAIL)

    val state = viewModel.state

    ReportScreenError(
        key = "player_ratings:${state.playerName}",
        error = state.error?.let { ScreenError(it, hasData = state.monthGroups.isNotEmpty()) },
        isLoading = state.isLoading,
        isSuppressed = state.showInfoInvalidBottomSheet,
        onRetry = { viewModel.onEvent(PlayerRatingsDetailScreenEvent.RefreshRatingsScreen) },
    )

    PlayerRatingsDetailScreenContent(state, viewModel::onEvent)
}

@Composable
private fun PlayerRatingsDetailScreenContent(
    state: PlayerRatingsDetailViewState,
    onEvent: (PlayerRatingsDetailScreenEvent) -> Unit,
) {
    val allEntries = remember(state.monthGroups) { state.monthGroups.flatMap { it.entries } }
    val recentMatches = remember(allEntries) { allEntries.distinctBy { it.pollId }.take(10) }
    val floatingBottomBarInset = LocalFloatingBottomBarInset.current

    Box(modifier = Modifier.fillMaxSize()) {
        // Lade- und Leerzustände (vereinfacht dargestellt)
        if (state.isLoading && state.monthGroups.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LoadingSpinner(color = AppColors.PrimaryColor)
            }
        } else {
            PullToRefreshBox(
                state = rememberPullToRefreshState(),
                isRefreshing = state.isLoading,
                onRefresh = { onEvent(PlayerRatingsDetailScreenEvent.RefreshRatingsScreen) },
                modifier = Modifier.fillMaxSize(),
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(
                        top = DimensionsImplementation.spacing.spacingS,
                        bottom = floatingBottomBarInset,
                    ),
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
                ) {
                    item {
                        StatsSectionHeader(
                            title = stringResource(Res.string.player_ratings_team_section_title),
                            icon = Icons.Rounded.HowToVote,
                        )
                    }
                    // 1. STATS DASHBOARD (Zwei Karten nebeneinander)
                    item {
                        Column {
                            Text(
                                modifier = Modifier.fillMaxWidth(),
                                text = stringResource(Res.string.player_ratings_overview),
                                textAlign = TextAlign.Start,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            VerticalSpacerS()
                            Row(
                                modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
                            ) {
                                StatCard(
                                    title = stringResource(Res.string.player_ratings_rating_rounds),
                                    value = state.statistics.pollCount.toString(),
                                    modifier = Modifier.weight(1f),
                                )
                                StatCard(
                                    title = stringResource(Res.string.player_ratings_potd),
                                    value = state.statistics.potdTitleCount.toString(),
                                    subtitle = stringResource(Res.string.player_ratings_potd_subtitle),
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
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            VerticalSpacerS()
                            if (recentMatches.isEmpty()) {
                                // Fallback wenn keine Matches vorhanden sind
                                PlayerMatchSummaryCard(
                                    matchDate = stringResource(Res.string.player_ratings_no_data),
                                    matchAverage = 0.0,
                                    individualRatings = emptyList(),
                                    onInfoClick = { onEvent(PlayerRatingsDetailScreenEvent.OnOpenInvalidRatingBottomSheet) },
                                )
                            } else {
                                val pagerState = rememberPagerState { recentMatches.size }
                                val hasMultipleMatches = recentMatches.size > 1
                                val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                        HorizontalPager(
                                            contentPadding = PaddingValues(horizontal = if (hasMultipleMatches) maxWidth * 0.095f else 0.dp),
                                            pageSpacing = DimensionsImplementation.spacing.spacingS,
                                            state = pagerState,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) { pageIndex ->
                                            val entry = recentMatches[pageIndex]
                                            Box(
                                                modifier = Modifier.graphicsLayer {
                                                    val offset = pageIndex - pagerState.currentPage - pagerState.currentPageOffsetFraction
                                                    val distance = if (hasMultipleMatches) abs(offset).coerceIn(0f, 1f) else 0f
                                                    val scale = 1f - (1f - 0.6f / 0.75f) * distance
                                                    scaleX = scale
                                                    scaleY = scale
                                                    transformOrigin = TransformOrigin(
                                                        pivotFractionX = if ((offset > 0f) == isLtr) 0f else 1f,
                                                        pivotFractionY = 0.5f,
                                                    )
                                                },
                                            ) {
                                                PlayerMatchSummaryCard(
                                                    matchDate = entry.createdAtLabel,
                                                    matchAverage = entry.average,
                                                    individualRatings = entry.ratings,
                                                    onInfoClick = { onEvent(PlayerRatingsDetailScreenEvent.OnOpenInvalidRatingBottomSheet) },
                                                )
                                            }
                                        }
                                    }
                                    // Seite Indikator Dots
                                    VerticalSpacerS()
                                    PagerDotIndicator(
                                        pagerState = pagerState,
                                        pageCount = recentMatches.size,
                                    )
                                }
                            }
                        }
                    }
                    // 3. CHART (fest eingebunden)
                    item {
                        Column {
                            LineChart(
                                entries = allEntries,
                                enablePointInteraction = true,
                            )
                        }
                    }
                    item {
                        Column {
                            VerticalSpacerXS()
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            VerticalSpacerM()
                            StatsSectionHeader(
                                title = stringResource(Res.string.player_ratings_ea_section_title),
                                icon = Icons.Filled.SportsSoccer,
                            )
                        }
                    }
                    item(key = "recent-match-stats") {
                        RecentMatchStatsChart(
                            state = state.recentMatchStats,
                            onMetricSelected = { onEvent(PlayerRatingsDetailScreenEvent.SelectMatchStatMetric(it)) },
                        )
                    }
                }
            }
        }
    }
    if (state.showInfoInvalidBottomSheet) {
        BottomSheet(
            onDismissRequest = { onEvent(PlayerRatingsDetailScreenEvent.OnCloseInvalidRatingBottomSheet) },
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
                VerticalSpacerS()
                Text(
                    text = stringResource(Res.string.player_ratings_invalid_info_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                VerticalSpacerS()
                PlayerMatchSummaryCard(
                    matchDate = "Match Day",
                    matchAverage = 9.0,
                    individualRatings =
                    listOf(
                        IndividualRatingUi(10, true),
                        IndividualRatingUi(10, true),
                        IndividualRatingUi(9, true),
                        IndividualRatingUi(9, true),
                        IndividualRatingUi(9, true),
                        IndividualRatingUi(8, true),
                        IndividualRatingUi(8, true),
                        IndividualRatingUi(1, false),
                        IndividualRatingUi(2, false),
                    ),
                    isClickable = false,
                    onInfoClick = {},
                )
            }
        }
    }
}

private fun previewPlayerRatingsState() = PlayerRatingsDetailViewState.empty("Alex").copy(
    isLoading = false,
    statistics = RatingsStatistics(24, 22, 2, 5, 2, 8.2, PlayerTrendDirection.UP),
    monthGroups =
    listOf(
        PlayerRatingsMonthGroupUi("2026-10", "Oktober 2026", "8.2", 5, true, previewRatingEntries(), 202610),
    ),
)

@ScreenPreviews
@Composable
private fun PlayerRatingsDetailScreenPreview() {
    AppPreview { PlayerRatingsDetailScreenContent(previewPlayerRatingsState(), {}) }
}

@ScreenPreviews
@Composable
private fun PlayerRatingsDetailEmptyPreview() {
    AppPreview { PlayerRatingsDetailScreenContent(PlayerRatingsDetailViewState.empty("Alex").copy(isLoading = false), {}) }
}

@ScreenPreviews
@Composable
private fun PlayerRatingsDetailLoadingPreview() {
    AppPreview { PlayerRatingsDetailScreenContent(PlayerRatingsDetailViewState.empty("Alex"), {}) }
}

@ScreenPreviews
@Composable
private fun PlayerRatingsInvalidSheetPreview() {
    AppPreview { PlayerRatingsDetailScreenContent(previewPlayerRatingsState().copy(showInfoInvalidBottomSheet = true), {}) }
}

@ComponentPreviews
@Composable
private fun StatCardPreview() {
    AppPreview { StatCard("Spieltage", "24", modifier = Modifier.height(120.dp)) }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    AppCard(
        modifier =
        modifier
            .fillMaxWidth()
            .fillMaxHeight().semantics(mergeDescendants = true) {},
    ) {
        Column(Modifier.padding(DimensionsImplementation.spacing.spacingS)) {
            Text(
                title.uppercase(),
                style = AppTextStyles.labelSmallBold(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            subtitle?.let {
                VerticalSpacer4XS()
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            VerticalSpacerXXS()
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    value,
                    style = AppTextStyles.headlineSmallBlack(),
                    color = AppColors.PrimaryColor,
                )
            }
        }
    }
}
