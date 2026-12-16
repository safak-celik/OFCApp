package com.example.clubsrating.feature.team.presentation.registration

import androidx.lifecycle.viewModelScope
import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.AnalyticsSource
import com.example.clubsrating.analytics.AuthAnalyticsEvent
import com.example.clubsrating.analytics.TeamAnalyticsEvent
import com.example.clubsrating.analytics.trackAuthFlow
import com.example.clubsrating.analytics.trackTeamSelected
import com.example.clubsrating.base.BaseViewModel
import com.example.clubsrating.components.error.ActionFailure
import com.example.clubsrating.core.error.toAppError
import com.example.clubsrating.feature.team.domain.membership.ActiveTeamRepository
import com.example.clubsrating.feature.team.domain.registration.EaClub
import com.example.clubsrating.feature.team.domain.registration.EaClubDirectory
import com.example.clubsrating.feature.team.domain.registration.PersonalTeamRegistrationRepository
import com.example.clubsrating.feature.team.domain.registration.TeamRegistrationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

internal class TeamRegistrationViewModel(
    private val directory: EaClubDirectory,
    private val repository: PersonalTeamRegistrationRepository,
    private val activeTeam: ActiveTeamRepository,
) : BaseViewModel<TeamRegistrationViewState, TeamRegistrationEvent>(initialState = TeamRegistrationViewState()) {
    private var searchJob: Job? = null
    private var playersJob: Job? = null
    private var availabilityJob: Job? = null

    init {
        loadQuota()
    }

    override fun onEvent(event: TeamRegistrationEvent) {
        when (event) {
            TeamRegistrationEvent.Back -> back()
            TeamRegistrationEvent.Reset -> reset()
            TeamRegistrationEvent.ConsumeExit -> updateState { copy(isExitRequested = false) }
            TeamRegistrationEvent.ConsumeFinish -> updateState { copy(isFinishRequested = false) }
            else -> onInput(event)
        }
    }

    private fun onInput(event: TeamRegistrationEvent) {
        if (state.isBusy) return
        when (event) {
            TeamRegistrationEvent.Back, TeamRegistrationEvent.Reset, TeamRegistrationEvent.ConsumeExit, TeamRegistrationEvent.ConsumeFinish -> Unit
            TeamRegistrationEvent.OpenTeam -> openTeam()
            is TeamRegistrationEvent.QueryChanged -> search(event.value)
            is TeamRegistrationEvent.SelectClub -> selectClub(event.club)
            is TeamRegistrationEvent.PlayerNameChanged -> updateState { copy(playerName = event.value) }
            TeamRegistrationEvent.Continue -> if (state.playerName.isNotBlank()) {
                updateState { copy(step = TeamRegistrationStep.CONFIRM, message = null) }
            }
            TeamRegistrationEvent.Submit -> submit()
            TeamRegistrationEvent.OpenDispute -> updateState { copy(step = TeamRegistrationStep.DISPUTE, message = null) }
            is TeamRegistrationEvent.DisputeMessageChanged -> updateState { copy(disputeMessage = event.value, message = null) }
            TeamRegistrationEvent.SendDispute -> sendDispute()
            TeamRegistrationEvent.DismissError -> updateState { copy(message = null, failure = null) }
        }
    }

    private var failureCount = 0

    private fun failureOf(error: Throwable) = ActionFailure(error.toAppError(), ++failureCount)

    private fun back() {
        val current = state
        if (current.isBusy) return
        val previous = when (current.step) {
            TeamRegistrationStep.SEARCH, TeamRegistrationStep.DONE, TeamRegistrationStep.DISPUTE_SENT -> {
                updateState { copy(isExitRequested = true) }
                return
            }
            TeamRegistrationStep.PLAYER -> TeamRegistrationStep.SEARCH
            TeamRegistrationStep.CONFIRM -> TeamRegistrationStep.PLAYER
            // A conflict found while picking the club comes from the player step, not from the confirmation.
            TeamRegistrationStep.DISPUTE -> if (current.isClubTaken) TeamRegistrationStep.PLAYER else TeamRegistrationStep.CONFIRM
        }
        updateState { copy(step = previous, message = null) }
    }

    /** Opens the new team right away; if that fails the user continues in the team overview and taps it there. */
    private fun openTeam() {
        val team = state.registeredTeam ?: return
        updateState { copy(isBusy = true) }
        launchAction {
            activeTeam.select(team.teamId).onSuccess { trackTeamSelected(AnalyticsSource.TEAM_HUB) }
            updateState { copy(isBusy = false, isFinishRequested = true) }
        }
    }

    private fun reset() {
        searchJob?.cancel()
        playersJob?.cancel()
        availabilityJob?.cancel()
        updateState { TeamRegistrationViewState() }
        // A team may just have been registered (or deleted): the remaining places changed.
        loadQuota()
    }

    private fun loadQuota() {
        viewModelScope.launch {
            repository.quota().onSuccess { quota -> updateState { copy(quota = quota) } }
        }
    }

    private fun search(query: String) {
        searchJob?.cancel()
        updateState { copy(query = query, message = null) }
        val normalized = query.trim()
        if (normalized.length < MIN_SEARCH_LENGTH) {
            updateState { copy(results = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS.milliseconds)
            updateState { copy(isSearching = true) }
            val result = directory.search(normalized)
            if (state.query.trim() != normalized) return@launch
            result.fold(
                onSuccess = { clubs ->
                    updateState {
                        copy(
                            results = clubs,
                            isSearching = false,
                            message = if (clubs.isEmpty()) TeamRegistrationMessage.NO_RESULTS else null,
                        )
                    }
                },
                onFailure = {
                    updateState {
                        copy(results = emptyList(), isSearching = false, message = TeamRegistrationMessage.SEARCH_FAILED)
                    }
                },
            )
        }
    }

    private fun selectClub(club: EaClub) {
        AnalyticsManager.logEvent(TeamAnalyticsEvent.REGISTRATION_CLUB_SELECTED)
        searchJob?.cancel()
        playersJob?.cancel()
        availabilityJob?.cancel()
        updateState {
            copy(
                step = TeamRegistrationStep.PLAYER,
                selectedClub = club,
                isClubTaken = false,
                players = emptyList(),
                playerName = "",
                isSearching = false,
                isLoadingPlayers = true,
                message = null,
            )
        }
        // If the check fails nothing changes: registering still reports a taken club at the end.
        availabilityJob = viewModelScope.launch {
            repository.isClubAvailable(club).onSuccess { isAvailable ->
                if (state.selectedClub == club && !isAvailable) updateState { copy(isClubTaken = true) }
            }
        }
        playersJob = viewModelScope.launch {
            val players = directory.playerNames(club).getOrDefault(emptyList())
                .map(String::trim)
                .filter(String::isNotEmpty)
                .distinct()
                .sortedBy(String::lowercase)
            if (state.selectedClub != club) return@launch
            updateState {
                copy(
                    players = players,
                    isLoadingPlayers = false,
                    // EA often blocks the member list; the player name can then be entered manually.
                    message = if (players.isEmpty()) TeamRegistrationMessage.PLAYERS_UNAVAILABLE else null,
                )
            }
        }
    }

    private fun submit() {
        val current = state
        val club = current.selectedClub ?: return
        if (current.step != TeamRegistrationStep.CONFIRM || current.playerName.isBlank()) return
        AnalyticsManager.logEvent(AuthAnalyticsEvent.REGISTER_SUBMIT_CLICKED)
        updateState { copy(isBusy = true, message = null) }
        launchAction {
            repository.register(club, current.playerName).fold(
                onSuccess = { team ->
                    AnalyticsManager.logEvent(AuthAnalyticsEvent.REGISTER_SUCCEEDED)
                    updateState {
                        copy(step = TeamRegistrationStep.DONE, registeredTeam = team, isBusy = false)
                    }
                },
                onFailure = { error ->
                    val message = error.toMessage()
                    trackAuthFlow(AuthAnalyticsEvent.REGISTER_FAILED, reason = message)
                    updateState { copy(isBusy = false, message = message, failure = failureOf(error)) }
                },
            )
        }
    }

    private fun sendDispute() {
        val current = state
        val club = current.selectedClub ?: return
        val message = current.disputeMessage.trim()
        if (message.length < MIN_DISPUTE_LENGTH || message.length > MAX_DISPUTE_LENGTH) {
            updateState { copy(message = TeamRegistrationMessage.INVALID) }
            return
        }
        updateState { copy(isBusy = true, message = null) }
        launchAction {
            repository.reportDispute(club, message).fold(
                onSuccess = {
                    AnalyticsManager.logEvent(TeamAnalyticsEvent.DISPUTE_SENT)
                    updateState { copy(step = TeamRegistrationStep.DISPUTE_SENT, isBusy = false) }
                },
                onFailure = { error -> updateState { copy(isBusy = false, message = error.toMessage(), failure = failureOf(error)) } },
            )
        }
    }

    private companion object {
        const val MIN_SEARCH_LENGTH = 3
        const val SEARCH_DEBOUNCE_MS = 450
        const val MIN_DISPUTE_LENGTH = 10
        const val MAX_DISPUTE_LENGTH = 1000
    }
}

private fun Throwable.toMessage(): TeamRegistrationMessage = when (this) {
    is TeamRegistrationException.TeamAlreadyRegistered -> TeamRegistrationMessage.TEAM_TAKEN
    is TeamRegistrationException.OwnerAlreadyRegistered -> TeamRegistrationMessage.OWNER_TAKEN
    is TeamRegistrationException.RegistrationUnavailable -> TeamRegistrationMessage.UNAVAILABLE
    is TeamRegistrationException.ClubNotFound -> TeamRegistrationMessage.CLUB_NOT_FOUND
    is TeamRegistrationException.AccountNotVerified -> TeamRegistrationMessage.NOT_VERIFIED
    is TeamRegistrationException.DisputeLimitReached -> TeamRegistrationMessage.DISPUTE_LIMIT
    is TeamRegistrationException.InvalidInput -> TeamRegistrationMessage.INVALID
    else -> TeamRegistrationMessage.ERROR
}
