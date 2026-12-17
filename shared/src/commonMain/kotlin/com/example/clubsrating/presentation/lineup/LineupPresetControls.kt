package com.example.clubsrating.presentation.lineup

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.common_retry
import clubsrating.composeapp.generated.resources.lineup_cancel
import clubsrating.composeapp.generated.resources.lineup_editor_activate
import clubsrating.composeapp.generated.resources.lineup_editor_active
import clubsrating.composeapp.generated.resources.lineup_editor_choose_preset
import clubsrating.composeapp.generated.resources.lineup_editor_formation
import clubsrating.composeapp.generated.resources.lineup_editor_options
import clubsrating.composeapp.generated.resources.lineup_editor_preview_hint
import clubsrating.composeapp.generated.resources.lineup_editor_private_hint
import clubsrating.composeapp.generated.resources.lineup_editor_save_active
import clubsrating.composeapp.generated.resources.lineup_editor_save_active_hint
import clubsrating.composeapp.generated.resources.lineup_editor_save_new_hint
import clubsrating.composeapp.generated.resources.lineup_editor_save_title
import clubsrating.composeapp.generated.resources.lineup_editor_save_variant_hint
import clubsrating.composeapp.generated.resources.lineup_editor_strikers
import clubsrating.composeapp.generated.resources.lineup_filter_one_striker
import clubsrating.composeapp.generated.resources.lineup_filter_strikers
import clubsrating.composeapp.generated.resources.lineup_filter_title
import clubsrating.composeapp.generated.resources.lineup_preset_activate
import clubsrating.composeapp.generated.resources.lineup_preset_activate_message
import clubsrating.composeapp.generated.resources.lineup_preset_active
import clubsrating.composeapp.generated.resources.lineup_preset_confirm
import clubsrating.composeapp.generated.resources.lineup_preset_conflict
import clubsrating.composeapp.generated.resources.lineup_preset_create
import clubsrating.composeapp.generated.resources.lineup_preset_delete
import clubsrating.composeapp.generated.resources.lineup_preset_delete_message
import clubsrating.composeapp.generated.resources.lineup_preset_discard
import clubsrating.composeapp.generated.resources.lineup_preset_discard_message
import clubsrating.composeapp.generated.resources.lineup_preset_empty
import clubsrating.composeapp.generated.resources.lineup_preset_error
import clubsrating.composeapp.generated.resources.lineup_preset_forbidden
import clubsrating.composeapp.generated.resources.lineup_preset_invalid_data
import clubsrating.composeapp.generated.resources.lineup_preset_missing_players
import clubsrating.composeapp.generated.resources.lineup_preset_name
import clubsrating.composeapp.generated.resources.lineup_preset_name_hint
import clubsrating.composeapp.generated.resources.lineup_preset_rename
import clubsrating.composeapp.generated.resources.lineup_preset_save
import clubsrating.composeapp.generated.resources.lineup_preset_update
import clubsrating.composeapp.generated.resources.lineup_public_hint
import clubsrating.composeapp.generated.resources.lineup_public_toggle
import com.example.clubsrating.components.AppModalBottomSheet
import com.example.clubsrating.components.buttons.FilterButton
import com.example.clubsrating.components.error.description
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.domain.repository.LineupFailure
import com.example.clubsrating.domain.repository.LineupPreset
import com.example.clubsrating.domain.repository.SavedLineup
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun LineupPresetControls(
    state: LineupViewState,
    onEvent: (LineupEvent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS)) {
        if (state.isLoadingPresets || state.isSaving) LinearProgressIndicator(Modifier.fillMaxWidth())
        Row(
            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = { onEvent(LineupEvent.OpenEditorPanel(LineupEditorPanel.PRESETS)) },
                enabled = !state.isSaving && !state.isLoading,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                contentPadding = PaddingValues(
                    horizontal = DimensionsImplementation.spacing.spacingXS,
                    vertical = DimensionsImplementation.spacing.spacingXXS,
                ),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(
                    state.viewedPreset?.name ?: stringResource(Res.string.lineup_editor_active),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(Icons.Rounded.ExpandMore, contentDescription = null, modifier = Modifier.size(20.dp))
            }
            if (state.isHost) {
                if (state.isEditing || state.viewedPreset != null) {
                    Button(
                        onClick = {
                            onEvent(
                                if (state.isEditing) LineupEvent.OpenEditorPanel(LineupEditorPanel.SAVE) else LineupEvent.ActivatePreset,
                            )
                        },
                        enabled = !state.isSaving,
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(
                            horizontal = DimensionsImplementation.spacing.spacingXS,
                            vertical = DimensionsImplementation.spacing.spacingXXS,
                        ),
                    ) {
                        Text(stringResource(if (state.isEditing) Res.string.lineup_preset_save else Res.string.lineup_editor_activate))
                    }
                }
                if (!state.isEditing || state.viewedPreset == null) {
                    IconButton(
                        onClick = { onEvent(LineupEvent.OpenEditorPanel(LineupEditorPanel.OPTIONS)) },
                        enabled = !state.isSaving,
                    ) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(Res.string.lineup_editor_options))
                    }
                }
            }
        }
        if (!state.isEditing && state.viewedPreset != null) {
            Text(stringResource(Res.string.lineup_editor_preview_hint), style = MaterialTheme.typography.bodySmall)
        }
        if (state.missingPlayerNames.isNotEmpty()) {
            Text(
                stringResource(Res.string.lineup_preset_missing_players, state.missingPlayerNames.joinToString()),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        LineupLibraryError(state, onEvent)
    }

    // While editing, the editor on top of this shows them.
    if (!state.isEditing) LineupLibraryDialogs(state, onEvent)
}

