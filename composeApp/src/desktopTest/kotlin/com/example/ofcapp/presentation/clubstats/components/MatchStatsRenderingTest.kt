package com.example.ofcapp.presentation.clubstats.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.domain.model.clubstats.ClubMatchDetails
import com.example.ofcapp.domain.model.clubstats.ClubMatchPlayerStats
import com.example.ofcapp.domain.model.clubstats.ClubMatchResult
import com.example.ofcapp.domain.model.clubstats.ClubMatchTeamStats
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType
import com.example.ofcapp.presentation.settings.ProfileThemeColorMode
import com.example.ofcapp.utils.AppTheme
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalComposeUiApi::class)
class MatchStatsRenderingTest {
    @Test
    fun compactMatchStatsFitTheScreenInBothThemes() {
        val club = ClubDefinition("preview", "100", "common-gen5", "A Very Long Club Name")
        val details = ClubMatchDetails(
            ClubMatchTeamStats(9, 105),
            ClubMatchTeamStats(4, 80),
            List(8) { index ->
                ClubMatchPlayerStats("Player $index", "midfielder", 3771, 8.4, 2, 1, 4, 23, 26, null, 0, index == 0)
            },
            emptyList(),
        )
        val match = ClubMatchResult(
            "match-1",
            "200",
            "Another Very Long Club Name",
            3,
            1,
            Instant.parse("2026-10-23T18:30:00Z"),
            details,
        )
        listOf(false, true).forEach { dark ->
            listOf(1, 8).forEach { playerCount ->
                var bounds = Rect.Zero
                val scene = ImageComposeScene(width = 360, height = 700, density = Density(1f, fontScale = 1.3f)) {
                    AppTheme(ProfileThemeColorMode.GREEN, dark) {
                        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                            MatchStatsContent(
                                match = match.copy(details = details.copy(ourPlayers = details.ourPlayers.take(playerCount))),
                                club = club,
                                opponentName = "Another Very Long Club Name",
                                matchType = ProClubMatchType.LEAGUE,
                                onDismiss = {},
                                modifier = Modifier.onGloballyPositioned { bounds = it.boundsInRoot() },
                            )
                        }
                    }
                }
                try {
                    scene.render().close()
                    scene.render(1_000_000_000L).use { image ->
                        System.getenv("UI_SCREENSHOTS_DIR")?.let { directory ->
                            val data = checkNotNull(image.encodeToData())
                            File(directory).apply { mkdirs() }
                            File(directory, "match-stats-$playerCount-${if (dark) "dark" else "light"}.png").writeBytes(data.bytes)
                            data.close()
                        }
                    }
                    assertTrue(bounds.left >= 0f && bounds.right <= 360f, "Match stats fit the width: $bounds")
                    assertTrue(bounds.top >= 0f && bounds.bottom <= 700f, "Match stats fit the height: $bounds")
                    assertTrue(bounds.height in 1f..616f, "Match stats scroll instead of growing beyond the screen: $bounds")
                    if (playerCount == 1) assertTrue(bounds.height < 610f, "Short matches should not fill the entire dialog: $bounds")
                } finally {
                    scene.close()
                }
            }
        }
    }
}
