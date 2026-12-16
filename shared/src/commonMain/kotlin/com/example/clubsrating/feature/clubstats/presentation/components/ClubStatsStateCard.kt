package com.example.clubsrating.feature.clubstats.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews

@Composable
internal fun ClubStatsStateCard(
    title: String,
    description: String,
    icon: ImageVector,
    actionLabel: String,
    onAction: () -> Unit,
    details: String? = null,
) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            AppStateHeader(title = title, description = description, icon = icon, compact = true)
            PrimaryButton(text = actionLabel, onClick = onAction, modifier = Modifier.fillMaxWidth())
            details?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun ClubStatsStateCardPreview() {
    AppPreview {
        ClubStatsStateCard(
            title = "Statistiken nicht verfuegbar",
            description = "Pruefe deine Verbindung oder versuche es gleich noch einmal.",
            icon = Icons.Outlined.CloudOff,
            actionLabel = "Erneut versuchen",
            onAction = {},
        )
    }
}
