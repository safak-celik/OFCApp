package com.example.ofcapp.config

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

data class AppConfigUiState(val isLoading: Boolean = true, val isAppActive: Boolean = true)

class AppConfigViewModel(private val appConfigService: AppConfigService) : ViewModel() {
    private val _uiState = MutableStateFlow(AppConfigUiState())
    val uiState: StateFlow<AppConfigUiState> = _uiState.asStateFlow()
    private var monitoringJob: Job? = null

    fun startMonitoringAppStatus() {
        if (monitoringJob?.isActive == true) return

        monitoringJob =
            viewModelScope.launch {
                refreshAppStatus(showLoading = true)

                while (isActive) {
                    delay(APP_STATUS_REFRESH_INTERVAL)
                    refreshAppStatus(showLoading = false)
                }
            }
    }

    private suspend fun refreshAppStatus(showLoading: Boolean) {
        if (showLoading) {
            _uiState.update { it.copy(isLoading = true) }
        }

        val result = appConfigService.checkAppStatus(clubKey = ActiveClub.current.key)
        result
            .onSuccess { isActive ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isAppActive = isActive,
                    )
                }
            }
            .onFailure {
                // Fail-open: Bei Netzwerkfehlern bleibt die App aktiv.
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isAppActive = true,
                    )
                }
            }
    }

    private companion object {
        val APP_STATUS_REFRESH_INTERVAL = 30.seconds
    }
}
