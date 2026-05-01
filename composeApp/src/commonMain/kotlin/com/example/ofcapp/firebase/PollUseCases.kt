package com.example.ofcapp.firebase

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

data class PollSession(
    val isActive: Boolean,
    val endTimeMs: Long
)

interface PollRepository {
    suspend fun startPollAsHost(durationMs: Long): Result<Long>
    suspend fun submitRatings(ratingsMap: Map<String, Int>): Result<Unit>
    suspend fun endPoll(): Result<Unit>
    suspend fun hasUserVoted(): Result<Boolean>
    fun observePollState(): Flow<Result<PollSession>>
}

class FirestorePollRepository : PollRepository {
    private val db = Firebase.firestore
    private val auth = Firebase.auth
    private val pollDoc = db.collection("sessions").document("current_poll")

    override suspend fun startPollAsHost(durationMs: Long): Result<Long> = runCatching {
        ensureUserId()

        val nowMs = Clock.System.now().toEpochMilliseconds()
        val endTimeMs = nowMs + durationMs
        pollDoc.set(
            mapOf(
                "isActive" to true,
                "endTime" to endTimeMs
            )
        )
        endTimeMs
    }

    override suspend fun submitRatings(ratingsMap: Map<String, Int>): Result<Unit> = runCatching {
        require(ratingsMap.isNotEmpty()) { "Keine Bewertung zum Speichern vorhanden." }

        val userId = ensureUserId()
        val ratingDoc = pollDoc.collection("user_ratings").document(userId)
        ratingDoc.set(mapOf("ratings" to ratingsMap))
    }

    override suspend fun endPoll(): Result<Unit> = runCatching {
        pollDoc.updateFields { "isActive" to false }
    }

    override suspend fun hasUserVoted(): Result<Boolean> = runCatching {
        val userId = ensureUserId()
        val ratingDoc = pollDoc.collection("user_ratings").document(userId)
        ratingDoc.get().exists
    }

    override fun observePollState(): Flow<Result<PollSession>> {
        return pollDoc.snapshots
            .map { snapshot ->
                if (!snapshot.exists) {
                    Result.failure(IllegalStateException("Poll-Dokument existiert nicht."))
                } else {
                    val isActive = snapshot.get<Boolean>("isActive")
                    val endTimeMs = snapshot.get<Long>("endTime")
                    Result.success(PollSession(isActive = isActive, endTimeMs = endTimeMs))
                }
            }
            .catch { throwable ->
                emit(Result.failure(throwable))
            }
    }

    private suspend fun ensureUserId(): String {
        auth.currentUser?.uid?.let { return it }

        auth.signInAnonymously()
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Kein eingeloggter User verfuegbar.")
    }
}

class StartPollAsHostUseCase(
    private val repository: PollRepository
) {
    suspend operator fun invoke(durationMs: Long = DEFAULT_DURATION_MS): Result<Long> {
        return repository.startPollAsHost(durationMs)
    }

    private companion object {
        const val DEFAULT_DURATION_MS: Long = 3 * 60 * 1000
    }
}

class SubmitRatingsUseCase(
    private val repository: PollRepository
) {
    suspend operator fun invoke(ratingsMap: Map<String, Int>): Result<Unit> {
        return repository.submitRatings(ratingsMap)
    }
}

class EndPollUseCase(
    private val repository: PollRepository
) {
    suspend operator fun invoke(): Result<Unit> {
        return repository.endPoll()
    }
}

class HasUserVotedUseCase(
    private val repository: PollRepository
) {
    suspend operator fun invoke(): Result<Boolean> {
        return repository.hasUserVoted()
    }
}

class ObservePollStateUseCase(
    private val repository: PollRepository
) {
    operator fun invoke(): Flow<Result<PollSession>> {
        return repository.observePollState()
    }
}
