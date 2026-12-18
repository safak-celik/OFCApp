package com.example.clubsrating.components.buttons

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.LocalLiquidGlassEnabled
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import kotlinx.coroutines.flow.first
import kotlin.math.abs

@Composable
fun <T> FilterButton(
    options: List<T>,
    selected: T?,
    label: @Composable (T) -> String,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true,
    state: LazyListState = rememberLazyListState(),
    itemContentDescription: (@Composable (T) -> String)? = null,
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val selectedIndex = options.indexOf(selected)
    BoxWithConstraints(modifier = modifier.selectableGroup()) {
        val viewportWidthPx = with(density) { maxWidth.roundToPx() }

        LaunchedEffect(selectedIndex, options, state, viewportWidthPx, density.fontScale, layoutDirection) {
            if (selectedIndex < 0) return@LaunchedEffect
            val initialLayout = snapshotFlow { state.layoutInfo }.first {
                it.totalItemsCount == options.size &&
                    it.viewportEndOffset - it.viewportStartOffset == viewportWidthPx &&
                    viewportWidthPx > 0
            }
            if (initialLayout.visibleItemsInfo.none { it.index == selectedIndex }) {
                state.animateScrollToItem(selectedIndex)
            }
            val layout = snapshotFlow { state.layoutInfo }.first {
                it.visibleItemsInfo.any { item -> item.index == selectedIndex }
            }
            val item = layout.visibleItemsInfo.first { it.index == selectedIndex }
            val distance = filterCenterScrollDistance(item.offset, item.size, layout.viewportStartOffset, layout.viewportEndOffset)
            if (abs(distance) > 0.5f) state.animateScrollBy(distance)
        }

        LazyRow(
            state = state,
            modifier = Modifier.fillMaxWidth().horizontalFadingEdges(state, FADE_EDGE_WIDTH),
            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
        ) {
            items(options) { option ->
                val description = itemContentDescription?.invoke(option)
                FilterPill(
                    label = label(option),
                    selected = option == selected,
                    enabled = enabled,
                    onClick = { if (option != selected) onSelected(option) },
                    modifier = if (description == null) Modifier else Modifier.semantics { contentDescription = description },
                )
            }
        }
    }
}

/**
 * A fully rounded chip in the style of the app's other pills: filled with the primary colour when selected (with the soft gloss
 * of the glass design), softly tinted without an outline otherwise. Colour changes are animated and a press shrinks it slightly.
 */
@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = appDesignStyle()
    val isGlass = LocalLiquidGlassEnabled.current
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (selected) colors.primary else style.filterChipContainerColor,
        animationSpec = tween(durationMillis = PILL_ANIMATION_MILLIS),
        label = "FilterPillContainer",
    )
    val content by animateColorAsState(
        targetValue = if (selected) colors.onPrimary else colors.onSurfaceVariant,
        animationSpec = tween(durationMillis = PILL_ANIMATION_MILLIS),
        label = "FilterPillContent",
    )
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) PILL_PRESSED_SCALE else 1f,
        animationSpec = tween(durationMillis = PILL_PRESS_MILLIS),
        label = "FilterPillScale",
    )
    val gloss = style.primaryButtonGlossBrush.takeIf { selected }

    // The outer box keeps the touch target large while the pill itself stays slim.
    Box(modifier = modifier.minimumInteractiveComponentSize()) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = if (enabled) 1f else PILL_DISABLED_ALPHA
                }
                .clip(CircleShape)
                .background(container)
                .then(if (gloss != null) Modifier.drawBehind { drawRect(gloss) } else Modifier)
                // Without the glass design the soft fill alone is hard to see on the plain background, so a thin outline helps.
                .then(
                    if (!isGlass && !selected) {
                        Modifier.border(1.dp, colors.outlineVariant.copy(alpha = 0.6f), CircleShape)
                    } else {
                        Modifier
                    },
                )
                .focusRing(RoundedCornerShape(12.dp)).selectable(
                    selected = selected,
                    enabled = enabled,
                    role = Role.RadioButton,
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = onClick,
                )
                .heightIn(min = PILL_HEIGHT)
                .padding(horizontal = DimensionsImplementation.spacing.spacingS),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = content,
                maxLines = 1,
            )
        }
    }
}

/** Fades the list out at an end where it can still be scrolled, so it is visible that there is more. */
private fun Modifier.horizontalFadingEdges(
    state: LazyListState,
    fadeWidth: Dp,
): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val fade = fadeWidth.toPx().coerceAtMost(size.width / 2f)
        val isRtl = layoutDirection == LayoutDirection.Rtl
        val fadeLeft = if (isRtl) state.canScrollForward else state.canScrollBackward
        val fadeRight = if (isRtl) state.canScrollBackward else state.canScrollForward
        if (fadeLeft) {
            drawRect(
                brush = Brush.horizontalGradient(0f to Color.Transparent, 1f to Color.Black, startX = 0f, endX = fade),
                size = Size(fade, size.height),
                blendMode = BlendMode.DstIn,
            )
        }
        if (fadeRight) {
            drawRect(
                brush = Brush.horizontalGradient(0f to Color.Black, 1f to Color.Transparent, startX = size.width - fade, endX = size.width),
                topLeft = Offset(size.width - fade, 0f),
                size = Size(fade, size.height),
                blendMode = BlendMode.DstIn,
            )
        }
    }

internal fun filterCenterScrollDistance(
    itemOffset: Int,
    itemWidth: Int,
    viewportStart: Int,
    viewportEnd: Int,
): Float = itemOffset + itemWidth / 2f - (viewportStart + viewportEnd) / 2f

private val PILL_HEIGHT = 36.dp
private val FADE_EDGE_WIDTH = 24.dp
private const val PILL_ANIMATION_MILLIS = 200
private const val PILL_PRESS_MILLIS = 100
private const val PILL_PRESSED_SCALE = 0.96f
private const val PILL_DISABLED_ALPHA = 0.38f

@ComponentPreviews
@Composable
private fun FilterButtonManyOptionsPreview() {
    AppPreview {
        var selected by remember { mutableStateOf<Int?>(20) }
        FilterButton(
            options = listOf(null, 5, 10, 20, 30, 50, 100, 200),
            selected = selected,
            label = { it?.toString() ?: "Alle" },
            onSelected = { selected = it },
        )
    }
}

@ComponentPreviews
@Composable
private fun FilterButtonGlassPreview() {
    AppPreview {
        CompositionLocalProvider(LocalLiquidGlassEnabled provides true) {
            var selected by remember { mutableStateOf("Playoffs") }
            Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS)) {
                FilterButton(listOf("Liga", "Playoffs", "Freundschaft"), selected, label = { it }, onSelected = { selected = it })
                FilterButton(listOf("Liga", "Playoffs", "Freundschaft"), selected, label = { it }, onSelected = { selected = it }, enabled = false)
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun FilterButtonPreview() {
    AppPreview {
        var selected by remember { mutableStateOf("Liga") }
        FilterButton(listOf("Liga", "Playoffs", "Freundschaft"), selected, label = { it }, onSelected = { selected = it })
    }
}
