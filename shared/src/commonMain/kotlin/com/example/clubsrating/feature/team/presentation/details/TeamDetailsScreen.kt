package com.example.clubsrating.feature.team.presentation.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.account_error
import clubsrating.composeapp.generated.resources.button_cancel
import clubsrating.composeapp.generated.resources.team_details_delete
import clubsrating.composeapp.generated.resources.team_details_delete_confirm_label
import clubsrating.composeapp.generated.resources.team_details_delete_text
import clubsrating.composeapp.generated.resources.team_details_demote
import clubsrating.composeapp.generated.resources.team_details_description_host
import clubsrating.composeapp.generated.resources.team_details_description_member
import clubsrating.composeapp.generated.resources.team_details_error_confirmation
import clubsrating.composeapp.generated.resources.team_details_error_founder
import clubsrating.composeapp.generated.resources.team_details_error_last_host
import clubsrating.composeapp.generated.resources.team_details_leave
import clubsrating.composeapp.generated.resources.team_details_leave_text
import clubsrating.composeapp.generated.resources.team_details_promote
import clubsrating.composeapp.generated.resources.team_details_remove
import clubsrating.composeapp.generated.resources.team_details_remove_text
import clubsrating.composeapp.generated.resources.team_details_self
import clubsrating.composeapp.generated.resources.team_hub_manage_invitations
import clubsrating.composeapp.generated.resources.team_inv_error_not_host
import clubsrating.composeapp.generated.resources.team_role_host
import clubsrating.composeapp.generated.resources.team_role_member
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.components.LoadingSpinner
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.components.buttons.SecondaryButton
import com.example.clubsrating.components.error.ReportActionError
import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.feature.team.domain.management.TeamMember
import com.example.clubsrating.feature.team.domain.model.TeamRole
import com.example.clubsrating.feature.team.presentation.TeamStatusText
import com.example.clubsrating.feature.team.presentation.TeamTextField
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun TeamDetailsRoot(
    viewModel: TeamDetailsViewModel,
    teamId: String,
    teamName: String,
    onTeamClosed: () -> Unit,
    section: TeamDetailsSection = TeamDetailsSection.ALL,
    onManageInvitations: () -> Unit = {},
) {
    TrackScreenView(AnalyticsScreen.TEAM_DETAILS)
    val state = viewModel.state
    val currentOnTeamClosed by rememberUpdatedState(onTeamClosed)
    LaunchedEffect(viewModel, teamId) { viewModel.onEvent(TeamDetailsEvent.Load(teamId, teamName)) }
    LaunchedEffect(state.isTeamClosed) {
        if (!state.isTeamClosed) return@LaunchedEffect
        viewModel.onEvent(TeamDetailsEvent.ConsumeTeamClosed)
        currentOnTeamClosed()
    }
    TeamDetailsScreen(state = state, onEvent = viewModel::onEvent, section = section, onManageInvitations = onManageInvitations)
}

