package com.example.clubsrating.feature.clubstats.presentation.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.button_close
import clubsrating.composeapp.generated.resources.club_compare_leading
import clubsrating.composeapp.generated.resources.club_compare_load_error
import clubsrating.composeapp.generated.resources.club_compare_loading
import clubsrating.composeapp.generated.resources.club_compare_partial_error
import clubsrating.composeapp.generated.resources.club_compare_recent_results_error
import clubsrating.composeapp.generated.resources.club_compare_recent_win_rate
import clubsrating.composeapp.generated.resources.club_compare_select
import clubsrating.composeapp.generated.resources.club_compare_start
import clubsrating.composeapp.generated.resources.club_compare_title
import clubsrating.composeapp.generated.resources.club_stats_best_division
import clubsrating.composeapp.generated.resources.club_stats_current_division
import clubsrating.composeapp.generated.resources.club_stats_stat_goals_conceded_per_match
import clubsrating.composeapp.generated.resources.club_stats_stat_goals_per_match
import clubsrating.composeapp.generated.resources.club_stats_stat_matches
import clubsrating.composeapp.generated.resources.club_stats_stat_rank
import clubsrating.composeapp.generated.resources.club_stats_stat_unavailable
import clubsrating.composeapp.generated.resources.club_stats_stat_win_rate
import clubsrating.composeapp.generated.resources.common_retry
import com.example.clubsrating.components.AppDialog
import com.example.clubsrating.components.AppDialogSurface
import com.example.clubsrating.components.AppGlassSurface
import com.example.clubsrating.components.appCardContainerColor
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.components.buttons.AppAdaptivePrimaryButton
import com.example.clubsrating.components.error.description
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.core.error.toAppError
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.dimensions.VerticalSpacerXXS
import com.example.clubsrating.feature.clubstats.domain.model.CachedClubResults
import com.example.clubsrating.feature.clubstats.domain.model.ClubDivision
import com.example.clubsrating.feature.clubstats.domain.model.ClubStats
import com.example.clubsrating.feature.clubstats.presentation.ClubStatsPreviewData
import com.example.clubsrating.feature.clubstats.presentation.components.EaStaleDataNotice
import com.example.clubsrating.feature.clubstats.presentation.components.divisionCrest
import com.example.clubsrating.feature.clubstats.presentation.components.divisionName
import com.example.clubsrating.feature.clubstats.presentation.components.formatTwoDecimals
import com.example.clubsrating.utils.cardContainerColor
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ClubComparisonDialog(
    state: ClubSearchViewState,
    onEvent: (ClubSearchEvent) -> Unit,
) {
    val title = stringResource(Res.string.club_compare_title)
    AppDialog(
        onDismissRequest = { onEvent(ClubSearchEvent.CloseComparison) },
        paneTitle = title,
    ) { _ ->
        ClubComparisonDialogContent(state, onEvent)
    }
}

@Composable
private fun ClubComparisonContent(
    state: ClubSearchViewState,
    onEvent: (ClubSearchEvent) -> Unit,
) {
    val title = stringResource(Res.string.club_compare_title)
    AppDialogSurface(paneTitle = title) { _ ->
        ClubComparisonDialogContent(state, onEvent)
    }
}

@Composable
private fun ColumnScope.ClubComparisonDialogContent(
    state: ClubSearchViewState,
    onEvent: (ClubSearchEvent) -> Unit,
) {
    ComparisonHeader(state.comparisonClubs.takeIf { state.comparisonStarted }.orEmpty()) {
        onEvent(ClubSearchEvent.CloseComparison)
    }
    if (state.comparisonStarted && state.comparisonClubs.size == 2) {
        ComparisonContent(state, onEvent)
    } else {
        ComparisonSelection(state, onEvent)
    }
}

