package com.example.ofcapp.screens.summary.details

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// --- FARB-KONSTANTEN ---
val SoftGreen = Color(0xFF66BB6A)
val SoftOrange = Color(0xFFFFA726)
val SoftRed = Color(0xFFEF5350)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerRatingsDetailScreen(
    onBack: () -> Unit,
    viewModel: PlayerRatingsDetailViewModel
) {
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }

    val latestEntry = state.monthGroups
        .firstOrNull()
        ?.entries
        ?.firstOrNull()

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
                title = { Text(state.playerName, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        // Lade- und Leerzustände (vereinfacht dargestellt)
        if (state.isLoading && state.monthGroups.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = SoftGreen)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. STATS DASHBOARD (Zwei Karten nebeneinander)
                item {
                    Column {
                        Text(
                            modifier = Modifier.fillMaxWidth(),
                            text = "Übersicht",
                            textAlign = TextAlign.Start,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(Modifier.height(16.dp))

                        val matchColor = when {
                            state.averageRatingOverall >= 8.0 -> SoftGreen
                            state.averageRatingOverall >= 5.0 -> SoftOrange
                            else -> SoftRed
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatCard(
                                title = "Macthes",
                                value = state.pollCount.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                title = "Trend",
                                value = viewModel.formatAverageLabel(state.averageRatingOverall),
                                trend = state.trend,
                                color = matchColor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 2. HIGHLIGHT CARD (Basierend auf deinem Screenshot IMG_1286.PNG)
                item {
                    Column {
                        Text(
                            modifier = Modifier.fillMaxWidth(),
                            text = "Dein Rating beim letzten Match",
                            textAlign = TextAlign.Start,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(Modifier.height(16.dp))
                        PlayerMatchSummaryCard(
                            matchDate = latestEntry?.createdAtLabel ?: "Keine Daten",
                            matchAverage = latestEntry?.average ?: 0.0,
                            individualRatings = latestEntry?.ratings ?: emptyList()
                        )
                    }
                }


                // 3. MONATS-GRUPPEN
                items(state.monthGroups, key = { it.monthKey }) { group ->
                    MonthGroupCard(
                        group = group,
                        onToggle = {
                            viewModel.onEvent(
                                PlayerRatingsDetailScreenEvent.ToggleMonthGroup(
                                    group.monthKey
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun PlayerMatchSummaryCard(
    matchDate: String,
    matchAverage: Double,
    individualRatings: List<IndividualRatingUi>
) {
    val matchColor = when {
        matchAverage >= 8.0 -> SoftGreen
        matchAverage >= 5.0 -> SoftOrange
        else -> SoftRed
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.SportsSoccer,
                    null,
                    tint = Color.Gray,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        matchDate,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f))
            Spacer(Modifier.height(16.dp))
            Text(
                "DEIN MATCH-SCHNITT",
                style = MaterialTheme.typography.labelSmall,
                color = Color.Gray,
                letterSpacing = 1.1.sp
            )
            Text(
                matchAverage.toString(),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Black,
                color = matchColor
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Einzelstimmen (Anonym)",
                style = MaterialTheme.typography.labelSmall,
                color = Color.Gray,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                individualRatings.forEach { rating ->
                    val baseColor =
                        if (rating.value >= 8) SoftGreen else if (rating.value >= 5) SoftOrange else SoftRed
                    val chipColor = if (rating.isValid) baseColor else Color.Gray
                    val chipAlpha = if (rating.isValid) 1f else 0.45f
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(chipColor.copy(alpha = 0.12f * chipAlpha), CircleShape)
                            .border(1.dp, chipColor.copy(alpha = 0.2f * chipAlpha), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            rating.value.toString(),
                            fontWeight = FontWeight.Bold,
                            color = chipColor.copy(alpha = chipAlpha),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    color: Color = Color.Black,
    subtitle: String? = null,
    trend: PlayerTrendDirection? = null,
    modifier: Modifier = Modifier
) {
    /*
    val matchColor = when {
        value >= 8.0 -> SoftGreen
        value >= 5.0 -> SoftOrange
        else -> SoftRed
    }
     */

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 6.dp
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = Color.Gray,
                fontWeight = FontWeight.Bold
            )
            subtitle?.let {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    value,
                    style = MaterialTheme.typography.headlineSmall,
                    color = color,
                    fontWeight = FontWeight.Black
                )
                trend?.let {
                    val color = when (it) {
                        PlayerTrendDirection.UP -> SoftGreen; PlayerTrendDirection.FLAT -> SoftOrange; PlayerTrendDirection.DOWN -> SoftRed
                    }
                    Icon(
                        imageVector = if (it == PlayerTrendDirection.UP) Icons.AutoMirrored.Filled.TrendingUp else if (it == PlayerTrendDirection.DOWN) Icons.AutoMirrored.Filled.TrendingDown else Icons.AutoMirrored.Filled.TrendingFlat,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(24.dp)
                            .background(color.copy(alpha = 0.1f), CircleShape).padding(4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthGroupCard(group: PlayerRatingsMonthGroupUi, onToggle: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (group.isExpanded) 2.dp else 0.dp,
        border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.2f)),
        onClick = onToggle
    ) {
        Column(Modifier.padding(12.dp).animateContentSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.background(SoftGreen.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        group.monthLabel,
                        fontWeight = FontWeight.Bold,
                        color = SoftGreen,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "ø ${group.averageLabel}",
                    fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.titleMedium
                )
                Icon(
                    if (group.isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    null,
                    tint = Color.Gray
                )
            }
            if (group.isExpanded) {
                Spacer(Modifier.height(12.dp))
                group.entries.forEach { entry -> RatingEntryRow(entry) }
            }
        }
    }
}

@Composable
private fun RatingEntryRow(entry: PlayerRatingEntryUi) {
    val color = if (entry.isValid) SoftGreen else SoftRed
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(6.dp).background(color, CircleShape))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                entry.createdAtLabel,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
            if (!entry.isValid) Text(
                entry.invalidReason ?: "Nicht gewertet",
                style = MaterialTheme.typography.labelSmall,
                color = SoftRed
            )
        }
        Text(
            entry.ratingLabel,
            fontWeight = FontWeight.Black,
            color = if (entry.isValid) Color.Unspecified else SoftRed.copy(alpha = 0.5f)
        )
    }
}

@Preview
@Composable
private fun PreviewPlayerMatchSummaryCard() {
    PlayerMatchSummaryCard(
        matchDate = "12.09.2024",
        matchAverage = 7.5,
        individualRatings = listOf(
            IndividualRatingUi(9, true),
            IndividualRatingUi(7, true),
            IndividualRatingUi(4, false),
            IndividualRatingUi(8, true),
            IndividualRatingUi(8, true),
            IndividualRatingUi(8, true),
            IndividualRatingUi(8, true),
            IndividualRatingUi(8, true),
            IndividualRatingUi(8, true),
        )
    )
}