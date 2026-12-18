package com.example.clubsrating.feature.team.presentation.invitation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.account_error
import clubsrating.composeapp.generated.resources.team_inv_code_copy
import clubsrating.composeapp.generated.resources.team_inv_code_hint
import clubsrating.composeapp.generated.resources.team_inv_code_title
import clubsrating.composeapp.generated.resources.team_inv_create
import clubsrating.composeapp.generated.resources.team_inv_description
import clubsrating.composeapp.generated.resources.team_inv_done
import clubsrating.composeapp.generated.resources.team_inv_ea_cancel
import clubsrating.composeapp.generated.resources.team_inv_ea_confirm
import clubsrating.composeapp.generated.resources.team_inv_ea_description
import clubsrating.composeapp.generated.resources.team_inv_ea_imported
import clubsrating.composeapp.generated.resources.team_inv_ea_load
import clubsrating.composeapp.generated.resources.team_inv_ea_nothing_new
import clubsrating.composeapp.generated.resources.team_inv_ea_title
import clubsrating.composeapp.generated.resources.team_inv_ea_unavailable
import clubsrating.composeapp.generated.resources.team_inv_error_not_host
import clubsrating.composeapp.generated.resources.team_inv_error_player_claimed
import clubsrating.composeapp.generated.resources.team_inv_error_player_exists
import clubsrating.composeapp.generated.resources.team_inv_replace
import clubsrating.composeapp.generated.resources.team_inv_revoke
import clubsrating.composeapp.generated.resources.team_inv_roster_title
import clubsrating.composeapp.generated.resources.team_inv_status_active
import clubsrating.composeapp.generated.resources.team_inv_status_claimed
import clubsrating.composeapp.generated.resources.team_inv_status_none
import clubsrating.composeapp.generated.resources.team_inv_title
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.AppGlassSurface
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.components.LoadingSpinner
import com.example.clubsrating.components.PlayerSelectionCard
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.components.buttons.SecondaryButton
import com.example.clubsrating.components.error.ReportActionError
import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.components.tour.LocalTourTargets
import com.example.clubsrating.components.tour.TourTarget
import com.example.clubsrating.components.tour.tourTarget
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.dimensions.VerticalSpacerS
import com.example.clubsrating.feature.team.domain.invitation.CreatedInvitation
import com.example.clubsrating.feature.team.domain.invitation.InvitationCode
import com.example.clubsrating.feature.team.domain.invitation.InvitationStatus
import com.example.clubsrating.feature.team.domain.invitation.TeamInvitation
import com.example.clubsrating.feature.team.domain.invitation.TeamPlayer
import com.example.clubsrating.feature.team.domain.invitation.TeamRoster
import com.example.clubsrating.feature.team.presentation.TeamStatusText
import com.example.clubsrating.feature.team.presentation.formatDate
import com.example.clubsrating.utils.LocalLiquidGlassEnabled
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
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
    val tourTarget = LocalTourTargets.current?.active
    if (tourTarget == TourTarget.INVITATIONS_ADD_PLAYERS || tourTarget == TourTarget.INVITATIONS_ROSTER) {
        InvitationTourExample(tourTarget)
        return
    }
    val nowMs = Clock.System.now().toEpochMilliseconds()
    ReportActionError(
        key = "team_invitations",
        error = state.failure?.takeIf { state.message == InvitationMessage.ERROR }?.let { ScreenError(it.error) },
        occurrence = state.failure?.id,
        onDismiss = { onEvent(TeamInvitationsEvent.DismissError) },
    )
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
            CreatedCodeCard(created = created, playerName = state.createdForPlayer, onDone = { onEvent(TeamInvitationsEvent.DismissCode) })
        }
        InvitationStatusMessages(state)
        if (state.isLoading || state.isBusy) LoadingSpinner()

        val eaImport = state.eaImport
        if (eaImport != null) {
            EaImportSection(pending = eaImport, isBusy = state.isBusy, onEvent = onEvent)
        } else if (!state.isLoading) {
            SecondaryButton(
                text = stringResource(Res.string.team_inv_ea_load),
                enabled = !state.isBusy,
                onClick = { onEvent(TeamInvitationsEvent.LoadEaPlayers) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        RosterSection(roster = state.roster, nowMs = nowMs, isBusy = state.isBusy, onEvent = onEvent)
    }
}

@Composable
private fun InvitationStatusMessages(state: TeamInvitationsViewState) {
    state.message?.takeUnless { it == InvitationMessage.ERROR }?.let { message ->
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
}

/** The plain code is only shown right now; it gets the most prominent surface of the screen. */
@Composable
private fun CreatedCodeCard(
    created: CreatedInvitation,
    playerName: String,
    onDone: () -> Unit,
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val formatted = InvitationCode.format(created.code)
    AppGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        legacyContainerColor = MaterialTheme.colorScheme.primaryContainer,
        legacyBorder = null,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        glassContainerColor = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingS),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            Text(stringResource(Res.string.team_inv_code_title, playerName), style = MaterialTheme.typography.titleMedium)
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)) {
                Text(
                    text = formatted,
                    modifier = Modifier.padding(
                        horizontal = DimensionsImplementation.spacing.spacingS,
                        vertical = DimensionsImplementation.spacing.spacingXS,
                    ),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = stringResource(Res.string.team_inv_code_hint, formatDate(created.expiresAtMs)),
                style = MaterialTheme.typography.bodySmall,
            )
            PrimaryButton(
                text = stringResource(Res.string.team_inv_code_copy),
                onClick = { clipboard.setText(AnnotatedString(formatted)) },
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(onClick = onDone, modifier = Modifier.focusRing(CircleShape)) { Text(stringResource(Res.string.team_inv_done)) }
        }
    }
}

