package com.example.ofcapp.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles

@Composable
fun StatsCard(
    title: String,
    currentValue: Int,
    maxValue: Int? = null,
    percentage: Boolean = false,
    modifier: Modifier = Modifier,
    icon: @Composable (() -> Unit)? = null,
) {
    val stepSize = 100

    // --- BERECHNUNG VON MIN UND MAX ---
    val actualMinValue = when {
        percentage -> 0
        maxValue != null -> 0 // Festes Max -> Start bei 0
        currentValue <= 0 -> 0
        else -> ((currentValue - 1) / stepSize) * stepSize
    }

    val actualMaxValue = when {
        percentage -> 100
        maxValue != null -> maxValue
        currentValue <= 0 -> stepSize
        else -> ((currentValue - 1) / stepSize + 1) * stepSize
    }

    var animationPlayed by rememberSaveable { mutableStateOf(false) }

    // --- BERECHNUNG DES FORTSCHRITTS IM AKTUELLEN INTERVALL ---
    val range = (actualMaxValue - actualMinValue).toFloat()
    val progress = if (range > 0) {
        ((currentValue - actualMinValue).toFloat() / range).coerceIn(0f, 1f)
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

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                shape = RoundedCornerShape(16.dp),
            ),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    vertical = 16.dp,
                    horizontal = 32.dp
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    textAlign = TextAlign.Start,
                    style = MaterialTheme.typography.titleMedium,
                )

                if (icon != null) {
                    Spacer(modifier = Modifier.width(DimensionsImplementation.spacing.spacing3XL))
                    icon()
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            // --- TACHOMETER BEREICH ---
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .align(Alignment.CenterHorizontally),
                contentAlignment = Alignment.Center
            ) {
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                Canvas(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    val strokeWidth = 10.dp.toPx()
                    val startAngle = 150f
                    val maxSweepAngle = 240f

                    // Hintergrund-Bogen
                    drawArc(
                        color = trackColor,
                        startAngle = startAngle,
                        sweepAngle = maxSweepAngle,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )

                    // Vordergrund-Bogen mit Gradient
                    drawArc(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                AppColors.PrimaryColor,
                                AppColors.PrimaryColor.copy(alpha = 0.6f),
                            ),
                        ),
                        startAngle = startAngle,
                        sweepAngle = maxSweepAngle * animatedProgress,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }

                // --- CURRENT VALUE IN DER MITTE ---
                Text(
                    text = if (percentage) "$currentValue %" else "$currentValue",
                    modifier = Modifier.align(Alignment.Center),
                    style = AppTextStyles.titleLarge(),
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

@Preview
@Composable
private fun StatsCardPreview() {
    Surface {
        StatsCard(
            title = "Total Matches",
            icon = {
                Icon(
                    imageVector = Icons.Rounded.GpsFixed,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            },
            currentValue = 164,
        )
    }
}

@Preview
@Composable
private fun StatsPercentageCardPreview() {
    Surface {
        StatsCard(
            title = "Total Matches",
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
