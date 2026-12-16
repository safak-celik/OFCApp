package com.example.clubsrating.domain.usecase.home

import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.toAppError
import com.example.clubsrating.domain.model.home.HomeDashboard
import com.example.clubsrating.domain.model.home.HomeRating
import com.example.clubsrating.domain.model.home.HomeRatingGroup
import com.example.clubsrating.domain.usecase.login.RestoreSessionUseCase
import com.example.clubsrating.feature.clubstats.domain.usecase.LoadClubPlayerStatsUseCase
import com.example.clubsrating.feature.clubstats.domain.usecase.LoadRecentPlayerMatchStatsUseCase
import com.example.clubsrating.feature.poll.domain.model.PlayerRatingEntry
import com.example.clubsrating.feature.poll.domain.policy.RatingOutlierPolicy
import com.example.clubsrating.feature.poll.domain.usecase.poll.LoadPlayerRatingsUseCase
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
            error = listOfNotNull(
                ratingsResult.exceptionOrNull()?.toAppError(),
                // "No stats for this player name" is an ordinary state, not something to interrupt the user for.
                statsResult.exceptionOrNull()?.toAppError()?.takeIf { it != AppError.UNKNOWN },
                sessionResult.exceptionOrNull()?.toAppError(),
                recentMatchesResult.takeIf { isRefresh && it.errors.isNotEmpty() }?.let { it.failure ?: AppError.UNKNOWN },
            ).firstOrNull(),
        )
    }
}

private fun List<PlayerRatingEntry>.toRatingGroups(): List<HomeRatingGroup> {
    if (isEmpty()) return emptyList()

    val invalidKeys = RatingOutlierPolicy.detectInvalidEntryKeys(this)
    return groupBy { entry -> entry.pollId.ifBlank { "fallback-${entry.createdAtMs}" } }
        .values
        .sortedByDescending { pollEntries -> pollEntries.maxOfOrNull { it.createdAtMs } ?: Long.MIN_VALUE }
        .take(10)
        .map { pollEntries ->
            val sortedEntries = pollEntries.sortedByDescending { it.rating }
            val ratings = sortedEntries.map { entry ->
                HomeRating(
                    value = entry.rating,
                    isValid = RatingOutlierPolicy.entryKey(entry) !in invalidKeys,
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
