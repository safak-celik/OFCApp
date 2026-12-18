package com.example.clubsrating.feature.team.presentation.registration

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.account_error
import clubsrating.composeapp.generated.resources.team_open_button
import clubsrating.composeapp.generated.resources.team_reg_club
import clubsrating.composeapp.generated.resources.team_reg_confirm_description
import clubsrating.composeapp.generated.resources.team_reg_confirm_title
import clubsrating.composeapp.generated.resources.team_reg_continue
import clubsrating.composeapp.generated.resources.team_reg_dispute_description
import clubsrating.composeapp.generated.resources.team_reg_dispute_label
import clubsrating.composeapp.generated.resources.team_reg_dispute_open
import clubsrating.composeapp.generated.resources.team_reg_dispute_send
import clubsrating.composeapp.generated.resources.team_reg_dispute_sent_description
import clubsrating.composeapp.generated.resources.team_reg_dispute_sent_title
import clubsrating.composeapp.generated.resources.team_reg_done_button
import clubsrating.composeapp.generated.resources.team_reg_done_description
import clubsrating.composeapp.generated.resources.team_reg_done_title
import clubsrating.composeapp.generated.resources.team_reg_error_club_not_found
import clubsrating.composeapp.generated.resources.team_reg_error_dispute_limit
import clubsrating.composeapp.generated.resources.team_reg_error_invalid
import clubsrating.composeapp.generated.resources.team_reg_error_no_results
import clubsrating.composeapp.generated.resources.team_reg_error_not_verified
import clubsrating.composeapp.generated.resources.team_reg_error_owner_taken
import clubsrating.composeapp.generated.resources.team_reg_error_players
import clubsrating.composeapp.generated.resources.team_reg_error_search
import clubsrating.composeapp.generated.resources.team_reg_error_team_taken
import clubsrating.composeapp.generated.resources.team_reg_error_unavailable
import clubsrating.composeapp.generated.resources.team_reg_platform
import clubsrating.composeapp.generated.resources.team_reg_player
import clubsrating.composeapp.generated.resources.team_reg_player_description
import clubsrating.composeapp.generated.resources.team_reg_player_manual
import clubsrating.composeapp.generated.resources.team_reg_player_title
import clubsrating.composeapp.generated.resources.team_reg_quota
import clubsrating.composeapp.generated.resources.team_reg_quota_full
import clubsrating.composeapp.generated.resources.team_reg_search_description
import clubsrating.composeapp.generated.resources.team_reg_search_hint
import clubsrating.composeapp.generated.resources.team_reg_search_label
import clubsrating.composeapp.generated.resources.team_reg_title
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.components.LoadingSpinner
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.components.buttons.SecondaryButton
import com.example.clubsrating.components.error.ReportActionError
import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.feature.team.domain.registration.EaClub
import com.example.clubsrating.feature.team.domain.registration.RegisteredTeam
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun TeamRegistrationRoot(
    viewModel: TeamRegistrationViewModel,
    onFinished: () -> Unit,
    onExit: () -> Unit,
) {
    TrackScreenView(AnalyticsScreen.REGISTER_TEAM)
    val state = viewModel.state
    val currentOnExit by rememberUpdatedState(onExit)
    val currentOnFinished by rememberUpdatedState(onFinished)
    LaunchedEffect(state.isFinishRequested) {
        if (!state.isFinishRequested) return@LaunchedEffect
        viewModel.onEvent(TeamRegistrationEvent.ConsumeFinish)
        currentOnFinished()
    }
    LaunchedEffect(state.isExitRequested) {
        if (!state.isExitRequested) return@LaunchedEffect
        viewModel.onEvent(TeamRegistrationEvent.ConsumeExit)
        currentOnExit()
    }
    TeamRegistrationScreen(state = state, onEvent = viewModel::onEvent, onFinished = onFinished)
}

