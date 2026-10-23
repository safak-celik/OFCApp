package com.example.ofcapp.presentation.clubstats.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_search_platform
import ofcapp.composeapp.generated.resources.club_details_read_only
import ofcapp.composeapp.generated.resources.club_stats_loading
import ofcapp.composeapp.generated.resources.club_stats_unavailable_title
import ofcapp.composeapp.generated.resources.common_retry
import org.jetbrains.compose.resources.stringResource

@Composable
fun ClubDetailsScreen(viewModel: ClubDetailsViewModel) {
    val state = viewModel.state
    val bottomInset = LocalFloatingBottomBarInset.current
    val snackbarHostState = remember { SnackbarHostState() }
    val unavailableMessage = stringResource(Res.string.club_stats_unavailable_title)
    LaunchedEffect(state.error) {
        if (state.stats != null) {
            state.error?.let {
                snackbarHostState.showSnackbar(it.message ?: unavailableMessage)
                viewModel.onEvent(ClubDetailsEvent.ConsumeError)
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
            Text(viewModel.club.displayName, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = stringResource(Res.string.club_search_platform, clubPlatformLabel(viewModel.club.platform), viewModel.club.eaClubId),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(Res.string.club_details_read_only),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            when {
                state.stats != null -> ClubStatsContent(
                    stats = state.stats,
                    selectedMatchType = state.selectedMatchType,
                    isLoadingResults = state.isLoadingResults,
                    onMatchTypeChange = { viewModel.onEvent(ClubDetailsEvent.ChangeMatchType(it)) },
                    selectedFilter = state.selectedFilter,
                    onFilterChange = { viewModel.onEvent(ClubDetailsEvent.ChangeFilter(it)) },
                )
                state.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                    Text(stringResource(Res.string.club_stats_loading))
                }
                else -> {
                    Text(unavailableMessage, style = MaterialTheme.typography.titleLarge)
                    state.error?.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    PrimaryButton(
                        text = stringResource(Res.string.common_retry),
                        onClick = { viewModel.onEvent(ClubDetailsEvent.Refresh) },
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
