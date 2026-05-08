package com.example.ofcapp.screens.summary.details

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.outlined.Info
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ofcapp.components.BottomSheet
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.isDesktop
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.player_ratings_chart_title
import ofcapp.composeapp.generated.resources.player_ratings_individual_votes
import ofcapp.composeapp.generated.resources.player_ratings_invalid_info_message
import ofcapp.composeapp.generated.resources.player_ratings_invalid_info_title
import ofcapp.composeapp.generated.resources.player_ratings_last_match
import ofcapp.composeapp.generated.resources.player_ratings_match_average
import ofcapp.composeapp.generated.resources.player_ratings_matches
import ofcapp.composeapp.generated.resources.player_ratings_no_data
import ofcapp.composeapp.generated.resources.player_ratings_no_poll_values
import ofcapp.composeapp.generated.resources.player_ratings_overview
import ofcapp.composeapp.generated.resources.player_ratings_potd
import ofcapp.composeapp.generated.resources.player_ratings_potd_subtitle
import ofcapp.composeapp.generated.resources.player_ratings_trend
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

// --- FARB-KONSTANTEN ---
val SoftGreen = Color(0xFF66BB6A)
val SoftOrange = Color(0xFFFFA726)
val SoftRed = Color(0xFFEF5350)

private val CHART_POINT_FILTER_OPTIONS = listOf(null, 5, 10, 20, 30, 50, 100)
private const val MAX_POINTS_WITH_MARKERS = 30

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerRatingsDetailScreen(
    onBack: () -> Unit,
    viewModel: PlayerRatingsDetailViewModel,
) {
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }

    val latestEntry =
        state.monthGroups
            .firstOrNull()
            ?.entries
            ?.firstOrNull()
    val allEntries = state.monthGroups.flatMap { it.entries }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.onEvent(PlayerRatingsDetailScreenEvent.ConsumeErrorMessage)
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
                title = { Text(state.playerName, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { padding ->
        // Lade- und Leerzustände (vereinfacht dargestellt)
        if (state.isLoading && state.monthGroups.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = SoftGreen)
            }
        } else {
            LazyColumn(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(padding),
                contentPadding = PaddingValues(DimensionsImplementation.spacing.spacingS),
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
            ) {
                // 1. STATS DASHBOARD (Zwei Karten nebeneinander)
                item {
                    Column {
                        Text(
                            modifier = Modifier.fillMaxWidth(),
                            text = stringResource(Res.string.player_ratings_overview),
                            textAlign = TextAlign.Start,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))

                        val matchColor =
                            when {
                                state.averageRatingOverall >= 8.0 -> SoftGreen
                                state.averageRatingOverall >= 5.0 -> SoftOrange
                                else -> SoftRed
                            }

                        Row(
                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
                        ) {
                            StatCard(
                                title = stringResource(Res.string.player_ratings_matches),
                                value = state.pollCount.toString(),
                                modifier = Modifier.weight(1f),
                            )
                            StatCard(
                                title = stringResource(Res.string.player_ratings_trend),
                                value = viewModel.formatAverageLabel(state.averageRatingOverall),
                                trend = state.trend,
                                color = matchColor,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Spacer(Modifier.height(DimensionsImplementation.spacing.spacingXS))

                        StatCard(
                            title = stringResource(Res.string.player_ratings_potd),
                            value = state.potdTitleCount.toString(),
                            subtitle = stringResource(Res.string.player_ratings_potd_subtitle),
                            color = SoftGreen,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // 2. HIGHLIGHT CARD (Basierend auf deinem Screenshot IMG_1286.PNG)
                item {
                    Column {
                        Text(
                            modifier = Modifier.fillMaxWidth(),
                            text = stringResource(Res.string.player_ratings_last_match),
                            textAlign = TextAlign.Start,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))
                        PlayerMatchSummaryCard(
                            matchDate =
                                latestEntry?.createdAtLabel
                                    ?: stringResource(Res.string.player_ratings_no_data),
                            matchAverage = latestEntry?.average ?: 0.0,
                            individualRatings = latestEntry?.ratings ?: emptyList(),
                            onInfoClick = { viewModel.onEvent(PlayerRatingsDetailScreenEvent.OnOpenInvalidRatingBottomSheet) },
                        )
                    }
                }
                // 3. CHART (fest eingebunden)
                item {
                    Column {
                        PollAverageLineChart(entries = allEntries)
                    }
                }
            }
        }
    }
    if (state.showInfoInvalidBottomSheet) {
        BottomSheet(
            onDismissRequest = { viewModel.onEvent(PlayerRatingsDetailScreenEvent.OnCloseInvalidRatingBottomSheet) },
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(Res.string.player_ratings_invalid_info_title),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))
                Text(
                    text = stringResource(Res.string.player_ratings_invalid_info_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.DarkGray,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))
                PlayerMatchSummaryCard(
                    matchDate = "Match Day",
                    matchAverage = 8.5,
                    individualRatings =
                        listOf(
                            IndividualRatingUi(9, true),
                            IndividualRatingUi(8, true),
                            IndividualRatingUi(1, false),
                        ),
                    isClickable = false,
                    onInfoClick = {},
                )
            }
        }
    }
}

