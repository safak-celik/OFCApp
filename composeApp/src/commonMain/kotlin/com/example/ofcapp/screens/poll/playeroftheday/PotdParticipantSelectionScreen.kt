package com.example.ofcapp.screens.poll.playeroftheday

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SelectableButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PotdAction
import com.example.ofcapp.firebase.PotdActionState
import com.example.ofcapp.firebase.PotdEvent
import com.example.ofcapp.firebase.PotdViewModel
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.isAppInDarkTheme
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.a11y_selected
import ofcapp.composeapp.generated.resources.common_all
import ofcapp.composeapp.generated.resources.common_none
import ofcapp.composeapp.generated.resources.potd_participants_desc
import ofcapp.composeapp.generated.resources.potd_participants_selected_count
import ofcapp.composeapp.generated.resources.potd_start_button
import ofcapp.composeapp.generated.resources.potd_start_loading
import org.jetbrains.compose.resources.stringResource
import kotlin.collections.sortedBy

@Composable
fun PotdParticipantSelectionScreen(
    onPotdStarted: () -> Unit,
    viewModel: PotdViewModel,
) {
    val state = viewModel.state
    val floatingBottomBarInset = LocalFloatingBottomBarInset.current
    val sortedAvailableParticipants = remember(state.availableParticipants) { state.availableParticipants.sortedBy { it.lowercase() } }
    val isStartLoading =
        state.actionState is PotdActionState.Loading &&
            state.actionState.action == PotdAction.START_POTD
    val isDark = isAppInDarkTheme()
    val selectedParticipantsSet = remember(state.selectedParticipants) { state.selectedParticipants.toSet() }

    LaunchedEffect(state.actionState) {
        when (val actionState = state.actionState) {
            is PotdActionState.Success -> {
                if (actionState.action == PotdAction.START_POTD) {
                    viewModel.onEvent(PotdEvent.ConsumeActionState)
                    onPotdStarted()
                }
            }

            is PotdActionState.Failure -> {
                if (actionState.action == PotdAction.START_POTD) {
                    viewModel.onEvent(PotdEvent.ConsumeActionState)
                }
            }

            else -> Unit
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier =
            Modifier
                .fillMaxSize().padding(bottom = DimensionsImplementation.spacing.spacingS + floatingBottomBarInset),
        ) {
            Text(
                text = stringResource(Res.string.potd_participants_desc),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text =
                    stringResource(
                        Res.string.potd_participants_selected_count,
                        state.selectedParticipants.size,
                        state.availableParticipants.size,
                    ),
                    style = AppTextStyles.titleMediumSemiBold(),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                ) {
                    SelectableButton(
                        text = stringResource(Res.string.common_all),
                        isSelected = state.selectedParticipants.size == state.availableParticipants.size && state.availableParticipants.isNotEmpty(),
                        onSelected = { viewModel.onEvent(PotdEvent.SelectAllParticipants) },
                    )
                    SelectableButton(
                        text = stringResource(Res.string.common_none),
                        isSelected = state.selectedParticipants.isEmpty(),
                        onSelected = { viewModel.onEvent(PotdEvent.ClearParticipantSelection) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
            Box(modifier = Modifier.weight(1f)) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = floatingBottomBarInset),
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                ) {
                    items(
                        items = sortedAvailableParticipants,
                        key = { it },
                        contentType = { "potd_participant_item" },
                    ) { playerName ->
                        val isSelected = playerName in selectedParticipantsSet

                        val backgroundColor by animateColorAsState(
                            targetValue =
                            if (isSelected) {
                                AppColors.PrimaryGreen.copy(alpha = 0.12f)
                            } else if (isDark) {
                                AppColors.NeutralCharcoal
                            } else {
                                Color.White
                            },
                            label = "potdBackgroundAnimation",
                        )

                        val borderColor by animateColorAsState(
                            targetValue =
                            if (isSelected) {
                                AppColors.PrimaryGreen
                            } else if (isDark) {
                                Color.White.copy(alpha = 0.6f)
                            } else {
                                Color.LightGray.copy(alpha = 0.4f)
                            },
                            label = "potdBorderAnimation",
                        )

                        Surface(
                            modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(DimensionsImplementation.spacing.spacingXS))
                                .clickable {
                                    viewModel.onEvent(PotdEvent.ToggleParticipantSelection(playerName))
                                },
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
                                        vertical = DimensionsImplementation.spacing.spacingXS,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = playerName,
                                    style = if (isSelected) AppTextStyles.bodyLargeSemiBold() else MaterialTheme.typography.bodyLarge,
                                    color =
                                    if (isSelected) {
                                        AppColors.PrimaryGreen
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )

                                Box(
                                    modifier =
                                    Modifier
                                        .size(DimensionsImplementation.spacing.spacingM)
                                        .clip(CircleShape)
                                        .background(if (isSelected) AppColors.PrimaryGreen else Color.Transparent)
                                        .border(
                                            width = 2.dp,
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
                }
            }

            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))

            PrimaryButton(
                text =
                if (isStartLoading) {
                    stringResource(Res.string.potd_start_loading)
                } else {
                    stringResource(Res.string.potd_start_button)
                },
                onClick = { viewModel.onEvent(PotdEvent.StartPotdAsHost) },
                enabled = !isStartLoading && state.selectedParticipants.size >= 2,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
