package com.example.ofcapp.application

import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.ofcapp.firebase.PollEvent.RefreshVoteStatus
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.firebase.PotdViewModel
import com.example.ofcapp.screens.availability.AvailabilityAction
import com.example.ofcapp.screens.availability.AvailabilityActionState
import com.example.ofcapp.screens.availability.AvailabilityEvent
import com.example.ofcapp.screens.availability.AvailabilityScreen
import com.example.ofcapp.screens.availability.AvailabilityViewModel
import com.example.ofcapp.screens.availability.screens.DatePickerScreen
import com.example.ofcapp.screens.availability.screens.SummaryScreenVoting
import com.example.ofcapp.screens.availability.screens.TimepickerScreen
import com.example.ofcapp.screens.availability.teamcalendar.TeamCalendarScreen
import com.example.ofcapp.screens.availability.teamcalendar.TeamCalendarScreenViewModel
import com.example.ofcapp.screens.clubstats.ClubStatsViewModel
import com.example.ofcapp.screens.clubstats.ProClubStatsScreen
import com.example.ofcapp.screens.clubstats.details.ClubPlayerDetailScreen
import com.example.ofcapp.screens.clubstats.details.PlayerDetailViewModel
import com.example.ofcapp.screens.home.HomeScreen
import com.example.ofcapp.screens.home.HomeViewModel
import com.example.ofcapp.screens.login.LoginEvent
import com.example.ofcapp.screens.login.LoginViewModel
import com.example.ofcapp.screens.onboarding.googleanalytics.PrivacyConsentEvent.AcceptAnalytics
import com.example.ofcapp.screens.onboarding.googleanalytics.PrivacyConsentEvent.DeclineAnalytics
import com.example.ofcapp.screens.onboarding.googleanalytics.PrivacyConsentViewModel
import com.example.ofcapp.screens.poll.PollParticipantSelectionScreen
import com.example.ofcapp.screens.poll.PollScreen
import com.example.ofcapp.screens.poll.PollVoteSubmittedWaitingScreen
import com.example.ofcapp.screens.poll.playeroftheday.PotdParticipantSelectionScreen
import com.example.ofcapp.screens.poll.playeroftheday.PotdScreen
import com.example.ofcapp.screens.poll.playeroftheday.PotdVoteScreen
import com.example.ofcapp.screens.settings.SettingsScreen
import com.example.ofcapp.screens.settings.SettingsScreenEvent
import com.example.ofcapp.screens.settings.SettingsScreenViewModel
import com.example.ofcapp.screens.settings.hostpasswordoverview.HostPasswordOverviewScreen
import com.example.ofcapp.screens.settings.hostpasswordoverview.HostPasswordOverviewViewModel
import com.example.ofcapp.screens.summary.SummaryScreen
import com.example.ofcapp.screens.summary.SummaryViewModel
import com.example.ofcapp.screens.summary.details.PlayerRatingsDetailScreen
import com.example.ofcapp.screens.summary.details.PlayerRatingsDetailViewModel
import com.example.ofcapp.screens.survey.SurveyScreen
import com.example.ofcapp.screens.survey.SurveyScreenViewModel
import com.example.ofcapp.utils.AppColors.SoftGreen
import com.example.ofcapp.utils.AppColors.SoftOrange
import com.example.ofcapp.utils.AppColors.SoftRed
import com.example.ofcapp.utils.rememberKoinGet

@Composable
fun HomeTabNavigation(
    backStack: NavBackStack<NavKey>,
    loginViewModel: LoginViewModel,
    pollViewModel: PollViewModel,
    potdViewModel: PotdViewModel,
    availabilityViewModel: AvailabilityViewModel,
    settingsScreenViewModel: SettingsScreenViewModel,
    privacyConsentViewModel: PrivacyConsentViewModel,
    onNavigateToSummary: () -> Unit,
    rootPadding: PaddingValues,
) {
    val loginState = loginViewModel.state
    val profileSettingsState = settingsScreenViewModel.state
    val privacyConsentState = privacyConsentViewModel.state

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
                )
            }
            entry<PollVoteSubmittedWaitingScreenRoute> {
                PollVoteSubmittedWaitingScreen(
                    onCancelVoting = { pollViewModel.onEvent(com.example.ofcapp.firebase.PollEvent.EndPollAsHost) },
                    onNavigationToSummaryClick = { onNavigateToSummary() },
                    time = pollViewModel.state.votingStatus.timeLeftSeconds,
                    isHostUser = pollViewModel.state.isCurrentUserHost,
                )
            }

            entry<AvailabilityScreenRoute> {
                AvailabilityScreen(
                    viewModel = availabilityViewModel,
                    onNavigateToTeamCalendar = { backStack.add(TeamCalendarRoute) },
                )
            }

            entry<TeamCalendarRoute> {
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
                SettingsScreen(
                    isAnalyticsEnabled = privacyConsentState.isAnalyticsEnabled,
                    selectedThemeMode = profileSettingsState.themeMode,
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
                    onNavigateToHostPasswordOverview = { backStack.add(HostPasswordOverviewRoute) },
                    onLogout = { loginViewModel.onEvent(LoginEvent.Logout) },
                )
            }
            entry<HostPasswordOverviewRoute> {
                val hostPasswordOverviewViewModel: HostPasswordOverviewViewModel = rememberKoinGet(
                    loginState.selectedClubKey,
                    loginState.players,
                    loginState.selectedPlayer,
                )
                HostPasswordOverviewScreen(
                    viewModel = hostPasswordOverviewViewModel,
                )
            }
        }

    val entries = rememberDecoratedNavEntries(backStack, decorators, entryProvider)

    AppScreenContainer(modifier = Modifier.padding(rootPadding)) {
        NavDisplay(
            entries = entries,
            modifier = Modifier.fillMaxSize(),
            onBack = {
                backStack.removeLastOrNull()
            },
            transitionSpec = { slideInHorizontally { it } togetherWith slideOutHorizontally { -it } },
            popTransitionSpec = { slideInHorizontally { -it } togetherWith slideOutHorizontally { it } },
        )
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
                            detailState.statistics.averageRatingOverall >= 8.0 -> SoftGreen
                            detailState.statistics.averageRatingOverall >= 5.0 -> SoftOrange
                            else -> SoftRed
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
            transitionSpec = { slideInHorizontally { it } togetherWith slideOutHorizontally { -it } },
            popTransitionSpec = { slideInHorizontally { -it } togetherWith slideOutHorizontally { it } },
        )
    }
}

