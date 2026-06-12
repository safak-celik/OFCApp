package com.example.ofcapp.usecases

import com.example.ofcapp.auth.LoginSession
import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.firebase.PlayerRatingEntry
import com.example.ofcapp.firebase.PlayerSummary
import com.example.ofcapp.firebase.RatingOutlierPolicy
import com.example.ofcapp.utils.formatTimestampForFirebase
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.CollectionReference
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlin.collections.map
import kotlin.collections.plusAssign
import kotlin.time.Clock

data class PollSession(val isActive: Boolean, val endTimeMs: Long, val pollId: String, val selectedParticipants: List<String>)

interface PollRepository {
    suspend fun startPollAsHost(
        durationMs: Long,
        selectedParticipants: List<String>,
    ): Result<Long>

    suspend fun submitRatings(ratingsMap: Map<String, Int>): Result<Unit>

    suspend fun endPoll(): Result<Unit>

    suspend fun resetAllRatingsAsHost(): Result<Unit>

    suspend fun hasUserVoted(): Result<Boolean>

    suspend fun isCurrentUserHost(): Result<Boolean>

    suspend fun loadCurrentPollSummary(): Result<List<PlayerSummary>>

    suspend fun loadPlayerRatings(playerName: String): Result<List<PlayerRatingEntry>>

    fun observePollState(): Flow<Result<PollSession>>
}

class FirestorePollRepository : PollRepository {
    private val db = Firebase.firestore
    private val auth = Firebase.auth
    private val clubDoc get() = db.collection("clubs").document(ActiveClub.current.firestoreId)
    private val pollDoc get() = clubDoc.collection("sessions").document("current_poll")
    private val roundsCollection get() = clubDoc.collection("poll_rounds")
    private val summariesCollection get() = clubDoc.collection("poll_summaries")
    private val activeClubId: String
        get() = ActiveClub.current.firestoreId

    override suspend fun startPollAsHost(
        durationMs: Long,
        selectedParticipants: List<String>,
    ): Result<Long> = runCatching {
        require(isCurrentUserHostInternal()) {
            "Nur der Host darf eine neue Umfrage starten."
        }
        val normalizedSelectedParticipants =
            selectedParticipants
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
        require(normalizedSelectedParticipants.isNotEmpty()) {
            "Bitte wähle mindestens einen Teilnehmer für die Umfrage aus."
        }

        val existingPollSnapshot = pollDoc.get()
        if (existingPollSnapshot.exists) {
            val existingPollId = resolvePollId(existingPollSnapshot)
            val existingSummaryExists = summariesCollection.document(existingPollId).get().exists
            if (!existingSummaryExists) {
                // Vor dem Start einer neuen Runde die bisherige Runde dauerhaft sichern.
                persistSummaryForPoll(existingPollId)
            }
        }

        val nowMs = Clock.System.now().toEpochMilliseconds()
        val endTimeMs = nowMs + durationMs
        val pollId = nowMs.toString()

        pollDoc.set(
            mapOf(
                "isActive" to true,
                "endTime" to endTimeMs,
                "pollId" to pollId,
                "hostUid" to (LoginSessionStore.currentSession?.playerName ?: ensureUserId()),
                "selectedParticipants" to normalizedSelectedParticipants,
            ),
        )

        // Parent-Dokument anlegen, damit poll_rounds-Collection-Queries diese Runde finden.
        roundsCollection.document(pollId).set(
            mapOf(
                "createdAt" to nowMs,
                "createdAtFormatted" to formatTimestampForFirebase(nowMs),
                "selectedParticipants" to normalizedSelectedParticipants,
            ),
        )

        endTimeMs
    }

    override suspend fun submitRatings(ratingsMap: Map<String, Int>): Result<Unit> = runCatching {
        require(ratingsMap.isNotEmpty()) { "Keine Bewertung zum Speichern vorhanden." }

        val voterId = currentVoterId()
        val pollSnapshot = pollDoc.get()
        require(pollSnapshot.exists) { "Keine aktive Umfrage vorhanden." }

        val isActive = pollSnapshot.get<Boolean>("isActive")
        require(isActive) { "Die Umfrage ist bereits beendet." }

        val endTimeMs = pollSnapshot.get<Long>("endTime")
        val nowMs = Clock.System.now().toEpochMilliseconds()
        require(nowMs < endTimeMs) { "Die Abstimmungszeit ist abgelaufen." }

        val pollId = resolvePollId(pollSnapshot)

        val ratingDoc =
            roundsCollection
                .document(pollId)
                .collection("user_ratings")
                .document(voterId)

        ratingDoc.set(
            mapOf(
                "ratings" to ratingsMap,
                "voterName" to voterId,
                "createdAt" to Clock.System.now().toEpochMilliseconds(),
                "createdAtFormatted" to formatTimestampForFirebase(Clock.System.now().toEpochMilliseconds()),
            ),
        )

        // Beendet die Runde automatisch, sobald alle freigeschalteten Teilnehmer abgestimmt haben.
        runCatching {
            autoEndPollIfEveryoneVoted(
                pollId = pollId,
                selectedParticipants = extractSelectedParticipants(pollSnapshot),
            )
        }
    }

