package com.example.ofcapp.presentation.home

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.firebase.PollViewState
import com.example.ofcapp.firebase.PotdViewState
import com.example.ofcapp.presentation.home.components.upcomingAcceptedCalendarEvents
import com.example.ofcapp.presentation.previewRatingEntries
import com.example.ofcapp.presentation.settings.ProfileThemeColorMode
import com.example.ofcapp.presentation.teamcalendar.CalendarEventParticipantUiModel
import com.example.ofcapp.presentation.teamcalendar.CalendarEventUiModel
import com.example.ofcapp.presentation.teamcalendar.TeamCalendarPreviewData
import com.example.ofcapp.utils.AppTheme
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.calendar_invitation
import ofcapp.composeapp.generated.resources.calendar_invitation_join
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import java.io.ByteArrayInputStream
import java.io.File
import java.util.Locale
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class TeamCalendarInvitationRenderingTest {
    @Test
    fun votingFabAndMenuShareTheBottomInsetAndContentCanScrollAboveTheFab() = withGermanLocale {
        listOf(0, 124).forEach { bottomInset ->
            val listState = LazyListState()
            var pollClicks = 0
            val scene = ImageComposeScene(width = 780, height = 1000, density = Density(2f)) {
                CompositionLocalProvider(LocalFloatingBottomBarInset provides bottomInset.dp) {
                    AppTheme(ProfileThemeColorMode.GREEN, false) {
                        HomeScreenContent(
                            state = HomeViewState.empty("Alex").copy(
                                isLoading = false,
                                isHostUser = true,
                                chartEntries = previewRatingEntries(),
                                playerStats = HomePlayerStatsUi(24, 18, 86),
                            ),
                            pollState = PollViewState(),
                            potdState = PotdViewState(),
                            onPollClick = { pollClicks++ },
                            onPotdClick = {},
                            listState = listState,
                        )
                    }
                }
            }
            try {
                scene.render(0L).close()
                scene.render(1_000_000_000L).close()
                val fabBottomPadding = maxOf(bottomInset - 32, 0) + 16
                assertEquals((fabBottomPadding + 56 + 16) * 2, listState.layoutInfo.afterContentPadding)
                runBlocking { listState.scrollToItem(2) }
                Snapshot.sendApplyNotifications()
                scene.render(2_000_000_000L).close()
                val fabTop = 1000f - (fabBottomPadding + 56) * 2
                val fabCenter = Offset(692f, fabTop + 56f)
                scene.sendPointerEvent(PointerEventType.Press, fabCenter)
                scene.sendPointerEvent(PointerEventType.Release, fabCenter)
                Snapshot.sendApplyNotifications()
                repeat(20) { scene.render(3_000_000_000L + it * 16_000_000L).close() }
                val pollAction = Offset(692f, fabTop - 32f - 20f)
                scene.sendPointerEvent(PointerEventType.Press, pollAction)
                scene.sendPointerEvent(PointerEventType.Release, pollAction)
                assertEquals(1, pollClicks, "The expanded action sits directly above the FAB, including with a bottom bar.")
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun invitationUsesSingularAndPluralAndTheRequestedLinkLabel() = withGermanLocale {
        runBlocking {
            assertEquals(
                "Für ein anstehendes Event steht deine Antwort noch aus. Du kannst jetzt abstimmen.",
                getPluralString(Res.plurals.calendar_invitation, 1, 1),
            )
            assertEquals(
                "Für 3 anstehende Events stehen deine Antworten noch aus. Du kannst jetzt abstimmen.",
                getPluralString(Res.plurals.calendar_invitation, 3, 3),
            )
            assertEquals("Zur Abstimmung", getString(Res.string.calendar_invitation_join))
        }
    }

    @Test
    fun homeShowsInvitationAboveLoadedContentAndKeepsTheLoadingStateSeparate() = withGermanLocale {
        val regular = render(count = 1)
        val loading = render(count = 1, loading = true)
        assertFalse(regular.contentEquals(render(count = 0)))
        assertFalse(regular.contentEquals(render(count = 3)))
        val regularImage = ImageIO.read(ByteArrayInputStream(regular))
        val loadingImage = ImageIO.read(ByteArrayInputStream(loading))
        assertFalse(
            regularImage.getRGB(0, 0, 780, 160, null, 0, 780)
                .contentEquals(loadingImage.getRGB(0, 0, 780, 160, null, 0, 780)),
            "The loading state does not show the home invitation.",
        )
    }

    @Test
    fun upcomingAcceptedEventsAreSortedAndExcludePastPendingAndDeclinedEvents() {
        val now = LocalDateTime(2026, 10, 28, 12, 25)
        val acceptedLate = TeamCalendarPreviewData.event.copy(
            id = "accepted-late",
            date = LocalDate(2026, 10, 29),
            time = LocalTime(20, 0),
        )
        val acceptedEarly = acceptedLate.copy(id = "accepted-early", time = LocalTime(19, 0))
        val acceptedLaterDate = acceptedLate.copy(id = "accepted-later-date", date = LocalDate(2026, 10, 30))
        val pending = acceptedEarly.copy(id = "pending", likes = emptyList())
        val declined = acceptedEarly.copy(
            id = "declined",
            likes = emptyList(),
            dislikes = listOf(CalendarEventParticipantUiModel("Alex", "Alex")),
        )
        val past = acceptedEarly.copy(id = "past", date = LocalDate(2026, 10, 28), time = LocalTime(12, 0))

        assertEquals(
            listOf("accepted-early", "accepted-late", "accepted-later-date"),
            upcomingAcceptedCalendarEvents(
                listOf(acceptedLate, pending, acceptedLaterDate, declined, past, acceptedEarly),
                "Alex",
                now,
            ).map { it.id },
        )
    }

    @Test
    fun upcomingEventsAppearBelowTheInvitationOrAtTheTopWhenThereIsNoInvitation() = withGermanLocale {
        val event = TeamCalendarPreviewData.event.copy(
            id = "accepted-event",
            date = LocalDate(2026, 10, 29),
        )
        val laterEvent = event.copy(id = "later-event", date = LocalDate(2026, 10, 30))

        fun visibleKeys(
            pendingCount: Int,
            events: List<CalendarEventUiModel> = listOf(event),
        ): List<String> {
            val listState = LazyListState()
            val scene = ImageComposeScene(width = 780, height = 1000, density = Density(2f)) {
                AppTheme(ProfileThemeColorMode.GREEN, false) {
                    HomeScreenContent(
                        state = HomeViewState.empty("Alex").copy(isLoading = false),
                        pollState = PollViewState(),
                        potdState = PotdViewState(),
                        onPollClick = {},
                        onPotdClick = {},
                        pendingCalendarEventCount = pendingCount,
                        upcomingCalendarEvents = events,
                        today = TeamCalendarPreviewData.today,
                        listState = listState,
                    )
                }
            }
            return try {
                scene.render(0L).close()
                scene.render(1_000_000_000L).close()
                listState.layoutInfo.visibleItemsInfo
                    .filter { it.size > 0 }
                    .map { it.key.toString() }
            } finally {
                scene.close()
            }
        }

        assertEquals(
            listOf("calendar-invitation", "home-calendar-upcoming-header", "home-calendar-event-accepted-event"),
            visibleKeys(pendingCount = 1, events = listOf(event, laterEvent)).take(3),
        )
        assertEquals("home-calendar-upcoming-header", visibleKeys(pendingCount = 0).first())
        assertFalse("home-calendar-event-later-event" in visibleKeys(pendingCount = 0, events = listOf(laterEvent)))
    }

    @Test
    fun homeInvitationSupportsBothThemesAndLargeText() = withGermanLocale {
        listOf(false, true).forEach { dark ->
            render(count = 3, dark = dark)
            render(count = 3, dark = dark, width = 320, fontScale = 1.5f)
        }
    }

    @Test
    fun linkAndCloseTriggerTheirOwnActionsAndDismissTheBanner() = withGermanLocale {
        var navigationCount = 0
        var dismissalCount = 0
        val pendingCount = mutableIntStateOf(1)
        val scene = ImageComposeScene(width = 780, height = 1688, density = Density(2f)) {
            AppTheme(ProfileThemeColorMode.GREEN, false) {
                HomeScreenContent(
                    state = HomeViewState.empty("Alex").copy(isLoading = false),
                    pollState = PollViewState(),
                    potdState = PotdViewState(),
                    onPollClick = {},
                    onPotdClick = {},
                    pendingCalendarEventCount = pendingCount.intValue,
                    onCalendarClick = { navigationCount++ },
                    onDismissCalendarInvitation = {
                        dismissalCount++
                        pendingCount.intValue = 0
                    },
                )
            }
        }
        try {
            scene.render(0L).close()
            scene.render(1_000_000_000L).close()
            scene.sendPointerEvent(PointerEventType.Press, Offset(150f, 144f))
            scene.sendPointerEvent(PointerEventType.Release, Offset(150f, 144f))
            assertEquals(1, navigationCount)
            assertEquals(0, dismissalCount)
            scene.sendPointerEvent(PointerEventType.Press, Offset(724f, 56f))
            scene.sendPointerEvent(PointerEventType.Release, Offset(724f, 56f))
            Snapshot.sendApplyNotifications()
            scene.render(2_000_000_000L).close()
            assertEquals(1, navigationCount)
            assertEquals(1, dismissalCount)
            assertEquals(0, pendingCount.intValue)
        } finally {
            scene.close()
        }
    }

    @Test
    fun invitationIsInsideTheFirstListItemAndScrollsAwayWithHomeContent() = withGermanLocale {
        val listState = LazyListState()
        val scene = ImageComposeScene(width = 780, height = 600, density = Density(2f)) {
            AppTheme(ProfileThemeColorMode.GREEN, false) {
                HomeScreenContent(
                    state = HomeViewState.empty("Alex").copy(
                        isLoading = false,
                        isHostUser = true,
                        playerStats = HomePlayerStatsUi(24, 18, 86),
                        chartEntries = previewRatingEntries(),
                    ),
                    pollState = PollViewState(),
                    potdState = PotdViewState(),
                    onPollClick = {},
                    onPotdClick = {},
                    pendingCalendarEventCount = 1,
                    listState = listState,
                )
            }
        }
        try {
            scene.render(0L).close()
            scene.render(1_000_000_000L).close()
            assertEquals("calendar-invitation", listState.layoutInfo.visibleItemsInfo.first().key)
            assertTrue(listState.layoutInfo.visibleItemsInfo.first().size > 0)
            runBlocking { listState.scrollToItem(2) }
            Snapshot.sendApplyNotifications()
            scene.render(2_000_000_000L).close()
            assertTrue(listState.layoutInfo.visibleItemsInfo.none { it.key == "calendar-invitation" })
            assertTrue(listState.firstVisibleItemIndex > 0)
        } finally {
            scene.close()
        }
    }

    @Test
    fun dismissingSlidesAndCollapsesTheInvitationWhileContentMovesUpSmoothly() = withGermanLocale {
        val pendingCount = mutableIntStateOf(1)
        val listState = LazyListState()
        val scene = ImageComposeScene(width = 780, height = 1688, density = Density(2f)) {
            AppTheme(ProfileThemeColorMode.GREEN, false) {
                HomeScreenContent(
                    state = HomeViewState.empty("Alex").copy(
                        isLoading = false,
                        isHostUser = true,
                        playerStats = HomePlayerStatsUi(24, 18, 86),
                    ),
                    pollState = PollViewState(),
                    potdState = PotdViewState(),
                    onPollClick = {},
                    onPotdClick = {},
                    pendingCalendarEventCount = pendingCount.intValue,
                    onDismissCalendarInvitation = { pendingCount.intValue = 0 },
                    listState = listState,
                )
            }
        }
        try {
            scene.render(0L).close()
            scene.render(1_000_000_000L).close()
            val initialHeight = listState.layoutInfo.visibleItemsInfo.first { it.key == "calendar-invitation" }.size
            val initialContentOffset = listState.layoutInfo.visibleItemsInfo.first { it.key == "player-stats" }.offset
            scene.sendPointerEvent(PointerEventType.Press, Offset(724f, 56f))
            scene.sendPointerEvent(PointerEventType.Release, Offset(724f, 56f))
            Snapshot.sendApplyNotifications()
            val heights = mutableListOf<Int>()
            val offsets = mutableListOf<Int>()
            repeat(40) { frame ->
                scene.render(2_000_000_000L + frame * 16_000_000L).close()
                heights += listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "calendar-invitation" }?.size ?: 0
                offsets += listState.layoutInfo.visibleItemsInfo.first { it.key == "player-stats" }.offset
            }
            assertEquals(0, pendingCount.intValue)
            assertEquals(0, heights.last())
            assertTrue(heights.any { it in 1 until initialHeight }, "The banner collapses over multiple frames: $heights")
            val finalOffset = offsets.last()
            assertTrue(finalOffset < initialContentOffset)
            assertTrue(
                offsets.any { it in (finalOffset + 1) until initialContentOffset },
                "The remaining home content moves through intermediate positions: $offsets",
            )
            assertTrue(offsets.zipWithNext().all { (before, after) -> after <= before }, "Content moves upward without jumping back.")
            pendingCount.intValue = 2
            Snapshot.sendApplyNotifications()
            repeat(40) { scene.render(4_000_000_000L + it * 16_000_000L).close() }
            assertTrue(listState.layoutInfo.visibleItemsInfo.first { it.key == "calendar-invitation" }.size > 0)
        } finally {
            scene.close()
        }
    }

    private fun render(
        count: Int,
        loading: Boolean = false,
        dark: Boolean = false,
        width: Int = 390,
        fontScale: Float = 1f,
    ): ByteArray {
        val state = HomeViewState.empty("Alex").copy(
            isHostUser = true,
            isLoading = loading,
            playerStats = if (loading) null else HomePlayerStatsUi(24, 18, 86),
        )
        val scene = ImageComposeScene(width = width * 2, height = 844 * 2, density = Density(2f, fontScale)) {
            AppTheme(ProfileThemeColorMode.GREEN, dark) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    HomeScreenContent(state, PollViewState(), PotdViewState(), {}, {}, pendingCalendarEventCount = count)
                }
            }
        }
        return try {
            scene.render(0L).close()
            scene.render(1_000_000_000L).use { image ->
                checkNotNull(image.encodeToData()).use { data ->
                    assertTrue(image.width > 0 && image.height > 0)
                    System.getenv("UI_SCREENSHOTS_DIR")?.let { directory ->
                        File(directory).mkdirs()
                        File(directory, "home-calendar-$count-$loading-$dark-$width-$fontScale.png").writeBytes(data.bytes)
                    }
                    data.bytes
                }
            }
        } finally {
            scene.close()
        }
    }

    private fun withGermanLocale(block: () -> Unit) {
        val originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.GERMAN)
        try {
            block()
        } finally {
            Locale.setDefault(originalLocale)
        }
    }
}
