package com.example.ofcapp.usecases

import com.example.ofcapp.auth.LoginSession
import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.utils.formatTimestampForFirebase
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

data class AvailabilityVoteEntry(val voterId: String, val playerName: String, val willPlay: Boolean, val createdAtMs: Long)

data class AvailabilitySession(
    val isActive: Boolean,
    val roundId: String,
    val scheduledDateMillis: Long,
    val scheduledHour: Int,
    val scheduledMinute: Int,
    val scheduledTimeLabel: String,
    val selectedParticipants: List<String>,
    val votes: List<AvailabilityVoteEntry>,
)

interface AvailabilityRepository {
    suspend fun startAvailabilityAsHost(
        dateMillis: Long,
        hour: Int,
        minute: Int,
        notificationTitle: String,
        notificationBody: String,
    ): Result<Unit>

    suspend fun submitAvailabilityVote(willPlay: Boolean): Result<Unit>

    suspend fun endAvailabilityAsHost(): Result<Unit>

    suspend fun hasUserVoted(): Result<Boolean>

    suspend fun loadCurrentUserVote(): Result<Boolean?>

    suspend fun isCurrentUserHost(): Result<Boolean>

    fun observeAvailabilityState(): Flow<Result<AvailabilitySession>>
}

class FirestoreAvailabilityRepository : AvailabilityRepository {
    private val db = Firebase.firestore
    private val auth = Firebase.auth
    private val clubDoc get() = db.collection("clubs").document(ActiveClub.current.firestoreId)
    private val currentAvailabilityDoc get() = clubDoc.collection("sessions").document("current_availability")
    private val roundsCollection get() = clubDoc.collection("availability_rounds")
    private val activeClubId: String
        get() = ActiveClub.current.firestoreId

    override suspend fun startAvailabilityAsHost(
        dateMillis: Long,
        hour: Int,
        minute: Int,
        notificationTitle: String,
        notificationBody: String,
    ): Result<Unit> = runCatching {
        require(isCurrentUserHostInternal()) { "Nur der Host darf eine Verfuegbarkeits-Umfrage starten." }

        val normalizedHour = hour.coerceIn(0, 23)
        val normalizedMinute = minute.coerceIn(0, 59)
        val normalizedDateMillis = dateMillis.coerceAtLeast(0L)
        val nowMs = Clock.System.now().toEpochMilliseconds()
        val roundId = nowMs.toString()
        val selectedParticipants = PlayerDirectory.players
        val sanitizedNotificationTitle = notificationTitle.trim().ifBlank { "Zocken?" }.take(120)
        val fallbackBody = "Treffpunkt: ${formatTimeLabel(normalizedDateMillis, normalizedHour, normalizedMinute)}?"
        val sanitizedNotificationBody = notificationBody.trim().ifBlank { fallbackBody }.take(240)

        currentAvailabilityDoc.set(
            mapOf(
                "isActive" to true,
                "roundId" to roundId,
                "scheduledDateMillis" to normalizedDateMillis,
                "scheduledDateFormatted" to formatTimestampForFirebase(normalizedDateMillis),
                "scheduledHour" to normalizedHour,
                "scheduledMinute" to normalizedMinute,
                "scheduledTimeLabel" to formatTimeLabel(normalizedDateMillis, normalizedHour, normalizedMinute),
                "selectedParticipants" to selectedParticipants,
                "notificationTitle" to sanitizedNotificationTitle,
                "notificationBody" to sanitizedNotificationBody,
                "createdAt" to nowMs,
                "createdAtFormatted" to formatTimestampForFirebase(nowMs),
            ),
        )

        roundsCollection.document(roundId).set(
            mapOf(
                "createdAt" to nowMs,
                "createdAtFormatted" to formatTimestampForFirebase(nowMs),
                "scheduledDateMillis" to normalizedDateMillis,
                "scheduledDateFormatted" to formatTimestampForFirebase(normalizedDateMillis),
                "scheduledHour" to normalizedHour,
                "scheduledMinute" to normalizedMinute,
                "scheduledTimeLabel" to formatTimeLabel(normalizedDateMillis, normalizedHour, normalizedMinute),
                "selectedParticipants" to selectedParticipants,
            ),
        )
    }

