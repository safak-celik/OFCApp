package com.example.ofcapp.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_stats_stat_unavailable
import org.jetbrains.compose.resources.stringResource

private val CardHorizontalPadding = DimensionsImplementation.spacing.spacingM
private val CardIconSize = 24.dp
private val CardIconSpacing = DimensionsImplementation.spacing.spacingXS
private val CardGaugeSize = 120.dp

@Composable
fun statsCardWidth(titles: List<String>): Dp {
    val textMeasurer = rememberTextMeasurer()
    val titleStyle = MaterialTheme.typography.labelLarge
    val titleWidthPx = titles.maxOfOrNull { title ->
        textMeasurer.measure(title, style = titleStyle, softWrap = false, maxLines = 1).size.width
    } ?: 0
    val titleWidth = with(LocalDensity.current) { titleWidthPx.toDp() }
    return maxOf(CardGaugeSize, titleWidth + CardIconSpacing + CardIconSize) + CardHorizontalPadding * 2
}

@Composable
fun StatsCard(
    title: String,
    currentValue: Int?,
    maxValue: Int? = null,
    percentage: Boolean = false,
    modifier: Modifier = Modifier,
    icon: @Composable (() -> Unit)? = null,
) {
    val stepSize = 100
    val numericValue = currentValue ?: 0

    // --- BERECHNUNG VON MIN UND MAX ---
    val actualMinValue = when {
        percentage -> 0
        maxValue != null -> 0 // Festes Max -> Start bei 0
        numericValue <= 0 -> 0
        else -> ((numericValue - 1) / stepSize) * stepSize
    }

    val actualMaxValue = when {
        percentage -> 100
        maxValue != null -> maxValue
        numericValue <= 0 -> stepSize
        else -> ((numericValue - 1) / stepSize + 1) * stepSize
    }

    val isPreview = LocalInspectionMode.current
    var animationPlayed by rememberSaveable { mutableStateOf(isPreview) }

    // --- BERECHNUNG DES FORTSCHRITTS IM AKTUELLEN INTERVALL ---
    val range = (actualMaxValue - actualMinValue).toFloat()
    val progress = if (range > 0) {
        ((numericValue - actualMinValue).toFloat() / range).coerceIn(0f, 1f)
    } else {
        0f
    }

    val animatedProgress by animateFloatAsState(
        targetValue = if (animationPlayed) progress else 0f,
        animationSpec = tween(
            durationMillis = 1000,
            easing = FastOutSlowInEasing,
        ),
        label = "TachometerAnimation",
    )

    LaunchedEffect(Unit) {
        animationPlayed = true
    }

    AppCard(
        modifier = modifier.width(IntrinsicSize.Max),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    vertical = DimensionsImplementation.spacing.spacingS,
                    horizontal = CardHorizontalPadding,
                ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = CardIconSize),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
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

                if (icon != null) {
                    Spacer(modifier = Modifier.width(CardIconSpacing))
                    Box(modifier = Modifier.size(CardIconSize), contentAlignment = Alignment.Center) {
                        icon()
                    }
                }
            }
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))

            // --- TACHOMETER BEREICH ---
            Box(
                modifier = Modifier
                    .size(CardGaugeSize)
                    .align(Alignment.CenterHorizontally),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    val strokeWidth = 10.dp.toPx()
                    val startAngle = 150f
                    val maxSweepAngle = 240f

                    // Hintergrund-Bogen
                    drawArc(
                        color = AppColors.PrimaryColor.copy(alpha = 0.1f),
                        startAngle = startAngle,
                        sweepAngle = maxSweepAngle,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )

                    // Vordergrund-Bogen mit Gradient
                    drawArc(
                        color = AppColors.PrimaryColor.copy(alpha = 0.85f),
                        startAngle = startAngle,
                        sweepAngle = maxSweepAngle * animatedProgress,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }

                // --- CURRENT VALUE IN DER MITTE ---
                Text(
                    text = when {
                        currentValue == null -> stringResource(Res.string.club_stats_stat_unavailable)
                        percentage -> "$currentValue %"
                        else -> "$currentValue"
                    },
                    modifier = Modifier.align(Alignment.Center),
                    style = AppTextStyles.headlineSmallBold(),
                )

                // --- MAX VALUE RECHTS UNTER DEM BALKEN ---
                Text(
                    text = if (percentage) "$actualMaxValue %" else "$actualMaxValue",
                    modifier = Modifier
                        .align(Alignment.BottomEnd),
                    style = AppTextStyles.labelMedium(),
                )
                Text(
                    text = if (percentage) "0 %" else "$actualMinValue",
                    modifier = Modifier
                        .align(Alignment.BottomStart),
                    style = AppTextStyles.labelMedium(),
                )
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun StatsCardPreview() {
    AppPreview {
        StatsCard(
            title = "Total Matches",
            icon = {
                Icon(
                    imageVector = Icons.Rounded.GpsFixed,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            },
            currentValue = 1999,
        )
    }
}

@ComponentPreviews
@Composable
private fun StatsPercentageCardPreview() {
    AppPreview {
        StatsCard(
            title = "Passquote",
            icon = {
                Icon(
                    imageVector = Icons.Rounded.GpsFixed,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            },
            percentage = true,
            currentValue = 15,
        )
    }
}
