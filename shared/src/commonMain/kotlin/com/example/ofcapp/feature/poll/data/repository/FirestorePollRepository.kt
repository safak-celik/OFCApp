package com.example.ofcapp.feature.poll.data.repository

import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.core.auth.guardTeamSessionSnapshots
import com.example.ofcapp.core.auth.requireTeamSessionUserId
import com.example.ofcapp.core.auth.teamSessionResult
import com.example.ofcapp.feature.poll.domain.model.PlayerRatingEntry
import com.example.ofcapp.feature.poll.domain.model.PlayerSummary
import com.example.ofcapp.feature.poll.domain.model.PollSession
import com.example.ofcapp.feature.poll.domain.policy.VotingQuorumPolicy
import com.example.ofcapp.feature.poll.domain.policy.aggregatePlayerSummaries
import com.example.ofcapp.feature.poll.domain.repository.PollRepository
import com.example.ofcapp.utils.formatTimestampForFirebase
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.CollectionReference
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

class FirestorePollRepository : PollRepository {
    private val db = Firebase.firestore
    private val clubDoc get() = db.collection("clubs").document(ActiveClub.current.firestoreId)
    private val pollDoc get() = clubDoc.collection("sessions").document("current_poll")
    private val roundsCollection get() = clubDoc.collection("poll_rounds")
    private val summariesCollection get() = clubDoc.collection("poll_summaries")
    private val activeClubId: String
        get() = ActiveClub.current.firestoreId

    override suspend fun startPollAsHost(
        durationMs: Long,
        selectedParticipants: List<String>,
    ): Result<Long> = teamSessionResult {
        val existingPollSnapshot = pollDoc.get()
        if (existingPollSnapshot.exists) {
            val existingPollId = resolvePollId(existingPollSnapshot)
            val existingSummaryExists = summariesCollection.document(existingPollId).get().exists
            if (!existingSummaryExists) {
                persistSummaryForPoll(existingPollId)
            }
        }

        val nowMs = Clock.System.now().toEpochMilliseconds()
        val endTimeMs = if (durationMs == 0L) 0L else nowMs + durationMs
        val pollId = nowMs.toString()

        pollDoc.set(
            mapOf(
                "isActive" to true,
                "sessionType" to "poll",
                "endTime" to endTimeMs,
                "pollId" to pollId,
                "hostUid" to currentPlayerNameOrUid(),
                "selectedParticipants" to selectedParticipants,
            ),
        )

        roundsCollection.document(pollId).set(
            mapOf(
                "createdAt" to nowMs,
                "createdAtFormatted" to formatTimestampForFirebase(nowMs),
                "selectedParticipants" to selectedParticipants,
            ),
        )

        endTimeMs
    }

    override suspend fun submitRatings(ratingsMap: Map<String, Int>): Result<Unit> = teamSessionResult {
        val voterId = currentVoterId()
        val pollSnapshot = pollDoc.get()
        require(pollSnapshot.exists) { "Keine aktive Umfrage vorhanden." }

        val isActive = pollSnapshot.get<Boolean>("isActive")
        require(isActive) { "Die Umfrage ist bereits beendet." }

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

        runCatching {
            autoEndPollIfEveryoneVoted(pollId = pollId)
        }
    }

    override suspend fun endPoll(): Result<Unit> = teamSessionResult {
        val pollSnapshot = pollDoc.get()
        if (pollSnapshot.exists) {
            val pollId = resolvePollId(pollSnapshot)
            persistSummaryForPoll(pollId)
        }

        pollDoc.updateFields { "isActive" to false }
    }

    override suspend fun resetAllRatingsAsHost(): Result<Unit> = teamSessionResult {
        val allRatings = loadAllRatingDocumentsForClub()
        allRatings.forEach { ratingDoc ->
            ratingDoc.reference.delete()
        }

        val rounds = roundsCollection.get()
        rounds.documents.forEach { roundDoc ->
            roundsCollection.document(roundDoc.id).delete()
        }

        val summaries = summariesCollection.get()
        summaries.documents.forEach { summaryDoc ->
            summariesCollection.document(summaryDoc.id).delete()
        }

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

    private suspend fun autoEndPollIfEveryoneVoted(pollId: String) {
        val roundSnapshot = roundsCollection.document(pollId).get()
        if (!roundSnapshot.exists) return

        val expectedVoters =
            VotingQuorumPolicy.expectedVoters(
                selectedParticipants = extractSelectedParticipants(roundSnapshot),
                registeredPlayers = PlayerDirectory.registeredPlayersForClub(ActiveClub.current.key),
            )
        val voterIds =
            roundsCollection
                .document(pollId)
                .collection("user_ratings")
                .get()
                .documents
                .map { it.id }
        if (!VotingQuorumPolicy.isComplete(expectedVoters, voterIds)) return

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

        return aggregatePlayerSummaries(allEntries)
    }

    override suspend fun loadCurrentPollSummary(): Result<List<PlayerSummary>> = teamSessionResult {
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

        aggregatePlayerSummaries(allEntries)
    }

    override suspend fun hasUserVoted(): Result<Boolean> = teamSessionResult {
        val voterId = currentVoterId()
        val pollSnapshot = pollDoc.get()
        if (!pollSnapshot.exists) return@teamSessionResult false

        val isActive = pollSnapshot.get<Boolean>("isActive")
        if (!isActive) return@teamSessionResult false

        val pollId = resolvePollId(pollSnapshot)

        val ratingDoc =
            roundsCollection
                .document(pollId)
                .collection("user_ratings")
                .document(voterId)

        ratingDoc.get().exists
    }

    override suspend fun isCurrentUserHost(): Result<Boolean> = teamSessionResult {
        isCurrentUserHostInternal()
    }

    override suspend fun loadPlayerRatings(playerName: String): Result<List<PlayerRatingEntry>> = teamSessionResult {
        val requestedPlayerName = playerName.trim()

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

    override fun observePollState(): Flow<Result<PollSession>> = pollDoc.snapshots.guardTeamSessionSnapshots()
        .map { snapshot ->
            if (!snapshot.exists) {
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
                        creatorPlayerName = snapshot.get<String?>("hostUid"),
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

    // Personal sessions carry the server-side role; Firestore rules enforce it independently.
    private fun isCurrentUserHostInternal(): Boolean {
        val session = LoginSessionStore.personalSession ?: return false
        return session.isHost && session.clubKey == activeClubId
    }

    private suspend fun currentVoterId(): String {
        val voterId = currentPlayerNameRequired().trim()
        require(voterId.isNotEmpty()) { "Dein Spielername konnte nicht geladen werden." }
        return voterId
    }

    private fun currentPlayerNameRequired(): String {
        val playerName = LoginSessionStore.personalSession?.playerName?.trim().orEmpty()
        require(playerName.isNotEmpty()) { "Dein Spielername konnte nicht geladen werden." }
        return playerName
    }

    private fun currentPlayerNameOrUid(): String =
        LoginSessionStore.personalSession?.playerName?.trim()?.ifEmpty { null } ?: requireTeamSessionUserId()
}
