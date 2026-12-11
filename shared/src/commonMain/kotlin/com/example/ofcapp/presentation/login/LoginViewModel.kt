package com.example.ofcapp.presentation.login

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.viewModelScope
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.AuthAnalyticsEvent
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.auth.PlayerRosterCache
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubCatalog
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.demo.DemoTeam
import com.example.ofcapp.domain.usecase.config.LoadDynamicClubConfigUseCase
import com.example.ofcapp.domain.usecase.login.LoginUseCase
import com.example.ofcapp.domain.usecase.login.LogoutUseCase
import com.example.ofcapp.domain.usecase.login.RestoreSessionUseCase
import com.example.ofcapp.feature.clubstats.domain.repository.ClubStatsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

class LoginViewModel(
    private val restoreSessionUseCase: RestoreSessionUseCase,
    private val loginUseCase: LoginUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val clubStatsRepository: ClubStatsRepository,
    private val loadDynamicClubConfigUseCase: LoadDynamicClubConfigUseCase,
    private val playerRosterCache: PlayerRosterCache,
    initialState: LoginViewState = LoginViewState.empty(),
) : BaseViewModel<LoginViewState, LoginEvent>(initialState = initialState) {
    val passwordTextFieldState = TextFieldState(initialText = initialState.passwordInput)

    private var lockoutJob: Job? = null
    private var playerLoadJob: Job? = null
    private var playerLoadVersion = 0

    init {
        syncPasswordFieldState()
        loadRuntimeClubConfig()
    }

    private fun syncPasswordFieldState() {
        viewModelScope.launch {
            snapshotFlow { passwordTextFieldState.text.toString() }
                .distinctUntilChanged()
                .collect { onEvent(LoginEvent.UpdatePassword(it)) }
        }
        viewModelScope.launch {
            snapshotFlow { state.passwordInput }
                .distinctUntilChanged()
                .collect { password ->
                    if (passwordTextFieldState.text.toString() != password) {
                        updatePasswordTextField(password)
                    }
                }
        }
    }

    private fun loadRuntimeClubConfig() {
        viewModelScope.launch {
            val result = if (DemoTeam.enabled) {
                withTimeoutOrNull(1500L.milliseconds) { loadDynamicClubConfigUseCase(forceRefresh = true) }
                    ?: Result.failure(IllegalStateException("Mannschaftskonfiguration ist offline nicht erreichbar."))
            } else {
                loadDynamicClubConfigUseCase(forceRefresh = true)
            }
            result
                .onSuccess { config ->
                    ClubCatalog.applyRemoteDomainClubs(config.clubs)
                    PlayerDirectory.applyHostOverrides(config.hostPlayersByClub)
                    PlayerDirectory.applyPasswordOverrides(config.passwordOverridesByClub)
                    updateState { copy(blockedClubKeys = config.blockedClubKeys.filterNot { DemoTeam.isClub(it) }.toSet()) }
                }

            updateState {
                val selectedClub =
                    ClubCatalog.registeredClubs.firstOrNull { it.key.equals(selectedClubKey, ignoreCase = true) }
                copy(
                    clubs = ClubCatalog.registeredClubs,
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
            is LoginEvent.UpdatePlayerSearchQuery -> updateState {
                val selectionChanged = event.value != selectedPlayer
                copy(
                    playerSearchQuery = event.value,
                    selectedPlayer = if (selectionChanged) "" else selectedPlayer,
                    passwordInput = if (selectionChanged) "" else passwordInput,
                )
            }
            is LoginEvent.SelectClub -> selectClub(event.clubKey)
            is LoginEvent.SelectPlayer -> {
                updateState { copy(selectedPlayer = event.playerName, playerSearchQuery = event.playerName) }
            }
            is LoginEvent.UpdatePassword -> {
                if (state.isLockedOut) {
                    if (passwordTextFieldState.text.toString() != state.passwordInput) {
                        updatePasswordTextField(state.passwordInput)
                    }
                    return
                }
                val password = event.value.filter { it.isDigit() }.take(6)
                if (password != state.passwordInput) {
                    updateState { copy(passwordInput = password) }
                }
                if (passwordTextFieldState.text.toString() != password) {
                    updatePasswordTextField(password)
                }
            }
            LoginEvent.RefreshRegisteredClubs -> refreshRegisteredClubs()
            LoginEvent.RetryPlayerNames -> {
                ClubCatalog.findByKey(state.selectedClubKey)?.let(::refreshPlayersFromServer)
            }
            LoginEvent.SubmitLogin -> {
                AnalyticsManager.logEvent(AuthAnalyticsEvent.LOGIN_SUBMIT_CLICKED)
                submitLogin()
            }
            LoginEvent.ConsumeError -> updateState { copy(errorMessage = null) }
            LoginEvent.Logout -> performLogout()
        }
    }

    private fun updatePasswordTextField(password: String) {
        passwordTextFieldState.edit {
            replace(0, length, password)
            selection = TextRange(password.length)
        }
    }

    private fun selectClub(clubKey: String) {
        if (isClubBlocked(clubKey)) {
            cancelPlayerLoad()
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
                    playerNamesError = null,
                    errorMessage = "Diese Mannschaft ist aktuell gesperrt.",
                )
            }
            return
        }

        if (!ActiveClub.setCurrentByKey(clubKey)) {
            updateState { copy(errorMessage = "Mannschaft konnte nicht ausgewaehlt werden.") }
            return
        }

        cancelPlayerLoad()
        PlayerDirectory.notifyClubContextChanged()
        val selectedClub = ActiveClub.current
        val cachedRoster = if (DemoTeam.isClub(selectedClub.key)) Result.success(emptyList()) else playerRosterCache.load(selectedClub)
        cachedRoster.onSuccess { PlayerDirectory.restoreCachedPlayers(selectedClub.key, it) }
        val playersForClub = PlayerDirectory.playersForClub(selectedClub.key)
        updateState {
            copy(
                selectedClubKey = selectedClub.key,
                players = playersForClub,
                selectedPlayer = "",
                clubSearchQuery = selectedClub.displayName,
                playerSearchQuery = "",
                passwordInput = "",
                isPlayersLoading = true,
                playerNamesError = cachedRoster.exceptionOrNull()?.let { it.message ?: "Gespeicherte Spielerliste konnte nicht gelesen werden." },
                errorMessage = null,
            )
        }
        refreshPlayersFromServer(selectedClub)
    }

    private fun restoreSession() {
        updateState { copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            val result = if (DemoTeam.enabled && !DemoTeam.isSession) {
                withTimeoutOrNull(1500L.milliseconds) { restoreSessionUseCase() }
                    ?: Result.failure(IllegalStateException("Session konnte offline nicht geladen werden."))
            } else {
                restoreSessionUseCase()
            }
            result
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
                                playerNamesError = null,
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
                                    playerNamesError = null,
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
                        val cachedRoster = playerRosterCache.load(ActiveClub.current)
                        cachedRoster.onSuccess { PlayerDirectory.restoreCachedPlayers(ActiveClub.current.key, it) }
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
                                playerNamesError = cachedRoster.exceptionOrNull()?.let {
                                    it.message ?: "Gespeicherte Spielerliste konnte nicht gelesen werden."
                                },
                                errorMessage = null,
                            )
                        }
                        refreshPlayersFromServer(ActiveClub.current)
                    }
                }
                .onFailure { throwable ->
                    updateState {
                        copy(
                            isLoading = false,
                            isPlayersLoading = false,
                            playerNamesError = null,
                            isSessionResolved = true,
                            isLoggedIn = false,
                            errorMessage = throwable.message ?: "Session konnte nicht geladen werden.",
                        )
                    }
                }
        }
    }

    private fun performLogout() {
        cancelPlayerLoad()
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
                            playerNamesError = null,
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
                    AnalyticsManager.logEvent(AuthAnalyticsEvent.LOGIN_FAILED)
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
                isPlayersLoading = !shouldClearSelection && isPlayersLoading,
                playerNamesError = if (shouldClearSelection) null else playerNamesError,
                errorMessage = null,
            )
        }
        if (shouldClearSelection) cancelPlayerLoad()
    }

    private fun refreshRegisteredClubs() {
        val club = ClubCatalog.registeredClubs.firstOrNull { it.key.equals(state.selectedClubKey, ignoreCase = true) }
        if (club == null && state.selectedClubKey.isNotEmpty()) cancelPlayerLoad()
        updateState {
            val selectedClub =
                ClubCatalog.registeredClubs.firstOrNull { it.key.equals(selectedClubKey, ignoreCase = true) }
            copy(
                clubs = ClubCatalog.registeredClubs,
                selectedClubKey = selectedClub?.key.orEmpty(),
                clubSearchQuery = selectedClub?.displayName.orEmpty(),
                players = if (selectedClub == null) emptyList() else players,
                selectedPlayer = if (selectedClub == null) "" else selectedPlayer,
                playerSearchQuery = if (selectedClub == null) "" else playerSearchQuery,
                passwordInput = if (selectedClub == null) "" else passwordInput,
                isPlayersLoading = selectedClub != null && isPlayersLoading,
                playerNamesError = if (selectedClub == null) null else playerNamesError,
            )
        }
    }

    private fun refreshPlayersFromServer(club: ClubDefinition) {
        cancelPlayerLoad()
        if (DemoTeam.isClub(club.key)) {
            updateState { copy(players = DemoTeam.players, isPlayersLoading = false, playerNamesError = null) }
            return
        }
        val version = playerLoadVersion
        updateState { copy(isPlayersLoading = true, playerNamesError = null) }
        playerLoadJob = viewModelScope.launch {
            clubStatsRepository.loadPlayerNames(club)
                .onSuccess { loadedPlayers ->
                    if (version != playerLoadVersion || state.selectedClubKey != club.key) return@onSuccess
                    if (loadedPlayers.isEmpty()) {
                        updateState {
                            copy(isPlayersLoading = false, playerNamesError = "EA hat keine Spielernamen für diese Mannschaft geliefert.")
                        }
                        return@onSuccess
                    }
                    PlayerDirectory.syncPlayersFromServer(club.key, loadedPlayers)
                    val savedRoster = playerRosterCache.save(club, loadedPlayers)
                    val playersForClub = PlayerDirectory.playersForClub(club.key)
                    updateState {
                        val currentSelection = selectedPlayer.takeIf { it in playersForClub }
                        copy(
                            players = playersForClub,
                            selectedPlayer = currentSelection.orEmpty(),
                            playerSearchQuery = if (selectedPlayer.isNotBlank() && currentSelection == null) "" else playerSearchQuery,
                            passwordInput = if (selectedPlayer.isNotBlank() && currentSelection == null) "" else passwordInput,
                            isPlayersLoading = false,
                            playerNamesError = savedRoster.exceptionOrNull()?.let {
                                it.message ?: "Spielerliste konnte nicht gespeichert werden."
                            },
                        )
                    }
                }
                .onFailure { throwable ->
                    if (version != playerLoadVersion || state.selectedClubKey != club.key) return@onFailure
                    updateState {
                        copy(
                            isPlayersLoading = false,
                            playerNamesError = throwable.message ?: "Spielerliste konnte nicht geladen werden.",
                        )
                    }
                }
        }
    }

    private fun cancelPlayerLoad() {
        ++playerLoadVersion
        playerLoadJob?.cancel()
    }

    private companion object {
        const val FAILED_ATTEMPTS_LIMIT = 3
        const val LOCKOUT_STEP_SECONDS = 30
    }
}
