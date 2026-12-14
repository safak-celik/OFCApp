package com.example.ofcapp.feature.team.presentation.registration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ofcapp.feature.team.domain.registration.EaClub
import com.example.ofcapp.feature.team.domain.registration.EaClubDirectory
import com.example.ofcapp.feature.team.domain.registration.PersonalTeamRegistrationRepository
import com.example.ofcapp.feature.team.domain.registration.RegisteredTeam
import com.example.ofcapp.feature.team.domain.registration.TeamRegistrationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

internal enum class TeamRegistrationStep {
    SEARCH,
    PLAYER,
    CONFIRM,
    DONE,
    DISPUTE,
    DISPUTE_SENT,
}

internal enum class TeamRegistrationMessage {
    SEARCH_FAILED,
    NO_RESULTS,
    PLAYERS_UNAVAILABLE,
    TEAM_TAKEN,
    OWNER_TAKEN,
    UNAVAILABLE,
    CLUB_NOT_FOUND,
    NOT_VERIFIED,
    DISPUTE_LIMIT,
    INVALID,
    ERROR,
}

internal data class TeamRegistrationState(
    val step: TeamRegistrationStep = TeamRegistrationStep.SEARCH,
    val query: String = "",
    val results: List<EaClub> = emptyList(),
    val isSearching: Boolean = false,
    val selectedClub: EaClub? = null,
    val players: List<String> = emptyList(),
    val isLoadingPlayers: Boolean = false,
    val playerName: String = "",
    val disputeMessage: String = "",
    val registeredTeam: RegisteredTeam? = null,
    val isBusy: Boolean = false,
    val message: TeamRegistrationMessage? = null,
)

internal sealed interface TeamRegistrationAction {
    data class QueryChanged(val value: String) : TeamRegistrationAction
    data class SelectClub(val club: EaClub) : TeamRegistrationAction
    data class PlayerNameChanged(val value: String) : TeamRegistrationAction
    data object Continue : TeamRegistrationAction
    data object Submit : TeamRegistrationAction
    data object OpenDispute : TeamRegistrationAction
    data class DisputeMessageChanged(val value: String) : TeamRegistrationAction
    data object SendDispute : TeamRegistrationAction
}

internal class TeamRegistrationViewModel(private val directory: EaClubDirectory, private val repository: PersonalTeamRegistrationRepository) :
    ViewModel() {
    private val mutableState = MutableStateFlow(TeamRegistrationState())
    val state = mutableState.asStateFlow()
    private var searchJob: Job? = null
    private var playersJob: Job? = null

    fun onAction(action: TeamRegistrationAction) {
        if (state.value.isBusy) return
        when (action) {
            is TeamRegistrationAction.QueryChanged -> search(action.value)
            is TeamRegistrationAction.SelectClub -> selectClub(action.club)
            is TeamRegistrationAction.PlayerNameChanged -> mutableState.update { it.copy(playerName = action.value) }
            TeamRegistrationAction.Continue -> if (state.value.playerName.isNotBlank()) {
                mutableState.update { it.copy(step = TeamRegistrationStep.CONFIRM, message = null) }
            }
            TeamRegistrationAction.Submit -> submit()
            TeamRegistrationAction.OpenDispute -> mutableState.update { it.copy(step = TeamRegistrationStep.DISPUTE, message = null) }
            is TeamRegistrationAction.DisputeMessageChanged -> mutableState.update { it.copy(disputeMessage = action.value, message = null) }
            TeamRegistrationAction.SendDispute -> sendDispute()
        }
    }

    /** Returns false when the caller should leave the registration. */
    fun back(): Boolean {
        val current = state.value
        if (current.isBusy) return true
        val previous = when (current.step) {
            TeamRegistrationStep.SEARCH, TeamRegistrationStep.DONE, TeamRegistrationStep.DISPUTE_SENT -> return false
            TeamRegistrationStep.PLAYER -> TeamRegistrationStep.SEARCH
            TeamRegistrationStep.CONFIRM -> TeamRegistrationStep.PLAYER
            TeamRegistrationStep.DISPUTE -> TeamRegistrationStep.CONFIRM
        }
        mutableState.update { it.copy(step = previous, message = null) }
        return true
    }

    fun reset() {
        searchJob?.cancel()
        playersJob?.cancel()
        mutableState.value = TeamRegistrationState()
    }

    private fun search(query: String) {
        searchJob?.cancel()
        mutableState.update { it.copy(query = query, message = null) }
        val normalized = query.trim()
        if (normalized.length < MIN_SEARCH_LENGTH) {
            mutableState.update { it.copy(results = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS.milliseconds)
            mutableState.update { it.copy(isSearching = true) }
            val result = directory.search(normalized)
            if (state.value.query.trim() != normalized) return@launch
            result.fold(
                onSuccess = { clubs ->
                    mutableState.update {
                        it.copy(
                            results = clubs,
                            isSearching = false,
                            message = if (clubs.isEmpty()) TeamRegistrationMessage.NO_RESULTS else null,
                        )
                    }
                },
                onFailure = {
                    mutableState.update {
                        it.copy(results = emptyList(), isSearching = false, message = TeamRegistrationMessage.SEARCH_FAILED)
                    }
                },
            )
        }
    }

    private fun selectClub(club: EaClub) {
        searchJob?.cancel()
        playersJob?.cancel()
        mutableState.update {
            it.copy(
                step = TeamRegistrationStep.PLAYER,
                selectedClub = club,
                players = emptyList(),
                playerName = "",
                isSearching = false,
                isLoadingPlayers = true,
                message = null,
            )
        }
        playersJob = viewModelScope.launch {
            val players = directory.playerNames(club).getOrDefault(emptyList())
                .map(String::trim)
                .filter(String::isNotEmpty)
                .distinct()
                .sortedBy(String::lowercase)
            if (state.value.selectedClub != club) return@launch
            mutableState.update {
                it.copy(
                    players = players,
                    isLoadingPlayers = false,
                    // EA often blocks the member list; the player name can then be entered manually.
                    message = if (players.isEmpty()) TeamRegistrationMessage.PLAYERS_UNAVAILABLE else null,
                )
            }
        }
    }

    private fun submit() {
        val current = state.value
        val club = current.selectedClub ?: return
        if (current.step != TeamRegistrationStep.CONFIRM || current.playerName.isBlank()) return
        mutableState.update { it.copy(isBusy = true, message = null) }
        viewModelScope.launch {
            repository.register(club, current.playerName).fold(
                onSuccess = { team ->
                    mutableState.update {
                        it.copy(step = TeamRegistrationStep.DONE, registeredTeam = team, isBusy = false)
                    }
                },
                onFailure = { error -> mutableState.update { it.copy(isBusy = false, message = error.toMessage()) } },
            )
        }
    }

    private fun sendDispute() {
        val current = state.value
        val club = current.selectedClub ?: return
        val message = current.disputeMessage.trim()
        if (message.length < MIN_DISPUTE_LENGTH || message.length > MAX_DISPUTE_LENGTH) {
            mutableState.update { it.copy(message = TeamRegistrationMessage.INVALID) }
            return
        }
        mutableState.update { it.copy(isBusy = true, message = null) }
        viewModelScope.launch {
            repository.reportDispute(club, message).fold(
                onSuccess = { mutableState.update { it.copy(step = TeamRegistrationStep.DISPUTE_SENT, isBusy = false) } },
                onFailure = { error -> mutableState.update { it.copy(isBusy = false, message = error.toMessage()) } },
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
