package com.example.ofcapp.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews

@Composable
fun AppStateHeader(
    title: String,
    description: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(
            horizontal = if (compact) 0.dp else 16.dp,
            vertical = if (compact) 8.dp else 24.dp,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 16.dp),
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 56.dp else 80.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.shapes.extraLarge),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(if (compact) 28.dp else 36.dp),
            )
        }
        Text(
            text = title,
            style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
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
