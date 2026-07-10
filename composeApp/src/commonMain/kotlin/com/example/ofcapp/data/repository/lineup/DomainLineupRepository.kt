package com.example.ofcapp.data.repository.lineup

import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.presentation.lineup.LineupFormation
import com.example.ofcapp.presentation.lineup.LineupPlayer
import com.example.ofcapp.presentation.lineup.LineupPositionId
import com.example.ofcapp.utils.formatTimestampForFirebase
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

data class SavedLineup(val formation: LineupFormation, val assignments: Map<LineupPositionId, LineupPlayer>)

class DomainLineupRepository {
    private val db = Firebase.firestore
    private val lineupDoc
        get() = db
            .collection("clubs")
            .document(ActiveClub.current.firestoreId)
            .collection("lineup")
            .document("current")

    fun observeLineup(): Flow<Result<SavedLineup?>> = lineupDoc.snapshots
        .map { snapshot ->
            runCatching {
                if (!snapshot.exists) {
                    null
                } else {
                    SavedLineup(
                        formation = snapshot.readFormation(),
                        assignments = snapshot.readAssignments(),
                    )
                }
            }
        }
        .catch { emit(Result.failure(it)) }

    suspend fun saveLineup(lineup: SavedLineup): Result<Unit> = runCatching {
        val session = LoginSessionStore.currentSession
        require(session?.isHost == true) { "Nur der Host kann die Taktiktafel bearbeiten." }
        val nowMs = Clock.System.now().toEpochMilliseconds()
        lineupDoc.set(
            mapOf(
                "formation" to lineup.formation.name,
                "assignments" to lineup.assignments.mapKeys { (positionId) -> positionId.name }
                    .mapValues { (_, player) -> player.toStorageValue() },
                "updatedAt" to nowMs,
                "updatedAtFormatted" to formatTimestampForFirebase(nowMs),
                "updatedBy" to session.playerName,
            ),
        )
    }
}

private fun DocumentSnapshot.readFormation(): LineupFormation {
    val formationName = runCatching { get<String>("formation") }.getOrNull().orEmpty()
    return LineupFormation.entries.firstOrNull { it.name == formationName } ?: LineupFormation.F_4_2_3_1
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
