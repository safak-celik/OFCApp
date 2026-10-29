package com.example.ofcapp.presentation.lineup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.FeatureAnalyticsEvent
import com.example.ofcapp.components.buttons.FilterButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import com.example.ofcapp.utils.preview.ScreenPreviews
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.common_clear_text
import ofcapp.composeapp.generated.resources.lineup_cancel
import ofcapp.composeapp.generated.resources.lineup_no_players
import ofcapp.composeapp.generated.resources.lineup_player_assigned_elsewhere
import ofcapp.composeapp.generated.resources.lineup_player_dialog_title
import ofcapp.composeapp.generated.resources.lineup_player_search
import ofcapp.composeapp.generated.resources.lineup_player_search_empty
import ofcapp.composeapp.generated.resources.lineup_player_selected
import ofcapp.composeapp.generated.resources.lineup_position_empty
import ofcapp.composeapp.generated.resources.lineup_remove_player
import ofcapp.composeapp.generated.resources.lineup_share
import ofcapp.composeapp.generated.resources.lineup_share_button
import ofcapp.composeapp.generated.resources.lineup_share_failed
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
fun LineupScreen(
    state: LineupViewState,
    onEvent: (LineupEvent) -> Unit,
    modifier: Modifier = Modifier,
    onReadOnlyPlayerClick: (LineupPlayer) -> Unit = {},
) {
    val shareImage = rememberLineupImageSharer()
    LineupScreenContent(
        state,
        onEvent,
        shareImage = {
            AnalyticsManager.logEvent(FeatureAnalyticsEvent.LINEUP_SHARE_INVOKED)
            shareImage(it)
        },
        modifier = modifier,
        onReadOnlyPlayerClick = onReadOnlyPlayerClick,
    )
}

@Composable
internal fun LineupScreenContent(
    state: LineupViewState,
    onEvent: (LineupEvent) -> Unit,
    shareImage: suspend (ImageBitmap) -> Unit,
    modifier: Modifier = Modifier,
    onReadOnlyPlayerClick: (LineupPlayer) -> Unit = {},
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
    ) {
        if (state.isEditing) {
            FilterButton(
                options = LineupFormation.entries,
                selected = state.selectedFormation,
                label = { it.label },
                onSelected = { onEvent(LineupEvent.ChangeFormation(it)) },
            )
        }

        LineupFieldShare(
            state = state,
            shareImage = shareImage,
            onPositionClick = { onEvent(LineupEvent.PositionClicked(it)) },
            onReadOnlyPlayerClick = onReadOnlyPlayerClick,
        )
    }

    state.positionAwaitingAssignment?.let { positionId ->
        PlayerSelectionDialog(
            positionId = positionId,
            assignedPlayer = state.fieldPositions[positionId],
            assignments = state.fieldPositions,
            players = state.availablePlayers,
            onPlayerSelected = { onEvent(LineupEvent.PlayerSelected(it)) },
            onRemovePlayer = { onEvent(LineupEvent.RemovePlayerFromPosition(positionId)) },
            onDismiss = { onEvent(LineupEvent.DismissPlayerSelection) },
        )
    }
}