@Composable
private fun ComparisonHeader(
    clubs: List<ClubDefinition>,
    onDismiss: () -> Unit,
) {
    AppGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        legacyContainerColor = MaterialTheme.colorScheme.primaryContainer,
        legacyBorder = null,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        glassContainerColor = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = DimensionsImplementation.spacing.spacingS,
                vertical = DimensionsImplementation.spacing.spacingXS,
            ),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.club_compare_title),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.button_close))
                }
            }
            if (clubs.size == 2) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        clubs[0].displayName,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "vs",
                        modifier = Modifier.padding(horizontal = DimensionsImplementation.spacing.spacingXS),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        clubs[1].displayName,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.ComparisonSelection(
    state: ClubSearchViewState,
    onEvent: (ClubSearchEvent) -> Unit,
) {
    val style = appDesignStyle()
    val startComparisonText = stringResource(Res.string.club_compare_start)
    Text(
        stringResource(Res.string.club_compare_select),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    VerticalSpacerXXS()
    Column(
        modifier = Modifier.weight(1f, fill = false).heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingM),
    ) {
        state.favoriteClubs.forEach { club ->
            val selected = state.comparisonClubs.any { it.comparisonKey() == club.comparisonKey() }
            AppGlassSurface(
                modifier = Modifier.fillMaxWidth().toggleable(
                    value = selected,
                    enabled = selected || state.comparisonClubs.size < 2,
                    role = Role.Checkbox,
                    onValueChange = { onEvent(ClubSearchEvent.ToggleComparisonClub(club)) },
                ),
                shape = MaterialTheme.shapes.medium,
                legacyContainerColor = if (selected) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    cardContainerColor()
                },
                legacyBorder = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                contentColor = if (selected) style.comparisonSelectedContentColor else MaterialTheme.colorScheme.onSurface,
                glassContainerColor = if (selected) {
                    lerp(style.containerColor, MaterialTheme.colorScheme.primary, 0.12f)
                } else {
                    appCardContainerColor()
                },
            ) {
                Row(modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = selected, onCheckedChange = null)
                    Text(
                        club.displayName,
                        modifier = Modifier.weight(1f).padding(DimensionsImplementation.spacing.spacingXXS),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
        }
    }
    VerticalSpacerXXS()
    AppAdaptivePrimaryButton(
        text = startComparisonText,
        enabled = state.comparisonClubs.size == 2,
        modifier = Modifier.fillMaxWidth(),
        onClick = { onEvent(ClubSearchEvent.StartComparison) },
    )
}

@Composable
private fun ColumnScope.ComparisonContent(
    state: ClubSearchViewState,
    onEvent: (ClubSearchEvent) -> Unit,
) {
    val clubs = state.comparisonClubs
    val first = state.comparisonResults[clubs[0].comparisonKey()]?.getOrNull()
    val second = state.comparisonResults[clubs[1].comparisonKey()]?.getOrNull()
    val firstRecent = state.comparisonRecentResults[clubs[0].comparisonKey()]?.getOrNull()?.results?.let(::recentWinRate)
    val secondRecent = state.comparisonRecentResults[clubs[1].comparisonKey()]?.getOrNull()?.results?.let(::recentWinRate)
    val comparison = if (first != null && second != null) compareClubStats(first, second, firstRecent, secondRecent) else null
    val unavailable = stringResource(Res.string.club_stats_stat_unavailable)
    Column(
        modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS)) {
            clubs.forEach { club ->
                val key = club.comparisonKey()
                ComparisonTeamStatus(
                    result = state.comparisonResults[key],
                    recentResults = state.comparisonRecentResults[key],
                    isLoading = key in state.comparisonLoadingKeys,
                    onRetry = { onEvent(ClubSearchEvent.RetryComparisonClub(club)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        DivisionRow(
            stringResource(Res.string.club_stats_current_division),
            first?.currentDivision,
            second?.currentDivision,
            comparison?.currentDivision,
        )
        DivisionRow(stringResource(Res.string.club_stats_best_division), first?.bestDivision, second?.bestDivision, comparison?.bestDivision)
        ComparisonRow(
            stringResource(Res.string.club_stats_stat_rank),
            first?.leaderboardRank,
            second?.leaderboardRank,
            comparison?.rank,
        )
        ComparisonRow(stringResource(Res.string.club_stats_stat_matches), first?.totalMatches, second?.totalMatches)
        ComparisonRow(
            label = stringResource(Res.string.club_stats_stat_win_rate),
            first = first?.let(::comparisonWinRate)?.let { "${it.formatTwoDecimals()}%" } ?: unavailable,
            second = second?.let(::comparisonWinRate)?.let { "${it.formatTwoDecimals()}%" } ?: unavailable,
            winner = comparison?.winRate,
        )
        ComparisonRow(
            label = stringResource(Res.string.club_compare_recent_win_rate),
            first = firstRecent?.let { "${it.formatTwoDecimals()}%" } ?: unavailable,
            second = secondRecent?.let { "${it.formatTwoDecimals()}%" } ?: unavailable,
            winner = comparison?.recentWinRate,
        )
        ComparisonRow(
            label = stringResource(Res.string.club_stats_stat_goals_per_match),
            first = first?.averageGoalsPerMatch?.formatTwoDecimals() ?: unavailable,
            second = second?.averageGoalsPerMatch?.formatTwoDecimals() ?: unavailable,
            winner = comparison?.goalsPerMatch,
        )
        ComparisonRow(
            label = stringResource(Res.string.club_stats_stat_goals_conceded_per_match),
            first = first?.averageGoalsConcededPerMatch?.formatTwoDecimals() ?: unavailable,
            second = second?.averageGoalsConcededPerMatch?.formatTwoDecimals() ?: unavailable,
            winner = comparison?.concededPerMatch,
        )
    }
}

@Composable
private fun ComparisonTeamStatus(
    result: Result<ClubStats>?,
    recentResults: Result<CachedClubResults>?,
    isLoading: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS)) {
        when {
            isLoading -> {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                Text(stringResource(Res.string.club_compare_loading), style = MaterialTheme.typography.bodySmall)
            }

            result?.isFailure == true -> {
                Text(
                    stringResource(Res.string.club_compare_load_error),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                result.exceptionOrNull()?.let { Text(stringResource(it.toAppError().description), style = MaterialTheme.typography.bodySmall) }
                TextButton(onClick = onRetry) { Text(stringResource(Res.string.common_retry)) }
            }

            result != null -> {
                val stats = result.getOrThrow()
                if (listOfNotNull(stats.currentDivisionError, stats.bestDivisionError, stats.leaderboardRankError).isNotEmpty()) {
                    Text(
                        stringResource(Res.string.club_compare_partial_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                stats.staleStatsSince?.let { EaStaleDataNotice(it, onRetry) }
                recentResults?.onFailure { error ->
                    Text(
                        stringResource(Res.string.club_compare_recent_results_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Text(stringResource(error.toAppError().description), style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = onRetry) { Text(stringResource(Res.string.common_retry)) }
                }?.getOrNull()?.staleSince?.let { EaStaleDataNotice(it, onRetry) }
            }
        }
    }
}

@Composable
private fun DivisionRow(
    label: String,
    first: ClubDivision?,
    second: ClubDivision?,
    winner: ComparisonWinner?,
) {
    AppGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        legacyContainerColor = cardContainerColor(),
        legacyBorder = null,
        glassContainerColor = appCardContainerColor(),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = DimensionsImplementation.spacing.spacingS,
                vertical = DimensionsImplementation.spacing.spacingXXS,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DivisionValue(label, first, winner == ComparisonWinner.FIRST, Alignment.Center, Modifier.weight(0.75f))
            Text(
                label,
                modifier = Modifier.weight(1.5f).padding(horizontal = DimensionsImplementation.spacing.spacingM),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DivisionValue(label, second, winner == ComparisonWinner.SECOND, Alignment.Center, Modifier.weight(0.75f))
        }
    }
}

@Composable
private fun DivisionValue(
    label: String,
    division: ClubDivision?,
    highlight: Boolean,
    alignment: Alignment,
    modifier: Modifier = Modifier,
) {
    val leadingDescription = stringResource(Res.string.club_compare_leading)
    val style = appDesignStyle()
    AppGlassSurface(
        modifier = modifier.semantics { if (highlight) stateDescription = leadingDescription },
        shape = MaterialTheme.shapes.medium,
        legacyContainerColor = if (highlight) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
        } else {
            cardContainerColor()
        },
        legacyBorder = if (highlight) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
        } else {
            null
        },
        glassContainerColor = if (highlight) {
            lerp(style.containerColor, MaterialTheme.colorScheme.primary, 0.30f)
        } else {
            appCardContainerColor()
        },
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(DimensionsImplementation.spacing.spacing3XS), contentAlignment = alignment) {
            Image(
                painter = painterResource(divisionCrest(division)),
                contentDescription = "$label: ${divisionName(division)}",
                modifier = Modifier.size(48.dp),
            )
        }
    }
}

@Composable
private fun ComparisonRow(
    label: String,
    first: Int?,
    second: Int?,
    winner: ComparisonWinner? = null,
) {
    val unavailable = stringResource(Res.string.club_stats_stat_unavailable)
    ComparisonRow(label, first?.toString() ?: unavailable, second?.toString() ?: unavailable, winner)
}

@Composable
private fun ComparisonRow(
    label: String,
    first: String,
    second: String,
    winner: ComparisonWinner? = null,
) {
    AppGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        legacyContainerColor = cardContainerColor(),
        legacyBorder = null,
        glassContainerColor = appCardContainerColor(),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = DimensionsImplementation.spacing.spacingXXS,
                vertical = DimensionsImplementation.spacing.spacingXXS,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ComparisonValue(first, winner == ComparisonWinner.FIRST, Modifier.weight(1f))
            Text(
                label,
                modifier = Modifier.weight(1.5f).padding(horizontal = DimensionsImplementation.spacing.spacingXS),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ComparisonValue(second, winner == ComparisonWinner.SECOND, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ComparisonValue(
    value: String,
    highlight: Boolean,
    modifier: Modifier = Modifier,
) {
    val leadingDescription = stringResource(Res.string.club_compare_leading)
    val style = appDesignStyle()
    AppGlassSurface(
        modifier = modifier.semantics { if (highlight) stateDescription = leadingDescription },
        shape = MaterialTheme.shapes.medium,
        legacyContainerColor = if (highlight) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
        } else {
            cardContainerColor()
        },
        legacyBorder = if (highlight) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
        } else {
            null
        },
        glassContainerColor = if (highlight) {
            lerp(style.containerColor, MaterialTheme.colorScheme.primary, 0.30f)
        } else {
            appCardContainerColor()
        },
    ) {
        Text(
            value,
            modifier = Modifier.fillMaxSize().padding(
                horizontal = DimensionsImplementation.spacing.spacing3XS,
                vertical = DimensionsImplementation.spacing.spacingXXS,
            ),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleSmall,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

private fun ClubDefinition.comparisonKey(): String = ClubDefinition.eaSearchKey(platform, eaClubId)

@ScreenPreviews
@Composable
private fun ClubComparisonPreview() {
    val clubs = ClubStatsPreviewData.clubs.take(2)
    val stats = ClubStatsPreviewData.stats
    AppPreview {
        ClubComparisonContent(
            state = ClubSearchViewState(
                comparisonStarted = true,
                comparisonClubs = clubs,
                comparisonResults = mapOf(
                    clubs[0].comparisonKey() to Result.success(stats),
                    clubs[1].comparisonKey() to Result.success(
                        stats.copy(
                            clubName = clubs[1].displayName,
                            totalMatches = 30,
                            wins = 16,
                            draws = 5,
                            losses = 9,
                            goalsScored = 65,
                            goalsConceded = 20,
                            currentDivision = ClubDivision.DIVISION_3,
                            bestDivision = ClubDivision.DIVISION_1,
                            leaderboardRank = 110,
                        ),
                    ),
                ),
                comparisonRecentResults = mapOf(
                    clubs[0].comparisonKey() to Result.success(CachedClubResults(stats.recentResults)),
                    clubs[1].comparisonKey() to Result.success(CachedClubResults(stats.recentResults.take(2))),
                ),
            ),
            onEvent = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun ClubComparisonSelectionPreview() {
    AppPreview {
        ClubComparisonContent(
            state = ClubSearchViewState(favoriteClubs = ClubStatsPreviewData.clubs, comparisonClubs = ClubStatsPreviewData.clubs.take(2)),
            onEvent = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun ClubComparisonEmptySelectionPreview() {
    AppPreview {
        ClubComparisonContent(state = ClubSearchViewState(), onEvent = {})
    }
}

@ScreenPreviews
@Composable
private fun ClubComparisonLoadingPreview() {
    val clubs = ClubStatsPreviewData.clubs.take(2)
    AppPreview {
        ClubComparisonContent(
            state = ClubSearchViewState(
                comparisonStarted = true,
                comparisonClubs = clubs,
                comparisonResults = mapOf(clubs[0].comparisonKey() to Result.success(ClubStatsPreviewData.stats)),
                comparisonLoadingKeys = setOf(clubs[1].comparisonKey()),
            ),
            onEvent = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun ClubComparisonErrorPreview() {
    val clubs = ClubStatsPreviewData.clubs.take(2)
    AppPreview {
        ClubComparisonContent(
            state = ClubSearchViewState(
                comparisonStarted = true,
                comparisonClubs = clubs,
                comparisonResults = mapOf(
                    clubs[0].comparisonKey() to Result.success(ClubStatsPreviewData.stats),
                    clubs[1].comparisonKey() to Result.failure(IllegalStateException("EA HTTP 403")),
                ),
            ),
            onEvent = {},
        )
    }
}
