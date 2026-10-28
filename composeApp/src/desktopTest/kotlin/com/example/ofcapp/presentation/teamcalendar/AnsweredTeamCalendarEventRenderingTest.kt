package com.example.ofcapp.presentation.teamcalendar

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.ofcapp.presentation.settings.ProfileThemeColorMode
import com.example.ofcapp.presentation.teamcalendar.components.TeamCalendarEventItem
import com.example.ofcapp.utils.AppTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class AnsweredTeamCalendarEventRenderingTest {
    private val today = LocalDate(2026, 10, 28)
    private val event = CalendarEventUiModel(
        id = "first",
        type = CalendarEventType.TRAINING,
        date = today,
        time = LocalTime(20, 0),
        createdByUserId = "Host",
        likes = listOf(CalendarEventParticipantUiModel("Host", "Host")),
        dislikes = listOf(CalendarEventParticipantUiModel("Sam", "Sam")),
    )

    @Test
    fun answeringAnimatesToACardLessThanHalfTheOriginalHeightAndCanBeReversed() {
        val user = mutableStateOf("Alex")
        var height = 0
        val scene = ImageComposeScene(width = 780, height = 1200, density = Density(2f)) {
            AppTheme(ProfileThemeColorMode.GREEN, false) {
                Column {
                    TeamCalendarEventItem(
                        event = event,
                        currentUserId = user.value,
                        onAgree = {},
                        onDecline = {},
                        onShowParticipants = {},
                        onOpenDetails = {},
                        modifier = Modifier.onSizeChanged { height = it.height },
                    )
                }
            }
        }
        try {
            scene.render(0L).close()
            scene.render(1_000_000_000L).close()
            val expandedHeight = height
            user.value = "Host"
            Snapshot.sendApplyNotifications()
            val animatedHeights = (0..40).map { frame ->
                scene.render(2_000_000_000L + frame * 16_000_000L).close()
                height
            }
            val compactHeight = height
            assertTrue(compactHeight > 0 && compactHeight < expandedHeight / 2)
            assertTrue(
                animatedHeights.any { it in (compactHeight + 1) until expandedHeight },
                "Expected intermediate heights between $expandedHeight and $compactHeight, got $animatedHeights.",
            )
            user.value = "Sam"
            Snapshot.sendApplyNotifications()
            repeat(40) { scene.render(4_000_000_000L + it * 16_000_000L).close() }
            assertEquals(compactHeight, height)
            user.value = "Alex"
            Snapshot.sendApplyNotifications()
            repeat(40) { scene.render(6_000_000_000L + it * 16_000_000L).close() }
            assertEquals(expandedHeight, height)
        } finally {
            scene.close()
        }
    }

    @Test
    fun answeringReordersStableEventKeysBelowEveryUnansweredEvent() {
        val state = mutableStateOf(
            TeamCalendarScreenViewState(
                currentUserId = "Alex",
                allEvents = listOf(
                    event,
                    event.copy(id = "later", date = LocalDate(2026, 10, 29)),
                    event.copy(id = "earlier-accepted", time = LocalTime(18, 0), likes = listOf(CalendarEventParticipantUiModel("Alex", "Alex"))),
                    event.copy(id = "earlier-declined", time = LocalTime(19, 0), dislikes = listOf(CalendarEventParticipantUiModel("Alex", "Alex"))),
                ),
                isLoading = false,
            ),
        )
        val listState = LazyListState()
        val scene = ImageComposeScene(width = 780, height = 1688, density = Density(2f)) {
            AppTheme(ProfileThemeColorMode.GREEN, false) {
                Surface(modifier = Modifier.fillMaxSize().padding(16.dp), color = MaterialTheme.colorScheme.background) {
                    TeamCalendarScreenContent(state.value, today, onEvent = {}, listState = listState)
                }
            }
        }
        try {
            scene.render(0L).close()
            scene.render(1_000_000_000L).close()
            state.value = state.value.copy(
                allEvents = state.value.allEvents.map {
                    if (it.id == event.id) it.copy(likes = listOf(CalendarEventParticipantUiModel("Alex", "Alex"))) else it
                },
            )
            Snapshot.sendApplyNotifications()
            scene.render(2_000_000_000L).close()
            val moving = scene.render(2_150_000_000L).use { image -> checkNotNull(image.encodeToData()).use { it.bytes } }
            scene.render(3_000_000_000L).use { image ->
                val settled = checkNotNull(image.encodeToData()).use { it.bytes }
                assertFalse(moving.contentEquals(settled))
                System.getenv("UI_SCREENSHOTS_DIR")?.let { directory ->
                    File(directory).mkdirs()
                    File(directory, "calendar-answered-order.png").writeBytes(settled)
                }
            }
            assertEquals(
                listOf(
                    "open-votes-header",
                    "event-later",
                    "upcoming-header",
                    "event-earlier-accepted",
                    "event-first",
                    "declined-header",
                    "event-earlier-declined",
                ),
                listState.layoutInfo.visibleItemsInfo.map { it.key },
            )
        } finally {
            scene.close()
        }
    }
}
