package com.example.ofcapp.presentation.teamcalendar

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import com.example.ofcapp.presentation.settings.ProfileThemeColorMode
import com.example.ofcapp.presentation.teamcalendar.components.TeamCalendarEventCard
import com.example.ofcapp.utils.AppTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class CalendarExportRenderingTest {
    private val event = CalendarEventUiModel(
        id = "event",
        type = CalendarEventType.TRAINING,
        date = LocalDate(2026, 10, 28),
        time = LocalTime(20, 0),
        createdByUserId = "Host",
        likes = listOf(CalendarEventParticipantUiModel("Alex", "Alex")),
        dislikes = listOf(CalendarEventParticipantUiModel("Sam", "Sam")),
    )

    @Test
    fun exportActionAppearsOnlyForAcceptedEventsAndIsDisabledWhileResponding() {
        val accepted = render("Alex", true)
        assertFalse(accepted.contentEquals(render("Alex", false)))
        assertFalse(accepted.contentEquals(render("Alex", true, isResponding = true)))
        assertContentEquals(render("Sam", false), render("Sam", true))
        assertContentEquals(render("Pat", false), render("Pat", true))
    }

    @Test
    fun tappingExportForwardsLocalizedTitleOnlyWhenEnabled() {
        verifyExportClick(isResponding = false, expectedClicks = 1)
        verifyExportClick(isResponding = true, expectedClicks = 0)
    }

    private fun verifyExportClick(
        isResponding: Boolean,
        expectedClicks: Int,
    ) {
        var bounds = Rect.Zero
        val titles = mutableListOf<String>()
        var reactions = 0
        val scene = ImageComposeScene(width = 780, height = 1400, density = Density(2f)) {
            AppTheme(ProfileThemeColorMode.GREEN, false) {
                TeamCalendarEventCard(
                    event = event,
                    currentUserId = "Alex",
                    onAgree = { reactions++ },
                    onDecline = { reactions++ },
                    onShowParticipants = {},
                    modifier = Modifier.onGloballyPositioned { bounds = it.boundsInRoot() },
                    isResponding = isResponding,
                    onExport = { titles.add(it) },
                )
            }
        }
        try {
            repeat(10) { scene.render(it * 16_000_000L).close() }
            assertTrue(bounds.height > 0)
            val buttonCenter = Offset(bounds.center.x, bounds.bottom - 80f)
            scene.sendPointerEvent(PointerEventType.Press, buttonCenter)
            scene.sendPointerEvent(PointerEventType.Release, buttonCenter)
            repeat(10) { scene.render(1_000_000_000L + it * 16_000_000L).close() }
            assertEquals(expectedClicks, titles.size)
            if (expectedClicks > 0) assertTrue(titles.single().isNotBlank())
            assertEquals(0, reactions)
        } finally {
            scene.close()
        }
    }

    private fun render(
        userId: String,
        exportAvailable: Boolean,
        isResponding: Boolean = false,
    ): ByteArray {
        val scene = ImageComposeScene(width = 780, height = 1400, density = Density(2f)) {
            AppTheme(ProfileThemeColorMode.GREEN, false) {
                TeamCalendarEventCard(
                    event = event,
                    currentUserId = userId,
                    onAgree = {},
                    onDecline = {},
                    onShowParticipants = {},
                    isResponding = isResponding,
                    onExport = if (exportAvailable) ({ _ -> }) else null,
                )
            }
        }
        return try {
            scene.render(0).close()
            scene.render(1_000_000_000L).use { image -> checkNotNull(image.encodeToData()).use { it.bytes } }
        } finally {
            scene.close()
        }
    }
}
