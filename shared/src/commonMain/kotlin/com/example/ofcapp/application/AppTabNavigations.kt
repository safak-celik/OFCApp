package com.example.ofcapp.application

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.config.ClubCatalog
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.feature.clubstats.presentation.ClubStatsViewModel
import com.example.ofcapp.feature.clubstats.presentation.ProClubStatsScreen
import com.example.ofcapp.feature.clubstats.presentation.details.ClubDetailsScreen
import com.example.ofcapp.feature.clubstats.presentation.details.ClubDetailsViewModel
import com.example.ofcapp.feature.clubstats.presentation.search.ClubSearchEvent
import com.example.ofcapp.feature.clubstats.presentation.search.ClubSearchScreen
import com.example.ofcapp.feature.clubstats.presentation.search.ClubSearchViewModel
import com.example.ofcapp.feature.poll.presentation.PollEvent.EndPollAsHost
import com.example.ofcapp.feature.poll.presentation.PollEvent.RefreshVoteStatus
import com.example.ofcapp.feature.poll.presentation.PollParticipantSelectionScreen
import com.example.ofcapp.feature.poll.presentation.PollScreen
import com.example.ofcapp.feature.poll.presentation.PollViewModel
import com.example.ofcapp.feature.poll.presentation.PollVoteSubmittedWaitingScreen
import com.example.ofcapp.feature.poll.presentation.playeroftheday.PotdParticipantSelectionScreen
import com.example.ofcapp.feature.poll.presentation.playeroftheday.PotdScreen
import com.example.ofcapp.feature.poll.presentation.playeroftheday.PotdViewModel
import com.example.ofcapp.feature.poll.presentation.playeroftheday.PotdVoteScreen
import com.example.ofcapp.presentation.feedback.AnimatedFeedbackScreen
import com.example.ofcapp.presentation.feedback.FeedbackScreenViewModel
import com.example.ofcapp.presentation.home.HomeScreen
import com.example.ofcapp.presentation.home.HomeViewModel
import com.example.ofcapp.presentation.lineup.LineupViewModel
import com.example.ofcapp.presentation.login.LoginEvent
import com.example.ofcapp.presentation.login.LoginViewModel
import com.example.ofcapp.presentation.onboarding.googleanalytics.PrivacyConsentEvent.AcceptAnalytics
import com.example.ofcapp.presentation.onboarding.googleanalytics.PrivacyConsentEvent.DeclineAnalytics
import com.example.ofcapp.presentation.onboarding.googleanalytics.PrivacyConsentViewModel
import com.example.ofcapp.presentation.settings.ExperimentalSettingsScreen
import com.example.ofcapp.presentation.settings.SettingsScreen
import com.example.ofcapp.presentation.settings.SettingsScreenEvent
import com.example.ofcapp.presentation.settings.SettingsScreenViewModel
import com.example.ofcapp.presentation.settings.hostpasswordoverview.HostPasswordOverviewScreen
import com.example.ofcapp.presentation.settings.hostpasswordoverview.HostPasswordOverviewViewModel
import com.example.ofcapp.presentation.summary.SummaryScreen
import com.example.ofcapp.presentation.summary.SummaryViewModel
import com.example.ofcapp.presentation.summary.details.PlayerRatingsDetailScreen
import com.example.ofcapp.presentation.summary.details.PlayerRatingsDetailViewModel
import com.example.ofcapp.presentation.survey.SurveyScreen
import com.example.ofcapp.presentation.survey.SurveyScreenViewModel
import com.example.ofcapp.presentation.teamcalendar.CalendarEventUiModel
import com.example.ofcapp.presentation.teamcalendar.TeamCalendarScreen
import com.example.ofcapp.presentation.teamcalendar.TeamCalendarScreenViewModel
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.appScreenTransition
import com.example.ofcapp.utils.rememberKoinGet
import kotlinx.datetime.LocalDate
import org.koin.compose.getKoin
import org.koin.core.parameter.parametersOf

