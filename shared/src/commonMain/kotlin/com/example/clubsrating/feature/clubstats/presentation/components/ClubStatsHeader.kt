package com.example.clubsrating.feature.clubstats.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.club_stats_current_season
import clubsrating.composeapp.generated.resources.club_stats_division_elite
import clubsrating.composeapp.generated.resources.club_stats_division_number
import clubsrating.composeapp.generated.resources.club_stats_division_unavailable
import clubsrating.composeapp.generated.resources.club_stats_playoff_season
import clubsrating.composeapp.generated.resources.club_stats_playoff_title
import clubsrating.composeapp.generated.resources.club_stats_stat_goals_conceded
import clubsrating.composeapp.generated.resources.club_stats_stat_goals_per_match
import clubsrating.composeapp.generated.resources.club_stats_stat_goals_scored
import clubsrating.composeapp.generated.resources.club_stats_stat_matches
import clubsrating.composeapp.generated.resources.club_stats_stat_rank
import clubsrating.composeapp.generated.resources.club_stats_stat_unavailable
import clubsrating.composeapp.generated.resources.club_stats_stat_win_rate
import clubsrating.composeapp.generated.resources.ea_clubs_division_1
import clubsrating.composeapp.generated.resources.ea_clubs_division_2
import clubsrating.composeapp.generated.resources.ea_clubs_division_3
import clubsrating.composeapp.generated.resources.ea_clubs_division_4
import clubsrating.composeapp.generated.resources.ea_clubs_division_5
import clubsrating.composeapp.generated.resources.ea_clubs_division_elite
import clubsrating.composeapp.generated.resources.ea_clubs_division_unavailable
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.AppGlassSurface
import com.example.clubsrating.components.appCardContainerColor
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.feature.clubstats.domain.model.ClubDivision
import com.example.clubsrating.feature.clubstats.domain.model.ClubStats
import com.example.clubsrating.feature.clubstats.domain.model.winRatePercent
import com.example.clubsrating.feature.clubstats.presentation.ClubStatsPreviewData
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToLong

@Composable
internal fun ClubStatsHeader(
    club: ClubDefinition,
    stats: ClubStats?,
    modifier: Modifier = Modifier,
) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            if (stats != null) {
                ClubDivisionInfoComponent(
                    current = stats.currentDivision,
                    clubStats = stats,
                )
                ClubStatsOverAllStatsComponent(
                    clubStats = stats,
                )
                HeaderMetricCard(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.padding(DimensionsImplementation.spacing.spacingXS)) {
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
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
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
private fun ClubDivisionEmblem(
    current: ClubDivision?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS, Alignment.Top),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(Res.string.club_stats_current_season),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                alignment = Alignment.Center,
                painter = painterResource(divisionCrest(current ?: ClubDivision.DIVISION_5)),
                contentDescription = null,
                modifier = Modifier.size(64.dp),
            )
        }
    }
}

@Composable
private fun ClubDivisionPlayOffEmblem(
    stats: ClubStats?,
    modifier: Modifier = Modifier,
) {
    if (stats?.playoffSeasons.isNullOrEmpty()) return

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS, Alignment.Top),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(Res.string.club_stats_playoff_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(
                DimensionsImplementation.spacing.spacing3XS,
                if (stats.playoffSeasons.size == 1) Alignment.CenterVertically else Alignment.Top,
            ),
        ) {
            stats.playoffSeasons.forEach { season ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(divisionCrest(season.division)),
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                    )
                    Text(
                        text = stringResource(Res.string.club_stats_playoff_season, season.season),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun ClubDivisionInfoComponent(
    current: ClubDivision?,
    clubStats: ClubStats?,
) {
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
    ) {
        ClubDivisionEmblem(
            current = current,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        if (clubStats?.playoffSeasons != null || clubStats?.playoffSeasonsError != null) {
            ClubDivisionPlayOffEmblem(
                stats = clubStats,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ClubStatsOverAllStatsComponent(clubStats: ClubStats?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingM),
    ) {
        if (clubStats?.leaderboardRank != null) {
            HeaderMetric(
                label = stringResource(Res.string.club_stats_stat_rank),
                value = clubStats.leaderboardRank.toString(),
                topRanking = true,
                modifier = Modifier.weight(1f),
            )
        }
        HeaderMetric(
            label = stringResource(Res.string.club_stats_stat_win_rate),
            value = clubStats?.winRatePercent()?.let { "$it%" } ?: stringResource(Res.string.club_stats_stat_unavailable),
            modifier = Modifier.weight(1f),
        )
        if (clubStats?.leaderboardRank == null) {
            HeaderMetric(
                label = stringResource(Res.string.club_stats_stat_matches),
                value = clubStats?.totalMatches.toString(),
                modifier = Modifier.weight(1f),
            )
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
            modifier = Modifier.padding(DimensionsImplementation.spacing.spacingXS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing4XS),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = label,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = value,
                textAlign = TextAlign.Center,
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
    val style = appDesignStyle()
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
            lerp(style.containerColor, MaterialTheme.colorScheme.primary, 0.12f)
        } else {
            appCardContainerColor()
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
private fun ClubStatsHeaderSinglePlayoffSeasonPreview() {
    AppPreview {
        ClubStatsHeader(
            ClubStatsPreviewData.club,
            ClubStatsPreviewData.stats.copy(playoffSeasons = ClubStatsPreviewData.stats.playoffSeasons?.take(1)),
        )
    }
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
        FlowRow(horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS)) {
            ClubDivision.entries.forEach { ClubDivisionEmblem(it) }
            ClubDivisionEmblem(ClubDivision.DIVISION_2)
            ClubDivisionEmblem(ClubDivision.DIVISION_3)
            ClubDivisionEmblem(ClubDivision.ELITE)
        }
    }
}
