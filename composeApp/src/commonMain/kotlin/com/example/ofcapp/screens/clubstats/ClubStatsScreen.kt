package com.example.ofcapp.screens.clubstats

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.components.StatsCard
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.screens.clubstats.components.ClubPlayersSection
import com.example.ofcapp.screens.clubstats.components.RecentResultsSection
import com.example.ofcapp.screens.clubstats.components.WinDrawLossPieChart
import com.example.ofcapp.utils.AppTextStyles
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_stats_category_defender
import ofcapp.composeapp.generated.resources.club_stats_category_goalkeeper
import ofcapp.composeapp.generated.resources.club_stats_category_midfielder
import ofcapp.composeapp.generated.resources.club_stats_category_striker
import ofcapp.composeapp.generated.resources.club_stats_history_title
import ofcapp.composeapp.generated.resources.club_stats_lineup_title
import ofcapp.composeapp.generated.resources.club_stats_loading
import ofcapp.composeapp.generated.resources.club_stats_unavailable_desc
import ofcapp.composeapp.generated.resources.club_stats_unavailable_title
import ofcapp.composeapp.generated.resources.common_retry
import ofcapp.composeapp.generated.resources.player_ratings_no_data
import org.jetbrains.compose.resources.stringResource

@Composable
fun ProClubStatsScreen(
    onNavigateToPlayerDetails: (String) -> Unit,
    viewModel: ClubStatsViewModel,
) {
    TrackScreenView(AnalyticsScreen.CLUB_STATS)

    val state = viewModel.state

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
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(Res.string.club_stats_unavailable_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                    Text(
                        text = stringResource(Res.string.club_stats_unavailable_desc),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingM))
                    PrimaryButton(
                        text = stringResource(Res.string.common_retry),
                        onClick = { viewModel.onEvent(ClubStatsEvent.Refresh) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            else -> {
                val stats = state.stats
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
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
                        players = stats.playerStats,
                        emptyLabel = stringResource(Res.string.player_ratings_no_data),
                    )
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))

                    Text(
                        text = stringResource(Res.string.club_stats_lineup_title),
                        style = AppTextStyles.headlineSmall(),
                    )

                    listOf(
                        ClubPlayerCategory.GOALKEEPER to stringResource(Res.string.club_stats_category_goalkeeper),
                        ClubPlayerCategory.DEFENDER to stringResource(Res.string.club_stats_category_defender),
                        ClubPlayerCategory.MIDFIELDER to stringResource(Res.string.club_stats_category_midfielder),
                        ClubPlayerCategory.STRIKER to stringResource(Res.string.club_stats_category_striker),
                    ).forEach { (category, title) ->
                        val players = stats.playersByCategory[category].orEmpty()
                        if (players.isNotEmpty()) {
                            PlayerCategorySection(
                                title = title,
                                players = players.sortedBy { it.lowercase() },
                                onNavigateToPlayerDetails = onNavigateToPlayerDetails,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))
                }
            }
        }
    }
}

private enum class TopPerformerFilter(val label: String) {
    SCORER("Scores"),
    ASSIST("Assists"),
}

@Composable
private fun TopPerformerSection(
    players: List<ClubPlayerStats>,
    emptyLabel: String,
) {
    var selectedFilter by remember { mutableStateOf(TopPerformerFilter.SCORER) }
    var dropdownExpanded by remember { mutableStateOf(false) }
    val lazyListState = rememberLazyListState()
    val arrowRotation by animateFloatAsState(
        targetValue = if (dropdownExpanded) 180f else 0f,
        label = "topPerformerDropdownArrowRotation",
    )

    LaunchedEffect(selectedFilter) {
        lazyListState.scrollToItem(0)
    }

    val sortedPlayers = remember(players, selectedFilter) {
        players
            .sortedWith(
                compareByDescending<ClubPlayerStats> {
                    when (selectedFilter) {
                        TopPerformerFilter.SCORER -> it.goals
                        TopPerformerFilter.ASSIST -> it.assists
                    }
                }.thenBy { it.playerName.lowercase() },
            )
            .filter {
                when (selectedFilter) {
                    TopPerformerFilter.SCORER -> it.goals > 0
                    TopPerformerFilter.ASSIST -> it.assists > 0
                }
            }
            .take(3)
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
                    style = AppTextStyles.bodyLargeBold(),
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
                TopPerformerFilter.entries.forEach { filter ->
                    DropdownMenuItem(
                        text = { Text(filter.label) },
                        onClick = {
                            selectedFilter = filter
                            dropdownExpanded = false
                        },
                    )
                }
            }
        }
    }

    if (sortedPlayers.isEmpty()) {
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
        items(sortedPlayers.withIndex().toList(), key = { (_, playerStats) -> playerStats.playerName }) { (index, playerStats) ->
            val value =
                when (selectedFilter) {
                    TopPerformerFilter.SCORER -> playerStats.goals
                    TopPerformerFilter.ASSIST -> playerStats.assists
                }
            StatsCard(
                icon = {
                    if (selectedFilter == TopPerformerFilter.SCORER) {
                        Text("⚽", fontSize = 16.sp)
                    } else {
                        Icon(
                            imageVector = Icons.Default.Handshake, // Dein Vector-Icon
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary, // Optional: Icon in deiner App-Farbe einfärben
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
                title = "${index + 1}. ${playerStats.playerName}",
                value = value.toString(),
                modifier = Modifier.width(180.dp),
            )
        }
    }
}

@Composable
private fun PlayerCategorySection(
    title: String,
    players: List<String>,
    onNavigateToPlayerDetails: (String) -> Unit,
) {
    Spacer(modifier = Modifier.height(2.dp))
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Start,
    )
    ClubPlayersSection(
        players = players,
        onPlayerSelected = onNavigateToPlayerDetails,
        showSectionTitle = false,
    )
}
