package com.example.ofcapp.domain.repository

import com.example.ofcapp.domain.model.clubstats.RecentPlayerMatchStatsResult

fun interface PlayerMatchHistoryRepository {
    suspend fun loadRecentMatches(playerName: String): RecentPlayerMatchStatsResult
}
