package com.example.ofcapp.presentation.clubstats.search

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
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.presentation.clubstats.ClubStatsContent
import com.example.ofcapp.presentation.clubstats.components.ClubStatsHeader
import com.example.ofcapp.presentation.clubstats.components.ClubStatsSkeleton
import com.example.ofcapp.presentation.clubstats.components.ClubStatsStateCard
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_stats_loading
import ofcapp.composeapp.generated.resources.club_stats_unavailable_title
import ofcapp.composeapp.generated.resources.club_stats_unavailable_desc
import ofcapp.composeapp.generated.resources.common_retry
import org.jetbrains.compose.resources.stringResource

@Composable
fun ClubDetailsScreen(viewModel: ClubDetailsViewModel) {
    val state = viewModel.state
    val bottomInset = LocalFloatingBottomBarInset.current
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
    TrackScreenView(AnalyticsScreen.SEARCH_TEAM)

    PullToRefreshBox(
        state = rememberPullToRefreshState(),
        isRefreshing = state.isLoading && state.stats != null,
        onRefresh = { viewModel.onEvent(ClubDetailsEvent.Refresh) },
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = bottomInset + 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (state.stats == null && !state.isLoading) ClubStatsHeader(club = viewModel.club)
            when {
                state.stats != null -> ClubStatsContent(
                    club = viewModel.club,
                    stats = state.stats,
                    selectedMatchType = state.selectedMatchType,
                    isLoadingResults = state.isLoadingResults,
                    onMatchTypeChange = { viewModel.onEvent(ClubDetailsEvent.ChangeMatchType(it)) },
                    selectedFilter = state.selectedFilter,
                    onFilterChange = { viewModel.onEvent(ClubDetailsEvent.ChangeFilter(it)) },
                    onRefresh = { viewModel.onEvent(ClubDetailsEvent.Refresh) },
                )
                state.isLoading -> ClubStatsSkeleton()
                else -> {
                    ClubStatsStateCard(
                        title = unavailableMessage,
                        description = stringResource(Res.string.club_stats_unavailable_desc),
                        icon = Icons.Outlined.CloudOff,
                        actionLabel = stringResource(Res.string.common_retry),
                        onAction = { viewModel.onEvent(ClubDetailsEvent.Refresh) },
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
