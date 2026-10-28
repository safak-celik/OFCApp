package com.example.ofcapp.presentation.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ofcapp.analytics.AnalyticsInvitation
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.AnalyticsParamKey
import com.example.ofcapp.analytics.AnalyticsParamValue
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.AnalyticsSource
import com.example.ofcapp.analytics.BannerAnalyticsEvent
import com.example.ofcapp.analytics.PollAnalyticsEvent
import com.example.ofcapp.analytics.PotdAnalyticsEvent
import com.example.ofcapp.analytics.TrackInvitationVisibility
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.analytics.trackInvitation
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.components.StatsCard
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.statsCardWidth
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PollEvent
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.firebase.PollViewState
import com.example.ofcapp.firebase.PotdViewModel
import com.example.ofcapp.firebase.PotdViewState
import com.example.ofcapp.presentation.home.components.TeamCalendarInvitationBanner
import com.example.ofcapp.presentation.previewPollState
import com.example.ofcapp.presentation.previewPotdState
import com.example.ofcapp.presentation.previewRatingEntries
import com.example.ofcapp.presentation.summary.components.PollAverageLineChart
import com.example.ofcapp.presentation.teamcalendar.CalendarEventUiModel
import com.example.ofcapp.presentation.teamcalendar.CalendarResponse
import com.example.ofcapp.presentation.teamcalendar.TeamCalendarPreviewData
import com.example.ofcapp.presentation.teamcalendar.components.AnsweredTeamCalendarEventCard
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ScreenPreviews
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.calendar_upcoming_title
import ofcapp.composeapp.generated.resources.home_join_poll_active
import ofcapp.composeapp.generated.resources.home_join_potd_active
import ofcapp.composeapp.generated.resources.home_last_performance
import ofcapp.composeapp.generated.resources.home_start_poll_host
import ofcapp.composeapp.generated.resources.home_start_potd_host
import ofcapp.composeapp.generated.resources.player_detail_assists
import ofcapp.composeapp.generated.resources.player_detail_goals
import ofcapp.composeapp.generated.resources.player_detail_pass_success_rate
import org.jetbrains.compose.resources.stringResource

@Composable
fun HomeScreen(
    onNavigateToPoll: () -> Unit,
    onNavigateToPollParticipantSelection: () -> Unit,
    onNavigateToPotd: () -> Unit,
    onNavigateToPotdParticipantSelection: () -> Unit,
    onNavigatePollVoteSubmittedWaiting: () -> Unit,
    pollViewModel: PollViewModel,
    potdViewModel: PotdViewModel,
    viewModel: HomeViewModel,
    pendingCalendarEventCount: Int,
    upcomingCalendarEvents: List<CalendarEventUiModel>,
    today: LocalDate,
    onNavigateToTeamCalendar: () -> Unit,
    onDismissCalendarInvitation: () -> Unit,
) {
    TrackScreenView(AnalyticsScreen.HOME)
    val pollState = pollViewModel.state
    val potdState = potdViewModel.state
    val state = viewModel.state
    val isLoadingWithoutContent = state.isLoading && state.chartEntries.isEmpty() && state.playerStats == null
    TrackInvitationVisibility(
        pendingCalendarEventCount > 0 && !isLoadingWithoutContent,
        AnalyticsInvitation.CALENDAR,
        AnalyticsSource.HOME,
        pendingCalendarEventCount,
    )

    LaunchedEffect(pollState.currentPollId, pollState.votingStatus.isVotingActive) {
        pollViewModel.onEvent(PollEvent.RefreshVoteStatus)
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            viewModel.onEvent(HomeScreenEvent.ConsumeErrorMessage)
        }
    }

    HomeScreenContent(
        state = state,
        pollState = pollState,
        potdState = potdState,
        pendingCalendarEventCount = pendingCalendarEventCount,
        upcomingCalendarEvents = upcomingCalendarEvents,
        today = today,
        onCalendarClick = {
            trackInvitation(BannerAnalyticsEvent.JOIN_CLICKED, AnalyticsInvitation.CALENDAR, AnalyticsSource.HOME, pendingCalendarEventCount)
            onNavigateToTeamCalendar()
        },
        onDismissCalendarInvitation = {
            trackInvitation(BannerAnalyticsEvent.DISMISSED, AnalyticsInvitation.CALENDAR, AnalyticsSource.HOME, pendingCalendarEventCount)
            onDismissCalendarInvitation()
        },
        onUpcomingCalendarEventClick = onNavigateToTeamCalendar,
        onPollClick = {
            val pollEvent =
                if (state.isHostUser && !pollState.votingStatus.isVotingActive) {
                    PollAnalyticsEvent.START_CTA_CLICKED
                } else {
                    PollAnalyticsEvent.JOIN_CTA_CLICKED
                }
            val role = if (state.isHostUser) AnalyticsParamValue.HOST else AnalyticsParamValue.PLAYER
            AnalyticsManager.logEvent(pollEvent, mapOf(AnalyticsParamKey.ROLE to role))
            if (state.isHostUser && !pollState.votingStatus.isVotingActive) {
                onNavigateToPollParticipantSelection()
            } else if (pollState.votingStatus.isVotingActive && pollState.votingStatus.hasUserVoted) {
                onNavigatePollVoteSubmittedWaiting()
            } else {
                onNavigateToPoll()
            }
        },
        onPotdClick = {
            val potdEvent =
                if (state.isHostUser && !potdState.isVotingActive) {
                    PotdAnalyticsEvent.START_CTA_CLICKED
                } else {
                    PotdAnalyticsEvent.JOIN_CTA_CLICKED
                }
            val role = if (state.isHostUser) AnalyticsParamValue.HOST else AnalyticsParamValue.PLAYER
            AnalyticsManager.logEvent(potdEvent, mapOf(AnalyticsParamKey.ROLE to role))
            if (state.isHostUser && !potdState.isVotingActive) {
                onNavigateToPotdParticipantSelection()
            } else {
                onNavigateToPotd()
            }
        },
    )
}

