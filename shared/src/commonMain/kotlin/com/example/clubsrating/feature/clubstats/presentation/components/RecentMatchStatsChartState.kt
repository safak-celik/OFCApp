package com.example.clubsrating.feature.clubstats.presentation.components

import com.example.clubsrating.feature.clubstats.domain.model.RecentPlayerMatchStats
import com.example.clubsrating.feature.clubstats.domain.model.RecentPlayerMatchStatsResult
import kotlin.time.Instant

enum class RecentMatchStatMetric {
    EA_RATING,
    GOALS,
    ASSISTS,
    PASS_SUCCESS_RATE,
    TACKLE_SUCCESS_RATE,
    INTERCEPTIONS,
}

data class RecentMatchStatsChartState(
    val matches: List<RecentPlayerMatchStats> = emptyList(),
    val selectedMetric: RecentMatchStatMetric = RecentMatchStatMetric.EA_RATING,
    val values: List<Double> = emptyList(),
    val axisMinimum: Double = -0.1,
    val axisMaximum: Double = 0.1,
    val axisLabels: List<String> = listOf("0"),
    val errorMessage: String? = null,
    val staleSince: Instant? = null,
) {
    val hasEnoughDataPoints: Boolean
        get() = values.size >= 2

    val axisTickValues: List<Double>
        get() = when (selectedMetric) {
            RecentMatchStatMetric.PASS_SUCCESS_RATE, RecentMatchStatMetric.TACKLE_SUCCESS_RATE -> (100 downTo 0 step 20).map { it.toDouble() }
            RecentMatchStatMetric.EA_RATING -> (10 downTo 0 step 2).map { it.toDouble() }
            RecentMatchStatMetric.GOALS, RecentMatchStatMetric.ASSISTS, RecentMatchStatMetric.INTERCEPTIONS ->
                (axisMaximum.toInt() downTo 0).map { it.toDouble() }
        }

    fun selectMetric(metric: RecentMatchStatMetric): RecentMatchStatsChartState =
        fromResult(RecentPlayerMatchStatsResult(matches, listOfNotNull(errorMessage), staleSince), metric)

    companion object {
        fun fromResult(
            result: RecentPlayerMatchStatsResult,
            metric: RecentMatchStatMetric = RecentMatchStatMetric.GOALS,
        ): RecentMatchStatsChartState {
            val matches = result.matches.asReversed()

            val values = matches.mapNotNull { match ->
                when (metric) {
                    RecentMatchStatMetric.GOALS -> match.goals
                    RecentMatchStatMetric.ASSISTS -> match.assists
                    RecentMatchStatMetric.PASS_SUCCESS_RATE -> match.passSuccessRate
                    RecentMatchStatMetric.TACKLE_SUCCESS_RATE -> match.tackleSuccessRate
                    RecentMatchStatMetric.INTERCEPTIONS -> match.interceptions
                    RecentMatchStatMetric.EA_RATING -> match.eaRating
                }?.toDouble()
            }
            val isPercentage = metric == RecentMatchStatMetric.PASS_SUCCESS_RATE || metric == RecentMatchStatMetric.TACKLE_SUCCESS_RATE
            val isEaRating = metric == RecentMatchStatMetric.EA_RATING
            val maximum = when {
                isPercentage -> 100.0
                isEaRating -> 10.0
                else -> values.maxOrNull() ?: 0.0
            }
            return RecentMatchStatsChartState(
                matches = result.matches,
                selectedMetric = metric,
                values = values,
                axisMinimum = if (isPercentage || isEaRating) 0.0 else -0.1,
                axisMaximum = if (isPercentage || isEaRating) maximum else maximum + 0.1,
                axisLabels = when {
                    isPercentage -> listOf("100%", "80%", "60%", "40%", "20%", "0%")
                    isEaRating -> (10 downTo 0 step 2).map { it.toString() }
                    else -> (maximum.toInt() downTo 0).map { it.toString() }
                },
                errorMessage = result.errors.takeIf { it.isNotEmpty() }?.joinToString("\n"),
                staleSince = result.staleSince,
            )
        }
    }
}
