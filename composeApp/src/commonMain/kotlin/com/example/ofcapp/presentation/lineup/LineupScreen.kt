package com.example.ofcapp.presentation.lineup

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import com.example.ofcapp.utils.preview.ScreenPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.lineup_cancel
import ofcapp.composeapp.generated.resources.lineup_current_player_nomination_missing
import ofcapp.composeapp.generated.resources.lineup_no_players
import ofcapp.composeapp.generated.resources.lineup_player_dialog_title
import ofcapp.composeapp.generated.resources.lineup_remove_player
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
fun LineupScreen(
    state: LineupState,
    onIntent: (LineupIntent) -> Unit,
    modifier: Modifier = Modifier,
    onReadOnlyPlayerClick: (LineupPlayer) -> Unit = {},
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
    ) {
        if (state.isEditing) {
            LazyRow {
                item {
                    FormationSelector(
                        selectedFormation = state.selectedFormation,
                        onFormationSelected = { onIntent(LineupIntent.ChangeFormation(it)) },
                    )
                }
            }
        }
        if (!state.isCurrentPlayerNominated) {
            Text(
                text = stringResource(Res.string.lineup_current_player_nomination_missing),
                style = AppTextStyles.bodyLarge(),
                color = AppColors.WarningColor,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        FootballField(
            state = state,
            onPositionClick = { onIntent(LineupIntent.PositionClicked(it)) },
            onReadOnlyPlayerClick = onReadOnlyPlayerClick,
        )
    }

    state.positionAwaitingAssignment?.let { positionId ->
        PlayerSelectionDialog(
            positionId = positionId,
            assignedPlayer = state.fieldPositions[positionId],
            players = state.availablePlayers,
            onPlayerSelected = { onIntent(LineupIntent.PlayerSelected(it)) },
            onRemovePlayer = { onIntent(LineupIntent.RemovePlayerFromPosition(positionId)) },
            onDismiss = { onIntent(LineupIntent.DismissPlayerSelection) },
        )
    }
}

@Composable
private fun FormationSelector(
    selectedFormation: LineupFormation,
    onFormationSelected: (LineupFormation) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
    ) {
        LineupFormation.entries.forEach { formation ->
            AssistChip(
                onClick = { onFormationSelected(formation) },
                label = { Text(formation.label) },
                colors =
                AssistChipDefaults.assistChipColors(
                    containerColor =
                    if (formation == selectedFormation) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    labelColor =
                    if (formation == selectedFormation) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                ),
            )
        }
    }
}

@Composable
private fun FootballField(
    state: LineupState,
    onPositionClick: (LineupPositionId) -> Unit,
    onReadOnlyPlayerClick: (LineupPlayer) -> Unit,
) {
    BoxWithConstraints(
        modifier =
        Modifier
            .fillMaxWidth()
            .height(520.dp)
            .clip(MaterialTheme.shapes.large)
            .background(
                Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.surfaceContainerLow),
                ),
            ).border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
            .padding(DimensionsImplementation.spacing.spacingXXS),
    ) {
        FieldLines(modifier = Modifier.fillMaxSize())

        Text(
            text = state.selectedFormation.label,
            style = AppTextStyles.bodyLargeSemiBold(),
            color = MaterialTheme.colorScheme.primary,
            modifier =
            Modifier
                .align(Alignment.TopStart)
                .padding(DimensionsImplementation.spacing.spacingXS),
        )

        val itemSize = 72.dp
        val formationPositions = remember(state.selectedFormation) { state.formationPositions }
        formationPositions.forEach { fieldPosition ->
            val assignedPlayer = state.fieldPositions[fieldPosition.positionId]
            FieldPositionItem(
                positionId = fieldPosition.positionId,
                assignedPlayer = assignedPlayer,
                isEditable = state.isEditable,
                isCurrentPlayerPosition = state.isCurrentPlayer(assignedPlayer),
                modifier =
                Modifier
                    .offset {
                        IntOffset(
                            x = (constraints.maxWidth * fieldPosition.x - itemSize.toPx() / 2f).roundToInt(),
                            y = (constraints.maxHeight * fieldPosition.y - itemSize.toPx() / 2f).roundToInt(),
                        )
                    }.size(itemSize),
                onClick = { onPositionClick(fieldPosition.positionId) },
                onReadOnlyClick = {
                    assignedPlayer?.let(onReadOnlyPlayerClick)
                },
            )
        }
    }
}

