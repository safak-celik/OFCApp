package com.example.clubsrating.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.clubsrating.dimensions.DimensionsImplementation

/** Screens split their content into two columns once they have at least this much width to themselves. */
val TwoPaneMinWidth = 840.dp

/** Two columns of equal width, for screens on tablets. */
@Composable
fun TwoPaneRow(
    start: @Composable ColumnScope.() -> Unit,
    end: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = DimensionsImplementation.spacing
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.spacingM)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.spacingS), content = start)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.spacingS), content = end)
    }
}
