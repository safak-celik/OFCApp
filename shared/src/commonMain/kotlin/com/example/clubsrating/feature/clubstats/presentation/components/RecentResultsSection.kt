package com.example.clubsrating.feature.clubstats.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.club_stats_loading
import clubsrating.composeapp.generated.resources.club_stats_match_time_unavailable
import clubsrating.composeapp.generated.resources.club_stats_match_type_friendlies
import clubsrating.composeapp.generated.resources.club_stats_match_type_league
import clubsrating.composeapp.generated.resources.club_stats_match_type_playoffs
import clubsrating.composeapp.generated.resources.club_stats_match_unknown_opponent
import clubsrating.composeapp.generated.resources.club_stats_recent_form
import clubsrating.composeapp.generated.resources.club_stats_recent_results_empty
import clubsrating.composeapp.generated.resources.club_stats_recent_results_empty_desc
import clubsrating.composeapp.generated.resources.club_stats_recent_results_title
import clubsrating.composeapp.generated.resources.club_stats_result_draw_short
import clubsrating.composeapp.generated.resources.club_stats_result_loss_short
import clubsrating.composeapp.generated.resources.club_stats_result_win_short
import clubsrating.composeapp.generated.resources.common_retry
import clubsrating.composeapp.generated.resources.not_loaded_desc
import clubsrating.composeapp.generated.resources.not_loaded_results
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.buttons.FilterButton
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchDetails
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchResult
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchTeamStats
import com.example.clubsrating.feature.clubstats.domain.model.ProClubMatchType
import com.example.clubsrating.feature.clubstats.presentation.ClubStatsPreviewData
import com.example.clubsrating.feature.clubstats.presentation.MatchResult
import com.example.clubsrating.feature.clubstats.presentation.toMatchResult
import com.example.clubsrating.utils.AppColors
import com.example.clubsrating.utils.LocalLiquidGlassEnabled
import com.example.clubsrating.utils.formatLocalDateTime
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

private const val MAX_VISIBLE_RESULTS = 10
private const val FORM_LENGTH = 5
private val ROW_BADGE_SIZE = 36.dp
private val FORM_BADGE_SIZE = 24.dp

@Composable
fun RecentResultsSection(
    results: List<ClubMatchResult>,
    club: ClubDefinition,
    selectedMatchType: ProClubMatchType,
    isLoadingResults: Boolean,
    onMatchTypeChange: (ProClubMatchType) -> Unit,
    onOpponentSelected: ((ClubDefinition) -> Unit)?,
    onRetry: () -> Unit,
    hasError: Boolean = false,
    onMatchDetailsOpened: () -> Unit = {},
    staleSince: Instant? = null,
) {
    var selectedMatch by remember(results) { mutableStateOf<ClubMatchResult?>(null) }
    selectedMatch?.let { match ->
        val dialogOpponentName = match.opponentName
            ?: stringResource(Res.string.club_stats_match_unknown_opponent, match.opponentClubId)
        MatchStatsDialog(
            match = match,
            club = club,
            opponentName = dialogOpponentName,
            matchType = selectedMatchType,
            onDismiss = { selectedMatch = null },
            onOpponentClick = onOpponentSelected?.takeIf { match.opponentClubId.isNotBlank() }?.let { select ->
                {
                    selectedMatch = null
                    select(match.toOpponentClub(club.platform, dialogOpponentName))
                }
            },
        )
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
    ) {
        Text(
            text = stringResource(Res.string.club_stats_recent_results_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FilterButton(
            options = ProClubMatchType.entries,
            selected = selectedMatchType,
            label = { stringResource(it.labelRes()) },
            onSelected = onMatchTypeChange,
        )
    }

    if (isLoadingResults) {
        ClubListSkeleton(stringResource(Res.string.club_stats_loading))
        return
    }

    if (hasError) {
        ClubStatsStateCard(
            title = stringResource(Res.string.not_loaded_results),
            description = stringResource(Res.string.not_loaded_desc),
            icon = Icons.Outlined.Refresh,
            actionLabel = stringResource(Res.string.common_retry),
            onAction = onRetry,
        )
        return
    }

    staleSince?.let { EaStaleDataNotice(it, onRetry) }

    if (results.isEmpty()) {
        EmptyLastResultComponent(onRetry)
        return
    }

    val visibleResults = results.take(MAX_VISIBLE_RESULTS)
    AppCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            RecentFormStrip(visibleResults)
            visibleResults.forEach { match ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                val opponentName = match.opponentName
                    ?: stringResource(Res.string.club_stats_match_unknown_opponent, match.opponentClubId)
                val canOpenOpponent = onOpponentSelected != null && match.opponentClubId.isNotBlank()
                RecentResultRow(
                    match = match,
                    opponentName = opponentName,
                    // With match details the row opens them and the club is reached from there; without, the row opens the club.
                    onClick = when {
                        match.details != null -> {
                            {
                                onMatchDetailsOpened()
                                selectedMatch = match
                            }
                        }
                        canOpenOpponent -> {
                            { onOpponentSelected?.invoke(match.toOpponentClub(club.platform, opponentName)) }
                        }
                        else -> null
                    },
                )
            }
        }
    }
}

/** The latest results as small badges, oldest on the left, so the form can be read at a glance. */
@Composable
private fun RecentFormStrip(results: List<ClubMatchResult>) {
    val form = results.take(FORM_LENGTH).reversed()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = DimensionsImplementation.spacing.spacingS,
                vertical = DimensionsImplementation.spacing.spacingXS,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
    ) {
        Text(
            text = stringResource(Res.string.club_stats_recent_form),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        form.forEach { match -> ResultBadge(match.score.toMatchResult(), size = FORM_BADGE_SIZE) }
    }
}

