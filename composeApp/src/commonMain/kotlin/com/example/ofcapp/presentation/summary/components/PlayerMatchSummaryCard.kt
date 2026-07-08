package com.example.ofcapp.presentation.summary.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.presentation.summary.details.IndividualRatingUi
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppColors.SoftGreen
import com.example.ofcapp.utils.AppColors.SoftOrange
import com.example.ofcapp.utils.AppColors.SoftRed
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.formatOneDecimal
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.player_ratings_individual_votes
import ofcapp.composeapp.generated.resources.player_ratings_match_average
import org.jetbrains.compose.resources.stringResource

@Composable
fun PlayerMatchSummaryCard(
    matchDate: String,
    matchAverage: Double,
    individualRatings: List<IndividualRatingUi>,
    onInfoClick: () -> Unit,
    isClickable: Boolean = true,
) {
    val matchColor =
        when {
            matchAverage >= 8.0 -> AppColors.PrimaryColor
            matchAverage >= 5.0 -> SoftOrange
            else -> SoftRed
        }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape = RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingS),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = DimensionsImplementation.spacing.spacing4XS,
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
                Spacer(Modifier.width(DimensionsImplementation.spacing.spacingXXS))
                Column {
                    Text(
                        matchDate,
                        style = AppTextStyles.titleMediumBold(),
                    )
                }
            }
            Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))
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
            Spacer(Modifier.height(DimensionsImplementation.spacing.spacingXXS))
            Text(
                stringResource(Res.string.player_ratings_individual_votes),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Start),
            )
            Spacer(Modifier.height(DimensionsImplementation.spacing.spacingXXS))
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
                            SoftOrange
                        } else {
                            SoftRed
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

@Preview
@Composable
private fun PreviewPlayerMatchSummaryCard() {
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
