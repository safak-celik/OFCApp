package com.example.ofcapp.components.buttons

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews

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
    LazyRow(
        state = state,
        modifier = modifier.selectableGroup(),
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
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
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