@Composable
private fun RecentResultRow(
    match: ClubMatchResult,
    opponentName: String,
    onClick: (() -> Unit)?,
) {
    val result = match.score.toMatchResult()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .then(if (onClick != null) Modifier.focusRing(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(
                horizontal = DimensionsImplementation.spacing.spacingS,
                vertical = DimensionsImplementation.spacing.spacingXS,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
    ) {
        ResultBadge(result, size = ROW_BADGE_SIZE)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing4XS),
        ) {
            Text(
                text = opponentName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = match.playedAt?.let { formatLocalDateTime(it) }
                    ?: stringResource(Res.string.club_stats_match_time_unavailable),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = match.score,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        if (onClick != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(DimensionsImplementation.spacing.spacingM),
            )
        }
    }
}

/** A round marker with the result letter, so the result does not depend on colour alone. */
@Composable
private fun ResultBadge(
    result: MatchResult,
    size: Dp,
) {
    val color = result.defaultResultColor()
    val letter = when (result) {
        MatchResult.WIN -> stringResource(Res.string.club_stats_result_win_short)
        MatchResult.DRAW -> stringResource(Res.string.club_stats_result_draw_short)
        MatchResult.LOSS -> stringResource(Res.string.club_stats_result_loss_short)
        MatchResult.UNKNOWN -> "–"
    }
    Box(
        modifier = Modifier
            .size(size)
            .background(color.copy(alpha = 0.15f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = letter,
            style = if (size >= ROW_BADGE_SIZE) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
        )
    }
}

internal fun ClubMatchResult.toOpponentClub(
    platform: String,
    displayName: String,
): ClubDefinition = ClubDefinition(
    key = ClubDefinition.eaSearchKey(platform, opponentClubId),
    eaClubId = opponentClubId,
    platform = platform,
    displayName = displayName,
)

@Composable
private fun EmptyLastResultComponent(onRetry: () -> Unit) {
    ClubStatsStateCard(
        title = stringResource(Res.string.club_stats_recent_results_empty),
        description = stringResource(Res.string.club_stats_recent_results_empty_desc),
        icon = Icons.Outlined.SportsSoccer,
        actionLabel = stringResource(Res.string.common_retry),
        onAction = onRetry,
    )
}

internal fun ProClubMatchType.labelRes(): StringResource = when (this) {
    ProClubMatchType.LEAGUE -> Res.string.club_stats_match_type_league
    ProClubMatchType.PLAYOFFS -> Res.string.club_stats_match_type_playoffs
    ProClubMatchType.FRIENDLIES -> Res.string.club_stats_match_type_friendlies
}

@ComponentPreviews
@Composable
private fun RecentResultsSectionLoadingPreview() {
    AppPreview { ClubListSkeleton(stringResource(Res.string.club_stats_loading)) }
}

@ComponentPreviews
@Composable
private fun RecentResultsSectionPreview() {
    AppPreview {
        Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS)) {
            RecentResultsSection(
                results = ClubStatsPreviewData.stats.recentResults,
                club = ClubStatsPreviewData.club,
                selectedMatchType = ProClubMatchType.LEAGUE,
                isLoadingResults = false,
                onMatchTypeChange = {},
                onOpponentSelected = {},
                onRetry = {},
            )
        }
    }
}

@ComponentPreviews
@Composable
private fun RecentResultsSectionWithDetailsPreview() {
    AppPreview {
        val details = ClubMatchDetails(
            ourTeam = ClubMatchTeamStats(9, 105),
            opponentTeam = ClubMatchTeamStats(4, 80),
            ourPlayers = emptyList(),
            opponentPlayers = emptyList(),
        )
        val results = listOf(
            ClubMatchResult("m1", "200", "Riverside FC", 3, 1, Instant.parse("2026-10-23T18:30:00Z"), details),
            ClubMatchResult("m2", "300", "City Athletic", 2, 2, Instant.parse("2026-10-22T19:15:00Z")),
            ClubMatchResult("m3", "400", "Northside United with a very long club name", 0, 1, Instant.parse("2026-10-21T18:00:00Z"), details),
            ClubMatchResult("m4", "500", null, 4, 0, null),
            ClubMatchResult("m5", "600", "Harbor Town", 1, 3, Instant.parse("2026-10-19T20:00:00Z")),
            ClubMatchResult("m6", "700", "Old Boys", 2, 1, Instant.parse("2026-10-18T20:00:00Z")),
        )
        RecentResultsSection(
            results = results,
            club = ClubStatsPreviewData.club,
            selectedMatchType = ProClubMatchType.LEAGUE,
            isLoadingResults = false,
            onMatchTypeChange = {},
            onOpponentSelected = {},
            onRetry = {},
        )
    }
}

@ComponentPreviews
@Composable
private fun RecentResultsSectionGlassPreview() {
    AppPreview {
        CompositionLocalProvider(LocalLiquidGlassEnabled provides true) {
            RecentResultsSection(
                results = ClubStatsPreviewData.stats.recentResults,
                club = ClubStatsPreviewData.club,
                selectedMatchType = ProClubMatchType.LEAGUE,
                isLoadingResults = false,
                onMatchTypeChange = {},
                onOpponentSelected = {},
                onRetry = {},
            )
        }
    }
}

@ComponentPreviews
@Composable
private fun RecentResultsEmptyPreview() {
    AppPreview { EmptyLastResultComponent(onRetry = {}) }
}

internal fun MatchResult.defaultResultColor(): Color = when (this) {
    MatchResult.WIN -> AppColors.PrimaryColor
    MatchResult.LOSS -> AppColors.ErrorColor
    MatchResult.DRAW -> AppColors.WarningColor
    MatchResult.UNKNOWN -> AppColors.NeutralCharcoal
}