@Composable
internal fun TeamRegistrationScreen(
    state: TeamRegistrationViewState,
    onEvent: (TeamRegistrationEvent) -> Unit,
    onFinished: () -> Unit,
) {
    ReportActionError(
        key = "team_registration",
        error = state.failure?.takeIf { state.message == TeamRegistrationMessage.ERROR }?.let { ScreenError(it.error) },
        occurrence = state.failure?.id,
        onDismiss = { onEvent(TeamRegistrationEvent.DismissError) },
    )
    Column(
        modifier = Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
            .padding(vertical = DimensionsImplementation.spacing.spacingS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
    ) {
        when (state.step) {
            TeamRegistrationStep.SEARCH -> SearchStep(state, onEvent)
            TeamRegistrationStep.PLAYER -> PlayerStep(state, onEvent)
            TeamRegistrationStep.CONFIRM -> ConfirmStep(state, onEvent)
            TeamRegistrationStep.DONE -> {
                AppStateHeader(
                    title = stringResource(Res.string.team_reg_done_title),
                    description = stringResource(Res.string.team_reg_done_description, state.registeredTeam?.displayName.orEmpty()),
                    icon = Icons.Rounded.Check,
                )
                PrimaryButton(
                    text = stringResource(Res.string.team_open_button),
                    enabled = !state.isBusy,
                    isLoading = state.isBusy,
                    onClick = { onEvent(TeamRegistrationEvent.OpenTeam) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            TeamRegistrationStep.DISPUTE -> DisputeStep(state, onEvent)
            TeamRegistrationStep.DISPUTE_SENT -> {
                AppStateHeader(
                    title = stringResource(Res.string.team_reg_dispute_sent_title),
                    description = stringResource(Res.string.team_reg_dispute_sent_description),
                    icon = Icons.Rounded.Check,
                )
                PrimaryButton(
                    text = stringResource(Res.string.team_reg_done_button),
                    onClick = onFinished,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun SearchStep(
    state: TeamRegistrationViewState,
    onEvent: (TeamRegistrationEvent) -> Unit,
) {
    AppStateHeader(
        title = stringResource(Res.string.team_reg_title),
        description = stringResource(Res.string.team_reg_search_description),
        icon = Icons.Rounded.Search,
        compact = true,
    )
    val quota = state.quota
    if (quota != null && quota.isFull) {
        // Searching would only end in a rejection at the last step.
        Text(
            text = stringResource(Res.string.team_reg_quota_full, quota.max),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
        return
    }
    if (quota != null) HintText(stringResource(Res.string.team_reg_quota, quota.used, quota.max))
    RegistrationTextField(
        value = state.query,
        onValueChange = { onEvent(TeamRegistrationEvent.QueryChanged(it)) },
        label = stringResource(Res.string.team_reg_search_label),
        enabled = true,
    )
    if (state.query.trim().length < 3) {
        HintText(stringResource(Res.string.team_reg_search_hint))
    }
    if (state.isSearching) LoadingSpinner()
    MessageText(state.message)
    state.results.forEach { club ->
        AppCard(modifier = Modifier.fillMaxWidth()) {
            ListItem(
                modifier = Modifier.focusRing(RoundedCornerShape(12.dp)).clickable(role = Role.Button) {
                    onEvent(TeamRegistrationEvent.SelectClub(club))
                },
                headlineContent = { Text(club.name) },
                supportingContent = { Text(platformLabel(club.platform)) },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0f)),
            )
        }
    }
}

@Composable
private fun PlayerStep(
    state: TeamRegistrationViewState,
    onEvent: (TeamRegistrationEvent) -> Unit,
) {
    AppStateHeader(
        title = stringResource(Res.string.team_reg_player_title),
        description = stringResource(Res.string.team_reg_player_description, state.selectedClub?.name.orEmpty()),
        icon = Icons.Rounded.Person,
        compact = true,
    )
    if (state.isClubTaken) {
        // Entering a player name for a club that is taken would only end in a rejection.
        Text(
            text = stringResource(Res.string.team_reg_error_team_taken),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
        SecondaryButton(
            text = stringResource(Res.string.team_reg_dispute_open),
            onClick = { onEvent(TeamRegistrationEvent.OpenDispute) },
            modifier = Modifier.fillMaxWidth(),
        )
        return
    }
    if (state.isLoadingPlayers) LoadingSpinner()
    state.players.forEach { player ->
        AppCard(modifier = Modifier.fillMaxWidth()) {
            ListItem(
                modifier = Modifier.focusRing(RoundedCornerShape(12.dp)).selectable(
                    selected = state.playerName == player,
                    role = Role.RadioButton,
                    onClick = { onEvent(TeamRegistrationEvent.PlayerNameChanged(player)) },
                ),
                headlineContent = { Text(player) },
                leadingContent = {
                    RadioButton(
                        selected = state.playerName == player,
                        // The whole row is the selectable target; the radio only mirrors its state.
                        onClick = null,
                    )
                },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0f)),
            )
        }
    }
    if (!state.isLoadingPlayers && state.players.isEmpty()) {
        MessageText(state.message)
        RegistrationTextField(
            value = state.playerName,
            onValueChange = { onEvent(TeamRegistrationEvent.PlayerNameChanged(it)) },
            label = stringResource(Res.string.team_reg_player_manual),
            enabled = true,
        )
    }
    PrimaryButton(
        text = stringResource(Res.string.team_reg_continue),
        enabled = state.playerName.isNotBlank() && !state.isLoadingPlayers,
        onClick = { onEvent(TeamRegistrationEvent.Continue) },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ConfirmStep(
    state: TeamRegistrationViewState,
    onEvent: (TeamRegistrationEvent) -> Unit,
) {
    val club = state.selectedClub ?: return
    AppStateHeader(
        title = stringResource(Res.string.team_reg_confirm_title),
        description = stringResource(Res.string.team_reg_confirm_description),
        icon = Icons.Rounded.Groups,
        compact = true,
    )
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            SummaryRow(stringResource(Res.string.team_reg_club), club.name)
            SummaryRow(stringResource(Res.string.team_reg_platform), platformLabel(club.platform))
            SummaryRow(stringResource(Res.string.team_reg_player), state.playerName.trim())
        }
    }
    MessageText(state.message)
    if (state.isBusy) LoadingSpinner()
    PrimaryButton(
        text = stringResource(Res.string.team_reg_title),
        enabled = !state.isBusy,
        onClick = { onEvent(TeamRegistrationEvent.Submit) },
        modifier = Modifier.fillMaxWidth(),
    )
    if (state.message == TeamRegistrationMessage.TEAM_TAKEN) {
        SecondaryButton(
            text = stringResource(Res.string.team_reg_dispute_open),
            enabled = !state.isBusy,
            onClick = { onEvent(TeamRegistrationEvent.OpenDispute) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun DisputeStep(
    state: TeamRegistrationViewState,
    onEvent: (TeamRegistrationEvent) -> Unit,
) {
    AppStateHeader(
        title = stringResource(Res.string.team_reg_dispute_open),
        description = stringResource(Res.string.team_reg_dispute_description, state.selectedClub?.name.orEmpty()),
        icon = Icons.Rounded.ReportProblem,
        compact = true,
    )
    RegistrationTextField(
        value = state.disputeMessage,
        onValueChange = { onEvent(TeamRegistrationEvent.DisputeMessageChanged(it)) },
        label = stringResource(Res.string.team_reg_dispute_label),
        enabled = !state.isBusy,
        singleLine = false,
    )
    MessageText(state.message)
    if (state.isBusy) LoadingSpinner()
    PrimaryButton(
        text = stringResource(Res.string.team_reg_dispute_send),
        enabled = !state.isBusy && state.disputeMessage.isNotBlank(),
        onClick = { onEvent(TeamRegistrationEvent.SendDispute) },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun RegistrationTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
    singleLine: Boolean = true,
) {
    val fieldColor = appDesignStyle().surfaceColor
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().then(if (singleLine) Modifier else Modifier.heightIn(min = 140.dp)),
        enabled = enabled,
        label = { Text(label) },
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        shape = RoundedCornerShape(12.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = fieldColor,
            unfocusedContainerColor = fieldColor,
            disabledContainerColor = fieldColor,
        ),
    )
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
) {
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun HintText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun MessageText(message: TeamRegistrationMessage?) {
    if (message == null || message == TeamRegistrationMessage.ERROR) return
    val isHint = message == TeamRegistrationMessage.NO_RESULTS || message == TeamRegistrationMessage.PLAYERS_UNAVAILABLE
    Text(
        text = stringResource(
            when (message) {
                TeamRegistrationMessage.SEARCH_FAILED -> Res.string.team_reg_error_search
                TeamRegistrationMessage.NO_RESULTS -> Res.string.team_reg_error_no_results
                TeamRegistrationMessage.PLAYERS_UNAVAILABLE -> Res.string.team_reg_error_players
                TeamRegistrationMessage.TEAM_TAKEN -> Res.string.team_reg_error_team_taken
                TeamRegistrationMessage.OWNER_TAKEN -> Res.string.team_reg_error_owner_taken
                TeamRegistrationMessage.UNAVAILABLE -> Res.string.team_reg_error_unavailable
                TeamRegistrationMessage.CLUB_NOT_FOUND -> Res.string.team_reg_error_club_not_found
                TeamRegistrationMessage.NOT_VERIFIED -> Res.string.team_reg_error_not_verified
                TeamRegistrationMessage.DISPUTE_LIMIT -> Res.string.team_reg_error_dispute_limit
                TeamRegistrationMessage.INVALID -> Res.string.team_reg_error_invalid
                TeamRegistrationMessage.ERROR -> Res.string.account_error
            },
        ),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium,
        color = if (isHint) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
        textAlign = TextAlign.Center,
    )
}

private fun platformLabel(platform: String): String = when (platform) {
    "common-gen5" -> "PS5 / Xbox Series X|S / PC"
    "common-gen4" -> "PS4 / Xbox One"
    "nx" -> "Nintendo Switch"
    else -> platform
}

@ScreenPreviews
@Composable
private fun TeamRegistrationConfirmPreview() {
    AppPreview {
        TeamRegistrationScreen(
            state = TeamRegistrationViewState(
                step = TeamRegistrationStep.CONFIRM,
                selectedClub = EaClub("123", "common-gen5", "Pro Clubs United"),
                playerName = "Alex",
                message = TeamRegistrationMessage.TEAM_TAKEN,
            ),
            onEvent = {},
            onFinished = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun TeamRegistrationDonePreview() {
    AppPreview {
        TeamRegistrationScreen(
            state = TeamRegistrationViewState(
                step = TeamRegistrationStep.DONE,
                registeredTeam = RegisteredTeam("ea_common-gen5_123", "p1", "Pro Clubs United"),
            ),
            onEvent = {},
            onFinished = {},
        )
    }
}
