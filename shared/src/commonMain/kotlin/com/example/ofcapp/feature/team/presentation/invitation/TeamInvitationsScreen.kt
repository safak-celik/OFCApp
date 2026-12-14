package com.example.ofcapp.feature.team.presentation.invitation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.components.AppCard
import com.example.ofcapp.components.AppStateHeader
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.feature.team.domain.invitation.InvitationCode
import com.example.ofcapp.feature.team.presentation.TeamStatusText
import com.example.ofcapp.feature.team.presentation.TeamTextField
import com.example.ofcapp.feature.team.presentation.formatDate
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.account_error
import ofcapp.composeapp.generated.resources.team_inv_add_player
import ofcapp.composeapp.generated.resources.team_inv_code_copy
import ofcapp.composeapp.generated.resources.team_inv_code_hint
import ofcapp.composeapp.generated.resources.team_inv_code_title
import ofcapp.composeapp.generated.resources.team_inv_create
import ofcapp.composeapp.generated.resources.team_inv_description
import ofcapp.composeapp.generated.resources.team_inv_done
import ofcapp.composeapp.generated.resources.team_inv_ea_cancel
import ofcapp.composeapp.generated.resources.team_inv_ea_confirm
import ofcapp.composeapp.generated.resources.team_inv_ea_description
import ofcapp.composeapp.generated.resources.team_inv_ea_imported
import ofcapp.composeapp.generated.resources.team_inv_ea_load
import ofcapp.composeapp.generated.resources.team_inv_ea_nothing_new
import ofcapp.composeapp.generated.resources.team_inv_ea_title
import ofcapp.composeapp.generated.resources.team_inv_ea_unavailable
import ofcapp.composeapp.generated.resources.team_inv_error_not_host
import ofcapp.composeapp.generated.resources.team_inv_error_player_claimed
import ofcapp.composeapp.generated.resources.team_inv_error_player_exists
import ofcapp.composeapp.generated.resources.team_inv_new_player
import ofcapp.composeapp.generated.resources.team_inv_replace
import ofcapp.composeapp.generated.resources.team_inv_revoke
import ofcapp.composeapp.generated.resources.team_inv_status_active
import ofcapp.composeapp.generated.resources.team_inv_status_claimed
import ofcapp.composeapp.generated.resources.team_inv_status_none
import ofcapp.composeapp.generated.resources.team_inv_title
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

@Composable
internal fun TeamInvitationsRoot(
    viewModel: TeamInvitationsViewModel,
    teamId: String,
    teamName: String,
) {
    TrackScreenView(AnalyticsScreen.TEAM_INVITATIONS)
    LaunchedEffect(viewModel, teamId) { viewModel.onEvent(TeamInvitationsEvent.Load(teamId, teamName)) }
    TeamInvitationsScreen(state = viewModel.state, teamName = teamName, onEvent = viewModel::onEvent)
}

