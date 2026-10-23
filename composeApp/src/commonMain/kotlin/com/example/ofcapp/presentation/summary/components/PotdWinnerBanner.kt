package com.example.ofcapp.presentation.summary.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.domain.model.potd.PotdWinner
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.summary_potd_none
import ofcapp.composeapp.generated.resources.summary_potd_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun PotdWinnerBanner(winner: PotdWinner?) {
    Surface(
        modifier =
        Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                shape = RoundedCornerShape(16.dp),
            ),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingS),
        color = AppColors.PrimaryColor.copy(alpha = 0.12f),
    ) {
        Column(
            modifier =
            Modifier.padding(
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
                Spacer(modifier = Modifier.padding(horizontal = DimensionsImplementation.spacing.spacing3XS))
                Text(
                    text = stringResource(Res.string.summary_potd_title),
                    style = AppTextStyles.titleLargeSemiBold(),
                    color = AppColors.PrimaryColor,
                )
            }
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacing3XS))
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
