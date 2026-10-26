package com.example.ofcapp.presentation.clubstats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.domain.model.clubstats.ClubDivision
import com.example.ofcapp.domain.model.clubstats.ClubStats
import com.example.ofcapp.presentation.clubstats.components.ClubStatsHeader
import com.example.ofcapp.presentation.settings.ProfileThemeColorMode
import com.example.ofcapp.utils.AppTheme
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class ClubStatsHeaderRenderingTest {
    @Test
    fun oneAvailableCrestKeepsTheHeaderCompact() {
        val club = ClubDefinition("external", "900", "common-gen5", "External FC")
        fun headerHeight(
            current: ClubDivision?,
            best: ClubDivision?,
        ): Float {
            var bounds = Rect.Zero
            val scene = ImageComposeScene(width = 360, height = 600, density = Density(1f)) {
                AppTheme(ProfileThemeColorMode.GREEN, false) {
                    ClubStatsHeader(
                        club,
                        ClubStats(
                            clubName = club.displayName,
                            totalMatches = 10,
                            wins = 6,
                            draws = 1,
                            losses = 3,
                            goalsScored = 18,
                            goalsConceded = 9,
                            currentDivision = current,
                            bestDivision = best,
                        ),
                        modifier = Modifier.onGloballyPositioned { bounds = it.boundsInRoot() },
                    )
                }
            }
            return try {
                scene.render().close()
                bounds.height
            } finally {
                scene.close()
            }
        }

        val twoCrests = headerHeight(ClubDivision.DIVISION_3, ClubDivision.ELITE)
        listOf(
            ClubDivision.DIVISION_3 to null,
            null to ClubDivision.ELITE,
            ClubDivision.ELITE to ClubDivision.ELITE,
            null to null,
        ).forEach { (current, best) ->
            assertTrue(headerHeight(current, best) + 10f <= twoCrests, "A single crest should not reserve space for a second")
        }
    }

    @Test
    fun compactHeaderLeavesRoomForResultsWithLongNamesAndLargerTextAcrossAllThemes() {
        val club = ClubDefinition("external", "900", "common-gen5", "External Football Club With A Long Name")
        val combinations = ClubDivision.entries.map { it to ClubDivision.ELITE } +
            listOf(
                ClubDivision.DIVISION_2 to ClubDivision.DIVISION_2,
                ClubDivision.DIVISION_3 to null,
                null to ClubDivision.ELITE,
                null to null,
            )
        combinations.forEach { (division, best) ->
            val stats = ClubStats(
                clubName = club.displayName,
                totalMatches = 10,
                wins = 6,
                draws = 1,
                losses = 3,
                goalsScored = 18,
                goalsConceded = 9,
                currentDivision = division,
                bestDivision = best,
            )
            ProfileThemeColorMode.entries.forEach { mode ->
                listOf(false, true).forEach { dark ->
                    var headerBounds = Rect.Zero
                    var resultsBounds = Rect.Zero
                    val scene = ImageComposeScene(width = 360, height = 800, density = Density(1f, fontScale = 1.3f)) {
                        AppTheme(mode, dark) {
                            Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    ClubStatsHeader(club, stats, modifier = Modifier.onGloballyPositioned { headerBounds = it.boundsInRoot() })
                                    Text("Recent results", modifier = Modifier.onGloballyPositioned { resultsBounds = it.boundsInRoot() })
                                }
                            }
                        }
                    }
                    try {
                        scene.render().close()
                        scene.render(1_000_000_000L).use { image ->
                            System.getenv("UI_SCREENSHOTS_DIR")?.let { directory ->
                                val output = File(directory).apply { mkdirs() }
                                val name =
                                    "club-header-${division?.name ?: "unavailable"}-${best?.name ?: "unavailable"}-" +
                                        "${mode.name}-${if (dark) "dark" else "light"}.png"
                                image.encodeToData(EncodedImageFormat.PNG)?.use { data -> File(output, name).writeBytes(data.bytes) }
                            }
                        }
                        assertTrue(headerBounds.height in 1f..360f, "$mode / dark=$dark: header height ${headerBounds.height}")
                        assertTrue(headerBounds.left >= 16f && headerBounds.right <= 344f, "$mode / dark=$dark: header fits screen width")
                        assertTrue(resultsBounds.bottom <= 430f, "$mode / dark=$dark: results start in upper screen area")
                    } finally {
                        scene.close()
                    }
                }
            }
        }
    }
}
