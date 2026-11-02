package com.example.ofcapp.domain.usecase.login

import com.example.ofcapp.domain.model.auth.LoginSession
import com.example.ofcapp.domain.repository.LoginRepository

class RestoreSessionUseCase(private val repository: LoginRepository) {
    suspend operator fun invoke(): Result<LoginSession?> = repository.restoreSession()
}

class LoginUseCase(private val repository: LoginRepository) {
    suspend operator fun invoke(
        playerName: String,
        password: String,
    ): Result<LoginSession> = repository.login(playerName, password)
}

class LogoutUseCase(private val repository: LoginRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.logout()
}
