package com.example.clubsrating.core.auth

import com.example.clubsrating.auth.LoginSessionStore
import com.example.clubsrating.config.ActiveClub
import com.example.clubsrating.core.data.asFirestoreFailure
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/** Wraps a Firebase Auth operation as Result without swallowing cancellation. */
internal suspend fun <T> firebaseAuthResult(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (error: CancellationException) {
    throw error
} catch (error: Exception) {
    Result.failure(error)
}

/** Runs a team-data operation for the active personal team session. */
internal suspend fun <T> teamSessionResult(block: suspend () -> T): Result<T> = firebaseAuthResult {
    requireTeamSessionUserId()
    try {
        block()
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        throw error.asFirestoreFailure()
    }
}

/** The signed-in personal account behind the active team session. */
internal fun requireTeamSessionUserId(): String {
    checkNotNull(LoginSessionStore.personalSession) { "Keine Team-Sitzung verfügbar." }
    val user = checkNotNull(Firebase.auth.currentUser) { "Das persönliche Konto ist nicht mehr angemeldet." }
    check(!user.isAnonymous) { "Das persönliche Konto ist nicht mehr angemeldet." }
    return user.uid
}

/**
 * Starts a Firestore listener only for the team session that was active when the flow was created,
 * so a team switch or sign-out never delivers another team's data into the old screen.
 */
internal fun <T> Flow<T>.guardTeamSessionSnapshots(): Flow<T> {
    val expectedSession = LoginSessionStore.currentSession
    val expectedUid = Firebase.auth.currentUser?.takeUnless { it.isAnonymous }?.uid
    return flow {
        check(expectedSession?.isPersonal == true && expectedUid != null) { "Keine Team-Sitzung verfügbar." }
        check(LoginSessionStore.currentSession == expectedSession && ActiveClub.current.firestoreId == expectedSession.clubKey) {
            "Die Team-Sitzung hat sich geändert."
        }
        check(Firebase.auth.currentUser?.uid == expectedUid) { "Die Firebase-Sitzung hat sich geändert." }
        emitAll(this@guardTeamSessionSnapshots)
    }
}
