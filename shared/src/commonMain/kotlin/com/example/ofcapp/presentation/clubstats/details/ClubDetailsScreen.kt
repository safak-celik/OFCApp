package com.example.ofcapp.presentation.clubstats.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import com.example.ofcapp.analytics.AnalyticsFilter
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.AnalyticsSource
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.analytics.trackClubFilter
import com.example.ofcapp.analytics.trackClubPlayerDetailOpened
import com.example.ofcapp.analytics.trackClubSelected
import com.example.ofcapp.analytics.trackMatchDetails
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.presentation.clubstats.ClubStatsContent
import com.example.ofcapp.presentation.clubstats.ClubStatsPreviewData
import com.example.ofcapp.presentation.clubstats.components.ClubStatsHeader
import com.example.ofcapp.presentation.clubstats.components.ClubStatsSkeleton
import com.example.ofcapp.presentation.clubstats.components.ClubStatsStateCard
import com.example.ofcapp.presentation.clubstats.components.TopPerformerMatchStatsDialog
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

@Composable
fun ClubDetailsScreen(
    viewModel: ClubDetailsViewModel,
    onOpponentSelected: (ClubDefinition) -> Unit,
) {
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
        onOpponentSelected = { opponent ->
            trackClubSelected(AnalyticsSource.CLUB_DETAILS)
            onOpponentSelected(opponent)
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
    onOpponentSelected: (ClubDefinition) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onMatchDetailsOpened: () -> Unit = {},
) {
    val bottomInset = LocalFloatingBottomBarInset.current
    val unavailableMessage = stringResource(Res.string.club_stats_unavailable_title)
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
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = bottomInset + 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (state.stats == null && !state.isLoading && (state.error != null || !state.isLoadingLineup)) {
                ClubStatsHeader(club = club)
            }
            when {
                state.stats != null && !state.isLoadingLineup -> {
                    ClubStatsContent(
                        club = club,
                        stats = state.stats,
                        selectedMatchType = state.selectedMatchType,
                        isLoadingResults = state.isLoadingResults,
                        onMatchTypeChange = { onEvent(ClubDetailsEvent.ChangeMatchType(it)) },
                        selectedFilter = state.selectedFilter,
                        onFilterChange = { onEvent(ClubDetailsEvent.ChangeFilter(it)) },
                        onRefresh = { onEvent(ClubDetailsEvent.Refresh) },
                        onOpponentSelected = onOpponentSelected,
                        onMatchDetailsOpened = onMatchDetailsOpened,
                        onTopPerformerClick = { onEvent(ClubDetailsEvent.OpenTopPerformerMatchStats(it)) },
                    )
                    state.publicLineup?.let { lineup ->
                        Text(
                            text = stringResource(Res.string.lineup_builder_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LineupScreen(
                            state = LineupViewState.empty().copy(
                                selectedFormation = lineup.formation,
                                fieldPositions = lineup.assignments,
                                isLoading = false,
                            ),
                            onEvent = {},
                        )
                    }
                    state.lineupError?.let { message ->
                        Text(message, color = MaterialTheme.colorScheme.error)
                    }
                }
                state.isLoading || (state.isLoadingLineup && state.error == null) -> ClubStatsSkeleton()
                else -> {
                    ClubStatsStateCard(
                        title = unavailableMessage,
                        description = stringResource(Res.string.club_stats_unavailable_desc),
                        icon = Icons.Outlined.CloudOff,
                        actionLabel = stringResource(Res.string.common_retry),
                        onAction = { onEvent(ClubDetailsEvent.Refresh) },
                        details = state.error?.message,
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

@ScreenPreviews
@Composable
private fun ClubDetailsPreview() {
    AppPreview {
        ClubDetailsScreenContent(
            ClubStatsPreviewData.club,
            ClubDetailsViewState(stats = ClubStatsPreviewData.stats),
            {},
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
            {},
        )
    }
}
