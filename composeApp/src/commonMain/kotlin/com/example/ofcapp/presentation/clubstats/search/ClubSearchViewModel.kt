package com.example.ofcapp.presentation.clubstats.search

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseEvent
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.data.repository.clubstats.ClubStatsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

data class ClubSearchViewState(
    val query: String = "",
    val clubs: List<ClubDefinition> = emptyList(),
    val isLoading: Boolean = false,
    val error: Throwable? = null,
) : BaseViewState

sealed interface ClubSearchEvent : BaseEvent {
    data class UpdateQuery(val query: String) : ClubSearchEvent
    data object Retry : ClubSearchEvent
}

class ClubSearchViewModel(private val repository: ClubStatsRepository) :
    BaseViewModel<ClubSearchViewState, ClubSearchEvent>(ClubSearchViewState()) {
    private var searchJob: Job? = null

    override fun onEvent(event: ClubSearchEvent) {
        when (event) {
            is ClubSearchEvent.UpdateQuery -> {
                if (event.query.trim() == state.query.trim()) {
                    updateState { copy(query = event.query) }
                } else {
                    search(event.query)
                }
            }
            ClubSearchEvent.Retry -> search(state.query, immediately = true)
        }
    }

    private fun search(query: String, immediately: Boolean = false) {
        searchJob?.cancel()
        val normalizedQuery = query.trim()
        updateState { ClubSearchViewState(query = query, isLoading = normalizedQuery.length >= 3) }
        if (normalizedQuery.length < 3) return

        searchJob = viewModelScope.launch {
            if (!immediately) delay(400)
            val result = repository.searchClubs(normalizedQuery)
            ensureActive()
            result
                .onSuccess { clubs ->
                    updateState { copy(clubs = clubs, isLoading = false) }
                }
                .onFailure { error ->
                    updateState {
                        copy(isLoading = false, error = error)
                    }
                }
        }
    }

    fun cancelRequests() {
        searchJob?.cancel()
    }
}
