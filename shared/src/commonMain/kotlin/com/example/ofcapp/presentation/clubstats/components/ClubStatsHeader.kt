package com.example.ofcapp.presentation.clubstats.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ofcapp.components.AppCard
import com.example.ofcapp.components.AppGlassSurface
import com.example.ofcapp.components.appGlassCardContainerColor
import com.example.ofcapp.components.appGlassPalette
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.domain.model.clubstats.ClubDivision
import com.example.ofcapp.domain.model.clubstats.ClubStats
import com.example.ofcapp.domain.model.clubstats.winRatePercent
import com.example.ofcapp.presentation.clubstats.ClubStatsPreviewData
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_stats_best_division
import ofcapp.composeapp.generated.resources.club_stats_current_division
import ofcapp.composeapp.generated.resources.club_stats_division_elite
import ofcapp.composeapp.generated.resources.club_stats_division_number
import ofcapp.composeapp.generated.resources.club_stats_division_unavailable
import ofcapp.composeapp.generated.resources.club_stats_stat_goals_conceded
import ofcapp.composeapp.generated.resources.club_stats_stat_goals_per_match
import ofcapp.composeapp.generated.resources.club_stats_stat_goals_scored
import ofcapp.composeapp.generated.resources.club_stats_stat_matches
import ofcapp.composeapp.generated.resources.club_stats_stat_rank
import ofcapp.composeapp.generated.resources.club_stats_stat_unavailable
import ofcapp.composeapp.generated.resources.club_stats_stat_win_rate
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
import kotlin.math.abs
import kotlin.math.roundToLong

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
                horizontalArrangement = if (stats == null) Arrangement.Center else Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ClubDivisionEmblem(
                    current = stats?.currentDivision,
                    best = stats?.bestDivision,
                    currentError = listOfNotNull(stats?.currentDivisionError, stats?.leaderboardRankError)
                        .distinct()
                        .joinToString("\n")
                        .ifBlank { null },
                    bestError = stats?.bestDivisionError,
                )
                if (stats != null) {
                    if (stats.leaderboardRank != null) {
                        HeaderMetric(
                            label = stringResource(Res.string.club_stats_stat_rank),
                            value = stats.leaderboardRank.toString(),
                            topRanking = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    HeaderMetric(
                        label = stringResource(Res.string.club_stats_stat_win_rate),
                        value = stats.winRatePercent()?.let { "$it%" } ?: stringResource(Res.string.club_stats_stat_unavailable),
                        modifier = Modifier.weight(1f),
                    )
                    if (stats.leaderboardRank == null) {
                        HeaderMetric(
                            label = stringResource(Res.string.club_stats_stat_matches),
                            value = stats.totalMatches.toString(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            if (stats != null) {
                HeaderMetricCard(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.padding(12.dp)) {
                        WinDrawLossPieChart(
                            wins = stats.wins,
                            draws = stats.draws,
                            losses = stats.losses,
                            centerLabel = stats.totalMatches.toString().takeIf { stats.leaderboardRank != null },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HeaderMetric(
                        label = stringResource(Res.string.club_stats_stat_goals_scored),
                        value = stats.goalsScored?.toString() ?: stringResource(Res.string.club_stats_stat_unavailable),
                        modifier = Modifier.weight(1f),
                    )
                    HeaderMetric(
                        label = stringResource(Res.string.club_stats_stat_goals_conceded),
                        value = stats.goalsConceded?.toString() ?: stringResource(Res.string.club_stats_stat_unavailable),
                        modifier = Modifier.weight(1f),
                    )
                    HeaderMetric(
                        label = stringResource(Res.string.club_stats_stat_goals_per_match),
                        value = "\u00D8 ${
                            stats.averageGoalsPerMatch?.formatTwoDecimals()
                                ?: stringResource(Res.string.club_stats_stat_unavailable)
                        }",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

fun Double.formatTwoDecimals(useComma: Boolean = true): String {
    if (isNaN() || isInfinite()) return "-"

    val rounded = (this * 100).roundToLong()
    val sign = if (rounded < 0) "-" else ""
    val absValue = abs(rounded)

    val integerPart = absValue / 100
    val fractionPart = (absValue % 100).toString().padStart(2, '0')
    val separator = if (useComma) "," else "."

    return "$sign$integerPart$separator$fractionPart"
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
                DivisionTrophyBadge(modifier = Modifier.align(Alignment.TopEnd).offset(y = if (showBoth) 28.dp else 0.dp))
            }
        }
    }
}

@Composable
internal fun DivisionTrophyBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.size(20.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
internal fun divisionName(division: ClubDivision?): String = when (division) {
    null -> stringResource(Res.string.club_stats_division_unavailable)
    ClubDivision.ELITE -> stringResource(Res.string.club_stats_division_elite)
    else -> stringResource(Res.string.club_stats_division_number, requireNotNull(division.number))
}

internal fun divisionCrest(division: ClubDivision?): DrawableResource = when (division) {
    ClubDivision.ELITE -> Res.drawable.ea_clubs_division_elite
    ClubDivision.DIVISION_1 -> Res.drawable.ea_clubs_division_1
    ClubDivision.DIVISION_2 -> Res.drawable.ea_clubs_division_2
    ClubDivision.DIVISION_3 -> Res.drawable.ea_clubs_division_3
    ClubDivision.DIVISION_4 -> Res.drawable.ea_clubs_division_4
    ClubDivision.DIVISION_5 -> Res.drawable.ea_clubs_division_5
    null -> Res.drawable.ea_clubs_division_unavailable
}

@Composable
internal fun HeaderMetric(
    label: String,
    value: String,
    topRanking: Boolean = false,
    modifier: Modifier,
) {
    HeaderMetricCard(
        topRanking = topRanking,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            BasicText(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.colorScheme.primary),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = MaterialTheme.typography.titleLarge.fontSize),
            )
        }
    }
}

@Composable
private fun HeaderMetricCard(
    modifier: Modifier,
    topRanking: Boolean = false,
    content: @Composable () -> Unit,
) {
    val glass = appGlassPalette()
    AppGlassSurface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.medium,
        legacyBorder = if (topRanking) {
            BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.40f),
            )
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
        },
        legacyContainerColor = if (topRanking) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        glassContainerColor = if (topRanking) {
            lerp(glass.containerColor, MaterialTheme.colorScheme.primary, 0.12f)
        } else {
            appGlassCardContainerColor()
        },
    ) {
        content()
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
            ClubStatsPreviewData.stats.copy(
                totalMatches = 0,
                wins = 0,
                draws = 0,
                losses = 0,
                goalsScored = null,
                goalsConceded = null,
                currentDivision = null,
                bestDivision = null,
            ),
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
