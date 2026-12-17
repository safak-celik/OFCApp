package com.example.clubsrating.feature.poll.data.repository

import com.example.clubsrating.auth.LoginSessionStore
import com.example.clubsrating.config.ActiveClub
import com.example.clubsrating.core.auth.guardTeamSessionSnapshots
import com.example.clubsrating.core.auth.teamSessionResult
import com.example.clubsrating.core.data.asFirestoreFailure
import com.example.clubsrating.core.data.awaitServerWrite
import com.example.clubsrating.feature.poll.domain.model.PotdSession
import com.example.clubsrating.feature.poll.domain.model.PotdWinner
import com.example.clubsrating.feature.poll.domain.policy.PotdAwardPolicy
import com.example.clubsrating.feature.poll.domain.policy.PotdVotingPolicy
import com.example.clubsrating.feature.poll.domain.policy.VotingAutoEndPolicy
import com.example.clubsrating.feature.poll.domain.policy.VotingQuorumPolicy
import com.example.clubsrating.feature.poll.domain.repository.PotdRepository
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

class FirestorePotdRepository : PotdRepository {
    private val db = Firebase.firestore
    private val clubDoc get() = db.collection("clubs").document(ActiveClub.current.firestoreId)
    private val currentPotdDoc get() = clubDoc.collection("sessions").document("current_potd")
    private val roundsCollection get() = clubDoc.collection("potd_rounds")
    private val winnersCollection get() = clubDoc.collection("potd_winners")
    private val stateCollection get() = clubDoc.collection("potd_state")
    private val activeClubId: String
        get() = ActiveClub.current.firestoreId

    override suspend fun startPotdAsHost(
        durationMs: Long,
        selectedParticipants: List<String>,
    ): Result<Long> = teamSessionResult {
        val existingSnapshot = currentPotdDoc.get()
        if (existingSnapshot.exists) {
            val existingPotdId = resolvePotdId(existingSnapshot)
            finalizeWinnerForRound(existingPotdId)
        }

        val nowMs = Clock.System.now().toEpochMilliseconds()
        val endTimeMs = if (durationMs == 0L) 0L else nowMs + durationMs
        val potdId = nowMs.toString()

        currentPotdDoc.set(
            mapOf(
                "isActive" to true,
                "sessionType" to "potd",
                "endTime" to endTimeMs,
                "potdId" to potdId,
                "creatorPlayerName" to currentPlayerNameRequired(),
                "selectedParticipants" to selectedParticipants,
                "createdAt" to nowMs,
                "createdAtFormatted" to formatTimestampForFirebase(nowMs),
            ),
        )

        roundsCollection.document(potdId).set(
            mapOf(
                "createdAt" to nowMs,
                "createdAtFormatted" to formatTimestampForFirebase(nowMs),
                "selectedParticipants" to selectedParticipants,
            ),
        )

        endTimeMs
    }

    override suspend fun submitVote(selectedPlayerName: String): Result<Unit> = teamSessionResult {
        val voterName = currentPlayerNameRequired().trim()

        val pollSnapshot = currentPotdDoc.get()
        require(pollSnapshot.exists) { "Keine aktive Player-of-the-Day-Umfrage vorhanden." }
        val isActive = runCatching { pollSnapshot.get<Boolean>("isActive") }.getOrDefault(false)
        require(isActive) { "Die Umfrage ist bereits beendet." }

        val participants = extractSelectedParticipants(pollSnapshot)
        val normalizedSelectedPlayer = selectedPlayerName.trim()

        val potdId = resolvePotdId(pollSnapshot)
        val voteDoc =
            roundsCollection
                .document(potdId)
                .collection("user_votes")
                .document(voterName)

        PotdVotingPolicy.validateVote(
            voterName = voterName,
            selectedPlayerName = normalizedSelectedPlayer,
            participants = participants,
            hasAlreadyVoted = voteDoc.get().exists,
        ).getOrThrow()

        awaitServerWrite {
            voteDoc.set(
                mapOf(
                    "selectedPlayer" to normalizedSelectedPlayer,
                    "createdAt" to Clock.System.now().toEpochMilliseconds(),
                    "createdAtFormatted" to formatTimestampForFirebase(Clock.System.now().toEpochMilliseconds()),
                ),
            )
        }

        VotingAutoEndPolicy.afterVote(isHost = isCurrentUserHostInternal()) {
            autoEndPotdIfEveryoneVoted(
                potdId = potdId,
                selectedParticipants = participants,
            )
        }
    }