/** Sheets and dialogs for saving, naming, activating and discarding lineups. */
@Composable
internal fun LineupLibraryDialogs(
    state: LineupViewState,
    onEvent: (LineupEvent) -> Unit,
) {
    LineupEditorSheet(state, onEvent)

    state.nameDialog?.let { dialog ->
        AlertDialog(
            onDismissRequest = { onEvent(LineupEvent.DismissPresetNameDialog) },
            title = {
                Text(stringResource(if (dialog == LineupNameDialog.CREATE) Res.string.lineup_preset_create else Res.string.lineup_preset_rename))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS)) {
                    OutlinedTextField(
                        value = state.presetName,
                        onValueChange = { onEvent(LineupEvent.ChangePresetName(it)) },
                        label = { Text(stringResource(Res.string.lineup_preset_name)) },
                        supportingText = { Text(stringResource(Res.string.lineup_preset_name_hint)) },
                        singleLine = true,
                        enabled = !state.isSaving,
                    )
                    state.libraryError?.let { Text(lineupFailureMessage(it), color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = { onEvent(LineupEvent.SavePresetName) }, enabled = state.canSubmitPresetName) {
                    Text(stringResource(Res.string.lineup_preset_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(LineupEvent.DismissPresetNameDialog) }, enabled = !state.isSaving) {
                    Text(stringResource(Res.string.lineup_cancel))
                }
            },
        )
    }

    state.pendingAction?.let { action ->
        AlertDialog(
            onDismissRequest = { onEvent(LineupEvent.DismissPendingAction) },
            title = {
                Text(
                    stringResource(
                        when (action) {
                            LineupPendingAction.Activate -> Res.string.lineup_preset_activate
                            LineupPendingAction.Delete -> Res.string.lineup_preset_delete
                            else -> Res.string.lineup_preset_discard
                        },
                    ),
                )
            },
            text = {
                Text(
                    when (action) {
                        LineupPendingAction.Activate -> stringResource(Res.string.lineup_preset_activate_message, state.viewedPreset?.name.orEmpty())
                        LineupPendingAction.Delete -> stringResource(Res.string.lineup_preset_delete_message, state.viewedPreset?.name.orEmpty())
                        else -> stringResource(Res.string.lineup_preset_discard_message)
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = { onEvent(LineupEvent.ConfirmPendingAction) }, enabled = !state.isSaving) {
                    Text(stringResource(Res.string.lineup_preset_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(LineupEvent.DismissPendingAction) }, enabled = !state.isSaving) {
                    Text(stringResource(Res.string.lineup_cancel))
                }
            },
        )
    }
}

@Composable
internal fun LineupFormationControls(
    state: LineupViewState,
    onEvent: (LineupEvent) -> Unit,
    onFormationChosen: () -> Unit = {},
) {
    val strikersDescription = stringResource(Res.string.lineup_editor_strikers)
    val formationDescription = stringResource(Res.string.lineup_editor_formation)
    Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS)) {
        Row(
            Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.lineup_filter_title),
                modifier = Modifier.widthIn(max = 64.dp).semantics { contentDescription = strikersDescription },
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            FilterButton(
                options = LineupStrikerFilter.entries,
                selected = state.strikerFilter,
                label = { it.count.toString() },
                onSelected = { onEvent(LineupEvent.ChangeStrikerFilter(it)) },
                enabled = !state.isSaving,
                modifier = Modifier.weight(1f),
                itemContentDescription = { filter ->
                    if (filter.count == 1) {
                        stringResource(Res.string.lineup_filter_one_striker)
                    } else {
                        stringResource(Res.string.lineup_filter_strikers, filter.count)
                    }
                },
            )
        }
        key(state.strikerFilter) {
            val listState = rememberLazyListState(initialFirstVisibleItemIndex = state.selectedFormationIndex)
            FilterButton(
                options = state.availableFormations,
                selected = state.selectedFormation,
                label = { it.label },
                onSelected = {
                    onEvent(LineupEvent.ChangeFormation(it))
                    onFormationChosen()
                },
                enabled = !state.isSaving,
                state = listState,
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = formationDescription },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LineupEditorSheet(
    state: LineupViewState,
    onEvent: (LineupEvent) -> Unit,
) {
    val panel = state.editorPanel ?: return
    AppModalBottomSheet(
        onDismissRequest = { onEvent(LineupEvent.CloseEditorPanel) },
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        LineupEditorPanelContent(state, panel, onEvent)
    }
}

@Composable
internal fun LineupEditorPanelContent(
    state: LineupViewState,
    panel: LineupEditorPanel,
    onEvent: (LineupEvent) -> Unit,
) {
    Column(
        Modifier.fillMaxWidth()
            .padding(horizontal = DimensionsImplementation.spacing.spacingS)
            .padding(bottom = DimensionsImplementation.spacing.spacingM),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(
                    when (panel) {
                        LineupEditorPanel.PRESETS -> Res.string.lineup_editor_choose_preset
                        LineupEditorPanel.SAVE -> Res.string.lineup_editor_save_title
                        LineupEditorPanel.OPTIONS -> Res.string.lineup_editor_options
                    },
                ),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            IconButton(onClick = { onEvent(LineupEvent.CloseEditorPanel) }) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.lineup_cancel))
            }
        }
        when (panel) {
            LineupEditorPanel.PRESETS -> {
                Text(stringResource(Res.string.lineup_editor_private_hint), style = MaterialTheme.typography.bodySmall)
                if (!state.isLoadingPresets && state.presets.isEmpty()) {
                    Text(stringResource(Res.string.lineup_preset_empty), style = MaterialTheme.typography.bodySmall)
                }
                LineupLibraryError(state, onEvent)
                LazyColumn(Modifier.heightIn(max = 360.dp).selectableGroup()) {
                    items(state.lineupChoices, key = { it.id ?: "active" }) { choice ->
                        LineupSelectionRow(
                            label = if (choice.id == null) stringResource(Res.string.lineup_preset_active) else choice.label,
                            selected = choice.id == state.viewedPreset?.id,
                            onClick = { onEvent(LineupEvent.OpenPreset(choice.id)) },
                        )
                    }
                }
            }
            LineupEditorPanel.SAVE -> {
                LineupSheetAction(
                    title = stringResource(if (state.viewedPreset == null) Res.string.lineup_editor_save_active else Res.string.lineup_preset_update),
                    description = stringResource(
                        if (state.viewedPreset == null) Res.string.lineup_editor_save_active_hint else Res.string.lineup_editor_save_variant_hint,
                    ),
                    onClick = { onEvent(LineupEvent.SaveFormation) },
                )
                LineupSheetAction(
                    title = stringResource(Res.string.lineup_preset_create),
                    description = stringResource(Res.string.lineup_editor_save_new_hint),
                    onClick = { onEvent(LineupEvent.ShowPresetNameDialog(LineupNameDialog.CREATE)) },
                )
            }
            LineupEditorPanel.OPTIONS -> {
                if (state.viewedPreset == null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(Res.string.lineup_public_toggle))
                            Text(stringResource(Res.string.lineup_public_hint), style = MaterialTheme.typography.bodySmall)
                        }
                        val visibilityDescription = stringResource(Res.string.lineup_public_toggle)
                        Switch(
                            checked = state.isPublic,
                            onCheckedChange = { onEvent(LineupEvent.SetVisibility(it)) },
                            enabled = !state.isUpdatingVisibility,
                            modifier = Modifier.semantics { contentDescription = visibilityDescription },
                        )
                    }
                    state.visibilityFailure?.let { Text(stringResource(it.error.description), color = MaterialTheme.colorScheme.error) }
                } else {
                    Text(stringResource(Res.string.lineup_editor_private_hint), style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { onEvent(LineupEvent.ShowPresetNameDialog(LineupNameDialog.RENAME)) }) {
                        Text(stringResource(Res.string.lineup_preset_rename))
                    }
                    TextButton(onClick = { onEvent(LineupEvent.DeletePreset) }) {
                        Text(stringResource(Res.string.lineup_preset_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun LineupSelectionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    ListItem(
        leadingContent = { RadioButton(selected = selected, onClick = null) },
        modifier = Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Text(label)
    }
}

@Composable
private fun LineupSheetAction(
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    ListItem(
        supportingContent = { Text(description) },
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Text(title, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun LineupLibraryError(
    state: LineupViewState,
    onEvent: (LineupEvent) -> Unit,
) {
    state.libraryError?.let {
        Text(lineupFailureMessage(it), color = MaterialTheme.colorScheme.error)
        if (it == LineupFailure.UNAVAILABLE) {
            TextButton(onClick = { onEvent(LineupEvent.RetryPresets) }, enabled = !state.isSaving) {
                Text(stringResource(Res.string.common_retry))
            }
        }
    }
}

@Composable
private fun lineupFailureMessage(failure: LineupFailure): String = stringResource(
    when (failure) {
        LineupFailure.CONFLICT -> Res.string.lineup_preset_conflict
        LineupFailure.INVALID_NAME -> Res.string.lineup_preset_name_hint
        LineupFailure.INVALID_DATA -> Res.string.lineup_preset_invalid_data
        LineupFailure.FORBIDDEN -> Res.string.lineup_preset_forbidden
        LineupFailure.UNAVAILABLE -> Res.string.lineup_preset_error
    },
)

@ScreenPreviews
@Composable
private fun SavedTeamLineupPreview() {
    val state = previewLineupState(LineupFormation.F_4_3_3)
    val preset = LineupPreset("standard", "Standard", SavedLineup(state.selectedFormation, state.fieldPositions), 1, 0, "Alex", 0, "Alex")
    AppPreview {
        LineupScreen(
            state.copy(isLibraryEnabled = true, presets = listOf(preset), viewedPreset = preset, isEditing = false, isEditable = false),
            {},
        )
    }
}
