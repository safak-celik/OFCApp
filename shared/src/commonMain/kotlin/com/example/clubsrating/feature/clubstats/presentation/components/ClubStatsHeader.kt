package com.example.clubsrating.feature.clubstats.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.club_stats_division_elite
import clubsrating.composeapp.generated.resources.club_stats_division_number
import clubsrating.composeapp.generated.resources.club_stats_division_unavailable
import clubsrating.composeapp.generated.resources.club_stats_playoff_season
import clubsrating.composeapp.generated.resources.club_stats_playoff_title
import clubsrating.composeapp.generated.resources.club_stats_stat_goal_difference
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
import com.example.clubsrating.dimensions.VerticalSpacer4XS
import com.example.clubsrating.feature.clubstats.domain.model.ClubDivision
import com.example.clubsrating.feature.clubstats.domain.model.ClubPlayoffSeason
import com.example.clubsrating.feature.clubstats.domain.model.ClubStats
import com.example.clubsrating.feature.clubstats.domain.model.winRatePercent
import com.example.clubsrating.feature.clubstats.presentation.ClubStatsPreviewData
import com.example.clubsrating.utils.AppColors
import com.example.clubsrating.utils.LocalLiquidGlassEnabled
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToLong

private val CREST_SIZE = 72.dp
private const val PLAYOFF_SEASONS_PER_TITLE_LINE = 2
private val PLAYOFF_CREST_SIZE = 34.dp

