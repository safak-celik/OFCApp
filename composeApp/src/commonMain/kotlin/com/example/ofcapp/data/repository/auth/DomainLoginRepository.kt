package com.example.ofcapp.data.repository.auth

import com.example.ofcapp.domain.model.auth.LoginSession
import com.example.ofcapp.domain.repository.LoginRepository
import com.example.ofcapp.auth.LoginRepository as LegacyLoginRepository
import com.example.ofcapp.auth.LoginSession as LegacyLoginSession

class DomainLoginRepository(
    private val legacyRepository: LegacyLoginRepository,
) : LoginRepository {
    override suspend fun restoreSession(): Result<LoginSession?> =
        legacyRepository.restoreSession().map { session -> session?.toDomain() }

    override suspend fun login(
        playerName: String,
        password: String,
    ): Result<LoginSession> = legacyRepository.login(playerName, password).map { session -> session.toDomain() }

    override suspend fun logout(): Result<Unit> = legacyRepository.logout()
}

private fun LegacyLoginSession.toDomain(): LoginSession = LoginSession(
    playerName = playerName,
    isHost = isHost,
    clubKey = clubKey,
)
