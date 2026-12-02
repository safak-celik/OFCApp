package com.example.ofcapp.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.domain.model.poll.PlayerSummary
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.cardContainerColor
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.summary_ratings_label
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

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

    // Theme-abhängige Farben für UI-Text und Rahmen
    val barColor =
        when {
            summary.averageRating < 5.0 -> AppColors.ErrorColor // Sanftes Rot
            summary.averageRating < 7.9 -> AppColors.WarningColor // Sanftes Orange (themendynamisch)
            else -> AppColors.PrimaryColor // Sanftes Grün
        }

    // Ursprüngliche harte Farben für die Progress Bar (nicht gethemed)
    val progressBarColor =
        when {
            summary.averageRating < 5.0 -> AppColors.ErrorColor // Festes Rot
            summary.averageRating < 7.9 -> AppColors.WarningColor // Festes Orange
            else -> AppColors.PrimaryColor // Primary Color
        }

    val averageLabel = ((summary.averageRating * 10.0).roundToInt() / 10.0)
    val glass = appGlassPalette()

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = when {
            glass.isEnabled -> glass.containerColor
            isHighlighted -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> cardContainerColor()
        },
        border = if (isHighlighted) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(width = 1.dp, color = glass.borderColor)
        },
    ) {
        Column(
            modifier = Modifier
                .then(if (glass.isEnabled) Modifier.drawBehind { drawRect(brush = glass.glossBrush) } else Modifier)
                .padding(DimensionsImplementation.spacing.spacingS),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                // Platzierung mit Badge-Look
                Text(
                    text = "#$place",
                    style = MaterialTheme.typography.titleMedium,
                    color = progressBarColor,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .background(barColor.copy(alpha = 0.1f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
                Spacer(modifier = Modifier.width(DimensionsImplementation.spacing.spacingXXS))
                Text(
                    text = summary.playerName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )

                // Bewertung groß hervorheben
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$averageLabel",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = progressBarColor,
                    )
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacing3XS))
                    Text(
                        text = stringResource(Res.string.summary_ratings_label, summary.totalRatingCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))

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
                                    progressBarColor,
                                    progressBarColor.copy(alpha = 0.6f),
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