@Composable
fun HomeTabNavigation(
    backStack: NavBackStack<NavKey>,
    loginViewModel: LoginViewModel,
    pollViewModel: PollViewModel,
    potdViewModel: PotdViewModel,
    settingsScreenViewModel: SettingsScreenViewModel,
    privacyConsentViewModel: PrivacyConsentViewModel,
    onNavigateToSummary: () -> Unit,
    rootPadding: PaddingValues,
    pendingCalendarEventCount: Int,
    upcomingCalendarEvents: List<CalendarEventUiModel>,
    today: LocalDate,
    onNavigateToTeamCalendar: () -> Unit,
    onDismissCalendarInvitation: () -> Unit,
) {
    val loginState = loginViewModel.state
    val profileSettingsState = settingsScreenViewModel.state
    val privacyConsentState = privacyConsentViewModel.state
    var feedbackClosing by remember { mutableStateOf(false) }

    val decorators =
        listOf<NavEntryDecorator<NavKey>>(
            rememberSaveableStateHolderNavEntryDecorator(),
        )

    val entryProvider =
        entryProvider<NavKey> {
            entry<HomeScreenRoute> {
                val status = pollViewModel.state.votingStatus

                val homeViewModel: HomeViewModel = rememberKoinGet(loginState.selectedPlayer)
                HomeScreen(
                    onNavigateToPoll = {
                        when {
                            status.isVotingActive && !status.hasUserVoted -> {
                                backStack.add(SurveyScreenRoute)
                            }
                            status.hasUserVoted -> {
                                backStack.add(PollVoteSubmittedWaitingScreenRoute)
                            }
                            else -> {
                                backStack.add(PollScreenRoute)
                            }
                        }
                    },
                    onNavigateToPollParticipantSelection = { backStack.add(PollParticipantSelectionRoute) },
                    onNavigateToPotd = { backStack.add(PotdScreenRoute) },
                    onNavigateToPotdParticipantSelection = { backStack.add(PotdParticipantSelectionRoute) },
                    pollViewModel = pollViewModel,
                    potdViewModel = potdViewModel,
                    viewModel = homeViewModel,
                    onNavigatePollVoteSubmittedWaiting = { backStack.add(PollVoteSubmittedWaitingScreenRoute) },
                    pendingCalendarEventCount = pendingCalendarEventCount,
                    upcomingCalendarEvents = upcomingCalendarEvents,
                    today = today,
                    onNavigateToTeamCalendar = onNavigateToTeamCalendar,
                    onDismissCalendarInvitation = onDismissCalendarInvitation,
                )
            }
            entry<PollVoteSubmittedWaitingScreenRoute> {
                PollVoteSubmittedWaitingScreen(
                    onCancelVoting = { pollViewModel.onEvent(EndPollAsHost) },
                    onNavigationToSummaryClick = { onNavigateToSummary() },
                    isVotingActive = pollViewModel.state.votingStatus.isVotingActive,
                    isHostUser = pollViewModel.state.isCurrentUserHost,
                )
            }

            entry<TeamCalenderScreenRoute> {
                val teamCalendarViewModel: TeamCalendarScreenViewModel = rememberKoinGet()
                TeamCalendarScreen(viewModel = teamCalendarViewModel)
            }

            entry<PollScreenRoute> {
                PollScreen(
                    onNavigateToSurveyScreen = {
                        backStack.add(SurveyScreenRoute)
                        backStack.removeLastOrNull()
                    },
                    viewModel = pollViewModel,
                )
            }

            entry<PollParticipantSelectionRoute> {
                PollParticipantSelectionScreen(
                    onPollStarted = {
                        backStack.removeLastOrNull()
                        backStack.add(SurveyScreenRoute)
                    },
                    viewModel = pollViewModel,
                )
            }

            entry<SurveyScreenRoute> {
                val surveyViewModel: SurveyScreenViewModel = rememberKoinGet()
                SurveyScreen(
                    onSubmitVoting = {
                        pollViewModel.onEvent(RefreshVoteStatus)
                        backStack.clear()
                        backStack.add(HomeScreenRoute)
                        onNavigateToSummary()
                    },
                    viewModel = surveyViewModel,
                )
            }

            entry<PotdScreenRoute> {
                PotdScreen(
                    onNavigateToVoteScreen = { backStack.add(PotdVoteRoute) },
                    viewModel = potdViewModel,
                )
            }

            entry<PotdParticipantSelectionRoute> {
                PotdParticipantSelectionScreen(
                    onPotdStarted = { backStack.add(PotdVoteRoute) },
                    viewModel = potdViewModel,
                )
            }

            entry<PotdVoteRoute> {
                PotdVoteScreen(
                    onNavigateToSummaryScreen = {
                        backStack.clear()
                        backStack.add(HomeScreenRoute)
                    },
                    viewModel = potdViewModel,
                )
            }
            entry<ProfileRoute> {
                val isCurrentUserHost =
                    loginState.selectedPlayer.isNotBlank() &&
                        loginState.selectedClubKey.isNotBlank() &&
                        PlayerDirectory.isHost(loginState.selectedPlayer, loginState.selectedClubKey)
                SettingsScreen(
                    isAnalyticsEnabled = privacyConsentState.isAnalyticsEnabled,
                    isCurrentUserHost = isCurrentUserHost,
                    selectedThemeMode = profileSettingsState.themeMode,
                    selectedThemeColorMode = profileSettingsState.themeColorMode,
                    onNavigateToExperimental = { backStack.add(ExperimentalSettingsRoute) },
                    onAnalyticsChanged = { enabled ->
                        privacyConsentViewModel.onEvent(
                            if (enabled) {
                                AcceptAnalytics
                            } else {
                                DeclineAnalytics
                            },
                        )
                    },
                    onThemeModeChanged = { mode ->
                        settingsScreenViewModel.onEvent(SettingsScreenEvent.SetThemeMode(mode))
                    },
                    onThemeColorModeChanged = { mode ->
                        settingsScreenViewModel.onEvent(SettingsScreenEvent.SetThemeColorMode(mode))
                    },
                    onNavigateToHostPasswordOverview = { backStack.add(HostPasswordOverviewRoute) },
                    onNavigateToFeedback = { backStack.add(FeedbackRoute) },
                    onLogout = { loginViewModel.onEvent(LoginEvent.Logout) },
                )
            }
            entry<ExperimentalSettingsRoute> {
                ExperimentalSettingsScreen(
                    isLiquidGlassEnabled = profileSettingsState.isLiquidGlassEnabled,
                    onLiquidGlassEnabledChanged = { enabled ->
                        settingsScreenViewModel.onEvent(SettingsScreenEvent.SetLiquidGlassEnabled(enabled))
                    },
                )
            }
            entry<FeedbackRoute> {
                val feedbackViewModel: FeedbackScreenViewModel = rememberKoinGet()
                val visibility = remember { MutableTransitionState(false).apply { targetState = true } }
                if (feedbackClosing) visibility.targetState = false
                LaunchedEffect(feedbackClosing, visibility.isIdle, visibility.currentState) {
                    if (feedbackClosing && visibility.isIdle && !visibility.currentState) {
                        if (backStack.lastOrNull() == FeedbackRoute) backStack.removeLastOrNull()
                        feedbackClosing = false
                    }
                }
                AnimatedFeedbackScreen(
                    visibleState = visibility,
                    viewModel = feedbackViewModel,
                    onDismiss = { feedbackClosing = true },
                    onSubmitted = { feedbackClosing = true },
                )
            }
            entry<HostPasswordOverviewRoute> {
                val hostPasswordOverviewViewModel: HostPasswordOverviewViewModel = rememberKoinGet(
                    LoginSessionStore.currentClubKey,
                )
                HostPasswordOverviewScreen(
                    viewModel = hostPasswordOverviewViewModel,
                )
            }
        }

    val entries = rememberDecoratedNavEntries(backStack, decorators, entryProvider)

    val navigationContent: @Composable () -> Unit = {
        NavDisplay(
            entries = entries,
            modifier = Modifier.fillMaxSize(),
            onBack = {
                if (backStack.lastOrNull() == FeedbackRoute) {
                    feedbackClosing = true
                } else {
                    backStack.removeLastOrNull()
                }
            },
            transitionSpec = { appScreenTransition() },
            popTransitionSpec = { appScreenTransition(forward = false) },
            predictivePopTransitionSpec = { _ -> appScreenTransition(forward = false) },
        )
    }
    if (backStack.lastOrNull() == FeedbackRoute) {
        navigationContent()
    } else {
        AppScreenContainer(modifier = Modifier.padding(rootPadding)) {
            navigationContent()
        }
    }
}

