package com.example.ofcapp.presentation.clubstats.search

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.data.repository.clubstats.ClubSearchSummary
import com.example.ofcapp.data.repository.clubstats.ClubStatsRepository
import com.example.ofcapp.domain.model.clubstats.ClubDivision
import com.example.ofcapp.domain.model.clubstats.ClubMatchResult
import com.example.ofcapp.domain.model.clubstats.ClubPlayerStats
import com.example.ofcapp.domain.model.clubstats.ClubStats
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType
import com.example.ofcapp.presentation.clubstats.details.ClubDetailsEvent
import com.example.ofcapp.presentation.clubstats.details.ClubDetailsScreen
import com.example.ofcapp.presentation.clubstats.details.ClubDetailsViewModel
import com.example.ofcapp.presentation.settings.ProfileThemeColorMode
import com.example.ofcapp.utils.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Instant

@OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class)
class ClubBrowsingRenderingTest {
    @Test
    fun searchAndReadOnlyDetailsRenderAcrossAllThemesOnCompactScreens() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val club = ClubDefinition("external", "900", "common-gen4", "External Football Club With A Long Name")
        val stats = ClubStats(
            clubName = club.displayName,
            totalMatches = 10,
            wins = 6,
            draws = 1,
            losses = 3,
            currentDivision = ClubDivision.DIVISION_1,
            bestDivision = ClubDivision.ELITE,
            playerStats = listOf(ClubPlayerStats("Scorer", 10, 12, 4, 86)),
            recentResults = listOf(ClubMatchResult("match", "100", "Opponent FC", 3, 1, Instant.parse("2026-10-23T19:15:00Z"))),
        )
        val repository = object : ClubStatsRepository {
            override suspend fun searchClubs(query: String) = Result.success(listOf(club))
            override suspend fun loadClubSummary(club: ClubDefinition) =
                Result.success(ClubSearchSummary(stats.currentDivision, stats.bestDivision, 60))
            override suspend fun loadStats(
                club: ClubDefinition,
                matchType: ProClubMatchType,
            ) = Result.success(stats)
            override suspend fun loadRecentResults(
                club: ClubDefinition,
                matchType: ProClubMatchType,
                maxResults: Int,
            ) = Result.success(stats.recentResults)
            override suspend fun loadPlayerNames(): Result<List<String>> = error("Not used while browsing")
            override suspend fun loadPlayerNames(club: ClubDefinition): Result<List<String>> = error("Not used while browsing")
            override suspend fun loadPlayerStats(playerName: String): Result<ClubPlayerStats> = error("Not used while browsing")
        }
        val searchViewModel = ClubSearchViewModel(repository)
        val detailsViewModel = ClubDetailsViewModel(club, repository)
        try {
            searchViewModel.onEvent(ClubSearchEvent.UpdateQuery("External"))
            advanceUntilIdle()
            assertEquals(listOf(club), searchViewModel.state.clubs)
            assertNotNull(detailsViewModel.state.stats)
            detailsViewModel.onEvent(ClubDetailsEvent.ChangeMatchType(ProClubMatchType.FRIENDLIES))
            advanceUntilIdle()
            ProfileThemeColorMode.entries.forEach { mode ->
                listOf(false, true).forEach { dark ->
                    listOf("search", "summary", "only-current", "only-best", "favorites", "details").forEach { screen ->
                        val scene = ImageComposeScene(width = 360, height = 800, density = Density(1f, fontScale = 1.3f)) {
                            AppTheme(mode, dark) {
                                CompositionLocalProvider(LocalFloatingBottomBarInset provides 124.dp) {
                                    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                                        Surface(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                                            when (screen) {
                                                "search" -> ClubSearchScreen(searchViewModel, onClubSelected = {})
                                                "summary", "only-current", "only-best" -> ClubSearchScreenContent(
                                                    state = searchViewModel.state.copy(
                                                        summaries = mapOf(
                                                            (club.platform.lowercase() to club.eaClubId) to
                                                                Result.success(
                                                                    ClubSearchSummaryUi(
                                                                        currentDivision =
                                                                        stats.currentDivision.takeIf { screen != "only-best" },
                                                                        bestDivision = stats.bestDivision.takeIf { screen != "only-current" },
                                                                        winRatePercent = 60,
                                                                        lastActivity = ClubLastActivity.Hours(2),
                                                                    ),
                                                                ),
                                                        ),
                                                    ),
                                                    onEvent = {},
                                                    onClubSelected = {},
                                                )
                                                "favorites" -> ClubSearchScreenContent(
                                                    state = ClubSearchViewState(
                                                        favoriteClubs = List(10) { index ->
                                                            club.copy(eaClubId = "$index", displayName = "Favorite Team $index")
                                                        },
                                                        recentClubs = listOf(club),
                                                    ),
                                                    onEvent = {},
                                                    onClubSelected = {},
                                                )
                                                else -> ClubDetailsScreen(detailsViewModel, onOpponentSelected = {})
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        try {
                            scene.render()
                            val image = scene.render(1_000_000_000L)
                            System.getenv("UI_SCREENSHOTS_DIR")?.let { directory ->
                                val output = java.io.File(directory).apply { mkdirs() }
                                val data = checkNotNull(image.encodeToData())
                                java.io.File(output, "$screen-${mode.name.lowercase()}-${if (dark) "dark" else "light"}.png").writeBytes(data.bytes)
                                data.close()
                            }
                        } finally {
                            scene.close()
                        }
                    }
                }
            }
        } finally {
            searchViewModel.cancelRequests()
            detailsViewModel.cancelRequests()
            Dispatchers.resetMain()
        }
    }
}
