package com.example.clubsrating.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/** Slowly pulsing placeholder colour; one instance per skeleton so all its blocks pulse together. */
@Composable
fun rememberSkeletonColor(): Color {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.16f,
        animationSpec = infiniteRepeatable(tween(1_100), RepeatMode.Reverse),
        label = "skeletonPulse",
    )
    return MaterialTheme.colorScheme.onSurface.copy(alpha = alpha)
}

/** One grey block standing in for a line of text or a button while content loads. */
@Composable
fun SkeletonBlock(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(modifier.background(color, MaterialTheme.shapes.small))
}
