package com.example.clubsrating.components.buttons

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp

private const val CYCLE_MS = 2000
private const val EXPAND_MS = 1400
private const val START_ALPHA = 0.45f

/** A ring in [shape] that grows out from behind the element and fades, followed by a short pause. */
internal fun Modifier.pulseRing(
    shape: Shape,
    color: Color,
): Modifier = composed {
    val progress by rememberInfiniteTransition(label = "PulseRing").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = CYCLE_MS
                0f at 0 using FastOutSlowInEasing
                1f at EXPAND_MS
            },
            repeatMode = RepeatMode.Restart,
        ),
        label = "PulseRingProgress",
    )
    drawBehind {
        val spread = 14.dp.toPx() * progress
        val ringSize = size.copy(width = size.width + 2 * spread, height = size.height + 2 * spread)
        translate(left = -spread, top = -spread) {
            drawOutline(
                outline = shape.createOutline(ringSize, layoutDirection, this),
                color = color,
                alpha = START_ALPHA * (1f - progress),
            )
        }
    }
}
