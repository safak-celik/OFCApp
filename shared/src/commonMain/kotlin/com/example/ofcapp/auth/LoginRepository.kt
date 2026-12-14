package com.example.ofcapp.auth

import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubCatalog
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.core.auth.ensureLegacyFirebaseUserIdLocked
import com.example.ofcapp.core.auth.firebaseAuthResult
import com.example.ofcapp.core.auth.legacyFirebaseResult
import com.example.ofcapp.notifications.PushNotificationsBridge
import com.example.ofcapp.utils.formatTimestampForFirebase
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import kotlin.time.Clock

interface LoginRepository {
    suspend fun restoreSession(): Result<LoginSession?>

    suspend fun login(
        playerName: String,
        password: String,
    ): Result<LoginSession>

    suspend fun logout(): Result<Unit>
}

class FirebaseLoginRepository : LoginRepository {
    private val auth = Firebase.auth
    private val db = Firebase.firestore
    private val sessions = db.collection("app_sessions")
    private val activeClubId: String
        get() = ActiveClub.current.firestoreId

    override suspend fun restoreSession(): Result<LoginSession?> {
        val sessionRevision = LoginSessionStore.revision
        val clubRevision = ActiveClub.revision
        fun requireUnchangedContext() {
            check(LoginSessionStore.revision == sessionRevision && ActiveClub.revision == clubRevision) {
                "Der Team-Kontext hat sich während der Wiederherstellung geändert."
            }
        }

        return legacyFirebaseResult {
            val userId = ensureLegacyFirebaseUserIdLocked()
            val snapshot = sessions.document(userId).get()
            requireUnchangedContext()
            if (!snapshot.exists) {
                ActiveClub.resetToDefault()
                LoginSessionStore.currentSession = null
                return@legacyFirebaseResult null
            }

            val playerName = runCatching { snapshot.get<String>("playerName") }.getOrNull().orEmpty().trim()
            val sessionClubId = runCatching { snapshot.get<String>("clubId") }.getOrNull().orEmpty().trim()
            val resolvedClub = resolveClubForSession(playerName = playerName, sessionClubId = sessionClubId)

            if (playerName.isEmpty() || resolvedClub == null) {
                ActiveClub.resetToDefault()
                LoginSessionStore.currentSession = null
                return@legacyFirebaseResult null
            }

            val isHost = PlayerDirectory.isHost(playerName, resolvedClub.key)

            if (sessionClubId != resolvedClub.firestoreId) {
                val nowMs = Clock.System.now().toEpochMilliseconds()
                sessions.document(userId).updateFields {
                    "clubId" to resolvedClub.firestoreId
                    "isHost" to isHost
                    "updatedAt" to nowMs
                    "updatedAtFormatted" to formatTimestampForFirebase(nowMs)
                }
                requireUnchangedContext()
            }

            ActiveClub.setCurrent(resolvedClub)
            val session =
                LoginSession(
                    playerName = playerName,
                    isHost = isHost,
                    clubKey = resolvedClub.key,
                )
            LoginSessionStore.currentSession = session
            PushNotificationsBridge.syncDeviceTokenToSession()
            session
        }
    }

    override suspend fun login(
        playerName: String,
        password: String,
    ): Result<LoginSession> = firebaseAuthResult {
        require(playerName.trim().isNotEmpty()) { "Unbekannter Nutzer." }

        val expectedPassword =
            PlayerDirectory.passwordFor(playerName)
                ?: throw IllegalStateException("Kein Passwort für $playerName hinterlegt. Bitte Host kontaktieren.")

        require(password == expectedPassword) {
            "Falsches Kennwort für $playerName."
        }

        val userId = ensureLegacyFirebaseUserIdLocked()
        val session =
            LoginSession(
                playerName = playerName,
                isHost = PlayerDirectory.isHost(playerName),
                clubKey = ActiveClub.current.key,
            )

        val nowMs = Clock.System.now().toEpochMilliseconds()
        sessions.document(userId).set(
            mapOf(
                "playerName" to session.playerName,
                "isHost" to session.isHost,
                "clubId" to activeClubId,
                "updatedAt" to nowMs,
                "updatedAtFormatted" to formatTimestampForFirebase(nowMs),
            ),
        )

        LoginSessionStore.currentSession = session
        PushNotificationsBridge.syncDeviceTokenToSession()
        session
    }

    override suspend fun logout(): Result<Unit> = firebaseAuthResult {
        val user = auth.currentUser ?: throw IllegalStateException("Kein eingeloggter User verfügbar.")
        check(user.isAnonymous) { "Ein persönliches Konto kann nicht für den alten Login verwendet werden." }
        val userId = user.uid

        sessions.document(userId).delete()
        LoginSessionStore.currentSession = null
        ActiveClub.resetToDefault()
    }

    private fun resolveClubForSession(
        playerName: String,
        sessionClubId: String,
    ): ClubDefinition? {
        if (playerName.isBlank()) return null

        // Persistente Session soll auch dann wiederhergestellt werden, wenn die lokale
        // Spielerliste beim Kaltstart noch nicht vom EA-Server geladen wurde.
        ClubCatalog.findByKey(sessionClubId)
            ?.let { return it }

        return PlayerDirectory.findClubForPlayer(playerName)
    }
}
