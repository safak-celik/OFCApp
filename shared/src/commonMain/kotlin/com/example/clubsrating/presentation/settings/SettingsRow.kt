package com.example.clubsrating.presentation.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.dimensions.VerticalSpacer2XS
import com.example.clubsrating.utils.LocalLiquidGlassEnabled
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews

/** One compact entry of a [SettingsGroup]: a title, an optional short subtitle and a chevron. */
internal class SettingsRowItem(
    val title: String,
    val onClick: () -> Unit,
    val subtitle: String? = null,
    val titleColor: Color? = null,
    val modifier: Modifier = Modifier,
)

/** Related entries in one card, separated by dividers. Much lower than one card per entry. */
@Composable
internal fun SettingsGroup(rows: List<SettingsRowItem>) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            rows.forEachIndexed { index, row ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = DimensionsImplementation.spacing.spacingS),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
                SettingsRow(row)
            }
        }
    }
}

@Composable
private fun SettingsRow(row: SettingsRowItem) {
    Row(
        modifier = row.modifier
            .fillMaxWidth()
            .focusRing(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button) { row.onClick() }
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f).padding(end = DimensionsImplementation.spacing.spacingS)) {
            Text(
                text = row.title,
                style = MaterialTheme.typography.titleMedium,
                color = row.titleColor ?: MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
            )
            row.subtitle?.let {
                VerticalSpacer2XS()
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@ComponentPreviews
@Composable
private fun SettingsGroupPreview() {
    AppPreview { SettingsGroup(previewRows()) }
}

@ComponentPreviews
@Composable
private fun SettingsGroupGlassPreview() {
    AppPreview {
        CompositionLocalProvider(LocalLiquidGlassEnabled provides true) { SettingsGroup(previewRows()) }
    }
}

@ComponentPreviews
@Composable
private fun SettingsGroupSingleRowPreview() {
    AppPreview {
        SettingsGroup(
            listOf(
                SettingsRowItem(title = "Mannschaft löschen", subtitle = "Löscht die Mannschaft endgültig.", onClick = {
                }, titleColor = MaterialTheme.colorScheme.error),
            ),
        )
    }
}

@Composable
private fun previewRows() = listOf(
    SettingsRowItem(title = "Kontoverwaltung", subtitle = "Angemeldet als spieler@example.com", onClick = {}),
    SettingsRowItem(title = "Mannschaft", subtitle = "Mitglieder, Einladungen und Mannschaft verlassen.", onClick = {}),
    SettingsRowItem(title = "Darstellung", onClick = {}),
)
