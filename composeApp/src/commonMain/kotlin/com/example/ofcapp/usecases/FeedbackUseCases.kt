package com.example.ofcapp.usecases

import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.config.ActiveClub
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import kotlin.time.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

data class AppFeedbackInput(
    val designRating: Int,
    val functionalityRating: Int,
    val overallRating: Int,
    val wishes: String,
    val installedAtMs: Long,
)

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
        val submittedAtFormatted = formatFeedbackTimestamp(nowMs)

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

    private fun formatFeedbackTimestamp(epochMillis: Long): String = runCatching {
        val instant = Instant.fromEpochMilliseconds(epochMillis)
        val localDateTime = instant.toLocalDateTime(TimeZone.of("Europe/Berlin"))
        val day = localDateTime.dayOfMonth.toString().padStart(2, '0')
        val month = localDateTime.monthNumber.toString().padStart(2, '0')
        val year = localDateTime.year
        val hour = localDateTime.hour.toString().padStart(2, '0')
        val minute = localDateTime.minute.toString().padStart(2, '0')
        val second = localDateTime.second.toString().padStart(2, '0')
        "$day.$month.$year $hour:$minute:$second"
    }.getOrElse { "N/A" }
}

class SubmitAppFeedbackUseCase(
    private val repository: FeedbackRepository,
) {
    suspend operator fun invoke(input: AppFeedbackInput): Result<Unit> = repository.submitFeedback(input)
}

