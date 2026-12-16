package com.example.clubsrating.config

import androidx.lifecycle.viewModelScope
import com.example.clubsrating.base.BaseViewModel
import com.example.clubsrating.demo.DemoTeam
import com.example.clubsrating.domain.usecase.config.CheckAppStatusUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class AppConfigViewModel(private val checkAppStatusUseCase: CheckAppStatusUseCase, initialState: AppConfigViewState = AppConfigViewState()) :
    BaseViewModel<AppConfigViewState, AppConfigEvent>(initialState = initialState) {
    private var monitoringJob: Job? = null

    override fun onEvent(event: AppConfigEvent) {
        when (event) {
            AppConfigEvent.StartMonitoring -> startMonitoringAppStatus()
            AppConfigEvent.RefreshAppStatus -> {
                viewModelScope.launch {
                    refreshAppStatus(showLoading = false)
                }
            }
        }
    }

    private fun startMonitoringAppStatus() {
        if (monitoringJob?.isActive == true) return

        monitoringJob =
            viewModelScope.launch {
                // The start does not wait for a slow answer. The check keeps running, so a late "disabled" still applies.
                val startTimeout = launch {
                    delay(MAX_START_WAIT)
                    updateState { copy(isLoading = false) }
                }
                refreshAppStatus(showLoading = true)
                startTimeout.cancel()

                while (isActive) {
                    delay(APP_STATUS_REFRESH_INTERVAL)
                    refreshAppStatus(showLoading = false)
                }
            }
    }

    private suspend fun refreshAppStatus(showLoading: Boolean) {
        if (showLoading) {
            updateState { copy(isLoading = true) }
        }

        val result = if (DemoTeam.enabled) {
            withTimeoutOrNull(1500L.milliseconds) { checkAppStatusUseCase() }
                ?: Result.failure(IllegalStateException("App-Konfiguration ist offline nicht erreichbar."))
        } else {
            checkAppStatusUseCase()
        }
        result
            .onSuccess { isActive ->
                updateState {
                    copy(
                        isLoading = false,
                        isAppActive = isActive,
                    )
                }
            }
            .onFailure {
                // Fail-open: Bei Netzwerkfehlern bleibt die App aktiv.
                updateState {
                    copy(
                        isLoading = false,
                        isAppActive = true,
                    )
                }
            }
    }

    private companion object {
        val APP_STATUS_REFRESH_INTERVAL = 10.minutes
        val MAX_START_WAIT = 5.seconds
    }
}
