package com.example.ofcapp.screens.clubstats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.screens.clubstats.components.ClubPlayersSection
import com.example.ofcapp.screens.clubstats.components.RecentResultsSection
import com.example.ofcapp.screens.clubstats.components.WinDrawLossPieChart
import com.example.ofcapp.screens.summary.details.StatCard
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_stats_loading
import ofcapp.composeapp.generated.resources.club_stats_overview
import ofcapp.composeapp.generated.resources.club_stats_stat_draws
import ofcapp.composeapp.generated.resources.club_stats_stat_losses
import ofcapp.composeapp.generated.resources.club_stats_stat_matches
import ofcapp.composeapp.generated.resources.club_stats_stat_wins
import ofcapp.composeapp.generated.resources.club_stats_unavailable_desc
import ofcapp.composeapp.generated.resources.club_stats_unavailable_title
import ofcapp.composeapp.generated.resources.common_retry
import org.jetbrains.compose.resources.stringResource

@Composable
fun ProClubStatsScreen(
    onNavigateToPlayerDetails: (String) -> Unit,
    viewModel: ClubStatsViewModel,
) {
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
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS, Alignment.Top),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS, Alignment.Top),
                    ) {
                        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                        Text(
                            text = stringResource(Res.string.club_stats_overview),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                StatCard(
                                    title = stringResource(Res.string.club_stats_stat_matches),
                                    value = stats.totalMatches.toString(),
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(DimensionsImplementation.spacing.spacingXXS))
                                StatCard(
                                    title = stringResource(Res.string.club_stats_stat_wins),
                                    value = stats.wins.toString(),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                            Row(modifier = Modifier.fillMaxWidth()) {
                                StatCard(
                                    title = stringResource(Res.string.club_stats_stat_draws),
                                    value = stats.draws.toString(),
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(DimensionsImplementation.spacing.spacingXXS))
                                StatCard(
                                    title = stringResource(Res.string.club_stats_stat_losses),
                                    value = stats.losses.toString(),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))
                        WinDrawLossPieChart(
                            wins = stats.wins,
                            draws = stats.draws,
                            losses = stats.losses,
                        )
                        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingM))
                        RecentResultsSection(results = stats.recentResults)
                        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingM))
                        ClubPlayersSection(
                            players = stats.players,
                            onPlayerSelected = { playerName ->
                                onNavigateToPlayerDetails(playerName)
                            },
                        )
                    }
                }
            }
        }
    }
}