    override suspend fun submitAvailabilityVote(willPlay: Boolean): Result<Unit> = runCatching {
        ensureUserId()
        val playerName = LoginSessionStore.currentSession?.playerName?.trim().orEmpty()
        require(playerName.isNotEmpty()) { "Dein Spielername konnte nicht geladen werden." }
        val voterId = playerName

        val snapshot = currentAvailabilityDoc.get()
        require(snapshot.exists) { "Keine aktive Verfuegbarkeits-Umfrage vorhanden." }

        val isActive = runCatching { snapshot.get<Boolean>("isActive") }.getOrDefault(false)
        require(isActive) { "Die Umfrage ist bereits beendet." }

        val roundId = resolveRoundId(snapshot)
        val selectedParticipants = extractSelectedParticipants(snapshot)
        require(playerName in selectedParticipants) { "Du bist fuer diese Umfrage nicht freigeschaltet." }

        val voteDoc =
            roundsCollection
                .document(roundId)
                .collection("user_votes")
                .document(voterId)

        voteDoc.set(
            mapOf(
                "playerName" to playerName,
                "willPlay" to willPlay,
                "createdAt" to Clock.System.now().toEpochMilliseconds(),
                "createdAtFormatted" to formatTimestampForFirebase(Clock.System.now().toEpochMilliseconds()),
            ),
        )

        autoEndAvailabilityIfEveryoneVoted(
            roundId = roundId,
            selectedParticipants = selectedParticipants,
        )
    }

    override suspend fun endAvailabilityAsHost(): Result<Unit> = runCatching {
        require(isCurrentUserHostInternal()) { "Nur der Host darf die Verfuegbarkeits-Umfrage beenden." }
        val snapshot = currentAvailabilityDoc.get()
        if (!snapshot.exists) return@runCatching

        currentAvailabilityDoc.updateFields {
            "isActive" to false
        }
    }

    override suspend fun hasUserVoted(): Result<Boolean> = runCatching {
        val voterId = currentVoterId()
        val snapshot = currentAvailabilityDoc.get()
        if (!snapshot.exists) return@runCatching false

        val isActive = runCatching { snapshot.get<Boolean>("isActive") }.getOrDefault(false)
        if (!isActive) return@runCatching false

        val roundId = resolveRoundId(snapshot)
        roundsCollection
            .document(roundId)
            .collection("user_votes")
            .document(voterId)
            .get()
            .exists
    }

    override suspend fun loadCurrentUserVote(): Result<Boolean?> = runCatching {
        val voterId = currentVoterId()
        val snapshot = currentAvailabilityDoc.get()
        if (!snapshot.exists) return@runCatching null

        val isActive = runCatching { snapshot.get<Boolean>("isActive") }.getOrDefault(false)
        if (!isActive) return@runCatching null

        val roundId = resolveRoundId(snapshot)
        val voteDoc =
            roundsCollection
                .document(roundId)
                .collection("user_votes")
                .document(voterId)
                .get()

        if (!voteDoc.exists) {
            null
        } else {
            runCatching { voteDoc.get<Boolean>("willPlay") }.getOrNull()
        }
    }

