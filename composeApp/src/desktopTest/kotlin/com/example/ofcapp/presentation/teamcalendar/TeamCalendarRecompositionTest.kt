package com.example.ofcapp.presentation.teamcalendar

import androidx.compose.runtime.Composer
import androidx.compose.runtime.CompositionTracer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.example.ofcapp.presentation.settings.ProfileThemeColorMode
import com.example.ofcapp.presentation.teamcalendar.components.TeamCalendarParticipantsContent
import com.example.ofcapp.presentation.teamcalendar.components.TeamCreateEventContent
import com.example.ofcapp.utils.AppTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalComposeUiApi::class, InternalComposeTracingApi::class)
class TeamCalendarRecompositionTest {
    @Test
    fun draftChangesDoNotRecomposeTheEventListAndOnlyChangedCardsRecompose() = tracing { counts ->
        val event = TeamCalendarPreviewData.event.copy(likes = emptyList(), dislikes = emptyList())
        val state = mutableStateOf(
            TeamCalendarScreenViewState(
                currentUserId = "Alex",
                allEvents = listOf(event, event.copy(id = "second")),
                isLoading = false,
            ),
        )
        val scene = ImageComposeScene(width = 780, height = 2200, density = Density(2f)) {
            AppTheme(ProfileThemeColorMode.GREEN, false) {
                TeamCalendarScreenContent(state.value, TeamCalendarPreviewData.today, onEvent = {})
            }
        }
        try {
            settle(scene)
            counts.clear()
            state.value = state.value.copy(createDraft = CreateEventDraft(hour = 21))
            Snapshot.sendApplyNotifications()
            settle(scene, 2_000_000_000L)
            assertEquals(0, counts["TeamCalendarEventList"] ?: 0)
            assertEquals(0, counts["TeamCalendarEventItem"] ?: 0)
            assertEquals(0, counts["TeamCalendarEventCard"] ?: 0)

            counts.clear()
            state.value = state.value.copy(
                allEvents = listOf(event.copy(likes = listOf(CalendarEventParticipantUiModel("Sam", "Sam"))), state.value.allEvents[1]),
            )
            Snapshot.sendApplyNotifications()
            settle(scene, 4_000_000_000L)
            assertEquals(1, counts["TeamCalendarEventItem"])
            assertEquals(1, counts["TeamCalendarEventCard"])
        } finally {
            scene.close()
        }
    }

    @Test
    fun changingTimeSkipsTheDateFieldAndChangingTheDraftDateDoesNotComposeTheClosedPicker() = tracing { counts ->
        val today = TeamCalendarPreviewData.today
        val draft = mutableStateOf(CreateEventDraft(date = today))
        val scene = ImageComposeScene(width = 780, height = 1800, density = Density(2f)) {
            AppTheme(ProfileThemeColorMode.GREEN, false) {
                TeamCreateEventContent(
                    draft = draft.value,
                    today = today,
                    isCreating = false,
                    errorMessage = null,
                    onDateChange = {},
                    onTypeChange = {},
                    onHourChange = {},
                    onMinuteChange = {},
                    onDismiss = {},
                    onCreate = {},
                    onMonthNavigated = {},
                )
            }
        }
        try {
            settle(scene)
            counts.clear()
            draft.value = draft.value.copy(hour = 21)
            Snapshot.sendApplyNotifications()
            settle(scene, 2_000_000_000L)
            assertEquals(0, counts["TeamEventDatePicker"] ?: 0)
            assertEquals(0, counts["CalendarDay"] ?: 0)
            assertEquals(0, counts["TeamEventDateField"] ?: 0)
            assertEquals(0, counts["EventTypePicker"] ?: 0)

            counts.clear()
            draft.value = draft.value.copy(date = LocalDate(2026, 10, 29))
            Snapshot.sendApplyNotifications()
            settle(scene, 4_000_000_000L)
            assertEquals(1, counts["TeamEventDateField"])
            assertEquals(0, counts["TeamEventDatePicker"] ?: 0)
            assertEquals(0, counts["CalendarDay"] ?: 0)
            assertEquals(0, counts["WheelNumberPicker"] ?: 0)
            assertEquals(0, counts["EventTypePicker"] ?: 0)
        } finally {
            scene.close()
        }
    }

    @Test
    fun participantUpdatesSkipTheHeaderAndUnchangedParticipantRows() = tracing { counts ->
        val event = mutableStateOf(TeamCalendarPreviewData.event)
        val scene = ImageComposeScene(width = 780, height = 1688, density = Density(2f)) {
            AppTheme(ProfileThemeColorMode.GREEN, false) {
                TeamCalendarParticipantsContent(event.value, onDismiss = {})
            }
        }
        try {
            settle(scene)
            counts.clear()
            event.value = event.value.copy(
                date = LocalDate(2026, 10, 28),
                time = LocalTime(20, 0),
                likes = event.value.likes + CalendarEventParticipantUiModel("Pat", "Pat"),
            )
            Snapshot.sendApplyNotifications()
            settle(scene, 2_000_000_000L)
            assertEquals(0, counts["ParticipantsHeader"] ?: 0)
            assertEquals(1, counts["ParticipantRow"])
        } finally {
            scene.close()
        }
    }

    private fun settle(
        scene: ImageComposeScene,
        start: Long = 0L,
    ) {
        repeat(40) { scene.render(start + it * 16_000_000L).close() }
    }

    private fun tracing(block: (MutableMap<String, Int>) -> Unit) {
        val counts = mutableMapOf<String, Int>()
        Composer.setTracer(object : CompositionTracer {
            override fun isTraceInProgress(): Boolean = true
            override fun traceEventStart(
                key: Int,
                dirty1: Int,
                dirty2: Int,
                info: String,
            ) {
                val name = info.substringBefore(" (").substringAfterLast('.')
                counts[name] = (counts[name] ?: 0) + 1
            }
            override fun traceEventEnd() = Unit
        })
        try {
            block(counts)
        } finally {
            Composer.setTracer(null)
        }
    }
}