    override suspend fun endPotdAsHost(): Result<Unit> = teamSessionResult {
        val snapshot = currentPotdDoc.get()
        if (snapshot.exists) {
            val potdId = resolvePotdId(snapshot)
            finalizeWinnerForRound(potdId)
            currentPotdDoc.updateFields {
                "isActive" to false
                "endTime" to 0L
            }
        }
    }

    override suspend fun hasUserVoted(): Result<Boolean> = teamSessionResult {
        val voterId = currentVoterId()
        val snapshot = currentPotdDoc.get()
        if (!snapshot.exists) return@teamSessionResult false

        val isActive = runCatching { snapshot.get<Boolean>("isActive") }.getOrDefault(false)
        if (!isActive) return@teamSessionResult false

        val potdId = resolvePotdId(snapshot)
        val voteDoc =
            roundsCollection
                .document(potdId)
                .collection("user_votes")
                .document(voterId)

        voteDoc.get().exists
    }

    override suspend fun isCurrentUserHost(): Result<Boolean> = teamSessionResult {
        isCurrentUserHostInternal()
    }

    override fun observeCurrentWinner(): Flow<Result<PotdWinner?>> = stateCollection.document("current_winner")
        .snapshots(includeMetadataChanges = true)
        .guardTeamSessionSnapshots()
        .filterNot { snapshot -> snapshot.metadata.isFromCache && !snapshot.exists }
        .map { snapshot -> Result.success(winnerOf(snapshot)) }
        .distinctUntilChanged()
        .catch { throwable -> emit(Result.failure(throwable.asFirestoreFailure())) }

    private fun winnerOf(snapshot: DocumentSnapshot): PotdWinner? {
        if (!snapshot.exists) return null
        val playerName = runCatching { snapshot.get<String>("playerName") }.getOrDefault("")
        val potdId = runCatching { snapshot.get<String>("potdId") }.getOrDefault("")
        if (playerName.isBlank() || potdId.isBlank()) return null

        return PotdWinner(
            playerName = playerName,
            potdId = potdId,
            voteCount = runCatching { snapshot.get<Long>("voteCount") }.getOrDefault(0L).toInt(),
            awardedAtMs = runCatching { snapshot.get<Long>("awardedAt") }.getOrDefault(0L),
        )
    }

    override suspend fun loadPlayerPotdTitlesCount(playerName: String): Result<Int> = teamSessionResult {
        val normalizedPlayerName = playerName.trim()

        winnersCollection.get().documents
            .count { document ->
                runCatching { document.get<String>("playerName") }
                    .getOrDefault("")
                    .equals(normalizedPlayerName, ignoreCase = true)
            }
    }

    override fun observePotdState(): Flow<Result<PotdSession>> = currentPotdDoc.snapshots.guardTeamSessionSnapshots()
        .map { snapshot ->
            if (!snapshot.exists) {
                Result.success(
                    PotdSession(
                        isActive = false,
                        endTimeMs = 0L,
                        potdId = "",
                        selectedParticipants = emptyList(),
                    ),
                )
            } else {
                Result.success(
                    PotdSession(
                        isActive = runCatching { snapshot.get<Boolean>("isActive") }.getOrDefault(false),
                        endTimeMs = runCatching { snapshot.get<Long>("endTime") }.getOrDefault(0L),
                        potdId = resolvePotdId(snapshot),
                        selectedParticipants = extractSelectedParticipants(snapshot),
                        creatorPlayerName = snapshot.get<String?>("creatorPlayerName"),
                    ),
                )
            }
        }
        .catch { throwable -> emit(Result.failure(throwable.asFirestoreFailure())) }

