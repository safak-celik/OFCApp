package com.example.ofcapp.feature.team.presentation.hub

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.unit.dp
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.components.AppCard
import com.example.ofcapp.components.AppStateHeader
import com.example.ofcapp.components.SkeletonBlock
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.components.rememberSkeletonColor
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.feature.team.domain.membership.TeamMembershipSummary
import com.example.ofcapp.feature.team.domain.model.TeamRole
import com.example.ofcapp.feature.team.presentation.TeamStatusText
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ScreenPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.account_error
import ofcapp.composeapp.generated.resources.common_retry
import ofcapp.composeapp.generated.resources.team_hub_active
import ofcapp.composeapp.generated.resources.team_hub_blocked
import ofcapp.composeapp.generated.resources.team_hub_description
import ofcapp.composeapp.generated.resources.team_hub_details
import ofcapp.composeapp.generated.resources.team_hub_empty
import ofcapp.composeapp.generated.resources.team_hub_loading
import ofcapp.composeapp.generated.resources.team_hub_open_failed
import ofcapp.composeapp.generated.resources.team_hub_redeem
import ofcapp.composeapp.generated.resources.team_hub_role_host
import ofcapp.composeapp.generated.resources.team_hub_role_member
import ofcapp.composeapp.generated.resources.team_hub_title
import ofcapp.composeapp.generated.resources.team_reg_title
import org.jetbrains.compose.resources.stringResource

/** Why the last selected team could not be opened. */
internal enum class TeamOpenError { BLOCKED, FAILED }

@Composable
internal fun TeamHubRoot(
    viewModel: TeamHubViewModel,
    openError: TeamOpenError? = null,
    onOpenDetails: (TeamMembershipSummary) -> Unit,
    onRegisterTeam: () -> Unit,
    onRedeemInvitation: () -> Unit,
) {
    TrackScreenView(AnalyticsScreen.TEAM_HUB)
    LaunchedEffect(viewModel) { viewModel.onEvent(TeamHubEvent.Refresh) }
    TeamHubScreen(
        state = viewModel.state,
        onEvent = viewModel::onEvent,
        openError = openError,
        onOpenDetails = onOpenDetails,
        onRegisterTeam = onRegisterTeam,
        onRedeemInvitation = onRedeemInvitation,
    )
}

@Composable
internal fun TeamHubScreen(
    state: TeamHubViewState,
    onEvent: (TeamHubEvent) -> Unit,
    openError: TeamOpenError? = null,
    onOpenDetails: (TeamMembershipSummary) -> Unit,
    onRegisterTeam: () -> Unit,
    onRedeemInvitation: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(vertical = DimensionsImplementation.spacing.spacingS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
    ) {
        AppStateHeader(
            title = stringResource(Res.string.team_hub_title),
            description = stringResource(Res.string.team_hub_description),
            icon = Icons.Rounded.Groups,
            compact = true,
        )
        openError?.let { error ->
            TeamStatusText(
                stringResource(if (error == TeamOpenError.BLOCKED) Res.string.team_hub_blocked else Res.string.team_hub_open_failed),
                isError = true,
            )
        }
        when {
            // First load: placeholders in the shape of the team cards. Later refreshes and switching keep the list.
            state.isLoading && state.teams.isEmpty() -> TeamHubSkeleton()
            state.isLoading || state.isSwitching -> CircularProgressIndicator()
            state.hasError -> {
                TeamStatusText(stringResource(Res.string.account_error), isError = true)
                TextButton(onClick = { onEvent(TeamHubEvent.Refresh) }) { Text(stringResource(Res.string.common_retry)) }
            }
            state.teams.isEmpty() -> TeamStatusText(stringResource(Res.string.team_hub_empty), isError = false)
        }
        state.teams.forEach { team ->
            val isActive = team.teamId == state.activeTeamId
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().clickable(enabled = !state.isSwitching) { onEvent(TeamHubEvent.Select(team.teamId)) }
                        .padding(DimensionsImplementation.spacing.spacingS),
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(team.displayName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (isActive) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = stringResource(Res.string.team_hub_active),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Text(
                        text = stringResource(
                            if (team.role == TeamRole.HOST) Res.string.team_hub_role_host else Res.string.team_hub_role_member,
                            team.playerName,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isActive) {
                        Text(
                            text = stringResource(Res.string.team_hub_active),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    SecondaryButton(
                        text = stringResource(Res.string.team_hub_details),
                        onClick = { onOpenDetails(team) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        PrimaryButton(
            text = stringResource(Res.string.team_hub_redeem),
            onClick = onRedeemInvitation,
            modifier = Modifier.fillMaxWidth(),
        )
        SecondaryButton(
            text = stringResource(Res.string.team_reg_title),
            onClick = onRegisterTeam,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Two team cards as placeholders: name, role line and the details button, as in the real card. */
@Composable
private fun TeamHubSkeleton() {
    val label = stringResource(Res.string.team_hub_loading)
    val color = rememberSkeletonColor()
    Column(
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics {
            contentDescription = label
            liveRegion = LiveRegionMode.Polite
        },
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
    ) {
        repeat(2) {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingS),
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
                ) {
                    SkeletonBlock(color, Modifier.fillMaxWidth(0.6f).height(22.dp))
                    SkeletonBlock(color, Modifier.fillMaxWidth(0.8f).height(16.dp))
                    SkeletonBlock(color, Modifier.fillMaxWidth().height(40.dp))
                }
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun TeamHubPreview() {
    AppPreview {
        TeamHubScreen(
            state = TeamHubViewState(
                teams = listOf(
                    TeamMembershipSummary("t1", "Pro Clubs United", TeamRole.HOST, "p1", "Alex"),
                    TeamMembershipSummary("t2", "Riverside FC", TeamRole.MEMBER, "p2", "Alex"),
                ),
                activeTeamId = "t1",
                isLoading = false,
            ),
            onEvent = {},
            onOpenDetails = {},
            onRegisterTeam = {},
            onRedeemInvitation = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun TeamHubLoadingPreview() {
    AppPreview {
        TeamHubScreen(
            state = TeamHubViewState(isLoading = true),
            onEvent = {},
            onOpenDetails = {},
            onRegisterTeam = {},
            onRedeemInvitation = {},
        )
    }
}
