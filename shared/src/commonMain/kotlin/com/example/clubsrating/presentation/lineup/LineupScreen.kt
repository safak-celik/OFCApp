package com.example.clubsrating.presentation.lineup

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.common_clear_text
import clubsrating.composeapp.generated.resources.lineup_cancel
import clubsrating.composeapp.generated.resources.lineup_no_players
import clubsrating.composeapp.generated.resources.lineup_player_assigned_elsewhere
import clubsrating.composeapp.generated.resources.lineup_player_dialog_title
import clubsrating.composeapp.generated.resources.lineup_player_done
import clubsrating.composeapp.generated.resources.lineup_player_search
import clubsrating.composeapp.generated.resources.lineup_player_search_empty
import clubsrating.composeapp.generated.resources.lineup_player_selected
import clubsrating.composeapp.generated.resources.lineup_position_empty
import clubsrating.composeapp.generated.resources.lineup_remove_player
import clubsrating.composeapp.generated.resources.lineup_share_failed
import com.example.clubsrating.components.AppModalBottomSheet
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.components.error.ReportActionError
import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.AppColors
import com.example.clubsrating.utils.AppTextStyles
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import com.example.clubsrating.utils.preview.ScreenPreviews
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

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
        shareImage = shareImage,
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
        if (state.isLibraryEnabled) LineupPresetControls(state, onEvent)

        LineupFieldShare(
            state = state,
            shareImage = shareImage,
            onShareFinished = { onEvent(LineupEvent.ShareLineupFinished) },
            onPositionClick = { onEvent(LineupEvent.PositionClicked(it)) },
            onReadOnlyPlayerClick = onReadOnlyPlayerClick,
        )
    }

    // While editing, the editor on top of this shows the picker.
    if (!state.isEditing) LineupPlayerPicker(state, onEvent)
}

