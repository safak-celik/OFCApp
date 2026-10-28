package com.example.ofcapp.data.repository.potd

import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.domain.model.VotingEndOption
import com.example.ofcapp.domain.model.potd.PotdSession
import com.example.ofcapp.domain.model.potd.PotdWinner
import com.example.ofcapp.domain.repository.PotdRepository
import com.example.ofcapp.utils.formatTimestampForFirebase
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

class DomainPotdRepository : PotdRepository {
    private val db = Firebase.firestore
    private val auth = Firebase.auth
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
    ): Result<Long> = runCatching {
        require(VotingEndOption.entries.any { it.durationMs == durationMs }) { "Ungültige Umfragedauer." }
        require(isCurrentUserHostInternal()) { "Nur der Host darf 'Player of the Day' starten." }

        val normalizedParticipants = normalizeParticipants(selectedParticipants)
        require(normalizedParticipants.isNotEmpty()) { "Bitte wähle mindestens einen Teilnehmer aus." }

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
                "selectedParticipants" to normalizedParticipants,
                "createdAt" to nowMs,
                "createdAtFormatted" to formatTimestampForFirebase(nowMs),
            ),
        )

        roundsCollection.document(potdId).set(
            mapOf(
                "createdAt" to nowMs,
                "createdAtFormatted" to formatTimestampForFirebase(nowMs),
                "selectedParticipants" to normalizedParticipants,
            ),
        )

        endTimeMs
    }

    override suspend fun submitVote(selectedPlayerName: String): Result<Unit> = runCatching {
        val voterName = currentPlayerNameRequired().trim()
        require(voterName.isNotEmpty()) { "Dein Spielername konnte nicht geladen werden." }
        val voterId = voterName

        val pollSnapshot = currentPotdDoc.get()
        require(pollSnapshot.exists) { "Keine aktive Player-of-the-Day-Umfrage vorhanden." }
        val isActive = runCatching { pollSnapshot.get<Boolean>("isActive") }.getOrDefault(false)
        require(isActive) { "Die Umfrage ist bereits beendet." }

        val participants = extractSelectedParticipants(pollSnapshot)
        require(voterName in participants) { "Du bist für diese Umfrage nicht freigeschaltet." }

        val normalizedSelectedPlayer = selectedPlayerName.trim()
        require(normalizedSelectedPlayer.isNotEmpty()) { "Bitte wähle einen Spieler aus." }
        require(normalizedSelectedPlayer in participants) { "Dieser Spieler ist nicht Teil der aktuellen Umfrage." }
        require(normalizedSelectedPlayer != voterName) { "Du kannst dich nicht selbst wählen." }

        val potdId = resolvePotdId(pollSnapshot)
        val voteDoc =
            roundsCollection
                .document(potdId)
                .collection("user_votes")
                .document(voterId)

        require(!voteDoc.get().exists) { "Du hast bereits abgestimmt." }

        voteDoc.set(
            mapOf(
                "selectedPlayer" to normalizedSelectedPlayer,
                "createdAt" to Clock.System.now().toEpochMilliseconds(),
                "createdAtFormatted" to formatTimestampForFirebase(Clock.System.now().toEpochMilliseconds()),
            ),
        )

        autoEndPotdIfEveryoneVoted(
            potdId = potdId,
            selectedParticipants = participants,
        )
    }

    override suspend fun endPotdAsHost(): Result<Unit> = runCatching {
        require(isCurrentUserHostInternal()) { "Nur der Host darf die Umfrage beenden." }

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

    override suspend fun hasUserVoted(): Result<Boolean> = runCatching {
        val voterId = currentVoterId()
        val snapshot = currentPotdDoc.get()
        if (!snapshot.exists) return@runCatching false

        val isActive = runCatching { snapshot.get<Boolean>("isActive") }.getOrDefault(false)
        if (!isActive) return@runCatching false

        val potdId = resolvePotdId(snapshot)
        val voteDoc =
            roundsCollection
                .document(potdId)
                .collection("user_votes")
                .document(voterId)

        voteDoc.get().exists
    }

    override suspend fun isCurrentUserHost(): Result<Boolean> = runCatching {
        isCurrentUserHostInternal()
    }

    override suspend fun loadCurrentWinner(): Result<PotdWinner?> = runCatching {
        val snapshot = stateCollection.document("current_winner").get()
        if (!snapshot.exists) return@runCatching null

        val playerName = runCatching { snapshot.get<String>("playerName") }.getOrDefault("")
        val potdId = runCatching { snapshot.get<String>("potdId") }.getOrDefault("")
        if (playerName.isBlank() || potdId.isBlank()) return@runCatching null

        PotdWinner(
            playerName = playerName,
            potdId = potdId,
            voteCount = runCatching { snapshot.get<Long>("voteCount") }.getOrDefault(0L).toInt(),
            awardedAtMs = runCatching { snapshot.get<Long>("awardedAt") }.getOrDefault(0L),
        )
    }

    override suspend fun loadPlayerPotdTitlesCount(playerName: String): Result<Int> = runCatching {
        val normalizedPlayerName = playerName.trim()
        require(normalizedPlayerName.isNotEmpty()) { "Spielername darf nicht leer sein." }

        winnersCollection.get().documents
            .count { document ->
                runCatching { document.get<String>("playerName") }
                    .getOrDefault("")
                    .equals(normalizedPlayerName, ignoreCase = true)
            }
    }

    override fun observePotdState(): Flow<Result<PotdSession>> = currentPotdDoc.snapshots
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
        .catch { throwable -> emit(Result.failure(throwable)) }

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

        if (votes.isEmpty()) return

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
                ?: return

        val awardedAt = Clock.System.now().toEpochMilliseconds()
        val payload =
            mapOf(
                "playerName" to winnerByVotes.playerName,
                "potdId" to potdId,
                "voteCount" to winnerByVotes.voteCount,
                "awardedAt" to awardedAt,
                "awardedAtFormatted" to formatTimestampForFirebase(awardedAt),
            )

        winnersCollection.document(potdId).set(payload)
        stateCollection.document("current_winner").set(payload)
    }

    private suspend fun autoEndPotdIfEveryoneVoted(
        potdId: String,
        selectedParticipants: List<String>,
    ) {
        val expectedVotes = selectedParticipants.distinct().size
        if (expectedVotes == 0) return

        val voteCount =
            roundsCollection
                .document(potdId)
                .collection("user_votes")
                .get()
                .documents
                .size
        if (voteCount < expectedVotes) return

        val latestPotdSnapshot = currentPotdDoc.get()
        if (!latestPotdSnapshot.exists) return

        val latestPotdId = resolvePotdId(latestPotdSnapshot)
        val isStillActive = runCatching { latestPotdSnapshot.get<Boolean>("isActive") }.getOrDefault(false)
        if (!isStillActive || latestPotdId != potdId) return

        val winnerRef = winnersCollection.document(potdId)
        if (!winnerRef.get().exists) {
            finalizeWinnerForRound(potdId)
        }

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

    private suspend fun isCurrentUserHostInternal(): Boolean {
        val userId = ensureUserId()
        val sessionSnapshot = db.collection("app_sessions").document(userId).get()
        if (!sessionSnapshot.exists) return false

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
                .getOrDefault("")
                .trim()
        if (playerName.isEmpty()) return false

        val resolvedClubKey =
            when {
                sessionClubId.isNotEmpty() && PlayerDirectory.isPlayerKnown(playerName, sessionClubId) -> sessionClubId
                else -> PlayerDirectory.findClubForPlayer(playerName)?.key.orEmpty()
            }
        if (resolvedClubKey.isEmpty() || resolvedClubKey != ActiveClub.current.key) {
            return false
        }

        return PlayerDirectory.isHost(playerName, resolvedClubKey)
    }

    private suspend fun ensureUserId(): String {
        auth.currentUser?.uid?.let { return it }

        auth.signInAnonymously()
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Kein eingeloggter User verfügbar.")
    }

    private suspend fun currentVoterId(): String {
        val voterId = currentPlayerNameRequired().trim()
        require(voterId.isNotEmpty()) { "Dein Spielername konnte nicht geladen werden." }
        return voterId
    }

    private suspend fun currentPlayerNameRequired(): String {
        val userId = ensureUserId()
        val sessionSnapshot = db.collection("app_sessions").document(userId).get()
        val playerName = runCatching { sessionSnapshot.get<String>("playerName") }.getOrNull()?.trim().orEmpty()
        require(playerName.isNotEmpty()) { "Dein Spielername konnte nicht geladen werden." }
        return playerName
    }

    private data class WinnerCandidate(val playerName: String, val voteCount: Int, val earliestVoteAt: Long, val tieBreakId: String)
}
