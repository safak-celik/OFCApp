package com.example.clubsrating.presentation.summary.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.summary_potd_none
import clubsrating.composeapp.generated.resources.summary_potd_title
import com.example.clubsrating.components.AppGlassSurface
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.dimensions.HorizontalSpacerXXS
import com.example.clubsrating.dimensions.VerticalSpacer3XS
import com.example.clubsrating.feature.poll.domain.model.PotdWinner
import com.example.clubsrating.utils.AppColors
import com.example.clubsrating.utils.AppTextStyles
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import org.jetbrains.compose.resources.stringResource

@Composable
fun PotdWinnerBanner(winner: PotdWinner?) {
    AppGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingS),
        legacyContainerColor = AppColors.PrimaryColor.copy(alpha = 0.12f),
        legacyBorder = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        ),
    ) {
        Column(
            modifier =
            Modifier.fillMaxWidth().padding(
                horizontal = DimensionsImplementation.spacing.spacingS,
                vertical = DimensionsImplementation.spacing.spacingXS,
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = AppColors.AccentAmber,
                )
                HorizontalSpacerXXS()
                Text(
                    text = stringResource(Res.string.summary_potd_title),
                    style = AppTextStyles.titleLargeSemiBold(),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            VerticalSpacer3XS()
            Text(
                text = winner?.playerName ?: stringResource(Res.string.summary_potd_none),
                style = AppTextStyles.titleMediumBold(),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@ComponentPreviews
@Composable
private fun PotdWinnerBannerPreview() = AppPreview {
    val winner =
        PotdWinner(
            playerName = "Alex",
            potdId = "123456",
            voteCount = 10,
            awardedAtMs = 1792454400000L,
        )
    PotdWinnerBanner(winner = winner)
}
