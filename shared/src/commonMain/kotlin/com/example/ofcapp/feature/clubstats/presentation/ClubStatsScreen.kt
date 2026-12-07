package com.example.ofcapp.feature.clubstats.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ofcapp.analytics.AnalyticsFilter
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.AnalyticsSource
import com.example.ofcapp.analytics.FeatureAnalyticsEvent
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.analytics.trackClubFilter
import com.example.ofcapp.analytics.trackClubPlayerDetailOpened
import com.example.ofcapp.analytics.trackClubSelected
import com.example.ofcapp.analytics.trackMatchDetails
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.application.PlayerDetailTopBarTrendUi
import com.example.ofcapp.components.AppModalBottomSheet
import com.example.ofcapp.components.StatsCard
import com.example.ofcapp.components.buttons.FilterButton
import com.example.ofcapp.components.statsCardWidth
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.dimensions.VerticalSpacerXS
import com.example.ofcapp.feature.clubstats.domain.model.ClubPlayerCategory
import com.example.ofcapp.feature.clubstats.domain.model.ClubStats
import com.example.ofcapp.feature.clubstats.domain.model.ProClubMatchType
import com.example.ofcapp.feature.clubstats.presentation.components.ClubStatsHeader
import com.example.ofcapp.feature.clubstats.presentation.components.ClubStatsSkeleton
import com.example.ofcapp.feature.clubstats.presentation.components.ClubStatsStateCard
import com.example.ofcapp.feature.clubstats.presentation.components.EaStaleDataNotice
import com.example.ofcapp.feature.clubstats.presentation.components.RecentResultsSection
import com.example.ofcapp.feature.clubstats.presentation.components.TopPerformerMatchStatsDialog
import com.example.ofcapp.presentation.lineup.LineupEvent
import com.example.ofcapp.presentation.lineup.LineupPlayer
import com.example.ofcapp.presentation.lineup.LineupScreen
import com.example.ofcapp.presentation.lineup.LineupViewModel
import com.example.ofcapp.presentation.lineup.LineupViewState
import com.example.ofcapp.presentation.lineup.previewLineupState
import com.example.ofcapp.presentation.summary.details.PlayerTrendDirection
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import com.example.ofcapp.utils.preview.ScreenPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.button_close
import ofcapp.composeapp.generated.resources.club_stats_filter_assists
import ofcapp.composeapp.generated.resources.club_stats_players_unavailable
import ofcapp.composeapp.generated.resources.club_stats_stat_unavailable
import ofcapp.composeapp.generated.resources.club_stats_top_performers
import ofcapp.composeapp.generated.resources.club_stats_unavailable_desc
import ofcapp.composeapp.generated.resources.club_stats_unavailable_title
import ofcapp.composeapp.generated.resources.common_retry
import ofcapp.composeapp.generated.resources.lineup_builder_title
import ofcapp.composeapp.generated.resources.lineup_cancel
import ofcapp.composeapp.generated.resources.lineup_edit_tactic
import ofcapp.composeapp.generated.resources.lineup_player_stats_current_rating
import ofcapp.composeapp.generated.resources.lineup_player_stats_dialog_title
import ofcapp.composeapp.generated.resources.lineup_player_stats_no_rating
import ofcapp.composeapp.generated.resources.lineup_public_hint
import ofcapp.composeapp.generated.resources.lineup_public_info_action
import ofcapp.composeapp.generated.resources.lineup_public_info_description
import ofcapp.composeapp.generated.resources.lineup_public_info_title
import ofcapp.composeapp.generated.resources.lineup_public_notice
import ofcapp.composeapp.generated.resources.lineup_public_toggle
import ofcapp.composeapp.generated.resources.lineup_save_formation
import ofcapp.composeapp.generated.resources.lineup_share
import ofcapp.composeapp.generated.resources.player_detail_assists
import ofcapp.composeapp.generated.resources.player_detail_goals
import ofcapp.composeapp.generated.resources.player_detail_pass_success_rate
import ofcapp.composeapp.generated.resources.player_detail_tackle_success_rate
import ofcapp.composeapp.generated.resources.player_ratings_no_data
import org.jetbrains.compose.resources.stringResource