    private suspend fun finalizeWinnerForRound(potdId: String) {
        if (potdId.isBlank()) return

        val votesSnapshot =
            roundsCollection
                .document(potdId)
                .collection("user_votes")
                .get()

        val votes =
            votesSnapshot.documents.mapNotNull { document ->
                val selectedPlayer = runCatching { document.get<String>("selectedPlayer") }.getOrDefault("").trim()
                if (selectedPlayer.isEmpty()) return@mapNotNull null

                Triple(
                    selectedPlayer,
                    runCatching { document.get<Long>("createdAt") }.getOrDefault(0L),
                    document.id,
                )
            }

        val winnerByVotes =
            votes
                .groupBy { it.first }
                .map { (playerName, playerVotes) ->
                    val earliestVoteAt = playerVotes.minOfOrNull { it.second } ?: Long.MAX_VALUE
                    val tieBreakLexicographic = playerVotes.minOfOrNull { it.third } ?: ""
                    WinnerCandidate(
                        playerName = playerName,
                        voteCount = playerVotes.size,
                        earliestVoteAt = earliestVoteAt,
                        tieBreakId = tieBreakLexicographic,
                    )
                }
                .sortedWith(
                    compareByDescending<WinnerCandidate> { it.voteCount }
                        .thenBy { it.earliestVoteAt }
                        .thenBy { it.tieBreakId }
                        .thenBy { it.playerName },
                )
                .firstOrNull()

        val awardedAt = Clock.System.now().toEpochMilliseconds()
        val counted = winnerByVotes?.let {
            winnerFields(it.playerName, potdId, it.voteCount.toLong(), awardedAt, formatTimestampForFirebase(awardedAt))
        }

        val winnerRef = winnersCollection.document(potdId)
        val sessionRef = currentPotdDoc
        val currentWinnerRef = stateCollection.document("current_winner")
        // The server trigger and other devices finalize the same round, so check and write atomically.
        db.runTransaction {
            val saved = get(winnerRef)
            val session = get(sessionRef)
            val award = PotdAwardPolicy.decide(
                awarded = if (saved.exists) storedWinnerFields(saved) else null,
                counted = counted,
                roundId = potdId,
                currentRoundId = if (session.exists) resolvePotdId(session) else null,
            ) ?: return@runTransaction
            if (award.storeWinner) set(winnerRef, award.winner)
            if (award.updateCurrentWinner) set(currentWinnerRef, award.winner)
        }
    }

    private fun storedWinnerFields(snapshot: DocumentSnapshot) = winnerFields(
        playerName = snapshot.get<String>("playerName"),
        potdId = snapshot.get<String>("potdId"),
        voteCount = snapshot.get<Long>("voteCount"),
        awardedAt = snapshot.get<Long>("awardedAt"),
        awardedAtFormatted = snapshot.get<String>("awardedAtFormatted"),
    )

    private fun winnerFields(
        playerName: String,
        potdId: String,
        voteCount: Long,
        awardedAt: Long,
        awardedAtFormatted: String,
    ): Map<String, Any> = mapOf(
        "playerName" to playerName,
        "potdId" to potdId,
        "voteCount" to voteCount,
        "awardedAt" to awardedAt,
        "awardedAtFormatted" to awardedAtFormatted,
    )

    private suspend fun autoEndPotdIfEveryoneVoted(
        potdId: String,
        selectedParticipants: List<String>,
    ) {
        val expectedVoters =
            VotingQuorumPolicy.expectedVoters(
                selectedParticipants = selectedParticipants,
                registeredPlayers = loadRegisteredPlayerNames(),
            )
        val voterIds =
            roundsCollection
                .document(potdId)
                .collection("user_votes")
                .get()
                .documents
                .map { it.id }
        if (!VotingQuorumPolicy.isComplete(expectedVoters, voterIds)) return

        val latestPotdSnapshot = currentPotdDoc.get()
        if (!latestPotdSnapshot.exists) return

        val latestPotdId = resolvePotdId(latestPotdSnapshot)
        val isStillActive = runCatching { latestPotdSnapshot.get<Boolean>("isActive") }.getOrDefault(false)
        if (!isStillActive || latestPotdId != potdId) return

        finalizeWinnerForRound(potdId)

        currentPotdDoc.updateFields {
            "isActive" to false
            "endTime" to 0L
        }
    }

    private fun resolvePotdId(snapshot: DocumentSnapshot): String = runCatching { snapshot.get<String>("potdId") }
        .getOrElse { snapshot.id }
        .ifBlank { snapshot.id }

    private fun extractSelectedParticipants(snapshot: DocumentSnapshot): List<String> {
        runCatching { snapshot.get<List<String>>("selectedParticipants") }
            .getOrNull()
            ?.let { return normalizeParticipants(it) }
        return emptyList()
    }

    private fun normalizeParticipants(participants: List<String>): List<String> = participants
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()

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

    private data class WinnerCandidate(val playerName: String, val voteCount: Int, val earliestVoteAt: Long, val tieBreakId: String)
}