@Composable
fun PlayerMatchSummaryCard(
    matchDate: String,
    matchAverage: Double,
    individualRatings: List<IndividualRatingUi>,
    onInfoClick: () -> Unit,
    isClickable: Boolean = true,
) {
    val matchColor =
        when {
            matchAverage >= 8.0 -> SoftGreen
            matchAverage >= 5.0 -> SoftOrange
            else -> SoftRed
        }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
        color = Color.White,
        shadowElevation = DimensionsImplementation.spacing.spacing3XS,
    ) {
        Column(
            modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Default.SportsSoccer,
                    null,
                    tint = Color.Gray,
                    modifier = Modifier.size(DimensionsImplementation.spacing.spacingS),
                )
                Spacer(Modifier.width(DimensionsImplementation.spacing.spacingXXS))
                Column {
                    Text(
                        matchDate,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))
            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f))
            Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))
            Text(
                stringResource(Res.string.player_ratings_match_average),
                style = MaterialTheme.typography.labelSmall,
                color = Color.Gray,
                letterSpacing = 1.1.sp,
            )
            Text(
                formatOneDecimal(matchAverage),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Black,
                color = matchColor,
            )
            Spacer(Modifier.height(DimensionsImplementation.spacing.spacingXXS))
            Text(
                stringResource(Res.string.player_ratings_individual_votes),
                style = MaterialTheme.typography.labelSmall,
                color = Color.Gray,
                modifier = Modifier.align(Alignment.Start),
            )
            Spacer(Modifier.height(DimensionsImplementation.spacing.spacingXXS))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
            ) {
                val sortedRatings = individualRatings.sortedByDescending { it.value }
                val hasInvalidRating = sortedRatings.any { !it.isValid }

                sortedRatings.forEach { rating ->
                    val baseColor =
                        if (rating.value >= 8) {
                            SoftGreen
                        } else if (rating.value >= 5) {
                            SoftOrange
                        } else {
                            SoftRed
                        }
                    val chipColor = if (rating.isValid) baseColor else Color.Gray
                    val chipAlpha = if (rating.isValid) 1f else 0.45f
                    Box(
                        modifier =
                            Modifier
                                .size(DimensionsImplementation.spacing.spacingL)
                                .background(chipColor.copy(alpha = 0.12f * chipAlpha), CircleShape)
                                .border(1.dp, chipColor.copy(alpha = 0.2f * chipAlpha), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            rating.value.toString(),
                            fontWeight = FontWeight.Bold,
                            color = chipColor.copy(alpha = chipAlpha),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                if (hasInvalidRating) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        modifier =
                            Modifier
                                .size(DimensionsImplementation.spacing.spacingL)
                                .clip(CircleShape)
                                .clickable(
                                    enabled = isClickable,
                                    onClick = onInfoClick,
                                ),
                        tint = Color.Gray.copy(alpha = 0.5f),
                    )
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
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
        color = Color.White,
        shadowElevation = DimensionsImplementation.spacing.spacing3XS,
    ) {
        Column(Modifier.padding(DimensionsImplementation.spacing.spacingS)) {
            Text(
                title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = Color.Gray,
                fontWeight = FontWeight.Bold,
            )
            subtitle?.let {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray,
                )
            }
            Spacer(Modifier.height(DimensionsImplementation.spacing.spacingXXS))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    value,
                    style = MaterialTheme.typography.headlineSmall,
                    color = color,
                    fontWeight = FontWeight.Black,
                )
                trend?.let {
                    val color =
                        when (it) {
                            PlayerTrendDirection.UP -> SoftGreen
                            PlayerTrendDirection.FLAT -> SoftOrange
                            PlayerTrendDirection.DOWN -> SoftRed
                        }
                    Icon(
                        imageVector =
                            if (it == PlayerTrendDirection.UP) {
                                Icons.AutoMirrored.Filled.TrendingUp
                            } else if (it == PlayerTrendDirection.DOWN) {
                                Icons.AutoMirrored.Filled.TrendingDown
                            } else {
                                Icons.AutoMirrored.Filled.TrendingFlat
                            },
                        contentDescription = null,
                        tint = color,
                        modifier =
                            Modifier
                                .size(DimensionsImplementation.spacing.spacingM)
                                .background(color.copy(alpha = 0.1f), CircleShape)
                                .padding(DimensionsImplementation.spacing.spacing3XS),
                    )
                }
            }
        }
    }
}

