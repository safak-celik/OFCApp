package com.example.ofcapp.domain.repository

import com.example.ofcapp.domain.model.clubstats.ClubPlayerStats
import com.example.ofcapp.domain.model.clubstats.ClubStats
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType

interface ClubStatsRepository {
    suspend fun loadStats(): Result<ClubStats>

    suspend fun loadRecentResults(matchType: ProClubMatchType = ProClubMatchType.LEAGUE): Result<List<String>>

    suspend fun loadPlayerNames(): Result<List<String>>

    suspend fun loadPlayerStats(playerName: String): Result<ClubPlayerStats>
}
