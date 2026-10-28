package com.example.ofcapp.presentation.teamcalendar

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import com.example.ofcapp.presentation.settings.ProfileThemeColorMode
import com.example.ofcapp.presentation.teamcalendar.components.TeamCalendarParticipantsContent
import com.example.ofcapp.utils.AppTheme
import kotlinx.coroutines.runBlocking
import java.io.ByteArrayInputStream
import java.io.File
import java.util.Locale
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class TeamCalendarParticipantsRenderingTest {
    @Test
    fun participantsFitBothThemesAndLargeTextOnSmallScreens() {
        listOf(false, true).forEach { dark ->
            render(dark = dark, participantCount = 1)
            render(dark = dark, participantCount = 24, width = 320, height = 640, fontScale = 1.5f)
            render(dark = dark, participantCount = 24, width = 900, height = 700)
        }
    }

    @Test
    fun emptyResponsesHaveACompactEmptyStateForBothSections() {
        listOf(false, true).forEach { dark -> render(dark = dark, participantCount = 0) }
    }

    private fun render(
        dark: Boolean,
        participantCount: Int,
        width: Int = 390,
        height: Int = 844,
        fontScale: Float = 1f,
    ) {
        val originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.GERMAN)
        try {
            val participants = List(participantCount) {
                CalendarEventParticipantUiModel("player-$it", "Spieler ${it + 1} mit einem langen Namen")
            }
            val event = TeamCalendarPreviewData.event.copy(likes = participants, dislikes = participants)
            val scrollState = ScrollState(0)
            var bounds = Rect.Zero
            val scene = ImageComposeScene(width = width * 2, height = height * 2, density = Density(2f, fontScale)) {
                AppTheme(ProfileThemeColorMode.GREEN, dark) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        TeamCalendarParticipantsContent(
                            event = event,
                            onDismiss = {},
                            modifier = Modifier.onGloballyPositioned { bounds = it.boundsInRoot() },
                            scrollState = scrollState,
                        )
                    }
                }
            }
            try {
                scene.render(0L).close()
                val initial = scene.render(1_000_000_000L).use { image -> checkNotNull(image.encodeToData()).use { it.bytes } }
                assertTrue(bounds.left >= 0f && bounds.right <= width * 2, "Dialog fits the width: $bounds")
                assertTrue(bounds.width <= minOf(width * 2 * 0.94f, 1040f) + 1f, "Dialog respects the width cap: $bounds")
                assertTrue(bounds.top >= 0f && bounds.bottom <= height * 2, "Dialog fits the height: $bounds")
                assertTrue(bounds.height in 1f..(height * 2 * 0.88f + 1f), "Long lists scroll inside the dialog: $bounds")
                if (participantCount <= 1) {
                    assertTrue(bounds.height < height * 2 * 0.88f, "Short lists do not fill the entire dialog")
                } else {
                    assertTrue(scrollState.maxValue > 0)
                    runBlocking { scrollState.scrollTo(scrollState.maxValue) }
                    Snapshot.sendApplyNotifications()
                    scene.render(2_000_000_000L).close()
                    val scrolled = scene.render(3_000_000_000L).use { image -> checkNotNull(image.encodeToData()).use { it.bytes } }
                    assertFalse(initial.contentEquals(scrolled))
                    val before = ImageIO.read(ByteArrayInputStream(initial))
                    val after = ImageIO.read(ByteArrayInputStream(scrolled))
                    val left = bounds.left.toInt()
                    val top = bounds.top.toInt()
                    val headerWidth = bounds.width.toInt()
                    assertContentEquals(
                        before.getRGB(left, top, headerWidth, 100, null, 0, headerWidth),
                        after.getRGB(left, top, headerWidth, 100, null, 0, headerWidth),
                        "The dialog title and close button remain fixed while the names scroll.",
                    )
                }
                System.getenv("UI_SCREENSHOTS_DIR")?.let { directory ->
                    File(directory).mkdirs()
                    File(directory, "calendar-participants-$participantCount-$width-${if (dark) "dark" else "light"}.png").writeBytes(initial)
                }
            } finally {
                scene.close()
            }
        } finally {
            Locale.setDefault(originalLocale)
        }
    }
}
