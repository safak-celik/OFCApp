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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PollAction
import com.example.ofcapp.firebase.PollActionState
import com.example.ofcapp.firebase.PollEvent
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.isDesktop
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.a11y_selected
import ofcapp.composeapp.generated.resources.common_all
import ofcapp.composeapp.generated.resources.common_none
import ofcapp.composeapp.generated.resources.poll_participant_selection_count
import ofcapp.composeapp.generated.resources.poll_participant_selection_desc
import ofcapp.composeapp.generated.resources.poll_participant_selection_title
import ofcapp.composeapp.generated.resources.poll_start_button
import ofcapp.composeapp.generated.resources.poll_start_loading
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PollParticipantSelectionScreen(
    onBack: () -> Unit,
    onPollStarted: () -> Unit,
    viewModel: PollViewModel,
) {
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }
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
                    snackbarHostState.showSnackbar(actionState.message)
                    viewModel.onEvent(PollEvent.ConsumeActionState)
                }
            }

            else -> Unit
        }
    }

    Scaffold(
        containerColor = Color.White,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.White,
                    ),
                title = { Text(stringResource(Res.string.poll_participant_selection_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { padding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(DimensionsImplementation.spacing.spacingS),
            shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
            color = Color.White,
            shadowElevation = DimensionsImplementation.spacing.spacing3XS,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(DimensionsImplementation.spacing.spacingS),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS, Alignment.Top),
            ) {
                Text(
                    text = stringResource(Res.string.poll_participant_selection_desc),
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
                                Res.string.poll_participant_selection_count,
                                state.selectedParticipants.size,
                                state.availableParticipants.size,
                            ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row {
                        Text(
                            text = stringResource(Res.string.common_all),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier =
                                Modifier
                                    .clickable { viewModel.onEvent(PollEvent.SelectAllParticipants) }
                                    .padding(DimensionsImplementation.spacing.spacingXXS),
                        )
                        Text(
                            text = stringResource(Res.string.common_none),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier =
                                Modifier
                                    .clickable { viewModel.onEvent(PollEvent.ClearParticipantSelection) }
                                    .padding(DimensionsImplementation.spacing.spacingXXS),
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    ParticipantList(viewModel = viewModel)
                }

                // Der Button ist nun immer sichtbar über der BottomBar
                PrimaryButton(
                    text =
                        if (isStartLoading) {
                            stringResource(Res.string.poll_start_loading)
                        } else {
                            stringResource(Res.string.poll_start_button)
                        },
                    onClick = { viewModel.onEvent(PollEvent.StartPollAsHost) },
                    enabled = !isStartLoading && state.selectedParticipants.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun ParticipantList(viewModel: PollViewModel) {
    val isDesktopTarget = remember { isDesktop() }
    val availableParticipants = viewModel.state.availableParticipants
    val selectedParticipants = viewModel.state.selectedParticipants

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useTwoColumns = isDesktopTarget && maxWidth >= 560.dp && availableParticipants.size > 1

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = DimensionsImplementation.spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
        ) {
            if (useTwoColumns) {
                val rows = availableParticipants.chunked(2)
                items(rows, key = { row -> row.joinToString("|") }) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
                    ) {
                        row.forEach { playerName ->
                            Box(modifier = Modifier.weight(1f)) {
                                ParticipantItemCard(
                                    playerName = playerName,
                                    isSelected = playerName in selectedParticipants,
                                    onToggle = { viewModel.onEvent(PollEvent.ToggleParticipantSelection(playerName)) },
                                )
                            }
                        }

                        if (row.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(availableParticipants, key = { it }) { playerName ->
                    ParticipantItemCard(
                        playerName = playerName,
                        isSelected = playerName in selectedParticipants,
                        onToggle = { viewModel.onEvent(PollEvent.ToggleParticipantSelection(playerName)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ParticipantItemCard(
    playerName: String,
    isSelected: Boolean,
    onToggle: () -> Unit,
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) Color(0xFF66BB6A).copy(alpha = 0.12f) else Color.White,
        label = "backgroundAnimation",
    )

    val borderColor by animateColorAsState(
        targetValue = if (isSelected) Color(0xFF66BB6A) else Color.LightGray.copy(alpha = 0.4f),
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
                        vertical = DimensionsImplementation.spacing.spacingXS,
                    ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = playerName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isSelected) Color(0xFF66BB6A) else MaterialTheme.colorScheme.onSurface,
            )

            Box(
                modifier =
                    Modifier
                        .size(DimensionsImplementation.spacing.spacingM)
                        .clip(CircleShape)
                        .background(if (isSelected) Color(0xFF66BB6A) else Color.Transparent)
                        .border(
                            width = 2.dp,
                            color = if (isSelected) Color(0xFF66BB6A) else Color.LightGray.copy(alpha = 0.6f),
                            shape = CircleShape,
                        ),
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = stringResource(Res.string.a11y_selected),
                        tint = Color.White,
                        modifier = Modifier.size(DimensionsImplementation.spacing.spacingS),
                    )
                }
            }
        }
    }
}
