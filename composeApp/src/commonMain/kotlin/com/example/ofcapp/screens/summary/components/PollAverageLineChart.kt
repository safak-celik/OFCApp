package com.example.ofcapp.screens.summary.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.isDesktop
import com.example.ofcapp.screens.summary.details.IndividualRatingUi
import com.example.ofcapp.screens.summary.details.PlayerRatingEntryUi
import com.example.ofcapp.screens.summary.details.SoftGreen
import com.example.ofcapp.screens.summary.details.SoftOrange
import com.example.ofcapp.screens.summary.details.SoftRed
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.formatOneDecimal
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.player_ratings_chart_title
import ofcapp.composeapp.generated.resources.player_ratings_no_poll_values
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private val CHART_POINT_FILTER_OPTIONS = listOf(null, 5, 10, 20, 30, 50, 100)

@Composable
fun PollAverageLineChart(entries: List<PlayerRatingEntryUi>) {
    val isDesktopTarget = remember { isDesktop() }
    val isDark = isSystemInDarkTheme()
    val chartSurfaceColor = MaterialTheme.colorScheme.surface
    val chartPlotBackgroundColor = if (isDark) AppColors.NeutralCharcoal else Color.White
    val chartBorderColor = if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.55f) else Color.LightGray.copy(alpha = 0.35f)
    val chartGridColor = if (isDark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f) else Color.LightGray.copy(alpha = 0.35f)
    val chartLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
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
    val pointColors = remember(points) { points.map { chartColorForAverage(it.average) } }
    val segmentColors =
        remember(points) {
            if (points.size < 2) {
                emptyList()
            } else {
                (0 until points.lastIndex).map { index ->
                    chartColorForAverage((points[index].average + points[index + 1].average) / 2.0)
                }
            }
        }
    var selectedIndex by remember(points) { mutableIntStateOf(points.lastIndex.coerceAtLeast(0)) }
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
            style = AppTextStyles.bodyLargeBold(),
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
            color = chartSurfaceColor,
            shadowElevation = DimensionsImplementation.spacing.spacing3XS,
        ) {
            Column {
                Box(
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(chartContainerHeight)
                        .clip(RoundedCornerShape(DimensionsImplementation.spacing.spacingS))
                        .background(chartPlotBackgroundColor)
                        .border(
                            1.dp,
                            chartBorderColor,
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
                            }
                            .drawWithCache {
                                val leftPadding = chartLeftPadding.toPx()
                                val rightPadding = DimensionsImplementation.spacing.spacingS.toPx()
                                val topPadding = chartTopPadding.toPx()
                                val bottomPadding = chartBottomPadding.toPx()
                                val chartWidth = (size.width - leftPadding - rightPadding).coerceAtLeast(1f)
                                val chartHeight = (size.height - topPadding - bottomPadding).coerceAtLeast(1f)
                                val maxY = 13f
                                val gridStrokeWidth = 1.dp.toPx()
                                val lineStrokeWidth = 3.dp.toPx()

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

                                val gridLines =
                                    List(6) { step ->
                                        val y = topPadding + chartHeight * (step / 5f)
                                        Offset(leftPadding, y) to Offset(size.width - rightPadding, y)
                                    }

                                val segmentCurves =
                                    if (pointOffsets.size < 2) {
                                        emptyList()
                                    } else {
                                        (0 until pointOffsets.lastIndex).map { i ->
                                            val p0 = if (i == 0) pointOffsets[0] else pointOffsets[i - 1]
                                            val p1 = pointOffsets[i]
                                            val p2 = pointOffsets[i + 1]
                                            val p3 = if (i == pointOffsets.lastIndex - 1) pointOffsets.last() else pointOffsets[i + 2]

                                            buildList {
                                                add(p1)
                                                for (t in 1..20) {
                                                    add(catmullRom(p0, p1, p2, p3, t / 20f))
                                                }
                                            }
                                        }
                                    }

                                val fillPath =
                                    if (pointOffsets.size < 2) {
                                        null
                                    } else {
                                        Path().apply {
                                            moveTo(pointOffsets.first().x, pointOffsets.first().y)
                                            segmentCurves.forEach { segment ->
                                                segment.drop(1).forEach { point -> lineTo(point.x, point.y) }
                                            }
                                            lineTo(pointOffsets.last().x, size.height - bottomPadding)
                                            lineTo(pointOffsets.first().x, size.height - bottomPadding)
                                            close()
                                        }
                                    }

                                val fillBrush =
                                    Brush.verticalGradient(
                                        colors = listOf(SoftGreen.copy(alpha = 0.20f), Color.Transparent),
                                        startY = topPadding,
                                        endY = size.height - bottomPadding,
                                    )

                                onDrawBehind {
                                    gridLines.forEach { (start, end) ->
                                        drawLine(
                                            color = chartGridColor,
                                            start = start,
                                            end = end,
                                            strokeWidth = gridStrokeWidth,
                                        )
                                    }

                                    fillPath?.let { path ->
                                        drawPath(path = path, brush = fillBrush)
                                    }

                                    segmentCurves.forEachIndexed { index, segment ->
                                        segment.zipWithNext().forEach { (start, end) ->
                                            drawLine(
                                                color = segmentColors[index],
                                                start = start,
                                                end = end,
                                                strokeWidth = lineStrokeWidth,
                                                cap = StrokeCap.Round,
                                            )
                                        }
                                    }

                                    pointOffsets.getOrNull(selectedIndex)?.let { selectedOffset ->
                                        val selectedColor = pointColors[selectedIndex]
                                        drawLine(
                                            color = selectedColor.copy(alpha = 0.35f),
                                            start = Offset(selectedOffset.x, topPadding),
                                            end = Offset(selectedOffset.x, size.height - bottomPadding),
                                            strokeWidth = gridStrokeWidth,
                                        )
                                    }
                                }
                            },
                    ) {}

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
                                color = chartLabelColor,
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
                            color = chartSurfaceColor,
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
                                    style = AppTextStyles.labelLargeBold(),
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
                                    color = chartLabelColor,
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
                                        color = chartLabelColor,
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

@Composable
private fun SelectableAmountOfPoints(
    isSelected: Boolean,
    value: String,
    onRatingSelected: () -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val selectedColor = if (isDark) AppColors.PrimaryGreenDeep else AppColors.PrimaryGreen
    val unselectedBackgroundColor = if (isDark) AppColors.NeutralCharcoal else Color.White
    val unselectedBorderColor = if (isDark) MaterialTheme.colorScheme.onSurface else Color.LightGray
    val unselectedTextColor = if (isDark) MaterialTheme.colorScheme.onSurface else Color.Black

    Box(
        contentAlignment = Alignment.Center,
        modifier =
        Modifier
            .height(DimensionsImplementation.spacing.spacingL)
            .width(DimensionsImplementation.spacing.spacingXL)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isSelected) {
                    selectedColor
                } else {
                    unselectedBackgroundColor
                },
            )
            .border(
                width = 1.dp,
                color = if (isSelected) selectedColor else unselectedBorderColor,
                shape = RoundedCornerShape(12.dp),
            )
            .clickable { onRatingSelected() },
    ) {
        Text(
            text = value,
            color = if (isSelected) Color.White else unselectedTextColor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
        )
    }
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

// Catmull-Rom Spline Interpolation fuer sanfte Kurven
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

private data class PollAveragePointUi(val label: String, val average: Double, val validCount: Int, val totalCount: Int)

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
        ),
    )
}