@Composable
fun ProClubStatsScreen(
    viewModel: ClubStatsViewModel,
    lineupViewModel: LineupViewModel,
    onOpponentSelected: (ClubDefinition) -> Unit,
) {
    TrackScreenView(AnalyticsScreen.CLUB_STATS)
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }
    val retryLabel = stringResource(Res.string.common_retry)

    LaunchedEffect(state.errorMessage) {
        if (state.stats != null) {
            state.errorMessage?.let {
                val result = snackbarHostState.showSnackbar(it, actionLabel = retryLabel, withDismissAction = true)
                viewModel.onEvent(ClubStatsEvent.ConsumeErrorMessage)
                if (result == SnackbarResult.ActionPerformed) viewModel.onEvent(ClubStatsEvent.Refresh)
            }
        }
    }

    state.stats?.let { stats ->
        LaunchedEffect(stats.playersByCategory, stats.players) {
            lineupViewModel.setAvailablePlayers(stats.toLineupPlayers())
        }
    }

    ProClubStatsScreenContent(
        club = ActiveClub.current,
        state = state,
        lineupState = lineupViewModel.state,
        onEvent = {
            when (it) {
                is ClubStatsEvent.ChangeMatchType -> if (it.matchType != state.selectedMatchType) {
                    trackClubFilter(AnalyticsSource.OWN_CLUB, AnalyticsFilter.MATCH_TYPE, it.matchType)
                }

                is ClubStatsEvent.ChangeTopPerformerFilter -> if (it.filter != state.selectedTopPerformerFilter) {
                    trackClubFilter(AnalyticsSource.OWN_CLUB, AnalyticsFilter.TOP_PERFORMER, it.filter)
                }
                is ClubStatsEvent.OpenLineupPlayerStats,
                is ClubStatsEvent.OpenTopPerformerMatchStats,
                -> trackClubPlayerDetailOpened(AnalyticsSource.OWN_CLUB)

                else -> Unit
            }
            viewModel.onEvent(it)
        },
        onLineupEvent = {
            when (it) {
                LineupEvent.StartEditing -> AnalyticsManager.logEvent(FeatureAnalyticsEvent.LINEUP_EDIT_STARTED)
                LineupEvent.ShareLineup -> AnalyticsManager.logEvent(FeatureAnalyticsEvent.LINEUP_SHARE_INVOKED)
                LineupEvent.SaveFormation -> AnalyticsManager.logEvent(FeatureAnalyticsEvent.LINEUP_SAVE_CLICKED)
                else -> Unit
            }
            lineupViewModel.onEvent(it)
        },
        onOpponentSelected = { opponent ->
            trackClubSelected(AnalyticsSource.OWN_CLUB)
            onOpponentSelected(opponent)
        },
        snackbarHostState = snackbarHostState,
        onMatchDetailsOpened = { trackMatchDetails(AnalyticsSource.OWN_CLUB) },
    )
}

