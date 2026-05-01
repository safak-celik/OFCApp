package com.example.ofcapp.firebase

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

object HostAuthorizationConfig {
    // Trage hier DEINE Firebase UID ein.
    const val HOST_UID: String = "lIcWcaE817POjwuzuZ9J2bAfnPk2"
}

data class PollSession(
    val isActive: Boolean,
    val endTimeMs: Long,
    val pollId: String
)

interface PollRepository {
    suspend fun startPollAsHost(durationMs: Long): Result<Long>
    suspend fun submitRatings(ratingsMap: Map<String, Int>): Result<Unit>
    suspend fun endPoll(): Result<Unit>
    suspend fun hasUserVoted(): Result<Boolean>
    suspend fun isCurrentUserHost(): Result<Boolean>
    suspend fun loadCurrentPollSummary(): Result<List<PlayerSummary>>
    fun observePollState(): Flow<Result<PollSession>>
}

class FirestorePollRepository : PollRepository {
    private val db = Firebase.firestore
    private val auth = Firebase.auth
    private val pollDoc = db.collection("sessions").document("current_poll")
    private val roundsCollection = db.collection("poll_rounds")

    override suspend fun startPollAsHost(durationMs: Long): Result<Long> = runCatching {
        require(isCurrentUserHostInternal()) {
            "Nur der Host darf eine neue Umfrage starten."
        }

        val nowMs = Clock.System.now().toEpochMilliseconds()
        val endTimeMs = nowMs + durationMs
        val pollId = nowMs.toString()

        pollDoc.set(
            mapOf(
                "isActive" to true,
                "endTime" to endTimeMs,
                "pollId" to pollId,
                "hostUid" to HostAuthorizationConfig.HOST_UID
            )
        )

        endTimeMs
    }

    override suspend fun submitRatings(ratingsMap: Map<String, Int>): Result<Unit> = runCatching {
        require(ratingsMap.isNotEmpty()) { "Keine Bewertung zum Speichern vorhanden." }

        val userId = ensureUserId()
        val pollSnapshot = pollDoc.get()
        require(pollSnapshot.exists) { "Keine aktive Umfrage vorhanden." }

        val isActive = pollSnapshot.get<Boolean>("isActive")
        require(isActive) { "Die Umfrage ist bereits beendet." }

        val pollId = resolvePollId(pollSnapshot)

        val ratingDoc = roundsCollection
            .document(pollId)
            .collection("user_ratings")
            .document(userId)

        ratingDoc.set(
            mapOf(
                "ratings" to ratingsMap,
                "createdAt" to Clock.System.now().toEpochMilliseconds()
            )
        )
    }

    override suspend fun endPoll(): Result<Unit> = runCatching {
        require(isCurrentUserHostInternal()) {
            "Nur der Host darf die Umfrage beenden."
        }

        pollDoc.updateFields { "isActive" to false }
    }

    override suspend fun hasUserVoted(): Result<Boolean> = runCatching {
        val userId = ensureUserId()
        val pollSnapshot = pollDoc.get()
        if (!pollSnapshot.exists) return@runCatching false

        val isActive = pollSnapshot.get<Boolean>("isActive")
        if (!isActive) return@runCatching false

        val pollId = resolvePollId(pollSnapshot)

        val ratingDoc = roundsCollection
            .document(pollId)
            .collection("user_ratings")
            .document(userId)

        ratingDoc.get().exists
    }

    override suspend fun isCurrentUserHost(): Result<Boolean> = runCatching {
        isCurrentUserHostInternal()
    }

    override suspend fun loadCurrentPollSummary(): Result<List<PlayerSummary>> = runCatching {
        val pollSnapshot = pollDoc.get()
        if (!pollSnapshot.exists) return@runCatching emptyList()

        val pollId = resolvePollId(pollSnapshot)
        val ratingSnapshots = roundsCollection
            .document(pollId)
            .collection("user_ratings")
            .get()

        val aggregates = mutableMapOf<String, Pair<Int, Int>>()

        ratingSnapshots.documents.forEach { document ->
            val ratings = runCatching { document.get<Map<String, Int>>("ratings") }
                .getOrDefault(emptyMap())

            ratings.forEach { (playerName, rating) ->
                val (count, sum) = aggregates[playerName] ?: (0 to 0)
                aggregates[playerName] = (count + 1) to (sum + rating)
            }
        }

        aggregates
            .map { (playerName, aggregate) ->
                val (count, sum) = aggregate
                PlayerSummary(
                    playerName = playerName,
                    ratingCount = count,
                    averageRating = if (count == 0) 0.0 else sum.toDouble() / count.toDouble()
                )
            }
            .sortedWith(
                compareByDescending<PlayerSummary> { it.averageRating }
                    .thenByDescending { it.ratingCount }
                    .thenBy { it.playerName }
            )
    }

    override fun observePollState(): Flow<Result<PollSession>> {
        return pollDoc.snapshots
            .map { snapshot ->
                if (!snapshot.exists) {
                    Result.failure(IllegalStateException("Poll-Dokument existiert nicht."))
                } else {
                    val isActive = snapshot.get<Boolean>("isActive")
                    val endTimeMs = snapshot.get<Long>("endTime")
                    val pollId = resolvePollId(snapshot)
                    Result.success(PollSession(isActive = isActive, endTimeMs = endTimeMs, pollId = pollId))
                }
            }
            .catch { throwable ->
                emit(Result.failure(throwable))
            }
    }

    private fun resolvePollId(snapshot: DocumentSnapshot): String {
        return runCatching { snapshot.get<String>("pollId") }
            .getOrElse { snapshot.id }
            .ifBlank { snapshot.id }
    }

    private suspend fun isCurrentUserHostInternal(): Boolean {
        if (HostAuthorizationConfig.HOST_UID.isBlank()) {
            return false
        }
        val userId = ensureUserId()
        return userId == HostAuthorizationConfig.HOST_UID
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

class IsCurrentUserHostUseCase(
    private val repository: PollRepository
) {
    suspend operator fun invoke(): Result<Boolean> {
        return repository.isCurrentUserHost()
    }
}

class ObservePollStateUseCase(
    private val repository: PollRepository
) {
    operator fun invoke(): Flow<Result<PollSession>> {
        return repository.observePollState()
    }
}

class LoadCurrentPollSummaryUseCase(
    private val repository: PollRepository
) {
    suspend operator fun invoke(): Result<List<PlayerSummary>> {
        return repository.loadCurrentPollSummary()
    }
}

