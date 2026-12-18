package com.example.clubsrating.components

import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

private const val SKELETON_BASE_ALPHA = 0.08f
private const val SKELETON_SHIMMER_ALPHA = 0.10f
private const val SKELETON_SHIMMER_MILLIS = 1_400

/** Base colour of the placeholder blocks; the moving highlight is drawn by [SkeletonBlock]. */
@Composable
fun rememberSkeletonColor(): Color = MaterialTheme.colorScheme.onSurface.copy(alpha = SKELETON_BASE_ALPHA)

/**
 * One block standing in for a line of text or a button while content loads. A soft highlight sweeps across it; all blocks
 * of a skeleton use the same timing, so they shimmer together.
 */
@Composable
fun SkeletonBlock(
    color: Color,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(SKELETON_SHIMMER_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "skeletonShimmer",
    )
    val highlight = MaterialTheme.colorScheme.onSurface.copy(alpha = SKELETON_SHIMMER_ALPHA)
    Box(
        modifier
            .clip(MaterialTheme.shapes.small)
            .background(color)
            .drawWithContent {
                drawContent()
                val width = size.width
                // The highlight starts left of the block and ends right of it, so it leaves cleanly before the next pass.
                val start = -width + (width * 2f) * progress
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, highlight, Color.Transparent),
                        startX = start,
                        endX = start + width,
                    ),
                )
            },
    )
}