@Composable
internal fun ProClubStatsScreenContent(
    club: ClubDefinition,
    state: ClubStatsViewState,
    lineupState: LineupViewState,
    onEvent: (ClubStatsEvent) -> Unit,
    onLineupEvent: (LineupEvent) -> Unit,
    onOpponentSelected: (ClubDefinition) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onMatchDetailsOpened: () -> Unit = {},
) {
    val floatingBottomBarInset = LocalFloatingBottomBarInset.current
    val pullToRefreshState = rememberPullToRefreshState()
    var showLineupInfo by remember { mutableStateOf(false) }

    LaunchedEffect(lineupState.isPublic) {
        if (!lineupState.isPublic) showLineupInfo = false
    }

    PullToRefreshBox(
        state = pullToRefreshState,
        isRefreshing = state.isLoading && state.stats != null,
        onRefresh = { onEvent(ClubStatsEvent.Refresh) },
        modifier = Modifier.fillMaxSize(),
    ) {
        state.selectedLineupPlayerStats?.let { dialogState ->
            LineupPlayerStatsDialog(
                state = dialogState,
                onDismiss = { onEvent(ClubStatsEvent.CloseLineupPlayerStats) },
            )
        }
        state.selectedTopPerformerMatchStats?.let { dialogState ->
            TopPerformerMatchStatsDialog(
                state = dialogState,
                onMetricSelected = { onEvent(ClubStatsEvent.SelectTopPerformerMatchStatMetric(it)) },
                onDismiss = { onEvent(ClubStatsEvent.CloseTopPerformerMatchStats) },
            )
        }
        if (lineupState.isPublic && showLineupInfo) {
            PublicLineupInfoDialog(onDismiss = { showLineupInfo = false })
        }

        when {
            state.isLoading && state.stats == null ->
                ClubStatsLoadingList(bottomInset = floatingBottomBarInset)

            state.stats == null ->
                EmptyClubStatsScreenComponent(
                    onRetryClick = { onEvent(ClubStatsEvent.Refresh) },
                    errorMessage = state.errorMessage,
                )

            else -> ClubStatsLoadedContent(
                club = club,
                stats = requireNotNull(state.stats),
                selectedMatchType = state.selectedMatchType,
                isLoadingResults = state.isLoadingResults,
                selectedFilter = state.selectedTopPerformerFilter,
                lineupState = lineupState,
                bottomInset = floatingBottomBarInset,
                onEvent = onEvent,
                onLineupEvent = onLineupEvent,
                onOpponentSelected = onOpponentSelected,
                onShowLineupInfo = { showLineupInfo = true },
                onMatchDetailsOpened = onMatchDetailsOpened,
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = floatingBottomBarInset),
        )
    }
}

@Composable
private fun ClubStatsLoadingList(bottomInset: androidx.compose.ui.unit.Dp) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = DimensionsImplementation.spacing.spacingS,
            bottom = bottomInset,
        ),
    ) {
        item { ClubStatsSkeleton() }
    }
}

@Composable
private fun ClubStatsLoadedContent(
    club: ClubDefinition,
    stats: ClubStats,
    selectedMatchType: ProClubMatchType,
    isLoadingResults: Boolean,
    selectedFilter: ClubTopPerformerFilter,
    lineupState: LineupViewState,
    bottomInset: androidx.compose.ui.unit.Dp,
    onEvent: (ClubStatsEvent) -> Unit,
    onLineupEvent: (LineupEvent) -> Unit,
    onOpponentSelected: (ClubDefinition) -> Unit,
    onShowLineupInfo: () -> Unit,
    onMatchDetailsOpened: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = DimensionsImplementation.spacing.spacingS,
            bottom = bottomInset,
        ),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS, Alignment.Top),
    ) {
        item(key = "stats") {
            Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS)) {
                ClubStatsContent(
                    club = club,
                    stats = stats,
                    selectedMatchType = selectedMatchType,
                    isLoadingResults = isLoadingResults,
                    onMatchTypeChange = { onEvent(ClubStatsEvent.ChangeMatchType(it)) },
                    selectedFilter = selectedFilter,
                    onFilterChange = { onEvent(ClubStatsEvent.ChangeTopPerformerFilter(it)) },
                    onRefresh = { onEvent(ClubStatsEvent.Refresh) },
                    onOpponentSelected = onOpponentSelected,
                    onMatchDetailsOpened = onMatchDetailsOpened,
                    onTopPerformerClick = { onEvent(ClubStatsEvent.OpenTopPerformerMatchStats(it)) },
                )
            }
        }
        item(key = "lineup") {
            ClubLineupSection(
                state = lineupState,
                onEvent = onLineupEvent,
                onShowInfo = onShowLineupInfo,
                onReadOnlyPlayerClick = { player -> onEvent(ClubStatsEvent.OpenLineupPlayerStats(player.name)) },
            )
        }
    }
}

