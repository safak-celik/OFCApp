package com.example.ofcapp.presentation.login

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubCatalog
import com.example.ofcapp.data.repository.clubstats.ClubStatsRepository
import com.example.ofcapp.domain.usecase.config.LoadDynamicClubConfigUseCase
import com.example.ofcapp.domain.usecase.login.LoginUseCase
import com.example.ofcapp.domain.usecase.login.LogoutUseCase
import com.example.ofcapp.domain.usecase.login.RestoreSessionUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class LoginViewModel(
    private val restoreSessionUseCase: RestoreSessionUseCase,
    private val loginUseCase: LoginUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val clubStatsRepository: ClubStatsRepository,
    private val loadDynamicClubConfigUseCase: LoadDynamicClubConfigUseCase,
    initialState: LoginViewState = LoginViewState.empty(),
) : BaseViewModel<LoginViewState, LoginEvent>(initialState = initialState) {
    private var lockoutJob: Job? = null

    init {
        loadRuntimeClubConfig()
    }

    private fun loadRuntimeClubConfig() {
        viewModelScope.launch {
            loadDynamicClubConfigUseCase(forceRefresh = true)
                .onSuccess { config ->
                    ClubCatalog.applyRemoteDomainClubs(config.clubs)
                    PlayerDirectory.applyHostOverrides(config.hostPlayersByClub)
                    PlayerDirectory.applyPasswordOverrides(config.passwordOverridesByClub)
                    updateState { copy(blockedClubKeys = config.blockedClubKeys) }
                }

            updateState {
                val selectedClub = ClubCatalog.findByKey(selectedClubKey)
                copy(
                    clubs = ClubCatalog.all,
                    selectedClubKey = selectedClub?.key.orEmpty(),
                    clubSearchQuery = selectedClub?.displayName.orEmpty(),
                )
            }

            restoreSession()
        }
    }

    override fun onEvent(event: LoginEvent) {
        when (event) {
            is LoginEvent.UpdateClubSearchQuery -> updateClubSearchQuery(event.value)
            is LoginEvent.UpdatePlayerSearchQuery -> updateState { copy(playerSearchQuery = event.value) }
            is LoginEvent.SelectClub -> selectClub(event.clubKey)
            is LoginEvent.SelectPlayer -> {
                updateState { copy(selectedPlayer = event.playerName, playerSearchQuery = event.playerName) }
            }
            is LoginEvent.UpdatePassword -> {
                if (state.isLockedOut) return
                updateState { copy(passwordInput = event.value.filter { it.isDigit() }.take(6)) }
            }
            LoginEvent.RefreshRegisteredClubs -> refreshRegisteredClubs()
            LoginEvent.SubmitLogin -> submitLogin()
            LoginEvent.ConsumeError -> updateState { copy(errorMessage = null) }
            LoginEvent.Logout -> performLogout()
        }
    }

    private fun selectClub(clubKey: String) {
        if (isClubBlocked(clubKey)) {
            val blockedClub = state.clubs.firstOrNull { it.key.equals(clubKey, ignoreCase = true) }
            updateState {
                copy(
                    selectedClubKey = "",
                    players = emptyList(),
                    selectedPlayer = "",
                    clubSearchQuery = blockedClub?.displayName.orEmpty(),
                    playerSearchQuery = "",
                    passwordInput = "",
                    isPlayersLoading = false,
                    errorMessage = "Diese Mannschaft ist aktuell gesperrt.",
                )
            }
            return
        }

        if (!ActiveClub.setCurrentByKey(clubKey)) {
            updateState { copy(errorMessage = "Mannschaft konnte nicht ausgewaehlt werden.") }
            return
        }

        PlayerDirectory.notifyClubContextChanged()
        val playersForClub = PlayerDirectory.playersForClub(clubKey)
        val selectedClub = state.clubs.firstOrNull { it.key == ActiveClub.current.key }
        updateState {
            copy(
                selectedClubKey = ActiveClub.current.key,
                players = playersForClub,
                selectedPlayer = "",
                clubSearchQuery = selectedClub?.displayName.orEmpty(),
                playerSearchQuery = "",
                passwordInput = "",
                isPlayersLoading = true,
                errorMessage = null,
            )
        }
        refreshPlayersFromServer(clubKey)
    }

    private fun restoreSession() {
        updateState { copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            restoreSessionUseCase()
                .onSuccess { session ->
                    if (session == null) {
                        updateState {
                            copy(
                                selectedClubKey = "",
                                players = emptyList(),
                                selectedPlayer = "",
                                clubSearchQuery = "",
                                playerSearchQuery = "",
                                passwordInput = "",
                                isLoading = false,
                                isSessionResolved = true,
                                isLoggedIn = false,
                                isPlayersLoading = false,
                                errorMessage = null,
                            )
                        }
                    } else {
                        if (isClubBlocked(ActiveClub.current.key)) {
                            val blockedClubDisplayName = ActiveClub.current.displayName
                            val logoutFailure = logoutUseCase().exceptionOrNull()
                            updateState {
                                copy(
                                    selectedClubKey = "",
                                    players = emptyList(),
                                    selectedPlayer = "",
                                    clubSearchQuery = blockedClubDisplayName,
                                    playerSearchQuery = "",
                                    passwordInput = "",
                                    isLoading = false,
                                    isSessionResolved = true,
                                    isLoggedIn = false,
                                    isPlayersLoading = false,
                                    errorMessage =
                                    if (logoutFailure == null) {
                                        "Diese Mannschaft ist aktuell gesperrt."
                                    } else {
                                        "Diese Mannschaft ist aktuell gesperrt. Logout fehlgeschlagen: ${logoutFailure.message.orEmpty()}"
                                    },
                                )
                            }
                            return@onSuccess
                        }

                        PlayerDirectory.notifyClubContextChanged()
                        val playersForClub = PlayerDirectory.players
                        updateState {
                            copy(
                                selectedClubKey = ActiveClub.current.key,
                                players = playersForClub,
                                selectedPlayer = session.playerName,
                                clubSearchQuery = ActiveClub.current.displayName,
                                playerSearchQuery = session.playerName,
                                passwordInput = "",
                                isLoading = false,
                                isSessionResolved = true,
                                isLoggedIn = true,
                                isPlayersLoading = false,
                                errorMessage = null,
                            )
                        }
                        refreshPlayersFromServer(ActiveClub.current.key)
                    }
                }
                .onFailure { throwable ->
                    updateState {
                        copy(
                            isLoading = false,
                            isPlayersLoading = false,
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
            logoutUseCase()
                .onSuccess {
                    updateState {
                        copy(
                            selectedClubKey = "",
                            players = emptyList(),
                            isLoading = false,
                            isLoggedIn = false,
                            selectedPlayer = "",
                            clubSearchQuery = "",
                            playerSearchQuery = "",
                            passwordInput = "",
                            isPlayersLoading = false,
                            errorMessage = null,
                        )
                    }
                }
                .onFailure { throwable ->
                    updateState {
                        copy(
                            isLoading = false,
                            isPlayersLoading = false,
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

        if (state.isSelectedClubBlocked) {
            updateState { copy(errorMessage = "Diese Mannschaft ist aktuell gesperrt.") }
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
            loginUseCase(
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
                    delay(1000.milliseconds)
                    remaining -= 1
                    updateState {
                        copy(lockoutSecondsRemaining = remaining)
                    }
                }
            }
    }

    private fun isWrongPasswordFailure(throwable: Throwable): Boolean = throwable.message
        ?.contains("Falsches Kennwort", ignoreCase = true)
        ?: false

    private fun isClubBlocked(clubKey: String): Boolean = clubKey.trim().lowercase() in state.blockedClubKeys

    private fun updateClubSearchQuery(value: String) {
        val selectedClub = state.clubs.firstOrNull { club -> club.key == state.selectedClubKey }
        val shouldClearSelection =
            selectedClub != null &&
                !selectedClub.displayName.equals(value.trim(), ignoreCase = false)

        updateState {
            copy(
                clubSearchQuery = value,
                selectedClubKey = if (shouldClearSelection) "" else selectedClubKey,
                players = if (shouldClearSelection) emptyList() else players,
                selectedPlayer = if (shouldClearSelection) "" else selectedPlayer,
                playerSearchQuery = if (shouldClearSelection) "" else playerSearchQuery,
                passwordInput = if (shouldClearSelection) "" else passwordInput,
                isPlayersLoading = if (shouldClearSelection) false else isPlayersLoading,
                errorMessage = null,
            )
        }
    }

    private fun refreshRegisteredClubs() {
        updateState {
            val selectedClub = ClubCatalog.findByKey(selectedClubKey)
            copy(
                clubs = ClubCatalog.all,
                selectedClubKey = selectedClub?.key.orEmpty(),
                clubSearchQuery = selectedClub?.displayName.orEmpty(),
            )
        }
    }

    private fun refreshPlayersFromServer(clubKey: String) {
        viewModelScope.launch {
            updateState { copy(isPlayersLoading = true) }
            val loadedPlayers = clubStatsRepository.loadPlayerNames().getOrNull().orEmpty()
            if (loadedPlayers.isEmpty()) {
                updateState { copy(isPlayersLoading = false) }
                return@launch
            }

            // Zwischenzeitlich wurde ggf. der Club gewechselt.
            if (ActiveClub.current.key != clubKey) {
                updateState { copy(isPlayersLoading = false) }
                return@launch
            }

            val syncResult = PlayerDirectory.syncPlayersFromServer(clubKey, loadedPlayers)
            val playersForClub = PlayerDirectory.playersForClub(clubKey)
            if (playersForClub.isEmpty()) {
                updateState { copy(isPlayersLoading = false) }
                return@launch
            }

            val missingPasswordInfo =
                syncResult.missingPasswordPlayers
                    .take(MAX_MISSING_PASSWORD_NAMES_IN_ERROR)
                    .joinToString(separator = ", ")

            val hasMissingPasswords = syncResult.missingPasswordPlayers.isNotEmpty()
            val missingNamesSuffix =
                if (syncResult.missingPasswordPlayers.size > MAX_MISSING_PASSWORD_NAMES_IN_ERROR) {
                    ", ..."
                } else {
                    ""
                }

            updateState {
                val currentSelection = selectedPlayer.takeIf { it in playersForClub }
                copy(
                    players = playersForClub,
                    selectedPlayer = currentSelection.orEmpty(),
                    playerSearchQuery = currentSelection.orEmpty(),
                    isPlayersLoading = false,
                    errorMessage =
                    if (hasMissingPasswords) {
                        "Fuer folgende Spieler ist noch kein Passwort hinterlegt: $missingPasswordInfo$missingNamesSuffix. Bitte wende dich an den App-Entwickler."
                    } else {
                        errorMessage
                    },
                )
            }
        }
    }

    private companion object {
        const val FAILED_ATTEMPTS_LIMIT = 3
        const val LOCKOUT_STEP_SECONDS = 30
        const val MAX_MISSING_PASSWORD_NAMES_IN_ERROR = 3
    }
}
