package com.example.clubsrating.feature.clubstats.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.error_sheet_unknown_title
import clubsrating.composeapp.generated.resources.player_detail_assists
import clubsrating.composeapp.generated.resources.player_detail_ea_rating
import clubsrating.composeapp.generated.resources.player_detail_goals
import clubsrating.composeapp.generated.resources.player_detail_interceptions
import clubsrating.composeapp.generated.resources.player_detail_pass_success_rate
import clubsrating.composeapp.generated.resources.player_detail_tackle_success_rate
import clubsrating.composeapp.generated.resources.recent_match_stats_chart_title
import clubsrating.composeapp.generated.resources.recent_match_stats_insufficient_data_title
import clubsrating.composeapp.generated.resources.recent_match_stats_interceptions_unavailable
import clubsrating.composeapp.generated.resources.recent_match_stats_not_played
import clubsrating.composeapp.generated.resources.recent_match_stats_tackles_unavailable
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.components.LineChart
import com.example.clubsrating.components.buttons.FilterButton
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.feature.clubstats.domain.model.RecentPlayerMatchStats
import com.example.clubsrating.feature.clubstats.domain.model.RecentPlayerMatchStatsResult
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun RecentMatchStatsChart(
    state: RecentMatchStatsChartState,
    onMetricSelected: (RecentMatchStatMetric) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
    ) {
        Text(
            text = stringResource(Res.string.recent_match_stats_chart_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FilterButton(
            options = RecentMatchStatMetric.entries,
            selected = state.selectedMetric,
            label = { stringResource(it.labelRes()) },
            onSelected = onMetricSelected,
        )
        if (state.hasError) {
            Text(
                text = stringResource(Res.string.error_sheet_unknown_title),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        state.staleSince?.let { EaStaleDataNotice(it, onRetry = null) }

        if (state.hasEnoughDataPoints) {
            LineChart(
                titleAndSelectorsAreVisible = false,
                values = state.values,
                axisMinimum = state.axisMinimum,
                axisMaximum = state.axisMaximum,
                yAxisLabels = state.axisLabels,
                yAxisValues = state.axisTickValues,
                showXAxisLabels = false,
                showPointMarkers = true,
                enablePointInteraction = state.selectedMetric == RecentMatchStatMetric.EA_RATING,
                emphasizeZeroLine = true,
                fillToZeroLine = true,
                emptyMessage = null,
                description = "${stringResource(Res.string.recent_match_stats_chart_title)}: ${stringResource(state.selectedMetric.labelRes())}",
            )
        } else {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                AppStateHeader(
                    title = stringResource(Res.string.recent_match_stats_insufficient_data_title),
                    description = stringResource(
                        when (state.selectedMetric) {
                            RecentMatchStatMetric.TACKLE_SUCCESS_RATE -> Res.string.recent_match_stats_tackles_unavailable
                            RecentMatchStatMetric.INTERCEPTIONS -> Res.string.recent_match_stats_interceptions_unavailable
                            else -> Res.string.recent_match_stats_not_played
                        },
                    ),
                    icon = Icons.Outlined.Info,
                    modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS),
                    compact = true,
                )
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun RecentMatchStatsChartSinglePointPreview() = AppPreview {
    RecentMatchStatsChart(
        state = RecentMatchStatsChartState.fromResult(
            RecentPlayerMatchStatsResult(
                listOf(RecentPlayerMatchStats(null, 1, 0, 80)),
                emptyList(),
            ),
        ),
        onMetricSelected = {},
    )
}

@ComponentPreviews
@Composable
private fun RecentMatchStatsChartPreview() = AppPreview {
    RecentMatchStatsChart(
        state = RecentMatchStatsChartState.fromResult(
            RecentPlayerMatchStatsResult(
                listOf(
                    RecentPlayerMatchStats(null, 4, 2, 92, tackleSuccessRate = 75, interceptions = 3),
                    RecentPlayerMatchStats(null, 0, 0, 78, tackleSuccessRate = 0, interceptions = 0),
                    RecentPlayerMatchStats(null, 1, null, 81),
                    RecentPlayerMatchStats(null, 2, 1, 88, tackleSuccessRate = 60, interceptions = 5),
                    RecentPlayerMatchStats(null, 0, 0, 75, tackleSuccessRate = 100, interceptions = 1),
                ),
                emptyList(),
            ),
            metric = RecentMatchStatMetric.INTERCEPTIONS,
        ),
        onMetricSelected = {},
    )
}

private fun RecentMatchStatMetric.labelRes(): StringResource = when (this) {
    RecentMatchStatMetric.EA_RATING -> Res.string.player_detail_ea_rating
    RecentMatchStatMetric.GOALS -> Res.string.player_detail_goals
    RecentMatchStatMetric.ASSISTS -> Res.string.player_detail_assists
    RecentMatchStatMetric.PASS_SUCCESS_RATE -> Res.string.player_detail_pass_success_rate
    RecentMatchStatMetric.TACKLE_SUCCESS_RATE -> Res.string.player_detail_tackle_success_rate
    RecentMatchStatMetric.INTERCEPTIONS -> Res.string.player_detail_interceptions
}
