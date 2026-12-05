package com.example.ofcapp.presentation.summary.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.components.AppCard
import com.example.ofcapp.components.BottomSheet
import com.example.ofcapp.components.LineChart
import com.example.ofcapp.components.StatsSectionHeader
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.presentation.onboarding.PagerDotIndicator
import com.example.ofcapp.presentation.previewRatingEntries
import com.example.ofcapp.presentation.summary.components.PlayerMatchSummaryCard
import com.example.ofcapp.presentation.summary.components.RecentMatchStatsChart
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import com.example.ofcapp.utils.preview.ScreenPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.player_ratings_ea_section_title
import ofcapp.composeapp.generated.resources.player_ratings_invalid_info_message
import ofcapp.composeapp.generated.resources.player_ratings_invalid_info_title
import ofcapp.composeapp.generated.resources.player_ratings_last_match
import ofcapp.composeapp.generated.resources.player_ratings_no_data
import ofcapp.composeapp.generated.resources.player_ratings_overview
import ofcapp.composeapp.generated.resources.player_ratings_potd
import ofcapp.composeapp.generated.resources.player_ratings_potd_subtitle
import ofcapp.composeapp.generated.resources.player_ratings_rating_rounds
import ofcapp.composeapp.generated.resources.player_ratings_team_section_title
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

@Composable
fun PlayerRatingsDetailScreen(viewModel: PlayerRatingsDetailViewModel) {
    TrackScreenView(AnalyticsScreen.PLAYER_RATINGS_DETAIL)

    val state = viewModel.state

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            viewModel.onEvent(PlayerRatingsDetailScreenEvent.ConsumeErrorMessage)
        }
    }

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
                CircularProgressIndicator(color = AppColors.PrimaryColor)
            }
        } else {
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
                        Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))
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
                        Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))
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
                                Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))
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
                        LineChart(entries = allEntries)
                    }
                }
                item {
                    Column {
                        Spacer(Modifier.height(DimensionsImplementation.spacing.spacingXS))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(DimensionsImplementation.spacing.spacingM))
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
            .fillMaxHeight(),
    ) {
        Column(Modifier.padding(DimensionsImplementation.spacing.spacingS)) {
            Text(
                title.uppercase(),
                style = AppTextStyles.labelSmallBold(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            subtitle?.let {
                Spacer(Modifier.height(DimensionsImplementation.spacing.spacing4XS))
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
                    color = AppColors.PrimaryColor,
                )
            }
        }
    }
}
