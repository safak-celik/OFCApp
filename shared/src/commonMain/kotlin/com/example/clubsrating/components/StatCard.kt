package com.example.clubsrating.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.club_stats_stat_unavailable
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.AppColors
import com.example.clubsrating.utils.AppTextStyles
import com.example.clubsrating.utils.LocalLiquidGlassEnabled
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import org.jetbrains.compose.resources.stringResource

private val CardHorizontalPadding = DimensionsImplementation.spacing.spacingM
private val CardIconCircleSize = 32.dp
private val CardIconSize = 18.dp
private val CardIconSpacing = DimensionsImplementation.spacing.spacingXS
private val CardRankBadgeSize = 24.dp
private val CardGaugeSize = 112.dp
private val CardGaugeStrokeWidth = 12.dp
private const val GAUGE_START_ANGLE = 135f
private const val GAUGE_SWEEP_ANGLE = 270f

@Composable
fun statsCardWidth(
    titles: List<String>,
    showRank: Boolean = false,
): Dp {
    val textMeasurer = rememberTextMeasurer()
    val titleStyle = MaterialTheme.typography.labelLarge
    val titleWidthPx = titles.maxOfOrNull { title ->
        textMeasurer.measure(title, style = titleStyle, softWrap = false, maxLines = 1).size.width
    } ?: 0
    val titleWidth = with(LocalDensity.current) { titleWidthPx.toDp() }
    val rankWidth = if (showRank) CardIconSpacing + CardRankBadgeSize else 0.dp
    return maxOf(CardGaugeSize, CardIconCircleSize + CardIconSpacing + titleWidth + rankWidth) + CardHorizontalPadding * 2
}

/**
 * A stat with an icon, a title and one figure.
 *
 * - [percentage] values and values with a reference [maxValue] (for example the leader of a ranking) are drawn as a ring.
 * - Plain counts have no natural maximum, so they are only a large figure on a soft disc and never suggest "full" or "empty".
 * - [rank] shows a small position badge, the first three tinted like medals.
 */
@Composable
fun StatsCard(
    title: String,
    currentValue: Int?,
    maxValue: Int? = null,
    percentage: Boolean = false,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    rank: Int? = null,
) {
    val showsGauge = percentage || maxValue != null
    val gaugeMaximum = if (percentage) 100 else maxValue ?: 0
    val progress = if (showsGauge && currentValue != null && gaugeMaximum > 0) {
        (currentValue.toFloat() / gaugeMaximum).coerceIn(0f, 1f)
    } else {
        0f
    }

    val isPreview = LocalInspectionMode.current
    var animationPlayed by rememberSaveable { mutableStateOf(isPreview) }
    val animatedProgress by animateFloatAsState(
        targetValue = if (animationPlayed) progress else 0f,
        animationSpec = tween(
            durationMillis = 1000,
            easing = FastOutSlowInEasing,
        ),
        label = "StatsRingAnimation",
    )
    LaunchedEffect(Unit) {
        animationPlayed = true
    }

    val unavailable = stringResource(Res.string.club_stats_stat_unavailable)
    val valueText = when {
        currentValue == null -> unavailable
        percentage -> "$currentValue %"
        else -> "$currentValue"
    }
    val description = "${rank?.let { "$it. " }.orEmpty()}$title: $valueText"

    AppCard(
        modifier = modifier.width(IntrinsicSize.Max),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {
                    contentDescription = description
                    if (showsGauge && currentValue != null) {
                        progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
                    }
                }
                .padding(
                    vertical = DimensionsImplementation.spacing.spacingS,
                    horizontal = CardHorizontalPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
        ) {
            StatsCardHeader(title = title, icon = icon, rank = rank)
            Box(
                modifier = Modifier
                    .size(CardGaugeSize)
                    .align(Alignment.CenterHorizontally),
                contentAlignment = Alignment.Center,
            ) {
                if (showsGauge) {
                    StatsRing(progress = animatedProgress)
                } else {
                    Box(
                        modifier = Modifier
                            .size(CardGaugeSize * 0.86f)
                            .background(AppColors.PrimaryColor.copy(alpha = 0.08f), CircleShape),
                    )
                }
                StatsCardValue(
                    currentValue = currentValue,
                    percentage = percentage,
                    unavailable = unavailable,
                )
            }
        }
    }
}

@Composable
private fun StatsCardHeader(
    title: String,
    icon: ImageVector?,
    rank: Int?,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = CardIconCircleSize),
        horizontalArrangement = Arrangement.spacedBy(CardIconSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(CardIconCircleSize)
                    .background(AppColors.PrimaryColor.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AppColors.PrimaryColor,
                    modifier = Modifier.size(CardIconSize),
                )
            }
        }
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Start,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        if (rank != null) {
            RankBadge(rank)
        }
    }
}