    override suspend fun isCurrentUserHost(): Result<Boolean> = runCatching {
        isCurrentUserHostInternal()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeAvailabilityState(): Flow<Result<AvailabilitySession>> {
        return currentAvailabilityDoc.snapshots
            .flatMapLatest { snapshot ->
                if (!snapshot.exists) {
                    flowOf(Result.success(emptySession()))
                } else {
                    val sessionBase =
                        AvailabilitySession(
                            isActive = runCatching { snapshot.get<Boolean>("isActive") }.getOrDefault(false),
                            roundId = resolveRoundId(snapshot),
                            scheduledDateMillis = runCatching {
                                snapshot.get<Long>(
                                    "scheduledDateMillis",
                                )
                            }.getOrElse { Clock.System.now().toEpochMilliseconds() },
                            scheduledHour = runCatching { snapshot.get<Long>("scheduledHour") }.getOrDefault(20L).toInt(),
                            scheduledMinute = runCatching { snapshot.get<Long>("scheduledMinute") }.getOrDefault(0L).toInt(),
                            scheduledTimeLabel = runCatching { snapshot.get<String>("scheduledTimeLabel") }.getOrDefault(""),
                            selectedParticipants = extractSelectedParticipants(snapshot),
                            votes = emptyList(),
                        )

                    roundsCollection
                        .document(sessionBase.roundId)
                        .collection("user_votes")
                        .snapshots
                        .map { voteSnapshot ->
                            val votes =
                                voteSnapshot.documents.mapNotNull { voteDoc ->
                                    val playerName =
                                        runCatching { voteDoc.get<String>("playerName") }
                                            .getOrDefault("")
                                            .trim()
                                    if (playerName.isEmpty()) return@mapNotNull null

                                    AvailabilityVoteEntry(
                                        voterId = voteDoc.id,
                                        playerName = playerName,
                                        willPlay = runCatching { voteDoc.get<Boolean>("willPlay") }.getOrDefault(false),
                                        createdAtMs = runCatching { voteDoc.get<Long>("createdAt") }.getOrDefault(0L),
                                    )
                                }
                            Result.success(sessionBase.copy(votes = votes))
                        }
                }
            }
            .catch { throwable ->
                emit(Result.failure(throwable))
            }
    }

    private fun resolveRoundId(snapshot: DocumentSnapshot): String = runCatching { snapshot.get<String>("roundId") }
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

    private fun emptySession(): AvailabilitySession = AvailabilitySession(
        isActive = false,
        roundId = "",
        scheduledDateMillis = Clock.System.now().toEpochMilliseconds(),
        scheduledHour = 20,
        scheduledMinute = 0,
        scheduledTimeLabel = "",
        selectedParticipants = emptyList(),
        votes = emptyList(),
    )

    private suspend fun autoEndAvailabilityIfEveryoneVoted(
        roundId: String,
        selectedParticipants: List<String>,
    ) {
        val expectedVotes = selectedParticipants.distinct().size
        if (expectedVotes == 0) return

        val voteCount =
            roundsCollection
                .document(roundId)
                .collection("user_votes")
                .get()
                .documents
                .size
        if (voteCount < expectedVotes) return

        val latestAvailabilitySnapshot = currentAvailabilityDoc.get()
        if (!latestAvailabilitySnapshot.exists) return

        val latestRoundId = resolveRoundId(latestAvailabilitySnapshot)
        val isStillActive = runCatching { latestAvailabilitySnapshot.get<Boolean>("isActive") }.getOrDefault(false)
        if (!isStillActive || latestRoundId != roundId) return

        currentAvailabilityDoc.updateFields {
            "isActive" to false
        }
    }

    private suspend fun isCurrentUserHostInternal(): Boolean {
        LoginSessionStore.currentSession?.let { session ->
            if (session.clubKey == ActiveClub.current.key) {
                return session.isHost
            }
        }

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
            ?: throw IllegalStateException("Kein eingeloggter User verfuegbar.")
    }

    private fun currentVoterId(): String {
        val voterId = LoginSessionStore.currentSession?.playerName.orEmpty().trim()
        require(voterId.isNotEmpty()) { "Dein Spielername konnte nicht geladen werden." }
        return voterId
    }

    private fun formatTimeLabel(
        dateMillis: Long,
        hour: Int,
        minute: Int,
    ): String {
        val localDate = Instant.fromEpochMilliseconds(dateMillis).toLocalDateTime(TimeZone.currentSystemDefault()).date
        val day = localDate.day.toString().padStart(2, '0')
        val month = localDate.month.number.toString().padStart(2, '0')
        val year = localDate.year
        return "$day.$month.$year ${hour.to2Digits()}:${minute.to2Digits()} Uhr"
    }
}

class StartAvailabilityAsHostUseCase(private val repository: AvailabilityRepository) {
    suspend operator fun invoke(
        dateMillis: Long,
        hour: Int,
        minute: Int,
        notificationTitle: String,
        notificationBody: String,
    ): Result<Unit> = repository.startAvailabilityAsHost(dateMillis, hour, minute, notificationTitle, notificationBody)
}

class SubmitAvailabilityVoteUseCase(private val repository: AvailabilityRepository) {
    suspend operator fun invoke(willPlay: Boolean): Result<Unit> = repository.submitAvailabilityVote(willPlay)
}

class EndAvailabilityAsHostUseCase(private val repository: AvailabilityRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.endAvailabilityAsHost()
}

class HasUserVotedAvailabilityUseCase(private val repository: AvailabilityRepository) {
    suspend operator fun invoke(): Result<Boolean> = repository.hasUserVoted()
}

class LoadCurrentUserAvailabilityVoteUseCase(private val repository: AvailabilityRepository) {
    suspend operator fun invoke(): Result<Boolean?> = repository.loadCurrentUserVote()
}

class IsCurrentUserHostAvailabilityUseCase(private val repository: AvailabilityRepository) {
    suspend operator fun invoke(): Result<Boolean> = repository.isCurrentUserHost()
}

class ObserveAvailabilityStateUseCase(private val repository: AvailabilityRepository) {
    operator fun invoke(): Flow<Result<AvailabilitySession>> = repository.observeAvailabilityState()
}

private fun Int.to2Digits(): String = toString().padStart(2, '0')
