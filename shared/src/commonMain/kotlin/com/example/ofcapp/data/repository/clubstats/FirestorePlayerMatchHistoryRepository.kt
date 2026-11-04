package com.example.ofcapp.data.repository.clubstats

import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.domain.model.clubstats.RecentPlayerMatchStats
import com.example.ofcapp.domain.model.clubstats.RecentPlayerMatchStatsResult
import com.example.ofcapp.domain.repository.PlayerMatchHistoryRepository
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.Direction
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlin.time.Instant

class FirestorePlayerMatchHistoryRepository : PlayerMatchHistoryRepository {
    override suspend fun loadRecentMatches(playerName: String): RecentPlayerMatchStatsResult = runCatching {
        require(playerName.isNotBlank()) { "Spielername darf nicht leer sein." }
        val documents = Firebase.firestore.collection("clubs")
            .document(ActiveClub.current.firestoreId)
            .collection("player_match_stats")
            .where { "playerNameKey" equalTo playerName.trim().lowercase() }
            .orderBy("playedAt", Direction.DESCENDING)
            .limit(10)
            .get()
            .documents
        RecentPlayerMatchStatsResult(
            matches = documents.map { it.data<ArchivedPlayerMatchStats>().toDomain() },
            errors = emptyList(),
        )
    }.fold(
        onSuccess = { it },
        onFailure = { error ->
            if (error is CancellationException) throw error
            RecentPlayerMatchStatsResult(emptyList(), listOf(error.message ?: error.toString()))
        },
    )
}

@Serializable
internal data class ArchivedPlayerMatchStats(
    val playedAt: Long,
    val goals: Int? = null,
    val assists: Int? = null,
    val passSuccessRate: Int? = null,
    val eaRating: Double? = null,
) {
    fun toDomain(): RecentPlayerMatchStats {
        require(playedAt > 0) { "Ungueltiger Spielzeitpunkt im Match-Archiv." }
        require(goals == null || goals >= 0) { "Ungueltige Tore im Match-Archiv." }
        require(assists == null || assists >= 0) { "Ungueltige Assists im Match-Archiv." }
        require(passSuccessRate == null || passSuccessRate in 0..100) { "Ungueltige Passquote im Match-Archiv." }
        require(eaRating == null || eaRating.isFinite() && eaRating in 0.0..10.0) { "Ungueltige EA-Bewertung im Match-Archiv." }
        return RecentPlayerMatchStats(Instant.fromEpochMilliseconds(playedAt), goals, assists, passSuccessRate, eaRating)
    }
}