@Composable
private fun ClubLineupSection(
    state: LineupViewState,
    onEvent: (LineupEvent) -> Unit,
    onShowInfo: () -> Unit,
    onReadOnlyPlayerClick: (LineupPlayer) -> Unit,
) {
    Column {
        ClubLineupHeader(state = state, onEvent = onEvent)
        if (state.isHost && state.isEditing && state.viewedPreset == null && !state.isLibraryEnabled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = DimensionsImplementation.spacing.spacingXS)) {
                    Text(stringResource(Res.string.lineup_public_toggle))
                    Text(stringResource(Res.string.lineup_public_hint), style = MaterialTheme.typography.bodySmall)
                }
                Switch(
                    checked = state.isPublic,
                    onCheckedChange = { onEvent(LineupEvent.SetVisibility(it)) },
                    enabled = !state.isUpdatingVisibility && !state.isSaving,
                )
            }
        }
        state.errorMessage?.let { message -> Text(message, color = MaterialTheme.colorScheme.error) }
        state.visibilityError?.let { message -> Text(message, color = MaterialTheme.colorScheme.error) }
        if (state.isPublic && state.viewedPreset == null && !state.isEditing) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing4XS),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val interactionSource = remember { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()

                Text(
                    text = stringResource(Res.string.lineup_public_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IconButton(onClick = onShowInfo, interactionSource = interactionSource) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        tint = if (pressed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        contentDescription = stringResource(Res.string.lineup_public_info_action),
                    )
                }
            }
        }
        LineupScreen(state = state, onEvent = onEvent, onReadOnlyPlayerClick = onReadOnlyPlayerClick)
    }
}

@Composable
private fun ClubLineupHeader(
    state: LineupViewState,
    onEvent: (LineupEvent) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(if (state.isEditing) Res.string.lineup_edit_tactic else Res.string.lineup_builder_title),
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.isHost) {
            Row {
                if (state.isEditing) {
                    TextButton(
                        enabled = !state.isSaving,
                        onClick = { onEvent(LineupEvent.CancelEditing) },
                    ) {
                        Text(stringResource(Res.string.lineup_cancel), color = MaterialTheme.colorScheme.error)
                    }
                }
                if (!state.isEditing || !state.isLibraryEnabled) {
                    IconButton(
                        enabled = !state.isSaving && !state.isLoading,
                        onClick = { onEvent(if (state.isEditing) LineupEvent.SaveFormation else LineupEvent.StartEditing) },
                    ) {
                        Icon(
                            tint = AppColors.PrimaryColor,
                            imageVector = if (state.isEditing) Icons.Rounded.Check else Icons.Rounded.Edit,
                            contentDescription = stringResource(
                                if (state.isEditing) Res.string.lineup_save_formation else Res.string.lineup_edit_tactic,
                            ),
                        )
                    }
                }
                IconButton(
                    enabled = !state.isSaving && !state.isSharingLineup,
                    onClick = { onEvent(LineupEvent.ShareLineup) },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = stringResource(Res.string.lineup_share),
                    )
                }
            }
        }
    }
}

@Composable
private fun PublicLineupInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp).size(24.dp),
                )
            }
        },
        title = {
            Text(
                text = stringResource(Res.string.lineup_public_info_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Text(
                        text = stringResource(Res.string.lineup_public_info_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingS),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.button_close)) }
        },
    )
}

@ComponentPreviews
@Composable
private fun PublicLineupInfoDialogPreview() {
    AppPreview { PublicLineupInfoDialog(onDismiss = {}) }
}

@Composable
internal fun ClubStatsContent(
    club: ClubDefinition,
    stats: ClubStats,
    selectedMatchType: ProClubMatchType,
    isLoadingResults: Boolean,
    onMatchTypeChange: (ProClubMatchType) -> Unit,
    selectedFilter: ClubTopPerformerFilter,
    onFilterChange: (ClubTopPerformerFilter) -> Unit,
    onRefresh: () -> Unit,
    onOpponentSelected: ((ClubDefinition) -> Unit)?,
    onMatchDetailsOpened: () -> Unit = {},
    onTopPerformerClick: ((String) -> Unit)? = null,
) {
    ClubStatsHeader(club = club, stats = stats)
    stats.staleStatsSince?.let { EaStaleDataNotice(it, onRefresh) }
    VerticalSpacerXS()
    RecentResultsSection(
        results = stats.recentResults,
        club = club,
        selectedMatchType = selectedMatchType,
        isLoadingResults = isLoadingResults,
        onMatchTypeChange = onMatchTypeChange,
        onOpponentSelected = onOpponentSelected,
        errorMessage = stats.recentResultsError,
        onRetry = onRefresh,
        onMatchDetailsOpened = onMatchDetailsOpened,
        staleSince = stats.staleResultsSince,
    )
    VerticalSpacerXS()
    ClubStatsTopPerformerContent(
        stats = stats,
        selectedFilter = selectedFilter,
        onFilterChange = onFilterChange,
        onRefresh = onRefresh,
        onPlayerClick = onTopPerformerClick,
    )
}

