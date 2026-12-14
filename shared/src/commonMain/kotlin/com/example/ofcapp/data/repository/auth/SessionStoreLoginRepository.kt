package com.example.ofcapp.data.repository.auth

import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.domain.model.auth.LoginSession
import com.example.ofcapp.domain.repository.LoginRepository

/** The session is set when a team is opened; the server enforces membership and role independently. */
class SessionStoreLoginRepository : LoginRepository {
    override suspend fun restoreSession(): Result<LoginSession?> = Result.success(
        LoginSessionStore.currentSession?.let { LoginSession(playerName = it.playerName, isHost = it.isHost, clubKey = it.clubKey) },
    )
}