@Composable
internal fun TeamInvitationsScreen(
    state: TeamInvitationsViewState,
    teamName: String,
    onEvent: (TeamInvitationsEvent) -> Unit,
) {
    val nowMs = Clock.System.now().toEpochMilliseconds()
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(vertical = DimensionsImplementation.spacing.spacingS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
    ) {
        AppStateHeader(
            title = stringResource(Res.string.team_inv_title),
            description = stringResource(Res.string.team_inv_description, teamName),
            icon = Icons.Rounded.PersonAdd,
            compact = true,
        )

        state.createdInvitation?.let { created ->
            @Suppress("DEPRECATION")
            val clipboard = LocalClipboardManager.current
            val formatted = InvitationCode.format(created.code)
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingS),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                ) {
                    Text(stringResource(Res.string.team_inv_code_title, state.createdForPlayer), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = formatted,
                        style = MaterialTheme.typography.headlineMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                    )
                    TeamStatusText(stringResource(Res.string.team_inv_code_hint, formatDate(created.expiresAtMs)), isError = false)
                    SecondaryButton(
                        text = stringResource(Res.string.team_inv_code_copy),
                        onClick = { clipboard.setText(AnnotatedString(formatted)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(onClick = { onEvent(TeamInvitationsEvent.DismissCode) }) {
                        Text(stringResource(Res.string.team_inv_done))
                    }
                }
            }
        }

        state.message?.let { message ->
            TeamStatusText(
                text = stringResource(
                    when (message) {
                        InvitationMessage.PLAYER_EXISTS -> Res.string.team_inv_error_player_exists
                        InvitationMessage.PLAYER_CLAIMED -> Res.string.team_inv_error_player_claimed
                        InvitationMessage.NOT_HOST -> Res.string.team_inv_error_not_host
                        InvitationMessage.EA_UNAVAILABLE -> Res.string.team_inv_ea_unavailable
                        InvitationMessage.EA_NOTHING_NEW -> Res.string.team_inv_ea_nothing_new
                        InvitationMessage.ERROR -> Res.string.account_error
                    },
                ),
                isError = true,
            )
        }
        state.importedCount?.let { count ->
            TeamStatusText(pluralStringResource(Res.plurals.team_inv_ea_imported, count, count), isError = false)
        }
        if (state.isLoading || state.isBusy) CircularProgressIndicator()

        val eaImport = state.eaImport
        if (eaImport != null) {
            EaImportCard(pending = eaImport, isBusy = state.isBusy, onEvent = onEvent)
        } else if (!state.isLoading) {
            SecondaryButton(
                text = stringResource(Res.string.team_inv_ea_load),
                enabled = !state.isBusy,
                onClick = { onEvent(TeamInvitationsEvent.LoadEaPlayers) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        state.roster.players.forEach { player ->
            val active = state.roster.activeInvitationFor(player.id, nowMs)
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingS),
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                ) {
                    Text(player.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = when {
                            player.isClaimed -> stringResource(Res.string.team_inv_status_claimed)
                            active != null -> stringResource(Res.string.team_inv_status_active, formatDate(active.expiresAtMs))
                            else -> stringResource(Res.string.team_inv_status_none)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!player.isClaimed) {
                        Row(horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS)) {
                            TextButton(
                                enabled = !state.isBusy,
                                onClick = { onEvent(TeamInvitationsEvent.CreateFor(player.id, player.name)) },
                            ) {
                                Text(stringResource(if (active != null) Res.string.team_inv_replace else Res.string.team_inv_create))
                            }
                            if (active != null) {
                                TextButton(enabled = !state.isBusy, onClick = { onEvent(TeamInvitationsEvent.Revoke(active.id)) }) {
                                    Text(stringResource(Res.string.team_inv_revoke))
                                }
                            }
                        }
                    }
                }
            }
        }

        TeamTextField(
            value = state.newPlayerName,
            onValueChange = { onEvent(TeamInvitationsEvent.NewPlayerNameChanged(it)) },
            label = stringResource(Res.string.team_inv_new_player),
            enabled = !state.isBusy,
        )
        PrimaryButton(
            text = stringResource(Res.string.team_inv_add_player),
            enabled = !state.isBusy && state.newPlayerName.isNotBlank(),
            onClick = { onEvent(TeamInvitationsEvent.AddPlayer) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun EaImportCard(
    pending: EaImportState,
    isBusy: Boolean,
    onEvent: (TeamInvitationsEvent) -> Unit,
) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
        ) {
            Text(stringResource(Res.string.team_inv_ea_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(Res.string.team_inv_ea_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            pending.candidates.forEach { name ->
                Row(
                    modifier = Modifier.fillMaxWidth().toggleable(
                        value = name in pending.selected,
                        enabled = !isBusy,
                        role = Role.Checkbox,
                        onValueChange = { onEvent(TeamInvitationsEvent.ToggleEaPlayer(name)) },
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = name in pending.selected, onCheckedChange = null, enabled = !isBusy)
                    Text(name, style = MaterialTheme.typography.bodyLarge)
                }
            }
            PrimaryButton(
                text = pluralStringResource(Res.plurals.team_inv_ea_confirm, pending.selected.size, pending.selected.size),
                enabled = !isBusy && pending.selected.isNotEmpty(),
                onClick = { onEvent(TeamInvitationsEvent.ConfirmEaImport) },
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(enabled = !isBusy, onClick = { onEvent(TeamInvitationsEvent.CancelEaImport) }) {
                Text(stringResource(Res.string.team_inv_ea_cancel))
            }
        }
    }
}
