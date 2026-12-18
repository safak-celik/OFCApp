package com.example.clubsrating.presentation.summary.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.player_ratings_excluded_votes
import clubsrating.composeapp.generated.resources.player_ratings_individual_votes
import clubsrating.composeapp.generated.resources.player_ratings_invalid_info_title
import clubsrating.composeapp.generated.resources.player_ratings_match_average
import clubsrating.composeapp.generated.resources.player_ratings_max_rating
import clubsrating.composeapp.generated.resources.player_ratings_vote_count
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.presentation.summary.details.IndividualRatingUi
import com.example.clubsrating.utils.AppTextStyles
import com.example.clubsrating.utils.LocalLiquidGlassEnabled
import com.example.clubsrating.utils.formatOneDecimal
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import com.example.clubsrating.utils.ratingColor
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val MAX_RATING = 10.0
private const val MIN_RATING = 1
private const val MAX_RATING_VALUE = 10
private val EXCLUDED_VOTES_CORNER_RADIUS = 8.dp
private val HISTOGRAM_BAR_AREA_HEIGHT = 56.dp
private val HISTOGRAM_MAX_SLOT_WIDTH = 36.dp
private val HISTOGRAM_COUNT_LABEL_HEIGHT = 20.dp
private const val HISTOGRAM_ANIMATION_MS = 600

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
    val (validRatings, excludedRatings) = ratings.partition { it.isValid }

    Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS)) {
        Text(
            stringResource(Res.string.player_ratings_individual_votes),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        VoteHistogram(ratings = validRatings)
        if (excludedRatings.isNotEmpty()) {
            ExcludedVotes(ratings = excludedRatings, isClickable = isClickable, onInfoClick = onInfoClick)
        }
    }
}

/** Votes that do not count towards the average, kept apart from the histogram in one slim row. */
@Composable
private fun ExcludedVotes(
    ratings: List<IndividualRatingUi>,
    isClickable: Boolean,
    onInfoClick: () -> Unit,
) {
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    HorizontalDivider(color = mutedColor.copy(alpha = 0.2f))
    // The whole row opens the explanation, which keeps the touch target large without making the row tall.
    FlowRow(
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(EXCLUDED_VOTES_CORNER_RADIUS))
            .focusRing(RoundedCornerShape(12.dp)).clickable(
                enabled = isClickable,
                role = Role.Button,
                onClickLabel = stringResource(Res.string.player_ratings_invalid_info_title),
                onClick = onInfoClick,
            )
            .padding(DimensionsImplementation.spacing.spacingXS),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(Res.string.player_ratings_excluded_votes),
            style = MaterialTheme.typography.labelMedium,
            color = mutedColor,
            modifier = Modifier.padding(end = DimensionsImplementation.spacing.spacing3XS),
        )
        ratings.sortedByDescending { it.value }.forEach { rating ->
            Box(
                modifier =
                Modifier
                    .size(DimensionsImplementation.spacing.spacingM)
                    .background(mutedColor.copy(alpha = 0.08f), CircleShape)
                    .border(1.dp, mutedColor.copy(alpha = 0.2f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    rating.value.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = mutedColor.copy(alpha = 0.6f),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            modifier = Modifier.size(DimensionsImplementation.spacing.spacingM),
            tint = mutedColor.copy(alpha = 0.7f),
        )
    }
}

/** One bar for every rating from 1 to 10; the bar height is the number of votes. Only votes that count towards the average. */
@Composable
private fun VoteHistogram(ratings: List<IndividualRatingUi>) {
    if (ratings.isEmpty()) return
    val grouped = ratings.groupBy { it.value }
    val votesByValue = (MIN_RATING..MAX_RATING_VALUE).map { value -> value to grouped[value].orEmpty() }
    val maxVotes = votesByValue.maxOf { (_, votes) -> votes.size }
    val barAreaHeight = HISTOGRAM_BAR_AREA_HEIGHT
    val slotSpacing = DimensionsImplementation.spacing.spacing3XS

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        // Every rating gets a bar, so the distribution is always readable at a glance.
        val slotWidth = minOf(HISTOGRAM_MAX_SLOT_WIDTH, (maxWidth - slotSpacing * (votesByValue.size - 1)) / votesByValue.size)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(slotSpacing, Alignment.CenterHorizontally),
        ) {
            votesByValue.forEach { (value, votes) ->
                val color = ratingColor(value.toDouble())
                // Grows from 0 when the card appears and glides to the new height whenever a refresh brings other votes.
                val animatedFraction = remember { Animatable(0f) }
                val targetFraction = votes.size.toFloat() / maxVotes
                LaunchedEffect(targetFraction) {
                    animatedFraction.animateTo(targetFraction, tween(durationMillis = HISTOGRAM_ANIMATION_MS))
                }
                val barFraction = animatedFraction.value

                Column(
                    modifier = Modifier.width(slotWidth),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().height(barAreaHeight),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        if (votes.isNotEmpty()) {
                            Text(
                                votes.size.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(DimensionsImplementation.spacing.spacing4XS))
                        val barSpace = barAreaHeight - HISTOGRAM_COUNT_LABEL_HEIGHT
                        Column(
                            modifier = Modifier
                                .fillMaxWidth(0.62f)
                                .height(barSpace * barFraction)
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)),
                        ) {
                            Box(modifier = Modifier.fillMaxSize().background(color))
                        }
                    }
                    Text(
                        value.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (votes.isEmpty()) color.copy(alpha = 0.4f) else color,
                    )
                }
            }
        }
    }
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
private fun PreviewPlayerMatchSummaryCardAllRatings() = AppPreview {
    // Rating 1 once, rating 2 twice, ... rating 10 ten times.
    val ratings = (1..10).flatMap { value -> List(value) { IndividualRatingUi(value, true) } }
    PlayerMatchSummaryCard(
        matchDate = "Alle Bewertungen",
        matchAverage = ratings.sumOf { it.value }.toDouble() / ratings.size,
        onInfoClick = {},
        individualRatings = ratings,
    )
}

@ComponentPreviews
@Composable
private fun PreviewPlayerMatchSummaryCardOnlyExcludedVotes() = AppPreview {
    PlayerMatchSummaryCard(
        matchDate = "Nur nicht gewertete Stimmen",
        matchAverage = 0.0,
        onInfoClick = {},
        individualRatings = listOf(IndividualRatingUi(3, false), IndividualRatingUi(9, false)),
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
