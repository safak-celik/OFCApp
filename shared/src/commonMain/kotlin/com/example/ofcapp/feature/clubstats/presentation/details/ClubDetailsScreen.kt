package com.example.ofcapp.feature.clubstats.presentation.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ofcapp.analytics.AnalyticsFilter
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.AnalyticsSource
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.analytics.trackClubFilter
import com.example.ofcapp.analytics.trackClubPlayerDetailOpened
import com.example.ofcapp.analytics.trackMatchDetails
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.domain.repository.SavedLineup
import com.example.ofcapp.feature.clubstats.domain.model.ClubStats
import com.example.ofcapp.feature.clubstats.domain.model.ProClubMatchType
import com.example.ofcapp.feature.clubstats.presentation.ClubStatsPreviewData
import com.example.ofcapp.feature.clubstats.presentation.ClubStatsTopPerformerContent
import com.example.ofcapp.feature.clubstats.presentation.ClubTopPerformerFilter
import com.example.ofcapp.feature.clubstats.presentation.components.ClubStatsHeader
import com.example.ofcapp.feature.clubstats.presentation.components.ClubStatsSkeleton
import com.example.ofcapp.feature.clubstats.presentation.components.ClubStatsStateCard
import com.example.ofcapp.feature.clubstats.presentation.components.EaStaleDataNotice
import com.example.ofcapp.feature.clubstats.presentation.components.RecentResultsSection
import com.example.ofcapp.feature.clubstats.presentation.components.TopPerformerMatchStatsDialog
import com.example.ofcapp.presentation.lineup.LineupScreen
import com.example.ofcapp.presentation.lineup.LineupViewState
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ScreenPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_stats_unavailable_desc
import ofcapp.composeapp.generated.resources.club_stats_unavailable_title
import ofcapp.composeapp.generated.resources.common_retry
import ofcapp.composeapp.generated.resources.lineup_builder_title
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
fun ClubDetailsScreen(viewModel: ClubDetailsViewModel) {
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }
    val unavailableMessage = stringResource(Res.string.club_stats_unavailable_title)
    val retryLabel = stringResource(Res.string.common_retry)
    LaunchedEffect(state.error) {
        if (state.stats != null) {
            state.error?.let {
                val result = snackbarHostState.showSnackbar(
                    it.message ?: unavailableMessage,
                    actionLabel = retryLabel,
                    withDismissAction = true,
                )
                viewModel.onEvent(ClubDetailsEvent.ConsumeError)
                if (result == SnackbarResult.ActionPerformed) viewModel.onEvent(ClubDetailsEvent.Refresh)
            }
        }
    }
    TrackScreenView(AnalyticsScreen.CLUB_DETAILS)

    ClubDetailsScreenContent(
        viewModel.club,
        state,
        onEvent = {
            when (it) {
                is ClubDetailsEvent.ChangeMatchType -> if (it.type != state.selectedMatchType) {
                    trackClubFilter(AnalyticsSource.CLUB_DETAILS, AnalyticsFilter.MATCH_TYPE, it.type)
                }

                is ClubDetailsEvent.ChangeFilter -> if (it.filter != state.selectedFilter) {
                    trackClubFilter(AnalyticsSource.CLUB_DETAILS, AnalyticsFilter.TOP_PERFORMER, it.filter)
                }

                is ClubDetailsEvent.OpenTopPerformerMatchStats ->
                    trackClubPlayerDetailOpened(AnalyticsSource.CLUB_DETAILS)

                else -> Unit
            }
            viewModel.onEvent(it)
        },
        snackbarHostState = snackbarHostState,
        onMatchDetailsOpened = { trackMatchDetails(AnalyticsSource.CLUB_DETAILS) },
    )
}

@Composable
internal fun ClubDetailsScreenContent(
    club: ClubDefinition,
    state: ClubDetailsViewState,
    onEvent: (ClubDetailsEvent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onMatchDetailsOpened: () -> Unit = {},
) {
    val bottomInset = LocalFloatingBottomBarInset.current
    val unavailableMessage = stringResource(Res.string.club_stats_unavailable_title)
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
        modifier = Modifier.fillMaxSize(),
    ) {
        state.selectedTopPerformerMatchStats?.let { dialogState ->
            TopPerformerMatchStatsDialog(
                state = dialogState,
                onMetricSelected = { onEvent(ClubDetailsEvent.SelectTopPerformerMatchStatMetric(it)) },
                onDismiss = { onEvent(ClubDetailsEvent.CloseTopPerformerMatchStats) },
            )
        }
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
                    state.lineupError?.let { message ->
                        item(key = "lineup-error") {
                            ClubDetailsLineupErrorItem(message = message)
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
                        details = state.error?.message,
                        onRefresh = { onEvent(ClubDetailsEvent.Refresh) },
                    )
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = bottomInset),
        )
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
        errorMessage = stats.recentResultsError,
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
private fun ClubDetailsLineupErrorItem(message: String) {
    Text(message, color = MaterialTheme.colorScheme.error)
}

@Composable
private fun ClubDetailsLoadingItem() {
    ClubStatsSkeleton()
}

@Composable
private fun ClubDetailsUnavailableItem(
    title: String,
    details: String?,
    onRefresh: () -> Unit,
) {
    ClubStatsStateCard(
        title = title,
        description = stringResource(Res.string.club_stats_unavailable_desc),
        icon = Icons.Outlined.CloudOff,
        actionLabel = stringResource(Res.string.common_retry),
        onAction = onRefresh,
        details = details,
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
            ClubDetailsViewState(error = IllegalStateException("EA HTTP 403")),
            {},
        )
    }
}
