package com.example.ofcapp.usecases

import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.utils.formatTimestampForFirebase
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import kotlin.time.Clock

data class AppFeedbackInput(val designRating: Int, val functionalityRating: Int, val overallRating: Int, val wishes: String, val installedAtMs: Long)

interface FeedbackRepository {
    suspend fun submitFeedback(input: AppFeedbackInput): Result<Unit>
}

class FirestoreFeedbackRepository : FeedbackRepository {
    private val db = Firebase.firestore
    private val auth = Firebase.auth

    override suspend fun submitFeedback(input: AppFeedbackInput): Result<Unit> = runCatching {
        require(input.designRating in 1..5) { "Design-Bewertung muss zwischen 1 und 5 liegen." }
        require(input.functionalityRating in 1..5) { "Funktions-Bewertung muss zwischen 1 und 5 liegen." }
        require(input.overallRating in 1..5) { "Gesamt-Bewertung muss zwischen 1 und 5 liegen." }
        require(input.wishes.length <= 5000) { "Wunschtext darf maximal 5000 Zeichen lang sein." }

        val uid = ensureUserId()
        val nowMs = Clock.System.now().toEpochMilliseconds()
        val submittedAtFormatted = formatTimestampForFirebase(nowMs)
        val installedAtFormatted = formatTimestampForFirebase(input.installedAtMs)

        db.collection("clubs")
            .document(ActiveClub.current.firestoreId)
            .collection("app_feedback")
            .document("${nowMs}_$uid")
            .set(
                mapOf(
                    "designRating" to input.designRating,
                    "functionalityRating" to input.functionalityRating,
                    "overallRating" to input.overallRating,
                    "wishes" to input.wishes,
                    "wishesLength" to input.wishes.length,
                    "submittedAtMs" to nowMs,
                    "submittedAtFormatted" to submittedAtFormatted,
                    "installedAtMs" to input.installedAtMs,
                    "installedAtFormatted" to installedAtFormatted,
                    "playerName" to LoginSessionStore.currentSession?.playerName,
                    "clubKey" to ActiveClub.current.key,
                    "uid" to uid,
                ),
            )
    }

    private suspend fun ensureUserId(): String {
        auth.currentUser?.uid?.let { return it }

        auth.signInAnonymously()
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Kein eingeloggter User verfügbar.")
    }
}

class SubmitAppFeedbackUseCase(private val repository: FeedbackRepository) {
    suspend operator fun invoke(input: AppFeedbackInput): Result<Unit> = repository.submitFeedback(input)
}
