package com.example.ofcapp.presentation.clubstats.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.AppCard
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.domain.model.clubstats.ClubMatchResult
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType
import com.example.ofcapp.presentation.clubstats.MatchResult
import com.example.ofcapp.presentation.clubstats.resultIcon
import com.example.ofcapp.presentation.clubstats.toMatchResult
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.formatLocalDateTime
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_stats_match_type_friendlies
import ofcapp.composeapp.generated.resources.club_stats_match_opponent
import ofcapp.composeapp.generated.resources.club_stats_match_unknown_opponent
import ofcapp.composeapp.generated.resources.club_stats_match_time_unavailable
import ofcapp.composeapp.generated.resources.club_stats_match_type_league
import ofcapp.composeapp.generated.resources.club_stats_match_type_playoffs
import ofcapp.composeapp.generated.resources.club_stats_recent_results_empty
import ofcapp.composeapp.generated.resources.club_stats_recent_results_title
import ofcapp.composeapp.generated.resources.club_stats_results_unavailable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
fun RecentResultsSection(
    results: List<ClubMatchResult>,
    selectedMatchType: ProClubMatchType,
    isLoadingResults: Boolean,
    onMatchTypeChange: (ProClubMatchType) -> Unit,
    errorMessage: String? = null,
) {
    var dropdownExpanded by remember { mutableStateOf(false) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (dropdownExpanded) 180f else 0f,
        label = "recentResultsDropdownArrowRotation",
    )

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(Res.string.club_stats_recent_results_title),
            style = AppTextStyles.bodyLargeBold(),
        )
        Box {
            TextButton(onClick = { dropdownExpanded = !dropdownExpanded }) {
                Text(
                    text = stringResource(selectedMatchType.labelRes()),
                    style = AppTextStyles.bodyMediumSemiBold(),
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.rotate(arrowRotation),
                )
            }
            DropdownMenu(
                expanded = dropdownExpanded,
                onDismissRequest = { dropdownExpanded = false },
                containerColor = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp),
                tonalElevation = DimensionsImplementation.spacing.spacing3XS,
                shadowElevation = DimensionsImplementation.spacing.spacingXXS,
            ) {
                ProClubMatchType.entries.forEach { type ->
                    DropdownMenuItem(
                        text = { Text(stringResource(type.labelRes())) },
                        onClick = {
                            dropdownExpanded = false
                            if (type != selectedMatchType) onMatchTypeChange(type)
                        },
                    )
                }
            }
        }
    }

    if (isLoadingResults) {
        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp))
        }
        return
    }

    if (errorMessage != null) {
        Text(
            text = errorMessage.ifBlank { stringResource(Res.string.club_stats_results_unavailable) },
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
        )
        return
    }

    if (results.isEmpty()) {
        EmptyLastResultComponent()
        return
    }

    AppCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val visibleResults = results.take(5)
            visibleResults.forEachIndexed { index, match ->
                Row(
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(all = DimensionsImplementation.spacing.spacingS),
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = match.opponentName
                                ?: stringResource(Res.string.club_stats_match_unknown_opponent, match.opponentClubId),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = match.playedAt?.let { formatLocalDateTime(it) }
                                ?: stringResource(Res.string.club_stats_match_time_unavailable),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = match.score,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Icon(
                            imageVector = match.score.toMatchResult().resultIcon(),
                            contentDescription = null,
                            tint = match.score.toMatchResult().defaultResultColor(),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                if (index < visibleResults.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun EmptyLastResultComponent() {
    Surface(
        modifier = Modifier.fillMaxWidth()
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape = RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingS),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = DimensionsImplementation.spacing.spacing4XS,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingM),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                modifier = Modifier.size(width = 64.dp, height = 64.dp),
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = AppColors.ErrorColor,
            )
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))
            Text(
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                text = stringResource(Res.string.club_stats_recent_results_empty),
                style = AppTextStyles.titleMediumSemiBold(),
            )
        }
    }
    return
}

@Composable
private fun ProClubMatchType.labelRes(): StringResource = when (this) {
    ProClubMatchType.LEAGUE -> Res.string.club_stats_match_type_league
    ProClubMatchType.PLAYOFFS -> Res.string.club_stats_match_type_playoffs
    ProClubMatchType.FRIENDLIES -> Res.string.club_stats_match_type_friendlies
}

@Preview
@Composable
private fun RecentResultsSectionLoadingPreview() {
    EmptyLastResultComponent()
}

@Preview
@Composable
private fun RecentResultsSectionPreview() {
    RecentResultsSection(
        results = listOf(
            ClubMatchResult("1", "100", "Example United", 3, 1, Instant.parse("2026-10-23T19:15:00Z")),
            ClubMatchResult("2", "200", "FC International All Stars", 2, 2, Instant.parse("2026-10-22T20:30:00Z")),
            ClubMatchResult("3", "300", null, 0, 1, null),
        ),
        selectedMatchType = ProClubMatchType.LEAGUE,
        isLoadingResults = false,
        onMatchTypeChange = {},
    )
}

private fun MatchResult.defaultResultColor(): Color = when (this) {
    MatchResult.WIN -> AppColors.PrimaryColor
    MatchResult.LOSS -> AppColors.ErrorColor
    MatchResult.DRAW -> AppColors.WarningColor
    MatchResult.UNKNOWN -> AppColors.NeutralCharcoal
}
