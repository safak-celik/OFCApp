package com.example.ofcapp.presentation.clubstats

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.application.PlayerDetailTopBarTrendUi
import com.example.ofcapp.components.StatsCard
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.domain.model.clubstats.ClubPlayerCategory
import com.example.ofcapp.domain.model.clubstats.ClubStats
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType
import com.example.ofcapp.presentation.clubstats.components.RecentResultsSection
import com.example.ofcapp.presentation.clubstats.components.WinDrawLossPieChart
import com.example.ofcapp.presentation.lineup.LineupIntent
import com.example.ofcapp.presentation.lineup.LineupPlayer
import com.example.ofcapp.presentation.lineup.LineupScreen
import com.example.ofcapp.presentation.lineup.LineupViewModel
import com.example.ofcapp.presentation.summary.details.PlayerTrendDirection
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_stats_history_title
import ofcapp.composeapp.generated.resources.club_stats_loading
import ofcapp.composeapp.generated.resources.club_stats_players_unavailable
import ofcapp.composeapp.generated.resources.club_stats_unavailable_desc
import ofcapp.composeapp.generated.resources.club_stats_unavailable_title
import ofcapp.composeapp.generated.resources.common_retry
import ofcapp.composeapp.generated.resources.lineup_builder_title
import ofcapp.composeapp.generated.resources.lineup_cancel
import ofcapp.composeapp.generated.resources.lineup_edit_tactic
import ofcapp.composeapp.generated.resources.lineup_player_stats_current_rating
import ofcapp.composeapp.generated.resources.lineup_player_stats_dialog_title
import ofcapp.composeapp.generated.resources.lineup_player_stats_no_rating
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
) {
    TrackScreenView(AnalyticsScreen.CLUB_STATS)
    val state = viewModel.state
    val lineupState = lineupViewModel.state
    val floatingBottomBarInset = LocalFloatingBottomBarInset.current
    val pullToRefreshState = rememberPullToRefreshState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onEvent(ClubStatsEvent.ConsumeErrorMessage)
        }
    }

    PullToRefreshBox(
        state = pullToRefreshState,
        isRefreshing = state.isLoading && state.stats != null,
        onRefresh = { viewModel.onEvent(ClubStatsEvent.Refresh) },
        modifier = Modifier.fillMaxSize(),
    ) {
        state.selectedLineupPlayerStats?.let { dialogState ->
            LineupPlayerStatsDialog(
                state = dialogState,
                onDismiss = { viewModel.onEvent(ClubStatsEvent.CloseLineupPlayerStats) },
            )
        }

        when {
            state.isLoading && state.stats == null -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
                    Text(stringResource(Res.string.club_stats_loading))
                }
            }

            state.stats == null -> {
                EmptyClubStatsScreenComponent(
                    onRetryClick = { viewModel.onEvent(ClubStatsEvent.Refresh) },
                )
            }

            else -> {
                val stats = state.stats
                LaunchedEffect(stats.playersByCategory) {
                    lineupViewModel.setAvailablePlayers(stats.toLineupPlayers())
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = floatingBottomBarInset),
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS, Alignment.Top),
                ) {
                    ClubStatsContent(
                        stats = stats,
                        selectedMatchType = state.selectedMatchType,
                        isLoadingResults = state.isLoadingResults,
                        onMatchTypeChange = { viewModel.onEvent(ClubStatsEvent.ChangeMatchType(it)) },
                        selectedFilter = state.selectedTopPerformerFilter,
                        onFilterChange = { viewModel.onEvent(ClubStatsEvent.ChangeTopPerformerFilter(it)) },
                    )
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
                                            lineupViewModel.onEvent(LineupIntent.CancelEditing)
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
                                        lineupViewModel.onEvent(
                                            if (lineupState.isEditing) {
                                                LineupIntent.SaveFormation
                                            } else {
                                                LineupIntent.StartEditing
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
                    LineupScreen(
                        state = lineupState,
                        onIntent = lineupViewModel::onEvent,
                        onReadOnlyPlayerClick = { player ->
                            viewModel.onEvent(ClubStatsEvent.OpenLineupPlayerStats(player.name))
                        },
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = floatingBottomBarInset),
        )
    }
}