/** The sheet for choosing the player of the position that was tapped. */
@Composable
internal fun LineupPlayerPicker(
    state: LineupViewState,
    onEvent: (LineupEvent) -> Unit,
) {
    val positionId = state.positionAwaitingAssignment ?: return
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

@Composable
private fun LineupFieldShare(
    state: LineupViewState,
    shareImage: suspend (ImageBitmap) -> Unit,
    onShareFinished: () -> Unit,
    onPositionClick: (LineupPositionId) -> Unit,
    onReadOnlyPlayerClick: (LineupPlayer) -> Unit,
) {
    val graphicsLayer = if (state.isHost) rememberGraphicsLayer() else null
    var captureRequest by remember { mutableStateOf<CompletableDeferred<Unit>?>(null) }
    var shareFailures by remember { mutableIntStateOf(0) }
    var hasShareFailed by remember { mutableStateOf(false) }
    var handledShareRequestId by remember { mutableStateOf(state.shareRequestId) }

    LaunchedEffect(state.shareRequestId) {
        if (state.shareRequestId == handledShareRequestId) return@LaunchedEffect
        handledShareRequestId = state.shareRequestId
        if (graphicsLayer == null) {
            onShareFinished()
            return@LaunchedEffect
        }

        val request = CompletableDeferred<Unit>()
        captureRequest = request
        try {
            request.await()
            withFrameNanos { }
            shareImage(graphicsLayer.toImageBitmap())
            hasShareFailed = false
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            shareFailures++
            hasShareFailed = true
        } finally {
            captureRequest = null
            onShareFinished()
        }
    }

    DisposableEffect(state.isHost) {
        onDispose { captureRequest?.cancel() }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val isTabletLayout = maxWidth >= 600.dp
        Box(modifier = Modifier.widthIn(max = if (isTabletLayout) 500.dp else 420.dp).fillMaxWidth()) {
            FootballField(
                state = state,
                onPositionClick = onPositionClick,
                onReadOnlyPlayerClick = onReadOnlyPlayerClick,
                isTabletLayout = isTabletLayout,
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
        }
    }
    ReportActionError(
        key = "lineup_share",
        error = if (hasShareFailed) ScreenError(AppError.UNKNOWN, description = Res.string.lineup_share_failed) else null,
        occurrence = shareFailures,
        onDismiss = { hasShareFailed = false },
    )
}

/** [fillHeight] makes the field as tall as its parent instead of giving it its own height. */
@Composable
internal fun FootballField(
    state: LineupViewState,
    onPositionClick: (LineupPositionId) -> Unit,
    onReadOnlyPlayerClick: (LineupPlayer) -> Unit,
    isTabletLayout: Boolean,
    modifier: Modifier = Modifier,
    fillHeight: Boolean = false,
) {
    BoxWithConstraints(
        modifier =
        modifier
            .fillMaxWidth()
            .then(
                when {
                    fillHeight -> Modifier.fillMaxSize()
                    isTabletLayout -> Modifier.aspectRatio(1f / 1.5f)
                    else -> Modifier.height(520.dp)
                },
            )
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
            textAlign = TextAlign.Center,
            style = AppTextStyles.bodyMediumSemiBold(),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 2,
            modifier = Modifier
                .widthIn(max = 100.dp)
                .align(Alignment.TopStart)
                .padding(DimensionsImplementation.spacing.spacingXS),
        )

        val itemWidth = FIELD_ITEM_WIDTH
        val markerCenterOffset = FIELD_MARKER_CENTER_OFFSET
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
                            x = (constraints.maxWidth * fieldPosition.x - itemWidth.toPx() / 2f).roundToInt(),
                            y = (constraints.maxHeight * fieldPosition.y - markerCenterOffset.toPx()).roundToInt(),
                        )
                    }.size(itemWidth, FIELD_ITEM_HEIGHT),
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
    val primary = MaterialTheme.colorScheme.primary
    val lineColor = primary.copy(alpha = 0.32f)
    val stripeColor = primary.copy(alpha = 0.05f)
    Canvas(modifier = modifier) {
        val stroke = 2.dp.toPx()
        val penaltyBoxDepth = size.height * 0.15f
        val goalBoxDepth = size.height * 0.06f
        val spotRadius = 3.dp.toPx()
        val penaltySpotY = penaltyBoxDepth * 0.72f

        // Mown stripes across the pitch.
        val stripeHeight = size.height / PITCH_STRIPES
        for (index in 0 until PITCH_STRIPES step 2) {
            drawRect(color = stripeColor, topLeft = Offset(0f, stripeHeight * index), size = Size(size.width, stripeHeight))
        }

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
        drawCircle(color = lineColor, radius = spotRadius, center = Offset(size.width / 2f, size.height / 2f))

        // Penalty box, goal box, penalty spot and the arc outside the box, mirrored for both ends.
        val arcRadius = size.width * 0.12f
        val boxToSpot = penaltyBoxDepth - penaltySpotY
        val arcAngle = if (arcRadius > boxToSpot) (asin(boxToSpot / arcRadius) * 180f / PI.toFloat()) else null
        listOf(true, false).forEach { isTop ->
            val boxTop = if (isTop) stroke else size.height - stroke - penaltyBoxDepth
            val goalTop = if (isTop) stroke else size.height - stroke - goalBoxDepth
            val spotY = if (isTop) stroke + penaltySpotY else size.height - stroke - penaltySpotY
            drawRect(
                color = lineColor,
                topLeft = Offset(size.width * 0.25f, boxTop),
                size = Size(size.width * 0.5f, penaltyBoxDepth),
                style = Stroke(width = stroke),
            )
            drawRect(
                color = lineColor,
                topLeft = Offset(size.width * 0.38f, goalTop),
                size = Size(size.width * 0.24f, goalBoxDepth),
                style = Stroke(width = stroke),
            )
            drawCircle(color = lineColor, radius = spotRadius, center = Offset(size.width / 2f, spotY))
            if (arcAngle != null) {
                drawArc(
                    color = lineColor,
                    startAngle = if (isTop) arcAngle else 180f + arcAngle,
                    sweepAngle = 180f - 2f * arcAngle,
                    useCenter = false,
                    topLeft = Offset(size.width / 2f - arcRadius, spotY - arcRadius),
                    size = Size(arcRadius * 2f, arcRadius * 2f),
                    style = Stroke(width = stroke),
                )
            }
        }
    }
}

