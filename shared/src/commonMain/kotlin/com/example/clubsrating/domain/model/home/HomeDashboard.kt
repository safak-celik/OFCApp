package com.example.clubsrating.domain.model.home

import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.feature.clubstats.domain.model.ClubPlayerStats
import com.example.clubsrating.feature.clubstats.domain.model.RecentPlayerMatchStatsResult

data class HomeDashboard(
    val playerName: String,
    val isHostUser: Boolean?,
    val playerStats: ClubPlayerStats?,
    val ratingGroups: List<HomeRatingGroup>?,
    val recentMatches: RecentPlayerMatchStatsResult,
    val error: AppError?,
)

data class HomeRatingGroup(
    val pollId: String,
    val createdAtMs: Long,
    val representativeRating: Int,
    val ratings: List<HomeRating>,
    val average: Double,
    val isValid: Boolean,
)

data class HomeRating(val value: Int, val isValid: Boolean)