@Composable
internal fun ClubStatsHeader(
    club: ClubDefinition,
    stats: ClubStats?,
    modifier: Modifier = Modifier,
) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
        ) {
            ClubIdentity(
                clubName = stats?.clubName?.takeIf { it.isNotBlank() } ?: club.displayName,
                stats = stats,
            )
            if (stats != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ClubKeyMetrics(stats)
                WinDrawLossPieChart(
                    wins = stats.wins,
                    draws = stats.draws,
                    losses = stats.losses,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ClubGoalMetrics(stats)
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
private fun ClubIdentity(
    clubName: String,
    stats: ClubStats?,
) {
    val division = stats?.currentDivision
    val playoffSeasons = stats?.playoffSeasons.orEmpty()
    Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
        ) {
            // The crest shows the division, so it is not repeated as text; screen readers still get the name.
            Image(
                painter = painterResource(divisionCrest(division)),
                contentDescription = divisionName(division),
                modifier = Modifier.size(CREST_SIZE),
            )
            Column(
                modifier = Modifier.weight(1f).heightIn(min = CREST_SIZE),
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS, Alignment.CenterVertically),
            ) {
                Text(
                    text = clubName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                stats?.leaderboardRank?.let { rank -> RankPill(rank) }
            }
        }
        if (playoffSeasons.isNotEmpty()) {
            PlayoffSeasons(playoffSeasons)
        }
    }
}

@Composable
private fun RankPill(rank: Int) {
    val label = stringResource(Res.string.club_stats_stat_rank)
    Row(
        modifier = Modifier
            .semantics(mergeDescendants = true) { contentDescription = "$label: $rank" }
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape)
            .padding(
                horizontal = DimensionsImplementation.spacing.spacingXS,
                vertical = DimensionsImplementation.spacing.spacing3XS,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
    ) {
        Icon(
            Icons.Default.EmojiEvents,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(DimensionsImplementation.spacing.spacingS),
        )
        Text(
            text = "$label $rank",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun PlayoffSeasons(seasons: List<ClubPlayoffSeason>) {
    val spacing = DimensionsImplementation.spacing
    if (seasons.size <= PLAYOFF_SEASONS_PER_TITLE_LINE) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.spacingXS, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(spacing.spacingXXS),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            PlayoffTitle()
            seasons.forEach { PlayoffSeasonChip(it) }
        }
        return
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.spacingXXS),
    ) {
        PlayoffTitle(modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        VerticalSpacer4XS()
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.spacingXS, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(spacing.spacingXXS),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            seasons.forEach { PlayoffSeasonChip(it) }
        }
    }
}

@Composable
private fun PlayoffTitle(
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
) {
    Text(
        modifier = modifier,
        textAlign = textAlign,
        text = stringResource(Res.string.club_stats_playoff_title),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun PlayoffSeasonChip(season: ClubPlayoffSeason) {
    Row(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.08f), CircleShape)
            .padding(vertical = DimensionsImplementation.spacing.spacing2XS,
                horizontal = DimensionsImplementation.spacing.spacingXS),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
    ) {
        Image(
            painter = painterResource(divisionCrest(season.division)),
            contentDescription = null,
            modifier = Modifier.size(PLAYOFF_CREST_SIZE),
        )
        Text(
            text = stringResource(Res.string.club_stats_playoff_season, season.season),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

private data class MetricUi(
    val label: String,
    val value: String,
    val valueColor: Color? = null,
    val emphasized: Boolean = false,
    val weight: Float = 1f,
)

@Composable
private fun ClubKeyMetrics(stats: ClubStats) {
    val unavailable = stringResource(Res.string.club_stats_stat_unavailable)
    MetricsRow(
        listOf(
            MetricUi(
                label = stringResource(Res.string.club_stats_stat_win_rate),
                value = stats.winRatePercent()?.let { "$it%" } ?: unavailable,
                valueColor = MaterialTheme.colorScheme.primary,
                emphasized = true,
                weight = 1.3f,
            ),
            MetricUi(
                label = stringResource(Res.string.club_stats_stat_matches),
                value = stats.totalMatches.toString(),
            ),
            MetricUi(
                label = stringResource(Res.string.club_stats_stat_goals_per_match),
                value = stats.averageGoalsPerMatch?.let { "\u00D8 ${it.formatTwoDecimals()}" } ?: unavailable,
            ),
        ),
    )
}

@Composable
private fun ClubGoalMetrics(stats: ClubStats) {
    val unavailable = stringResource(Res.string.club_stats_stat_unavailable)
    val scored = stats.goalsScored
    val conceded = stats.goalsConceded
    val difference = if (scored != null && conceded != null) scored - conceded else null
    MetricsRow(
        listOf(
            MetricUi(
                label = stringResource(Res.string.club_stats_stat_goals_scored),
                value = scored?.toString() ?: unavailable,
            ),
            MetricUi(
                label = stringResource(Res.string.club_stats_stat_goals_conceded),
                value = conceded?.toString() ?: unavailable,
            ),
            MetricUi(
                label = stringResource(Res.string.club_stats_stat_goal_difference),
                value = difference?.let { if (it > 0) "+$it" else it.toString() } ?: unavailable,
                valueColor = when {
                    difference == null || difference == 0 -> null
                    difference > 0 -> AppColors.PrimaryColor
                    else -> AppColors.ErrorColor
                },
            ),
        ),
    )
}

/** Plain figures separated by thin lines instead of one bordered tile per figure. */
@Composable
private fun MetricsRow(metrics: List<MetricUi>) {
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        metrics.forEachIndexed { index, metric ->
            if (index > 0) {
                VerticalDivider(
                    modifier = Modifier.fillMaxHeight().padding(vertical = DimensionsImplementation.spacing.spacing3XS),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )
            }
            FlatMetric(metric = metric, modifier = Modifier.weight(metric.weight))
        }
    }
}

@Composable
private fun FlatMetric(
    metric: MetricUi,
    modifier: Modifier = Modifier,
) {
    val valueStyle = if (metric.emphasized) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge
    Column(
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = DimensionsImplementation.spacing.spacingXXS),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing4XS),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = metric.label,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = metric.value,
            textAlign = TextAlign.Center,
            style = valueStyle.copy(
                fontWeight = if (metric.emphasized) FontWeight.Black else FontWeight.SemiBold,
                color = metric.valueColor ?: MaterialTheme.colorScheme.onSurface,
            ),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = valueStyle.fontSize),
        )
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
            modifier = Modifier.semantics(mergeDescendants = true) {}.padding(DimensionsImplementation.spacing.spacingXS),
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
private fun ClubStatsHeaderDivisionsPreview() {
    AppPreview {
        Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS)) {
            // Elite club without rank and with a negative goal difference.
            ClubStatsHeader(
                ClubStatsPreviewData.club,
                ClubStatsPreviewData.stats.copy(
                    currentDivision = ClubDivision.ELITE,
                    leaderboardRank = null,
                    playoffSeasons = null,
                    goalsScored = 20,
                    goalsConceded = 31,
                ),
            )
            ClubStatsHeader(
                ClubStatsPreviewData.club,
                ClubStatsPreviewData.stats.copy(
                    clubName = "A very long club name that has to wrap onto a second line",
                    currentDivision = ClubDivision.DIVISION_5,
                    playoffSeasons = null,
                ),
            )
        }
    }
}

@ComponentPreviews
@Composable
private fun ClubStatsHeaderLiquidGlassPreview() {
    AppPreview {
        CompositionLocalProvider(LocalLiquidGlassEnabled provides true) {
            ClubStatsHeader(ClubStatsPreviewData.club, ClubStatsPreviewData.stats)
        }
    }
}

@ComponentPreviews
@Composable
private fun ClubStatsHeaderWithoutStatsPreview() {
    AppPreview { ClubStatsHeader(ClubStatsPreviewData.club, null) }
}
