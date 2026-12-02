package com.example.ofcapp.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.ofcapp.utils.cardContainerColor
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews

@Composable
fun PlayerSelectionCard(
    playerName: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    singleSelection: Boolean = false,
    enabled: Boolean = true,
) {
    val glass = appGlassPalette()
    val background by animateColorAsState(
        when {
            isSelected && glass.isEnabled ->
                lerp(glass.containerColor, MaterialTheme.colorScheme.primary, 0.14f)
            isSelected -> MaterialTheme.colorScheme.surfaceContainerHighest
            glass.isEnabled -> glass.containerColor
            else -> cardContainerColor()
        },
        label = "PlayerSelectionBackground",
    )
    val border by animateColorAsState(
        if (glass.isEnabled) background else if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        label = "PlayerSelectionBorder",
    )
    Surface(
        modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.38f),
        shape = MaterialTheme.shapes.medium,
        color = background,
        border = BorderStroke(1.dp, border),
        shadowElevation = if (glass.isEnabled) 2.dp else 0.dp,
    ) {
        Row(
            modifier = Modifier
                .drawBehind {
                    if (glass.isEnabled) drawRect(glass.glossBrush)
                }
                .then(
                    if (singleSelection) {
                        Modifier.selectable(selected = isSelected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
                    } else {
                        Modifier.toggleable(value = isSelected, enabled = enabled, role = Role.Checkbox, onValueChange = { onClick() })
                    },
                )
                .defaultMinSize(minHeight = 64.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = playerName,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (singleSelection) {
                RadioButton(selected = isSelected, onClick = null, enabled = enabled)
            } else {
                Checkbox(checked = isSelected, onCheckedChange = null, enabled = enabled)
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun PlayerSelectionCardPreview() {
    AppPreview {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PlayerSelectionCard("Alex", isSelected = true, onClick = {})
            PlayerSelectionCard("Sam", isSelected = false, onClick = {})
            PlayerSelectionCard("Jordan", isSelected = true, onClick = {}, singleSelection = true)
        }
    }
}
