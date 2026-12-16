package com.example.clubsrating.feature.clubstats.presentation

import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.feature.clubstats.domain.model.ClubStats
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class ClubScreenErrorTest {
    private val stats = ClubStats(clubName = "Example United", totalMatches = 10, wins = 6, draws = 2, losses = 2)
    private val earlier = Instant.parse("2026-12-16T12:00:00Z")
    private val later = Instant.parse("2026-12-16T13:00:00Z")

    @Test
    fun nothingToReportWhenEverythingLoaded() {
        assertNull(clubScreenError(null, stats))
    }

    @Test
    fun nothingToReportBeforeAnythingWasLoaded() {
        assertNull(clubScreenError(null, null))
    }

    @Test
    fun aFailedFirstLoadHasNoDataToShow() {
        assertEquals(ScreenError(AppError.NO_INTERNET), clubScreenError(AppError.NO_INTERNET, null))
    }

    @Test
    fun aFailedRefreshKeepsTheDataThatIsThere() {
        assertEquals(ScreenError(AppError.TIMEOUT, hasData = true), clubScreenError(AppError.TIMEOUT, stats))
    }

    @Test
    fun missingMatchHistoryIsReportedNextToLoadedStats() {
        assertEquals(
            ScreenError(AppError.EA_UNAVAILABLE, hasData = true),
            clubScreenError(null, stats.copy(recentResultsFailure = AppError.EA_UNAVAILABLE)),
        )
    }

    @Test
    fun cachedDataIsReportedWithTheAgeOfItsOldestPart() {
        val cached = stats.copy(staleError = AppError.EA_UNAVAILABLE, staleStatsSince = later, staleResultsSince = earlier)

        assertEquals(ScreenError(AppError.EA_UNAVAILABLE, hasData = true, staleSince = earlier), clubScreenError(null, cached))
    }

    @Test
    fun aFailedLoadComesBeforeAnOlderProblem() {
        val cached = stats.copy(staleError = AppError.EA_UNAVAILABLE, staleStatsSince = earlier)

        assertEquals(ScreenError(AppError.NO_INTERNET, hasData = true, staleSince = earlier), clubScreenError(AppError.NO_INTERNET, cached))
    }
}