/** Position badge; the first three are tinted like medals, the others stay neutral. */
@Composable
private fun RankBadge(rank: Int) {
    val tint = when (rank) {
        1 -> AppColors.AccentAmber.copy(alpha = 0.45f)
        2 -> AppColors.AccentAmber.copy(alpha = 0.30f)
        3 -> AppColors.AccentAmber.copy(alpha = 0.18f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.10f)
    }
    Box(
        modifier = Modifier
            .size(CardRankBadgeSize)
            .background(tint, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = rank.toString(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun StatsRing(progress: Float) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val strokeWidth = CardGaugeStrokeWidth.toPx()
        val ringSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        val primary = AppColors.PrimaryColor

        drawArc(
            color = primary.copy(alpha = 0.12f),
            startAngle = GAUGE_START_ANGLE,
            sweepAngle = GAUGE_SWEEP_ANGLE,
            useCenter = false,
            topLeft = topLeft,
            size = ringSize,
            style = stroke,
        )
        if (progress > 0f) {
            // The canvas is turned so the arc starts at angle 0, which keeps the gradient running along the arc.
            rotate(degrees = GAUGE_START_ANGLE) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colorStops = arrayOf(
                            0f to primary.copy(alpha = 0.5f),
                            GAUGE_SWEEP_ANGLE / 360f to primary,
                            1f to primary,
                        ),
                        center = Offset(size.width / 2f, size.height / 2f),
                    ),
                    startAngle = 0f,
                    sweepAngle = GAUGE_SWEEP_ANGLE * progress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = ringSize,
                    style = stroke,
                )
            }
        }
    }
}

@Composable
private fun StatsCardValue(
    currentValue: Int?,
    percentage: Boolean,
    unavailable: String,
) {
    if (currentValue == null) {
        Text(text = unavailable, style = AppTextStyles.headlineSmallBold())
        return
    }
    if (percentage) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(text = "$currentValue", style = AppTextStyles.headlineMediumBold())
            Text(
                text = "%",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 2.dp, bottom = DimensionsImplementation.spacing.spacing3XS),
            )
        }
    } else {
        val style = AppTextStyles.displaySmallBlack()
        Text(
            text = "$currentValue",
            style = style,
            maxLines = 1,
            textAlign = TextAlign.Center,
            autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = style.fontSize),
            modifier = Modifier.width(CardGaugeSize * 0.7f),
        )
    }
}

@ComponentPreviews
@Composable
private fun StatsCardPreview() {
    AppPreview {
        Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS)) {
            Row(horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS)) {
                StatsCard(title = "Tore", icon = Icons.Default.SportsSoccer, currentValue = 12)
                StatsCard(title = "Spiele", icon = Icons.Default.Handshake, currentValue = 1999)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS)) {
                StatsCard(title = "Passquote", icon = Icons.Rounded.SwapHoriz, percentage = true, currentValue = 78)
                StatsCard(title = "Zweikämpfe", icon = Icons.Rounded.Shield, percentage = true, currentValue = 100)
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun StatsCardRankingPreview() {
    AppPreview {
        Row(horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS)) {
            StatsCard(title = "Alex", icon = Icons.Default.SportsSoccer, currentValue = 24, maxValue = 24, rank = 1)
            StatsCard(title = "Sam", icon = Icons.Default.SportsSoccer, currentValue = 15, maxValue = 24, rank = 2)
            StatsCard(title = "Jordan", icon = Icons.Default.SportsSoccer, currentValue = 3, maxValue = 24, rank = 4)
        }
    }
}

@ComponentPreviews
@Composable
private fun StatsCardEdgeCasesPreview() {
    AppPreview {
        Row(horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS)) {
            StatsCard(title = "Ein sehr langer Spielername", icon = Icons.Default.Handshake, currentValue = 0, rank = 3)
            StatsCard(title = "Nicht verfügbar", icon = Icons.Rounded.SwapHoriz, percentage = true, currentValue = null)
        }
    }
}

@ComponentPreviews
@Composable
private fun StatsCardLiquidGlassPreview() {
    AppPreview {
        CompositionLocalProvider(LocalLiquidGlassEnabled provides true) {
            Row(horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS)) {
                StatsCard(title = "Tore", icon = Icons.Default.SportsSoccer, currentValue = 12)
                StatsCard(title = "Passquote", icon = Icons.Rounded.SwapHoriz, percentage = true, currentValue = 78)
            }
        }
    }
}
