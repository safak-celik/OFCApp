package com.example.ofcapp.presentation.login.register

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.AuthAnalyticsEvent
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.auth.PlayerRosterCache
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubCatalog
import com.example.ofcapp.data.repository.clubstats.ClubStatsRepository
import com.example.ofcapp.data.repository.registerteam.TeamRegistrationRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class RegisterTeamScreenViewModel(
    private val clubStatsRepository: ClubStatsRepository,
    private val teamRegistrationRepository: TeamRegistrationRepository,
    private val playerRosterCache: PlayerRosterCache,
    initialState: RegisterTeamScreenViewState = RegisterTeamScreenViewState.empty(),
) : BaseViewModel<RegisterTeamScreenViewState, RegisterTeamScreenEvent>(initialState = initialState) {
    private var teamSearchJob: Job? = null

    override fun onEvent(event: RegisterTeamScreenEvent) {
        when (event) {
            is RegisterTeamScreenEvent.UpdateTeamSearchQuery -> updateTeamSearchQuery(event.value)
            is RegisterTeamScreenEvent.SelectTeam -> selectTeam(event.clubKey)
            is RegisterTeamScreenEvent.ToggleHostPlayer -> toggleHostPlayer(event.playerName)
            is RegisterTeamScreenEvent.UpdateEmail -> updateState { copy(email = event.value, registrationError = null) }
            RegisterTeamScreenEvent.SubmitRegistration -> submitRegistration()
        }
    }

    private fun updateTeamSearchQuery(value: String) {
        val selectedClub = state.selectedClub
        val shouldClearSelection =
            selectedClub != null &&
                !selectedClub.displayName.equals(value.trim(), ignoreCase = false)

        updateState {
            copy(
                teamSearchQuery = value,
                selectedClubKey = if (shouldClearSelection) "" else selectedClubKey,
                players = if (shouldClearSelection) emptyList() else players,
                selectedHostPlayers = if (shouldClearSelection) emptySet() else selectedHostPlayers,
                searchError = null,
                registrationError = null,
            )
        }

        searchTeamsFromEa(value)
    }

    private fun selectTeam(clubKey: String) {
        val selectedClub = state.clubs.firstOrNull { club -> club.key == clubKey } ?: return
        teamSearchJob?.cancel()
        val isAlreadyRegistered = clubKey in state.registeredClubKeys
        updateState {
            copy(
                selectedClubKey = selectedClub.key,
                teamSearchQuery = selectedClub.displayName,
                players = emptyList(),
                selectedHostPlayers = emptySet(),
                isTeamsLoading = false,
                isPlayersLoading = !isAlreadyRegistered,
                searchError = null,
                registrationError = null,
            )
        }
        if (isAlreadyRegistered) return

        loadPlayersForSelectedTeam(selectedClub)
    }

    private fun loadPlayersForSelectedTeam(club: com.example.ofcapp.config.ClubDefinition) {
        viewModelScope.launch {
            clubStatsRepository.loadPlayerNames(club)
                .onSuccess { loadedPlayers ->
                    if (state.selectedClubKey != club.key) return@onSuccess

                    PlayerDirectory.syncPlayersFromServer(club.key, loadedPlayers)
                    val cacheError = if (loadedPlayers.isNotEmpty()) playerRosterCache.save(club, loadedPlayers).exceptionOrNull() else null
                    updateState {
                        copy(
                            players = loadedPlayers.sortedBy { it.trim().lowercase() },
                            isPlayersLoading = false,
                            registrationError =
                            if (loadedPlayers.isEmpty()) {
                                "Für diese Mannschaft konnte keine Spielerliste geladen werden."
                            } else {
                                cacheError?.let { it.message ?: "Spielerliste konnte nicht gespeichert werden." }
                            },
                        )
                    }
                }
                .onFailure { throwable ->
                    if (state.selectedClubKey != club.key) return@onFailure

                    updateState {
                        copy(
                            players = emptyList(),
                            selectedHostPlayers = emptySet(),
                            isPlayersLoading = false,
                            registrationError = throwable.message ?: "Spielerliste konnte nicht geladen werden.",
                        )
                    }
                }
        }
    }

    private fun toggleHostPlayer(playerName: String) {
        updateState {
            val updatedHosts =
                if (playerName in selectedHostPlayers) {
                    selectedHostPlayers - playerName
                } else {
                    selectedHostPlayers + playerName
                }
            copy(selectedHostPlayers = updatedHosts, registrationError = null)
        }
    }

    private fun submitRegistration() {
        val selectedClub = state.selectedClub
        if (selectedClub == null || !state.canSubmitRegistration) {
            updateState { copy(registrationError = "Bitte Mannschaft, Host-Nutzer und E-Mail vollständig angeben.") }
            return
        }

        updateState { copy(isRegistering = true, registrationError = null) }

        viewModelScope.launch {
            teamRegistrationRepository.registerTeam(
                club = selectedClub,
                players = state.players,
                hostPlayers = state.selectedHostPlayers,
                email = state.email,
            )
                .onSuccess {
                    AnalyticsManager.logEvent(AuthAnalyticsEvent.REGISTER_SUCCEEDED)
                    ActiveClub.setCurrent(selectedClub)
                    PlayerDirectory.registerHostPlayersForClub(
                        clubKey = selectedClub.key,
                        players = state.selectedHostPlayers.toList(),
                    )
                    updateState {
                        copy(
                            isRegistering = false,
                            isRegistrationComplete = true,
                            registrationError = null,
                        )
                    }
                }
                .onFailure { throwable ->
                    updateState {
                        copy(
                            isRegistering = false,
                            registrationError = throwable.message ?: "Team-Registrierung fehlgeschlagen.",
                        )
                    }
                }
        }
    }

    private fun searchTeamsFromEa(query: String) {
        teamSearchJob?.cancel()

        val normalizedQuery = query.trim()
        if (normalizedQuery.length < MIN_TEAM_SEARCH_LENGTH) {
            updateState {
                copy(
                    clubs = emptyList(),
                    registeredClubKeys = emptySet(),
                    selectedClubKey = "",
                    players = emptyList(),
                    selectedHostPlayers = emptySet(),
                    isTeamsLoading = false,
                    isPlayersLoading = false,
                    searchError = null,
                    registrationError = null,
                )
            }
            return
        }

        teamSearchJob =
            viewModelScope.launch {
                delay(TEAM_SEARCH_DEBOUNCE_MS.milliseconds)
                updateState { copy(isTeamsLoading = true, searchError = null) }

                clubStatsRepository.searchClubs(normalizedQuery)
                    .onSuccess { foundClubs ->
                        if (state.teamSearchQuery.trim() != normalizedQuery) return@onSuccess

                        val registeredClubs = ClubCatalog.registerEaSearchResults(foundClubs)
                        val registeredKeys =
                            registeredClubs
                                .filter { club -> ClubCatalog.isRegisteredClub(club) }
                                .map { club -> club.key }
                                .toSet()
                        updateState {
                            copy(
                                clubs = registeredClubs,
                                registeredClubKeys = registeredClubs.filter { club -> club.key in registeredKeys }.map { it.key }.toSet(),
                                selectedClubKey = selectedClubKey.takeIf { key -> registeredClubs.any { it.key == key } }.orEmpty(),
                                isTeamsLoading = false,
                                registrationError = null,
                                searchError =
                                if (registeredClubs.isEmpty()) {
                                    "Keine Mannschaft in EA gefunden."
                                } else {
                                    null
                                },
                            )
                        }
                    }
                    .onFailure { throwable ->
                        if (state.teamSearchQuery.trim() != normalizedQuery) return@onFailure

                        updateState {
                            copy(
                                clubs = emptyList(),
                                registeredClubKeys = emptySet(),
                                selectedClubKey = "",
                                players = emptyList(),
                                selectedHostPlayers = emptySet(),
                                isTeamsLoading = false,
                                isPlayersLoading = false,
                                searchError = throwable.message ?: "EA-Mannschaftssuche fehlgeschlagen.",
                            )
                        }
                    }
            }
    }

    private companion object {
        const val MIN_TEAM_SEARCH_LENGTH = 3
        const val TEAM_SEARCH_DEBOUNCE_MS = 450
    }
}
