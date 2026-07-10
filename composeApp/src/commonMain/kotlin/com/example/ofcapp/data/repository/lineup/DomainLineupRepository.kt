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
                    .mapValues { (_, player) ->
                        mapOf(
                            "id" to player.id,
                            "name" to player.name,
                            "position" to player.position,
                        )
                    },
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
    val assignmentMap = runCatching { get<Map<String, Map<String, String>>>("assignments") }.getOrNull()
        ?: return emptyMap()

    return assignmentMap.mapNotNull { (positionName, playerMap) ->
        val positionId = LineupPositionId.entries.firstOrNull { it.name == positionName } ?: return@mapNotNull null
        val playerId = playerMap["id"].orEmpty().trim()
        val playerName = playerMap["name"].orEmpty().trim()
        if (playerId.isEmpty() || playerName.isEmpty()) {
            return@mapNotNull null
        }
        positionId to LineupPlayer(
            id = playerId,
            name = playerName,
            position = playerMap["position"].orEmpty(),
        )
    }.toMap()
}
