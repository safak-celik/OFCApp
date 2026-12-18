package com.example.clubsrating.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews

@Composable
fun PlayerSelectionCard(
    playerName: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    singleSelection: Boolean = false,
    enabled: Boolean = true,
    /** Shows a dot next to the name telling whether the player has an account; null shows no dot. */
    isRegistered: Boolean? = null,
) {
    val style = appDesignStyle()
    val background by animateColorAsState(
        if (isSelected) style.selectionCardSelectedColor else style.containerColor,
        label = "PlayerSelectionBackground",
    )
    val border by animateColorAsState(
        if (isSelected) style.selectionCardSelectedBorderColor else style.selectionCardBorderColor,
        label = "PlayerSelectionBorder",
    )
    Surface(
        modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.38f),
        shape = MaterialTheme.shapes.medium,
        color = background,
        border = BorderStroke(1.dp, border),
        shadowElevation = style.selectionCardShadowElevation,
    ) {
        Row(
            modifier = Modifier
                .drawBehind { drawRect(style.glossBrush) }
                .then(
                    if (singleSelection) {
                        Modifier.focusRing(
                            RoundedCornerShape(12.dp),
                        ).selectable(selected = isSelected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
                    } else {
                        Modifier.focusRing(
                            RoundedCornerShape(12.dp),
                        ).toggleable(value = isSelected, enabled = enabled, role = Role.Checkbox, onValueChange = {
                            onClick()
                        })
                    },
                )
                .defaultMinSize(minHeight = 64.dp)
                .padding(horizontal = DimensionsImplementation.spacing.spacingS, vertical = DimensionsImplementation.spacing.spacingXS),
            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = playerName,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                isRegistered?.let { RegistrationDot(it) }
            }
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
        Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS)) {
            PlayerSelectionCard("Alex", isSelected = true, onClick = {})
            PlayerSelectionCard("Sam", isSelected = false, onClick = {})
            PlayerSelectionCard("Jordan", isSelected = true, onClick = {}, singleSelection = true)
            PlayerSelectionCard("Taylor", isSelected = true, onClick = {}, isRegistered = true)
            PlayerSelectionCard("Casey", isSelected = false, onClick = {}, isRegistered = false)
        }
    }
}
