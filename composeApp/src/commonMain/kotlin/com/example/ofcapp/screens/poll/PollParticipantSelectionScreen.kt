package com.example.ofcapp.screens.poll

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.application.withAdditionalBottomPadding
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SelectableButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PollAction
import com.example.ofcapp.firebase.PollActionState
import com.example.ofcapp.firebase.PollEvent
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.isDesktop
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.isAppInDarkTheme
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.a11y_selected
import ofcapp.composeapp.generated.resources.common_all
import ofcapp.composeapp.generated.resources.common_none
import ofcapp.composeapp.generated.resources.poll_participant_selection_count
import ofcapp.composeapp.generated.resources.poll_participant_selection_desc
import ofcapp.composeapp.generated.resources.poll_start_button
import ofcapp.composeapp.generated.resources.poll_start_loading
import org.jetbrains.compose.resources.stringResource

@Composable
fun PollParticipantSelectionScreen(
    onPollStarted: () -> Unit,
    viewModel: PollViewModel,
) {
    val state = viewModel.state
    val isStartLoading =
        state.actionState is PollActionState.Loading &&
            state.actionState.action == PollAction.START_POLL

    LaunchedEffect(state.actionState) {
        when (val actionState = state.actionState) {
            is PollActionState.Success -> {
                if (actionState.action == PollAction.START_POLL) {
                    viewModel.onEvent(PollEvent.ConsumeActionState)
                    onPollStarted()
                }
            }

            is PollActionState.Failure -> {
                if (actionState.action == PollAction.START_POLL) {
                    viewModel.onEvent(PollEvent.ConsumeActionState)
                }
            }

            else -> Unit
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(bottom = DimensionsImplementation.spacing.spacingS),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS, Alignment.Top),
        ) {
            ParticipantList(
                viewModel = viewModel,
                isStartLoading = isStartLoading,
            )
        }
    }
}

@Composable
fun ParticipantList(
    viewModel: PollViewModel,
    isStartLoading: Boolean,
) {
    val isDesktopTarget = remember { isDesktop() }
    val availableParticipants = remember(viewModel.state.availableParticipants) { viewModel.state.availableParticipants.sortedBy { it.lowercase() } }
    val selectedParticipants = viewModel.state.selectedParticipants
    val selectedParticipantsSet = remember(selectedParticipants) { selectedParticipants.toSet() }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useTwoColumns = viewModel.shouldUseTwoColumns(isDesktopTarget, maxWidth, availableParticipants.size)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = DimensionsImplementation.spacing.spacingS)
                .withAdditionalBottomPadding(LocalFloatingBottomBarInset.current),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            item {
                Text(
                    text = stringResource(Res.string.poll_participant_selection_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text =
                        stringResource(
                            Res.string.poll_participant_selection_count,
                            viewModel.state.selectedParticipants.size,
                            viewModel.state.availableParticipants.size,
                        ),
                        style = AppTextStyles.titleMediumSemiBold(),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                    ) {
                        SelectableButton(
                            text = stringResource(Res.string.common_all),
                            isSelected =
                            viewModel.state.selectedParticipants.size == viewModel.state.availableParticipants.size &&
                                viewModel.state.availableParticipants.isNotEmpty(),
                            onSelected = { viewModel.onEvent(PollEvent.SelectAllParticipants) },
                        )
                        SelectableButton(
                            text = stringResource(Res.string.common_none),
                            isSelected = viewModel.state.selectedParticipants.isEmpty(),
                            onSelected = { viewModel.onEvent(PollEvent.ClearParticipantSelection) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
            }

            if (useTwoColumns) {
                val rows = availableParticipants.chunked(2)
                items(
                    items = rows,
                    key = { row -> row.firstOrNull() ?: "empty-row" },
                    contentType = { "participant_row" },
                ) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
                    ) {
                        row.forEach { playerName ->
                            Box(modifier = Modifier.weight(1f)) {
                                ParticipantItemCard(
                                    playerName = playerName,
                                    isSelected = playerName in selectedParticipantsSet,
                                    onToggle = { viewModel.onEvent(PollEvent.ToggleParticipantSelection(playerName)) },
                                    viewModel = viewModel,
                                )
                            }
                        }

                        if (row.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(
                    items = availableParticipants,
                    key = { it },
                    contentType = { "participant_item" },
                ) { playerName ->
                    ParticipantItemCard(
                        playerName = playerName,
                        isSelected = playerName in selectedParticipantsSet,
                        onToggle = { viewModel.onEvent(PollEvent.ToggleParticipantSelection(playerName)) },
                        viewModel = viewModel,
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
                }
                item {
                    PrimaryButton(
                        text =
                        if (isStartLoading) {
                            stringResource(Res.string.poll_start_loading)
                        } else {
                            stringResource(Res.string.poll_start_button)
                        },
                        onClick = { viewModel.onEvent(PollEvent.StartPollAsHost) },
                        enabled = !isStartLoading && viewModel.state.selectedParticipants.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
 fun ParticipantItemCard(
    playerName: String,
    isSelected: Boolean,
    onToggle: () -> Unit,
    viewModel: PollViewModel,
) {
    val colorState = remember(isSelected) { viewModel.calculateParticipantItemColors(isSelected) }
    val isDark = isAppInDarkTheme()

    val resolvedBackgroundColor = if (!isSelected && isDark) AppColors.NeutralCharcoal else colorState.backgroundColor
    val resolvedBorderColor = if (!isSelected && isDark) Color.White.copy(alpha = 0.6f) else colorState.borderColor

    val backgroundColor by animateColorAsState(
        targetValue = resolvedBackgroundColor,
        label = "backgroundAnimation",
    )

    val borderColor by animateColorAsState(
        targetValue = resolvedBorderColor,
        label = "borderAnimation",
    )

    Surface(
        modifier =
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DimensionsImplementation.spacing.spacingXS))
            .clickable { onToggle() },
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingXS),
        border = BorderStroke(1.dp, borderColor),
        color = backgroundColor,
        tonalElevation = if (isSelected) 2.dp else 0.dp,
    ) {
        Row(
            modifier =
            Modifier
                .padding(
                    horizontal = DimensionsImplementation.spacing.spacingS,
                    vertical = DimensionsImplementation.spacing.spacingS,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = playerName,
                style = if (isSelected) AppTextStyles.bodyLargeSemiBold() else MaterialTheme.typography.bodyLarge,
                color = colorState.textColor,
            )

            Box(
                modifier =
                Modifier
                    .size(DimensionsImplementation.spacing.spacingM)
                    .clip(CircleShape)
                    .background(if (isSelected) AppColors.PrimaryGreen else Color.Transparent)
                    .border(
                        width = 1.dp,
                        color = if (isSelected) AppColors.PrimaryGreen else Color.LightGray.copy(alpha = 0.6f),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = stringResource(Res.string.a11y_selected),
                        tint = Color.White,
                        modifier = Modifier.size(DimensionsImplementation.spacing.spacingS),
                    )
                }
            }
        }
    }
}
