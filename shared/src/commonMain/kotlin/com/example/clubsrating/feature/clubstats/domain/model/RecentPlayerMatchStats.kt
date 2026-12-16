package com.example.clubsrating.feature.clubstats.domain.model

import com.example.clubsrating.core.error.AppError
import kotlin.time.Instant

data class RecentPlayerMatchStats(
    val playedAt: Instant?,
    val goals: Int?,
    val assists: Int?,
    val passSuccessRate: Int?,
    val eaRating: Double? = null,
    val tackleSuccessRate: Int? = null,
    val interceptions: Int? = null,
)

data class RecentPlayerMatchStatsResult(
    val matches: List<RecentPlayerMatchStats>,
    val errors: List<String>,
    val staleSince: Instant? = null,
    val failure: AppError? = null,
)

internal fun mergeRecentPlayerMatchStats(
    playerName: String,
    matches: List<ClubMatchResult>,
): List<RecentPlayerMatchStats> = matches
    .distinctBy { match ->
        match.matchId?.takeIf { it.isNotBlank() }
            ?: "${match.playedAt}-${match.opponentClubId}-${match.score}"
    }
    .sortedByDescending { it.playedAt }
    .mapNotNull { match ->
        val player = match.details?.ourPlayers?.firstOrNull { it.name.trim().equals(playerName.trim(), ignoreCase = true) }
            ?: return@mapNotNull null
        RecentPlayerMatchStats(
            playedAt = match.playedAt,
            goals = player.goals,
            assists = player.assists,
            passSuccessRate = player.passSuccessRate,
            eaRating = player.rating,
            tackleSuccessRate = player.tackleSuccessRate,
            interceptions = player.interceptions,
        )
    }
    .take(10)
