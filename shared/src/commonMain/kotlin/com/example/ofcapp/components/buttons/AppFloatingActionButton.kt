package com.example.ofcapp.components.buttons

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.appGlassPalette
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews

@Composable
fun AppFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val glass = appGlassPalette()
    val shape = MaterialTheme.shapes.large

    if (glass.isEnabled) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = glass.containerColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, glass.containerColor),
            shadowElevation = 6.dp,
            tonalElevation = 0.dp,
        ) {
            Box(
                modifier = Modifier.size(56.dp).drawBehind { drawRect(glass.glossBrush) },
                contentAlignment = Alignment.Center,
            ) {
                content()
            }
        }
    } else {
        FloatingActionButton(
            modifier = modifier,
            onClick = onClick,
            content = content,
        )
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
