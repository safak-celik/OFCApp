package com.example.clubsrating.domain.repository

import com.example.clubsrating.presentation.lineup.LineupFormation
import com.example.clubsrating.presentation.lineup.LineupPlayer
import com.example.clubsrating.presentation.lineup.LineupPositionId
import com.example.clubsrating.presentation.lineup.fieldPositions
import kotlinx.coroutines.flow.Flow

data class SavedLineup(val formation: LineupFormation, val assignments: Map<LineupPositionId, LineupPlayer>, val revision: Long = 0)

data class LineupPreset(
    val id: String,
    val name: String,
    val lineup: SavedLineup,
    val revision: Long,
    val createdAt: Long,
    val createdBy: String,
    val updatedAt: Long,
    val updatedBy: String,
)

enum class LineupFailure {
    CONFLICT,
    INVALID_NAME,
    INVALID_DATA,
    FORBIDDEN,
    UNAVAILABLE,
}

class LineupException(val failure: LineupFailure) : IllegalStateException(failure.name)

fun validateLineupName(name: String): String = name.trim().also {
    if (it.isEmpty() || it.length > 60) throw LineupException(LineupFailure.INVALID_NAME)
}

fun SavedLineup.validate() {
    val positions = formation.fieldPositions.map { it.positionId }.toSet()
    if (assignments.keys.any { it !in positions } ||
        assignments.values.any { it.id.isBlank() || it.id.length > 120 || it.name.isBlank() || it.name.length > 120 || it.position.length > 32 } ||
        assignments.values.distinctBy { it.id }.size != assignments.size
    ) {
        throw LineupException(LineupFailure.INVALID_DATA)
    }
}

interface LineupRepository {
    fun observeLineup(): Flow<Result<SavedLineup?>>
    fun observeVisibility(): Flow<Result<Boolean>>
    fun observePresets(): Flow<Result<List<LineupPreset>>>
    suspend fun setVisibility(isPublic: Boolean): Result<Unit>
    suspend fun saveLineup(
        clubId: String,
        lineup: SavedLineup,
    ): Result<SavedLineup>
    suspend fun savePreset(
        clubId: String,
        name: String,
        lineup: SavedLineup,
        existing: LineupPreset? = null,
    ): Result<LineupPreset>
    suspend fun deletePreset(
        clubId: String,
        preset: LineupPreset,
    ): Result<Unit>
}
