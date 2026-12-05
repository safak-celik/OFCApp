package com.example.ofcapp.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.VertexMode
import androidx.compose.ui.graphics.Vertices
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.buttons.FilterButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.presentation.summary.details.IndividualRatingUi
import com.example.ofcapp.presentation.summary.details.PlayerRatingEntryUi
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.LocalLiquidGlassEnabled
import com.example.ofcapp.utils.isAppInDarkTheme
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.player_ratings_chart_title
import ofcapp.composeapp.generated.resources.player_ratings_no_poll_values
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private val CHART_POINT_FILTER_OPTIONS = listOf(null, 5, 10, 20, 30, 50)

@Composable
fun LineChart(
    titleAndSelectorsAreVisible: Boolean = true,
    entries: List<PlayerRatingEntryUi> = emptyList(),
    values: List<Double>? = null,
    axisMinimum: Double = 0.0,
    axisMaximum: Double = 10.0,
    yAxisLabels: List<String> = listOf("10", "8", "6", "4", "2", "0"),
    yAxisValues: List<Double>? = null,
    showXAxisLabels: Boolean = true,
    showPointMarkers: Boolean = false,
    emphasizeZeroLine: Boolean = false,
    fillToZeroLine: Boolean = false,
    emptyMessage: String? = stringResource(Res.string.player_ratings_no_poll_values),
) {
    val style = appDesignStyle()
    val isGlassEnabled = LocalLiquidGlassEnabled.current
    val isDarkTheme = isAppInDarkTheme()
    val chartSurfaceColor = style.containerColor
    val chartPlotBackgroundColor = style.chartPlotBackgroundColor
    val chartGridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val chartLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val yAxisFractions = remember(yAxisLabels, yAxisValues, axisMinimum, axisMaximum) {
        require(yAxisValues == null || yAxisValues.size == yAxisLabels.size)
        yAxisValues?.map { ((axisMaximum - it) / (axisMaximum - axisMinimum)).toFloat() }
            ?: yAxisLabels.indices.map { it.toFloat() / (yAxisLabels.size - 1).coerceAtLeast(1) }
    }
    val allAvailablePoints = remember(entries, values) {
        values?.map { PollAveragePointUi(label = "", average = it, validCount = 0, totalCount = 0) }
            ?: buildPollAveragePoints(entries)
    }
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
    val chartDataKey = remember(allAvailablePoints, axisMinimum, axisMaximum) {
        buildString {
            append(axisMinimum.toBits()).append(':').append(axisMaximum.toBits())
            allAvailablePoints.forEach { point ->
                append('|').append(point.label.length).append(':').append(point.label)
                append(':').append(point.average.toBits())
                append(':').append(point.validCount)
                append(':').append(point.totalCount)
            }
        }
    }
    val displayPointMarkers = shouldShowChartPointMarkers(points.size, showPointMarkers)
    var lastAnimatedDataKey by rememberSaveable { mutableStateOf<String?>(null) }
    val revealProgress = remember { Animatable(if (lastAnimatedDataKey == null) 0f else 1f) }
    LaunchedEffect(chartDataKey, points.isNotEmpty()) {
        if (points.isNotEmpty()) {
            if (lastAnimatedDataKey == chartDataKey) {
                revealProgress.snapTo(1f)
            } else {
                lastAnimatedDataKey = chartDataKey
                revealProgress.snapTo(0f)
                revealProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
                )
            }
        }
    }
    val primaryColor = MaterialTheme.colorScheme.primary
    val segmentColors =
        remember(points, primaryColor) {
            if (points.size < 2) {
                emptyList()
            } else {
                (0 until points.lastIndex).map { _ ->
                    primaryColor
                }
            }
        }
    val chartContainerHeight = 220.dp
    val chartLeftPadding = 44.dp
    val chartTopPadding = DimensionsImplementation.spacing.spacingS
    val chartBottomPadding = DimensionsImplementation.spacing.spacingL

    if (points.isEmpty()) {
        emptyMessage?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    Column {
        if (titleAndSelectorsAreVisible) {
            Spacer(Modifier.height(DimensionsImplementation.spacing.spacingXXS))
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.player_ratings_chart_title),
                textAlign = TextAlign.Start,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))

            FilterButton(
                options = visibleFilterOptions,
                selected = selectedPointLimit,
                label = { it?.toString() ?: "Alle" },
                onSelected = { selectedPointLimit = it },
            )
            Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))
        }

        AppCard(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Box(
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(chartContainerHeight)
                        .background(chartPlotBackgroundColor),
                ) {
                    Canvas(
                        modifier =
                        Modifier
                            .fillMaxSize()
                            .drawWithCache {
                                val leftPadding = chartLeftPadding.toPx()
                                val rightPadding = DimensionsImplementation.spacing.spacingS.toPx()
                                val topPadding = chartTopPadding.toPx()
                                val bottomPadding = chartBottomPadding.toPx()
                                val chartWidth = (size.width - leftPadding - rightPadding).coerceAtLeast(1f)
                                val chartHeight = (size.height - topPadding - bottomPadding).coerceAtLeast(1f)
                                val minY = axisMinimum.toFloat()
                                val maxY = axisMaximum.toFloat()
                                val gridStrokeWidth = 1.dp.toPx()
                                val lineStrokeWidth = 3.dp.toPx()
                                val markerRadius = 4.dp.toPx()
                                val markerOutlineRadius = markerRadius + 1.dp.toPx()

                                fun yToPx(value: Double): Float {
                                    val clamped = value.toFloat().coerceIn(minY, maxY)
                                    val normalized = (clamped - minY) / (maxY - minY)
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
                                    yAxisFractions.map { fraction ->
                                        val y = topPadding + chartHeight * fraction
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
                                                    val point = catmullRom(p0, p1, p2, p3, t / 20f)
                                                    add(
                                                        if (showPointMarkers) {
                                                            Offset(point.x, point.y.coerceIn(topPadding, topPadding + chartHeight))
                                                        } else {
                                                            point
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }

                                val linePath =
                                    if (isGlassEnabled && pointOffsets.size >= 2) {
                                        Path().apply {
                                            moveTo(pointOffsets.first().x, pointOffsets.first().y)
                                            segmentCurves.forEach { segment ->
                                                segment.drop(1).forEach { point -> lineTo(point.x, point.y) }
                                            }
                                        }
                                    } else {
                                        null
                                    }

                                val belowLinePath = linePath?.let { path ->
                                    Path().apply {
                                        addPath(path)
                                        lineTo(pointOffsets.last().x, size.height)
                                        lineTo(pointOffsets.first().x, size.height)
                                        close()
                                    }
                                }

                                // Vertex colors keep the fade vertical relative to the curve, not the canvas.
                                val lineGlow =
                                    if (linePath != null) {
                                        val curvePoints = listOf(pointOffsets.first()) + segmentCurves.flatMap { it.drop(1) }
                                        val zeroY = yToPx(0.0)
                                        val glowStops = listOf(
                                            primaryColor.copy(alpha = 0.35f),
                                            primaryColor.copy(alpha = 0.25f),
                                            primaryColor.copy(alpha = 0.01f),
                                        )
                                        buildList {
                                            var start = 0
                                            while (start < curvePoints.lastIndex) {
                                                // Share an endpoint between chunks while keeping indices within 16 bits.
                                                val end = (start + 4095).coerceAtMost(curvePoints.lastIndex)
                                                val chunk = curvePoints.subList(start, end + 1)
                                                val stopPositions = chunk.map { point ->
                                                    lineGlowStopPositions(point, zeroY, 3.5.dp.toPx())
                                                }
                                                glowStops.zipWithNext().forEachIndexed { index, (upper, lower) ->
                                                    val positions = stopPositions.flatMap { stops ->
                                                        listOf(stops[index], stops[index + 1])
                                                    }
                                                    val colors = chunk.flatMap { listOf(upper, lower) }
                                                    add(
                                                        Vertices(
                                                            vertexMode = VertexMode.TriangleStrip,
                                                            positions = positions,
                                                            textureCoordinates = positions,
                                                            colors = colors,
                                                            indices = positions.indices.toList(),
                                                        ),
                                                    )
                                                }
                                                start = end
                                            }
                                        }
                                    } else {
                                        emptyList()
                                    }
                                val lineGlowPaint = Paint().apply { color = Color.White }

                                val fillBaseline = if (fillToZeroLine) yToPx(0.0) else size.height - bottomPadding
                                val fillPath =
                                    if (pointOffsets.size < 2) {
                                        null
                                    } else {
                                        Path().apply {
                                            moveTo(pointOffsets.first().x, pointOffsets.first().y)
                                            segmentCurves.forEach { segment ->
                                                segment.drop(1).forEach { point -> lineTo(point.x, point.y) }
                                            }
                                            lineTo(pointOffsets.last().x, fillBaseline)
                                            lineTo(pointOffsets.first().x, fillBaseline)
                                            close()
                                        }
                                    }

                                val fillBrush =
                                    if (isGlassEnabled) {
                                        Brush.verticalGradient(
                                            0f to lerp(primaryColor, Color.White, 0.3f).copy(alpha = if (isDarkTheme) 0.32f else 0.22f),
                                            0.45f to primaryColor.copy(alpha = if (isDarkTheme) 0.18f else 0.12f),
                                            1f to Color.Transparent,
                                            startY = topPadding,
                                            endY = fillBaseline,
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            colors = listOf(AppColors.PrimaryColor.copy(alpha = 0.20f), Color.Transparent),
                                            startY = topPadding,
                                            endY = fillBaseline,
                                        )
                                    }

                                onDrawBehind {
                                    gridLines.forEach { (start, end) ->
                                        drawLine(
                                            color = chartGridColor,
                                            start = start,
                                            end = end,
                                            strokeWidth = gridStrokeWidth,
                                        )
                                    }
                                    if (emphasizeZeroLine && minY <= 0f && maxY >= 0f) {
                                        val zeroY = yToPx(0.0)
                                        drawLine(
                                            color = chartGridColor,
                                            start = Offset(leftPadding, zeroY),
                                            end = Offset(size.width - rightPadding, zeroY),
                                            strokeWidth = 3.dp.toPx(),
                                        )
                                    }

                                    clipRect(
                                        right = size.width * revealProgress.value,
                                    ) {
                                        fillPath?.let { path ->
                                            if (fillToZeroLine) {
                                                clipRect(bottom = fillBaseline) {
                                                    drawPath(path = path, brush = fillBrush)
                                                }
                                            } else {
                                                drawPath(path = path, brush = fillBrush)
                                            }
                                        }

                                        if (isGlassEnabled && linePath != null && belowLinePath != null) {
                                            clipPath(belowLinePath) {
                                                clipRect(bottom = yToPx(0.0)) {
                                                    drawIntoCanvas { canvas ->
                                                        lineGlow.forEach { vertices ->
                                                            canvas.drawVertices(vertices, BlendMode.Modulate, lineGlowPaint)
                                                        }
                                                    }
                                                }
                                                translate(top = 1.dp.toPx()) {
                                                    drawPath(
                                                        path = linePath,
                                                        color = Color.White.copy(alpha = if (isDarkTheme) 0.14f else 0.1f),
                                                        style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                                                    )
                                                }
                                            }
                                            drawPath(
                                                path = linePath,
                                                color = primaryColor,
                                                style = Stroke(width = lineStrokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                            )
                                        } else if (!isGlassEnabled) {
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
                                        }
                                        if (displayPointMarkers) {
                                            pointOffsets.forEach { point ->
                                                drawCircle(
                                                    color = chartSurfaceColor,
                                                    radius = markerOutlineRadius,
                                                    center = point,
                                                )
                                                drawCircle(
                                                    color = primaryColor,
                                                    radius = markerRadius,
                                                    center = point,
                                                )
                                                if (isGlassEnabled) {
                                                    drawCircle(
                                                        color = primaryColor.copy(alpha = 0.4f),
                                                        radius = markerOutlineRadius + 0.5.dp.toPx(),
                                                        center = point,
                                                        style = Stroke(width = 1.dp.toPx()),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                    ) {}

                    if (showPointMarkers) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .fillMaxHeight()
                                .padding(
                                    top = chartTopPadding,
                                    bottom = chartBottomPadding,
                                    start = DimensionsImplementation.spacing.spacingS,
                                ),
                        ) {
                            yAxisLabels.forEachIndexed { index, label ->
                                if (label.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .offset(y = maxHeight * yAxisFractions[index] - 10.dp)
                                            .height(20.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = chartLabelColor,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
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
                                    text = label.ifEmpty { " " },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = chartLabelColor,
                                )
                            }
                        }
                    }
                }

                if (showXAxisLabels) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val availableWidthDp =
                            (maxWidth - chartLeftPadding - DimensionsImplementation.spacing.spacingS)
                                .value
                                .coerceAtLeast(0f)
                        val xAxisLabels =
                            remember(points, availableWidthDp) {
                                buildXAxisLabels(
                                    points = points,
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
                                        .background(chartPlotBackgroundColor)
                                        .padding(
                                            bottom = DimensionsImplementation.spacing.spacingXXS,
                                            start = chartLeftPadding,
                                            end = DimensionsImplementation.spacing.spacingS,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = xAxisLabels.first(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = chartLabelColor,
                                    )
                                }
                            } else {
                                Row(
                                    modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .background(chartPlotBackgroundColor)
                                        .padding(
                                            bottom = DimensionsImplementation.spacing.spacingXXS,
                                            start = chartLeftPadding,
                                            end = DimensionsImplementation.spacing.spacingS,
                                        ),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    xAxisLabels.forEach { label ->
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodySmall,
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
}

private fun buildXAxisLabels(
    points: List<PollAveragePointUi>,
    availableWidthDp: Float,
): List<String> {
    if (points.isEmpty()) return emptyList()

    val labels = points.map { shortXAxisLabel(it.label) }
    if (points.size == 1) return listOf(labels.first())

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
        }.distinct()
}

internal fun shouldShowChartPointMarkers(
    pointCount: Int,
    alwaysShow: Boolean,
): Boolean = alwaysShow || pointCount <= 20

internal fun <T> applyChartPointLimit(
    points: List<T>,
    selectedLimit: Int?,
): List<T> {
    val effectiveLimit =
        selectedLimit
            ?.coerceAtLeast(1)
            ?: return points

    return points.takeLast(effectiveLimit)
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

internal fun lineGlowStopPositions(point: Offset, zeroY: Float, highlightHeight: Float): List<Offset> {
    val distance = (zeroY - point.y).coerceAtLeast(0f)
    return listOf(
        point,
        point + Offset(0f, minOf(highlightHeight, distance / 2f)),
        point + Offset(0f, distance),
    )
}

private data class PollAveragePointUi(val label: String, val average: Double, val validCount: Int, val totalCount: Int)

@ComponentPreviews
@Composable
private fun PreviewLiquidGlassLineChart() = AppPreview {
    CompositionLocalProvider(LocalLiquidGlassEnabled provides true) {
        LineChart(
            titleAndSelectorsAreVisible = false,
            values = listOf(3.0, 7.0, 5.0, 8.0, 6.0),
            showXAxisLabels = false,
            showPointMarkers = true,
        )
    }
}

@ComponentPreviews
@Composable
private fun PreviewLineChart() = AppPreview {
    LineChart(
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

@ComponentPreviews
@Composable
private fun PreviewWithOnePointLineChart() = AppPreview {
    LineChart(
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
        ),
    )
}