    override suspend fun endPoll(): Result<Unit> = runCatching {
        require(isCurrentUserHostInternal()) {
            "Nur der Host darf die Umfrage beenden."
        }

        val pollSnapshot = pollDoc.get()
        if (pollSnapshot.exists) {
            val pollId = resolvePollId(pollSnapshot)
            persistSummaryForPoll(pollId)
        }

        pollDoc.updateFields { "isActive" to false }
    }

    override suspend fun resetAllRatingsAsHost(): Result<Unit> = runCatching {
        require(isCurrentUserHostInternal()) {
            "Nur der Host darf alle Bewertungen löschen."
        }

        // Nur Ratings des aktiven Clubs loeschen.
        val allRatings = loadAllRatingDocumentsForClub()
        allRatings.forEach { ratingDoc ->
            ratingDoc.reference.delete()
        }

        // Danach bekannte Parent-Runden loeschen.
        val rounds = roundsCollection.get()
        rounds.documents.forEach { roundDoc ->
            roundsCollection.document(roundDoc.id).delete()
        }

        // Persistierte Summaries loeschen.
        val summaries = summariesCollection.get()
        summaries.documents.forEach { summaryDoc ->
            summariesCollection.document(summaryDoc.id).delete()
        }

        // Aktive Session deaktivieren, damit sauber neu gestartet werden kann.
        val pollSnapshot = pollDoc.get()
        if (pollSnapshot.exists) {
            pollDoc.updateFields {
                "isActive" to false
                "endTime" to 0L
            }
        }
    }

    private suspend fun persistSummaryForPoll(pollId: String) {
        val summary = computeSummary(pollId)
        val summaryData =
            summary.map { entry ->
                mapOf(
                    "playerName" to entry.playerName,
                    "ratingCount" to entry.ratingCount,
                    "averageRating" to entry.averageRating,
                )
            }

        summariesCollection.document(pollId).set(
            mapOf(
                "entries" to summaryData,
                "savedAt" to Clock.System.now().toEpochMilliseconds(),
                "savedAtFormatted" to formatTimestampForFirebase(Clock.System.now().toEpochMilliseconds()),
            ),
        )
    }

    private suspend fun autoEndPollIfEveryoneVoted(
        pollId: String,
        selectedParticipants: List<String>,
    ) {
        val expectedVotes = selectedParticipants.distinct().size
        if (expectedVotes == 0) return

        val voteCount =
            roundsCollection
                .document(pollId)
                .collection("user_ratings")
                .get()
                .documents
                .size
        if (voteCount < expectedVotes) return

        val latestPollSnapshot = pollDoc.get()
        if (!latestPollSnapshot.exists) return

        val latestPollId = resolvePollId(latestPollSnapshot)
        val isStillActive = runCatching { latestPollSnapshot.get<Boolean>("isActive") }.getOrDefault(false)
        if (!isStillActive || latestPollId != pollId) return

        val summaryRef = summariesCollection.document(pollId)
        if (!summaryRef.get().exists) {
            persistSummaryForPoll(pollId)
        }

        pollDoc.updateFields {
            "isActive" to false
        }
    }

    private suspend fun computeSummary(pollId: String): List<PlayerSummary> {
        val ratingSnapshots =
            roundsCollection
                .document(pollId)
                .collection("user_ratings")
                .get()

        val allEntries = mutableListOf<PlayerRatingEntry>()
        ratingSnapshots.documents.forEach { document ->
            val ratings = extractRatings(document)
            val createdAtMs = runCatching { document.get<Long>("createdAt") }.getOrDefault(0L)
            ratings.forEach { (playerName, rating) ->
                allEntries +=
                    PlayerRatingEntry(
                        playerName = playerName,
                        rating = rating,
                        voterId = document.id,
                        pollId = pollId,
                        createdAtMs = createdAtMs,
                    )
            }
        }

        return aggregatePlayerSummaries(extractValidEntriesByPlayer(allEntries))
    }

    override suspend fun loadCurrentPollSummary(): Result<List<PlayerSummary>> = runCatching {
        val allRatings = loadAllRatingDocumentsForClub()
        val allEntries = mutableListOf<PlayerRatingEntry>()

        allRatings.forEach { document ->
            val ratings = extractRatings(document)
            val pollId = extractRoundIdFromPath(document.reference.path)
            val createdAtMs = runCatching { document.get<Long>("createdAt") }.getOrDefault(0L)

            ratings.forEach { (playerName, rating) ->
                allEntries +=
                    PlayerRatingEntry(
                        playerName = playerName,
                        rating = rating,
                        voterId = document.id,
                        pollId = pollId,
                        createdAtMs = createdAtMs,
                    )
            }
        }

        aggregatePlayerSummaries(extractValidEntriesByPlayer(allEntries))
    }

