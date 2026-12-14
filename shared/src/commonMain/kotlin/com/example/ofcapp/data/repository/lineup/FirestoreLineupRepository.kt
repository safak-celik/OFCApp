package com.example.ofcapp.data.repository.lineup

import androidx.compose.runtime.snapshotFlow
import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.core.auth.guardLegacyFirebaseSnapshots
import com.example.ofcapp.core.auth.withLegacyFirebaseGate
import com.example.ofcapp.demo.DemoTeam
import com.example.ofcapp.demo.requireHost
import com.example.ofcapp.domain.repository.LineupException
import com.example.ofcapp.domain.repository.LineupFailure
import com.example.ofcapp.domain.repository.LineupPreset
import com.example.ofcapp.domain.repository.LineupRepository
import com.example.ofcapp.domain.repository.SavedLineup
import com.example.ofcapp.domain.repository.validate
import com.example.ofcapp.domain.repository.validateLineupName
import com.example.ofcapp.feature.clubstats.domain.repository.ClubPublicLineupRepository
import com.example.ofcapp.presentation.lineup.LineupFormation
import com.example.ofcapp.presentation.lineup.LineupPlayer
import com.example.ofcapp.presentation.lineup.LineupPositionId
import com.example.ofcapp.presentation.lineup.fieldPositions
import com.example.ofcapp.utils.formatTimestampForFirebase
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class FirestoreLineupRepository :
    LineupRepository,
    ClubPublicLineupRepository {
    private val db = Firebase.firestore
    private val demoLineup = MutableStateFlow<SavedLineup?>(
        SavedLineup(
            LineupFormation.F_4_2_3_1_WIDE,
            listOf(
                LineupPositionId.ST,
                LineupPositionId.CM,
                LineupPositionId.LM,
                LineupPositionId.RM,
                LineupPositionId.LCB,
                LineupPositionId.GK,
            ).zip(DemoTeam.players).associate { (position, name) ->
                position to LineupPlayer(name.trim().lowercase(), name, position.label)
            },
        ),
    )
    private val demoVisibility = MutableStateFlow(true)
    private val demoPresets = MutableStateFlow<List<LineupPreset>>(emptyList())
    private val demoOpponentLineups = DemoTeam.opponents.associate { fixture ->
        val formation = LineupFormation.F_4_2_3_1_WIDE
        fixture.club.key to SavedLineup(
            formation = formation,
            assignments = formation.fieldPositions.zip(fixture.players).associate { (position, name) ->
                position.positionId to LineupPlayer(name.trim().lowercase(), name, position.positionId.label)
            },
        )
    }
    private val lineupDoc
        get() = lineupDoc(ActiveClub.current.firestoreId)

    private fun lineupDoc(clubId: String) = db
        .collection("clubs")
        .document(clubId)
        .collection("lineup")
        .document("current")

    private fun visibilityDoc(clubId: String) = db
        .collection("clubs")
        .document(clubId)
        .collection("lineup_visibility")
        .document("current")

    override fun observeVisibility(): Flow<Result<Boolean>> = snapshotFlow { LoginSessionStore.currentSession }.flatMapLatest { session ->
        val club = session?.clubKey
        when {
            club == null -> emptyFlow()
            DemoTeam.isClub(club) -> demoVisibility.map { Result.success(it) }
            else -> visibilityDoc(club).snapshots.guardLegacyFirebaseSnapshots()
                .map { snapshot -> runCatching { snapshot.exists && snapshot.get<Boolean>("isPublic") } }
                .catch { emit(Result.failure(it)) }
        }
    }

    override fun observePublicLineup(club: ClubDefinition): Flow<Result<SavedLineup?>> =
        snapshotFlow { LoginSessionStore.currentSession }.flatMapLatest { session ->
            val sessionClub = session?.clubKey
            when {
                sessionClub == null -> emptyFlow()
                DemoTeam.isClub(sessionClub) && DemoTeam.isClub(club.key) ->
                    combine(demoVisibility, demoLineup) { visible, lineup -> Result.success(if (visible) lineup else null) }
                DemoTeam.isClub(sessionClub) && DemoTeam.isDemoClub(club.key) ->
                    flowOf(Result.success(DemoTeam.findFixture(club.key)?.let { demoOpponentLineups[it.club.key] }))
                DemoTeam.isClub(sessionClub) || DemoTeam.isDemoClub(club.key) ->
                    flowOf(Result.failure(IllegalStateException("Diese Mannschaft ist offline nicht verfügbar.")))
                else -> visibilityDoc(club.firestoreId).snapshots.guardLegacyFirebaseSnapshots().flatMapLatest { visibility ->
                    if (!visibility.exists || !visibility.get<Boolean>("isPublic")) {
                        flowOf(Result.success(null))
                    } else {
                        observeLineup(club.firestoreId)
                    }
                }.catch { emit(Result.failure(it)) }
            }
        }

    override suspend fun setVisibility(isPublic: Boolean): Result<Unit> = lineupResult(protectLegacy = true) {
        if (DemoTeam.isSession) {
            requireHost()
            if (isPublic) require(demoLineup.value != null) { "Speichere zuerst eine Aufstellung." }
            demoVisibility.value = isPublic
            return@lineupResult
        }
        val session = LoginSessionStore.currentSession
        require(session?.isHost == true && session.clubKey == ActiveClub.current.firestoreId) {
            "Nur der Host kann die Aufstellung veröffentlichen."
        }
        if (isPublic) require(lineupDoc.get().exists) { "Speichere zuerst eine Aufstellung." }
        visibilityDoc(ActiveClub.current.firestoreId).set(mapOf("isPublic" to isPublic))
    }

    override fun observeLineup(): Flow<Result<SavedLineup?>> = snapshotFlow { LoginSessionStore.currentSession }.flatMapLatest { session ->
        val club = session?.clubKey
        when {
            club == null -> emptyFlow()
            DemoTeam.isClub(club) -> demoLineup.map { Result.success(it) }
            else -> observeLineup(club)
        }
    }

    private fun observeLineup(clubId: String): Flow<Result<SavedLineup?>> = lineupDoc(clubId).snapshots.guardLegacyFirebaseSnapshots()
        .map { snapshot ->
            runCatching {
                if (!snapshot.exists) {
                    null
                } else {
                    SavedLineup(
                        formation = snapshot.readFormation(),
                        assignments = snapshot.readAssignments(),
                        revision = snapshot.get<Long?>("updatedAt") ?: 0,
                    )
                }
            }
        }
        .catch { emit(Result.failure(it)) }

    override suspend fun saveLineup(
        clubId: String,
        lineup: SavedLineup,
    ): Result<SavedLineup> = lineupResult(protectLegacy = true) {
        val author = requireClubHost(clubId)
        lineup.validate()
        val now = maxOf(Clock.System.now().toEpochMilliseconds(), lineup.revision + 1)
        val saved = lineup.copy(revision = now)
        if (DemoTeam.isClub(clubId)) {
            checkRevision(demoLineup.value?.revision ?: 0, lineup.revision)
            demoLineup.value = saved
        } else {
            db.runTransaction {
                val ref = lineupDoc(clubId)
                val current = get(ref)
                checkRevision(if (current.exists) current.get<Long?>("updatedAt") ?: 0 else 0, lineup.revision)
                requireClubHost(clubId)
                set(
                    ref,
                    lineup.storageValues() + mapOf(
                        "updatedAt" to now,
                        "updatedAtFormatted" to formatTimestampForFirebase(now),
                        "updatedBy" to author,
                    ),
                )
            }
        }
        saved
    }

    override fun observePresets(): Flow<Result<List<LineupPreset>>> = snapshotFlow { LoginSessionStore.currentSession }
        .flatMapLatest { session ->
            val club = session?.clubKey
            when {
                club == null -> flowOf(Result.success(emptyList()))
                DemoTeam.isClub(club) -> demoPresets.map { Result.success(it) }
                else -> presetCollection(club).snapshots.guardLegacyFirebaseSnapshots().map { snapshot ->
                    lineupResult { snapshot.documents.map { it.readPreset() }.sortedBy { it.name.lowercase() } }
                }.catch { emit(Result.failure(it)) }
            }
        }

    override suspend fun savePreset(
        clubId: String,
        name: String,
        lineup: SavedLineup,
        existing: LineupPreset?,
    ): Result<LineupPreset> = lineupResult(protectLegacy = true) {
        val author = requireClubHost(clubId)
        val validName = validateLineupName(name)
        lineup.validate()
        val now = maxOf(Clock.System.now().toEpochMilliseconds(), existing?.updatedAt ?: 0)
        val saved = LineupPreset(
            id = existing?.id ?: Uuid.random().toString(),
            name = validName,
            lineup = lineup.copy(revision = 0),
            revision = (existing?.revision ?: 0) + 1,
            createdAt = existing?.createdAt ?: now,
            createdBy = existing?.createdBy ?: author,
            updatedAt = now,
            updatedBy = author,
        )
        if (DemoTeam.isClub(clubId)) {
            checkRevision(demoPresets.value.find { it.id == saved.id }?.revision ?: 0, existing?.revision ?: 0)
            demoPresets.value = (demoPresets.value.filterNot { it.id == saved.id } + saved).sortedBy { it.name.lowercase() }
        } else {
            db.runTransaction {
                val ref = presetCollection(clubId).document(saved.id)
                val current = get(ref)
                checkRevision(if (current.exists) current.get<Long>("revision") else 0, existing?.revision ?: 0)
                requireClubHost(clubId)
                set(
                    ref,
                    saved.lineup.storageValues(structured = true) + mapOf(
                        "name" to saved.name,
                        "revision" to saved.revision,
                        "createdAt" to saved.createdAt,
                        "createdBy" to saved.createdBy,
                        "updatedAt" to saved.updatedAt,
                        "updatedBy" to saved.updatedBy,
                    ),
                )
            }
        }
        saved
    }

    override suspend fun deletePreset(
        clubId: String,
        preset: LineupPreset,
    ): Result<Unit> = lineupResult(protectLegacy = true) {
        requireClubHost(clubId)
        if (DemoTeam.isClub(clubId)) {
            checkRevision(demoPresets.value.find { it.id == preset.id }?.revision ?: 0, preset.revision)
            demoPresets.value = demoPresets.value.filterNot { it.id == preset.id }
        } else {
            db.runTransaction {
                val ref = presetCollection(clubId).document(preset.id)
                val current = get(ref)
                checkRevision(if (current.exists) current.get<Long>("revision") else 0, preset.revision)
                requireClubHost(clubId)
                delete(ref)
            }
        }
    }

    private fun presetCollection(clubId: String) = db.collection("clubs").document(clubId).collection("lineup_presets")
}

