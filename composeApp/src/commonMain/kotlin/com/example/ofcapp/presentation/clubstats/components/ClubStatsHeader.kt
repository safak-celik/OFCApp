package com.example.ofcapp.presentation.clubstats.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ofcapp.components.AppCard
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.domain.model.clubstats.ClubDivision
import com.example.ofcapp.domain.model.clubstats.ClubStats
import com.example.ofcapp.presentation.clubstats.ClubStatsPreviewData
import com.example.ofcapp.presentation.clubstats.winRatePercent
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_details_read_only
import ofcapp.composeapp.generated.resources.club_platform_gen4
import ofcapp.composeapp.generated.resources.club_platform_gen5
import ofcapp.composeapp.generated.resources.club_platform_switch
import ofcapp.composeapp.generated.resources.club_stats_current_division
import ofcapp.composeapp.generated.resources.club_stats_division_elite
import ofcapp.composeapp.generated.resources.club_stats_division_number
import ofcapp.composeapp.generated.resources.club_stats_division_unavailable
import ofcapp.composeapp.generated.resources.club_stats_stat_matches
import ofcapp.composeapp.generated.resources.club_stats_stat_unavailable
import ofcapp.composeapp.generated.resources.club_stats_stat_win_rate
import ofcapp.composeapp.generated.resources.club_stats_stat_wins
import ofcapp.composeapp.generated.resources.ea_clubs_division_1
import ofcapp.composeapp.generated.resources.ea_clubs_division_2
import ofcapp.composeapp.generated.resources.ea_clubs_division_3
import ofcapp.composeapp.generated.resources.ea_clubs_division_4
import ofcapp.composeapp.generated.resources.ea_clubs_division_5
import ofcapp.composeapp.generated.resources.ea_clubs_division_elite
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun clubPlatformLabel(platform: String): String = when (platform) {
    "common-gen5" -> stringResource(Res.string.club_platform_gen5)
    "common-gen4" -> stringResource(Res.string.club_platform_gen4)
    "nx" -> stringResource(Res.string.club_platform_switch)
    else -> platform
}

@Composable
internal fun ClubStatsHeader(
    club: ClubDefinition,
    stats: ClubStats? = null,
    modifier: Modifier = Modifier,
) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        club.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = stringResource(Res.string.club_details_read_only),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                ClubDivisionBadge(stats?.currentDivision, stats?.currentDivisionError)
            }
            if (stats != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HeaderMetric(
                        label = stringResource(Res.string.club_stats_stat_matches),
                        value = stats.totalMatches.toString(),
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    HeaderMetric(
                        label = stringResource(Res.string.club_stats_stat_wins),
                        value = stats.wins.toString(),
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    HeaderMetric(
                        label = stringResource(Res.string.club_stats_stat_win_rate),
                        value = stats.winRatePercent()?.let { "$it%" } ?: stringResource(Res.string.club_stats_stat_unavailable),
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                WinDrawLossPieChart(wins = stats.wins, draws = stats.draws, losses = stats.losses)
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ClubDivisionBadge(
    division: ClubDivision?,
    errorMessage: String? = null,
) {
    val divisionName = when (division) {
        null -> stringResource(Res.string.club_stats_division_unavailable)
        ClubDivision.ELITE -> stringResource(Res.string.club_stats_division_elite)
        else -> stringResource(Res.string.club_stats_division_number, requireNotNull(division.number))
    }
    val label = "${stringResource(Res.string.club_stats_current_division)}: $divisionName"
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip { Text(listOfNotNull(label, errorMessage).joinToString("\n")) }
        },
        state = rememberTooltipState(),
    ) {
        Image(
            painter = painterResource(
                when (division) {
                    ClubDivision.ELITE -> Res.drawable.ea_clubs_division_elite
                    ClubDivision.DIVISION_1 -> Res.drawable.ea_clubs_division_1
                    ClubDivision.DIVISION_2 -> Res.drawable.ea_clubs_division_2
                    ClubDivision.DIVISION_3 -> Res.drawable.ea_clubs_division_3
                    ClubDivision.DIVISION_4 -> Res.drawable.ea_clubs_division_4
                    ClubDivision.DIVISION_5 -> Res.drawable.ea_clubs_division_5
                    // TODO Fix this later. For now it will show div 5 icon
                    null -> Res.drawable.ea_clubs_division_5
                },
            ),
            contentDescription = label,
            modifier = Modifier.size(64.dp).semantics {
                errorMessage?.let { stateDescription = it }
            },
        )
    }
}

@Composable
private fun HeaderMetric(
    label: String,
    value: String,
    modifier: Modifier,
) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            BasicText(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.colorScheme.primary),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = MaterialTheme.typography.titleLarge.fontSize),
            )
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@ComponentPreviews
@Composable
private fun ClubStatsHeaderPreview() {
    AppPreview { ClubStatsHeader(ClubStatsPreviewData.club, ClubStatsPreviewData.stats) }
}

@ComponentPreviews
@Composable
private fun ClubStatsHeaderEmptyPreview() {
    AppPreview {
        ClubStatsHeader(
            ClubStatsPreviewData.club,
            ClubStatsPreviewData.stats.copy(totalMatches = 0, wins = 0, draws = 0, losses = 0, currentDivision = null),
        )
    }
}

@ComponentPreviews
@Composable
private fun ClubDivisionBadgesPreview() {
    AppPreview {
        FlowRow {
            ClubDivision.entries.forEach { ClubDivisionBadge(it) }
        }
    }
}
