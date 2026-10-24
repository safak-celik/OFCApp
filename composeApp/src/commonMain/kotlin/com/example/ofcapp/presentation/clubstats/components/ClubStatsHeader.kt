package com.example.ofcapp.presentation.clubstats.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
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
import ofcapp.composeapp.generated.resources.club_stats_best_division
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
import ofcapp.composeapp.generated.resources.ea_clubs_division_unavailable
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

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
                }
                ClubDivisionEmblem(
                    current = stats?.currentDivision,
                    best = stats?.bestDivision,
                    currentError = stats?.currentDivisionError,
                    bestError = stats?.bestDivisionError,
                )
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
private fun ClubDivisionEmblem(
    current: ClubDivision?,
    best: ClubDivision?,
    currentError: String? = null,
    bestError: String? = null,
) {
    val currentLabel = "${stringResource(Res.string.club_stats_current_division)}: ${divisionName(current)}"
    val bestLabel = "${stringResource(Res.string.club_stats_best_division)}: ${divisionName(best)}"
    val errors = listOfNotNull(currentError, bestError).distinct()
    val showBoth = current != null && best != null && current != best
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip { Text((listOf(currentLabel, bestLabel) + errors).joinToString("\n")) }
        },
        state = rememberTooltipState(),
    ) {
        Box(
            modifier = Modifier.size(width = if (showBoth) 96.dp else 64.dp, height = if (showBoth) 78.dp else 64.dp)
                .clearAndSetSemantics {
                    contentDescription = "$currentLabel, $bestLabel"
                    if (errors.isNotEmpty()) stateDescription = errors.joinToString("\n")
                },
        ) {
            if (showBoth) {
                Image(
                    painter = painterResource(divisionCrest(best)),
                    contentDescription = null,
                    modifier = Modifier.size(48.dp).align(Alignment.TopEnd),
                )
            }
            Image(
                painter = painterResource(divisionCrest(current ?: best)),
                contentDescription = null,
                modifier = Modifier.size(64.dp).align(if (showBoth) Alignment.BottomStart else Alignment.TopEnd),
            )
            if (best != null) {
                Surface(
                    modifier = Modifier.size(20.dp).align(Alignment.TopEnd)
                        .offset(y = if (showBoth) 28.dp else 0.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.EmojiEvents,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun divisionName(division: ClubDivision?): String = when (division) {
    null -> stringResource(Res.string.club_stats_division_unavailable)
    ClubDivision.ELITE -> stringResource(Res.string.club_stats_division_elite)
    else -> stringResource(Res.string.club_stats_division_number, requireNotNull(division.number))
}

private fun divisionCrest(division: ClubDivision?): DrawableResource = when (division) {
    ClubDivision.ELITE -> Res.drawable.ea_clubs_division_elite
    ClubDivision.DIVISION_1 -> Res.drawable.ea_clubs_division_1
    ClubDivision.DIVISION_2 -> Res.drawable.ea_clubs_division_2
    ClubDivision.DIVISION_3 -> Res.drawable.ea_clubs_division_3
    ClubDivision.DIVISION_4 -> Res.drawable.ea_clubs_division_4
    ClubDivision.DIVISION_5 -> Res.drawable.ea_clubs_division_5
    null -> Res.drawable.ea_clubs_division_unavailable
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
            ClubStatsPreviewData.stats.copy(totalMatches = 0, wins = 0, draws = 0, losses = 0, currentDivision = null, bestDivision = null),
        )
    }
}

@ComponentPreviews
@Composable
private fun ClubDivisionBadgesPreview() {
    AppPreview {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ClubDivision.entries.forEach { ClubDivisionEmblem(it, ClubDivision.ELITE) }
            ClubDivisionEmblem(ClubDivision.DIVISION_2, ClubDivision.DIVISION_2)
            ClubDivisionEmblem(ClubDivision.DIVISION_3, null)
            ClubDivisionEmblem(null, ClubDivision.ELITE)
        }
    }
}
