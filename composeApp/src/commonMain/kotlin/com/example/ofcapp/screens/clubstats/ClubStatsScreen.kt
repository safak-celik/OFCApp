package com.example.ofcapp.screens.clubstats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.screens.summary.details.StatCard
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_stats_chart_empty
import ofcapp.composeapp.generated.resources.club_stats_chart_title
import ofcapp.composeapp.generated.resources.club_stats_loading
import ofcapp.composeapp.generated.resources.club_stats_overview
import ofcapp.composeapp.generated.resources.club_stats_players_empty
import ofcapp.composeapp.generated.resources.club_stats_players_title
import ofcapp.composeapp.generated.resources.club_stats_recent_results_empty
import ofcapp.composeapp.generated.resources.club_stats_recent_results_title
import ofcapp.composeapp.generated.resources.club_stats_stat_draws
import ofcapp.composeapp.generated.resources.club_stats_stat_losses
import ofcapp.composeapp.generated.resources.club_stats_stat_matches
import ofcapp.composeapp.generated.resources.club_stats_stat_wins
import ofcapp.composeapp.generated.resources.club_stats_unavailable_desc
import ofcapp.composeapp.generated.resources.club_stats_unavailable_title
import ofcapp.composeapp.generated.resources.common_retry
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProClubStatsScreen(
    onNavigateToPlayerDetails: (String) -> Unit,
    viewModel: ClubStatsViewModel,
) {
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.onEvent(ClubStatsEvent.ConsumeErrorMessage)
        }
    }

    Scaffold(
        containerColor = Color.White,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.White,
                    ),
                title = { Text(ActiveClub.current.displayName) },
            )
        },
    ) { padding ->
        when {
            state.isLoading && state.stats == null -> {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(padding),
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
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(DimensionsImplementation.spacing.spacingS),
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
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(DimensionsImplementation.spacing.spacingS),
                    shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
                    color = Color.White,
                    shadowElevation = DimensionsImplementation.spacing.spacing3XS,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(DimensionsImplementation.spacing.spacingS),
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

@Composable
private fun RecentResultsSection(results: List<String>) {
    Text(
        modifier = Modifier.fillMaxWidth().padding(start = DimensionsImplementation.spacing.spacingXS),
        textAlign = TextAlign.Start,
        text = stringResource(Res.string.club_stats_recent_results_title),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
    )
    if (results.isEmpty()) {
        Text(
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start,
            text = stringResource(Res.string.club_stats_recent_results_empty),
            style = MaterialTheme.typography.bodyMedium,
        )
        return
    }

    Surface(
        modifier = Modifier.padding(DimensionsImplementation.spacing.spacingXS),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
        color = Color.White,
        shadowElevation = DimensionsImplementation.spacing.spacing3XS,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            results.take(5).forEachIndexed { _, score ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = DimensionsImplementation.spacing.spacingXS,
                                vertical = DimensionsImplementation.spacing.spacingXS,
                            ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = score,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Icon(
                        imageVector = score.resultIcon(),
                        contentDescription = null,
                        tint = score.resultColor(),
                    )
                }
            }
        }
    }
}


private fun String.resultIcon() = when (toMatchResult()) {
    MatchResult.WIN -> Icons.Default.Check
    MatchResult.LOSS -> Icons.Default.Close
    MatchResult.DRAW -> Icons.Default.Remove
    MatchResult.UNKNOWN -> Icons.Default.Remove
}

private fun String.resultColor() = when (toMatchResult()) {
    MatchResult.WIN -> Color(0xFF66BB6A)
    MatchResult.LOSS -> Color(0xFFEF5350)
    MatchResult.DRAW -> Color(0xFFFFA726)
    MatchResult.UNKNOWN -> Color(0xFF9E9E9E)
}

private fun String.toMatchResult(): MatchResult {
    val parts = split(":")
    if (parts.size != 2) return MatchResult.UNKNOWN

    val ownGoals = parts[0].trim().toIntOrNull() ?: return MatchResult.UNKNOWN
    val opponentGoals = parts[1].trim().toIntOrNull() ?: return MatchResult.UNKNOWN

    return when {
        ownGoals > opponentGoals -> MatchResult.WIN
        ownGoals < opponentGoals -> MatchResult.LOSS
        else -> MatchResult.DRAW
    }
}

private enum class MatchResult {
    WIN,
    DRAW,
    LOSS,
    UNKNOWN,
}

@Composable
private fun ClubPlayersSection(
    players: List<String>,
    onPlayerSelected: (String) -> Unit,
) {
    Text(
        modifier = Modifier.fillMaxWidth().padding(start = DimensionsImplementation.spacing.spacingXS),
        textAlign = TextAlign.Start,
        text = stringResource(Res.string.club_stats_players_title),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
    )

    if (players.isEmpty()) {
        Text(
            text = stringResource(Res.string.club_stats_players_empty),
            style = MaterialTheme.typography.bodyMedium,
        )
        return
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .padding(DimensionsImplementation.spacing.spacingXS),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
        color = Color.White,
        shadowElevation = DimensionsImplementation.spacing.spacing3XS,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
        ) {
            players.forEachIndexed { index, playerName ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable { onPlayerSelected(playerName) }
                            .padding(
                                horizontal = DimensionsImplementation.spacing.spacingXS,
                                vertical = DimensionsImplementation.spacing.spacingXS,
                            ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = playerName, style = MaterialTheme.typography.bodyLarge)
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color.Black,
                    )
                }

                if (index < players.lastIndex) {
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun WinDrawLossPieChart(
    wins: Int,
    draws: Int,
    losses: Int,
) {
    val total = (wins + draws + losses).coerceAtLeast(0)
    if (total == 0) {
        Text(
            text = stringResource(Res.string.club_stats_chart_empty),
            style = MaterialTheme.typography.bodyMedium,
        )
        return
    }

    val winsSweep = 360f * wins.toFloat() / total.toFloat()
    val drawsSweep = 360f * draws.toFloat() / total.toFloat()
    val lossesSweep = 360f - winsSweep - drawsSweep

    val winsPercent = ((wins.toDouble() / total.toDouble()) * 100.0).roundToInt()
    val drawsPercent = ((draws.toDouble() / total.toDouble()) * 100.0).roundToInt()
    val lossesPercent = 100 - winsPercent - drawsPercent


    Text(
        modifier = Modifier.fillMaxWidth().padding(start = DimensionsImplementation.spacing.spacingXS),
        textAlign = TextAlign.Start,
        text = stringResource(Res.string.club_stats_chart_title),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
    )
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .padding(DimensionsImplementation.spacing.spacingXS),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
        color = Color.White,
        shadowElevation = DimensionsImplementation.spacing.spacing3XS,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DimensionsImplementation.spacing.spacingS),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Canvas(modifier = Modifier.size(170.dp)) {
                var startAngle = -90f
                drawArc(
                    color = Color(0xFF66BB6A),
                    startAngle = startAngle,
                    sweepAngle = winsSweep,
                    useCenter = true,
                )
                startAngle += winsSweep

                drawArc(
                    color = Color.Black,
                    startAngle = startAngle,
                    sweepAngle = drawsSweep,
                    useCenter = true,
                )
                startAngle += drawsSweep

                drawArc(
                    color = Color(0xFFEF5350),
                    startAngle = startAngle,
                    sweepAngle = lossesSweep,
                    useCenter = true,
                )
            }
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
            StatsLegendItem(
                label = stringResource(Res.string.club_stats_stat_wins),
                count = wins,
                percent = winsPercent,
                color = Color(0xFF66BB6A),
            )
            StatsLegendItem(
                label = stringResource(Res.string.club_stats_stat_draws),
                count = draws,
                percent = drawsPercent,
                color = Color.Black,
            )
            StatsLegendItem(
                label = stringResource(Res.string.club_stats_stat_losses),
                count = losses,
                percent = lossesPercent,
                color = Color(0xFFEF5350),
            )
        }
    }
}

@Composable
private fun StatsLegendItem(
    label: String,
    count: Int,
    percent: Int,
    color: Color,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = DimensionsImplementation.spacing.spacingS, vertical = DimensionsImplementation.spacing.spacing3XS),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier =
                    Modifier
                        .size(DimensionsImplementation.spacing.spacingXS)
                        .clip(MaterialTheme.shapes.small)
                        .background(color),
            )
            Spacer(modifier = Modifier.width(DimensionsImplementation.spacing.spacingXXS))
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            text = "$count ($percent%)",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
fun StatsCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
        color = Color.White,
        shadowElevation = DimensionsImplementation.spacing.spacing3XS,
    ) {
        Column(
            modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = title,
                textAlign = TextAlign.Start,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacing3XS))
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = value,
                textAlign = TextAlign.Start,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