private fun requireClubHost(clubId: String): String {
    val session = LoginSessionStore.currentSession
    if (session?.isHost != true || session.clubKey != clubId) throw LineupException(LineupFailure.FORBIDDEN)
    return session.playerName
}

private fun checkRevision(
    actual: Long,
    expected: Long,
) {
    if (actual != expected) throw LineupException(LineupFailure.CONFLICT)
}

private suspend fun <T> lineupResult(
    protectLegacy: Boolean = false,
    block: suspend () -> T,
): Result<T> = try {
    val value = if (protectLegacy && !DemoTeam.isSession) {
        val originalUser = checkNotNull(Firebase.auth.currentUser) { "Keine angemeldete Firebase-Session." }
        check(originalUser.isAnonymous) { "Ein persönliches Konto kann nicht für alte Aufstellungen verwendet werden." }
        withLegacyFirebaseGate {
            val user = checkNotNull(Firebase.auth.currentUser) { "Keine angemeldete Firebase-Session." }
            check(user.isAnonymous && user.uid == originalUser.uid) { "Die Firebase-Sitzung hat sich geändert." }
            block()
        }
    } else {
        block()
    }
    currentCoroutineContext().ensureActive()
    Result.success(value)
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: Exception) {
    Result.failure(error)
}

private fun SavedLineup.storageValues(structured: Boolean = false): Map<String, Any> = mapOf(
    "formation" to formation.name,
    "assignments" to assignments.mapKeys { it.key.name }.mapValues { (_, player) ->
        if (structured) mapOf("id" to player.id, "name" to player.name, "position" to player.position) else player.toStorageValue()
    },
)

