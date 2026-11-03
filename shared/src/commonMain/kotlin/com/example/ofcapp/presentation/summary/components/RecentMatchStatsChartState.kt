package com.example.ofcapp.presentation.summary.components

import com.example.ofcapp.domain.model.clubstats.RecentPlayerMatchStats
import com.example.ofcapp.domain.model.clubstats.RecentPlayerMatchStatsResult

enum class RecentMatchStatMetric {
    GOALS,
    ASSISTS,
    PASS_SUCCESS_RATE,
}

data class RecentMatchStatsChartState(
    val matches: List<RecentPlayerMatchStats> = emptyList(),
    val selectedMetric: RecentMatchStatMetric = RecentMatchStatMetric.GOALS,
    val values: List<Double> = emptyList(),
    val axisMinimum: Double = -0.1,
    val axisMaximum: Double = 0.1,
    val axisLabels: List<String> = listOf("0"),
    val errorMessage: String? = null,
) {
    val hasEnoughDataPoints: Boolean
        get() = values.size >= 2

    val axisTickValues: List<Double>
        get() = if (selectedMetric == RecentMatchStatMetric.PASS_SUCCESS_RATE) {
            (100 downTo 0 step 20).map { it.toDouble() }
        } else {
            (axisMaximum.toInt() downTo 0).map { it.toDouble() }
        }

    fun selectMetric(metric: RecentMatchStatMetric): RecentMatchStatsChartState =
        fromResult(RecentPlayerMatchStatsResult(matches, listOfNotNull(errorMessage)), metric)

    companion object {
        fun fromResult(
            result: RecentPlayerMatchStatsResult,
            metric: RecentMatchStatMetric = RecentMatchStatMetric.GOALS,
        ): RecentMatchStatsChartState {
            val values = result.matches.asReversed().mapNotNull { match ->
                when (metric) {
                    RecentMatchStatMetric.GOALS -> match.goals
                    RecentMatchStatMetric.ASSISTS -> match.assists
                    RecentMatchStatMetric.PASS_SUCCESS_RATE -> match.passSuccessRate
                }?.toDouble()
            }
            val isPassRate = metric == RecentMatchStatMetric.PASS_SUCCESS_RATE
            val maximum = if (isPassRate) 100.0 else values.maxOrNull() ?: 0.0
            return RecentMatchStatsChartState(
                matches = result.matches,
                selectedMetric = metric,
                values = values,
                axisMinimum = if (isPassRate) 0.0 else -0.1,
                axisMaximum = if (isPassRate) maximum else maximum + 0.1,
                axisLabels = if (isPassRate) {
                    listOf("100%", "80%", "60%", "40%", "20%", "0%")
                } else {
                    (maximum.toInt() downTo 0).map { it.toString() }
                },
                errorMessage = result.errors.takeIf { it.isNotEmpty() }?.joinToString("\n"),
            )
        }
    }
}
