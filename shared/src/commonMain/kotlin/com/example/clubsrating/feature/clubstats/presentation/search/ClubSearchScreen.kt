package com.example.clubsrating.feature.clubstats.presentation.search

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.button_close
import clubsrating.composeapp.generated.resources.club_compare_title
import clubsrating.composeapp.generated.resources.club_search_empty
import clubsrating.composeapp.generated.resources.club_search_empty_desc
import clubsrating.composeapp.generated.resources.club_search_favorite_add
import clubsrating.composeapp.generated.resources.club_search_favorite_remove
import clubsrating.composeapp.generated.resources.club_search_favorites_error
import clubsrating.composeapp.generated.resources.club_search_favorites_error_desc
import clubsrating.composeapp.generated.resources.club_search_favorites_info_description
import clubsrating.composeapp.generated.resources.club_search_favorites_info_history
import clubsrating.composeapp.generated.resources.club_search_favorites_info_history_title
import clubsrating.composeapp.generated.resources.club_search_favorites_info_notifications
import clubsrating.composeapp.generated.resources.club_search_favorites_info_notifications_title
import clubsrating.composeapp.generated.resources.club_search_favorites_info_open
import clubsrating.composeapp.generated.resources.club_search_favorites_info_title
import clubsrating.composeapp.generated.resources.club_search_favorites_limit
import clubsrating.composeapp.generated.resources.club_search_favorites_title
import clubsrating.composeapp.generated.resources.club_search_history_error
import clubsrating.composeapp.generated.resources.club_search_history_error_desc
import clubsrating.composeapp.generated.resources.club_search_intro_desc
import clubsrating.composeapp.generated.resources.club_search_intro_title
import clubsrating.composeapp.generated.resources.club_search_last_activity_days
import clubsrating.composeapp.generated.resources.club_search_last_activity_hours
import clubsrating.composeapp.generated.resources.club_search_last_activity_minutes
import clubsrating.composeapp.generated.resources.club_search_last_activity_unavailable
import clubsrating.composeapp.generated.resources.club_search_last_activity_yesterday
import clubsrating.composeapp.generated.resources.club_search_loading
import clubsrating.composeapp.generated.resources.club_search_match_notifications_description
import clubsrating.composeapp.generated.resources.club_search_match_notifications_disable
import clubsrating.composeapp.generated.resources.club_search_match_notifications_enable
import clubsrating.composeapp.generated.resources.club_search_match_notifications_error
import clubsrating.composeapp.generated.resources.club_search_match_notifications_error_desc
import clubsrating.composeapp.generated.resources.club_search_match_notifications_later
import clubsrating.composeapp.generated.resources.club_search_match_notifications_limit
import clubsrating.composeapp.generated.resources.club_search_match_notifications_syncing
import clubsrating.composeapp.generated.resources.club_search_match_notifications_title
import clubsrating.composeapp.generated.resources.club_search_new_query
import clubsrating.composeapp.generated.resources.club_search_recent_clear
import clubsrating.composeapp.generated.resources.club_search_recent_title
import clubsrating.composeapp.generated.resources.club_search_title
import clubsrating.composeapp.generated.resources.club_stats_best_playoff_division
import clubsrating.composeapp.generated.resources.club_stats_current_division
import clubsrating.composeapp.generated.resources.club_stats_stat_matches
import clubsrating.composeapp.generated.resources.club_stats_stat_rank
import clubsrating.composeapp.generated.resources.club_stats_stat_unavailable
import clubsrating.composeapp.generated.resources.club_stats_stat_win_rate
import clubsrating.composeapp.generated.resources.common_clear_text
import clubsrating.composeapp.generated.resources.common_retry
import clubsrating.composeapp.generated.resources.not_loaded_desc
import clubsrating.composeapp.generated.resources.not_loaded_search
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.AnalyticsSource
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.analytics.trackClubSelected
import com.example.clubsrating.application.LocalFloatingBottomBarInset
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.LoadingBar
import com.example.clubsrating.components.error.LocalAppErrorSheet
import com.example.clubsrating.components.error.ReportScreenError
import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.components.refreshAction
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.core.error.toAppError
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.feature.clubstats.domain.model.ClubDivision
import com.example.clubsrating.feature.clubstats.domain.model.winRatePercent
import com.example.clubsrating.feature.clubstats.domain.repository.RecentClubsRepository
import com.example.clubsrating.feature.clubstats.presentation.ClubStatsPreviewData
import com.example.clubsrating.feature.clubstats.presentation.components.ClubListSkeleton
import com.example.clubsrating.feature.clubstats.presentation.components.ClubStatsStateCard
import com.example.clubsrating.feature.clubstats.presentation.components.DivisionTrophyBadge
import com.example.clubsrating.feature.clubstats.presentation.components.EaStaleDataNotice
import com.example.clubsrating.feature.clubstats.presentation.components.HeaderMetric
import com.example.clubsrating.feature.clubstats.presentation.components.divisionCrest
import com.example.clubsrating.feature.clubstats.presentation.components.divisionName
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val ERROR_SHEET_KEY = "club_search"