    private fun extractValidEntriesByPlayer(entries: List<PlayerRatingEntry>): Map<String, List<PlayerRatingEntry>> = entries
        .groupBy { it.playerName }
        .mapValues { (_, playerEntries) ->
            val invalidKeys = RatingOutlierPolicy.detectInvalidEntryKeys(playerEntries)
            playerEntries.filter { RatingOutlierPolicy.entryKey(it) !in invalidKeys }
        }

    private fun aggregatePlayerSummaries(validEntriesByPlayer: Map<String, List<PlayerRatingEntry>>): List<PlayerSummary> = validEntriesByPlayer
        .filterValues { it.isNotEmpty() }
        .map { (playerName, aggregate) ->
            val count = aggregate.size
            val sum = aggregate.sumOf { it.rating }
            PlayerSummary(
                playerName = playerName,
                ratingCount = count,
                averageRating = if (count == 0) 0.0 else sum.toDouble() / count.toDouble(),
            )
        }
        .sortedWith(
            compareByDescending<PlayerSummary> { it.averageRating }
                .thenByDescending { it.ratingCount }
                .thenBy { it.playerName },
        )

    override suspend fun hasUserVoted(): Result<Boolean> = runCatching {
        val voterId = currentVoterId()
        val pollSnapshot = pollDoc.get()
        if (!pollSnapshot.exists) return@runCatching false

        val isActive = pollSnapshot.get<Boolean>("isActive")
        if (!isActive) return@runCatching false

        val pollId = resolvePollId(pollSnapshot)

        val ratingDoc =
            roundsCollection
                .document(pollId)
                .collection("user_ratings")
                .document(voterId)

        ratingDoc.get().exists
    }

    override suspend fun isCurrentUserHost(): Result<Boolean> = runCatching {
        isCurrentUserHostInternal()
    }

    override suspend fun loadPlayerRatings(playerName: String): Result<List<PlayerRatingEntry>> = runCatching {
        val requestedPlayerName = playerName.trim()
        require(requestedPlayerName.isNotEmpty()) { "Spielername darf nicht leer sein." }

        val allRatings = loadAllRatingDocumentsForClub()
        val entries = mutableListOf<PlayerRatingEntry>()

        allRatings.forEach { document ->
            val ratings = extractRatings(document)
            val rating = ratings[requestedPlayerName] ?: return@forEach
            val pollId = extractRoundIdFromPath(document.reference.path)
            val createdAtMs = runCatching { document.get<Long>("createdAt") }.getOrDefault(0L)

            entries +=
                PlayerRatingEntry(
                    playerName = requestedPlayerName,
                    rating = rating,
                    voterId = document.id,
                    pollId = pollId,
                    createdAtMs = createdAtMs,
                )
        }

        entries.sortedWith(
            compareByDescending<PlayerRatingEntry> { it.createdAtMs }
                .thenByDescending { it.pollId }
                .thenBy { it.voterId },
        )
    }

    private fun extractRatings(document: DocumentSnapshot): Map<String, Int> {
        runCatching { document.get<Map<String, Int>>("ratings") }
            .getOrNull()
            ?.let { return it }

        runCatching { document.get<Map<String, Long>>("ratings") }
            .getOrNull()
            ?.let { ratings -> return ratings.mapValues { it.value.toInt() } }

        runCatching { document.get<Map<String, Double>>("ratings") }
            .getOrNull()
            ?.let { ratings -> return ratings.mapValues { it.value.toInt() } }

        return emptyMap()
    }

    override fun observePollState(): Flow<Result<PollSession>> = pollDoc.snapshots
        .map { snapshot ->
            if (!snapshot.exists) {
                // Kein aktiver Poll = normaler, leerer Zustand, kein Fehler
                Result.success(
                    PollSession(
                        isActive = false,
                        endTimeMs = 0L,
                        pollId = "",
                        selectedParticipants = emptyList(),
                    ),
                )
            } else {
                val isActive = snapshot.get<Boolean>("isActive")
                val endTimeMs = snapshot.get<Long>("endTime")
                val pollId = resolvePollId(snapshot)
                val selectedParticipants = extractSelectedParticipants(snapshot)
                Result.success(
                    PollSession(
                        isActive = isActive,
                        endTimeMs = endTimeMs,
                        pollId = pollId,
                        selectedParticipants = selectedParticipants,
                    ),
                )
            }
        }
        .catch { throwable ->
            emit(Result.failure(throwable))
        }

