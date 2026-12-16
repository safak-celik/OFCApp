package com.example.clubsrating.feature.clubstats.domain.repository

import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.feature.clubstats.domain.model.RecentPlayerMatchStatsResult

fun interface PlayerMatchHistoryRepository {
    suspend fun loadRecentMatches(playerName: String): RecentPlayerMatchStatsResult

    suspend fun loadRecentMatches(
        club: ClubDefinition,
        playerName: String,
    ): RecentPlayerMatchStatsResult = loadRecentMatches(playerName)
}
