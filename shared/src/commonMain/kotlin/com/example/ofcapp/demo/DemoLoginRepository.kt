package com.example.ofcapp.demo

import com.example.ofcapp.auth.LoginRepository
import com.example.ofcapp.auth.LoginSession
import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.config.ActiveClub

class DemoLoginRepository(private val real: LoginRepository) : LoginRepository {
    override suspend fun restoreSession(): Result<LoginSession?> =
        if (DemoTeam.isSession) Result.success(LoginSessionStore.currentSession) else real.restoreSession()

    override suspend fun login(
        playerName: String,
        password: String,
    ): Result<LoginSession> {
        if (!DemoTeam.isClub(ActiveClub.current.key)) return real.login(playerName, password)
        return runCatching {
            require(playerName in DemoTeam.players) { "Unbekannter Nutzer." }
            require(password == DemoTeam.PIN) { "Falsches Kennwort für $playerName." }
            LoginSession(playerName, playerName == DemoTeam.HOST, DemoTeam.club.key).also {
                LoginSessionStore.currentSession = it
            }
        }
    }

    override suspend fun logout(): Result<Unit> {
        if (!DemoTeam.isSession) return real.logout()
        LoginSessionStore.clear()
        ActiveClub.resetToDefault()
        return Result.success(Unit)
    }
}