@Composable
fun ClubStatsTabNavigation(
    backStack: NavBackStack<NavKey>,
    rootPadding: PaddingValues,
) {
    val decorators =
        listOf<NavEntryDecorator<NavKey>>(
            rememberSaveableStateHolderNavEntryDecorator(),
        )

    val entryProvider =
        entryProvider<NavKey> {
            entry<ClubStatsRoute> {
                val clubStatsViewModel: ClubStatsViewModel = rememberKoinGet()
                ProClubStatsScreen(
                    onNavigateToPlayerDetails = { playerName ->
                        backStack.add(ProClubPlayerDetailRoute(playerName))
                    },
                    viewModel = clubStatsViewModel,
                )
            }

            entry<ProClubPlayerDetailRoute> { route ->
                val detailViewModel: PlayerDetailViewModel = rememberKoinGet(route.playerName)
                ClubPlayerDetailScreen(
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
            transitionSpec = { slideInHorizontally { it } togetherWith slideOutHorizontally { -it } },
            popTransitionSpec = { slideInHorizontally { -it } togetherWith slideOutHorizontally { it } },
        )
    }
}

@Composable
fun AvailabilityTabNavigation(
    backStack: NavBackStack<NavKey>,
    availabilityViewModel: AvailabilityViewModel,
    rootPadding: PaddingValues,
) {
    val decorators =
        listOf<NavEntryDecorator<NavKey>>(
            rememberSaveableStateHolderNavEntryDecorator(),
        )

    val entryProvider =
        entryProvider<NavKey> {
            entry<AvailabilityScreenRoute> {
                AvailabilityScreen(
                    viewModel = availabilityViewModel,
                    onNavigateToStartSetup = {
                        backStack.add(AvailabilityDatePickerRoute)
                    },
                    onNavigateToTeamCalendar = {
                        backStack.add(TeamCalendarRoute)
                    },
                )
            }

            entry<TeamCalendarRoute> {
                val teamCalendarViewModel: TeamCalendarScreenViewModel = rememberKoinGet()
                TeamCalendarScreen(viewModel = teamCalendarViewModel)
            }

            entry<AvailabilityDatePickerRoute> {
                val state = availabilityViewModel.state
                DatePickerScreen(
                    initialDateMillis = state.timeSelection.selectedDateMillis,
                    onNavigateToTimePickerScreen = {
                        backStack.add(AvailabilityTimePickerRoute)
                    },
                    onDateChanged = { utcDateMillis ->
                        availabilityViewModel.onEvent(AvailabilityEvent.SetDate(utcDateMillis))
                    },
                )
            }

            entry<AvailabilityTimePickerRoute> {
                val state = availabilityViewModel.state
                TimepickerScreen(
                    initialHour = state.timeSelection.selectedHour,
                    initialMinute = state.timeSelection.selectedMinute,
                    onNavigateToSummaryScreen = {
                        backStack.add(AvailabilitySummaryRoute)
                    },
                    onTimeChanged = { hour, minute ->
                        availabilityViewModel.onEvent(AvailabilityEvent.SetTime(hour, minute))
                    },
                )
            }

            entry<AvailabilitySummaryRoute> {
                val state = availabilityViewModel.state
                SummaryScreenVoting(
                    selectedDateMillis = state.timeSelection.selectedDateMillis,
                    selectedHour = state.timeSelection.selectedHour,
                    selectedMinute = state.timeSelection.selectedMinute,
                    isStartLoading =
                    state.actionState is AvailabilityActionState.Loading &&
                        state.actionState.action == AvailabilityAction.START_AVAILABILITY,
                    notificationBody = state.notificationBody,
                    onNotificationBodyChanged = { value ->
                        availabilityViewModel.onEvent(AvailabilityEvent.SetNotificationBody(value))
                    },
                    onStartAvailability = {
                        availabilityViewModel.onEvent(AvailabilityEvent.StartAvailabilityAsHost)
                    },
                    onStarted = {
                        backStack.clear()
                        backStack.add(AvailabilityScreenRoute)
                    },
                    actionState = state.actionState,
                    onConsumeActionState = {
                        availabilityViewModel.onEvent(AvailabilityEvent.ConsumeActionState)
                    },
                )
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
            transitionSpec = { slideInHorizontally { it } togetherWith slideOutHorizontally { -it } },
            popTransitionSpec = { slideInHorizontally { -it } togetherWith slideOutHorizontally { it } },
        )
    }
}
