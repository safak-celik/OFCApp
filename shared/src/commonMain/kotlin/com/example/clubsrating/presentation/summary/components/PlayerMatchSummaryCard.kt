package com.example.clubsrating.presentation.summary.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.player_ratings_individual_votes
import clubsrating.composeapp.generated.resources.player_ratings_match_average
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.dimensions.HorizontalSpacerXXS
import com.example.clubsrating.dimensions.VerticalSpacerS
import com.example.clubsrating.dimensions.VerticalSpacerXXS
import com.example.clubsrating.presentation.summary.details.IndividualRatingUi
import com.example.clubsrating.utils.AppColors
import com.example.clubsrating.utils.AppTextStyles
import com.example.clubsrating.utils.formatOneDecimal
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import org.jetbrains.compose.resources.stringResource

@Composable
fun PlayerMatchSummaryCard(
    matchDate: String,
    matchAverage: Double,
    individualRatings: List<IndividualRatingUi>,
    onInfoClick: () -> Unit,
    isClickable: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val matchColor =
        when {
            matchAverage >= 8.0 -> AppColors.PrimaryColor
            matchAverage >= 5.0 -> AppColors.WarningColor
            else -> AppColors.ErrorColor
        }

    AppCard(
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Default.SportsSoccer,
                    null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(DimensionsImplementation.spacing.spacingS),
                )
                HorizontalSpacerXXS()
                Column {
                    Text(
                        matchDate,
                        style = AppTextStyles.titleMediumBold(),
                    )
                }
            }
            VerticalSpacerS()
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            VerticalSpacerS()
            Text(
                stringResource(Res.string.player_ratings_match_average),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.1.sp,
            )
            Text(
                formatOneDecimal(matchAverage),
                style = AppTextStyles.displaySmallBlack(),
                color = matchColor,
            )
            VerticalSpacerXXS()
            Text(
                stringResource(Res.string.player_ratings_individual_votes),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Start),
            )
            VerticalSpacerXXS()
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
            ) {
                val sortedRatings = individualRatings.sortedByDescending { it.value }
                val hasInvalidRating = sortedRatings.any { !it.isValid }

                sortedRatings.forEach { rating ->
                    val baseColor =
                        if (rating.value >= 8) {
                            AppColors.PrimaryColor
                        } else if (rating.value >= 5) {
                            AppColors.WarningColor
                        } else {
                            AppColors.ErrorColor
                        }
                    val chipColor = if (rating.isValid) baseColor else MaterialTheme.colorScheme.onSurfaceVariant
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
                if (hasInvalidRating) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        modifier =
                        Modifier
                            .size(DimensionsImplementation.spacing.spacingL)
                            .clip(CircleShape)
                            .clickable(
                                enabled = isClickable,
                                onClick = onInfoClick,
                            ),
                        tint = Color.Gray.copy(alpha = 0.5f),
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
