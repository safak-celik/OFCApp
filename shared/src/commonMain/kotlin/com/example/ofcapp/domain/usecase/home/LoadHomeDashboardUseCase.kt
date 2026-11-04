package com.example.ofcapp.domain.usecase.home

import com.example.ofcapp.domain.model.home.HomeDashboard
import com.example.ofcapp.domain.model.home.HomeRating
import com.example.ofcapp.domain.model.home.HomeRatingGroup
import com.example.ofcapp.domain.model.poll.PlayerRatingEntry
import com.example.ofcapp.domain.usecase.clubstats.LoadClubPlayerStatsUseCase
import com.example.ofcapp.domain.usecase.clubstats.LoadRecentPlayerMatchStatsUseCase
import com.example.ofcapp.domain.usecase.login.RestoreSessionUseCase
import com.example.ofcapp.domain.usecase.poll.LoadPlayerRatingsUseCase
import com.example.ofcapp.firebase.PlayerRatingEntry as OutlierRatingEntry
import com.example.ofcapp.firebase.RatingOutlierPolicy
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

class LoadHomeDashboardUseCase(
    private val loadPlayerRatingsUseCase: LoadPlayerRatingsUseCase,
    private val loadClubPlayerStatsUseCase: LoadClubPlayerStatsUseCase,
    private val restoreSessionUseCase: RestoreSessionUseCase,
    private val loadRecentPlayerMatchStatsUseCase: LoadRecentPlayerMatchStatsUseCase,
) {
    suspend operator fun invoke(
        playerName: String,
        isRefresh: Boolean = false,
        previous: HomeDashboard? = null,
    ): HomeDashboard = coroutineScope {
        val ratingsDeferred = async { loadPlayerRatingsUseCase(playerName) }
        val statsDeferred = async { loadClubPlayerStatsUseCase(playerName) }
        val sessionDeferred = async { restoreSessionUseCase() }
        val recentMatchesDeferred = async { loadRecentPlayerMatchStatsUseCase(playerName) }

        val ratingsResult = ratingsDeferred.await()
        val statsResult = statsDeferred.await()
        val sessionResult = sessionDeferred.await()
        val recentMatchesResult = recentMatchesDeferred.await()
        val session = sessionResult.getOrNull()
        val recentMatches =
            if (recentMatchesResult.matches.isEmpty() && recentMatchesResult.errors.isNotEmpty()) {
                recentMatchesResult.copy(matches = previous?.recentMatches?.matches.orEmpty())
            } else {
                recentMatchesResult
            }

        HomeDashboard(
            playerName = session?.playerName.orEmpty().ifBlank { playerName },
            isHostUser = if (sessionResult.isSuccess) session?.isHost == true else previous?.isHostUser,
            playerStats = statsResult.getOrNull() ?: previous?.playerStats,
            ratingGroups = ratingsResult.getOrNull()?.toRatingGroups() ?: previous?.ratingGroups,
            recentMatches = recentMatches,
            errorMessage = listOfNotNull(
                ratingsResult.exceptionOrNull()?.message,
                statsResult.exceptionOrNull()?.message,
                sessionResult.exceptionOrNull()?.message,
                recentMatchesResult.errors.firstOrNull().takeIf { isRefresh },
            ).firstOrNull(),
        )
    }
}

private fun List<PlayerRatingEntry>.toRatingGroups(): List<HomeRatingGroup> {
    if (isEmpty()) return emptyList()

    val invalidKeys = RatingOutlierPolicy.detectInvalidEntryKeys(map { it.toOutlierEntry() })
    return groupBy { entry -> entry.pollId.ifBlank { "fallback-${entry.createdAtMs}" } }
        .values
        .sortedByDescending { pollEntries -> pollEntries.maxOfOrNull { it.createdAtMs } ?: Long.MIN_VALUE }
        .take(5)
        .map { pollEntries ->
            val sortedEntries = pollEntries.sortedByDescending { it.rating }
            val ratings = sortedEntries.map { entry ->
                HomeRating(
                    value = entry.rating,
                    isValid = RatingOutlierPolicy.entryKey(entry.toOutlierEntry()) !in invalidKeys,
                )
            }
            val validRatings = ratings.filter { it.isValid }.map { it.value }
            val representativeEntry = pollEntries.maxByOrNull { it.createdAtMs } ?: pollEntries.first()
            HomeRatingGroup(
                pollId = representativeEntry.pollId,
                createdAtMs = representativeEntry.createdAtMs,
                representativeRating = representativeEntry.rating,
                ratings = ratings,
                average = validRatings.average().takeIf { validRatings.isNotEmpty() } ?: 0.0,
                isValid = validRatings.isNotEmpty(),
            )
        }
}

private fun PlayerRatingEntry.toOutlierEntry(): OutlierRatingEntry = OutlierRatingEntry(
    playerName = playerName,
    rating = rating,
    voterId = voterId,
    pollId = pollId,
    createdAtMs = createdAtMs,
)
