package com.example.ofcapp.presentation.clubstats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.application.PlayerDetailTopBarTrendUi
import com.example.ofcapp.components.StatsCard
import com.example.ofcapp.components.buttons.FilterButton
import com.example.ofcapp.components.statsCardWidth
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.domain.model.clubstats.ClubPlayerCategory
import com.example.ofcapp.domain.model.clubstats.ClubStats
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType
import com.example.ofcapp.presentation.clubstats.components.ClubStatsHeader
import com.example.ofcapp.presentation.clubstats.components.ClubStatsSkeleton
import com.example.ofcapp.presentation.clubstats.components.ClubStatsStateCard
import com.example.ofcapp.presentation.clubstats.components.RecentResultsSection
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
import ofcapp.composeapp.generated.resources.player_detail_assists
import ofcapp.composeapp.generated.resources.player_detail_goals
import ofcapp.composeapp.generated.resources.player_detail_pass_success_rate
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
        onEvent = viewModel::onEvent,
        onLineupEvent = lineupViewModel::onEvent,
        onOpponentSelected = onOpponentSelected,
        snackbarHostState = snackbarHostState,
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
        if (lineupState.isPublic && showLineupInfo) {
            PublicLineupInfoSheet(onDismiss = { showLineupInfo = false })
        }

        when {
            state.isLoading && state.stats == null -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = floatingBottomBarInset),
                ) {
                    item { ClubStatsSkeleton() }
                }
            }

            state.stats == null -> {
                EmptyClubStatsScreenComponent(
                    onRetryClick = { onEvent(ClubStatsEvent.Refresh) },
                    errorMessage = state.errorMessage,
                )
            }

            else -> {
                val stats = state.stats
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = floatingBottomBarInset),
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS, Alignment.Top),
                ) {
                    item(key = "stats") {
                        Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS)) {
                            ClubStatsContent(
                                club = club,
                                stats = stats,
                                selectedMatchType = state.selectedMatchType,
                                isLoadingResults = state.isLoadingResults,
                                onMatchTypeChange = { onEvent(ClubStatsEvent.ChangeMatchType(it)) },
                                selectedFilter = state.selectedTopPerformerFilter,
                                onFilterChange = { onEvent(ClubStatsEvent.ChangeTopPerformerFilter(it)) },
                                onRefresh = { onEvent(ClubStatsEvent.Refresh) },
                                onOpponentSelected = onOpponentSelected,
                            )
                        }
                    }
                    item(key = "lineup") {
                        Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS)) {
                            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))

                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(Res.string.lineup_builder_title),
                                    style = AppTextStyles.headlineSmall(),
                                )
                                if (lineupState.isHost) {
                                    Row {
                                        if (lineupState.isEditing) {
                                            IconButton(
                                                enabled = !lineupState.isSaving,
                                                onClick = {
                                                    onLineupEvent(LineupEvent.CancelEditing)
                                                },
                                                content = {
                                                    Icon(
                                                        tint = MaterialTheme.colorScheme.error,
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = stringResource(Res.string.lineup_cancel),
                                                    )
                                                },
                                            )
                                        }
                                        IconButton(
                                            enabled = !lineupState.isSaving,
                                            onClick = {
                                                onLineupEvent(
                                                    if (lineupState.isEditing) {
                                                        LineupEvent.SaveFormation
                                                    } else {
                                                        LineupEvent.StartEditing
                                                    },
                                                )
                                            },
                                            content = {
                                                Icon(
                                                    tint = AppColors.PrimaryColor,
                                                    imageVector =
                                                    if (lineupState.isEditing) {
                                                        Icons.Rounded.Check
                                                    } else {
                                                        Icons.Rounded.Edit
                                                    },
                                                    contentDescription = stringResource(
                                                        if (lineupState.isEditing) {
                                                            Res.string.lineup_save_formation
                                                        } else {
                                                            Res.string.lineup_edit_tactic
                                                        },
                                                    ),
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                            if (lineupState.isHost && lineupState.isEditing) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stringResource(Res.string.lineup_public_toggle))
                                        Text(
                                            stringResource(Res.string.lineup_public_hint),
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                    Switch(
                                        checked = lineupState.isPublic,
                                        onCheckedChange = { onLineupEvent(LineupEvent.SetVisibility(it)) },
                                        enabled = !lineupState.isUpdatingVisibility && !lineupState.isSaving,
                                    )
                                }
                            }
                            lineupState.errorMessage?.let { message ->
                                Text(message, color = MaterialTheme.colorScheme.error)
                            }
                            lineupState.visibilityError?.let { message ->
                                Text(message, color = MaterialTheme.colorScheme.error)
                            }
                            if (lineupState.isPublic) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing4XS),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(Res.string.lineup_public_notice),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    IconButton(onClick = { showLineupInfo = true }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Info,
                                            contentDescription = stringResource(Res.string.lineup_public_info_action),
                                        )
                                    }
                                }
                            }
                            LineupScreen(
                                state = lineupState,
                                onEvent = onLineupEvent,
                                onReadOnlyPlayerClick = { player ->
                                    onEvent(ClubStatsEvent.OpenLineupPlayerStats(player.name))
                                },
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = floatingBottomBarInset),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PublicLineupInfoSheet(onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
        ) {
            Text(
                text = stringResource(Res.string.lineup_public_info_title),
                style = AppTextStyles.headlineSmall(),
            )
            Text(
                text = stringResource(Res.string.lineup_public_info_description),
                style = MaterialTheme.typography.bodyMedium,
            )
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
internal fun ClubStatsContent(
    club: ClubDefinition,
    stats: ClubStats,
    selectedMatchType: ProClubMatchType,
    isLoadingResults: Boolean,
    onMatchTypeChange: (ProClubMatchType) -> Unit,
    selectedFilter: ClubTopPerformerFilter,
    onFilterChange: (ClubTopPerformerFilter) -> Unit,
    onRefresh: () -> Unit,
    onOpponentSelected: (ClubDefinition) -> Unit,
) {
    ClubStatsHeader(club = club, stats = stats)
    RecentResultsSection(
        results = stats.recentResults,
        club = club,
        selectedMatchType = selectedMatchType,
        isLoadingResults = isLoadingResults,
        onMatchTypeChange = onMatchTypeChange,
        onOpponentSelected = onOpponentSelected,
        errorMessage = stats.recentResultsError,
        onRetry = onRefresh,
    )
    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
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
    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS)) {
                        PlayerRatingSummary(state)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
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
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(Res.string.club_stats_top_performers),
            style = AppTextStyles.headlineSmall(),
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
    LazyRow(
        state = lazyListState,
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
        contentPadding = PaddingValues(horizontal = 2.dp),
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

                        ClubTopPerformerFilter.PASS -> {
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
                modifier = cardModifier,
                percentage = selectedFilter == ClubTopPerformerFilter.PASS,
                currentValue = item.value,
                maxValue = if (selectedFilter == ClubTopPerformerFilter.PASS) 100 else cards[0].value,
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
            .padding(bottom = LocalFloatingBottomBarInset.current),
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
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
                emptyLabel = stringResource(Res.string.player_ratings_no_data),
            )
        }
    }
}
