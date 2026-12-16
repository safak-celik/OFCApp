package com.example.clubsrating.components.buttons

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.unit.dp
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews

@Composable
fun AppFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val style = appDesignStyle()
    val shape = style.floatingActionButtonShape

    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.border(1.dp, style.floatingActionButtonBorderColor, shape),
        shape = shape,
        containerColor = style.floatingActionButtonContainerColor,
        contentColor = style.floatingActionButtonContentColor,
    ) {
        Box(
            modifier = Modifier.size(56.dp).drawBehind { drawRect(style.glossBrush) },
            contentAlignment = Alignment.Center,
        ) {
            content()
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