@Composable
fun ClubSearchScreen(
    viewModel: ClubSearchViewModel,
    onClubSelected: (ClubDefinition) -> Unit,
) {
    TrackScreenView(AnalyticsScreen.SEARCH_TEAM)
    val state = viewModel.state
    val errorSheet = LocalAppErrorSheet.current
    ReportScreenError(
        key = ERROR_SHEET_KEY,
        error = state.error?.let { ScreenError(it.toAppError(), hasData = state.clubs.isNotEmpty()) },
        isLoading = state.isLoading || state.isRefreshing,
        // Not on top of a dialog this screen is showing itself.
        isSuppressed = state.showComparison || state.notificationPromptClub != null,
        onRetry = { viewModel.onEvent(ClubSearchEvent.Retry) },
    )
    var savedQuery by rememberSaveable { mutableStateOf(state.query) }
    LaunchedEffect(Unit) {
        if (state.query != savedQuery) viewModel.onEvent(ClubSearchEvent.UpdateQuery(savedQuery))
        if (state.historyError == null) viewModel.onEvent(ClubSearchEvent.LoadHistory)
    }

    ClubSearchScreenContent(
        state = state,
        onEvent = {
            if (it is ClubSearchEvent.UpdateQuery) savedQuery = it.query
            if (it is ClubSearchEvent.Refresh || it is ClubSearchEvent.Retry) errorSheet.onUserRetry(ERROR_SHEET_KEY)
            viewModel.onEvent(it)
        },
        onClubSelected = { club ->
            val source = when {
                state.query.trim().length >= 3 -> AnalyticsSource.SEARCH
                club in state.favoriteClubs -> AnalyticsSource.FAVORITES
                else -> AnalyticsSource.HISTORY
            }
            trackClubSelected(source)
            onClubSelected(club)
        },
    )
}