private data class PollAveragePointUi(
    val label: String,
    val average: Double,
    val validCount: Int,
    val totalCount: Int,
)

// Catmull-Rom Spline Interpolation für sanfte Kurven
private fun catmullRom(
    p0: Offset,
    p1: Offset,
    p2: Offset,
    p3: Offset,
    t: Float,
): Offset {
    val t2 = t * t
    val t3 = t2 * t

    val q =
        0.5f * (
                (2.0f * p1.x) +
                        (-p0.x + p2.x) * t +
                        (2.0f * p0.x - 5.0f * p1.x + 4.0f * p2.x - p3.x) * t2 +
                        (-p0.x + 3.0f * p1.x - 3.0f * p2.x + p3.x) * t3
                )

    val r =
        0.5f * (
                (2.0f * p1.y) +
                        (-p0.y + p2.y) * t +
                        (2.0f * p0.y - 5.0f * p1.y + 4.0f * p2.y - p3.y) * t2 +
                        (-p0.y + 3.0f * p1.y - 3.0f * p2.y + p3.y) * t3
                )

    return Offset(q, r)
}

private fun buildPollAveragePoints(entries: List<PlayerRatingEntryUi>): List<PollAveragePointUi> {
    val seenPollKeys = mutableSetOf<String>()

    val latestUniquePolls =
        entries
            .mapIndexedNotNull { index, entry ->
                val pollKey = entry.pollId.ifBlank { "fallback-$index-${entry.createdAtLabel}" }
                if (!seenPollKeys.add(pollKey)) return@mapIndexedNotNull null

                val validCount = entry.ratings.count { it.isValid }
                val totalCount = entry.ratings.size
                val averageValue = if (validCount > 0) entry.average else 0.0

                PollAveragePointUi(
                    label = entry.createdAtLabel,
                    average = averageValue.coerceIn(0.0, 10.0),
                    validCount = validCount,
                    totalCount = totalCount,
                )
            }

    return latestUniquePolls.reversed()
}

private fun applyChartPointLimit(
    points: List<PollAveragePointUi>,
    selectedLimit: Int?,
): List<PollAveragePointUi> {
    val effectiveLimit =
        selectedLimit
            ?.coerceAtLeast(1)
            ?: return points

    return points.takeLast(effectiveLimit)
}

private fun chartColorForAverage(average: Double): Color = when {
    average >= 8.0 -> SoftGreen
    average >= 5.0 -> SoftOrange
    else -> SoftRed
}

private fun formatOneDecimal(value: Double): String {
    val rounded = ((value * 10).toInt()) / 10.0
    return rounded.toString()
}

private fun shortXAxisLabel(rawLabel: String): String {
    val datePart = rawLabel.substringBefore(',').trim()
    val tokens = datePart.split(" ").filter { it.isNotBlank() }
    return if (tokens.size >= 2) "${tokens[0]} ${tokens[1]}" else datePart
}

private fun evenlyDistributedIndices(
    lastIndex: Int,
    desiredCount: Int,
): List<Int> {
    if (lastIndex < 0 || desiredCount <= 0) return emptyList()
    if (lastIndex == 0 || desiredCount == 1) return listOf(0)

    return (0 until desiredCount)
        .map { step ->
            (step.toFloat() * lastIndex / (desiredCount - 1)).roundToInt().coerceIn(0, lastIndex)
        }
        .distinct()
}