private fun DocumentSnapshot.readPreset(): LineupPreset {
    val formationName = get<String>("formation")
    val formation = LineupFormation.entries.firstOrNull { it.name == formationName }
        ?: throw LineupException(LineupFailure.INVALID_DATA)
    val assignments = get<Map<String, Map<String, String>>>("assignments").map { (key, player) ->
        val position = LineupPositionId.entries.firstOrNull { it.name == key } ?: throw LineupException(LineupFailure.INVALID_DATA)
        position to LineupPlayer(player.getValue("id"), player.getValue("name"), player.getValue("position"))
    }.toMap()
    val lineup = SavedLineup(formation, assignments).also { it.validate() }
    return LineupPreset(
        id = id,
        name = validateLineupName(get("name")),
        lineup = lineup,
        revision = get("revision"),
        createdAt = get("createdAt"),
        createdBy = get("createdBy"),
        updatedAt = get("updatedAt"),
        updatedBy = get("updatedBy"),
    )
}

private fun DocumentSnapshot.readFormation(): LineupFormation {
    val formationName = runCatching { get<String>("formation") }.getOrNull().orEmpty()
    return LineupFormation.entries.firstOrNull { it.name == formationName } ?: LineupFormation.F_4_2_3_1_WIDE
}

private fun DocumentSnapshot.readAssignments(): Map<LineupPositionId, LineupPlayer> {
    val stringAssignments = runCatching { get<Map<String, String>>("assignments") }.getOrNull()
    if (stringAssignments != null) {
        return stringAssignments.mapAssignments { storageValue -> storageValue.toLineupPlayer() }
    }

    val mapAssignments = runCatching { get<Map<String, Map<String, String>>>("assignments") }.getOrNull()
    if (mapAssignments != null) {
        return mapAssignments.mapAssignments { playerMap -> playerMap.toLineupPlayer() }
    }

    return emptyMap()
}

