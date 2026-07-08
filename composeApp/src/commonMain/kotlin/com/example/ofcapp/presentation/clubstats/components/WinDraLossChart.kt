package com.example.ofcapp.presentation.clubstats.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.presentation.clubstats.computePieChartData
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_stats_chart_empty
import ofcapp.composeapp.generated.resources.club_stats_stat_draws
import ofcapp.composeapp.generated.resources.club_stats_stat_losses
import ofcapp.composeapp.generated.resources.club_stats_stat_matches
import ofcapp.composeapp.generated.resources.club_stats_stat_wins
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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
        val textMeasurer = rememberTextMeasurer()
        val segmentLabelStyle = TextStyle(
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            shadow = Shadow(
                color = Color.Black.copy(alpha = 0.55f),
                offset = Offset(0.5f, 0.5f),
                blurRadius = 2f,
            ),
        )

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
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 42.dp.toPx()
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
                        Triple(chartData.winsSweep, chartColors.wins, chartData.winsPercent),
                        Triple(chartData.drawsSweep, chartColors.draws, chartData.drawsPercent),
                        Triple(chartData.lossesSweep, chartColors.losses, chartData.lossesPercent),
                    ).filter { (sweep, _, _) -> sweep > 0f }

                    var currentStartAngle = -90f

                    // 2. Normal vorwärts zeichnen mit berechnetem Gap
                    segments.forEach { (rawSweep, brush, percent) ->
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

                        // Prozentualen Text in die Mitte des Segments zeichnen (nur ab 8 %)
                        if (percent > 8) {
                            val midAngle = currentStartAngle + (rawSweep / 2f)
                            val midAngleRad = (midAngle * PI / 180f).toFloat()
                            val textRadius = arcDiameter / 2f
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val textLabel = "$percent%"
                            val textLayout = textMeasurer.measure(textLabel, style = segmentLabelStyle)
                            val labelX = center.x + cos(midAngleRad) * textRadius - textLayout.size.width / 2f
                            val labelY = center.y + sin(midAngleRad) * textRadius - textLayout.size.height / 2f
                            drawText(
                                textLayoutResult = textLayout,
                                topLeft = Offset(labelX, labelY),
                            )
                        }

                        // Den Startwinkel für das nächste Segment um den *originalen* Wert weiterbewegen
                        currentStartAngle += rawSweep
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(Res.string.club_stats_stat_matches),
                        style = AppTextStyles.titleMediumSemiBold(),
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = totalGames.toString(),
                        style = AppTextStyles.titleSmallSemiBold(),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
            StatsLegendItem(
                label = stringResource(Res.string.club_stats_stat_wins),
                count = wins,
                color = chartColors.wins,
            )
            StatsLegendItem(
                label = stringResource(Res.string.club_stats_stat_draws),
                count = draws,
                color = chartColors.draws,
            )
            StatsLegendItem(
                label = stringResource(Res.string.club_stats_stat_losses),
                count = losses,
                color = chartColors.losses,
            )
        }
    }
}

@Composable
fun StatsLegendItem(
    label: String,
    count: Int,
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
                style = AppTextStyles.bodyMedium(),
            )
        }

        // 2. Die Zahlen (Bündig untereinander)
        Text(
            // FESTE BREITE für das Zahlen-Feld, damit alles bündig ist
            modifier = Modifier.width(48.dp),
            text = "$count",
            style = AppTextStyles.bodyMediumSemiBold(),
            textAlign = TextAlign.Start,
        )

        // Ein Spacer auf der rechten Seite, um das Ganze auszubalancieren
        Spacer(modifier = Modifier.weight(1f))
    }
}

@Preview
@Composable
private fun WinDrawLossPieChartPreview() {
    WinDrawLossPieChart(wins = 20, draws = 7, losses = 2)
}

@Composable
private fun modernWdlChartColors(): WdlChartColors {
    // Feste Default-Farben (nicht vom aktiven Theme abhaengig)
    val winBase = AppColors.PrimaryColor
    val drawBase = AppColors.WarningColor
    val lossBase = AppColors.ErrorColor

    return WdlChartColors(
        wins = Brush.linearGradient(listOf(winBase, winBase.copy(alpha = 0.45f))),
        draws = Brush.linearGradient(listOf(drawBase, drawBase.copy(alpha = 0.45f))),
        losses = Brush.linearGradient(listOf(lossBase, lossBase.copy(alpha = 0.45f))),
    )
}

private data class WdlChartColors(val wins: Brush, val draws: Brush, val losses: Brush)