@Composable
private fun FieldLines(modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
    Canvas(modifier = modifier) {
        val stroke = 2.dp.toPx()
        val penaltyBoxDepth = size.height * 0.15f
        drawRect(
            color = lineColor,
            topLeft = Offset(stroke, stroke),
            size = Size(size.width - stroke * 2, size.height - stroke * 2),
            style = Stroke(width = stroke),
        )
        drawLine(
            color = lineColor,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = stroke,
        )
        drawCircle(
            color = lineColor,
            radius = size.width * 0.16f,
            center = Offset(size.width / 2f, size.height / 2f),
            style = Stroke(width = stroke),
        )
        drawRect(
            color = lineColor,
            topLeft = Offset(size.width * 0.25f, stroke),
            size = Size(size.width * 0.5f, penaltyBoxDepth),
            style = Stroke(width = stroke),
        )
        drawRect(
            color = lineColor,
            topLeft = Offset(size.width * 0.25f, size.height - stroke - penaltyBoxDepth),
            size = Size(size.width * 0.5f, penaltyBoxDepth),
            style = Stroke(width = stroke),
        )
    }
}

@Composable
private fun FieldPositionItem(
    positionId: LineupPositionId,
    assignedPlayer: LineupPlayer?,
    isEditable: Boolean,
    isCurrentPlayerPosition: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onReadOnlyClick: () -> Unit,
) {
    val isAssigned = assignedPlayer != null
    val isClickable = isEditable || isAssigned

    Column(
        modifier =
        modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                enabled = isClickable,
                onClick = {
                    if (isEditable) {
                        onClick()
                    } else {
                        onReadOnlyClick()
                    }
                },
            ).background(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                shape = RoundedCornerShape(16.dp),
            ).border(
                width = 2.dp,
                shape = RoundedCornerShape(16.dp),
                color =
                if (isCurrentPlayerPosition) {
                    AppColors.PrimaryColor
                } else {
                    Color.Transparent
                },
            ).padding(DimensionsImplementation.spacing.spacing3XS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = null,
            tint = if (isAssigned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = if (isAssigned) Modifier.size(30.dp) else Modifier.size(26.dp),
        )
        Text(
            text = assignedPlayer?.name ?: positionId.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PlayerSelectionDialog(
    positionId: LineupPositionId,
    assignedPlayer: LineupPlayer?,
    players: List<LineupPlayer>,
    onPlayerSelected: (LineupPlayer) -> Unit,
    onRemovePlayer: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        modifier = Modifier.wrapContentSize(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.lineup_player_dialog_title, positionId.label)) },
        text = {
            if (players.isEmpty()) {
                Text(
                    text = stringResource(Res.string.lineup_no_players),
                    style = AppTextStyles.bodyMedium(),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(players, key = { it.id }) { player ->
                        PlayerSelectionRow(
                            player = player,
                            isSelected = player.id == assignedPlayer?.id,
                            onClick = { onPlayerSelected(player) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS)) {
                if (assignedPlayer != null) {
                    TextButton(onClick = onRemovePlayer) {
                        Text(stringResource(Res.string.lineup_remove_player))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.lineup_cancel))
                }
            }
        },
    )
}

@Composable
private fun PlayerSelectionRow(
    player: LineupPlayer,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier =
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color =
        if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            Color.Transparent
        },
    ) {
        Row(
            modifier = Modifier.padding(vertical = DimensionsImplementation.spacing.spacingXXS),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = player.name,
                    style = AppTextStyles.bodyLargeSemiBold(),
                )
                Text(
                    text = player.position,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider()
    }
}

@ScreenPreviews
@Composable
private fun LineupScreenPreviewF_4_2_3_1() = AppPreview {
    val sampleState =
        LineupState(
            availablePlayers = emptyList(),
            selectedFormation = LineupFormation.F_4_2_3_1,
            fieldPositions = emptyMap(),
            positionAwaitingAssignment = null,
            isHost = true,
            isEditing = true,
            isEditable = true,
            isLoading = false,
            isSaving = false,
            errorMessage = null,
        )
    LineupScreen(
        state = sampleState,
        onIntent = {},
    )
}

@ScreenPreviews
@Composable
private fun LineupScreenPreviewF_4_5_1() = AppPreview {
    val sampleState =
        LineupState(
            availablePlayers = emptyList(),
            selectedFormation = LineupFormation.F_4_5_1,
            fieldPositions = emptyMap(),
            positionAwaitingAssignment = null,
            isHost = true,
            isEditing = true,
            isEditable = true,
            isLoading = false,
            isSaving = false,
            errorMessage = null,
        )
    LineupScreen(
        state = sampleState,
        onIntent = {},
    )
}

@ScreenPreviews
@Composable
private fun LineupScreenPreviewF_4_3_3() = AppPreview {
    val sampleState =
        LineupState(
            availablePlayers = emptyList(),
            selectedFormation = LineupFormation.F_4_3_3,
            fieldPositions = emptyMap(),
            positionAwaitingAssignment = null,
            isHost = true,
            isEditing = true,
            isEditable = true,
            isLoading = false,
            isSaving = false,
            errorMessage = null,
        )
    LineupScreen(
        state = sampleState,
        onIntent = {},
    )
}

@ScreenPreviews
@Composable
private fun LineupScreenPreviewF_4_3_3_WIDE_AM() = AppPreview {
    val sampleState =
        LineupState(
            availablePlayers = emptyList(),
            selectedFormation = LineupFormation.F_4_3_3_WIDE_AM,
            fieldPositions = emptyMap(),
            positionAwaitingAssignment = null,
            isHost = true,
            isEditing = true,
            isEditable = true,
            isLoading = false,
            isSaving = false,
            errorMessage = null,
        )
    LineupScreen(
        state = sampleState,
        onIntent = {},
    )
}

@ScreenPreviews
@Composable
private fun LineupScreenPreviewF_4_3_3_WIDE_DM() = AppPreview {
    val sampleState =
        LineupState(
            availablePlayers = emptyList(),
            selectedFormation = LineupFormation.F_4_3_3_WIDE_DM,
            fieldPositions = emptyMap(),
            positionAwaitingAssignment = null,
            isHost = true,
            isEditing = true,
            isEditable = true,
            isLoading = false,
            isSaving = false,
            errorMessage = null,
        )
    LineupScreen(
        state = sampleState,
        onIntent = {},
    )
}

@ScreenPreviews
@Composable
private fun LineupScreenPreviewF_4_2_2_2() = AppPreview {
    val sampleState =
        LineupState(
            availablePlayers = emptyList(),
            selectedFormation = LineupFormation.F_4_2_2_2,
            fieldPositions = emptyMap(),
            positionAwaitingAssignment = null,
            isHost = true,
            isEditing = true,
            isEditable = true,
            isLoading = false,
            isSaving = false,
            errorMessage = null,
        )
    LineupScreen(
        state = sampleState,
        onIntent = {},
    )
}

@ScreenPreviews
@Composable
private fun LineupScreenPreviewF_3_4_1_2() = AppPreview {
    val sampleState =
        LineupState(
            availablePlayers = emptyList(),
            selectedFormation = LineupFormation.F_3_4_1_2,
            fieldPositions = emptyMap(),
            positionAwaitingAssignment = null,
            isHost = true,
            isEditing = true,
            isEditable = true,
            isLoading = false,
            isSaving = false,
            errorMessage = null,
        )
    LineupScreen(
        state = sampleState,
        onIntent = {},
    )
}

@ScreenPreviews
@Composable
private fun LineupScreenPreviewF_3_5_2() = AppPreview {
    val sampleState =
        LineupState(
            availablePlayers = emptyList(),
            selectedFormation = LineupFormation.F_3_5_2,
            fieldPositions = emptyMap(),
            positionAwaitingAssignment = null,
            isHost = true,
            isEditing = true,
            isEditable = true,
            isLoading = false,
            isSaving = false,
            errorMessage = null,
        )
    LineupScreen(
        state = sampleState,
        onIntent = {},
    )
}

@ComponentPreviews
@Composable
private fun FieldPositionItemPreview() = AppPreview {
    Surface {
        FieldPositionItem(
            positionId = LineupPositionId.GK,
            assignedPlayer = LineupPlayer(id = "preview", name = "Alex", position = "TW"),
            isEditable = true,
            isCurrentPlayerPosition = true,
            onClick = {},
            onReadOnlyClick = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun LineupPopulatedScreenPreview() {
    AppPreview { LineupScreen(previewLineupState(), {}) }
}

@ScreenPreviews
@Composable
private fun LineupPlayerScreenPreview() {
    AppPreview { LineupScreen(previewLineupState().copy(isHost = false, isEditable = false), {}) }
}

@ScreenPreviews
@Composable
private fun LineupPlayerSelectionDialogPreview() {
    AppPreview {
        LineupScreen(
            previewLineupState().copy(isEditing = true, positionAwaitingAssignment = LineupPositionId.ST),
            {},
        )
    }
}

@ComponentPreviews
@Composable
private fun FormationSelectorPreview() {
    AppPreview {
        LazyRow {
            item { FormationSelector(LineupFormation.F_4_2_3_1, {}) }
        }
    }
}
