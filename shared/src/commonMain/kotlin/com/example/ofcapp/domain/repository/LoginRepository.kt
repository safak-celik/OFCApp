package com.example.ofcapp.domain.repository

import com.example.ofcapp.domain.model.auth.LoginSession

interface LoginRepository {
    suspend fun restoreSession(): Result<LoginSession?>

    suspend fun login(
        playerName: String,
        password: String,
    ): Result<LoginSession>

    suspend fun logout(): Result<Unit>
}
