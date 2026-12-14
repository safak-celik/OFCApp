package com.example.ofcapp.data.repository.feedback

import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.core.auth.ensureLegacyFirebaseUserIdLocked
import com.example.ofcapp.core.auth.legacyFirebaseResult
import com.example.ofcapp.demo.DemoTeam
import com.example.ofcapp.domain.model.feedback.AppFeedbackInput
import com.example.ofcapp.domain.repository.FeedbackRepository
import com.example.ofcapp.utils.formatTimestampForFirebase
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.firestore
import kotlin.time.Clock

class DomainFeedbackRepository : FeedbackRepository {
    private val db = Firebase.firestore

    override suspend fun submitFeedback(input: AppFeedbackInput): Result<Unit> {
        val validation = runCatching {
            require(!DemoTeam.isSession) { "Feedback ist im Test-Team nicht verfügbar." }
            require(input.designRating in 1..5) { "Design-Bewertung muss zwischen 1 und 5 liegen." }
            require(input.functionalityRating in 1..5) { "Funktions-Bewertung muss zwischen 1 und 5 liegen." }
            require(input.overallRating in 1..5) { "Gesamt-Bewertung muss zwischen 1 und 5 liegen." }
            require(input.wishes.length <= 5000) { "Wunschtext darf maximal 5000 Zeichen lang sein." }
        }
        validation.exceptionOrNull()?.let { return Result.failure(it) }
        return submitLegacyFeedback(input)
    }

    private suspend fun submitLegacyFeedback(input: AppFeedbackInput): Result<Unit> = legacyFirebaseResult {
        require(!DemoTeam.isSession) { "Feedback ist im Test-Team nicht verfügbar." }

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
                    "playerName" to currentPlayerName(),
                    "clubKey" to ActiveClub.current.key,
                    "uid" to uid,
                ),
            )
    }

    private suspend fun ensureUserId(): String = ensureLegacyFirebaseUserIdLocked()

    private suspend fun currentPlayerName(): String? {
        val uid = ensureUserId()
        val snapshot = db.collection("app_sessions").document(uid).get()
        if (!snapshot.exists) return null
        return runCatching { snapshot.get<String>("playerName") }.getOrNull()?.trim()?.ifEmpty { null }
    }
}