    private fun resolvePollId(snapshot: DocumentSnapshot): String = runCatching { snapshot.get<String>("pollId") }
        .getOrElse { snapshot.id }
        .ifBlank { snapshot.id }

    private fun extractSelectedParticipants(snapshot: DocumentSnapshot): List<String> {
        runCatching { snapshot.get<List<String>>("selectedParticipants") }
            .getOrNull()
            ?.let { participants ->
                return participants
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
            }

        return emptyList()
    }

    private suspend fun loadAllRatingDocumentsForClub(): List<DocumentSnapshot> = loadRatingDocumentsFrom(roundsCollection)

    private suspend fun loadRatingDocumentsFrom(roundsSource: CollectionReference): List<DocumentSnapshot> = runCatching {
        val rounds = roundsSource.get().documents
        // Alle Subcollection-Requests PARALLEL ausführen statt sequenziell
        coroutineScope {
            rounds.map { roundDoc ->
                async {
                    runCatching {
                        roundsSource
                            .document(roundDoc.id)
                            .collection("user_ratings")
                            .get()
                            .documents
                    }.getOrDefault(emptyList())
                }
            }.awaitAll().flatten()
        }
    }.getOrDefault(emptyList())

    private fun extractRoundIdFromPath(path: String): String {
        val segments = path.split("/")
        val roundIndex = segments.indexOf("poll_rounds")
        if (roundIndex == -1) return ""
        return segments.getOrNull(roundIndex + 1).orEmpty()
    }

    private suspend fun isCurrentUserHostInternal(): Boolean {
        LoginSessionStore.currentSession?.let { session ->
            if (session.clubKey == ActiveClub.current.key) {
                return session.isHost
            }
        }

        val userId = ensureUserId()
        val sessionSnapshot = db.collection("app_sessions").document(userId).get()
        if (!sessionSnapshot.exists) {
            return false
        }

        val sessionClubId =
            runCatching { sessionSnapshot.get<String>("clubId") }
                .getOrNull()
                .orEmpty()
                .trim()
        if (sessionClubId.isNotEmpty() && sessionClubId != activeClubId) {
            return false
        }

        val playerName =
            runCatching { sessionSnapshot.get<String>("playerName") }
                .getOrNull()
                .orEmpty()
                .trim()
        if (playerName.isEmpty()) {
            return false
        }

        val resolvedClubKey =
            when {
                sessionClubId.isNotEmpty() && PlayerDirectory.isPlayerKnown(playerName, sessionClubId) -> sessionClubId
                else -> PlayerDirectory.findClubForPlayer(playerName)?.key.orEmpty()
            }
        if (resolvedClubKey.isEmpty() || resolvedClubKey != ActiveClub.current.key) {
            return false
        }

        val isHost = PlayerDirectory.isHost(playerName, resolvedClubKey)
        LoginSessionStore.currentSession =
            LoginSession(
                playerName = playerName,
                isHost = isHost,
                clubKey = resolvedClubKey,
            )
        return isHost
    }

    private suspend fun ensureUserId(): String {
        auth.currentUser?.uid?.let { return it }

        auth.signInAnonymously()
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Kein eingeloggter User verfügbar.")
    }

    private fun currentVoterId(): String {
        val voterId = LoginSessionStore.currentSession?.playerName.orEmpty().trim()
        require(voterId.isNotEmpty()) { "Dein Spielername konnte nicht geladen werden." }
        return voterId
    }
}

class StartPollAsHostUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(
        durationMs: Long = DEFAULT_DURATION_MS,
        selectedParticipants: List<String>,
    ): Result<Long> = repository.startPollAsHost(durationMs, selectedParticipants)

    // TODO Revert this later
    private companion object {
        const val DEFAULT_DURATION_MS: Long = 3 * 60 * 1000
    }
}

class SubmitRatingsUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(ratingsMap: Map<String, Int>): Result<Unit> = repository.submitRatings(ratingsMap)
}

class EndPollUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.endPoll()
}

class ResetAllRatingsAsHostUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.resetAllRatingsAsHost()
}

class HasUserVotedUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(): Result<Boolean> = repository.hasUserVoted()
}

class IsCurrentUserHostUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(): Result<Boolean> = repository.isCurrentUserHost()
}

class ObservePollStateUseCase(private val repository: PollRepository) {
    operator fun invoke(): Flow<Result<PollSession>> = repository.observePollState()
}

class LoadCurrentPollSummaryUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(): Result<List<PlayerSummary>> = repository.loadCurrentPollSummary()
}

class LoadPlayerRatingsUseCase(private val repository: PollRepository) {
    suspend operator fun invoke(playerName: String): Result<List<PlayerRatingEntry>> = repository.loadPlayerRatings(playerName)
}
