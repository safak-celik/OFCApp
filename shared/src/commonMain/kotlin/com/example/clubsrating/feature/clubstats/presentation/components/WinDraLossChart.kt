package com.example.clubsrating.feature.clubstats.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.club_stats_chart_empty
import clubsrating.composeapp.generated.resources.club_stats_stat_draws
import clubsrating.composeapp.generated.resources.club_stats_stat_losses
import clubsrating.composeapp.generated.resources.club_stats_stat_matches
import clubsrating.composeapp.generated.resources.club_stats_stat_wins
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.feature.clubstats.presentation.computePieChartData
import com.example.clubsrating.utils.AppColors
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import org.jetbrains.compose.resources.stringResource

@Composable
fun WinDrawLossPieChart(
    wins: Int,
    draws: Int,
    losses: Int,
    centerLabel: String? = null,
) {
    val chartData = computePieChartData(wins, draws, losses)
    if (chartData == null) {
        Text(
            text = stringResource(Res.string.club_stats_chart_empty),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val winColor = AppColors.PrimaryColor
    val drawColor = AppColors.WarningColor
    val lossColor = AppColors.ErrorColor
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(80.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val strokeWidth = 12.dp.toPx()
                val diameter = size.minDimension - strokeWidth
                val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)
                val arcSize = Size(diameter, diameter)
                val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                drawArc(trackColor, -90f, 360f, false, topLeft, arcSize, style = stroke)
                val segments = listOf(
                    chartData.winsSweep to winColor,
                    chartData.drawsSweep to drawColor,
                    chartData.lossesSweep to lossColor,
                ).filter { it.first > 0f }
                var startAngle = -90f
                segments.forEach { (sweep, color) ->
                    val gap = if (segments.size > 1) minOf(3f, sweep / 2) else 0f
                    drawArc(color, startAngle + gap / 2, sweep - gap, false, topLeft, arcSize, style = stroke)
                    startAngle += sweep
                }
            }
            if (centerLabel != null) {
                val matchesLabel = stringResource(Res.string.club_stats_stat_matches)
                Text(
                    text = centerLabel,
                    modifier = Modifier.semantics {
                        contentDescription = "$matchesLabel: $centerLabel"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StatsLegendItem(stringResource(Res.string.club_stats_stat_wins), wins, winColor)
            StatsLegendItem(stringResource(Res.string.club_stats_stat_draws), draws, drawColor)
            StatsLegendItem(stringResource(Res.string.club_stats_stat_losses), losses, lossColor)
        }
    }
}

@Composable
private fun StatsLegendItem(
    label: String,
    count: Int,
    color: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).background(color, CircleShape))
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = count.toString(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@ComponentPreviews
@Composable
private fun WinDrawLossChartPreview() {
    AppPreview { WinDrawLossPieChart(wins = 15, draws = 4, losses = 5, centerLabel = "24") }
}

@ComponentPreviews
@Composable
private fun WinDrawLossChartEmptyPreview() {
    AppPreview { WinDrawLossPieChart(wins = 0, draws = 0, losses = 0) }
}
