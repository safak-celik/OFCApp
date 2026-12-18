package com.example.clubsrating.presentation.summary.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.player_ratings_individual_votes
import clubsrating.composeapp.generated.resources.player_ratings_invalid_info_title
import clubsrating.composeapp.generated.resources.player_ratings_match_average
import clubsrating.composeapp.generated.resources.player_ratings_max_rating
import clubsrating.composeapp.generated.resources.player_ratings_vote_count
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.presentation.summary.details.IndividualRatingUi
import com.example.clubsrating.utils.AppColors
import com.example.clubsrating.utils.AppTextStyles
import com.example.clubsrating.utils.LocalLiquidGlassEnabled
import com.example.clubsrating.utils.formatOneDecimal
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val MAX_RATING = 10.0

@Composable
fun PlayerMatchSummaryCard(
    matchDate: String,
    matchAverage: Double,
    individualRatings: List<IndividualRatingUi>,
    onInfoClick: () -> Unit,
    isClickable: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val matchColor = ratingColor(matchAverage)
    val sortedRatings = individualRatings.sortedByDescending { it.value }

    AppCard(
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            MatchHeader(matchDate = matchDate, voteCount = sortedRatings.size)
            MatchAverage(average = matchAverage, color = matchColor)
            if (sortedRatings.isNotEmpty()) {
                IndividualVotes(ratings = sortedRatings, isClickable = isClickable, onInfoClick = onInfoClick)
            }
        }
    }
}

@Composable
private fun MatchHeader(
    matchDate: String,
    voteCount: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
    ) {
        Icon(
            Icons.Default.SportsSoccer,
            null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(DimensionsImplementation.spacing.spacingS),
        )
        Text(
            matchDate,
            style = AppTextStyles.titleMediumBold(),
            modifier = Modifier.weight(1f),
        )
        if (voteCount > 0) {
            Text(
                pluralStringResource(Res.plurals.player_ratings_vote_count, voteCount, voteCount),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.1f), CircleShape)
                    .padding(
                        horizontal = DimensionsImplementation.spacing.spacingXS,
                        vertical = DimensionsImplementation.spacing.spacing3XS,
                    ),
            )
        }
    }
}

@Composable
private fun MatchAverage(
    average: Double,
    color: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS)) {
        Text(
            stringResource(Res.string.player_ratings_match_average),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.1.sp,
        )
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
        ) {
            Text(
                formatOneDecimal(average),
                style = AppTextStyles.displaySmallBlack(),
                color = color,
            )
            Text(
                stringResource(Res.string.player_ratings_max_rating),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = DimensionsImplementation.spacing.spacing3XS),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(DimensionsImplementation.spacing.spacing2XS)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((average / MAX_RATING).toFloat().coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(color, CircleShape),
            )
        }
    }
}

@Composable
private fun IndividualVotes(
    ratings: List<IndividualRatingUi>,
    isClickable: Boolean,
    onInfoClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS)) {
        Text(
            stringResource(Res.string.player_ratings_individual_votes),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            ratings.forEach { rating ->
                val chipColor = if (rating.isValid) ratingColor(rating.value.toDouble()) else MaterialTheme.colorScheme.onSurfaceVariant
                val chipAlpha = if (rating.isValid) 1f else 0.45f
                Box(
                    modifier =
                    Modifier
                        .size(DimensionsImplementation.spacing.spacingL)
                        .background(chipColor.copy(alpha = 0.12f * chipAlpha), CircleShape)
                        .border(1.dp, chipColor.copy(alpha = 0.2f * chipAlpha), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        rating.value.toString(),
                        style = AppTextStyles.labelLargeBold(),
                        color = chipColor.copy(alpha = chipAlpha),
                    )
                }
            }
            if (ratings.any { !it.isValid }) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = stringResource(Res.string.player_ratings_invalid_info_title),
                    modifier =
                    Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(
                            enabled = isClickable,
                            role = Role.Button,
                            onClick = onInfoClick,
                        ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
        }
    }
}

@Composable
private fun ratingColor(rating: Double): Color = when {
    rating >= 8.0 -> AppColors.PrimaryColor
    rating >= 5.0 -> AppColors.WarningColor
    else -> AppColors.ErrorColor
}

@ComponentPreviews
@Composable
private fun PreviewPlayerMatchSummaryCard() = AppPreview {
    PlayerMatchSummaryCard(
        matchDate = "12.09.2024",
        matchAverage = 7.5555,
        onInfoClick = {},
        individualRatings =
        listOf(
            IndividualRatingUi(9, true),
            IndividualRatingUi(7, true),
            IndividualRatingUi(4, false),
            IndividualRatingUi(8, true),
            IndividualRatingUi(8, true),
            IndividualRatingUi(8, true),
            IndividualRatingUi(8, true),
            IndividualRatingUi(8, true),
            IndividualRatingUi(8, true),
            IndividualRatingUi(4, false),
        ),
    )
}

@ComponentPreviews
@Composable
private fun PreviewLiquidGlassPlayerMatchSummaryCard() = AppPreview {
    CompositionLocalProvider(LocalLiquidGlassEnabled provides true) {
        PlayerMatchSummaryCard(
            matchDate = "17 Dezember 2026, 13:22",
            matchAverage = 8.0,
            onInfoClick = {},
            individualRatings = listOf(IndividualRatingUi(8, true)),
        )
    }
}

@ComponentPreviews
@Composable
private fun PreviewPlayerMatchSummaryCardRatingRange() = AppPreview {
    Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS)) {
        PlayerMatchSummaryCard(
            matchDate = "Perfekt",
            matchAverage = 10.0,
            onInfoClick = {},
            individualRatings = List(12) { IndividualRatingUi(10, true) },
        )
        PlayerMatchSummaryCard(
            matchDate = "Mittel",
            matchAverage = 5.4,
            onInfoClick = {},
            individualRatings = listOf(IndividualRatingUi(6, true), IndividualRatingUi(5, true), IndividualRatingUi(3, false)),
        )
        PlayerMatchSummaryCard(
            matchDate = "Schwach",
            matchAverage = 2.0,
            onInfoClick = {},
            individualRatings = listOf(IndividualRatingUi(2, true), IndividualRatingUi(2, true)),
        )
        PlayerMatchSummaryCard(
            matchDate = "Keine Daten",
            matchAverage = 0.0,
            onInfoClick = {},
            individualRatings = emptyList(),
        )
    }
}
