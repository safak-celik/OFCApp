package com.example.ofcapp.presentation.clubstats.details

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.data.repository.lineup.SavedLineup
import com.example.ofcapp.domain.model.clubstats.ClubStats
import com.example.ofcapp.presentation.lineup.LineupFormation
import com.example.ofcapp.presentation.settings.ProfileThemeColorMode
import com.example.ofcapp.utils.AppTheme
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse

class ClubDetailsRenderingTest {
    private val club = ClubDefinition("external", "900", "common-gen5", "External FC")
    private val publicLineup = SavedLineup(LineupFormation.F_4_2_3_1_WIDE, emptyMap())

    @Test
    fun publicLineupAndLineupErrorStayHiddenUntilClubStatsAreAvailable() {
        listOf(
            ClubDetailsViewState(isLoading = true),
            ClubDetailsViewState(error = IllegalStateException("EA HTTP 403")),
        ).forEach { state ->
            assertContentEquals(
                render(state),
                render(state.copy(publicLineup = publicLineup, lineupError = "Aufstellung konnte nicht geladen werden.")),
            )
        }
    }

    @Test
    fun detailsStayHiddenUntilTheFirstLineupResponseArrives() {
        val stats = ClubStats(club.displayName, 10, 6, 1, 3)
        val loading = ClubDetailsViewState(isLoading = true)
        val waitingForLineup = ClubDetailsViewState(stats = stats, isLoadingLineup = true, publicLineup = publicLineup)

        assertContentEquals(render(loading), render(waitingForLineup))
        assertFalse(render(loading).contentEquals(render(waitingForLineup.copy(isLoadingLineup = false))))
    }

    @Test
    fun failedClubStatsShowTheRetryStateEvenIfLineupIsStillLoading() {
        val failed = ClubDetailsViewState(error = IllegalStateException("EA HTTP 403"))

        assertContentEquals(render(failed), render(failed.copy(isLoadingLineup = true, publicLineup = publicLineup)))
        assertFalse(render(ClubDetailsViewState(isLoading = true)).contentEquals(render(failed)))
    }

    private fun render(state: ClubDetailsViewState): ByteArray {
        val scene = ImageComposeScene(width = 360, height = 1300) {
            AppTheme(ProfileThemeColorMode.GREEN, false) {
                Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                    ClubDetailsScreenContent(club, state, onEvent = {}, onOpponentSelected = {})
                }
            }
        }
        return try {
            scene.render(1_000_000_000L).use { image ->
                checkNotNull(image.encodeToData()).use { data -> data.bytes }
            }
        } finally {
            scene.close()
        }
    }
}
