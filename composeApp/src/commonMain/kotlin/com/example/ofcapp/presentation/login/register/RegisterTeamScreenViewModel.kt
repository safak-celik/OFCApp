package com.example.ofcapp.presentation.login.register

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.config.ClubCatalog
import com.example.ofcapp.data.repository.clubstats.ClubStatsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class RegisterTeamScreenViewModel(
    private val clubStatsRepository: ClubStatsRepository,
    initialState: RegisterTeamScreenViewState = RegisterTeamScreenViewState.empty(),
) : BaseViewModel<RegisterTeamScreenViewState, RegisterTeamScreenEvent>(initialState = initialState) {
    private var teamSearchJob: Job? = null

    override fun onEvent(event: RegisterTeamScreenEvent) {
        when (event) {
            is RegisterTeamScreenEvent.UpdateTeamSearchQuery -> updateTeamSearchQuery(event.value)
            is RegisterTeamScreenEvent.SelectTeam -> selectTeam(event.clubKey)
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
                searchError = null,
            )
        }

        searchTeamsFromEa(value)
    }

    private fun selectTeam(clubKey: String) {
        val selectedClub = state.clubs.firstOrNull { club -> club.key == clubKey } ?: return
        teamSearchJob?.cancel()
        updateState {
            copy(
                selectedClubKey = selectedClub.key,
                teamSearchQuery = selectedClub.displayName,
                isTeamsLoading = false,
                searchError = null,
            )
        }
    }

    private fun searchTeamsFromEa(query: String) {
        teamSearchJob?.cancel()

        val normalizedQuery = query.trim()
        if (normalizedQuery.length < MIN_TEAM_SEARCH_LENGTH) {
            updateState {
                copy(
                    clubs = emptyList(),
                    selectedClubKey = "",
                    isTeamsLoading = false,
                    searchError = null,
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
                        updateState {
                            copy(
                                clubs = registeredClubs,
                                selectedClubKey = selectedClubKey.takeIf { key -> registeredClubs.any { it.key == key } }.orEmpty(),
                                isTeamsLoading = false,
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
                                selectedClubKey = "",
                                isTeamsLoading = false,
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