@Composable
fun SummaryTabNavigation(
    backStack: NavBackStack<NavKey>,
    loginViewModel: LoginViewModel,
    rootPadding: PaddingValues,
    onPlayerDetailTopBarTrendChanged: (PlayerDetailTopBarTrendUi?) -> Unit,
) {
    val loginState = loginViewModel.state

    val decorators =
        listOf<NavEntryDecorator<NavKey>>(
            rememberSaveableStateHolderNavEntryDecorator(),
        )

    val entryProvider =
        entryProvider<NavKey> {
            entry<SummaryScreenRoute> {
                val summaryViewModel: SummaryViewModel = rememberKoinGet()
                SummaryScreen(
                    currentPlayerName = loginState.selectedPlayer,
                    onNavigateToPlayerDetails = { playerName ->
                        backStack.add(PlayerRatingsDetailRoute(playerName))
                    },
                    viewModel = summaryViewModel,
                )
            }

            entry<PlayerRatingsDetailRoute> { route ->
                val detailViewModel: PlayerRatingsDetailViewModel = rememberKoinGet(route.playerName)
                val detailState = detailViewModel.state

                DisposableEffect(Unit) {
                    onDispose {
                        onPlayerDetailTopBarTrendChanged(null)
                    }
                }

                LaunchedEffect(
                    detailState.isLoading,
                    detailState.monthGroups,
                    detailState.statistics.averageRatingOverall,
                    detailState.statistics.trend,
                ) {
                    if (detailState.isLoading && detailState.monthGroups.isEmpty()) {
                        onPlayerDetailTopBarTrendChanged(null)
                        return@LaunchedEffect
                    }

                    if (detailState.monthGroups.isEmpty()) {
                        onPlayerDetailTopBarTrendChanged(null)
                        return@LaunchedEffect
                    }

                    val valueColor =
                        when {
                            detailState.statistics.averageRatingOverall >= 8.0 -> AppColors.PrimaryColor
                            detailState.statistics.averageRatingOverall >= 5.0 -> AppColors.WarningColor
                            else -> AppColors.ErrorColor
                        }

                    onPlayerDetailTopBarTrendChanged(
                        PlayerDetailTopBarTrendUi(
                            value = detailViewModel.formatAverageLabel(detailState.statistics.averageRatingOverall),
                            valueColor = valueColor,
                            trend = detailState.statistics.trend,
                        ),
                    )
                }

                PlayerRatingsDetailScreen(
                    viewModel = detailViewModel,
                )
            }
        }

    val entries = rememberDecoratedNavEntries(backStack, decorators, entryProvider)

    AppScreenContainer(modifier = Modifier.padding(rootPadding)) {
        NavDisplay(
            entries = entries,
            modifier = Modifier.fillMaxSize(),
            onBack = { backStack.removeLastOrNull() },
            transitionSpec = { appScreenTransition() },
            popTransitionSpec = { appScreenTransition(forward = false) },
            predictivePopTransitionSpec = { _ -> appScreenTransition(forward = false) },
        )
    }
}

