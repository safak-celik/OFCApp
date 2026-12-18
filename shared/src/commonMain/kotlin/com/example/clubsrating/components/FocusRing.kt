package com.example.clubsrating.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.unit.dp
import com.example.clubsrating.utils.AppColors
import com.example.clubsrating.utils.isAppInDarkTheme

private val FOCUS_RING_WIDTH = 3.dp
private val FOCUS_RING_GAP_WIDTH = 1.5.dp

/**
 * Draws a strong blue ring inside the element while it has keyboard (or switch/D-pad) focus, so people who do not use touch can see
 * where they are. A thin line in the surface color sits next to the blue, so the ring stays visible on filled buttons of any color.
 * Touch does not focus clickable elements, so touch users never see it.
 *
 * Place it directly before the `clickable`/`selectable` it belongs to: it reports the focus of the next focus target in the chain.
 */
@Composable
internal fun Modifier.focusRing(shape: Shape = RoundedCornerShape(12.dp)): Modifier {
    var focused by remember { mutableStateOf(false) }
    val color = if (isAppInDarkTheme()) AppColors.FocusRingDark else AppColors.FocusRingLight
    val gapColor = MaterialTheme.colorScheme.surface
    return this
        .onFocusChanged { focused = it.isFocused }
        .drawWithContent {
            drawContent()
            if (focused) {
                val width = FOCUS_RING_WIDTH.toPx()
                val gapWidth = FOCUS_RING_GAP_WIDTH.toPx()
                // Inset by half the stroke so the whole ring stays inside the element and is not clipped by a parent.
                inset(width / 2) {
                    drawOutline(shape.createOutline(size, layoutDirection, this), color, style = Stroke(width))
                }
                inset(width + gapWidth / 2) {
                    drawOutline(shape.createOutline(size, layoutDirection, this), gapColor, style = Stroke(gapWidth))
                }
            }
        }
}
