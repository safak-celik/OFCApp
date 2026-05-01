package com.example.ofcapp.components.icon

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

@Composable
fun Icon(
    icon: DrawableResource,
    modifier: Modifier = Modifier,
    tintColor: Color? = null,
    contentScale: ContentScale = ContentScale.Inside,
) {
    Box(
        modifier = modifier.paint(
            painter = painterResource(icon),
            contentScale = contentScale,
            colorFilter = tintColor?.let { ColorFilter.tint(tintColor) },
        )
    )
}
