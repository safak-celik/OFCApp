package com.example.ofcapp.screens.availability.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.screens.availability.formatScheduledTimeForDisplay
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.availability_no_pending_votes
import ofcapp.composeapp.generated.resources.availability_no_players
import ofcapp.composeapp.generated.resources.availability_pending_players
import ofcapp.composeapp.generated.resources.availability_results
import ofcapp.composeapp.generated.resources.availability_yes_players
import org.jetbrains.compose.resources.stringResource

private val AvailabilityAcceptedColor = AppColors.PrimaryGreenDark
private val AvailabilityDeclinedColor = AppColors.ErrorRedDark
private val AvailabilityPendingColor = Color.Gray.copy(alpha = 0.7f)

@Composable
fun ResultCard(
    yesPlayers: List<String>,
    noPlayers: List<String>,
    notVotedPlayers: List<String>,
    time: String,
) {
    val displayTime = remember(time) { formatScheduledTimeForDisplay(time) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape = RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingS),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = DimensionsImplementation.spacing.spacing4XS,
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(DimensionsImplementation.spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            Text(
                text = stringResource(Res.string.availability_results, displayTime),
                style = AppTextStyles.titleMediumBold(),
            )
            if (yesPlayers.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
                ) {
                    Text(
                        text = stringResource(Res.string.availability_yes_players),
                        style = AppTextStyles.titleSmallSemiBold(),
                    )
                    Text(
                        text = "(${yesPlayers.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = AvailabilityAcceptedColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                PlayerNameList(
                    playerNames = yesPlayers,
                    textColor = AvailabilityAcceptedColor,
                )
            }
            if (noPlayers.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
                ) {
                    Text(
                        text = stringResource(Res.string.availability_no_players),
                        style = AppTextStyles.titleSmallSemiBold(),
                    )
                    Text(
                        text = "(${noPlayers.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = AvailabilityDeclinedColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                PlayerNameList(
                    playerNames = noPlayers,
                    textColor = AvailabilityDeclinedColor,
                )
            }
            Text(
                text = stringResource(Res.string.availability_pending_players),
                style = AppTextStyles.titleSmallSemiBold(),
                color = AvailabilityPendingColor,
            )
            if (notVotedPlayers.isEmpty()) {
                Text(
                    text = stringResource(Res.string.availability_no_pending_votes),
                    style = MaterialTheme.typography.bodySmall,
                    color = AvailabilityPendingColor,
                )
            } else {
                PlayerNameList(
                    playerNames = notVotedPlayers,
                    textColor = AvailabilityPendingColor,
                )
            }
        }
    }
}

@Preview
@Composable
private fun ResultCardPreview() {
    ResultCard(
        yesPlayers = listOf("Spieler1", "Spieler 2", "Spieler3"),
        noPlayers = listOf("Spieler6", "Spieler7"),
        notVotedPlayers = listOf("Spieler4", "Spieler5"),
        time = "18 Uhr",
    )
}
