package com.example.clubsrating.data.repository.auth

import com.example.clubsrating.auth.LoginSessionStore
import com.example.clubsrating.domain.model.auth.LoginSession
import com.example.clubsrating.domain.repository.LoginRepository

/** The session is set when a team is opened; the server enforces membership and role independently. */
class SessionStoreLoginRepository : LoginRepository {
    override suspend fun restoreSession(): Result<LoginSession?> = Result.success(
        LoginSessionStore.currentSession?.let { LoginSession(playerName = it.playerName, isHost = it.isHost, clubKey = it.clubKey) },
    )
}