@Composable
internal fun HomeScreenContent(
    state: HomeViewState,
    pollState: PollViewState,
    potdState: PotdViewState,
    onPollClick: () -> Unit,
    onPotdClick: () -> Unit,
    pendingCalendarEventCount: Int = 0,
    onCalendarClick: () -> Unit = {},
    onDismissCalendarInvitation: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    upcomingCalendarEvents: List<CalendarEventUiModel> = emptyList(),
    today: LocalDate = TeamCalendarPreviewData.today,
    onUpcomingCalendarEventClick: () -> Unit = {},
) {
    val floatingBottomBarInset = LocalFloatingBottomBarInset.current
    if (state.isLoading && state.chartEntries.isEmpty() && state.playerStats == null) {
        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AppColors.PrimaryColor)
            }
        }
        return
    }

    var lastPendingCalendarEventCount by remember { mutableIntStateOf(pendingCalendarEventCount) }
    if (pendingCalendarEventCount > 0) lastPendingCalendarEventCount = pendingCalendarEventCount
    val visibleUpcomingCalendarEvents = remember(upcomingCalendarEvents, today) {
        val tomorrow = today.plus(DatePeriod(days = 1))
        upcomingCalendarEvents.filter { it.date in today..tomorrow }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            bottom = floatingBottomBarInset,
        ),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
    ) {
        item(key = "calendar-invitation") {
            AnimatedVisibility(
                visible = pendingCalendarEventCount > 0,
                enter = fadeIn(tween(300)) + expandVertically(tween(300), expandFrom = Alignment.Top),
                exit = slideOutVertically(tween(300)) { -it } + fadeOut(tween(300)) +
                    shrinkVertically(tween(300), shrinkTowards = Alignment.Top),
            ) {
                Column(modifier = Modifier) {
                    TeamCalendarInvitationBanner(lastPendingCalendarEventCount, onCalendarClick, onDismissCalendarInvitation)
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                }
            }
        }
        if (visibleUpcomingCalendarEvents.isNotEmpty()) {
            item(key = "home-calendar-upcoming-header") {
                Text(
                    text = stringResource(Res.string.calendar_upcoming_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(
                items = visibleUpcomingCalendarEvents,
                key = { "home-calendar-event-${it.id}" },
            ) { event ->
                AnsweredTeamCalendarEventCard(
                    event = event,
                    response = CalendarResponse.ACCEPTED,
                    onClick = onUpcomingCalendarEventClick,
                    today = today,
                )
                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
            }
        }
        item(key = "performance") {
            if (state.chartEntries.isNotEmpty()) {
                Text(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    text = stringResource(Res.string.home_last_performance),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
                PollAverageLineChart(
                    entries = state.chartEntries,
                    titleAndSelectorsAreVisible = false,
                )
            }
        }
        item(key = "player-stats") {
            if (state.playerStats != null) {
                val titles = listOf(
                    stringResource(Res.string.player_detail_goals),
                    stringResource(Res.string.player_detail_assists),
                    stringResource(Res.string.player_detail_pass_success_rate),
                )
                val cardModifier = Modifier.width(statsCardWidth(titles))
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS, Alignment.CenterHorizontally),
                ) {
                    item {
                        StatsCard(
                            title = titles[0],
                            modifier = cardModifier,
                            currentValue = state.playerStats.goals,
                            icon = { Text("⚽", fontSize = 18.sp) },
                        )
                    }
                    item(key = "voting-actions") {
                        StatsCard(
                            title = titles[1],
                            modifier = cardModifier,
                            currentValue = state.playerStats.assists,
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.Handshake, // Dein Vector-Icon
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary, // Optional: Icon in deiner App-Farbe einfärben
                                    modifier = Modifier.size(24.dp),
                                )
                            },
                        )
                    }
                    item {
                        StatsCard(
                            title = titles[2],
                            modifier = cardModifier,
                            percentage = true,
                            currentValue = state.playerStats.passSuccessRate,
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.GpsFixed,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary, // Optional: Icon in deiner App-Farbe einfärben
                                    modifier = Modifier.size(24.dp),
                                )
                            },
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
        }
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
            ) {
                AnimatedVisibility(
                    visible = state.isHostUser || pollState.votingStatus.isVotingActive,
                    enter = fadeIn(tween(300)) + expandVertically(tween(300)),
                    exit = fadeOut(tween(300)) + shrinkVertically(tween(300)),
                ) {
                    PrimaryButton(
                        text =
                        if (state.isHostUser && !pollState.votingStatus.isVotingActive) {
                            stringResource(Res.string.home_start_poll_host)
                        } else {
                            stringResource(Res.string.home_join_poll_active)
                        },
                        onClick = onPollClick,
                        enabled = state.isHostUser || pollState.votingStatus.isVotingActive,
                    )
                }
                AnimatedVisibility(
                    visible = state.isHostUser || potdState.isVotingActive,
                    enter = fadeIn(tween(300)) + expandVertically(tween(300)),
                    exit = fadeOut(tween(300)) + shrinkVertically(tween(300)),
                ) {
                    PrimaryButton(
                        text =
                        if (state.isHostUser && !potdState.isVotingActive) {
                            stringResource(Res.string.home_start_potd_host)
                        } else {
                            stringResource(Res.string.home_join_potd_active)
                        },
                        onClick = onPotdClick,
                        enabled = state.isHostUser || potdState.isVotingActive,
                    )
                }
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun HomeScreenPreview() {
    AppPreview {
        HomeScreenContent(
            HomeViewState.empty("Alex").copy(
                isLoading = false,
                isHostUser = true,
                playerStats = HomePlayerStatsUi(24, 18, 86),
                chartEntries = previewRatingEntries(),
            ),
            previewPollState(),
            previewPotdState(),
            {},
            {},
            pendingCalendarEventCount = 3,
        )
    }
}

@ScreenPreviews
@Composable
private fun HomePlayerScreenPreview() {
    AppPreview {
        HomeScreenContent(
            HomeViewState.empty("Alex").copy(isLoading = false, chartEntries = previewRatingEntries()),
            previewPollState(),
            previewPotdState(),
            {},
            {},
        )
    }
}

@ScreenPreviews
@Composable
private fun HomeLoadingScreenPreview() {
    AppPreview { HomeScreenContent(HomeViewState.empty(), previewPollState(), previewPotdState(), {}, {}) }
}