@Composable
internal fun ClubStatsTopPerformerContent(
    stats: ClubStats,
    selectedFilter: ClubTopPerformerFilter,
    onFilterChange: (ClubTopPerformerFilter) -> Unit,
    onRefresh: () -> Unit,
    onPlayerClick: ((String) -> Unit)?,
) {
    if (stats.playerStatsUnavailable) {
        ClubStatsStateCard(
            title = stringResource(Res.string.club_stats_top_performers),
            description = stringResource(Res.string.club_stats_players_unavailable),
            icon = Icons.Outlined.CloudOff,
            actionLabel = stringResource(Res.string.common_retry),
            onAction = onRefresh,
        )
    } else {
        val topPerformerCards = remember(stats.playerStats, selectedFilter) {
            buildTopPerformerItems(stats, selectedFilter)
        }
        TopPerformerSection(
            cards = topPerformerCards,
            selectedFilter = selectedFilter,
            onFilterChange = onFilterChange,
            onPlayerClick = onPlayerClick,
            emptyLabel = stringResource(Res.string.player_ratings_no_data),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LineupPlayerStatsDialog(
    state: LineupPlayerStatsDialogUi,
    onDismiss: () -> Unit,
) {
    AppModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
            ) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(DimensionsImplementation.spacing.spacingXXS).size(28.dp),
                    )
                }
                Text(
                    text = stringResource(Res.string.lineup_player_stats_dialog_title, state.playerName),
                    style = AppTextStyles.headlineSmall(),
                )
            }
            if (state.isLoading) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingM),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS)) {
                        PlayerRatingSummary(state)
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
                    maxItemsInEachRow = 2,
                ) {
                    PlayerDialogStat(
                        label = stringResource(Res.string.player_detail_goals),
                        value = state.goals.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    PlayerDialogStat(
                        label = stringResource(Res.string.player_detail_assists),
                        value = state.assists.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    PlayerDialogStat(
                        label = stringResource(Res.string.player_detail_pass_success_rate),
                        value = "${state.passSuccessRate}%",
                        modifier = Modifier.weight(1f),
                    )
                    PlayerDialogStat(
                        label = stringResource(Res.string.player_detail_tackle_success_rate),
                        value = state.tackleSuccessRate?.let { "$it%" }
                            ?: stringResource(Res.string.club_stats_stat_unavailable),
                        modifier = Modifier.weight(1f),
                    )
                }
                state.errorMessage?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(stringResource(Res.string.button_close))
            }
        }
    }
}

@Composable
private fun PlayerRatingSummary(state: LineupPlayerStatsDialogUi) {
    val ratingText = state.averageRating?.let { "$it" }
        ?: stringResource(Res.string.lineup_player_stats_no_rating)
    val trendUi = PlayerDetailTopBarTrendUi(
        value = ratingText,
        valueColor = state.averageRating?.let { MaterialTheme.colorScheme.onSurface }
            ?: MaterialTheme.colorScheme.onSurfaceVariant,
        trend = state.trend,
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing4XS),
    ) {
        Text(
            text = stringResource(Res.string.lineup_player_stats_current_rating),
            style = AppTextStyles.bodyLargeBold(),
        )
        PlayerRatingTrendRow(trendUi)
    }
}

