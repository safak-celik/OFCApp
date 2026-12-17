package com.example.clubsrating.presentation.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.button_close
import clubsrating.composeapp.generated.resources.calendar_upcoming_title
import clubsrating.composeapp.generated.resources.home_join_poll_active
import clubsrating.composeapp.generated.resources.home_join_potd_active
import clubsrating.composeapp.generated.resources.home_last_performance
import clubsrating.composeapp.generated.resources.home_start_poll_host
import clubsrating.composeapp.generated.resources.home_start_potd_host
import clubsrating.composeapp.generated.resources.home_vote_missing
import clubsrating.composeapp.generated.resources.home_voting_actions
import clubsrating.composeapp.generated.resources.home_voting_actions_running
import clubsrating.composeapp.generated.resources.home_voting_actions_vote_missing
import clubsrating.composeapp.generated.resources.player_detail_assists
import clubsrating.composeapp.generated.resources.player_detail_goals
import clubsrating.composeapp.generated.resources.player_detail_pass_success_rate
import clubsrating.composeapp.generated.resources.player_detail_tackle_success_rate
import clubsrating.composeapp.generated.resources.player_ratings_ea_section_title
import clubsrating.composeapp.generated.resources.player_ratings_team_section_title
import com.example.clubsrating.analytics.AnalyticsInvitation
import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.AnalyticsParamKey
import com.example.clubsrating.analytics.AnalyticsParamValue
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.AnalyticsSource
import com.example.clubsrating.analytics.BannerAnalyticsEvent
import com.example.clubsrating.analytics.FeatureAnalyticsEvent
import com.example.clubsrating.analytics.PollAnalyticsEvent
import com.example.clubsrating.analytics.PotdAnalyticsEvent
import com.example.clubsrating.analytics.TrackInvitationVisibility
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.analytics.trackInvitation
import com.example.clubsrating.application.LocalFloatingBottomBarInset
import com.example.clubsrating.components.LineChart
import com.example.clubsrating.components.StatsCard
import com.example.clubsrating.components.StatsSectionHeader
import com.example.clubsrating.components.TwoPaneMinWidth
import com.example.clubsrating.components.TwoPaneRow
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.components.buttons.AppFloatingActionButton
import com.example.clubsrating.components.error.LocalAppErrorSheet
import com.example.clubsrating.components.error.ReportScreenError
import com.example.clubsrating.components.statsCardWidth
import com.example.clubsrating.components.tour.LocalTourTargets
import com.example.clubsrating.components.tour.TourTarget
import com.example.clubsrating.components.tour.tourTarget
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.dimensions.VerticalSpacerM
import com.example.clubsrating.dimensions.VerticalSpacerS
import com.example.clubsrating.dimensions.VerticalSpacerXS
import com.example.clubsrating.dimensions.VerticalSpacerXXS
import com.example.clubsrating.feature.clubstats.presentation.components.RecentMatchStatMetric
import com.example.clubsrating.feature.clubstats.presentation.components.RecentMatchStatsChart
import com.example.clubsrating.feature.poll.presentation.PollEvent
import com.example.clubsrating.feature.poll.presentation.PollViewModel
import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdViewModel
import com.example.clubsrating.presentation.home.components.TeamCalendarInvitationBanner
import com.example.clubsrating.presentation.previewPollState
import com.example.clubsrating.presentation.previewPotdState
import com.example.clubsrating.presentation.previewRatingEntries
import com.example.clubsrating.presentation.teamcalendar.CalendarEventUiModel
import com.example.clubsrating.presentation.teamcalendar.CalendarResponse
import com.example.clubsrating.presentation.teamcalendar.TeamCalendarPreviewData
import com.example.clubsrating.presentation.teamcalendar.components.AnsweredTeamCalendarEventCard
import com.example.clubsrating.utils.AppColors
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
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
    val votingState by remember(pollViewModel, potdViewModel) {
        derivedStateOf {
            homeVotingUiState(pollViewModel.state, potdViewModel.state)
        }
    }
    val state = viewModel.state
    val errorSheet = LocalAppErrorSheet.current
    ReportScreenError(
        key = "home",
        error = state.screenError,
        isLoading = state.isLoading,
        onRetry = { viewModel.onEvent(HomeScreenEvent.Refresh) },
    )
    val isLoadingWithoutContent = state.isLoading && !state.isRefreshing && state.chartEntries.isEmpty() && state.playerStats == null
    TrackInvitationVisibility(
        pendingCalendarEventCount > 0 && !isLoadingWithoutContent,
        AnalyticsInvitation.CALENDAR,
        AnalyticsSource.HOME,
        pendingCalendarEventCount,
    )

    LaunchedEffect(votingState.currentPollId, votingState.isPollVotingActive) {
        pollViewModel.onEvent(PollEvent.RefreshVoteStatus)
    }

    HomeScreenContent(
        state = state,
        votingState = votingState,
        onRefresh = {
            errorSheet.onUserRetry("home")
            viewModel.onEvent(HomeScreenEvent.Refresh)
            pollViewModel.onEvent(PollEvent.RefreshVoteStatus)
            pollViewModel.onEvent(PollEvent.RefreshHostStatus)
        },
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
        onUpcomingCalendarEventClick = {
            AnalyticsManager.logEvent(
                FeatureAnalyticsEvent.HOME_UPCOMING_CALENDAR_EVENT_CLICKED,
                mapOf(AnalyticsParamKey.SOURCE to AnalyticsSource.HOME.value),
            )
            onNavigateToTeamCalendar()
        },
        onMatchStatMetricSelected = { viewModel.onEvent(HomeScreenEvent.SelectMatchStatMetric(it)) },
        onPollClick = {
            val pollEvent =
                if (state.isHostUser && !votingState.isPollVotingActive) {
                    PollAnalyticsEvent.START_CTA_CLICKED
                } else {
                    PollAnalyticsEvent.JOIN_CTA_CLICKED
                }
            val role = if (state.isHostUser) AnalyticsParamValue.HOST else AnalyticsParamValue.PLAYER
            AnalyticsManager.logEvent(pollEvent, mapOf(AnalyticsParamKey.ROLE to role))
            if (state.isHostUser && !votingState.isPollVotingActive) {
                onNavigateToPollParticipantSelection()
            } else if (votingState.isPollVotingActive && votingState.hasUserVotedInPoll) {
                onNavigatePollVoteSubmittedWaiting()
            } else {
                onNavigateToPoll()
            }
        },
        onPotdClick = {
            val potdEvent =
                if (state.isHostUser && !votingState.isPotdVotingActive) {
                    PotdAnalyticsEvent.START_CTA_CLICKED
                } else {
                    PotdAnalyticsEvent.JOIN_CTA_CLICKED
                }
            val role = if (state.isHostUser) AnalyticsParamValue.HOST else AnalyticsParamValue.PLAYER
            AnalyticsManager.logEvent(potdEvent, mapOf(AnalyticsParamKey.ROLE to role))
            if (state.isHostUser && !votingState.isPotdVotingActive) {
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
    votingState: HomeVotingUiState = HomeVotingUiState(),
    onPollClick: () -> Unit,
    onPotdClick: () -> Unit,
    pendingCalendarEventCount: Int = 0,
    onCalendarClick: () -> Unit = {},
    onDismissCalendarInvitation: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    upcomingCalendarEvents: List<CalendarEventUiModel> = emptyList(),
    today: LocalDate = TeamCalendarPreviewData.today,
    onUpcomingCalendarEventClick: () -> Unit = {},
    onMatchStatMetricSelected: (RecentMatchStatMetric) -> Unit = {},
    onRefresh: () -> Unit = {},
) {
    val floatingBottomBarInset = LocalFloatingBottomBarInset.current
    val showPollAction = state.isHostUser || votingState.isPollVotingActive
    val showPotdAction = state.isHostUser || votingState.isPotdVotingActive
    val showVotingAction = showPollAction || showPotdAction
    val bottomInset = floatingBottomBarInset + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fabBottomPadding =
        (floatingBottomBarInset - DimensionsImplementation.spacing.spacingM).coerceAtLeast(0.dp)
    val fabSize = 56.dp
    var votingActionsExpanded by remember(showPollAction, showPotdAction) { mutableStateOf(false) }
    var lastPendingCalendarEventCount by remember { mutableIntStateOf(pendingCalendarEventCount) }
    if (pendingCalendarEventCount > 0) lastPendingCalendarEventCount = pendingCalendarEventCount
    val visibleUpcomingCalendarEvents = remember(upcomingCalendarEvents, today) {
        val tomorrow = today.plus(DatePeriod(days = 1))
        upcomingCalendarEvents.filter { it.date in today..tomorrow }
    }

    val pollActionText = stringResource(
        if (state.isHostUser && !votingState.isPollVotingActive) {
            Res.string.home_start_poll_host
        } else {
            Res.string.home_join_poll_active
        },
    )
    val potdActionText = stringResource(
        if (state.isHostUser && !votingState.isPotdVotingActive) {
            Res.string.home_start_potd_host
        } else {
            Res.string.home_join_potd_active
        },
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0f),
        floatingActionButton = {
            if (showVotingAction) {
                HomeVotingActions(
                    modifier = Modifier.padding(bottom = fabBottomPadding),
                    expanded = votingActionsExpanded,
                    votingState = votingState,
                    showPollAction = showPollAction,
                    showPotdAction = showPotdAction,
                    pollActionText = pollActionText,
                    potdActionText = potdActionText,
                    onToggleExpanded = { votingActionsExpanded = !votingActionsExpanded },
                    onPollClick = {
                        votingActionsExpanded = false
                        onPollClick()
                    },
                    onPotdClick = {
                        votingActionsExpanded = false
                        onPotdClick()
                    },
                )
            }
        },
    ) { padding ->
        if (state.isLoading && !state.isRefreshing && state.chartEntries.isEmpty() && state.playerStats == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AppColors.PrimaryColor)
            }
        } else {
            PullToRefreshBox(
                state = rememberPullToRefreshState(),
                isRefreshing = state.isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val contentPadding = PaddingValues(
                        top = DimensionsImplementation.spacing.spacingS,
                        bottom = if (showVotingAction) {
                            fabBottomPadding + fabSize + DimensionsImplementation.spacing.spacingL + padding.calculateBottomPadding()
                        } else {
                            bottomInset
                        },
                    )
                    // Without anything from the team there would be nothing to put into the first column.
                    val hasTeamContent = state.chartEntries.isNotEmpty() || visibleUpcomingCalendarEvents.isNotEmpty()
                    if (maxWidth >= TwoPaneMinWidth && hasTeamContent) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = contentPadding,
                            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
                        ) {
                            item(key = "calendar-invitation") {
                                AnimatedVisibility(visible = pendingCalendarEventCount > 0) {
                                    TeamCalendarInvitationBanner(lastPendingCalendarEventCount, onCalendarClick, onDismissCalendarInvitation)
                                }
                            }
                            item(key = "two-pane") {
                                TwoPaneRow(
                                    start = {
                                        if (visibleUpcomingCalendarEvents.isNotEmpty()) {
                                            Text(
                                                text = stringResource(Res.string.calendar_upcoming_title),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            visibleUpcomingCalendarEvents.forEach { event ->
                                                AnsweredTeamCalendarEventCard(
                                                    event = event,
                                                    response = CalendarResponse.ACCEPTED,
                                                    onClick = onUpcomingCalendarEventClick,
                                                    today = today,
                                                )
                                            }
                                        }
                                        Column { HomePerformance(state) }
                                    },
                                    end = {
                                        StatsSectionHeader(
                                            title = stringResource(Res.string.player_ratings_ea_section_title),
                                            icon = Icons.Filled.SportsSoccer,
                                        )
                                        RecentMatchStatsChart(
                                            state = state.recentMatchStats,
                                            onMetricSelected = onMatchStatMetricSelected,
                                        )
                                        HomePlayerStats(state.playerStats)
                                    },
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = contentPadding,
                            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
                        ) {
                            item(key = "calendar-invitation") {
                                AnimatedVisibility(
                                    visible = pendingCalendarEventCount > 0,
                                    enter = fadeIn(tween(300)) + expandVertically(tween(300), expandFrom = Alignment.Top),
                                    exit = slideOutVertically(tween(300)) { -it } + fadeOut(tween(300)) +
                                        shrinkVertically(tween(300), shrinkTowards = Alignment.Top),
                                ) {
                                    Column {
                                        TeamCalendarInvitationBanner(lastPendingCalendarEventCount, onCalendarClick, onDismissCalendarInvitation)
                                        VerticalSpacerXXS()
                                    }
                                }
                            }
                            if (visibleUpcomingCalendarEvents.isNotEmpty()) {
                                item(key = "home-calendar-upcoming-header") {
                                    Text(
                                        text = stringResource(Res.string.calendar_upcoming_title),
                                        style = MaterialTheme.typography.titleMedium,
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
                                    VerticalSpacerXXS()
                                }
                            }
                            item(key = "performance") {
                                HomePerformance(state)
                            }
                            item(key = "ea-section-header") {
                                Column {
                                    if (state.chartEntries.isNotEmpty()) {
                                        VerticalSpacerXS()
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        VerticalSpacerM()
                                    }
                                    StatsSectionHeader(
                                        title = stringResource(Res.string.player_ratings_ea_section_title),
                                        icon = Icons.Filled.SportsSoccer,
                                    )
                                }
                            }
                            item(key = "recent-match-stats") {
                                RecentMatchStatsChart(
                                    state = state.recentMatchStats,
                                    onMetricSelected = onMatchStatMetricSelected,
                                )
                            }
                            item(key = "player-stats") {
                                HomePlayerStats(state.playerStats)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomePerformance(state: HomeViewState) {
    if (state.chartEntries.isEmpty()) return
    StatsSectionHeader(
        title = stringResource(Res.string.player_ratings_team_section_title),
        icon = Icons.Rounded.HowToVote,
    )
    VerticalSpacerS()
    Text(
        text = stringResource(Res.string.home_last_performance),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    )
    VerticalSpacerXS()
    LineChart(
        entries = state.chartEntries,
        titleAndSelectorsAreVisible = false,
        enablePointInteraction = true,
    )
}

@Composable
private fun HomePlayerStats(stats: HomePlayerStatsUi?) {
    if (stats != null) {
        val titles = listOf(
            stringResource(Res.string.player_detail_goals),
            stringResource(Res.string.player_detail_assists),
            stringResource(Res.string.player_detail_pass_success_rate),
            stringResource(Res.string.player_detail_tackle_success_rate),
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
                    currentValue = stats.goals,
                    icon = { Text("⚽", fontSize = 18.sp) },
                )
            }
            item {
                StatsCard(
                    title = titles[1],
                    modifier = cardModifier,
                    currentValue = stats.assists,
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Handshake,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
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
                    currentValue = stats.passSuccessRate,
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.GpsFixed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                    },
                )
            }
            item {
                StatsCard(
                    title = titles[3],
                    modifier = cardModifier,
                    percentage = true,
                    currentValue = stats.tackleSuccessRate,
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.GpsFixed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                    },
                )
            }
        }
    }
    VerticalSpacerXS()
}

@Composable
private fun HomeVotingActions(
    modifier: Modifier,
    expanded: Boolean,
    votingState: HomeVotingUiState,
    showPollAction: Boolean,
    showPotdAction: Boolean,
    pollActionText: String,
    potdActionText: String,
    onToggleExpanded: () -> Unit,
    onPollClick: () -> Unit,
    onPotdClick: () -> Unit,
) {
    // The host tour points at the entries of this menu, so it is open while the tour does.
    val tourTargets = LocalTourTargets.current
    val tourTarget = tourTargets?.active
    val isOpen = expanded || tourTarget == TourTarget.VOTING_POLL_ACTION || tourTarget == TourTarget.VOTING_POTD_ACTION
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
    ) {
        AnimatedVisibility(
            visible = isOpen && showPollAction && showPotdAction,
            enter = fadeIn(tween(180)) + expandVertically(tween(180), expandFrom = Alignment.Bottom),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(140), shrinkTowards = Alignment.Bottom),
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
            ) {
                HomeVotingActionChip(
                    icon = Icons.Default.SportsSoccer,
                    text = potdActionText,
                    onClick = onPotdClick,
                    isVoteMissing = votingState.isPotdVoteMissing,
                    modifier = Modifier.tourTarget(TourTarget.VOTING_POTD_ACTION),
                )
                HomeVotingActionChip(
                    icon = Icons.Rounded.HowToVote,
                    text = pollActionText,
                    onClick = onPollClick,
                    isVoteMissing = votingState.isPollVoteMissing,
                    modifier = Modifier.tourTarget(TourTarget.VOTING_POLL_ACTION),
                )
            }
        }

        AppFloatingActionButton(
            modifier = Modifier.size(56.dp),
            highlighted = votingState.isVotingActive,
            pulsing = votingState.isVoteMissing && !isOpen && tourTargets?.isTourRunning != true,
            onClick = {
                when {
                    showPollAction && showPotdAction -> onToggleExpanded()
                    showPollAction -> onPollClick()
                    showPotdAction -> onPotdClick()
                }
            },
        ) {
            Icon(
                imageVector = if (isOpen) Icons.Rounded.Close else Icons.Rounded.HowToVote,
                contentDescription = stringResource(
                    when {
                        isOpen -> Res.string.button_close
                        votingState.isVoteMissing -> Res.string.home_voting_actions_vote_missing
                        votingState.isVotingActive -> Res.string.home_voting_actions_running
                        else -> Res.string.home_voting_actions
                    },
                ),
            )
        }
    }
}

@Composable
private fun HomeVotingActionChip(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    isVoteMissing: Boolean,
    modifier: Modifier = Modifier,
) {
    val style = appDesignStyle()
    val voteMissingDescription = stringResource(Res.string.home_vote_missing)
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { if (isVoteMissing) stateDescription = voteMissingDescription },
        shape = MaterialTheme.shapes.medium,
        color = style.homeVotingActionContainerColor,
        contentColor = style.homeVotingActionContentColor,
        border = style.homeVotingActionBorder,
        shadowElevation = 4.dp,
    ) {
        Row(
            modifier = Modifier
                .drawBehind { drawRect(style.glossBrush) }
                .padding(
                    horizontal = DimensionsImplementation.spacing.spacingM,
                    vertical = DimensionsImplementation.spacing.spacingS,
                ),
            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(text = text, style = MaterialTheme.typography.labelLarge)
            if (isVoteMissing) {
                Box(
                    Modifier
                        .size(DimensionsImplementation.spacing.spacingXXS)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                )
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun HomeScreenPreview() {
    AppPreview {
        HomeScreenContent(
            state = HomeViewState.empty("Alex").copy(
                isLoading = false,
                isHostUser = true,
                playerStats = HomePlayerStatsUi(24, 18, 86),
                chartEntries = previewRatingEntries(),
            ),
            votingState = previewHomeVotingUiState(),
            onPollClick = {},
            onPotdClick = {},
            pendingCalendarEventCount = 3,
        )
    }
}

@ScreenPreviews
@Composable
private fun HomePlayerScreenPreview() {
    AppPreview {
        HomeScreenContent(
            state = HomeViewState.empty("Alex").copy(isLoading = false, chartEntries = previewRatingEntries()),
            votingState = previewHomeVotingUiState(),
            onPollClick = {},
            onPotdClick = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun HomeLoadingScreenPreview() {
    AppPreview {
        HomeScreenContent(
            state = HomeViewState.empty(),
            votingState = previewHomeVotingUiState(),
            onPollClick = {},
            onPotdClick = {},
        )
    }
}

private fun previewHomeVotingUiState(): HomeVotingUiState = homeVotingUiState(previewPollState(), previewPotdState())
