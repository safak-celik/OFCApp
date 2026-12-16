package com.example.clubsrating.feature.team.presentation.invitation

import androidx.lifecycle.viewModelScope
import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.AnalyticsParamKey
import com.example.clubsrating.analytics.AnalyticsParamValue
import com.example.clubsrating.analytics.TeamAnalyticsEvent
import com.example.clubsrating.base.BaseViewModel
import com.example.clubsrating.components.error.ActionFailure
import com.example.clubsrating.core.error.toAppError
import com.example.clubsrating.feature.team.domain.invitation.InvitationTarget
import com.example.clubsrating.feature.team.domain.invitation.TeamInvitationException
import com.example.clubsrating.feature.team.domain.invitation.TeamInvitationRepository
import com.example.clubsrating.feature.team.domain.registration.EaClub
import com.example.clubsrating.feature.team.domain.registration.EaClubDirectory
import kotlinx.coroutines.launch

internal class TeamInvitationsViewModel(private val repository: TeamInvitationRepository, private val directory: EaClubDirectory) :
    BaseViewModel<TeamInvitationsViewState, TeamInvitationsEvent>(initialState = TeamInvitationsViewState()) {

    private fun load(
        teamId: String,
        teamName: String,
    ) {
        if (state.teamId != teamId) updateState { TeamInvitationsViewState(teamId = teamId, teamName = teamName) }
        reload(offerEaPlayers = true)
    }

    override fun onEvent(event: TeamInvitationsEvent) {
        if (event is TeamInvitationsEvent.Load) {
            load(event.teamId, event.teamName)
            return
        }
        if (state.isBusy) return
        when (event) {
            is TeamInvitationsEvent.Load -> Unit
            is TeamInvitationsEvent.CreateFor -> create(event.playerId, event.playerName)
            is TeamInvitationsEvent.Revoke -> revoke(event.invitationId)
            TeamInvitationsEvent.DismissCode -> updateState { copy(createdInvitation = null, createdForPlayer = "") }
            TeamInvitationsEvent.LoadEaPlayers -> loadEaPlayers(explainNothingNew = true)
            is TeamInvitationsEvent.ToggleEaPlayer -> updateState {
                val current = this
                val pending = current.eaImport ?: return@updateState current
                val selected = if (event.name in pending.selected) pending.selected - event.name else pending.selected + event.name
                current.copy(eaImport = pending.copy(selected = selected))
            }
            TeamInvitationsEvent.ConfirmEaImport -> importEaPlayers()
            TeamInvitationsEvent.CancelEaImport -> updateState { copy(eaImport = null) }
            TeamInvitationsEvent.DismissError -> updateState { copy(message = null, failure = null) }
        }
    }

    /** [explainNothingNew]: an explicit retry says why nothing is offered; the automatic offer stays silent. */
    private fun loadEaPlayers(explainNothingNew: Boolean) {
        val club = EaClub.fromTeamId(state.teamId, state.teamName)
        if (club == null) {
            updateState { copy(message = InvitationMessage.EA_UNAVAILABLE) }
            return
        }
        updateState { copy(isBusy = true, message = null, importedCount = null, eaImport = null) }
        viewModelScope.launch {
            val names = directory.playerNames(club).getOrDefault(emptyList())
            updateState {
                val current = this
                val missing = current.roster.missingPlayers(names)
                when {
                    names.isEmpty() -> current.copy(isBusy = false, message = InvitationMessage.EA_UNAVAILABLE)
                    missing.isEmpty() -> current.copy(
                        isBusy = false,
                        message = InvitationMessage.EA_NOTHING_NEW.takeIf { explainNothingNew },
                    )
                    else -> current.copy(isBusy = false, eaImport = EaImportState(missing, missing.toSet()))
                }
            }
        }
    }

    private fun importEaPlayers() {
        val pending = state.eaImport ?: return
        val names = pending.candidates.filter { it in pending.selected }
        if (names.isEmpty()) return
        updateState { copy(isBusy = true, message = null) }
        launchAction {
            repository.importPlayers(state.teamId, names).fold(
                onSuccess = { imported ->
                    AnalyticsManager.logEvent(
                        TeamAnalyticsEvent.EA_PLAYERS_IMPORTED,
                        mapOf(AnalyticsParamKey.COUNT to imported.created.coerceIn(0, 100)),
                    )
                    updateState { copy(isBusy = false, eaImport = null, importedCount = imported.created) }
                    reload()
                },
                onFailure = { error -> updateState { copy(isBusy = false, message = error.toMessage(), failure = failureOf(error)) } },
            )
        }
    }

    private var failureCount = 0

    private fun failureOf(error: Throwable) = ActionFailure(error.toAppError(), ++failureCount)

    private fun reload(offerEaPlayers: Boolean = false) {
        val teamId = state.teamId
        viewModelScope.launch {
            repository.loadRoster(teamId).fold(
                onSuccess = { roster ->
                    updateState { copy(roster = roster, isLoading = false) }
                    if (offerEaPlayers) loadEaPlayers(explainNothingNew = false)
                },
                onFailure = { error -> updateState { copy(isLoading = false, message = error.toMessage(), failure = failureOf(error)) } },
            )
        }
    }

    private fun create(
        playerId: String,
        playerName: String,
    ) {
        val target = InvitationTarget.ExistingPlayer(playerId)
        updateState { copy(isBusy = true, message = null, createdInvitation = null) }
        launchAction {
            repository.create(state.teamId, target).fold(
                onSuccess = { created ->
                    AnalyticsManager.logEvent(
                        TeamAnalyticsEvent.INVITATION_CREATED,
                        mapOf(AnalyticsParamKey.KIND to AnalyticsParamValue.EXISTING_PLAYER),
                    )
                    updateState { copy(isBusy = false, createdInvitation = created, createdForPlayer = playerName) }
                    reload()
                },
                onFailure = { error -> updateState { copy(isBusy = false, message = error.toMessage(), failure = failureOf(error)) } },
            )
        }
    }

    private fun revoke(invitationId: String) {
        updateState { copy(isBusy = true, message = null) }
        launchAction {
            repository.revoke(state.teamId, invitationId).fold(
                onSuccess = {
                    AnalyticsManager.logEvent(TeamAnalyticsEvent.INVITATION_REVOKED)
                    updateState { copy(isBusy = false) }
                    reload()
                },
                onFailure = { error -> updateState { copy(isBusy = false, message = error.toMessage(), failure = failureOf(error)) } },
            )
        }
    }
}

private fun Throwable.toMessage(): InvitationMessage = when (this) {
    is TeamInvitationException.PlayerExists -> InvitationMessage.PLAYER_EXISTS
    is TeamInvitationException.PlayerAlreadyClaimed -> InvitationMessage.PLAYER_CLAIMED
    is TeamInvitationException.NotHost -> InvitationMessage.NOT_HOST
    else -> InvitationMessage.ERROR
}