@Composable
internal fun TeamDetailsScreen(
    state: TeamDetailsViewState,
    onEvent: (TeamDetailsEvent) -> Unit,
    section: TeamDetailsSection = TeamDetailsSection.ALL,
    onManageInvitations: () -> Unit = {},
) {
    ReportActionError(
        key = "team_details",
        error = state.failure?.takeIf { state.message == TeamDetailsMessage.ERROR }?.let { ScreenError(it.error) },
        occurrence = state.failure?.id,
        isSuppressed = state.pending != null,
        onDismiss = { onEvent(TeamDetailsEvent.DismissError) },
    )
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(vertical = DimensionsImplementation.spacing.spacingS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
    ) {
        AppStateHeader(
            title = state.teamName,
            description = stringResource(
                if (state.isHost) Res.string.team_details_description_host else Res.string.team_details_description_member,
            ),
            icon = Icons.Rounded.Groups,
            compact = true,
        )
        // While a confirmation is open, the message is shown inside the dialog instead of behind it.
        if (state.pending == null) TeamDetailsMessageText(state.message)
        if (state.isLoading || state.isBusy) LoadingSpinner()

        if (state.isHost && section == TeamDetailsSection.ALL) {
            PrimaryButton(
                text = stringResource(Res.string.team_hub_manage_invitations),
                enabled = !state.isBusy,
                onClick = onManageInvitations,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (section.showsMembers) {
            state.members.forEach { member -> MemberCard(member, canManage = state.isHost, enabled = !state.isBusy, onEvent = onEvent) }
        }

        if (!state.isLoading && section.showsLeave) {
            SecondaryButton(
                text = stringResource(Res.string.team_details_leave),
                enabled = !state.isBusy,
                onClick = { onEvent(TeamDetailsEvent.RequestLeave) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (state.isHost && section.showsDelete) {
            TextButton(enabled = !state.isBusy, onClick = { onEvent(TeamDetailsEvent.RequestDelete) }, modifier = Modifier.focusRing(CircleShape)) {
                Text(stringResource(Res.string.team_details_delete), color = MaterialTheme.colorScheme.error)
            }
        }
    }

    state.pending?.let { pending -> ConfirmationDialog(state, pending, onEvent) }
}

@Composable
private fun TeamDetailsMessageText(message: TeamDetailsMessage?) {
    if (message == null || message == TeamDetailsMessage.ERROR) return
    TeamStatusText(
        text = stringResource(
            when (message) {
                TeamDetailsMessage.LAST_HOST -> Res.string.team_details_error_last_host
                TeamDetailsMessage.NOT_HOST -> Res.string.team_inv_error_not_host
                TeamDetailsMessage.FOUNDER_PROTECTED -> Res.string.team_details_error_founder
                TeamDetailsMessage.CONFIRMATION_MISMATCH -> Res.string.team_details_error_confirmation
                TeamDetailsMessage.ERROR -> Res.string.account_error
            },
        ),
        isError = true,
    )
}

@Composable
private fun MemberCard(
    member: TeamMember,
    canManage: Boolean,
    enabled: Boolean,
    onEvent: (TeamDetailsEvent) -> Unit,
) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
        ) {
            Text(
                text = if (member.isSelf) stringResource(Res.string.team_details_self, member.playerName) else member.playerName,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(if (member.role == TeamRole.HOST) Res.string.team_role_host else Res.string.team_role_member),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (canManage) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS)) {
                    if (member.role == TeamRole.HOST) {
                        TextButton(enabled = enabled, onClick = {
                            onEvent(TeamDetailsEvent.Demote(member))
                        }, modifier = Modifier.focusRing(CircleShape)) {
                            Text(stringResource(Res.string.team_details_demote))
                        }
                    } else {
                        TextButton(enabled = enabled, onClick = {
                            onEvent(TeamDetailsEvent.Promote(member))
                        }, modifier = Modifier.focusRing(CircleShape)) {
                            Text(stringResource(Res.string.team_details_promote))
                        }
                    }
                    if (member.canBeRemoved) {
                        TextButton(enabled = enabled, onClick = {
                            onEvent(TeamDetailsEvent.RequestRemove(member))
                        }, modifier = Modifier.focusRing(CircleShape)) {
                            Text(stringResource(Res.string.team_details_remove), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfirmationDialog(
    state: TeamDetailsViewState,
    pending: PendingConfirmation,
    onEvent: (TeamDetailsEvent) -> Unit,
) {
    val isDelete = pending == PendingConfirmation.DeleteTeam
    AlertDialog(
        onDismissRequest = { if (!state.isBusy) onEvent(TeamDetailsEvent.Cancel) },
        title = {
            Text(
                stringResource(
                    when (pending) {
                        is PendingConfirmation.RemoveMember -> Res.string.team_details_remove
                        PendingConfirmation.Leave -> Res.string.team_details_leave
                        PendingConfirmation.DeleteTeam -> Res.string.team_details_delete
                    },
                ),
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS)) {
                Text(
                    when (pending) {
                        is PendingConfirmation.RemoveMember -> stringResource(Res.string.team_details_remove_text, pending.member.playerName)
                        PendingConfirmation.Leave -> stringResource(Res.string.team_details_leave_text, state.teamName)
                        PendingConfirmation.DeleteTeam -> stringResource(Res.string.team_details_delete_text, state.teamName)
                    },
                )
                if (isDelete) {
                    TeamTextField(
                        value = state.deleteConfirmName,
                        onValueChange = { onEvent(TeamDetailsEvent.DeleteConfirmNameChanged(it)) },
                        label = stringResource(Res.string.team_details_delete_confirm_label),
                        enabled = !state.isBusy,
                        onDone = { if (state.canConfirmPending) onEvent(TeamDetailsEvent.Confirm) },
                    )
                }
                TeamDetailsMessageText(state.message)
            }
        },
        confirmButton = {
            TextButton(
                enabled = state.canConfirmPending,
                onClick = { onEvent(TeamDetailsEvent.Confirm) },
                modifier = Modifier.focusRing(CircleShape),
            ) {
                Text(
                    stringResource(
                        when (pending) {
                            is PendingConfirmation.RemoveMember -> Res.string.team_details_remove
                            PendingConfirmation.Leave -> Res.string.team_details_leave
                            PendingConfirmation.DeleteTeam -> Res.string.team_details_delete
                        },
                    ),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(enabled = !state.isBusy, onClick = { onEvent(TeamDetailsEvent.Cancel) }, modifier = Modifier.focusRing(CircleShape)) {
                Text(stringResource(Res.string.button_cancel))
            }
        },
    )
}

@ScreenPreviews
@Composable
private fun TeamDetailsLastHostPreview() {
    AppPreview {
        TeamDetailsScreen(
            state = TeamDetailsViewState(
                teamId = "t1",
                teamName = "Pro Clubs United",
                isLoading = false,
                pending = PendingConfirmation.Leave,
                message = TeamDetailsMessage.LAST_HOST,
            ),
            onEvent = {},
            section = TeamDetailsSection.LEAVE,
        )
    }
}

@ScreenPreviews
@Composable
private fun TeamDetailsPreview() {
    AppPreview {
        TeamDetailsScreen(
            state = TeamDetailsViewState(
                teamId = "t1",
                teamName = "Pro Clubs United",
                members = listOf(
                    TeamMember("a", "Alex", TeamRole.HOST, isSelf = true),
                    TeamMember("b", "Sam", TeamRole.MEMBER, isSelf = false),
                ),
                isLoading = false,
            ),
            onEvent = {},
            onManageInvitations = {},
        )
    }
}
