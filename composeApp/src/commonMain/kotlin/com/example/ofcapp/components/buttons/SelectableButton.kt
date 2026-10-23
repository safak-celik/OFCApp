package com.example.ofcapp.components.buttons

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews

@Composable
fun SelectableButton(
    isSelected: Boolean,
    text: String,
    onSelected: () -> Unit,
    enabled: Boolean = true,
) {
    val background by animateColorAsState(
        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
        label = "FilterBackground",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier =
        Modifier
            .alpha(if (enabled) 1f else 0.38f)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .border(
                width = 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(12.dp),
            )
            .selectable(selected = isSelected, enabled = enabled, role = Role.RadioButton, onClick = onSelected)
            .padding(vertical = 8.dp),
    ) {
        Text(
            modifier = Modifier.padding(horizontal = DimensionsImplementation.spacing.spacingXS),
            text = text,
            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@ComponentPreviews
@Composable
private fun SelectableButtonSelectedPreview() {
    AppPreview { SelectableButton(isSelected = true, text = "Ausgewählt", onSelected = {}) }
}

@ComponentPreviews
@Composable
private fun SelectableButtonUnselectedPreview() {
    AppPreview { SelectableButton(isSelected = false, text = "Nicht ausgewählt", onSelected = {}) }
}