/** A player marker: a round badge with the position and, once a player is assigned, the name under it. */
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
    val primary = MaterialTheme.colorScheme.primary

    Column(
        modifier =
        modifier
            .clip(RoundedCornerShape(16.dp))
            .focusRing(RoundedCornerShape(12.dp)).clickable(
                enabled = isClickable,
                role = Role.Button,
                onClick = {
                    if (isEditable) {
                        onClick()
                    } else {
                        onReadOnlyClick()
                    }
                },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        // Top aligned: the marker keeps its place when the name wraps to a second line.
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing4XS, Alignment.Top),
    ) {
        Box(
            modifier = Modifier
                .size(MARKER_SIZE)
                // The ring marks the position of the signed-in player.
                .then(if (isCurrentPlayerPosition) Modifier.border(2.dp, AppColors.PrimaryColor, CircleShape) else Modifier)
                .padding(if (isCurrentPlayerPosition) 3.dp else 0.dp)
                .background(
                    color = if (isAssigned) primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    shape = CircleShape,
                )
                .then(if (isAssigned) Modifier else Modifier.border(1.5.dp, primary.copy(alpha = 0.5f), CircleShape)),
            contentAlignment = Alignment.Center,
        ) {
            when {
                isAssigned -> Text(
                    text = positionId.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 1,
                )
                else -> Icon(
                    imageVector = if (isEditable) Icons.Rounded.Add else Icons.Default.Person,
                    contentDescription = null,
                    tint = if (isEditable) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        // The position stays readable next to an empty marker, and the name tells who plays there.
        Text(
            text = assignedPlayer?.name ?: positionId.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isAssigned) FontWeight.SemiBold else FontWeight.Medium,
            color = if (isAssigned) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(
                horizontal = DimensionsImplementation.spacing.spacing2XS,
                vertical = DimensionsImplementation.spacing.spacing4XS,
            ),
        )
    }
}

private const val SELECTION_GUARD_MILLIS = 350L
private const val PITCH_STRIPES = 10
private val MARKER_SIZE = 44.dp
private val FIELD_ITEM_WIDTH = 72.dp

// Room for the marker and a name on two lines.
private val FIELD_ITEM_HEIGHT = 92.dp

// Distance from the top of an item to the centre of its marker that keeps a one-line name centred on the formation spot.
private val FIELD_MARKER_CENTER_OFFSET = 35.dp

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
    val focusManager = LocalFocusManager.current
    // The sheet moves on to the next position under the finger, so the second tap of a double tap must not assign.
    var acceptsSelection by remember(positionId) { mutableStateOf(false) }
    LaunchedEffect(positionId) {
        delay(SELECTION_GUARD_MILLIS.milliseconds)
        acceptsSelection = true
    }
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

    AppModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().imePadding().padding(
                DimensionsImplementation.spacing.spacingS,
            ),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
        ) {
            Text(
                text = stringResource(Res.string.lineup_player_dialog_title, positionId.label),
                modifier = Modifier.semantics { heading() },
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
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    shape = MaterialTheme.shapes.medium,
                    label = { Text(stringResource(Res.string.lineup_player_search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }, modifier = Modifier.focusRing(CircleShape)) {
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
                            onClick = { if (acceptsSelection) onPlayerSelected(player) },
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
                        modifier = Modifier.focusRing(CircleShape),
                    ) {
                        Text(stringResource(Res.string.lineup_remove_player))
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.focusRing(CircleShape)) {
                    Text(stringResource(if (assignedPlayer == null) Res.string.lineup_player_done else Res.string.lineup_cancel))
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
    val style = appDesignStyle()
    val accent = if (assignedElsewhere != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    Surface(
        modifier = Modifier.fillMaxWidth().focusRing(
            RoundedCornerShape(12.dp),
        ).selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = when {
            isSelected -> style.selectionCardSelectedColor
            assignedElsewhere != null -> MaterialTheme.colorScheme.secondaryContainer
            else -> style.containerColor
        },
        border = BorderStroke(
            1.dp,
            when {
                isSelected -> style.selectionCardSelectedBorderColor
                assignedElsewhere != null -> MaterialTheme.colorScheme.secondary
                else -> style.selectionCardBorderColor
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .drawBehind { drawRect(style.glossBrush) }
                .padding(
                    horizontal = DimensionsImplementation.spacing.spacingXS,
                    vertical = DimensionsImplementation.spacing.spacingXXS,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            Box(
                modifier = Modifier.size(36.dp).background(accent.copy(alpha = 0.15f), CircleShape).clearAndSetSemantics {},
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = player.name.trim().firstOrNull()?.uppercase().orEmpty(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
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

@Composable
private fun LineupScreenFormationPreview(formation: LineupFormation) {
    AppPreview {
        LineupEditorScreen(
            state = previewLineupState(formation).copy(isEditing = true, isHost = true, isEditable = true),
            onEvent = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun PreviewF_4_2_1_3() = LineupScreenFormationPreview(LineupFormation.F_4_2_1_3)

@ScreenPreviews
@Composable
private fun PreviewF_4_3_1_2() = LineupScreenFormationPreview(LineupFormation.F_4_3_1_2)

@ScreenPreviews
@Composable
private fun PreviewF_4_4_1_1() = LineupScreenFormationPreview(LineupFormation.F_4_4_1_1)

@ScreenPreviews
@Composable
private fun PreviewF_4_1_2_1_2_NARROW() = LineupScreenFormationPreview(LineupFormation.F_4_1_2_1_2_NARROW)

@ScreenPreviews
@Composable
private fun PreviewF_4_3_3_HOLDING() = LineupScreenFormationPreview(LineupFormation.F_4_3_3_HOLDING)

@ScreenPreviews
@Composable
private fun PreviewF_4_3_3_WIDE_AM() = LineupScreenFormationPreview(LineupFormation.F_4_3_3_WIDE_AM)

@ScreenPreviews
@Composable
private fun PreviewF_4_2_3_1() = LineupScreenFormationPreview(LineupFormation.F_4_2_3_1_WIDE)

@ScreenPreviews
@Composable
private fun PreviewF_4_4_2_MID() = LineupScreenFormationPreview(LineupFormation.F_4_4_2_MID)

@ScreenPreviews
@Composable
private fun PreviewF_4_1_2_1_2_WIDE() = LineupScreenFormationPreview(LineupFormation.F_4_1_2_1_2_WIDE)

@ScreenPreviews
@Composable
private fun PreviewF_4_2_3_1_NARROW() = LineupScreenFormationPreview(LineupFormation.F_4_2_3_1)

@ScreenPreviews
@Composable
private fun PreviewF_4_3_2_1() = LineupScreenFormationPreview(LineupFormation.F_4_3_2_1)

@ScreenPreviews
@Composable
private fun PreviewF_4_1_4_1() = LineupScreenFormationPreview(LineupFormation.F_4_1_4_1)

@ScreenPreviews
@Composable
private fun PreviewF_4_3_3_WIDE_DM() = LineupScreenFormationPreview(LineupFormation.F_4_3_3_WIDE_DM)

@ScreenPreviews
@Composable
private fun PreviewF_4_2_2_2() = LineupScreenFormationPreview(LineupFormation.F_4_2_2_2)

@ScreenPreviews
@Composable
private fun PreviewF_4_3_3() = LineupScreenFormationPreview(LineupFormation.F_4_3_3)

@ScreenPreviews
@Composable
private fun PreviewF_4_4_2_HOLDING() = LineupScreenFormationPreview(LineupFormation.F_4_4_2_HOLDING)

@ScreenPreviews
@Composable
private fun PreviewF_4_2_4() = LineupScreenFormationPreview(LineupFormation.F_4_2_4)

@ScreenPreviews
@Composable
private fun PreviewF_4_1_3_2() = LineupScreenFormationPreview(LineupFormation.F_4_1_3_2)

@ScreenPreviews
@Composable
private fun PreviewF_4_5_1() = LineupScreenFormationPreview(LineupFormation.F_4_5_1)

@ScreenPreviews
@Composable
private fun PreviewF_3_5_2() = LineupScreenFormationPreview(LineupFormation.F_3_5_2)

@ScreenPreviews
@Composable
private fun PreviewF_4_5_1_FLAT() = LineupScreenFormationPreview(LineupFormation.F_4_5_1_FLAT)

@ScreenPreviews
@Composable
private fun PreviewF_5_2_1_2() = LineupScreenFormationPreview(LineupFormation.F_5_2_1_2)

@ScreenPreviews
@Composable
private fun PreviewF_3_4_1_2() = LineupScreenFormationPreview(LineupFormation.F_3_4_1_2)

@ScreenPreviews
@Composable
private fun PreviewF_5_3_2() = LineupScreenFormationPreview(LineupFormation.F_5_3_2)

@ScreenPreviews
@Composable
private fun PreviewF_3_4_2_1() = LineupScreenFormationPreview(LineupFormation.F_3_4_2_1)

@ScreenPreviews
@Composable
private fun PreviewF_5_2_3() = LineupScreenFormationPreview(LineupFormation.F_5_2_3)

@ScreenPreviews
@Composable
private fun PreviewF_5_4_1() = LineupScreenFormationPreview(LineupFormation.F_5_4_1)

@ScreenPreviews
@Composable
private fun PreviewF_3_4_3() = LineupScreenFormationPreview(LineupFormation.F_3_4_3)

@ScreenPreviews
@Composable
private fun PreviewF_3_1_4_2() = LineupScreenFormationPreview(LineupFormation.F_3_1_4_2)

@ScreenPreviews
@Composable
private fun PreviewF_4_4_2() = LineupScreenFormationPreview(LineupFormation.F_4_4_2)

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