@Composable
fun ClubStatsTabNavigation(
    backStack: NavBackStack<NavKey>,
    rootPadding: PaddingValues,
) {
    val searchViewModel: ClubSearchViewModel = rememberKoinGet()
    DisposableEffect(searchViewModel) {
        onDispose { searchViewModel.cancelRequests() }
    }
    fun navigateToClub(
        club: ClubDefinition,
        from: NavKey,
    ) {
        if (backStack.lastOrNull() == from) {
            searchViewModel.onEvent(ClubSearchEvent.ViewClub(club))
            backStack.add(ClubDetailsRoute(club.eaClubId, club.platform, club.displayName))
        }
    }
    val decorators =
        listOf<NavEntryDecorator<NavKey>>(
            rememberSaveableStateHolderNavEntryDecorator(),
        )

    val entryProvider =
        entryProvider<NavKey> {
            entry<ClubStatsRoute> {
                val clubStatsViewModel: ClubStatsViewModel = rememberKoinGet()
                val lineupViewModel: LineupViewModel = rememberKoinGet()
                ProClubStatsScreen(
                    viewModel = clubStatsViewModel,
                    lineupViewModel = lineupViewModel,
                    onOpponentSelected = { navigateToClub(it, ClubStatsRoute) },
                )
            }
            entry<ClubSearchRoute> {
                ClubSearchScreen(
                    viewModel = searchViewModel,
                    onClubSelected = { navigateToClub(it, ClubSearchRoute) },
                )
            }
            entry<ClubDetailsRoute> { route ->
                val koin = getKoin()
                val viewModel = remember(route) {
                    val searchedClub = ClubDefinition(
                        key = ClubDefinition.eaSearchKey(route.platform, route.clubId),
                        eaClubId = route.clubId,
                        platform = route.platform,
                        displayName = route.displayName,
                    )
                    val club = ClubCatalog.all.firstOrNull {
                        it.eaClubId == route.clubId && it.platform.equals(route.platform, ignoreCase = true)
                    } ?: searchedClub
                    koin.get<ClubDetailsViewModel> { parametersOf(club) }
                }
                DisposableEffect(viewModel) {
                    onDispose { viewModel.cancelRequests() }
                }
                ClubDetailsScreen(viewModel)
            }
        }

    val entries = rememberDecoratedNavEntries(backStack, decorators, entryProvider)

    AppScreenContainer(modifier = Modifier.padding(rootPadding)) {
        NavDisplay(
            entries = entries,
            modifier = Modifier.fillMaxSize(),
            onBack = { backStack.removeLastOrNull() },
            transitionSpec = { appScreenTransition() },
            popTransitionSpec = { appScreenTransition(forward = false) },
            predictivePopTransitionSpec = { _ -> appScreenTransition(forward = false) },
        )
    }
}

@Composable
fun TeamCalenderTabNavigation(
    backStack: NavBackStack<NavKey>,
    rootPadding: PaddingValues,
    teamCalendarViewModel: TeamCalendarScreenViewModel,
) {
    val decorators =
        listOf<NavEntryDecorator<NavKey>>(
            rememberSaveableStateHolderNavEntryDecorator(),
        )

    val entryProvider =
        entryProvider<NavKey> {
            entry<TeamCalenderScreenRoute> {
                TeamCalendarScreen(viewModel = teamCalendarViewModel)
            }
        }

    val entries = rememberDecoratedNavEntries(backStack, decorators, entryProvider)

    AppScreenContainer(modifier = Modifier.padding(rootPadding)) {
        NavDisplay(
            entries = entries,
            modifier = Modifier.fillMaxSize(),
            onBack = {
                if (backStack.size > 1) backStack.removeLastOrNull()
            },
            transitionSpec = { appScreenTransition() },
            popTransitionSpec = { appScreenTransition(forward = false) },
            predictivePopTransitionSpec = { _ -> appScreenTransition(forward = false) },
        )
    }
}
