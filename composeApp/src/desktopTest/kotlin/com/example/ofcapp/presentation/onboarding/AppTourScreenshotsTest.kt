package com.example.ofcapp.presentation.onboarding

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import com.example.ofcapp.data.repository.clubstats.ClubSearchSummary
import com.example.ofcapp.domain.model.clubstats.winRatePercent
import com.example.ofcapp.domain.model.poll.PlayerSummary
import com.example.ofcapp.domain.model.potd.PotdWinner
import com.example.ofcapp.domain.model.user.User
import com.example.ofcapp.presentation.clubstats.ClubStatsPreviewData
import com.example.ofcapp.presentation.clubstats.ClubStatsViewState
import com.example.ofcapp.presentation.clubstats.ProClubStatsScreenContent
import com.example.ofcapp.presentation.clubstats.search.ClubSearchScreenContent
import com.example.ofcapp.presentation.clubstats.search.ClubSearchViewState
import com.example.ofcapp.presentation.lineup.LineupScreen
import com.example.ofcapp.presentation.lineup.previewLineupState
import com.example.ofcapp.presentation.settings.ProfileThemeColorMode
import com.example.ofcapp.presentation.summary.SummaryScreenContent
import com.example.ofcapp.presentation.summary.SummaryViewState
import com.example.ofcapp.presentation.survey.SurveyScreenContent
import com.example.ofcapp.presentation.survey.SurveyScreenViewState
import com.example.ofcapp.presentation.teamcalendar.CalendarEventParticipantUiModel
import com.example.ofcapp.presentation.teamcalendar.CalendarEventType
import com.example.ofcapp.presentation.teamcalendar.CalendarEventUiModel
import com.example.ofcapp.presentation.teamcalendar.TeamCalendarScreenContent
import com.example.ofcapp.presentation.teamcalendar.TeamCalendarScreenViewState
import com.example.ofcapp.utils.AppTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalComposeUiApi::class)
class AppTourScreenshotsTest {
    @Test
    fun currentScreensRenderForTheTour() {
        val originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.GERMAN)
        try {
            val sampleEvent = CalendarEventUiModel(
                id = "sample-match",
                type = CalendarEventType.LEAGUE_MATCH,
                date = LocalDate(2026, 10, 28),
                time = LocalTime(20, 0),
                createdByUserId = "Alex",
                likes = listOf(CalendarEventParticipantUiModel("alex", "Alex"), CalendarEventParticipantUiModel("sam", "Sam")),
                dislikes = emptyList(),
            )
            render("tour_rating", 950) {
                SurveyScreenContent(
                    state = SurveyScreenViewState.empty(
                        listOf(User(hostUser = true, name = "Alex", rating = 0), User(hostUser = false, name = "Sam", rating = 0)),
                    ).copy(
                        currentRatings = mapOf("Alex" to 8, "Sam" to 9),
                        isVotingActive = true,
                        isVoteStatusResolved = true,
                    ),
                    onSubmit = {},
                    onRatingChanged = { _, _ -> },
                )
            }
            render("tour_summary", 1000) {
                SummaryScreenContent(
                    state = SummaryViewState.empty().copy(
                        summaryEntries = listOf(
                            PlayerSummary("Alex", ratingCount = 24, averageRating = 8.7),
                            PlayerSummary("Sam", ratingCount = 18, averageRating = 8.2),
                            PlayerSummary("Jordan", ratingCount = 21, averageRating = 7.9),
                        ),
                        currentPotdWinner = PotdWinner("Alex", "preview", 5, 1792454400000L),
                    ),
                    currentPlayerName = "Alex",
                    onNavigateToPlayerDetails = {},
                    onRefresh = {},
                )
            }
            render("tour_calendar") {
                TeamCalendarScreenContent(
                    state = TeamCalendarScreenViewState(
                        currentUserId = "alex",
                        selectedDate = sampleEvent.date,
                        allEvents = listOf(sampleEvent),
                        selectedDayEvents = listOf(sampleEvent),
                        isCurrentUserHost = true,
                        isHostStatusResolved = true,
                        isLoading = false,
                    ),
                    today = LocalDate(2026, 10, 25),
                    onEvent = {},
                )
            }
            render("tour_club_stats") {
                ProClubStatsScreenContent(
                    club = ClubStatsPreviewData.club,
                    state = ClubStatsViewState.empty().copy(stats = ClubStatsPreviewData.stats),
                    lineupState = previewLineupState(),
                    onEvent = {},
                    onLineupEvent = {},
                    onOpponentSelected = {},
                )
            }
            render("tour_lineup", 1080) {
                LineupScreen(
                    state = previewLineupState().copy(isPublic = true, isEditable = false),
                    onEvent = {},
                )
            }
            render("tour_search", 1060) {
                ClubSearchScreenContent(
                    state = ClubSearchViewState(
                        recentClubs = ClubStatsPreviewData.clubs,
                        favoriteClubs = ClubStatsPreviewData.clubs.take(1),
                        summaries = ClubStatsPreviewData.clubs.associate { club ->
                            (club.platform.lowercase() to club.eaClubId) to
                                Result.success(
                                    ClubSearchSummary(
                                        ClubStatsPreviewData.stats.currentDivision,
                                        ClubStatsPreviewData.stats.bestDivision,
                                        ClubStatsPreviewData.stats.winRatePercent(),
                                    ),
                                )
                        },
                    ),
                    onEvent = {},
                    onClubSelected = {},
                )
            }
            render("preview-app-tour") { AppTourScreen(onFinishTour = {}) }
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    private fun render(
        name: String,
        height: Int = 1440,
        content: @Composable () -> Unit,
    ) {
        val scene = ImageComposeScene(width = 720, height = height, density = Density(2f)) {
            AppTheme(ProfileThemeColorMode.GREEN, false) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    content()
                }
            }
        }
        try {
            scene.render(0L).close()
            scene.render(1_000_000_000L).use { image ->
                assertEquals(720, image.width)
                assertEquals(height, image.height)
                System.getenv("UI_SCREENSHOTS_DIR")?.let { directory ->
                    val data = checkNotNull(image.encodeToData(EncodedImageFormat.PNG))
                    data.use {
                        File(directory).mkdirs()
                        File(directory, "$name.png").writeBytes(it.bytes)
                    }
                }
            }
        } finally {
            scene.close()
        }
    }
}
