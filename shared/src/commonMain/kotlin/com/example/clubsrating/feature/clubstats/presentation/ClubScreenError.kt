package com.example.clubsrating.feature.clubstats.presentation

import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.feature.clubstats.domain.model.ClubStats

/** The one failure worth telling the user about on a club screen: a failed load first, then missing and old data. */
internal fun clubScreenError(
    loadError: AppError?,
    stats: ClubStats?,
): ScreenError? {
    val staleSince = listOfNotNull(stats?.staleStatsSince, stats?.staleResultsSince).minOrNull()
    if (loadError != null) return ScreenError(loadError, hasData = stats != null, staleSince = staleSince)
    if (stats == null) return null
    stats.recentResultsFailure?.let { return ScreenError(it, hasData = true) }
    stats.staleError?.let { return ScreenError(it, hasData = true, staleSince = staleSince) }
    return null
}