@Composable
internal fun ClubStatsContent(
    stats: ClubStats,
    selectedMatchType: ProClubMatchType,
    isLoadingResults: Boolean,
    onMatchTypeChange: (ProClubMatchType) -> Unit,
    selectedFilter: ClubTopPerformerFilter,
    onFilterChange: (ClubTopPerformerFilter) -> Unit,
) {
    Text(
        text = stringResource(Res.string.club_stats_history_title),
        style = AppTextStyles.headlineSmall(),
    )
    WinDrawLossPieChart(wins = stats.wins, draws = stats.draws, losses = stats.losses)
    RecentResultsSection(
        results = stats.recentResults,
        selectedMatchType = selectedMatchType,
        isLoadingResults = isLoadingResults,
        onMatchTypeChange = onMatchTypeChange,
        errorMessage = stats.recentResultsError,
    )
    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
    if (stats.playerStatsUnavailable) {
        Text(
            text = stringResource(Res.string.club_stats_players_unavailable),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
        )
    } else {
        TopPerformerSection(
            cards = buildTopPerformerItems(stats, selectedFilter),
            selectedFilter = selectedFilter,
            onFilterChange = onFilterChange,
            emptyLabel = stringResource(Res.string.player_ratings_no_data),
        )
    }
}

@Composable
private fun LineupPlayerStatsDialog(
    state: LineupPlayerStatsDialogUi,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(Res.string.lineup_player_stats_dialog_title, state.playerName),
                style = AppTextStyles.bodyLargeBold(),
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
            ) {
                if (state.isLoading) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS, Alignment.CenterHorizontally),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.wrapContentSize(),
                        )
                    }
                } else {
                    PlayerRatingSummary(state)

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
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.lineup_cancel))
            }
        },
    )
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
    var dropdownExpanded by remember { mutableStateOf(false) }
    val lazyListState = rememberLazyListState()
    val arrowRotation by animateFloatAsState(
        targetValue = if (dropdownExpanded) 180f else 0f,
        label = "topPerformerDropdownArrowRotation",
    )

    LaunchedEffect(selectedFilter) {
        if (cards.isNotEmpty()) {
            lazyListState.animateScrollToItem(0)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Top-Performer",
            style = AppTextStyles.headlineSmall(),
        )
        Box {
            TextButton(onClick = { dropdownExpanded = !dropdownExpanded }) {
                Text(
                    text = selectedFilter.label,
                    style = AppTextStyles.bodyMediumSemiBold(),
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.rotate(arrowRotation),
                )
            }
            DropdownMenu(
                expanded = dropdownExpanded,
                onDismissRequest = { dropdownExpanded = false },
                containerColor = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp),
                tonalElevation = DimensionsImplementation.spacing.spacing3XS,
            ) {
                ClubTopPerformerFilter.entries.forEach { filter ->
                    DropdownMenuItem(
                        text = { Text(filter.label) },
                        onClick = {
                            onFilterChange(filter)
                            dropdownExpanded = false
                        },
                    )
                }
            }
        }
    }

    if (cards.isEmpty()) {
        Text(
            text = emptyLabel,
            style = MaterialTheme.typography.bodyLarge,
        )
        return
    }

    LazyRow(
        state = lazyListState,
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
        contentPadding = PaddingValues(horizontal = 2.dp),
    ) {
        items(cards.withIndex().toList(), key = { (_, item) -> item.playerName }) { (index, item) ->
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
                title = "${index + 1}. ${item.playerName}",
                percentage = selectedFilter == ClubTopPerformerFilter.PASS,
                currentValue = item.value,
                maxValue = if (selectedFilter == ClubTopPerformerFilter.PASS) 100 else cards[0].value,
            )
        }
    }
}

@Composable
fun EmptyClubStatsScreenComponent(onRetryClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            modifier = Modifier.size(width = 200.dp, height = 200.dp),
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = AppColors.AccentBlue,
        )
        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))

        Text(
            text = stringResource(Res.string.club_stats_unavailable_title),
            style = AppTextStyles.titleMediumSemiBold(),
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))
        Text(
            text = stringResource(Res.string.club_stats_unavailable_desc),
            style = AppTextStyles.bodyMedium(),
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.weight(1f))

        PrimaryButton(
            text = stringResource(Res.string.common_retry),
            onClick = { onRetryClick() },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
@Preview
fun EmptySummaryScreenComponentPreview() {
    Surface {
        EmptyClubStatsScreenComponent(
            onRetryClick = {},
        )
    }
}