private fun buildXAxisLabels(
    points: List<PollAveragePointUi>,
    isDesktopTarget: Boolean,
    availableWidthDp: Float,
): List<String> {
    if (points.isEmpty()) return emptyList()

    val labels = points.map { shortXAxisLabel(it.label) }
    if (points.size == 1) return listOf(labels.first())

    if (!isDesktopTarget) {
        val desiredCount = minOf(4, points.size)
        return evenlyDistributedIndices(points.lastIndex, desiredCount)
            .map { index -> labels[index] }
    }

    val minSpacingDp = 84f
    val countByWidth = (availableWidthDp / minSpacingDp).toInt().coerceAtLeast(2)
    val desiredCount = minOf(points.size, countByWidth)
    val sampledIndices = evenlyDistributedIndices(points.lastIndex, desiredCount)

    val chosen = mutableListOf(0)
    val startLabel = labels.first()
    val endLabel = labels.last()

    sampledIndices.drop(1).dropLast(1).forEach { index ->
        val label = labels[index]
        val isDifferentFromChosen = chosen.none { chosenIndex -> labels[chosenIndex] == label }
        val isEdgeDuplicate = label == startLabel || label == endLabel
        if (isDifferentFromChosen && !isEdgeDuplicate) {
            chosen += index
        }
    }

    chosen += points.lastIndex

    return chosen
        .distinct()
        .sorted()
        .map { index -> labels[index] }
}

