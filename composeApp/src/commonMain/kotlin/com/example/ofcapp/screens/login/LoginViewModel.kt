package com.example.ofcapp.screens.login

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.auth.LoginRepository
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.config.ActiveClub
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class LoginViewModel(
    private val loginRepository: LoginRepository,
    initialState: LoginViewState = LoginViewState.empty(),
) : BaseViewModel<LoginViewState, LoginEvent>(initialState = initialState) {
    private var lockoutJob: Job? = null

    init {
        updateState {
            copy(
                players = PlayerDirectory.players,
                selectedPlayer = PlayerDirectory.players.firstOrNull().orEmpty(),
            )
        }
        restoreSession()
    }

    override fun onEvent(event: LoginEvent) {
        when (event) {
            is LoginEvent.SelectClub -> selectClub(event.clubKey)
            is LoginEvent.SelectPlayer -> updateState { copy(selectedPlayer = event.playerName) }
            is LoginEvent.UpdatePassword -> {
                if (state.isLockedOut) return
                updateState { copy(passwordInput = event.value.filter { it.isDigit() }.take(6)) }
            }
            LoginEvent.SubmitLogin -> submitLogin()
            LoginEvent.ConsumeError -> updateState { copy(errorMessage = null) }
            LoginEvent.Logout -> performLogout()
        }
    }

    private fun selectClub(clubKey: String) {
        ActiveClub.setCurrentByKey(clubKey)
        val playersForClub = PlayerDirectory.playersForClub(clubKey)
        updateState {
            copy(
                selectedClubKey = ActiveClub.current.key,
                players = playersForClub,
                selectedPlayer = playersForClub.firstOrNull().orEmpty(),
                passwordInput = "",
                errorMessage = null,
            )
        }
    }

    private fun restoreSession() {
        updateState { copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            loginRepository.restoreSession()
                .onSuccess { session ->
                    if (session == null) {
                        val playersForClub = PlayerDirectory.players
                        updateState {
                            copy(
                                selectedClubKey = ActiveClub.current.key,
                                players = playersForClub,
                                selectedPlayer = playersForClub.firstOrNull().orEmpty(),
                                passwordInput = "",
                                isLoading = false,
                                isSessionResolved = true,
                                isLoggedIn = false,
                                errorMessage = null,
                            )
                        }
                    } else {
                        val playersForClub = PlayerDirectory.players
                        updateState {
                            copy(
                                selectedClubKey = ActiveClub.current.key,
                                players = playersForClub,
                                selectedPlayer = session.playerName,
                                passwordInput = "",
                                isLoading = false,
                                isSessionResolved = true,
                                isLoggedIn = true,
                                errorMessage = null,
                            )
                        }
                    }
                }
                .onFailure { throwable ->
                    updateState {
                        copy(
                            isLoading = false,
                            isSessionResolved = true,
                            isLoggedIn = false,
                            errorMessage = throwable.message ?: "Session konnte nicht geladen werden.",
                        )
                    }
                }
        }
    }

    private fun performLogout() {
        updateState { copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            loginRepository.logout()
                .onSuccess {
                    val playersForClub = PlayerDirectory.players
                    updateState {
                        copy(
                            selectedClubKey = ActiveClub.current.key,
                            players = playersForClub,
                            isLoading = false,
                            isLoggedIn = false,
                            selectedPlayer = playersForClub.firstOrNull().orEmpty(),
                            passwordInput = "",
                            errorMessage = null,
                        )
                    }
                }
                .onFailure { throwable ->
                    updateState {
                        copy(
                            isLoading = false,
                            errorMessage = throwable.message ?: "Logout fehlgeschlagen.",
                        )
                    }
                }
        }
    }

    private fun submitLogin() {
        if (state.isLockedOut) {
            updateState {
                copy(errorMessage = "Zu viele falsche Versuche. Bitte ${state.lockoutSecondsRemaining} Sekunden warten.")
            }
            return
        }

        if (!state.canSubmit) {
            updateState {
                copy(errorMessage = "Bitte Nutzer wählen und 6-stelliges Kennwort eingeben.")
            }
            return
        }

        updateState { copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            loginRepository.login(
                playerName = state.selectedPlayer,
                password = state.passwordInput,
            )
                .onSuccess { session ->
                    lockoutJob?.cancel()
                    updateState {
                        copy(
                            selectedPlayer = session.playerName,
                            passwordInput = "",
                            failedAttempts = 0,
                            lockoutRound = 0,
                            lockoutSecondsRemaining = 0,
                            isLoading = false,
                            isSessionResolved = true,
                            isLoggedIn = true,
                            errorMessage = null,
                        )
                    }
                }
                .onFailure { throwable ->
                    if (isWrongPasswordFailure(throwable)) {
                        handleWrongPasswordAttempt()
                        return@onFailure
                    }

                    updateState {
                        copy(
                            isLoading = false,
                            isSessionResolved = true,
                            isLoggedIn = false,
                            errorMessage = throwable.message ?: "Login fehlgeschlagen.",
                        )
                    }
                }
        }
    }

    private fun handleWrongPasswordAttempt() {
        val updatedFailedAttempts = state.failedAttempts + 1
        if (updatedFailedAttempts >= FAILED_ATTEMPTS_LIMIT) {
            val updatedRound = state.lockoutRound + 1
            val lockSeconds = updatedRound * LOCKOUT_STEP_SECONDS

            updateState {
                copy(
                    passwordInput = "",
                    failedAttempts = 0,
                    lockoutRound = updatedRound,
                    lockoutSecondsRemaining = lockSeconds,
                    isLoading = false,
                    isSessionResolved = true,
                    isLoggedIn = false,
                    errorMessage = "Zu viele falsche Versuche. Bitte $lockSeconds Sekunden warten.",
                )
            }
            startLockoutCountdown(lockSeconds)
            return
        }

        val remainingUntilLock = FAILED_ATTEMPTS_LIMIT - updatedFailedAttempts
        updateState {
            copy(
                failedAttempts = updatedFailedAttempts,
                isLoading = false,
                isSessionResolved = true,
                isLoggedIn = false,
                errorMessage = "Falsches Kennwort. Noch $remainingUntilLock Versuch(e) bis zur Sperre.",
            )
        }
    }

    private fun startLockoutCountdown(totalSeconds: Int) {
        lockoutJob?.cancel()
        lockoutJob =
            viewModelScope.launch {
                var remaining = totalSeconds
                while (remaining > 0) {
                    delay(1000)
                    remaining -= 1
                    updateState {
                        copy(lockoutSecondsRemaining = remaining)
                    }
                }
            }
    }

    private fun isWrongPasswordFailure(throwable: Throwable): Boolean {
        return throwable.message
            ?.contains("Falsches Kennwort", ignoreCase = true)
            ?: false
    }

    private companion object {
        const val FAILED_ATTEMPTS_LIMIT = 3
        const val LOCKOUT_STEP_SECONDS = 30
    }
}
