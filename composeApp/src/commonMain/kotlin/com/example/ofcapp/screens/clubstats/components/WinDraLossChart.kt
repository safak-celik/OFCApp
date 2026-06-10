package com.example.ofcapp.screens.clubstats.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.screens.clubstats.computePieChartData
import com.example.ofcapp.utils.AppColors
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_stats_chart_empty
import ofcapp.composeapp.generated.resources.club_stats_stat_draws
import ofcapp.composeapp.generated.resources.club_stats_stat_losses
import ofcapp.composeapp.generated.resources.club_stats_stat_matches
import ofcapp.composeapp.generated.resources.club_stats_stat_wins
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI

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
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape = RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingS),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = DimensionsImplementation.spacing.spacing4XS,
    ) {
        val totalGames = (wins + draws + losses).coerceAtLeast(0)
        val chartColors = modernWdlChartColors()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DimensionsImplementation.spacing.spacingS),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(250.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val strokeWidth = 25.dp.toPx()
                    val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt) // Flache Enden
                    val diameter = size.minDimension
                    val arcDiameter = diameter - strokeWidth
                    val topLeft = Offset((size.width - arcDiameter) / 2f, (size.height - arcDiameter) / 2f)
                    val arcSize = Size(arcDiameter, arcDiameter)

                    // 1. Abstand berechnen
                    val gapPx = 2.dp.toPx() // Gewünschter Abstand in Pixeln
                    val circumference = PI * arcDiameter
                    val gapAngle = ((gapPx / circumference) * 360f).toFloat() // Abstand in Grad

                    // Basis-Ring
                    drawArc(
                        brush = Brush.linearGradient(colors = listOf(Color.Transparent, Color.Transparent)),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = stroke,
                    )

                    // Alle validen Segmente filtern
                    val segments = listOf(
                        chartData.winsSweep to chartColors.wins,
                        chartData.drawsSweep to chartColors.draws,
                        chartData.lossesSweep to chartColors.losses,
                    ).filter { it.first > 0f } // Leere Segmente ignorieren

                    var currentStartAngle = -90f

                    // 2. Normal vorwärts zeichnen mit berechnetem Gap
                    segments.forEach { (rawSweep, brush) ->
                        // Den gezeichneten Bogen um den Abstand verkleinern
                        val sweepAngle = (rawSweep - gapAngle).coerceAtLeast(0.1f)

                        drawArc(
                            brush = brush,
                            // Den Startpunkt um die Hälfte des Gaps verschieben, damit die Lücke zentriert ist
                            startAngle = currentStartAngle + (gapAngle / 2f),
                            sweepAngle = sweepAngle,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = stroke,
                        )

                        // Den Startwinkel für das nächste Segment um den *originalen* Wert weiterbewegen
                        currentStartAngle += rawSweep
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(Res.string.club_stats_stat_matches),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = totalGames.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
            StatsLegendItem(
                label = stringResource(Res.string.club_stats_stat_wins),
                count = wins,
                percent = chartData.winsPercent,
                color = chartColors.wins,
            )
            StatsLegendItem(
                label = stringResource(Res.string.club_stats_stat_draws),
                count = draws,
                percent = chartData.drawsPercent,
                color = chartColors.draws,
            )
            StatsLegendItem(
                label = stringResource(Res.string.club_stats_stat_losses),
                count = losses,
                percent = chartData.lossesPercent,
                color = chartColors.losses,
            )
        }
    }
}

@Composable
fun StatsLegendItem(
    label: String,
    count: Int,
    percent: Int,
    color: Brush,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = DimensionsImplementation.spacing.spacingS,
                vertical = DimensionsImplementation.spacing.spacing3XS,
            ),
        verticalAlignment = Alignment.CenterVertically,
        // ÄNDERUNG: Nutze Center, um die Inhalte in die Mitte zu rücken
        horizontalArrangement = Arrangement.Center,
    ) {
        // Ein Spacer auf der linken Seite, um das Ganze auszubalancieren
        Spacer(modifier = Modifier.weight(1f))

        // 1. Der Farbblock und das Label (Kompakt nebeneinander)
        Row(
            modifier = Modifier.fillMaxWidth(0.6f), // FESTE BREITE für das Label-Feld
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(color),
            )
            Spacer(modifier = Modifier.width(DimensionsImplementation.spacing.spacingXS))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        // 2. Die Zahlen (Bündig untereinander)
        Text(
            // FESTE BREITE für das Zahlen-Feld, damit alles bündig ist
            modifier = Modifier.width(80.dp),
            text = "$count ($percent%)",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Start, // oder TextAlign.End, je nachdem was du bevorzugst
        )

        // Ein Spacer auf der rechten Seite, um das Ganze auszubalancieren
        Spacer(modifier = Modifier.weight(1f))
    }
}

@Preview
@Composable
private fun WinDrawLossPieChartPreview() {
    WinDrawLossPieChart(wins = 5, draws = 3, losses = 2)
}

@Composable
private fun modernWdlChartColors(): WdlChartColors {
    val winBase = AppColors.PrimaryGreen
    val drawBase = AppColors.WarningOrange
    val lossBase = AppColors.ErrorRed

    return WdlChartColors(
        wins = Brush.linearGradient(listOf(winBase, winBase.copy(alpha = 0.45f))),
        draws = Brush.linearGradient(listOf(drawBase, drawBase.copy(alpha = 0.45f))),
        losses = Brush.linearGradient(listOf(lossBase, lossBase.copy(alpha = 0.45f))),
    )
}

private data class WdlChartColors(val wins: Brush, val draws: Brush, val losses: Brush)