@Composable
internal fun ClubSearchScreenContent(
    state: ClubSearchViewState,
    onEvent: (ClubSearchEvent) -> Unit,
    onClubSelected: (ClubDefinition) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var showFavoritesInfo by rememberSaveable { mutableStateOf(false) }
    val favoriteIds = remember(state.favoriteClubs) {
        state.favoriteClubs.map { it.platform.lowercase() to it.eaClubId }.toSet()
    }
    // Subscribed on another device: listed with the favorites, otherwise the bell could not be switched off here.
    val favoriteSectionClubs = remember(state.favoriteClubs, state.matchSubscriptions, favoriteIds) {
        state.favoriteClubs + state.matchSubscriptions
            .filterNot { (it.platform.lowercase() to it.clubId) in favoriteIds }
            .map { ClubDefinition(it.key, it.clubId, it.platform, it.displayName) }
    }
    val visibleRecentClubs = remember(state.recentClubs, favoriteSectionClubs) {
        val listedIds = favoriteSectionClubs.map { it.platform.lowercase() to it.eaClubId }.toSet()
        state.recentClubs.filterNot { (it.platform.lowercase() to it.eaClubId) in listedIds }
    }
    val canAddFavorite = state.favoriteClubs.size < RecentClubsRepository.FAVORITES_LIMIT
    if (state.showComparison) {
        ClubComparisonDialog(state = state, onEvent = onEvent)
    }
    if (showFavoritesInfo) {
        FavoritesInfoDialog(
            onDismiss = { showFavoritesInfo = false },
        )
    }
    state.notificationPromptClub?.let { club ->
        AlertDialog(
            onDismissRequest = { onEvent(ClubSearchEvent.DismissNotificationPrompt) },
            icon = { Icon(Icons.Outlined.NotificationsNone, contentDescription = null) },
            title = { Text(stringResource(Res.string.club_search_match_notifications_title), modifier = Modifier.semantics { heading() }) },
            text = { Text(stringResource(Res.string.club_search_match_notifications_description, club.displayName)) },
            confirmButton = {
                TextButton(
                    onClick = { onEvent(ClubSearchEvent.SetMatchNotifications(club, true)) },
                    enabled = !state.isSyncingMatchNotifications &&
                        state.matchNotificationKeys.size < RecentClubsRepository.MATCH_NOTIFICATIONS_LIMIT,
                    modifier = Modifier.focusRing(CircleShape),
                ) {
                    Text(
                        stringResource(
                            if (state.matchNotificationKeys.size < RecentClubsRepository.MATCH_NOTIFICATIONS_LIMIT) {
                                Res.string.club_search_match_notifications_enable
                            } else {
                                Res.string.club_search_match_notifications_limit
                            },
                        ),
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(ClubSearchEvent.DismissNotificationPrompt) }, modifier = Modifier.focusRing(CircleShape)) {
                    Text(stringResource(Res.string.club_search_match_notifications_later))
                }
            },
        )
    }
    Column(
        modifier = Modifier.fillMaxSize().imePadding(),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
    ) {
        OutlinedTextField(
            value = state.query,
            onValueChange = {
                onEvent(ClubSearchEvent.UpdateQuery(it))
            },
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            label = { Text(stringResource(Res.string.club_search_title)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            onEvent(ClubSearchEvent.UpdateQuery(""))
                        },
                        modifier = Modifier.focusRing(CircleShape),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.common_clear_text))
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        )
        PullToRefreshBox(
            state = rememberPullToRefreshState(),
            isRefreshing = state.isRefreshing,
            onRefresh = { onEvent(ClubSearchEvent.Refresh) },
            modifier = Modifier.weight(1f).refreshAction { onEvent(ClubSearchEvent.Refresh) },
        ) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 320.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = DimensionsImplementation.spacing.spacingS,
                    bottom = LocalFloatingBottomBarInset.current + DimensionsImplementation.spacing.spacingS,
                ),
                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
            ) {
                if (state.isSyncingMatchNotifications) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS)) {
                            Text(stringResource(Res.string.club_search_match_notifications_syncing), style = MaterialTheme.typography.bodySmall)
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
                if (state.matchNotificationsError != null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ClubStatsStateCard(
                            title = stringResource(Res.string.club_search_match_notifications_error),
                            description = stringResource(Res.string.club_search_match_notifications_error_desc),
                            icon = Icons.Outlined.CloudOff,
                            actionLabel = stringResource(Res.string.common_retry),
                            onAction = { onEvent(ClubSearchEvent.RetryMatchNotifications) },
                        )
                    }
                }
                if (state.historyError != null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ClubStatsStateCard(
                            title = stringResource(Res.string.club_search_history_error),
                            description = stringResource(Res.string.club_search_history_error_desc),
                            icon = Icons.Outlined.History,
                            actionLabel = stringResource(Res.string.common_retry),
                            onAction = { onEvent(ClubSearchEvent.LoadHistory) },
                        )
                        TextButton(onClick = { onEvent(ClubSearchEvent.ClearHistory) }, modifier = Modifier.focusRing(CircleShape)) {
                            Text(stringResource(Res.string.club_search_recent_clear))
                        }
                    }
                }
                if (state.favoritesError != null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ClubStatsStateCard(
                            title = stringResource(Res.string.club_search_favorites_error),
                            description = stringResource(Res.string.club_search_favorites_error_desc),
                            icon = Icons.Outlined.FavoriteBorder,
                            actionLabel = stringResource(Res.string.common_retry),
                            onAction = { onEvent(ClubSearchEvent.LoadHistory) },
                        )
                    }
                }
                if (state.query.trim().length < 3) {
                    if (state.favoriteClubs.size >= 2) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            TextButton(onClick = { onEvent(ClubSearchEvent.OpenComparison) }, modifier = Modifier.focusRing(CircleShape)) {
                                Text(stringResource(Res.string.club_compare_title))
                            }
                        }
                    }
                    if (favoriteSectionClubs.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val interactionSource = remember { MutableInteractionSource() }
                                val pressed by interactionSource.collectIsPressedAsState()
                                Icon(Icons.Default.Favorite, contentDescription = null, tint = Color(0xFFFF3B5C))
                                Text(stringResource(Res.string.club_search_favorites_title), style = MaterialTheme.typography.titleMedium)
                                // IconButton keeps the 48dp touch target and the button role for screen readers.
                                IconButton(
                                    onClick = { showFavoritesInfo = true },
                                    interactionSource = interactionSource,
                                    modifier = Modifier.focusRing(CircleShape),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = stringResource(Res.string.club_search_favorites_info_open),
                                        tint =
                                        if (pressed) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                        items(favoriteSectionClubs, key = { "${it.platform.lowercase()}:${it.eaClubId}" }) { club ->
                            ClubSearchResultCard(
                                club = club,
                                modifier = Modifier.animateItem(),
                                isFavorite = (club.platform.lowercase() to club.eaClubId) in favoriteIds,
                                canAddFavorite = canAddFavorite,
                                onFavoriteToggle = { onEvent(ClubSearchEvent.ToggleFavorite(club)) },
                                matchNotificationsBusy = state.isSyncingMatchNotifications,
                                canEnableMatchNotifications = state.matchNotificationKeys.size < RecentClubsRepository.MATCH_NOTIFICATIONS_LIMIT,
                                matchNotificationsEnabled = ClubDefinition.eaSearchKey(club.platform, club.eaClubId) in state.matchNotificationKeys,
                                onMatchNotificationsToggle = {
                                    onEvent(
                                        ClubSearchEvent.SetMatchNotifications(
                                            club,
                                            ClubDefinition.eaSearchKey(club.platform, club.eaClubId) !in state.matchNotificationKeys,
                                        ),
                                    )
                                },
                                summaryResult = state.summaries[club.platform.lowercase() to club.eaClubId],
                                onSummaryLoad = { retry -> onEvent(ClubSearchEvent.LoadClubSummary(club, retry)) },
                            ) {
                                focusManager.clearFocus()
                                onClubSelected(club)
                            }
                        }
                    }
                    if (visibleRecentClubs.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                itemVerticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(stringResource(Res.string.club_search_recent_title), style = MaterialTheme.typography.titleMedium)
                                }
                                TextButton(onClick = { onEvent(ClubSearchEvent.ClearHistory) }, modifier = Modifier.focusRing(CircleShape)) {
                                    Text(stringResource(Res.string.club_search_recent_clear))
                                }
                            }
                        }
                    } else if (favoriteSectionClubs.isEmpty() && state.historyError == null && state.favoritesError == null) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            ClubStatsStateCard(
                                title = stringResource(Res.string.club_search_intro_title),
                                description = stringResource(Res.string.club_search_intro_desc),
                                icon = Icons.Default.Search,
                                actionLabel = stringResource(Res.string.club_search_title),
                                onAction = {
                                    focusRequester.requestFocus()
                                    keyboard?.show()
                                },
                            )
                        }
                    }
                    items(visibleRecentClubs, key = { "${it.platform.lowercase()}:${it.eaClubId}" }) { club ->
                        ClubSearchResultCard(
                            club = club,
                            modifier = Modifier.animateItem(),
                            isFavorite = false,
                            canAddFavorite = canAddFavorite,
                            onFavoriteToggle = { onEvent(ClubSearchEvent.ToggleFavorite(club)) },
                            summaryResult = state.summaries[club.platform.lowercase() to club.eaClubId],
                            onSummaryLoad = { retry -> onEvent(ClubSearchEvent.LoadClubSummary(club, retry)) },
                        ) {
                            focusManager.clearFocus()
                            onClubSelected(club)
                        }
                    }
                } else {
                    if (state.isLoading) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            if (state.clubs.isEmpty()) {
                                ClubListSkeleton(stringResource(Res.string.club_search_loading))
                            } else {
                                LoadingBar(modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                    if (state.error != null) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            ClubStatsStateCard(
                                title = stringResource(Res.string.not_loaded_search),
                                description = stringResource(Res.string.not_loaded_desc),
                                icon = Icons.Outlined.Refresh,
                                actionLabel = stringResource(Res.string.common_retry),
                                onAction = { onEvent(ClubSearchEvent.Retry) },
                            )
                        }
                    } else if (!state.isLoading && state.clubs.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            ClubStatsStateCard(
                                title = stringResource(Res.string.club_search_empty),
                                description = stringResource(Res.string.club_search_empty_desc),
                                icon = Icons.Outlined.SearchOff,
                                actionLabel = stringResource(Res.string.club_search_new_query),
                                onAction = {
                                    onEvent(ClubSearchEvent.UpdateQuery(""))
                                    focusRequester.requestFocus()
                                    keyboard?.show()
                                },
                            )
                        }
                    }
                    items(state.clubs, key = { "${it.platform.lowercase()}:${it.eaClubId}" }) { club ->
                        ClubSearchResultCard(
                            club = club,
                            modifier = Modifier.animateItem(),
                            isFavorite = (club.platform.lowercase() to club.eaClubId) in favoriteIds,
                            canAddFavorite = canAddFavorite,
                            onFavoriteToggle = { onEvent(ClubSearchEvent.ToggleFavorite(club)) },
                            matchNotificationsBusy = state.isSyncingMatchNotifications,
                            canEnableMatchNotifications = state.matchNotificationKeys.size < RecentClubsRepository.MATCH_NOTIFICATIONS_LIMIT,
                            matchNotificationsEnabled = ClubDefinition.eaSearchKey(club.platform, club.eaClubId) in state.matchNotificationKeys,
                            onMatchNotificationsToggle = {
                                onEvent(
                                    ClubSearchEvent.SetMatchNotifications(
                                        club,
                                        ClubDefinition.eaSearchKey(club.platform, club.eaClubId) !in state.matchNotificationKeys,
                                    ),
                                )
                            },
                            summaryResult = state.summaries[club.platform.lowercase() to club.eaClubId],
                            onSummaryLoad = { retry -> onEvent(ClubSearchEvent.LoadClubSummary(club, retry)) },
                        ) {
                            focusManager.clearFocus()
                            onClubSelected(club)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoritesInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text(stringResource(Res.string.club_search_favorites_info_title), modifier = Modifier.semantics { heading() }) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingM),
            ) {
                FavoritesInfoItem(
                    icon = Icons.Outlined.FavoriteBorder,
                    title = stringResource(Res.string.club_search_favorites_title),
                    description = stringResource(Res.string.club_search_favorites_info_description, RecentClubsRepository.FAVORITES_LIMIT),
                )
                FavoritesInfoItem(
                    icon = Icons.Outlined.History,
                    title = stringResource(Res.string.club_search_favorites_info_history_title),
                    description = stringResource(Res.string.club_search_favorites_info_history),
                )
                FavoritesInfoItem(
                    icon = Icons.Outlined.NotificationsNone,
                    title = stringResource(Res.string.club_search_favorites_info_notifications_title),
                    description = stringResource(
                        Res.string.club_search_favorites_info_notifications,
                        RecentClubsRepository.MATCH_NOTIFICATIONS_LIMIT,
                    ),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.focusRing(CircleShape)) { Text(stringResource(Res.string.button_close)) }
        },
    )
}

