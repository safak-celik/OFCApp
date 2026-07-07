package com.example.ofcapp.components

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
    color: Color = AppColors.PrimaryColor,
    modifier: Modifier = Modifier,
    icon: @Composable (() -> Unit)? = null,
) {
    val actualMaxValue = maxValue ?: if (currentValue <= 0) {
        100
    } else {
        ((currentValue - 1) / 100 + 1) * 100
    }

    var animationPlayed by remember { mutableStateOf(false) }

    val progress = if (actualMaxValue > 0) {
        (currentValue.toFloat() / actualMaxValue.toFloat()).coerceIn(0f, 1f)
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

    LaunchedEffect(currentValue) {
        // Trigger jetzt nur noch durch currentValue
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
            modifier = Modifier.padding(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 8.dp,
            ),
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
                    Spacer(modifier = Modifier.width(DimensionsImplementation.spacing.spacingM))
                    icon()
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // --- TACHOMETER BEREICH ---
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier.size(130.dp),
                ) {
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    Canvas(
                        modifier = Modifier.matchParentSize(),
                    ) {
                        val strokeWidth = 12.dp.toPx()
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
                                    color,
                                    color.copy(alpha = 0.6f),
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
                        text = if (percentage) "$actualMaxValue %" else "$actualMaxValue", // Nutzt nun den dynamisch berechneten Wert
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = 8.dp),
                        style = AppTextStyles.labelMedium(),
                    )
                }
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
            currentValue = 10,
        )
    }
}
