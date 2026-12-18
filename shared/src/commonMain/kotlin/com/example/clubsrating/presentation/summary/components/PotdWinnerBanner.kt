package com.example.clubsrating.presentation.summary.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.player_ratings_vote_count
import clubsrating.composeapp.generated.resources.summary_potd_none
import clubsrating.composeapp.generated.resources.summary_potd_title
import com.example.clubsrating.components.AppGlassSurface
import com.example.clubsrating.components.appCardContainerColor
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.feature.poll.domain.model.PotdWinner
import com.example.clubsrating.utils.AppColors
import com.example.clubsrating.utils.LocalLiquidGlassEnabled
import com.example.clubsrating.utils.cardContainerColor
import com.example.clubsrating.utils.formatLocalDateTime
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

private const val GOLD_TINT = 0.14f

/**
 * The winner of the latest Player of the Day vote: a trophy in a golden circle, the name large and below it the number of votes
 * and the day. Without a winner the card stays quiet and neutral.
 */
@Composable
fun PotdWinnerBanner(winner: PotdWinner?) {
    val spacing = DimensionsImplementation.spacing
    val gold = AppColors.AccentAmber
    val hasWinner = winner != null
    val accent = if (hasWinner) gold else MaterialTheme.colorScheme.onSurfaceVariant
    AppGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        legacyContainerColor = if (hasWinner) lerp(cardContainerColor(), gold, GOLD_TINT) else cardContainerColor(),
        legacyBorder = BorderStroke(1.dp, if (hasWinner) gold.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant),
        glassContainerColor = if (hasWinner) lerp(appCardContainerColor(), gold, GOLD_TINT) else appCardContainerColor(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .padding(horizontal = spacing.spacingS, vertical = spacing.spacingS),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.spacingS),
        ) {
            Box(
                modifier = Modifier.size(TROPHY_CIRCLE_SIZE).background(accent.copy(alpha = if (hasWinner) 0.25f else 0.12f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(28.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.spacing4XS),
            ) {
                Text(
                    text = stringResource(Res.string.summary_potd_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (winner != null) {
                    Text(
                        text = winner.playerName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val votes = pluralStringResource(Res.plurals.player_ratings_vote_count, winner.voteCount, winner.voteCount)
                    val day = winner.awardedAtMs.takeIf { it > 0L }
                        ?.let { formatLocalDateTime(Instant.fromEpochMilliseconds(it)).substringBefore(' ') }
                    Text(
                        text = listOfNotNull(votes, day).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = stringResource(Res.string.summary_potd_none),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private val TROPHY_CIRCLE_SIZE = 52.dp

private val previewWinner =
    PotdWinner(
        playerName = "Alex",
        potdId = "123456",
        voteCount = 10,
        awardedAtMs = 1792454400000L,
    )

@ComponentPreviews
@Composable
private fun PotdWinnerBannerPreview() = AppPreview {
    PotdWinnerBanner(winner = previewWinner)
}

@ComponentPreviews
@Composable
private fun PotdWinnerBannerEdgeCasesPreview() = AppPreview {
    Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS)) {
        PotdWinnerBanner(winner = null)
        PotdWinnerBanner(winner = previewWinner.copy(playerName = "A player with a very long name that has to be cut", voteCount = 1))
        PotdWinnerBanner(winner = previewWinner.copy(awardedAtMs = 0L))
    }
}

@ComponentPreviews
@Composable
private fun PotdWinnerBannerGlassPreview() = AppPreview {
    CompositionLocalProvider(LocalLiquidGlassEnabled provides true) {
        PotdWinnerBanner(winner = previewWinner)
    }
}
