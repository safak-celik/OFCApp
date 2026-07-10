package com.example.ofcapp.presentation.clubstats

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.ofcapp.components.StatsCard
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.domain.model.clubstats.ClubPlayerCategory
import com.example.ofcapp.domain.model.clubstats.ClubStats
import com.example.ofcapp.presentation.clubstats.components.RecentResultsSection
import com.example.ofcapp.presentation.clubstats.components.WinDrawLossPieChart
import com.example.ofcapp.presentation.lineup.LineupIntent
import com.example.ofcapp.presentation.lineup.LineupPlayer
import com.example.ofcapp.presentation.lineup.LineupScreen
import com.example.ofcapp.presentation.lineup.LineupViewModel
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_stats_history_title
import ofcapp.composeapp.generated.resources.club_stats_loading
import ofcapp.composeapp.generated.resources.club_stats_unavailable_desc
import ofcapp.composeapp.generated.resources.club_stats_unavailable_title
import ofcapp.composeapp.generated.resources.common_retry
import ofcapp.composeapp.generated.resources.lineup_builder_title
import ofcapp.composeapp.generated.resources.lineup_cancel
import ofcapp.composeapp.generated.resources.lineup_edit_tactic
import ofcapp.composeapp.generated.resources.lineup_save_formation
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

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            viewModel.onEvent(ClubStatsEvent.ConsumeErrorMessage)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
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
                    Text(
                        text = stringResource(Res.string.club_stats_history_title),
                        style = AppTextStyles.headlineSmall(),
                    )
                    WinDrawLossPieChart(
                        wins = stats.wins,
                        draws = stats.draws,
                        losses = stats.losses,
                    )
                    RecentResultsSection(
                        results = stats.recentResults,
                        selectedMatchType = state.selectedMatchType,
                        isLoadingResults = state.isLoadingResults,
                        onMatchTypeChange = { viewModel.onEvent(ClubStatsEvent.ChangeMatchType(it)) },
                    )
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))

                    TopPerformerSection(
                        cards = viewModel.topPerformerItems(),
                        selectedFilter = state.selectedTopPerformerFilter,
                        onFilterChange = { viewModel.onEvent(ClubStatsEvent.ChangeTopPerformerFilter(it)) },
                        emptyLabel = stringResource(Res.string.player_ratings_no_data),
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
                    )
                }
            }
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
        modifier = Modifier.fillMaxSize(),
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
