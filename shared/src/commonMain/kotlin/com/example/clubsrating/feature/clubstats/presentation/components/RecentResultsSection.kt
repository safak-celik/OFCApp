package com.example.clubsrating.feature.clubstats.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.club_match_details
import clubsrating.composeapp.generated.resources.club_match_details_unavailable
import clubsrating.composeapp.generated.resources.club_stats_loading
import clubsrating.composeapp.generated.resources.club_stats_match_time_unavailable
import clubsrating.composeapp.generated.resources.club_stats_match_type_friendlies
import clubsrating.composeapp.generated.resources.club_stats_match_type_league
import clubsrating.composeapp.generated.resources.club_stats_match_type_playoffs
import clubsrating.composeapp.generated.resources.club_stats_match_unknown_opponent
import clubsrating.composeapp.generated.resources.club_stats_recent_results_empty
import clubsrating.composeapp.generated.resources.club_stats_recent_results_empty_desc
import clubsrating.composeapp.generated.resources.club_stats_recent_results_title
import clubsrating.composeapp.generated.resources.club_stats_results_unavailable
import clubsrating.composeapp.generated.resources.club_stats_unavailable_desc
import clubsrating.composeapp.generated.resources.common_retry
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.buttons.FilterButton
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchResult
import com.example.clubsrating.feature.clubstats.domain.model.ProClubMatchType
import com.example.clubsrating.feature.clubstats.presentation.ClubStatsPreviewData
import com.example.clubsrating.feature.clubstats.presentation.MatchResult
import com.example.clubsrating.feature.clubstats.presentation.resultIcon
import com.example.clubsrating.feature.clubstats.presentation.toMatchResult
import com.example.clubsrating.utils.AppColors
import com.example.clubsrating.utils.formatLocalDateTime
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
fun RecentResultsSection(
    results: List<ClubMatchResult>,
    club: ClubDefinition,
    selectedMatchType: ProClubMatchType,
    isLoadingResults: Boolean,
    onMatchTypeChange: (ProClubMatchType) -> Unit,
    onOpponentSelected: ((ClubDefinition) -> Unit)?,
    onRetry: () -> Unit,
    errorMessage: String? = null,
    onMatchDetailsOpened: () -> Unit = {},
    staleSince: Instant? = null,
) {
    var selectedMatch by remember(results) { mutableStateOf<ClubMatchResult?>(null) }
    selectedMatch?.let { match ->
        MatchStatsDialog(
            match = match,
            club = club,
            opponentName = match.opponentName
                ?: stringResource(Res.string.club_stats_match_unknown_opponent, match.opponentClubId),
            matchType = selectedMatchType,
            onDismiss = { selectedMatch = null },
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

    if (errorMessage != null) {
        ClubStatsStateCard(
            title = stringResource(Res.string.club_stats_results_unavailable),
            description = stringResource(Res.string.club_stats_unavailable_desc),
            icon = Icons.Outlined.CloudOff,
            actionLabel = stringResource(Res.string.common_retry),
            onAction = onRetry,
            details = errorMessage,
        )
        return
    }

    staleSince?.let { EaStaleDataNotice(it, onRetry) }

    if (results.isEmpty()) {
        EmptyLastResultComponent(onRetry)
        return
    }

    AppCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val visibleResults = results.take(10)
            visibleResults.forEachIndexed { index, match ->
                val detailsInteractionSource = remember(match) { MutableInteractionSource() }
                val isDetailsPressed by detailsInteractionSource.collectIsPressedAsState()
                val opponentName = match.opponentName
                    ?: stringResource(Res.string.club_stats_match_unknown_opponent, match.opponentClubId)
                val opponentClickModifier = if (onOpponentSelected != null && match.opponentClubId.isNotBlank()) {
                    Modifier.clickable {
                        onOpponentSelected(match.toOpponentClub(club.platform, opponentName))
                    }
                } else {
                    Modifier
                }
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .then(opponentClickModifier),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .padding(
                                top = DimensionsImplementation.spacing.spacingS,
                                start = DimensionsImplementation.spacing.spacingS,
                                end = DimensionsImplementation.spacing.spacingS,
                            ),
                        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
                        ) {
                            Text(text = opponentName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = match.playedAt?.let { formatLocalDateTime(it) }
                                    ?: stringResource(Res.string.club_stats_match_time_unavailable),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing4XS),
                        ) {
                            Text(text = match.score, style = MaterialTheme.typography.titleLarge)
                            Icon(
                                imageVector = match.score.toMatchResult().resultIcon(),
                                contentDescription = null,
                                tint = match.score.toMatchResult().defaultResultColor(),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Text(
                        stringResource(
                            if (match.details == null) Res.string.club_match_details_unavailable else Res.string.club_match_details,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.End,
                        color = when {
                            match.details == null -> MaterialTheme.colorScheme.onSurfaceVariant
                            isDetailsPressed -> AppColors.PrimaryDarkColor
                            else -> AppColors.PrimaryColor
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = DimensionsImplementation.spacing.spacingS,
                                end = DimensionsImplementation.spacing.spacingS,
                                top = DimensionsImplementation.spacing.spacingXS,
                                bottom = DimensionsImplementation.spacing.spacingXS,
                            )
                            .clickable(
                                interactionSource = detailsInteractionSource,
                                indication = null,
                                enabled = match.details != null,
                                onClick = {
                                    onMatchDetailsOpened()
                                    selectedMatch = match
                                },
                            ),
                    )
                }
                if (index < visibleResults.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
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
private fun RecentResultsEmptyPreview() {
    AppPreview { EmptyLastResultComponent(onRetry = {}) }
}

private fun MatchResult.defaultResultColor(): Color = when (this) {
    MatchResult.WIN -> AppColors.PrimaryColor
    MatchResult.LOSS -> AppColors.ErrorColor
    MatchResult.DRAW -> AppColors.WarningColor
    MatchResult.UNKNOWN -> AppColors.NeutralCharcoal
}
