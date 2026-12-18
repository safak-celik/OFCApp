package com.example.clubsrating.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews

@Composable
fun AppStateHeader(
    title: String?,
    description: String,
    icon: ImageVector,
    /** Fill behind the icon in both designs; null keeps each design's default. */
    iconBackgroundColor: Color? = null,
    iconColor: Color = MaterialTheme.colorScheme.primary,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(
            horizontal = if (compact) 0.dp else DimensionsImplementation.spacing.spacingS,
            vertical = if (compact) DimensionsImplementation.spacing.spacingXXS else DimensionsImplementation.spacing.spacingM,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(
            if (compact) DimensionsImplementation.spacing.spacingXS else DimensionsImplementation.spacing.spacingS,
        ),
    ) {
        AppGlassSurface(
            modifier = Modifier.size(if (compact) 56.dp else 80.dp),
            shape = MaterialTheme.shapes.extraLarge,
            shadowElevation = 2.dp,
            legacyContainerColor = iconBackgroundColor ?: MaterialTheme.colorScheme.surfaceContainerHighest,
            glassContainerColor = iconBackgroundColor,
            legacyBorder = null,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.align(Alignment.Center).size(if (compact) 28.dp else 36.dp),
            )
        }
        if (title != null) {
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                color = titleColor,
                style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )
        }
        Text(
            text = description,
            style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@ComponentPreviews
@Composable
private fun AppStateHeaderPreview() {
    AppPreview { AppStateHeader("Dein Team", "Bewertungen, Termine und Statistiken auf einen Blick.", Icons.Outlined.Info) }
}

@ComponentPreviews
@Composable
private fun CompactAppStateHeaderPreview() {
    AppPreview { AppStateHeader("Noch keine Spiele", "Neue Ergebnisse erscheinen nach dem naechsten Spiel.", Icons.Outlined.Info, compact = true) }
}
