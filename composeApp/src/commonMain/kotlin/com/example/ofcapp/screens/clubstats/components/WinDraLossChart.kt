package com.example.ofcapp.screens.clubstats.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.screens.clubstats.computePieChartData
import com.example.ofcapp.utils.AppColors
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_stats_chart_empty
import ofcapp.composeapp.generated.resources.club_stats_chart_title
import ofcapp.composeapp.generated.resources.club_stats_stat_draws
import ofcapp.composeapp.generated.resources.club_stats_stat_losses
import ofcapp.composeapp.generated.resources.club_stats_stat_wins
import org.jetbrains.compose.resources.stringResource

@Composable
fun WinDrawLossPieChart(
    wins: Int,
    draws: Int,
    losses: Int,
) {
    val chartData = computePieChartData(wins, draws, losses)
    if (chartData == null) {
        Text(
            text = stringResource(Res.string.club_stats_chart_empty),
            style = MaterialTheme.typography.bodyMedium,
        )
        return
    }

    Text(
        modifier = Modifier.fillMaxWidth().padding(start = DimensionsImplementation.spacing.spacingXS),
        textAlign = TextAlign.Start,
        text = stringResource(Res.string.club_stats_chart_title),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = DimensionsImplementation.spacing.spacing3XS,
    ) {
        val neutralDrawColor = MaterialTheme.colorScheme.onSurface
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DimensionsImplementation.spacing.spacingS),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Canvas(modifier = Modifier.size(170.dp)) {
                var startAngle = -90f
                drawArc(color = AppColors.PrimaryGreen, startAngle = startAngle, sweepAngle = chartData.winsSweep, useCenter = true)
                startAngle += chartData.winsSweep
                drawArc(color = neutralDrawColor, startAngle = startAngle, sweepAngle = chartData.drawsSweep, useCenter = true)
                startAngle += chartData.drawsSweep
                drawArc(color = AppColors.ErrorRed, startAngle = startAngle, sweepAngle = chartData.lossesSweep, useCenter = true)
            }
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
            StatsLegendItem(
                label = stringResource(Res.string.club_stats_stat_wins),
                count = wins,
                percent = chartData.winsPercent,
                color = AppColors.PrimaryGreen,
            )
            StatsLegendItem(
                label = stringResource(Res.string.club_stats_stat_draws),
                count = draws,
                percent = chartData.drawsPercent,
                color = neutralDrawColor,
            )
            StatsLegendItem(
                label = stringResource(Res.string.club_stats_stat_losses),
                count = losses,
                percent = chartData.lossesPercent,
                color = AppColors.ErrorRed,
            )
        }
    }
}

@Composable
fun StatsLegendItem(
    label: String,
    count: Int,
    percent: Int,
    color: Color,
) {
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .padding(horizontal = DimensionsImplementation.spacing.spacingS, vertical = DimensionsImplementation.spacing.spacing3XS),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier =
                Modifier
                    .size(DimensionsImplementation.spacing.spacingXS)
                    .clip(MaterialTheme.shapes.small)
                    .background(color),
            )
            Spacer(modifier = Modifier.width(DimensionsImplementation.spacing.spacingXXS))
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            text = "$count ($percent%)",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Preview
@Composable
private fun WinDrawLossPieChartPreview() {
    WinDrawLossPieChart(wins = 5, draws = 3, losses = 2)
}
