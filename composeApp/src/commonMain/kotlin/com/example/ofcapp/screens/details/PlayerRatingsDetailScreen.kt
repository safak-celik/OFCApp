package com.example.ofcapp.screens.details

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PlayerRatingEntry
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.math.round
import kotlin.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerRatingsDetailScreen(
    onBack: () -> Unit,
    viewModel: PlayerRatingsDetailViewModel
) {
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }
    val monthGroups = remember(state.playerEntries) { buildMonthGroups(state.playerEntries) }
    val expandedMonths = remember { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.onEvent(PlayerRatingsDetailScreenEvent.ConsumeErrorMessage)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(state.playerName) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        when {
            state.isLoading && state.playerEntries.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Lade Spielerbewertungen...")
                }
            }

            state.playerEntries.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Keine gespeicherten Bewertungen für ${state.playerName} vorhanden.",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    PrimaryButton(
                        text = "Erneut laden",
                        onClick = { viewModel.onEvent(PlayerRatingsDetailScreenEvent.RefreshRatingsScreen) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 16.dp)
                ) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        StatCard(
                            title = "Anzahl Bewertungen",
                            value = state.ratingCount.toString(),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        StatCard(
                            title = "Durchschnitt",
                            value = "${state.averageLabel}/10",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            trend = state.trend
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(
                            items = monthGroups,
                            key = { it.monthKey }
                        ) { group ->
                            MonthGroupCard(
                                group = group,
                                expanded = expandedMonths[group.monthKey] ?: false,
                                onToggle = {
                                    val isExpanded = expandedMonths[group.monthKey] ?: false
                                    expandedMonths[group.monthKey] = !isExpanded
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class MonthGroupUi(
    val monthKey: String,
    val monthLabel: String,
    val averageLabel: String,
    val count: Int,
    val entries: List<PlayerRatingEntry>,
    val sortOrder: Int,
)

@Composable
private fun MonthGroupCard(
    group: MonthGroupUi,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {

    Column(Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))

        Card(
            modifier = modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            onClick = onToggle
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .animateContentSize()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = group.monthLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        Text(
                            text = "ø ${group.averageLabel}/10",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (expanded) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        group.entries.forEach { entry ->
                            RatingEntryCard(entry = entry)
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
    trend: PlayerTrendDirection? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(10.dp)
                .fillMaxHeight()
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                if (trend != null) {
                    Icon(
                        imageVector = when (trend) {
                            PlayerTrendDirection.UP -> Icons.AutoMirrored.Filled.TrendingUp
                            PlayerTrendDirection.FLAT -> Icons.AutoMirrored.Filled.TrendingFlat
                            PlayerTrendDirection.DOWN -> Icons.AutoMirrored.Filled.TrendingDown
                        },
                        contentDescription = null,
                        tint = when (trend) {
                            PlayerTrendDirection.UP -> Color(0xFF2E7D32)
                            PlayerTrendDirection.FLAT -> Color.Black
                            PlayerTrendDirection.DOWN -> Color(0xFFC62828)
                        },
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
            }
        }
    }
}


@Composable
private fun RatingEntryCard(
    entry: PlayerRatingEntry,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = formatEuropeanDateTime(entry.createdAtMs),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.weight(1f))

        Text(
            modifier = Modifier.padding(end = 32.dp),
            text = "${entry.rating}/10",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatEuropeanDateTime(epochMillis: Long): String {
    if (epochMillis <= 0L) return "Unbekannt"

    return runCatching {
        val dateTime = Instant.fromEpochMilliseconds(epochMillis)
            .toLocalDateTime(TimeZone.of("Europe/Berlin"))

        val day = dateTime.day.toString()
        val month = when (dateTime.month.number) {
            1 -> "Januar"
            2 -> "Februar"
            3 -> "März"
            4 -> "April"
            5 -> "Mai"
            6 -> "Juni"
            7 -> "Juli"
            8 -> "August"
            9 -> "September"
            10 -> "Oktober"
            11 -> "November"
            12 -> "Dezember"
            else -> return@runCatching "Unbekannt"
        }
        val year = dateTime.year
        val hour = dateTime.hour.toString().padStart(2, '0')
        val minute = dateTime.minute.toString().padStart(2, '0')

        "$day $month $year, $hour:$minute"
    }.getOrElse { "Unbekannt" }
}

private fun buildMonthGroups(entries: List<PlayerRatingEntry>): List<MonthGroupUi> {
    return entries
        .groupBy { resolveMonthKey(it.createdAtMs) }
        .map { (monthKey, monthEntries) ->
            val sortedEntries = monthEntries.sortedByDescending { it.createdAtMs }
            val avg = monthEntries.map { it.rating }.average()
            MonthGroupUi(
                monthKey = monthKey,
                monthLabel = monthLabelFromKey(monthKey),
                averageLabel = formatRatingAverage(avg),
                count = monthEntries.size,
                entries = sortedEntries,
                sortOrder = monthSortOrder(monthKey)
            )
        }
        .sortedByDescending { it.sortOrder }
}

private fun resolveMonthKey(epochMillis: Long): String {
    if (epochMillis <= 0L) return "unknown"

    return runCatching {
        val dateTime = Instant.fromEpochMilliseconds(epochMillis)
            .toLocalDateTime(TimeZone.of("Europe/Berlin"))
        "${dateTime.year}-${dateTime.month.number.toString().padStart(2, '0')}"
    }.getOrElse { "unknown" }
}

private fun monthLabelFromKey(monthKey: String): String {
    if (monthKey == "unknown") return "Unbekannter Monat"

    val parts = monthKey.split("-")
    if (parts.size != 2) return "Unbekannter Monat"

    val year = parts[0].toIntOrNull() ?: return "Unbekannter Monat"
    val month = parts[1].toIntOrNull() ?: return "Unbekannter Monat"

    val monthName = when (month) {
        1 -> "Januar"
        2 -> "Februar"
        3 -> "März"
        4 -> "April"
        5 -> "Mai"
        6 -> "Juni"
        7 -> "Juli"
        8 -> "August"
        9 -> "September"
        10 -> "Oktober"
        11 -> "November"
        12 -> "Dezember"
        else -> return "Unbekannter Monat"
    }

    return "$monthName $year"
}

private fun monthSortOrder(monthKey: String): Int {
    if (monthKey == "unknown") return Int.MIN_VALUE
    val parts = monthKey.split("-")
    if (parts.size != 2) return Int.MIN_VALUE

    val year = parts[0].toIntOrNull() ?: return Int.MIN_VALUE
    val month = parts[1].toIntOrNull() ?: return Int.MIN_VALUE
    return year * 100 + month
}

private fun formatRatingAverage(value: Double): String {
    if (value.isNaN()) return "0"
    val rounded = round(value * 10.0) / 10.0
    return if (rounded % 1.0 == 0.0) {
        rounded.toInt().toString()
    } else {
        rounded.toString()
    }
}

