package com.example.clubsrating.presentation.lineup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.lineup_cancel
import clubsrating.composeapp.generated.resources.lineup_editor_filled
import clubsrating.composeapp.generated.resources.lineup_editor_formation
import clubsrating.composeapp.generated.resources.lineup_editor_options
import clubsrating.composeapp.generated.resources.lineup_editor_title
import clubsrating.composeapp.generated.resources.lineup_preset_missing_players
import clubsrating.composeapp.generated.resources.lineup_preset_save
import com.example.clubsrating.components.AppModalBottomSheet
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.LocalLiquidGlassEnabled
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource

/** Below this the positions would overlap, so the field keeps the height and the screen scrolls instead. */
private val MinFieldHeight = 460.dp
private val MaxFieldWidth = 560.dp

/**
 * Editing a lineup takes over the whole window: leaving and saving at the top, then the formation, then as much
 * field as fits.
 */
@Composable
internal fun LineupEditorScreen(
    state: LineupViewState,
    onEvent: (LineupEvent) -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
) {
    // System back takes the same way as the close button, which asks before unsaved changes are dropped.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = isActive,
        onBackCompleted = { onEvent(LineupEvent.CancelEditing) },
    )
    var isChoosingFormation by remember { mutableStateOf(false) }
    val spacing = DimensionsImplementation.spacing

    Column(
        modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(spacing.spacingXXS),
    ) {
        EditorTopRow(state, onEvent)
        if (state.isSaving) LinearProgressIndicator(Modifier.fillMaxWidth())
        FormationRow(state, onEvent, onChooseFormation = { isChoosingFormation = true })
        if (state.missingPlayerNames.isNotEmpty()) {
            Text(
                stringResource(Res.string.lineup_preset_missing_players, state.missingPlayerNames.joinToString()),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        LineupLibraryError(state, onEvent)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val fieldHeight = max(maxHeight, MinFieldHeight)
            Box(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.TopCenter,
            ) {
                FootballField(
                    state = state,
                    onPositionClick = { onEvent(LineupEvent.PositionClicked(it)) },
                    onReadOnlyPlayerClick = {},
                    isTabletLayout = false,
                    fillHeight = true,
                    modifier = Modifier.widthIn(max = MaxFieldWidth).height(fieldHeight),
                )
            }
        }
    }

    LineupLibraryDialogs(state, onEvent)
    LineupPlayerPicker(state, onEvent)
    if (isChoosingFormation) FormationSheet(state, onEvent, onDismiss = { isChoosingFormation = false })
}

@Composable
private fun EditorTopRow(
    state: LineupViewState,
    onEvent: (LineupEvent) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(enabled = !state.isSaving, onClick = { onEvent(LineupEvent.CancelEditing) }) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.lineup_cancel))
        }
        Text(
            text = state.viewedPreset?.name ?: stringResource(Res.string.lineup_editor_title),
            modifier = Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        TextButton(enabled = !state.isSaving, onClick = { onEvent(LineupEvent.OpenEditorPanel(LineupEditorPanel.SAVE)) }) {
            Text(stringResource(Res.string.lineup_preset_save))
        }
    }
}

@Composable
private fun FormationRow(
    state: LineupViewState,
    onEvent: (LineupEvent) -> Unit,
    onChooseFormation: () -> Unit,
) {
    val spacing = DimensionsImplementation.spacing
    val formationLabel = stringResource(Res.string.lineup_editor_formation)
    val filled = state.filledPositionCount
    val total = state.formationPositions.size
    val filledDescription = stringResource(Res.string.lineup_editor_filled, filled, total)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(
            onClick = onChooseFormation,
            enabled = !state.isSaving,
            modifier = Modifier.heightIn(min = 48.dp).semantics {
                contentDescription = "$formationLabel: ${state.selectedFormation.label}"
            },
            shape = MaterialTheme.shapes.medium,
        ) {
            Text(state.selectedFormation.label)
            Icon(Icons.Rounded.ExpandMore, contentDescription = null, modifier = Modifier.padding(start = spacing.spacing3XS).size(20.dp))
        }
        Spacer(Modifier.weight(1f))
        Text(
            text = "$filled/$total",
            modifier = Modifier.padding(horizontal = spacing.spacingXXS).semantics { contentDescription = filledDescription },
            style = MaterialTheme.typography.titleMedium,
            color = if (filled == total) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Public visibility belongs to the team's active lineup; a variant is renamed or deleted outside the editor.
        if (state.viewedPreset == null) {
            IconButton(enabled = !state.isSaving, onClick = { onEvent(LineupEvent.OpenEditorPanel(LineupEditorPanel.OPTIONS)) }) {
                Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(Res.string.lineup_editor_options))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormationSheet(
    state: LineupViewState,
    onEvent: (LineupEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    AppModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        val spacing = DimensionsImplementation.spacing
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.spacingS).padding(bottom = spacing.spacingM),
            verticalArrangement = Arrangement.spacedBy(spacing.spacingXS),
        ) {
            Text(stringResource(Res.string.lineup_editor_formation), style = MaterialTheme.typography.titleMedium)
            LineupFormationControls(state, onEvent, onFormationChosen = onDismiss)
        }
    }
}

private fun editorPreviewState() = previewLineupState().copy(isEditing = true, isHost = true, isEditable = true, isLibraryEnabled = true)

@ScreenPreviews
@Composable
private fun LineupEditorPreview() {
    AppPreview { LineupEditorScreen(editorPreviewState(), {}) }
}

@ScreenPreviews
@Composable
private fun LineupEditorEmptyGlassPreview() {
    AppPreview {
        CompositionLocalProvider(LocalLiquidGlassEnabled provides true) {
            LineupEditorScreen(editorPreviewState().copy(fieldPositions = emptyMap()), {})
        }
    }
}
