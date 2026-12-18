package com.example.clubsrating.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.summary_ratings_label
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.dimensions.HorizontalSpacerXS
import com.example.clubsrating.dimensions.VerticalSpacer3XS
import com.example.clubsrating.dimensions.VerticalSpacerXS
import com.example.clubsrating.feature.poll.domain.model.PlayerSummary
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import com.example.clubsrating.utils.ratingColor
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private val PLACE_BADGE_SIZE = 32.dp
private const val MAX_RATING = 10

@Composable
fun PlayerSummaryBar(
    summary: PlayerSummary,
    place: Int,
    isHighlighted: Boolean = false,
    onClick: () -> Unit,
) {
    val isPreview = LocalInspectionMode.current
    var hasAnimatedOnce by rememberSaveable(summary.playerName) { mutableStateOf(isPreview) }

    val normalizedAverage =
        (summary.averageRating / MAX_RATING)
            .coerceIn(0.0, 1.0)
            .toFloat()

    val animatedBarProgress by animateFloatAsState(
        targetValue = if (hasAnimatedOnce) normalizedAverage else 0f,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "playerSummaryBarFill",
    )

    LaunchedEffect(summary.playerName) { hasAnimatedOnce = true }

    val ratingTint = ratingColor(summary.averageRating)

    // Counts to the new average when a result arrives, together with the bar.
    val animatedAverage by animateFloatAsState(
        targetValue = summary.averageRating.toFloat(),
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "playerSummaryAverage",
    )
    val averageLabel = ((animatedAverage * 10f).roundToInt() / 10.0)
    val style = appDesignStyle()

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().focusRing(MaterialTheme.shapes.medium),
        shape = MaterialTheme.shapes.medium,
        color = if (isHighlighted) style.highlightedSummaryContainerColor else style.summaryContainerColor,
        border = if (isHighlighted) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(width = 1.dp, color = style.borderColor)
        },
    ) {
        Column(
            modifier = Modifier
                .drawBehind { drawRect(brush = style.glossBrush) }
                .padding(DimensionsImplementation.spacing.spacingS),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                RankBadge(rank = place, size = PLACE_BADGE_SIZE)
                HorizontalSpacerXS()
                Text(
                    text = summary.playerName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).align(Alignment.CenterVertically),
                )

                // Bewertung groß hervorheben
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$averageLabel",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = ratingTint,
                    )
                    VerticalSpacer3XS()
                    Text(
                        text = stringResource(Res.string.summary_ratings_label, summary.totalRatingCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            VerticalSpacerXS()

            // Moderne Progress Bar
            Box(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .height(DimensionsImplementation.spacing.spacingXS)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            ) {
                // Der eigentliche Fortschritt mit Gradient (ursprüngliche harte Farben)
                Box(
                    modifier =
                    Modifier
                        .fillMaxWidth(animatedBarProgress)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            brush =
                            Brush.linearGradient(
                                colors =
                                listOf(
                                    ratingTint,
                                    ratingTint.copy(alpha = 0.6f),
                                ),
                            ),
                        ),
                )
            }
        }
    }
}

@ComponentPreviews
@Composable
fun PlayerSummaryBarPreview() {
    val sampleSummary =
        PlayerSummary(
            playerName = "Alex",
            averageRating = 7.3,
            ratingCount = 15,
        )
    AppPreview { PlayerSummaryBar(summary = sampleSummary, isHighlighted = true, onClick = {}, place = 1) }
}

@ComponentPreviews
@Composable
private fun PlayerSummaryBarRankingPreview() {
    AppPreview {
        Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS)) {
            listOf(9.1, 8.0, 7.95, 5.2, 3.8).forEachIndexed { index, average ->
                PlayerSummaryBar(
                    summary = PlayerSummary(playerName = "Player ${index + 1}", averageRating = average, ratingCount = 12),
                    place = index + 1,
                    isHighlighted = index == 1,
                    onClick = {},
                )
            }
        }
    }
}
