package com.example.ofcapp.screens.clubstats

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

typealias ClubStats = com.example.ofcapp.domain.model.clubstats.ClubStats
typealias ProClubMatchType = com.example.ofcapp.domain.model.clubstats.ProClubMatchType
typealias ClubPlayerCategory = com.example.ofcapp.domain.model.clubstats.ClubPlayerCategory
typealias ClubPlayerStats = com.example.ofcapp.domain.model.clubstats.ClubPlayerStats

enum class ClubTopPerformerFilter(val label: String) {
    SCORER("Scores"),
    ASSIST("Assists"),
}

data class TopPerformerCardUiModel(val playerName: String, val value: Int)

data class ClubPlayerCategorySectionUi(val category: ClubPlayerCategory, val players: List<String>)

enum class MatchResult { WIN, DRAW, LOSS, UNKNOWN }

fun String.toMatchResult(): MatchResult {
    val parts = split(":")
    if (parts.size != 2) return MatchResult.UNKNOWN
    val own = parts[0].trim().toIntOrNull() ?: return MatchResult.UNKNOWN
    val opp = parts[1].trim().toIntOrNull() ?: return MatchResult.UNKNOWN
    return when {
        own > opp -> MatchResult.WIN
        own < opp -> MatchResult.LOSS
        else -> MatchResult.DRAW
    }
}

@Composable
fun MatchResult.resultIcon(): ImageVector = when (this) {
    MatchResult.WIN -> Icons.Default.Check
    MatchResult.LOSS -> Icons.Default.Close
    MatchResult.DRAW, MatchResult.UNKNOWN -> Icons.Default.Remove
}

/**
 * Calculates win/draw/loss sweep angles and percentages for a pie chart.
 * Returns a [PieChartData] or null if there are no matches.
 */
data class PieChartData(
    val winsSweep: Float,
    val drawsSweep: Float,
    val lossesSweep: Float,
    val winsPercent: Int,
    val drawsPercent: Int,
    val lossesPercent: Int,
)

fun computePieChartData(
    wins: Int,
    draws: Int,
    losses: Int,
): PieChartData? {
    val total = (wins + draws + losses).coerceAtLeast(0)
    if (total == 0) return null
    val winsSweep = 360f * wins / total.toFloat()
    val drawsSweep = 360f * draws / total.toFloat()
    val lossesSweep = 360f - winsSweep - drawsSweep
    val winsPercent = ((wins.toDouble() / total) * 100.0).toInt()
    val drawsPercent = ((draws.toDouble() / total) * 100.0).toInt()
    val lossesPercent = 100 - winsPercent - drawsPercent
    return PieChartData(winsSweep, drawsSweep, lossesSweep, winsPercent, drawsPercent, lossesPercent)
}