@Composable
private fun FavoritesInfoItem(
    icon: ImageVector,
    title: String,
    description: String,
) {
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@ComponentPreviews
@Composable
private fun FavoritesInfoDialogPreview() {
    AppPreview { FavoritesInfoDialog(onDismiss = {}) }
}

@Composable
private fun ClubSearchResultCard(
    club: ClubDefinition,
    modifier: Modifier = Modifier,
    isFavorite: Boolean,
    canAddFavorite: Boolean,
    onFavoriteToggle: () -> Unit,
    summaryResult: Result<ClubSearchSummaryUi>?,
    onSummaryLoad: (Boolean) -> Unit,
    matchNotificationsBusy: Boolean = false,
    canEnableMatchNotifications: Boolean = true,
    matchNotificationsEnabled: Boolean = false,
    onMatchNotificationsToggle: () -> Unit = {},
    onClick: () -> Unit,
) {
    LaunchedEffect(club.platform, club.eaClubId) { onSummaryLoad(false) }
    val summary = summaryResult?.getOrNull()
    val hasSummaryError = summaryResult?.isFailure == true || summary?.errors?.isNotEmpty() == true
    AppCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().focusRing(RoundedCornerShape(12.dp)).clickable(
                role = Role.Button,
                onClick = onClick,
            ).padding(vertical = DimensionsImplementation.spacing.spacingXS),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(end = DimensionsImplementation.spacing.spacingXXS),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(
                            start = DimensionsImplementation.spacing.spacingS,
                            top = DimensionsImplementation.spacing.spacingXS,
                            bottom = DimensionsImplementation.spacing.spacingXS,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
                ) {
                    Text(club.displayName, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 2)
                }
                IconButton(
                    onClick = onFavoriteToggle,
                    enabled = isFavorite || canAddFavorite,
                    modifier = Modifier.focusRing(CircleShape),
                ) {
                    Icon(
                        if (isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = stringResource(
                            when {
                                isFavorite -> Res.string.club_search_favorite_remove
                                !canAddFavorite -> Res.string.club_search_favorites_limit
                                else -> Res.string.club_search_favorite_add
                            },
                        ),
                        tint = if (isFavorite) Color(0xFFFF3B5C) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (isFavorite || matchNotificationsEnabled) {
                    IconButton(
                        onClick = onMatchNotificationsToggle,
                        enabled = !matchNotificationsBusy && (matchNotificationsEnabled || canEnableMatchNotifications),
                        modifier = Modifier.focusRing(CircleShape),
                    ) {
                        Icon(
                            if (matchNotificationsEnabled) Icons.Default.NotificationsActive else Icons.Outlined.NotificationsNone,
                            contentDescription = stringResource(
                                if (matchNotificationsEnabled) {
                                    Res.string.club_search_match_notifications_disable
                                } else if (!canEnableMatchNotifications) {
                                    Res.string.club_search_match_notifications_limit
                                } else {
                                    Res.string.club_search_match_notifications_enable
                                },
                            ),
                            tint = if (matchNotificationsEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (summary != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(
                        start = DimensionsImplementation.spacing.spacingXS,
                        end = DimensionsImplementation.spacing.spacingXS,
                        bottom = DimensionsImplementation.spacing.spacingXXS,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ClubSearchDivision(
                        stringResource(Res.string.club_stats_current_division),
                        summary.currentDivision ?: ClubDivision.DIVISION_5,
                        Modifier.weight(1f),
                    )
                    summary.bestDivision?.let { division ->
                        ClubSearchDivision(
                            stringResource(Res.string.club_stats_best_playoff_division),
                            division,
                            Modifier.weight(1f),
                            isBest = true,
                        )
                    }
                    if (summary.leaderboardRank != null) {
                        HeaderMetric(
                            label = stringResource(Res.string.club_stats_stat_rank),
                            value = summary.leaderboardRank.toString(),
                            topRanking = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    HeaderMetric(
                        label = stringResource(Res.string.club_stats_stat_win_rate),
                        value = summary.winRatePercent?.let { "$it%" } ?: stringResource(Res.string.club_stats_stat_unavailable),
                        modifier = Modifier.weight(1f),
                    )
                    if (summary.leaderboardRank == null) {
                        HeaderMetric(
                            label = stringResource(Res.string.club_stats_stat_matches),
                            value = summary.totalMatches?.toString() ?: stringResource(Res.string.club_stats_stat_unavailable),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(
                        start = DimensionsImplementation.spacing.spacingS,
                        end = DimensionsImplementation.spacing.spacingS,
                        bottom = DimensionsImplementation.spacing.spacingXXS,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Outlined.History,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = when (val activity = summary.lastActivity) {
                            is ClubLastActivity.Minutes ->
                                pluralStringResource(Res.plurals.club_search_last_activity_minutes, activity.count, activity.count)

                            is ClubLastActivity.Hours ->
                                pluralStringResource(Res.plurals.club_search_last_activity_hours, activity.count, activity.count)

                            ClubLastActivity.Yesterday -> stringResource(Res.string.club_search_last_activity_yesterday)
                            is ClubLastActivity.Days ->
                                pluralStringResource(Res.plurals.club_search_last_activity_days, activity.count, activity.count)

                            null -> stringResource(Res.string.club_search_last_activity_unavailable)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else if (summaryResult == null) {
                LoadingBar(
                    modifier = Modifier.fillMaxWidth().padding(
                        horizontal = DimensionsImplementation.spacing.spacingM,
                        vertical = DimensionsImplementation.spacing.spacingXXS,
                    ),
                )
            }
            summary?.staleSince?.let {
                EaStaleDataNotice(
                    it,
                    onRetry = if (!hasSummaryError) ({ onSummaryLoad(true) }) else null,
                    modifier = Modifier.padding(horizontal = DimensionsImplementation.spacing.spacingM),
                )
            }
        }
    }
}

@Composable
private fun ClubSearchDivision(
    label: String,
    division: ClubDivision?,
    modifier: Modifier,
    isBest: Boolean = false,
) {
    val description = "$label: ${divisionName(division)}"
    Box(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(modifier = Modifier.size(48.dp)) {
            Image(painter = painterResource(divisionCrest(division)), contentDescription = null, modifier = Modifier.size(48.dp))
            if (isBest) {
                DivisionTrophyBadge(modifier = Modifier.align(Alignment.TopEnd))
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun ClubSearchHistoryPreview() {
    AppPreview {
        ClubSearchScreenContent(
            ClubSearchViewState(recentClubs = ClubStatsPreviewData.clubs, favoriteClubs = ClubStatsPreviewData.clubs.take(3)),
            {},
            {},
        )
    }
}

@ScreenPreviews
@Composable
private fun ClubSearchResultsPreview() {
    val clubs = ClubStatsPreviewData.clubs
    AppPreview {
        ClubSearchScreenContent(
            state = ClubSearchViewState(
                query = "United",
                clubs = clubs,
                summaries = mapOf(
                    (clubs[0].platform to clubs[0].eaClubId) to Result.success(
                        ClubSearchSummaryUi(
                            currentDivision = ClubStatsPreviewData.stats.currentDivision,
                            bestDivision = ClubStatsPreviewData.stats.bestDivision,
                            winRatePercent = ClubStatsPreviewData.stats.winRatePercent(),
                            totalMatches = ClubStatsPreviewData.stats.totalMatches,
                            leaderboardRank = ClubStatsPreviewData.stats.leaderboardRank,
                            lastActivity = ClubLastActivity.Minutes(35),
                        ),
                    ),
                    (clubs[1].platform to clubs[1].eaClubId) to Result.success(
                        ClubSearchSummaryUi(ClubDivision.DIVISION_3, null, 42, lastActivity = ClubLastActivity.Hours(3)),
                    ),
                    (clubs[2].platform to clubs[2].eaClubId) to Result.success(
                        ClubSearchSummaryUi(null, ClubDivision.DIVISION_2, 55, lastActivity = ClubLastActivity.Yesterday),
                    ),
                ),
            ),
            onEvent = {},
            onClubSelected = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun ClubSearchEmptyPreview() {
    AppPreview { ClubSearchScreenContent(ClubSearchViewState(query = "Unknown"), {}, {}) }
}

@ScreenPreviews
@Composable
private fun ClubSearchIntroPreview() {
    AppPreview { ClubSearchScreenContent(ClubSearchViewState(), {}, {}) }
}

@ScreenPreviews
@Composable
private fun ClubSearchLoadingPreview() {
    AppPreview { ClubSearchScreenContent(ClubSearchViewState(query = "United", isLoading = true), {}, {}) }
}

@ScreenPreviews
@Composable
private fun ClubSearchErrorPreview() {
    AppPreview { ClubSearchScreenContent(ClubSearchViewState(query = "United", error = IllegalStateException("EA HTTP 403")), {}, {}) }
}

@ComponentPreviews
@Composable
private fun ClubSearchResultCardPreview() {
    AppPreview {
        ClubSearchResultCard(
            ClubStatsPreviewData.club,
            isFavorite = true,
            canAddFavorite = true,
            onFavoriteToggle = {},
            summaryResult = Result.success(
                ClubSearchSummaryUi(
                    currentDivision = ClubStatsPreviewData.stats.currentDivision,
                    bestDivision = ClubStatsPreviewData.stats.bestDivision,
                    winRatePercent = ClubStatsPreviewData.stats.winRatePercent(),
                    totalMatches = ClubStatsPreviewData.stats.totalMatches,
                    leaderboardRank = ClubStatsPreviewData.stats.leaderboardRank,
                    lastActivity = ClubLastActivity.Hours(2),
                ),
            ),
            onSummaryLoad = {},
            onClick = {},
        )
    }
}
