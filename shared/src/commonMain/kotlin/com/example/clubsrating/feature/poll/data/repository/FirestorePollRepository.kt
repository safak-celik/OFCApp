package com.example.clubsrating.feature.poll.data.repository

import com.example.clubsrating.auth.LoginSessionStore
import com.example.clubsrating.config.ActiveClub
import com.example.clubsrating.core.auth.guardTeamSessionSnapshots
import com.example.clubsrating.core.auth.requireTeamSessionUserId
import com.example.clubsrating.core.auth.teamSessionResult
import com.example.clubsrating.core.data.asFirestoreFailure
import com.example.clubsrating.core.data.awaitServerWrite
import com.example.clubsrating.feature.poll.domain.model.PlayerRatingEntry
import com.example.clubsrating.feature.poll.domain.model.PollResults
import com.example.clubsrating.feature.poll.domain.model.PollSession
import com.example.clubsrating.feature.poll.domain.policy.aggregatePlayerSummaries
import com.example.clubsrating.feature.poll.domain.repository.PollRepository
import com.example.clubsrating.utils.formatTimestampForFirebase
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

class FirestorePollRepository : PollRepository {
    private val db = Firebase.firestore
    private val clubDoc get() = db.collection("clubs").document(ActiveClub.current.firestoreId)
    private val pollDoc get() = clubDoc.collection("sessions").document("current_poll")
    private val roundsCollection get() = clubDoc.collection("poll_rounds")

    // Ballots name their voter, so results come from here: the server publishes them without names once a round is over.
    private val resultsCollection get() = clubDoc.collection("poll_results")
    private val activeClubId: String
        get() = ActiveClub.current.firestoreId

    override suspend fun startPollAsHost(
        durationMs: Long,
        selectedParticipants: List<String>,
    ): Result<Long> = teamSessionResult {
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

        awaitServerWrite {
            ratingDoc.set(
                mapOf(
                    "ratings" to ratingsMap,
                    "voterName" to voterId,
                    "createdAt" to Clock.System.now().toEpochMilliseconds(),
                    "createdAtFormatted" to formatTimestampForFirebase(Clock.System.now().toEpochMilliseconds()),
                ),
            )
        }
        // The server ends the round once everyone has voted; only it can see who has.
    }

    override suspend fun endPoll(): Result<Unit> = teamSessionResult {
        pollDoc.updateFields { "isActive" to false }
    }

    override suspend fun resetAllRatingsAsHost(): Result<Unit> = teamSessionResult {
        // The server removes the ballots, result and summary of every round deleted here. Rounds go first, so that
        // ending the running round below does not publish it.
        roundsCollection.get().documents.forEach { roundDoc ->
            roundsCollection.document(roundDoc.id).delete()
        }

        val pollSnapshot = pollDoc.get()
        if (pollSnapshot.exists) {
            pollDoc.updateFields {
                "isActive" to false
                "endTime" to 0L
            }
        }
    }

    override fun observePollResults(): Flow<Result<PollResults>> = resultsCollection
        // With metadata changes, so that "there really are no results" arrives as well after an empty cache.
        .snapshots(includeMetadataChanges = true)
        .guardTeamSessionSnapshots()
        .filterNot { snapshot -> snapshot.metadata.isFromCache && snapshot.documents.isEmpty() }
        .map { snapshot ->
            Result.success(
                PollResults(
                    summaries = aggregatePlayerSummaries(snapshot.documents.flatMap(::ratingEntriesOf)),
                    roundIds = snapshot.documents.mapTo(mutableSetOf()) { it.id },
                ),
            )
        }
        .distinctUntilChanged()
        .catch { throwable -> emit(Result.failure(throwable.asFirestoreFailure())) }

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
        loadPublishedRatings()
            .filter { it.playerName == requestedPlayerName }
            .sortedWith(compareByDescending<PlayerRatingEntry> { it.createdAtMs }.thenByDescending { it.pollId })
    }

    private suspend fun loadPublishedRatings(): List<PlayerRatingEntry> = resultsCollection.get().documents.flatMap(::ratingEntriesOf)

    private fun ratingEntriesOf(document: DocumentSnapshot): List<PlayerRatingEntry> = publishedRatingEntries(
        pollId = document.id,
        createdAtMs = document.get<Long?>("createdAt") ?: 0L,
        ratingsByPlayer = document.get<Map<String, List<Long>>>("ratings"),
    )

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
            emit(Result.failure(throwable.asFirestoreFailure()))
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

    // Personal sessions carry the server-side role; Firestore rules enforce it independently.
    private fun isCurrentUserHostInternal(): Boolean {
        val session = LoginSessionStore.personalSession ?: return false
        return session.isHost && session.clubKey == activeClubId
    }

    private fun currentVoterId(): String {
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