private fun <T> Map<String, T>.mapAssignments(readPlayer: (T) -> LineupPlayer?): Map<LineupPositionId, LineupPlayer> =
    mapNotNull { (positionName, playerValue) ->
        val positionId = LineupPositionId.entries.firstOrNull { it.name == positionName } ?: return@mapNotNull null
        val player = readPlayer(playerValue) ?: return@mapNotNull null
        val playerId = player.id.trim()
        val playerName = player.name.trim()
        if (playerId.isEmpty() || playerName.isEmpty()) {
            return@mapNotNull null
        }
        positionId to player.copy(id = playerId, name = playerName)
    }.toMap()

private fun LineupPlayer.toStorageValue(): String = listOf(id, name, position).joinToString(separator = PLAYER_VALUE_SEPARATOR)

private fun String.toLineupPlayer(): LineupPlayer? {
    val parts = split(PLAYER_VALUE_SEPARATOR).takeIf { it.size >= 2 } ?: split(LEGACY_PLAYER_VALUE_SEPARATOR)
    val id = parts.getOrNull(0).orEmpty()
    val name = parts.getOrNull(1).orEmpty()
    if (id.isBlank() || name.isBlank()) return null
    return LineupPlayer(
        id = id,
        name = name,
        position = parts.getOrNull(2).orEmpty(),
    )
}

private fun Map<*, *>.toLineupPlayer(): LineupPlayer? {
    val id = readString("id")
    val name = readString("name")
    if (id.isBlank() || name.isBlank()) return null
    return LineupPlayer(
        id = id,
        name = name,
        position = readString("position"),
    )
}

private fun Map<*, *>.readString(key: String): String = (this[key] as? String).orEmpty()

private const val PLAYER_VALUE_SEPARATOR = "|||"
private const val LEGACY_PLAYER_VALUE_SEPARATOR = "\u001F"
