package com.example.ofcapp.domain.usecase.login

import com.example.ofcapp.domain.model.auth.LoginSession
import com.example.ofcapp.domain.repository.LoginRepository

class RestoreSessionUseCase(private val repository: LoginRepository) {
    suspend operator fun invoke(): Result<LoginSession?> = repository.restoreSession()
}
