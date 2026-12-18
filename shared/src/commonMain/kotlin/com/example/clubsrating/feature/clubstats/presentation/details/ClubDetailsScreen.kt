package com.example.clubsrating.feature.clubstats.presentation.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.common_retry
import clubsrating.composeapp.generated.resources.lineup_builder_title
import clubsrating.composeapp.generated.resources.not_loaded_desc
import clubsrating.composeapp.generated.resources.not_loaded_stats
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.AnalyticsSource
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.analytics.trackMatchDetails
import com.example.clubsrating.application.LocalFloatingBottomBarInset
import com.example.clubsrating.components.TwoPaneMinWidth
import com.example.clubsrating.components.TwoPaneRow
import com.example.clubsrating.components.error.LocalAppErrorSheet
import com.example.clubsrating.components.error.ReportScreenError
import com.example.clubsrating.components.error.description
import com.example.clubsrating.components.refreshAction
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.domain.repository.SavedLineup
import com.example.clubsrating.feature.clubstats.domain.model.ClubStats
import com.example.clubsrating.feature.clubstats.domain.model.ProClubMatchType
import com.example.clubsrating.feature.clubstats.presentation.ClubStatsPreviewData
import com.example.clubsrating.feature.clubstats.presentation.ClubStatsTopPerformerContent
import com.example.clubsrating.feature.clubstats.presentation.ClubTopPerformerFilter
import com.example.clubsrating.feature.clubstats.presentation.components.ClubStatsHeader
import com.example.clubsrating.feature.clubstats.presentation.components.ClubStatsSkeleton
import com.example.clubsrating.feature.clubstats.presentation.components.ClubStatsStateCard
import com.example.clubsrating.feature.clubstats.presentation.components.EaStaleDataNotice
import com.example.clubsrating.feature.clubstats.presentation.components.RecentResultsSection
import com.example.clubsrating.feature.clubstats.presentation.components.TopPerformerMatchStatsDialog
import com.example.clubsrating.presentation.lineup.LineupScreen
import com.example.clubsrating.presentation.lineup.LineupViewState
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
fun ClubDetailsScreen(viewModel: ClubDetailsViewModel) {
    val state = viewModel.state
    val errorSheet = LocalAppErrorSheet.current
    val errorSheetKey = "club_details:${viewModel.club.platform}:${viewModel.club.eaClubId}"
    ReportScreenError(
        key = errorSheetKey,
        error = state.screenError,
        isLoading = state.isLoading || state.isLoadingResults,
        isSuppressed = state.selectedTopPerformerMatchStats != null,
        onRetry = { viewModel.onEvent(ClubDetailsEvent.Refresh) },
    )
    TrackScreenView(AnalyticsScreen.CLUB_DETAILS)

    ClubDetailsScreenContent(
        viewModel.club,
        state,
        onEvent = { event ->
            if (event is ClubDetailsEvent.Refresh || event is ClubDetailsEvent.ChangeMatchType) errorSheet.onUserRetry(errorSheetKey)
            viewModel.onEvent(event)
        },
        onMatchDetailsOpened = { trackMatchDetails(AnalyticsSource.CLUB_DETAILS) },
    )
}

