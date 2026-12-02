package com.example.ofcapp.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    AppGlassSurface(
        modifier = modifier,
    ) { content() }
}

@Composable
fun Modifier.appCardSurface(): Modifier {
    val shape = MaterialTheme.shapes.medium
    return appGlassBackground(shape)
        .border(1.dp, appGlassPalette().containerColor, shape)
}

@ComponentPreviews
@Composable
private fun AppCardPreview() {
    AppPreview {
        AppCard { Text("Example United", modifier = Modifier.padding(20.dp), style = MaterialTheme.typography.titleMedium) }
    }
}
