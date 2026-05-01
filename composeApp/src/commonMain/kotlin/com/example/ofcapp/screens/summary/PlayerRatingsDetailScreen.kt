package com.example.ofcapp.screens.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.firebase.PlayerRatingEntry
import com.example.ofcapp.firebase.PollAction
import com.example.ofcapp.firebase.PollActionState
import com.example.ofcapp.firebase.PollEvent
import com.example.ofcapp.firebase.PollViewModel
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlin.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerRatingsDetailScreen(
    playerName: String,
    onBack: () -> Unit,
    viewModel: PollViewModel
) {
    val state = viewModel.state
    val playerEntries = state.playerRatingEntries
    val snackbarHostState = remember { SnackbarHostState() }
    val pullToRefreshState = rememberPullToRefreshState()
    val isLoading = state.actionState is PollActionState.Loading &&
            state.actionState.action == PollAction.LOAD_PLAYER_RATINGS
    val averageRating =
        if (playerEntries.isEmpty()) 0.0 else playerEntries.map { it.rating }.average()
    val averageLabel = ((averageRating * 10.0).roundToInt() / 10.0)
    val trend = calculateTrend(playerEntries, averageRating)

    LaunchedEffect(playerName) {
        viewModel.onEvent(PollEvent.LoadPlayerRatings(playerName))
    }

    LaunchedEffect(state.actionState) {
        when (val actionState = state.actionState) {
            is PollActionState.Failure -> {
                if (actionState.action == PollAction.LOAD_PLAYER_RATINGS) {
                    snackbarHostState.showSnackbar(actionState.message)
                    viewModel.onEvent(PollEvent.ConsumeActionState)
                }
            }

            is PollActionState.Success -> {
                if (actionState.action == PollAction.LOAD_PLAYER_RATINGS) {
                    viewModel.onEvent(PollEvent.ConsumeActionState)
                }
            }

            else -> Unit
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(playerName) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        PullToRefreshBox(
            state = pullToRefreshState,
            isRefreshing = isLoading,
            onRefresh = { viewModel.onEvent(PollEvent.LoadPlayerRatings(playerName)) },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                isLoading && playerEntries.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Lade Spielerbewertungen...")
                    }
                }

                playerEntries.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Keine gespeicherten Bewertungen fuer $playerName vorhanden.",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        PrimaryButton(
                            text = "Erneut laden",
                            onClick = { viewModel.onEvent(PollEvent.LoadPlayerRatings(playerName)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp)
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatCard(
                                title = "Anzahl Bewertungen",
                                value = playerEntries.size.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            StatCard(
                                title = "Durchschnitt",
                                value = "$averageLabel/10",
                                modifier = Modifier.weight(1f),
                                trend = trend
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(playerEntries) { entry ->
                                RatingEntryCard(entry = entry)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    trend: TrendDirection? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                if (trend != null) {
                    Icon(
                        imageVector = when (trend) {
                            TrendDirection.UP -> Icons.AutoMirrored.Filled.TrendingUp
                            TrendDirection.FLAT -> Icons.AutoMirrored.Filled.TrendingFlat
                            TrendDirection.DOWN -> Icons.AutoMirrored.Filled.TrendingDown
                        },
                        contentDescription = null,
                        tint = when (trend) {
                            TrendDirection.UP -> Color.Green
                            TrendDirection.FLAT -> Color.Black
                            TrendDirection.DOWN -> Color.Red
                        },
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
            }
        }
    }
}

enum class TrendDirection {
    UP, FLAT, DOWN
}

private fun calculateTrend(playerEntries: List<PlayerRatingEntry>, overallAverage: Double): TrendDirection? {
    if (playerEntries.size < 2) return null

    val last5 = playerEntries.take(5)
    val last5Average = last5.map { it.rating }.average()

    return when {
        last5Average > overallAverage + 0.1 -> TrendDirection.UP
        last5Average < overallAverage - 0.1 -> TrendDirection.DOWN
        else -> TrendDirection.FLAT
    }
}

@Composable
private fun RatingEntryCard(
    entry: PlayerRatingEntry,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "${entry.rating}/10 Punkte",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Zeit: ${formatEuropeanDateTime(entry.createdAtMs)}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "Umfrage: ${entry.pollId.ifBlank { "unbekannt" }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatEuropeanDateTime(epochMillis: Long): String {
    if (epochMillis <= 0L) return "Unbekannt"

    return runCatching {
        val dateTime = Instant.fromEpochMilliseconds(epochMillis)
            .toLocalDateTime(TimeZone.of("Europe/Berlin"))

        val day = dateTime.day.toString().padStart(2, '0')
        val month = dateTime.month.number.toString().padStart(2, '0')
        val year = dateTime.year
        val hour = dateTime.hour.toString().padStart(2, '0')
        val minute = dateTime.minute.toString().padStart(2, '0')

        "$day.$month.$year $hour:$minute"
    }.getOrElse { "Unbekannt" }
}