@Composable
private fun SelectableAmountOfPoints(
    isSelected: Boolean,
    value: String,
    onRatingSelected: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .height(DimensionsImplementation.spacing.spacingL)
                .width(DimensionsImplementation.spacing.spacingXL)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (isSelected) {
                        Color(0xFF66BB6A)
                    } else {
                        Color.White
                    },
                )
                .border(
                    width = 1.dp,
                    color = if (isSelected) Color(0xFF66BB6A) else Color.LightGray,
                    shape = RoundedCornerShape(12.dp),
                )
                .clickable { onRatingSelected() },
    ) {
        Text(
            text = value,
            color = if (isSelected) Color.White else Color.Black,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Composable
private fun PollAverageLineChart(entries: List<PlayerRatingEntryUi>) {
    val isDesktopTarget = remember { isDesktop() }
    val allAvailablePoints = remember(entries) { buildPollAveragePoints(entries) }
    var selectedPointLimit by remember(allAvailablePoints) { mutableStateOf<Int?>(null) }
    val visibleFilterOptions =
        remember(allAvailablePoints) {
            CHART_POINT_FILTER_OPTIONS.filter { pointLimit ->
                pointLimit == null || allAvailablePoints.size >= pointLimit
            }
        }
    val points =
        remember(allAvailablePoints, selectedPointLimit) {
            applyChartPointLimit(
                points = allAvailablePoints,
                selectedLimit = selectedPointLimit,
            )
        }
    var selectedIndex by remember(points) { mutableIntStateOf(points.lastIndex.coerceAtLeast(0)) }
    val shouldDrawPointMarkers = points.size <= MAX_POINTS_WITH_MARKERS
    val yAxisLabels = listOf("10", "8", "6", "4", "2", "0")
    val chartContainerHeight = if (isDesktopTarget) 320.dp else 220.dp
    val chartLeftPadding = if (isDesktopTarget) 60.dp else 44.dp
    val chartTopPadding = DimensionsImplementation.spacing.spacingS
    val chartBottomPadding = if (isDesktopTarget) 40.dp else DimensionsImplementation.spacing.spacingL

    if (points.isEmpty()) {
        Text(
            text = stringResource(Res.string.player_ratings_no_poll_values),
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray,
        )
        return
    }

    Column {
        Spacer(Modifier.height(DimensionsImplementation.spacing.spacingXXS))
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.player_ratings_chart_title),
            textAlign = TextAlign.Start,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
        ) {
            visibleFilterOptions.forEach { pointLimit ->
                SelectableAmountOfPoints(
                    value = pointLimit?.toString() ?: "Alle",
                    onRatingSelected = {
                        selectedPointLimit = pointLimit
                    },
                    isSelected = selectedPointLimit == pointLimit,
                )
            }
        }

        Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
            color = Color.White,
            shadowElevation = DimensionsImplementation.spacing.spacing3XS,
        ) {
            Column {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(chartContainerHeight)
                            .clip(RoundedCornerShape(DimensionsImplementation.spacing.spacingS))
                            .background(Color.White)
                            .border(
                                1.dp,
                                Color.LightGray.copy(alpha = 0.35f),
                                RoundedCornerShape(DimensionsImplementation.spacing.spacingS),
                            ),
                ) {
                    Canvas(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .pointerInput(points) {
                                    detectTapGestures { tapOffset ->
                                        if (points.size <= 1) {
                                            selectedIndex = 0
                                            return@detectTapGestures
                                        }

                                        val leftPadding = chartLeftPadding.toPx()
                                        val rightPadding = DimensionsImplementation.spacing.spacingS.toPx()
                                        val usableWidth =
                                            (size.width - leftPadding - rightPadding).coerceAtLeast(1f)
                                        val stepX = usableWidth / (points.size - 1)
                                        val nearestIndex =
                                            ((tapOffset.x - leftPadding) / stepX)
                                                .toInt()
                                                .coerceIn(0, points.lastIndex)

                                        selectedIndex = nearestIndex
                                    }
                                },
                    ) {
                        val leftPadding = chartLeftPadding.toPx()
                        val rightPadding = DimensionsImplementation.spacing.spacingS.toPx()
                        val topPadding = chartTopPadding.toPx()
                        val bottomPadding = chartBottomPadding.toPx()
                        val chartWidth = (size.width - leftPadding - rightPadding).coerceAtLeast(1f)
                        val chartHeight = (size.height - topPadding - bottomPadding).coerceAtLeast(1f)
                        val maxY = 13f

                        fun yToPx(value: Double): Float {
                            val clamped = value.toFloat().coerceIn(0f, maxY)
                            val normalized = clamped / maxY
                            return topPadding + (1f - normalized) * chartHeight
                        }

                        val pointOffsets =
                            points.mapIndexed { index, point ->
                                val x =
                                    if (points.size == 1) {
                                        leftPadding + chartWidth / 2f
                                    } else {
                                        leftPadding + chartWidth * index / (points.lastIndex)
                                    }
                                Offset(x = x, y = yToPx(point.average))
                            }

                        val gridColor = Color.LightGray.copy(alpha = 0.35f)
                        repeat(6) { step ->
                            val y = topPadding + chartHeight * (step / 5f)
                            drawLine(
                                color = gridColor,
                                start = Offset(leftPadding, y),
                                end = Offset(size.width - rightPadding, y),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }

                        if (pointOffsets.size >= 2) {
                            val fillPath =
                                Path().apply {
                                    moveTo(pointOffsets.first().x, pointOffsets.first().y)

                                    for (i in 0 until pointOffsets.lastIndex) {
                                        val p0 = if (i == 0) pointOffsets[0] else pointOffsets[i - 1]
                                        val p1 = pointOffsets[i]
                                        val p2 = pointOffsets[i + 1]
                                        val p3 =
                                            if (i == pointOffsets.lastIndex - 1) pointOffsets.last() else pointOffsets[i + 2]

                                        for (t in 1..20) {
                                            val tNorm = t / 20f
                                            val curvePoint = catmullRom(p0, p1, p2, p3, tNorm)
                                            lineTo(curvePoint.x, curvePoint.y)
                                        }
                                    }

                                    lineTo(pointOffsets.last().x, size.height - bottomPadding)
                                    lineTo(pointOffsets.first().x, size.height - bottomPadding)
                                    close()
                                }

                            drawPath(
                                path = fillPath,
                                brush =
                                    Brush.verticalGradient(
                                        colors = listOf(SoftGreen.copy(alpha = 0.20f), Color.Transparent),
                                        startY = topPadding,
                                        endY = size.height - bottomPadding,
                                    ),
                            )
                        }

                        for (i in 0 until pointOffsets.lastIndex) {
                            val p0 = if (i == 0) pointOffsets[0] else pointOffsets[i - 1]
                            val p1 = pointOffsets[i]
                            val p2 = pointOffsets[i + 1]
                            val p3 =
                                if (i == pointOffsets.lastIndex - 1) pointOffsets.last() else pointOffsets[i + 2]

                            var previousPoint = p1
                            for (t in 1..20) {
                                val tNorm = t / 20f
                                val curvePoint = catmullRom(p0, p1, p2, p3, tNorm)

                                val segmentAverage = (points[i].average + points[i + 1].average) / 2.0
                                drawLine(
                                    color = chartColorForAverage(segmentAverage),
                                    start = previousPoint,
                                    end = curvePoint,
                                    strokeWidth = 3.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                                previousPoint = curvePoint
                            }
                        }

                        if (shouldDrawPointMarkers) {
                            pointOffsets.forEachIndexed { index, offset ->
                                val color = chartColorForAverage(points[index].average)
                                drawCircle(
                                    color = Color.White,
                                    radius = 5.dp.toPx(),
                                    center = offset,
                                )
                                drawCircle(
                                    color = color,
                                    radius = 3.5.dp.toPx(),
                                    center = offset,
                                )

                                if (index == selectedIndex) {
                                    drawCircle(
                                        color = color.copy(alpha = 0.24f),
                                        radius = 9.dp.toPx(),
                                        center = offset,
                                        style = Stroke(width = 2.dp.toPx()),
                                    )
                                    drawLine(
                                        color = color.copy(alpha = 0.35f),
                                        start = Offset(offset.x, topPadding),
                                        end = Offset(offset.x, size.height - bottomPadding),
                                        strokeWidth = 1.dp.toPx(),
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier =
                            Modifier
                                .align(Alignment.CenterStart)
                                .fillMaxHeight()
                                .padding(
                                    top = chartTopPadding,
                                    bottom = chartBottomPadding,
                                    start = DimensionsImplementation.spacing.spacingS,
                                ),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        yAxisLabels.forEach { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.Gray,
                            )
                        }
                    }

                    val selectedPoint = points.getOrNull(selectedIndex)
                    if (selectedPoint != null) {
                        val selectedColor = chartColorForAverage(selectedPoint.average)
                        Surface(
                            modifier =
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(DimensionsImplementation.spacing.spacingXXS),
                            shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingXS),
                            color = Color.White,
                            tonalElevation = 2.dp,
                        ) {
                            Column(
                                modifier =
                                    Modifier.padding(
                                        horizontal = DimensionsImplementation.spacing.spacingXXS,
                                        vertical = DimensionsImplementation.spacing.spacing3XS,
                                    ),
                            ) {
                                Text(
                                    text = formatOneDecimal(selectedPoint.average),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = selectedColor,
                                )
                            }
                        }
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val availableWidthDp =
                        (maxWidth - chartLeftPadding - DimensionsImplementation.spacing.spacingS)
                            .value
                            .coerceAtLeast(0f)
                    val xAxisLabels =
                        remember(points, isDesktopTarget, availableWidthDp) {
                            buildXAxisLabels(
                                points = points,
                                isDesktopTarget = isDesktopTarget,
                                availableWidthDp = availableWidthDp,
                            )
                        }

                    if (xAxisLabels.isNotEmpty()) {
                        Spacer(Modifier.height(DimensionsImplementation.spacing.spacing3XS))
                        if (xAxisLabels.size == 1) {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            top = DimensionsImplementation.spacing.spacingXXS,
                                            bottom = DimensionsImplementation.spacing.spacingXXS,
                                            start = chartLeftPadding,
                                            end = DimensionsImplementation.spacing.spacingS,
                                        ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = xAxisLabels.first(),
                                    style = if (isDesktopTarget) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
                                    color = Color.Gray,
                                )
                            }
                        } else {
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            top = DimensionsImplementation.spacing.spacingXXS,
                                            bottom = DimensionsImplementation.spacing.spacingXXS,
                                            start = chartLeftPadding,
                                            end = DimensionsImplementation.spacing.spacingS,
                                        ),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                xAxisLabels.forEach { label ->
                                    Text(
                                        text = label,
                                        style = if (isDesktopTarget) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
                                        color = Color.Gray,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(DimensionsImplementation.spacing.spacing3XS))
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewPlayerMatchSummaryCard() {
    PlayerMatchSummaryCard(
        matchDate = "12.09.2024",
        matchAverage = 7.5555,
        onInfoClick = {},
        individualRatings =
            listOf(
                IndividualRatingUi(9, true),
                IndividualRatingUi(7, true),
                IndividualRatingUi(4, false),
                IndividualRatingUi(8, true),
                IndividualRatingUi(8, true),
                IndividualRatingUi(8, true),
                IndividualRatingUi(8, true),
                IndividualRatingUi(8, true),
                IndividualRatingUi(8, true),
                IndividualRatingUi(4, false),
            ),
    )
}

@Preview
@Composable
private fun PreviewPollAverageLineChart() {
    PollAverageLineChart(
        entries =
            listOf(
                PlayerRatingEntryUi(
                    pollId = "poll-1",
                    createdAtLabel = "01 Apr 2026, 21:00",
                    ratingLabel = "7/10",
                    showDividerBelow = false,
                    ratings =
                        listOf(
                            IndividualRatingUi(7, true),
                            IndividualRatingUi(8, true),
                            IndividualRatingUi(6, true),
                        ),
                    average = 10.0,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-2",
                    createdAtLabel = "04 Apr 2026, 20:30",
                    ratingLabel = "8/10",
                    showDividerBelow = false,
                    ratings =
                        listOf(
                            IndividualRatingUi(8, true),
                            IndividualRatingUi(8, true),
                            IndividualRatingUi(9, true),
                        ),
                    average = 8.3,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-3",
                    createdAtLabel = "09 Apr 2026, 22:10",
                    ratingLabel = "5/10",
                    showDividerBelow = false,
                    ratings =
                        listOf(
                            IndividualRatingUi(5, true),
                            IndividualRatingUi(4, true),
                            IndividualRatingUi(6, false),
                        ),
                    average = 4.5,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-4",
                    createdAtLabel = "14 Apr 2026, 19:45",
                    ratingLabel = "9/10",
                    showDividerBelow = false,
                    ratings =
                        listOf(
                            IndividualRatingUi(9, true),
                            IndividualRatingUi(9, true),
                            IndividualRatingUi(8, true),
                        ),
                    average = 8.7,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-5",
                    createdAtLabel = "18 Apr 2026, 21:15",
                    ratingLabel = "6/10",
                    showDividerBelow = false,
                    ratings =
                        listOf(
                            IndividualRatingUi(6, true),
                            IndividualRatingUi(6, true),
                            IndividualRatingUi(5, true),
                        ),
                    average = 5.7,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-6",
                    createdAtLabel = "23 Apr 2026, 20:00",
                    ratingLabel = "8/10",
                    showDividerBelow = false,
                    ratings =
                        listOf(
                            IndividualRatingUi(8, true),
                            IndividualRatingUi(7, true),
                            IndividualRatingUi(8, true),
                        ),
                    average = 10.0,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-7",
                    createdAtLabel = "25 Apr 2026, 19:35",
                    ratingLabel = "7/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(7, true), IndividualRatingUi(6, true), IndividualRatingUi(8, true)),
                    average = 7.0,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-8",
                    createdAtLabel = "27 Apr 2026, 20:10",
                    ratingLabel = "6/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(6, true), IndividualRatingUi(7, true), IndividualRatingUi(5, true)),
                    average = 6.0,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-9",
                    createdAtLabel = "29 Apr 2026, 21:20",
                    ratingLabel = "8/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(8, true), IndividualRatingUi(9, true), IndividualRatingUi(7, true)),
                    average = 8.0,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-10",
                    createdAtLabel = "01 May 2026, 20:45",
                    ratingLabel = "5/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(5, true), IndividualRatingUi(4, true), IndividualRatingUi(6, true)),
                    average = 5.0,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-11",
                    createdAtLabel = "03 May 2026, 19:55",
                    ratingLabel = "9/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(9, true), IndividualRatingUi(8, true), IndividualRatingUi(9, true)),
                    average = 8.7,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-12",
                    createdAtLabel = "05 May 2026, 21:05",
                    ratingLabel = "4/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(4, true), IndividualRatingUi(5, true), IndividualRatingUi(3, true)),
                    average = 4.0,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-13",
                    createdAtLabel = "07 May 2026, 20:25",
                    ratingLabel = "7/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(7, true), IndividualRatingUi(8, true), IndividualRatingUi(6, true)),
                    average = 7.0,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-14",
                    createdAtLabel = "09 May 2026, 22:00",
                    ratingLabel = "8/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(8, true), IndividualRatingUi(8, true), IndividualRatingUi(7, true)),
                    average = 7.7,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-15",
                    createdAtLabel = "11 May 2026, 19:40",
                    ratingLabel = "6/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(6, true), IndividualRatingUi(6, true), IndividualRatingUi(7, true)),
                    average = 6.3,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-16",
                    createdAtLabel = "13 May 2026, 20:15",
                    ratingLabel = "3/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(3, true), IndividualRatingUi(4, true), IndividualRatingUi(2, true)),
                    average = 3.0,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-17",
                    createdAtLabel = "15 May 2026, 21:30",
                    ratingLabel = "9/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(9, true), IndividualRatingUi(10, true), IndividualRatingUi(8, true)),
                    average = 9.0,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-18",
                    createdAtLabel = "17 May 2026, 20:05",
                    ratingLabel = "7/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(7, true), IndividualRatingUi(7, true), IndividualRatingUi(8, true)),
                    average = 7.3,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-19",
                    createdAtLabel = "19 May 2026, 19:20",
                    ratingLabel = "5/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(5, true), IndividualRatingUi(6, true), IndividualRatingUi(4, true)),
                    average = 5.0,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-20",
                    createdAtLabel = "21 May 2026, 22:20",
                    ratingLabel = "8/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(8, true), IndividualRatingUi(9, true), IndividualRatingUi(8, true)),
                    average = 8.3,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-21",
                    createdAtLabel = "23 May 2026, 20:50",
                    ratingLabel = "6/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(6, true), IndividualRatingUi(5, true), IndividualRatingUi(7, true)),
                    average = 6.0,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-22",
                    createdAtLabel = "25 May 2026, 19:10",
                    ratingLabel = "4/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(4, true), IndividualRatingUi(3, true), IndividualRatingUi(5, true)),
                    average = 4.0,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-23",
                    createdAtLabel = "27 May 2026, 21:40",
                    ratingLabel = "9/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(9, true), IndividualRatingUi(9, true), IndividualRatingUi(8, true)),
                    average = 8.7,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-24",
                    createdAtLabel = "29 May 2026, 20:00",
                    ratingLabel = "7/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(7, true), IndividualRatingUi(6, true), IndividualRatingUi(7, true)),
                    average = 6.7,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-25",
                    createdAtLabel = "31 May 2026, 22:05",
                    ratingLabel = "8/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(8, true), IndividualRatingUi(8, true), IndividualRatingUi(9, true)),
                    average = 8.3,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-26",
                    createdAtLabel = "02 Jun 2026, 19:45",
                    ratingLabel = "5/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(5, true), IndividualRatingUi(5, true), IndividualRatingUi(6, false)),
                    average = 5.0,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-27",
                    createdAtLabel = "04 Jun 2026, 21:15",
                    ratingLabel = "6/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(6, true), IndividualRatingUi(7, true), IndividualRatingUi(6, true)),
                    average = 6.3,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-28",
                    createdAtLabel = "06 Jun 2026, 20:35",
                    ratingLabel = "9/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(9, true), IndividualRatingUi(8, true), IndividualRatingUi(9, true)),
                    average = 8.7,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-29",
                    createdAtLabel = "08 Jun 2026, 19:25",
                    ratingLabel = "4/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(4, true), IndividualRatingUi(4, true), IndividualRatingUi(5, true)),
                    average = 4.3,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-30",
                    createdAtLabel = "10 Jun 2026, 22:10",
                    ratingLabel = "7/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(7, true), IndividualRatingUi(8, true), IndividualRatingUi(7, true)),
                    average = 7.3,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-31",
                    createdAtLabel = "12 Jun 2026, 20:20",
                    ratingLabel = "8/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(8, true), IndividualRatingUi(7, true), IndividualRatingUi(9, true)),
                    average = 8.0,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-32",
                    createdAtLabel = "14 Jun 2026, 19:50",
                    ratingLabel = "5/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(5, true), IndividualRatingUi(6, true), IndividualRatingUi(5, true)),
                    average = 5.3,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-33",
                    createdAtLabel = "16 Jun 2026, 21:55",
                    ratingLabel = "9/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(9, true), IndividualRatingUi(9, true), IndividualRatingUi(10, true)),
                    average = 9.3,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-34",
                    createdAtLabel = "18 Jun 2026, 20:40",
                    ratingLabel = "6/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(6, true), IndividualRatingUi(6, true), IndividualRatingUi(7, true)),
                    average = 6.3,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-35",
                    createdAtLabel = "20 Jun 2026, 19:30",
                    ratingLabel = "7/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(7, true), IndividualRatingUi(8, true), IndividualRatingUi(6, true)),
                    average = 7.0,
                    isValid = true,
                    invalidReason = null,
                ),
                PlayerRatingEntryUi(
                    pollId = "poll-36",
                    createdAtLabel = "22 Jun 2026, 22:25",
                    ratingLabel = "8/10",
                    showDividerBelow = false,
                    ratings = listOf(IndividualRatingUi(8, true), IndividualRatingUi(8, true), IndividualRatingUi(7, true)),
                    average = 7.7,
                    isValid = true,
                    invalidReason = null,
                ),
            ),
    )
}