@Composable
private fun LineupFieldShare(
    state: LineupViewState,
    shareImage: suspend (ImageBitmap) -> Unit,
    onPositionClick: (LineupPositionId) -> Unit,
    onReadOnlyPlayerClick: (LineupPlayer) -> Unit,
) {
    val graphicsLayer = if (state.isHost) rememberGraphicsLayer() else null
    val scope = rememberCoroutineScope()
    var captureRequest by remember { mutableStateOf<CompletableDeferred<Unit>?>(null) }
    var shareError by remember { mutableStateOf<String?>(null) }
    val shareFailedMessage = stringResource(Res.string.lineup_share_failed)
    val shareDescription = stringResource(Res.string.lineup_share)
    DisposableEffect(state.isHost) {
        onDispose { captureRequest?.cancel() }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        FootballField(
            state = state,
            onPositionClick = onPositionClick,
            onReadOnlyPlayerClick = onReadOnlyPlayerClick,
            modifier = if (graphicsLayer != null) {
                Modifier.drawWithContent {
                    val request = captureRequest
                    if (request == null) {
                        drawContent()
                    } else {
                        graphicsLayer.record { this@drawWithContent.drawContent() }
                        drawLayer(graphicsLayer)
                        request.complete(Unit)
                    }
                }
            } else {
                Modifier
            },
        )
        if (graphicsLayer != null) {
            FilledTonalButton(
                enabled = captureRequest == null,
                onClick = {
                    val request = CompletableDeferred<Unit>()
                    captureRequest = request
                    scope.launch {
                        try {
                            request.await()
                            withFrameNanos { }
                            shareImage(graphicsLayer.toImageBitmap())
                            shareError = null
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            shareError = error.message ?: shareFailedMessage
                        } finally {
                            captureRequest = null
                        }
                    }
                },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.align(Alignment.TopEnd).padding(DimensionsImplementation.spacing.spacingXS)
                    .semantics { contentDescription = shareDescription },
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(DimensionsImplementation.spacing.spacingXXS))
                Text(stringResource(Res.string.lineup_share_button))
            }
        }
    }
    shareError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
}

