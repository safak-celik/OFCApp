package com.example.clubsrating.feature.team.presentation.hub

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.common_retry
import clubsrating.composeapp.generated.resources.team_hub_active
import clubsrating.composeapp.generated.resources.team_hub_blocked
import clubsrating.composeapp.generated.resources.team_hub_description
import clubsrating.composeapp.generated.resources.team_hub_details
import clubsrating.composeapp.generated.resources.team_hub_empty
import clubsrating.composeapp.generated.resources.team_hub_loading
import clubsrating.composeapp.generated.resources.team_hub_redeem
import clubsrating.composeapp.generated.resources.team_hub_role_host
import clubsrating.composeapp.generated.resources.team_hub_role_member
import clubsrating.composeapp.generated.resources.team_hub_title
import clubsrating.composeapp.generated.resources.team_reg_title
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.components.LoadingSpinner
import com.example.clubsrating.components.SkeletonBlock
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.components.buttons.SecondaryButton
import com.example.clubsrating.components.error.ReportActionError
import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.components.rememberSkeletonColor
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.feature.team.domain.membership.TeamMembershipSummary
import com.example.clubsrating.feature.team.domain.model.TeamRole
import com.example.clubsrating.feature.team.presentation.TeamStatusText
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource

/** Why the last selected team could not be opened. */
internal enum class TeamOpenError { BLOCKED, }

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
    ReportActionError(
        key = "team_hub",
        error = state.failure?.let { ScreenError(it.error) },
        occurrence = state.failure?.id,
        onDismiss = { onEvent(TeamHubEvent.DismissError) },
        onRetry = { onEvent(TeamHubEvent.Refresh) },
    )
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
        if (openError == TeamOpenError.BLOCKED) TeamStatusText(stringResource(Res.string.team_hub_blocked), isError = true)
        when {
            // First load: placeholders in the shape of the team cards. Later refreshes and switching keep the list.
            state.isLoading && state.teams.isEmpty() -> TeamHubSkeleton()
            state.isLoading || state.isSwitching -> LoadingSpinner()
            state.hasError -> {
                TextButton(onClick = {
                    onEvent(TeamHubEvent.Refresh)
                }, modifier = Modifier.focusRing(CircleShape)) { Text(stringResource(Res.string.common_retry)) }
            }
            state.teams.isEmpty() -> TeamStatusText(stringResource(Res.string.team_hub_empty), isError = false)
        }
        state.teams.forEach { team ->
            val isActive = team.teamId == state.activeTeamId
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().focusRing(
                        RoundedCornerShape(12.dp),
                    ).clickable(enabled = !state.isSwitching, role = Role.Button) {
                        onEvent(TeamHubEvent.Select(team.teamId))
                    }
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
