package com.example.ofcapp.components.buttons

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.appGlassPalette
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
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
    val glass = appGlassPalette()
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
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(options) { option ->
                val description = itemContentDescription?.invoke(option)
                FilterChip(
                    selected = option == selected,
                    onClick = { if (option != selected) onSelected(option) },
                    enabled = enabled,
                    label = { Text(label(option)) },
                    modifier = if (description == null) Modifier else Modifier.semantics { contentDescription = description },
                    colors =
                        if (glass.isEnabled) {
                            FilterChipDefaults.filterChipColors(
                                containerColor = glass.containerColor.copy(alpha = 0.48f),
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        } else {
                            FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        },
                )
            }
        }
    }
}

internal fun filterCenterScrollDistance(
    itemOffset: Int,
    itemWidth: Int,
    viewportStart: Int,
    viewportEnd: Int,
): Float = itemOffset + itemWidth / 2f - (viewportStart + viewportEnd) / 2f

@ComponentPreviews
@Composable
private fun FilterButtonPreview() {
    AppPreview {
        var selected by remember { mutableStateOf("Liga") }
        FilterButton(listOf("Liga", "Playoffs", "Freundschaft"), selected, label = { it }, onSelected = { selected = it })
    }
}