@Composable
private fun FootballField(
    state: LineupViewState,
    onPositionClick: (LineupPositionId) -> Unit,
    onReadOnlyPlayerClick: (LineupPlayer) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier =
        modifier
            .fillMaxWidth()
            .height(520.dp)
            .clip(MaterialTheme.shapes.large)
            .background(
                Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f), MaterialTheme.colorScheme.surfaceContainerLow),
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
    val lineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)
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
            .clip(RoundedCornerShape(18.dp))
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
                color = if (isAssigned) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(18.dp),
            ).border(
                width = if (isCurrentPlayerPosition) 2.dp else 1.dp,
                shape = RoundedCornerShape(18.dp),
                color =
                if (isCurrentPlayerPosition) {
                    AppColors.PrimaryColor
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
            ).padding(DimensionsImplementation.spacing.spacing3XS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = if (isEditable && !isAssigned) Icons.Rounded.Add else Icons.Default.Person,
            contentDescription = null,
            tint = if (isAssigned || isEditable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = assignedPlayer?.name ?: positionId.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isAssigned) FontWeight.SemiBold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerSelectionDialog(
    positionId: LineupPositionId,
    assignedPlayer: LineupPlayer?,
    assignments: Map<LineupPositionId, LineupPlayer>,
    players: List<LineupPlayer>,
    onPlayerSelected: (LineupPlayer) -> Unit,
    onRemovePlayer: () -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember(positionId) { mutableStateOf("") }
    val filteredPlayers = remember(players, query) {
        val search = query.trim()
        if (search.isEmpty()) {
            players
        } else {
            players.filter { it.name.contains(search, ignoreCase = true) || it.position.contains(search, ignoreCase = true) }
        }
    }
    val positionByPlayerId = remember(assignments) {
        assignments.entries.associate { (position, player) -> player.id to position }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().imePadding().padding(
                DimensionsImplementation.spacing.spacingS,
            ),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
        ) {
            Text(
                text = stringResource(Res.string.lineup_player_dialog_title, positionId.label),
                style = AppTextStyles.headlineSmall(),
            )
            if (assignedPlayer != null) {
                Text(
                    text = stringResource(Res.string.lineup_player_selected, assignedPlayer.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text = stringResource(Res.string.lineup_position_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (players.isNotEmpty()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    label = { Text(stringResource(Res.string.lineup_player_search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.common_clear_text))
                            }
                        }
                    } else {
                        null
                    },
                )
            }
            if (filteredPlayers.isEmpty()) {
                Text(
                    text = stringResource(
                        if (players.isEmpty()) Res.string.lineup_no_players else Res.string.lineup_player_search_empty,
                    ),
                    style = AppTextStyles.bodyMedium(),
                    modifier = Modifier.padding(vertical = DimensionsImplementation.spacing.spacingM),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                    contentPadding = PaddingValues(vertical = DimensionsImplementation.spacing.spacingS),
                ) {
                    items(filteredPlayers, key = { it.id }) { player ->
                        val assignedPosition = positionByPlayerId[player.id]
                        val isSelected = player.id == assignedPlayer?.id
                        PlayerSelectionRow(
                            player = player,
                            isSelected = isSelected,
                            assignedElsewhere = assignedPosition?.takeIf { !isSelected && it != positionId },
                            onClick = { onPlayerSelected(player) },
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = DimensionsImplementation.spacing.spacingS),
                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (assignedPlayer != null) {
                    OutlinedButton(
                        onClick = onRemovePlayer,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Text(stringResource(Res.string.lineup_remove_player))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.lineup_cancel))
                }
            }
        }
    }
}

@Composable
private fun PlayerSelectionRow(
    player: LineupPlayer,
    isSelected: Boolean,
    assignedElsewhere: LineupPositionId?,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = when {
            isSelected -> MaterialTheme.colorScheme.primaryContainer
            assignedElsewhere != null -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            1.dp,
            when {
                isSelected -> MaterialTheme.colorScheme.primary
                assignedElsewhere != null -> MaterialTheme.colorScheme.secondary
                else -> MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = DimensionsImplementation.spacing.spacingXS,
                vertical = DimensionsImplementation.spacing.spacingXXS,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = if (assignedElsewhere != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(DimensionsImplementation.spacing.spacingXXS).size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = player.name,
                    style = AppTextStyles.bodyLargeSemiBold(),
                    color = if (assignedElsewhere != null) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                if (assignedElsewhere != null) {
                    Text(
                        text = stringResource(Res.string.lineup_player_assigned_elsewhere, assignedElsewhere.label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                } else if (player.position.isNotBlank()) {
                    Text(
                        text = player.position,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            RadioButton(selected = isSelected, onClick = null)
        }
    }
}

@ScreenPreviews
@Composable
private fun LineupScreenPreviewF_4_2_3_1() = AppPreview {
    val sampleState =
        LineupViewState(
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
        onEvent = {},
    )
}

@ScreenPreviews
@Composable
private fun LineupScreenPreviewF_4_5_1() = AppPreview {
    val sampleState =
        LineupViewState(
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
        onEvent = {},
    )
}

@ScreenPreviews
@Composable
private fun LineupScreenPreviewF_4_3_3() = AppPreview {
    val sampleState =
        LineupViewState(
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
        onEvent = {},
    )
}

@ScreenPreviews
@Composable
private fun LineupScreenPreviewF_4_3_3_WIDE_AM() = AppPreview {
    val sampleState =
        LineupViewState(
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
        onEvent = {},
    )
}

@ScreenPreviews
@Composable
private fun LineupScreenPreviewF_4_3_3_WIDE_DM() = AppPreview {
    val sampleState =
        LineupViewState(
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
        onEvent = {},
    )
}

@ScreenPreviews
@Composable
private fun LineupScreenPreviewF_4_4_2() = AppPreview {
    val sampleState =
        LineupViewState(
            availablePlayers = emptyList(),
            selectedFormation = LineupFormation.F_4_4_2,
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
        onEvent = {},
    )
}

@ScreenPreviews
@Composable
private fun LineupScreenPreviewF_4_2_2_2() = AppPreview {
    val sampleState =
        LineupViewState(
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
        onEvent = {},
    )
}

@ScreenPreviews
@Composable
private fun LineupScreenPreviewF_3_4_1_2() = AppPreview {
    val sampleState =
        LineupViewState(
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
        onEvent = {},
    )
}

@ScreenPreviews
@Composable
private fun LineupScreenPreviewF_3_5_2() = AppPreview {
    val sampleState =
        LineupViewState(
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
        onEvent = {},
    )
}

@ScreenPreviews
@Composable
private fun LineupScreenPreviewF_4_4_2_MID() = AppPreview {
    val sampleState =
        LineupViewState(
            availablePlayers = emptyList(),
            selectedFormation = LineupFormation.F_4_4_2_MID,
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
        onEvent = {},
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
private fun FormationFilterPreview() {
    AppPreview {
        FilterButton(
            options = LineupFormation.entries,
            selected = LineupFormation.F_4_2_3_1,
            label = { it.label },
            onSelected = {},
        )
    }
}
