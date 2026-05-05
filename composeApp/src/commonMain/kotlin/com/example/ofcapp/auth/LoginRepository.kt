package com.example.ofcapp.auth

import com.example.ofcapp.config.ActiveClub
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import kotlin.time.Clock

interface LoginRepository {
    suspend fun restoreSession(): Result<LoginSession?>
    suspend fun login(playerName: String, password: String): Result<LoginSession>
    suspend fun logout(): Result<Unit>
}

class FirebaseLoginRepository : LoginRepository {
    private val auth = Firebase.auth
    private val db = Firebase.firestore
    private val sessions = db.collection("app_sessions")
    private val activeClubId: String
        get() = ActiveClub.current.firestoreId

    override suspend fun restoreSession(): Result<LoginSession?> = runCatching {
        val userId = ensureUserId()
        val snapshot = sessions.document(userId).get()
        if (!snapshot.exists) {
            LoginSessionStore.currentSession = null
            return@runCatching null
        }

        val playerName = runCatching { snapshot.get<String>("playerName") }.getOrNull().orEmpty().trim()
        val sessionClubId = runCatching { snapshot.get<String>("clubId") }.getOrNull().orEmpty().trim()

        if (sessionClubId.isNotEmpty()) {
            ActiveClub.setCurrentByKey(sessionClubId)
        }

        if (playerName.isEmpty() || PlayerDirectory.passwordFor(playerName) == null) {
            LoginSessionStore.currentSession = null
            return@runCatching null
        }

        if (sessionClubId.isNotEmpty() && sessionClubId != activeClubId) {
            LoginSessionStore.currentSession = null
            return@runCatching null
        }

        if (sessionClubId.isEmpty()) {
            sessions.document(userId).updateFields {
                "clubId" to activeClubId
                "updatedAt" to Clock.System.now().toEpochMilliseconds()
            }
        }

        val isHost = runCatching { snapshot.get<Boolean>("isHost") }.getOrDefault(PlayerDirectory.isHost(playerName))
        val session = LoginSession(playerName = playerName, isHost = isHost)
        LoginSessionStore.currentSession = session
        session
    }

    override suspend fun login(playerName: String, password: String): Result<LoginSession> = runCatching {
        require(playerName.trim().isNotEmpty()) { "Unbekannter Nutzer." }

        val expectedPassword = PlayerDirectory.passwordFor(playerName)
            ?: throw IllegalStateException("Kein Passwort für $playerName hinterlegt. Bitte Host kontaktieren.")

        require(password == expectedPassword) {
            "Falsches Kennwort für $playerName."
        }

        val userId = ensureUserId()
        val session = LoginSession(
            playerName = playerName,
            isHost = PlayerDirectory.isHost(playerName)
        )

        sessions.document(userId).set(
            mapOf(
                "playerName" to session.playerName,
                "isHost" to session.isHost,
                "clubId" to activeClubId,
                "updatedAt" to Clock.System.now().toEpochMilliseconds()
            )
        )

        LoginSessionStore.currentSession = session
        session
    }

    override suspend fun logout(): Result<Unit> = runCatching {
        val userId = auth.currentUser?.uid
            ?: throw IllegalStateException("Kein eingeloggter User verfügbar.")

        sessions.document(userId).delete()
        LoginSessionStore.currentSession = null
    }

    private suspend fun ensureUserId(): String {
        auth.currentUser?.uid?.let { return it }
        auth.signInAnonymously()
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Kein eingeloggter User verfügbar.")
    }
}

