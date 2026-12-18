package com.example.clubsrating.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.settings_experimental_liquid_glass_description
import clubsrating.composeapp.generated.resources.settings_experimental_liquid_glass_title
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource

@Composable
fun ExperimentalSettingsScreen(
    isLiquidGlassEnabled: Boolean,
    onLiquidGlassEnabledChanged: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(vertical = DimensionsImplementation.spacing.spacingS),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
    ) {
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                // The row is the switch for screen readers; title and description are its name.
                modifier = Modifier
                    .focusRing(
                        RoundedCornerShape(12.dp),
                    ).toggleable(value = isLiquidGlassEnabled, role = Role.Switch, onValueChange = onLiquidGlassEnabledChanged)
                    .padding(DimensionsImplementation.spacing.spacingS),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                ) {
                    Text(
                        text = stringResource(Res.string.settings_experimental_liquid_glass_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = stringResource(Res.string.settings_experimental_liquid_glass_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = isLiquidGlassEnabled,
                    onCheckedChange = null,
                )
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun ExperimentalSettingsScreenPreview() {
    AppPreview {
        ExperimentalSettingsScreen(
            isLiquidGlassEnabled = true,
            onLiquidGlassEnabledChanged = {},
        )
    }
}
