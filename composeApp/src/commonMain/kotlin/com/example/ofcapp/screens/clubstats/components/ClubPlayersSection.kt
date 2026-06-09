package com.example.ofcapp.screens.clubstats.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_stats_players_empty
import ofcapp.composeapp.generated.resources.club_stats_players_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun ClubPlayersSection(
    players: List<String>,
    onPlayerSelected: (String) -> Unit,
    showSectionTitle: Boolean = true,
) {
    if (showSectionTitle) {
        Text(
            modifier = Modifier.fillMaxWidth().padding(start = DimensionsImplementation.spacing.spacingXS),
            textAlign = TextAlign.Start,
            text = stringResource(Res.string.club_stats_players_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }

    if (players.isEmpty()) {
        Text(
            text = stringResource(Res.string.club_stats_players_empty),
            style = MaterialTheme.typography.bodyMedium,
        )
        return
    }

    Surface(
        modifier = Modifier.fillMaxWidth()
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape = RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingS),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = DimensionsImplementation.spacing.spacing4XS,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
        ) {
            players.forEachIndexed { index, playerName ->
                Row(
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable { onPlayerSelected(playerName) }
                        .padding(all = DimensionsImplementation.spacing.spacingS),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        modifier = Modifier.weight(1f).padding(end = DimensionsImplementation.spacing.spacingS),
                        text = playerName,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }

                if (index < players.lastIndex) {
                    HorizontalDivider()
                }
            }
        }
    }
}

@Preview
@Composable
private fun ClubPlayersSectionPreview() {
    ClubPlayersSection(
        showSectionTitle = true,
        players = listOf("Player 1", "Player 2", "Player 3"),
        onPlayerSelected = {},
    )
}