@Composable
private fun PlayerRatingTrendRow(trendUi: PlayerDetailTopBarTrendUi) {
    val iconColor =
        when (trendUi.trend) {
            PlayerTrendDirection.UP -> AppColors.PrimaryColor
            PlayerTrendDirection.FLAT -> AppColors.WarningColor
            PlayerTrendDirection.DOWN -> AppColors.ErrorColor
            null -> MaterialTheme.colorScheme.onSurfaceVariant
        }

    Row(
        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = trendUi.value,
            style = AppTextStyles.bodyLargeSemiBold(),
            color = trendUi.valueColor,
        )
        Icon(
            imageVector =
            when (trendUi.trend) {
                PlayerTrendDirection.UP -> Icons.AutoMirrored.Filled.TrendingUp
                PlayerTrendDirection.DOWN -> Icons.AutoMirrored.Filled.TrendingDown
                else -> Icons.AutoMirrored.Filled.TrendingFlat
            },
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier
                .size(20.dp)
                .background(iconColor.copy(alpha = 0.1f), CircleShape)
                .padding(DimensionsImplementation.spacing.spacing3XS),
        )
    }
}

@Composable
private fun PlayerDialogStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier.padding(DimensionsImplementation.spacing.spacingXS),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing4XS),
        ) {
            Text(
                text = value,
                style = AppTextStyles.bodyLargeBold(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun ClubStats.toLineupPlayers(): List<LineupPlayer> {
    val categorizedPlayers =
        playersByCategory.flatMap { (category, names) ->
            names.map { name ->
                LineupPlayer(
                    id = name.trim().lowercase(),
                    name = name,
                    position = category.lineupLabel,
                )
            }
        }

    return categorizedPlayers.ifEmpty {
        players.map { name ->
            LineupPlayer(
                id = name.trim().lowercase(),
                name = name,
                position = ClubPlayerCategory.UNKNOWN.lineupLabel,
            )
        }
    }
}

private val ClubPlayerCategory.lineupLabel: String
    get() =
        when (this) {
            ClubPlayerCategory.GOALKEEPER -> "TW"
            ClubPlayerCategory.DEFENDER -> "DEF"
            ClubPlayerCategory.MIDFIELDER -> "MID"
            ClubPlayerCategory.STRIKER -> "ST"
            ClubPlayerCategory.UNKNOWN -> "-"
        }

@Composable
private fun TopPerformerSection(
    cards: List<TopPerformerCardUiModel>,
    selectedFilter: ClubTopPerformerFilter,
    onFilterChange: (ClubTopPerformerFilter) -> Unit,
    onPlayerClick: ((String) -> Unit)?,
    emptyLabel: String,
) {
    val lazyListState = rememberLazyListState()
    var lastFilter by rememberSaveable { mutableStateOf(selectedFilter.name) }

    LaunchedEffect(selectedFilter) {
        if (lastFilter != selectedFilter.name) {
            lastFilter = selectedFilter.name
            if (cards.isNotEmpty()) lazyListState.animateScrollToItem(0)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
    ) {
        Text(
            text = stringResource(Res.string.club_stats_top_performers),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FilterButton(
            options = ClubTopPerformerFilter.entries,
            selected = selectedFilter,
            label = { filter ->
                stringResource(
                    when (filter) {
                        ClubTopPerformerFilter.SCORER -> Res.string.player_detail_goals
                        ClubTopPerformerFilter.ASSIST -> Res.string.club_stats_filter_assists
                        ClubTopPerformerFilter.PASS -> Res.string.player_detail_pass_success_rate
                        ClubTopPerformerFilter.TACKLE -> Res.string.player_detail_tackle_success_rate
                    },
                )
            },
            onSelected = onFilterChange,
        )
    }

    if (cards.isEmpty()) {
        Text(
            text = emptyLabel,
            style = MaterialTheme.typography.bodyLarge,
        )
        return
    }

    val cardTitles = remember(cards) { cards.mapIndexed { index, item -> "${index + 1}. ${item.playerName}" } }
    val cardModifier = Modifier.width(statsCardWidth(cardTitles))
    val isPercentage = selectedFilter == ClubTopPerformerFilter.PASS || selectedFilter == ClubTopPerformerFilter.TACKLE
    LazyRow(
        state = lazyListState,
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
        contentPadding = PaddingValues(horizontal = DimensionsImplementation.spacing.spacing4XS),
    ) {
        itemsIndexed(cards, key = { _, item -> item.playerName }) { index, item ->
            StatsCard(
                icon = {
                    when (selectedFilter) {
                        ClubTopPerformerFilter.SCORER -> {
                            Text(
                                "⚽",
                                fontSize = 16.sp,
                            )
                        }

                        ClubTopPerformerFilter.PASS, ClubTopPerformerFilter.TACKLE -> {
                            Icon(
                                imageVector = Icons.Default.GpsFixed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        else -> {
                            Icon(
                                imageVector = Icons.Default.Handshake,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                },
                title = cardTitles[index],
                modifier = onPlayerClick?.let { click ->
                    cardModifier.clickable { click(item.playerName) }
                } ?: cardModifier,
                percentage = isPercentage,
                currentValue = item.value,
                maxValue = if (isPercentage) 100 else cards[0].value,
            )
        }
    }
}

@Composable
fun EmptyClubStatsScreenComponent(
    onRetryClick: () -> Unit,
    errorMessage: String? = null,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(
                top = DimensionsImplementation.spacing.spacingS,
                bottom = LocalFloatingBottomBarInset.current,
            ),
    ) {
        ClubStatsStateCard(
            title = stringResource(Res.string.club_stats_unavailable_title),
            description = stringResource(Res.string.club_stats_unavailable_desc),
            icon = Icons.Outlined.CloudOff,
            actionLabel = stringResource(Res.string.common_retry),
            onAction = onRetryClick,
            details = errorMessage,
        )
    }
}

@ScreenPreviews
@Composable
private fun EmptyClubStatsScreenPreview() {
    AppPreview {
        EmptyClubStatsScreenComponent(
            onRetryClick = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun ProClubStatsScreenPreview() {
    AppPreview {
        ProClubStatsScreenContent(
            club = ClubStatsPreviewData.club,
            state = ClubStatsViewState.empty().copy(stats = ClubStatsPreviewData.stats),
            lineupState = previewLineupState(),
            onEvent = {},
            onLineupEvent = {},
            onOpponentSelected = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun ProClubStatsLoadingPreview() {
    AppPreview {
        ProClubStatsScreenContent(
            club = ClubStatsPreviewData.club,
            state = ClubStatsViewState.empty().copy(isLoading = true),
            lineupState = LineupViewState.empty(),
            onEvent = {},
            onLineupEvent = {},
            onOpponentSelected = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun ProClubStatsErrorPreview() {
    AppPreview {
        ProClubStatsScreenContent(
            club = ClubStatsPreviewData.club,
            state = ClubStatsViewState.empty().copy(errorMessage = "Die Verbindung zum Server ist momentan nicht verfuegbar."),
            lineupState = LineupViewState.empty(),
            onEvent = {},
            onLineupEvent = {},
            onOpponentSelected = {},
        )
    }
}

private val previewPlayerStats = LineupPlayerStatsDialogUi(
    playerName = "Alex",
    averageRating = 8.4,
    trend = PlayerTrendDirection.UP,
    goals = 18,
    assists = 8,
    passSuccessRate = 87,
    tackleSuccessRate = 67,
    isLoading = false,
    errorMessage = null,
)

@ScreenPreviews
@Composable
private fun LineupPlayerStatsDialogPreview() {
    AppPreview { LineupPlayerStatsDialog(previewPlayerStats, onDismiss = {}) }
}

@ComponentPreviews
@Composable
private fun PlayerRatingSummaryPreview() {
    AppPreview {
        Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS)) {
            PlayerRatingSummary(previewPlayerStats)
            PlayerRatingSummary(previewPlayerStats.copy(averageRating = 6.2, trend = PlayerTrendDirection.DOWN))
            PlayerRatingSummary(previewPlayerStats.copy(averageRating = null, trend = null))
        }
    }
}

@ComponentPreviews
@Composable
private fun TopPerformerSectionPreview() {
    AppPreview {
        Column {
            TopPerformerSection(
                cards = buildTopPerformerItems(ClubStatsPreviewData.stats, ClubTopPerformerFilter.SCORER),
                selectedFilter = ClubTopPerformerFilter.SCORER,
                onFilterChange = {},
                onPlayerClick = {},
                emptyLabel = stringResource(Res.string.player_ratings_no_data),
            )
        }
    }
}