@Composable
private fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier.fillMaxWidth(),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
    )
}

/** EA players that are not in the team yet; every row is a selectable player card. */
@Composable
private fun EaImportSection(
    pending: EaImportState,
    isBusy: Boolean,
    onEvent: (TeamInvitationsEvent) -> Unit,
    isCompact: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS)) {
        SectionTitle(stringResource(Res.string.team_inv_ea_title))
        if (!isCompact) {
            Text(
                text = stringResource(Res.string.team_inv_ea_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        pending.candidates.forEach { name ->
            PlayerSelectionCard(
                playerName = name,
                isSelected = name in pending.selected,
                onClick = { onEvent(TeamInvitationsEvent.ToggleEaPlayer(name)) },
                enabled = !isBusy,
            )
        }
        VerticalSpacerS()
        PrimaryButton(
            text = pluralStringResource(Res.plurals.team_inv_ea_confirm, pending.selected.size, pending.selected.size),
            enabled = !isBusy && pending.selected.isNotEmpty(),
            onClick = { onEvent(TeamInvitationsEvent.ConfirmEaImport) },
            modifier = Modifier.fillMaxWidth(),
        )
        if (!isCompact) {
            SecondaryButton(
                text = stringResource(Res.string.team_inv_ea_cancel),
                enabled = !isBusy,
                onClick = { onEvent(TeamInvitationsEvent.CancelEaImport) },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun RosterSection(
    roster: TeamRoster,
    nowMs: Long,
    isBusy: Boolean,
    onEvent: (TeamInvitationsEvent) -> Unit,
) {
    if (roster.players.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS)) {
        SectionTitle("${stringResource(Res.string.team_inv_roster_title)} (${roster.players.size})")
        roster.players.forEach { player ->
            RosterPlayerCard(
                player = player,
                activeInvitation = roster.activeInvitationFor(player.id, nowMs),
                isBusy = isBusy,
                onEvent = onEvent,
            )
        }
    }
}

/**
 * What the host tour shows in place of the screen. A new team often has nothing to point at yet, so it uses the real
 * components with sample players. The tour swallows all touches, so none of the actions can be triggered.
 */
@Composable
private fun InvitationTourExample(target: TourTarget) {
    Column(Modifier.fillMaxSize().padding(vertical = DimensionsImplementation.spacing.spacingS)) {
        Box(Modifier.fillMaxWidth().tourTarget(target)) {
            if (target == TourTarget.INVITATIONS_ADD_PLAYERS) {
                EaImportSection(
                    pending = EaImportState(candidates = listOf("Sam", "Kim", "Robin"), selected = setOf("Sam", "Kim")),
                    isBusy = false,
                    onEvent = {},
                    isCompact = true,
                )
            } else {
                RosterPlayerCard(
                    player = TeamPlayer(id = "tour-example", name = "Sam", isClaimed = false),
                    activeInvitation = null,
                    isBusy = false,
                    onEvent = {},
                )
            }
        }
    }
}

private enum class PlayerInviteStatus { CLAIMED, INVITED, OPEN }

@Composable
private fun RosterPlayerCard(
    player: TeamPlayer,
    activeInvitation: TeamInvitation?,
    isBusy: Boolean,
    onEvent: (TeamInvitationsEvent) -> Unit,
) {
    val status = when {
        player.isClaimed -> PlayerInviteStatus.CLAIMED
        activeInvitation != null -> PlayerInviteStatus.INVITED
        else -> PlayerInviteStatus.OPEN
    }
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
            ) {
                PlayerInitial(player.name, status)
                Column(modifier = Modifier.weight(1f)) {
                    Text(player.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = when (status) {
                            PlayerInviteStatus.CLAIMED -> stringResource(Res.string.team_inv_status_claimed)
                            PlayerInviteStatus.INVITED -> stringResource(
                                Res.string.team_inv_status_active,
                                formatDate(
                                    activeInvitation?.expiresAtMs ?: 0L,
                                ),
                            )
                            PlayerInviteStatus.OPEN -> stringResource(Res.string.team_inv_status_none)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (status != PlayerInviteStatus.CLAIMED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (activeInvitation != null) {
                        TextButton(enabled = !isBusy, onClick = {
                            onEvent(TeamInvitationsEvent.Revoke(activeInvitation.id))
                        }, modifier = Modifier.focusRing(CircleShape)) {
                            Text(stringResource(Res.string.team_inv_revoke))
                        }
                    }
                    SecondaryButton(
                        text = stringResource(if (activeInvitation != null) Res.string.team_inv_replace else Res.string.team_inv_create),
                        enabled = !isBusy,
                        onClick = { onEvent(TeamInvitationsEvent.CreateFor(player.id, player.name)) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** Round avatar with the first letter; its color tells the invitation state at a glance. */
@Composable
private fun PlayerInitial(
    name: String,
    status: PlayerInviteStatus,
) {
    val colors = MaterialTheme.colorScheme
    val (background: Color, content: Color) = when (status) {
        PlayerInviteStatus.CLAIMED -> colors.primaryContainer to colors.onPrimaryContainer
        PlayerInviteStatus.INVITED -> colors.tertiaryContainer to colors.onTertiaryContainer
        PlayerInviteStatus.OPEN -> colors.surfaceVariant to colors.onSurfaceVariant
    }
    val gloss = appDesignStyle().glossBrush
    Box(
        modifier = Modifier.size(40.dp).clip(CircleShape).background(background).drawBehind { drawRect(gloss) }.clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = name.trim().take(1).uppercase(),
            style = MaterialTheme.typography.titleMedium,
            color = content,
            fontWeight = FontWeight.Bold,
        )
    }
}

private const val PREVIEW_EXPIRES_AT_MS = 4_102_444_800_000L

private val previewRoster = TeamRoster(
    players = listOf(
        TeamPlayer("p1", "Alex", isClaimed = true),
        TeamPlayer("p2", "Kim", isClaimed = false),
        TeamPlayer("p3", "Robin", isClaimed = false),
    ),
    invitations = listOf(TeamInvitation("i1", "p3", "Robin", InvitationStatus.ACTIVE, PREVIEW_EXPIRES_AT_MS)),
)

@ScreenPreviews
@Composable
private fun TeamInvitationsEaListPreview() {
    AppPreview {
        TeamInvitationsScreen(
            state = TeamInvitationsViewState(
                teamId = "pt_common-gen5_111",
                teamName = "Pro Clubs United",
                roster = previewRoster,
                isLoading = false,
                eaImport = EaImportState(candidates = listOf("Sam", "Jordan", "Taylor"), selected = setOf("Sam", "Jordan", "Taylor")),
            ),
            teamName = "Pro Clubs United",
            onEvent = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun TeamInvitationsCodePreview() {
    AppPreview {
        TeamInvitationsScreen(
            state = TeamInvitationsViewState(
                teamId = "pt_common-gen5_111",
                teamName = "Pro Clubs United",
                roster = previewRoster,
                isLoading = false,
                createdInvitation = CreatedInvitation("i2", "p2", "ABCDE23456", PREVIEW_EXPIRES_AT_MS),
                createdForPlayer = "Kim",
            ),
            teamName = "Pro Clubs United",
            onEvent = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun TeamInvitationsGlassPreview() {
    AppPreview {
        CompositionLocalProvider(LocalLiquidGlassEnabled provides true) {
            TeamInvitationsScreen(
                state = TeamInvitationsViewState(
                    teamId = "pt_common-gen5_111",
                    teamName = "Pro Clubs United",
                    roster = previewRoster,
                    isLoading = false,
                    eaImport = EaImportState(candidates = listOf("Sam", "Jordan"), selected = setOf("Sam", "Jordan")),
                    createdInvitation = CreatedInvitation("i2", "p2", "ABCDE23456", PREVIEW_EXPIRES_AT_MS),
                    createdForPlayer = "Kim",
                ),
                teamName = "Pro Clubs United",
                onEvent = {},
            )
        }
    }
}
