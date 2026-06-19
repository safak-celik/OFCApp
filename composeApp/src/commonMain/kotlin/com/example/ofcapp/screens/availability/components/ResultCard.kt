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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.availability_no_pending_votes
import ofcapp.composeapp.generated.resources.availability_no_players
import ofcapp.composeapp.generated.resources.availability_pending_players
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
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingM),
    ) {
        if (yesPlayers.isNotEmpty()) {
            PlayerCategoryCard(
                title = stringResource(Res.string.availability_yes_players),
                titleColor = MaterialTheme.colorScheme.onSurface,
                count = yesPlayers.size,
                countColor = AvailabilityAcceptedColor,
            ) {
                PlayerNameList(
                    playerNames = yesPlayers,
                    textColor = AvailabilityAcceptedColor,
                )
            }
        }

        if (noPlayers.isNotEmpty()) {
            PlayerCategoryCard(
                title = stringResource(Res.string.availability_no_players),
                titleColor = MaterialTheme.colorScheme.onSurface,
                count = noPlayers.size,
                countColor = AvailabilityDeclinedColor,
            ) {
                PlayerNameList(
                    playerNames = noPlayers,
                    textColor = AvailabilityDeclinedColor,
                )
            }
        }

        PlayerCategoryCard(
            title = stringResource(Res.string.availability_pending_players),
            titleColor = AvailabilityPendingColor,
        ) {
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

@Composable
private fun PlayerCategoryCard(
    title: String,
    titleColor: Color,
    count: Int? = null,
    countColor: Color = titleColor,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
        ) {
            Text(
                text = title,
                style = AppTextStyles.titleMedium(),
                color = titleColor,
            )
            if (count != null) {
                Text(
                    text = "($count)",
                    style = AppTextStyles.titleMedium(),
                    color = countColor,
                )
            }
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
                modifier = Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingS),
            ) {
                content()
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
    )
}
