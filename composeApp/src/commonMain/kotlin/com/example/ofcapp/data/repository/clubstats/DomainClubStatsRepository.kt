package com.example.ofcapp.data.repository.clubstats

import com.example.ofcapp.domain.model.clubstats.ClubPlayerCategory
import com.example.ofcapp.domain.model.clubstats.ClubPlayerStats
import com.example.ofcapp.domain.model.clubstats.ClubStats
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType
import com.example.ofcapp.domain.repository.ClubStatsRepository
import com.example.ofcapp.data.repository.clubstats.ClubStatsRepository as LegacyClubStatsRepository
import com.example.ofcapp.screens.clubstats.ClubPlayerCategory as LegacyClubPlayerCategory
import com.example.ofcapp.screens.clubstats.ClubPlayerStats as LegacyClubPlayerStats
import com.example.ofcapp.screens.clubstats.ClubStats as LegacyClubStats
import com.example.ofcapp.screens.clubstats.ProClubMatchType as LegacyProClubMatchType

class DomainClubStatsRepository(
    private val legacyRepository: LegacyClubStatsRepository,
) : ClubStatsRepository {
    override suspend fun loadStats(): Result<ClubStats> = legacyRepository.loadStats().map { it.toDomain() }

    override suspend fun loadRecentResults(matchType: ProClubMatchType): Result<List<String>> =
        legacyRepository.loadRecentResults(matchType.toLegacy())

    override suspend fun loadPlayerNames(): Result<List<String>> = legacyRepository.loadPlayerNames()

    override suspend fun loadPlayerStats(playerName: String): Result<ClubPlayerStats> =
        legacyRepository.loadPlayerStats(playerName).map { it.toDomain() }
}

private fun LegacyClubStats.toDomain(): ClubStats = ClubStats(
    clubName = clubName,
    totalMatches = totalMatches,
    wins = wins,
    draws = draws,
    losses = losses,
    players = players,
    playerStats = playerStats.map { it.toDomain() },
    playersByCategory = playersByCategory.mapKeys { (category, _) -> category.toDomain() },
    recentResults = recentResults,
)

private fun LegacyClubPlayerStats.toDomain(): ClubPlayerStats = ClubPlayerStats(
    playerName = playerName,
    matches = matches,
    goals = goals,
    assists = assists,
)

private fun LegacyClubPlayerCategory.toDomain(): ClubPlayerCategory = when (this) {
    LegacyClubPlayerCategory.GOALKEEPER -> ClubPlayerCategory.GOALKEEPER
    LegacyClubPlayerCategory.DEFENDER -> ClubPlayerCategory.DEFENDER
    LegacyClubPlayerCategory.MIDFIELDER -> ClubPlayerCategory.MIDFIELDER
    LegacyClubPlayerCategory.STRIKER -> ClubPlayerCategory.STRIKER
    LegacyClubPlayerCategory.UNKNOWN -> ClubPlayerCategory.UNKNOWN
}

private fun ProClubMatchType.toLegacy(): LegacyProClubMatchType = when (this) {
    ProClubMatchType.LEAGUE -> LegacyProClubMatchType.LEAGUE
    ProClubMatchType.PLAYOFFS -> LegacyProClubMatchType.PLAYOFFS
    ProClubMatchType.FRIENDLIES -> LegacyProClubMatchType.FRIENDLIES
}
