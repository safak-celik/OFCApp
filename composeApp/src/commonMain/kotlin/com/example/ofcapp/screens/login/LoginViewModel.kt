package com.example.ofcapp.screens.login

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.auth.FirebaseLoginRepository
import com.example.ofcapp.auth.LoginRepository
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.base.BaseViewModel
import kotlinx.coroutines.launch

class LoginViewModel(
    private val loginRepository: LoginRepository = FirebaseLoginRepository(),
    initialState: LoginViewState = LoginViewState.empty()
) : BaseViewModel<LoginViewState, LoginEvent>(initialState = initialState) {

    init {
        updateState {
            copy(
                players = PlayerDirectory.players,
                selectedPlayer = PlayerDirectory.players.firstOrNull().orEmpty()
            )
        }
        restoreSession()
    }

    override fun onEvent(event: LoginEvent) {
        when (event) {
            is LoginEvent.SelectPlayer -> updateState { copy(selectedPlayer = event.playerName) }
            is LoginEvent.UpdatePassword -> updateState { copy(passwordInput = event.value.filter { it.isDigit() }.take(6)) }
            LoginEvent.SubmitLogin -> submitLogin()
            LoginEvent.ConsumeError -> updateState { copy(errorMessage = null) }
        }
    }

    private fun restoreSession() {
        updateState { copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            loginRepository.restoreSession()
                .onSuccess { session ->
                    if (session == null) {
                        updateState {
                            copy(
                                isLoading = false,
                                isSessionResolved = true,
                                isLoggedIn = false
                            )
                        }
                    } else {
                        updateState {
                            copy(
                                selectedPlayer = session.playerName,
                                passwordInput = "",
                                isLoading = false,
                                isSessionResolved = true,
                                isLoggedIn = true,
                                errorMessage = null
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
                            errorMessage = throwable.message ?: "Session konnte nicht geladen werden."
                        )
                    }
                }
        }
    }


    private fun submitLogin() {
        if (!state.canSubmit) {
            updateState {
                copy(errorMessage = "Bitte Nutzer waehlen und 6-stelliges Kennwort eingeben.")
            }
            return
        }

        updateState { copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            loginRepository.login(
                playerName = state.selectedPlayer,
                password = state.passwordInput
            )
                .onSuccess { session ->
                    updateState {
                        copy(
                            selectedPlayer = session.playerName,
                            passwordInput = "",
                            isLoading = false,
                            isSessionResolved = true,
                            isLoggedIn = true,
                            errorMessage = null
                        )
                    }
                }
                .onFailure { throwable ->
                    updateState {
                        copy(
                            isLoading = false,
                            isSessionResolved = true,
                            isLoggedIn = false,
                            errorMessage = throwable.message ?: "Login fehlgeschlagen."
                        )
                    }
                }
        }
    }
}

