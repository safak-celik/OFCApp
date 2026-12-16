package com.example.clubsrating.domain.usecase.login

import com.example.clubsrating.domain.model.auth.LoginSession
import com.example.clubsrating.domain.repository.LoginRepository

class RestoreSessionUseCase(private val repository: LoginRepository) {
    suspend operator fun invoke(): Result<LoginSession?> = repository.restoreSession()
}