@Composable
internal fun ClubDetailsScreenContent(
    club: ClubDefinition,
    state: ClubDetailsViewState,
    onEvent: (ClubDetailsEvent) -> Unit,
    onMatchDetailsOpened: () -> Unit = {},
) {
    val bottomInset = LocalFloatingBottomBarInset.current
    val unavailableMessage = stringResource(Res.string.not_loaded_stats)
    val listState = rememberLazyListState()
    val loadedStats = state.stats?.takeIf { !state.isLoadingLineup }
    val showHeaderWithoutStats =
        state.stats == null &&
            !state.isLoading &&
            (state.error != null || !state.isLoadingLineup)

    PullToRefreshBox(
        state = rememberPullToRefreshState(),
        isRefreshing = state.isLoading && state.stats != null,
        onRefresh = { onEvent(ClubDetailsEvent.Refresh) },
        modifier = Modifier.fillMaxSize().refreshAction { onEvent(ClubDetailsEvent.Refresh) },
    ) {
        state.selectedTopPerformerMatchStats?.let { dialogState ->
            TopPerformerMatchStatsDialog(
                state = dialogState,
                onMetricSelected = { onEvent(ClubDetailsEvent.SelectTopPerformerMatchStatMetric(it)) },
                onDismiss = { onEvent(ClubDetailsEvent.CloseTopPerformerMatchStats) },
            )
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val isTwoPane = maxWidth >= TwoPaneMinWidth
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = DimensionsImplementation.spacing.spacingS,
                    bottom = bottomInset + DimensionsImplementation.spacing.spacingS,
                ),
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
            ) {
                if (showHeaderWithoutStats) {
                    item(key = "club-header") {
                        ClubDetailsHeaderItem(club = club, stats = null)
                    }
                }

                when {
                    loadedStats != null && isTwoPane -> item(key = "two-pane") {
                        TwoPaneRow(
                            start = {
                                ClubDetailsHeaderItem(club = club, stats = loadedStats)
                                loadedStats.staleStatsSince?.let { fetchedAt ->
                                    ClubDetailsStaleDataItem(fetchedAt = fetchedAt, onRefresh = { onEvent(ClubDetailsEvent.Refresh) })
                                }
                                ClubDetailsTopPerformersItem(
                                    stats = loadedStats,
                                    selectedFilter = state.selectedFilter,
                                    onFilterChange = { onEvent(ClubDetailsEvent.ChangeFilter(it)) },
                                    onRefresh = { onEvent(ClubDetailsEvent.Refresh) },
                                    onPlayerClick = { onEvent(ClubDetailsEvent.OpenTopPerformerMatchStats(it)) },
                                )
                                state.publicLineup?.let { lineup ->
                                    ClubDetailsPublicLineupTitleItem()
                                    ClubDetailsPublicLineupItem(lineup = lineup)
                                }
                                state.lineupError?.let { error -> ClubDetailsLineupErrorItem(error = error) }
                            },
                            end = {
                                ClubDetailsRecentResultsItem(
                                    club = club,
                                    stats = loadedStats,
                                    selectedMatchType = state.selectedMatchType,
                                    isLoadingResults = state.isLoadingResults,
                                    onMatchTypeChange = { onEvent(ClubDetailsEvent.ChangeMatchType(it)) },
                                    onRefresh = { onEvent(ClubDetailsEvent.Refresh) },
                                    onMatchDetailsOpened = onMatchDetailsOpened,
                                )
                            },
                        )
                    }

                    loadedStats != null -> {
                        item(key = "club-header") {
                            ClubDetailsHeaderItem(club = club, stats = loadedStats)
                        }
                        loadedStats.staleStatsSince?.let { fetchedAt ->
                            item(key = "stats-stale-data") {
                                ClubDetailsStaleDataItem(
                                    fetchedAt = fetchedAt,
                                    onRefresh = { onEvent(ClubDetailsEvent.Refresh) },
                                )
                            }
                        }
                        item(key = "recent-results") {
                            ClubDetailsRecentResultsItem(
                                club = club,
                                stats = loadedStats,
                                selectedMatchType = state.selectedMatchType,
                                isLoadingResults = state.isLoadingResults,
                                onMatchTypeChange = { onEvent(ClubDetailsEvent.ChangeMatchType(it)) },
                                onRefresh = { onEvent(ClubDetailsEvent.Refresh) },
                                onMatchDetailsOpened = onMatchDetailsOpened,
                            )
                        }
                        item(key = "top-performers") {
                            ClubDetailsTopPerformersItem(
                                stats = loadedStats,
                                selectedFilter = state.selectedFilter,
                                onFilterChange = { onEvent(ClubDetailsEvent.ChangeFilter(it)) },
                                onRefresh = { onEvent(ClubDetailsEvent.Refresh) },
                                onPlayerClick = { onEvent(ClubDetailsEvent.OpenTopPerformerMatchStats(it)) },
                            )
                        }
                        state.publicLineup?.let { lineup ->
                            item(key = "public-lineup-title") {
                                ClubDetailsPublicLineupTitleItem()
                            }
                            item(key = "public-lineup") {
                                ClubDetailsPublicLineupItem(lineup = lineup)
                            }
                        }
                        state.lineupError?.let { error ->
                            item(key = "lineup-error") {
                                ClubDetailsLineupErrorItem(error = error)
                            }
                        }
                    }

                    state.isLoading || (state.isLoadingLineup && state.error == null) -> {
                        item(key = "stats-loading") {
                            ClubDetailsLoadingItem()
                        }
                    }

                    else -> item(key = "stats-unavailable") {
                        ClubDetailsUnavailableItem(
                            title = unavailableMessage,
                            onRefresh = { onEvent(ClubDetailsEvent.Refresh) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClubDetailsHeaderItem(
    club: ClubDefinition,
    stats: ClubStats?,
) {
    ClubStatsHeader(club = club, stats = stats)
}

@Composable
private fun ClubDetailsStaleDataItem(
    fetchedAt: Instant,
    onRefresh: () -> Unit,
) {
    EaStaleDataNotice(fetchedAt = fetchedAt, onRetry = onRefresh)
}

@Composable
private fun ClubDetailsRecentResultsItem(
    club: ClubDefinition,
    stats: ClubStats,
    selectedMatchType: ProClubMatchType,
    isLoadingResults: Boolean,
    onMatchTypeChange: (ProClubMatchType) -> Unit,
    onRefresh: () -> Unit,
    onMatchDetailsOpened: () -> Unit,
) {
    RecentResultsSection(
        results = stats.recentResults,
        club = club,
        selectedMatchType = selectedMatchType,
        isLoadingResults = isLoadingResults,
        onMatchTypeChange = onMatchTypeChange,
        onOpponentSelected = null,
        hasError = stats.recentResultsError != null,
        onRetry = onRefresh,
        onMatchDetailsOpened = onMatchDetailsOpened,
        staleSince = stats.staleResultsSince,
    )
}

@Composable
private fun ClubDetailsTopPerformersItem(
    stats: ClubStats,
    selectedFilter: ClubTopPerformerFilter,
    onFilterChange: (ClubTopPerformerFilter) -> Unit,
    onRefresh: () -> Unit,
    onPlayerClick: (String) -> Unit,
) {
    ClubStatsTopPerformerContent(
        stats = stats,
        selectedFilter = selectedFilter,
        onFilterChange = onFilterChange,
        onRefresh = onRefresh,
        onPlayerClick = onPlayerClick,
    )
}

@Composable
private fun ClubDetailsPublicLineupTitleItem() {
    Text(
        text = stringResource(Res.string.lineup_builder_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ClubDetailsPublicLineupItem(lineup: SavedLineup) {
    LineupScreen(
        state = LineupViewState.empty().copy(
            selectedFormation = lineup.formation,
            fieldPositions = lineup.assignments,
            isLoading = false,
        ),
        onEvent = {},
    )
}

@Composable
private fun ClubDetailsLineupErrorItem(error: AppError) {
    Text(stringResource(error.description), color = MaterialTheme.colorScheme.error)
}

@Composable
private fun ClubDetailsLoadingItem() {
    ClubStatsSkeleton()
}

@Composable
private fun ClubDetailsUnavailableItem(
    title: String,
    onRefresh: () -> Unit,
) {
    ClubStatsStateCard(
        title = title,
        description = stringResource(Res.string.not_loaded_desc),
        icon = Icons.Outlined.Refresh,
        actionLabel = stringResource(Res.string.common_retry),
        onAction = onRefresh,
    )
}

@ScreenPreviews
@Composable
private fun ClubDetailsPreview() {
    AppPreview {
        ClubDetailsScreenContent(
            ClubStatsPreviewData.club,
            ClubDetailsViewState(stats = ClubStatsPreviewData.stats),
            {},
        )
    }
}

@ScreenPreviews
@Composable
private fun ClubDetailsLoadingPreview() {
    AppPreview {
        ClubDetailsScreenContent(
            ClubStatsPreviewData.club,
            ClubDetailsViewState(isLoading = true),
            {},
        )
    }
}

@ScreenPreviews
@Composable
private fun ClubDetailsErrorPreview() {
    AppPreview {
        ClubDetailsScreenContent(
            ClubStatsPreviewData.club,
            ClubDetailsViewState(error = AppError.EA_UNAVAILABLE),
            {},
        )
    }
}
