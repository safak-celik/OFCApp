package com.example.clubsrating.components.buttons

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.utils.LocalLiquidGlassEnabled
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews

@Composable
fun AppFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    pulsing: Boolean = false,
    content: @Composable () -> Unit,
) {
    val style = appDesignStyle()
    val shape = style.floatingActionButtonShape
    val colors = MaterialTheme.colorScheme
    val containerColor = if (highlighted) colors.primary else style.floatingActionButtonContainerColor
    val contentColor = if (highlighted) colors.onPrimary else style.floatingActionButtonContentColor
    val borderColor = if (highlighted) style.primaryButtonBorderColor ?: Color.Transparent else style.floatingActionButtonBorderColor
    val glossBrush = if (highlighted) style.primaryButtonGlossBrush else style.glossBrush

    FloatingActionButton(
        onClick = onClick,
        modifier = modifier
            .then(if (pulsing) Modifier.pulseRing(shape, colors.primary) else Modifier)
            .border(1.dp, borderColor, shape).focusRing(shape),
        shape = shape,
        containerColor = containerColor,
        contentColor = contentColor,
    ) {
        Box(
            modifier = Modifier.size(56.dp).drawBehind { glossBrush?.let { drawRect(it) } },
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@ComponentPreviews
@Composable
private fun AppFloatingActionButtonHighlightedPreview() {
    AppPreview {
        AppFloatingActionButton(onClick = {}, highlighted = true) {
            Icon(Icons.Rounded.Add, contentDescription = null)
        }
    }
}

@ComponentPreviews
@Composable
private fun AppFloatingActionButtonHighlightedGlassPreview() {
    AppPreview {
        CompositionLocalProvider(LocalLiquidGlassEnabled provides true) {
            AppFloatingActionButton(onClick = {}, highlighted = true) {
                Icon(Icons.Rounded.Add, contentDescription = null)
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun AppFloatingActionButtonPreview() {
    AppPreview {
        AppFloatingActionButton(onClick = {}) {
            Icon(Icons.Rounded.Add, contentDescription = null)
        }
    }
}
