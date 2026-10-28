package com.example.ofcapp.presentation.teamcalendar

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.presentation.settings.ProfileThemeColorMode
import com.example.ofcapp.presentation.teamcalendar.components.TeamCreateEventContent
import com.example.ofcapp.utils.AppTheme
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import java.io.ByteArrayInputStream
import java.io.File
import java.util.Locale
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class TeamCalendarRenderingTest {
    private val today = LocalDate(2026, 10, 28)
    private val event = CalendarEventUiModel(
        id = "training",
        type = CalendarEventType.TRAINING,
        date = today,
        time = LocalTime(20, 0),
        createdByUserId = "Host",
        likes = listOf(CalendarEventParticipantUiModel("Host", "Host")),
        dislikes = listOf(CalendarEventParticipantUiModel("Sam", "Sam")),
    )
    private val state = TeamCalendarScreenViewState(
        currentUserId = "Alex",
        allEvents = listOf(
            event,
            event.copy(id = "match", type = CalendarEventType.LEAGUE_MATCH, time = LocalTime(21, 30)),
            event.copy(id = "tournament", type = CalendarEventType.TOURNAMENT, date = LocalDate(2026, 10, 29)),
        ),
        isCurrentUserHost = true,
        isHostStatusResolved = true,
        isLoading = false,
    )

    @Test
    fun allResponseStatesHaveDistinctRendering() {
        val pending = render("pending", state)
        assertFalse(pending.contentEquals(render("accepted", state.copy(currentUserId = "Host"))))
        assertFalse(pending.contentEquals(render("declined", state.copy(currentUserId = "Sam"))))
    }

    @Test
    fun emptyHostScreenStillShowsCreateActionAndPlayerScreenDoesNot() {
        val empty = state.copy(allEvents = emptyList())
        assertFalse(render("empty-host", empty).contentEquals(render("empty-player", empty.copy(isCurrentUserHost = false))))
    }

    @Test
    fun calendarSupportsDarkThemeSmallScreensAndLargeText() {
        render("list-light", state)
        render("list-dark", state, dark = true)
        render("list-small-large-text", state, width = 320, height = 640, fontScale = 1.5f)
        render("list-dark-large-text", state, dark = true, width = 320, height = 640, fontScale = 1.5f)
        render("answered-dark-large-text", state.copy(currentUserId = "Host"), dark = true, width = 320, height = 640, fontScale = 1.5f)
        render("declined-large-text", state.copy(currentUserId = "Sam"), width = 320, height = 640, fontScale = 1.5f)
    }

    @Test
    fun loadingAndFailureDoNotRenderAsEmptySuccess() {
        val empty = state.copy(allEvents = emptyList())
        val emptyImage = render("empty", empty)
        assertFalse(emptyImage.contentEquals(render("loading", empty.copy(isLoading = true))))
        assertFalse(emptyImage.contentEquals(render("error", empty.copy(loadErrorMessage = "Offline"))))
    }

    @Test
    fun creationContentRendersWithDateTimeTypeAndInlineFailure() {
        val creating = state.copy(createDraft = CreateEventDraft(date = today))
        val content = render("create-light", creating, showCreateContent = true)
        render("create-dark", creating, dark = true, showCreateContent = true)
        render("create-small-large-text", creating, width = 320, height = 640, fontScale = 1.5f, showCreateContent = true)
        val start = render("create-small-start", creating, width = 320, height = 640, fontScale = 1.5f, showCreateContent = true)
        val scrolled = render(
            "create-small-scrolled",
            creating,
            width = 320,
            height = 640,
            fontScale = 1.5f,
            showCreateContent = true,
            scrollToEnd = true,
        )
        assertFalse(start.contentEquals(scrolled))
        val startImage = ImageIO.read(ByteArrayInputStream(start))
        val scrolledImage = ImageIO.read(ByteArrayInputStream(scrolled))
        assertContentEquals(
            startImage.getRGB(0, 980, 640, 300, null, 0, 640),
            scrolledImage.getRGB(0, 980, 640, 300, null, 0, 640),
            "The creation actions must remain visible and stationary while the form scrolls.",
        )
        assertFalse(content.contentEquals(render("create-error", creating.copy(createErrorMessage = "Offline"), showCreateContent = true)))
        assertFalse(content.contentEquals(render("create-saving", creating.copy(isCreating = true), showCreateContent = true)))
    }

    private fun render(
        name: String,
        state: TeamCalendarScreenViewState,
        dark: Boolean = false,
        width: Int = 390,
        height: Int = 844,
        fontScale: Float = 1f,
        showCreateContent: Boolean = false,
        scrollToEnd: Boolean = false,
    ): ByteArray {
        val originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.GERMAN)
        try {
            val scrollState = ScrollState(0)
            val scene = ImageComposeScene(
                width = width * 2,
                height = height * 2,
                density = Density(2f, fontScale),
            ) {
                AppTheme(ProfileThemeColorMode.GREEN, dark) {
                    CompositionLocalProvider(LocalFloatingBottomBarInset provides 80.dp) {
                        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                            if (showCreateContent) {
                                TeamCreateEventContent(
                                    draft = state.createDraft,
                                    today = today,
                                    isCreating = state.isCreating,
                                    errorMessage = state.createErrorMessage,
                                    onDateChange = {},
                                    onTypeChange = {},
                                    onHourChange = {},
                                    onMinuteChange = {},
                                    onDismiss = {},
                                    onCreate = {},
                                    onMonthNavigated = {},
                                    scrollState = scrollState,
                                )
                            } else {
                                TeamCalendarScreenContent(state, today, onEvent = {})
                            }
                        }
                    }
                }
            }
            return try {
                scene.render(0L).close()
                if (scrollToEnd) {
                    assertTrue(scrollState.maxValue > 0)
                    runBlocking { scrollState.scrollTo(scrollState.maxValue) }
                    assertEquals(scrollState.maxValue, scrollState.value)
                    Snapshot.sendApplyNotifications()
                    scene.render(500_000_000L).close()
                }
                scene.render(1_000_000_000L).use { image ->
                    checkNotNull(image.encodeToData()).use { data ->
                        System.getenv("UI_SCREENSHOTS_DIR")?.let { directory ->
                            File(directory).mkdirs()
                            File(directory, "calendar-$name.png").writeBytes(data.bytes)
                        }
                        data.bytes
                    }
                }
            } finally {
                scene.close()
            }
        } finally {
            Locale.setDefault(originalLocale)
        }
    }
}
