package com.example.clubsrating.presentation.lineup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.lineup_editor_formation
import clubsrating.composeapp.generated.resources.lineup_filter_one_striker
import clubsrating.composeapp.generated.resources.lineup_filter_strikers
import com.example.clubsrating.components.AppModalBottomSheet
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.LocalLiquidGlassEnabled
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import org.jetbrains.compose.resources.stringResource

/** All formations at a glance, each drawn as a small pitch, grouped by their number of forwards. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LineupFormationSheet(
    selected: LineupFormation,
    onSelected: (LineupFormation) -> Unit,
    onDismiss: () -> Unit,
) {
    AppModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        FormationGrid(selected, onSelected, Modifier.fillMaxHeight(0.85f))
    }
}

@Composable
private fun FormationGrid(
    selected: LineupFormation,
    onSelected: (LineupFormation) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = DimensionsImplementation.spacing
    val groups = formationsByStrikerCount
    // Items before the selected tile: the title, and for each group its heading plus its tiles.
    val selectedIndex = 1 + groups.entries
        .takeWhile { selected !in it.value }
        .sumOf { it.value.size + 1 } + 1 + groups.values.first { selected in it }.indexOf(selected)
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 100.dp),
        state = rememberLazyGridState(initialFirstVisibleItemIndex = selectedIndex),
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = spacing.spacingS, end = spacing.spacingS, bottom = spacing.spacingM),
        horizontalArrangement = Arrangement.spacedBy(spacing.spacingXXS),
        verticalArrangement = Arrangement.spacedBy(spacing.spacingXXS),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = stringResource(Res.string.lineup_editor_formation),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        }
        groups.forEach { (strikers, formations) ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = if (strikers == 1) {
                        stringResource(Res.string.lineup_filter_one_striker)
                    } else {
                        stringResource(Res.string.lineup_filter_strikers, strikers)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = spacing.spacingXXS).semantics { heading() },
                )
            }
            items(formations) { formation ->
                FormationTile(formation, isSelected = formation == selected, onClick = { onSelected(formation) })
            }
        }
    }
}

@Composable
private fun FormationTile(
    formation: LineupFormation,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val spacing = DimensionsImplementation.spacing
    val style = appDesignStyle()
    Surface(
        modifier = Modifier.focusRing(RoundedCornerShape(12.dp)).selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = if (isSelected) style.selectionCardSelectedColor else style.containerColor,
        border = BorderStroke(
            if (isSelected) 2.dp else 1.dp,
            if (isSelected) MaterialTheme.colorScheme.primary else style.selectionCardBorderColor,
        ),
    ) {
        Column(
            modifier = Modifier.padding(spacing.spacingXXS),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.spacing3XS),
        ) {
            MiniPitch(formation, Modifier.fillMaxWidth().aspectRatio(0.78f))
            Text(
                text = formation.label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                minLines = 2,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun MiniPitch(
    formation: LineupFormation,
    modifier: Modifier = Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    val pitchColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
    val playerColor = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        val line = 1.dp.toPx()
        val corner = CornerRadius(6.dp.toPx())
        drawRoundRect(color = pitchColor, cornerRadius = corner)
        drawRoundRect(color = lineColor, cornerRadius = corner, style = Stroke(line))
        drawLine(lineColor, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), line)
        drawCircle(lineColor, radius = size.width * 0.14f, style = Stroke(line))
        val radius = size.width * 0.052f
        formation.fieldPositions.forEach {
            drawCircle(playerColor, radius = radius, center = Offset(it.x * size.width, it.y * size.height))
        }
    }
}

@ComponentPreviews
@Composable
private fun FormationGridPreview() {
    AppPreview {
        Surface { FormationGrid(LineupFormation.F_4_2_3_1_WIDE, {}) }
    }
}

@ComponentPreviews
@Composable
private fun FormationGridGlassPreview() {
    AppPreview {
        CompositionLocalProvider(LocalLiquidGlassEnabled provides true) {
            Surface { FormationGrid(LineupFormation.F_3_5_2, {}) }
        }
    }
}
