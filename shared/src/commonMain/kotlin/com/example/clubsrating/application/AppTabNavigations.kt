package com.example.clubsrating.application

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.Box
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
import com.example.clubsrating.config.ActiveClub
import com.example.clubsrating.config.ClubCatalog
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.feature.clubstats.presentation.ClubStatsViewModel
import com.example.clubsrating.feature.clubstats.presentation.ProClubStatsScreen
import com.example.clubsrating.feature.clubstats.presentation.details.ClubDetailsScreen
import com.example.clubsrating.feature.clubstats.presentation.details.ClubDetailsViewModel
import com.example.clubsrating.feature.clubstats.presentation.search.ClubSearchEvent
import com.example.clubsrating.feature.clubstats.presentation.search.ClubSearchScreen
import com.example.clubsrating.feature.clubstats.presentation.search.ClubSearchViewModel
import com.example.clubsrating.feature.guidedtour.domain.GuidedTour
import com.example.clubsrating.feature.poll.presentation.PollEvent.EndPollAsHost
import com.example.clubsrating.feature.poll.presentation.PollEvent.RefreshVoteStatus
import com.example.clubsrating.feature.poll.presentation.PollParticipantSelectionScreen
import com.example.clubsrating.feature.poll.presentation.PollScreen
import com.example.clubsrating.feature.poll.presentation.PollViewModel
import com.example.clubsrating.feature.poll.presentation.PollVoteSubmittedWaitingScreen
import com.example.clubsrating.feature.poll.presentation.VotingClosedScreen
import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdParticipantSelectionScreen
import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdScreen
import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdViewModel
import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdVoteScreen
import com.example.clubsrating.feature.team.presentation.details.TeamDetailsRoot
import com.example.clubsrating.feature.team.presentation.details.TeamDetailsSection
import com.example.clubsrating.feature.team.presentation.details.TeamDetailsViewModel
import com.example.clubsrating.feature.team.presentation.invitation.TeamInvitationsRoot
import com.example.clubsrating.feature.team.presentation.invitation.TeamInvitationsViewModel
import com.example.clubsrating.presentation.feedback.AnimatedFeedbackScreen
import com.example.clubsrating.presentation.feedback.FeedbackScreenViewModel
import com.example.clubsrating.presentation.home.HomeScreen
import com.example.clubsrating.presentation.home.HomeViewModel
import com.example.clubsrating.presentation.lineup.LineupViewModel
import com.example.clubsrating.presentation.onboarding.googleanalytics.PrivacyConsentEvent.AcceptAnalytics
import com.example.clubsrating.presentation.onboarding.googleanalytics.PrivacyConsentEvent.DeclineAnalytics
import com.example.clubsrating.presentation.onboarding.googleanalytics.PrivacyConsentViewModel
import com.example.clubsrating.presentation.settings.AccountManagement
import com.example.clubsrating.presentation.settings.AccountManagementScreen
import com.example.clubsrating.presentation.settings.AccountSettings
import com.example.clubsrating.presentation.settings.AppearanceSettingsScreen
import com.example.clubsrating.presentation.settings.ExperimentalSettingsScreen
import com.example.clubsrating.presentation.settings.SettingsScreen
import com.example.clubsrating.presentation.settings.SettingsScreenEvent
import com.example.clubsrating.presentation.settings.SettingsScreenViewModel
import com.example.clubsrating.presentation.settings.TeamSettings
import com.example.clubsrating.presentation.settings.TeamSettingsScreen
import com.example.clubsrating.presentation.summary.SummaryScreen
import com.example.clubsrating.presentation.summary.SummaryViewModel
import com.example.clubsrating.presentation.summary.details.PlayerRatingsDetailScreen
import com.example.clubsrating.presentation.summary.details.PlayerRatingsDetailViewModel
import com.example.clubsrating.presentation.survey.SurveyScreen
import com.example.clubsrating.presentation.survey.SurveyScreenViewModel
import com.example.clubsrating.presentation.teamcalendar.CalendarEventUiModel
import com.example.clubsrating.presentation.teamcalendar.TeamCalendarScreen
import com.example.clubsrating.presentation.teamcalendar.TeamCalendarScreenViewModel
import com.example.clubsrating.utils.AppColors
import com.example.clubsrating.utils.appScreenTransition
import com.example.clubsrating.utils.rememberCleared
import com.example.clubsrating.utils.rememberKoinGet
import kotlinx.datetime.LocalDate
import org.koin.compose.getKoin
import org.koin.core.parameter.parametersOf

@Composable
fun HomeTabNavigation(
    backStack: NavBackStack<NavKey>,
    sessionViewModel: TeamSessionViewModel,
    pollViewModel: PollViewModel,
    potdViewModel: PotdViewModel,
    settingsScreenViewModel: SettingsScreenViewModel,
    privacyConsentViewModel: PrivacyConsentViewModel,
    onNavigateToSummary: () -> Unit,
    account: AccountManagement?,
    rootPadding: PaddingValues,
    pendingCalendarEventCount: Int,
    upcomingCalendarEvents: List<CalendarEventUiModel>,
    today: LocalDate,
    onNavigateToTeamCalendar: () -> Unit,
    onDismissCalendarInvitation: () -> Unit,
    onStartTour: (GuidedTour) -> Unit,
) {
    val loginState = sessionViewModel.state
    val profileSettingsState = settingsScreenViewModel.state
    val teamSettings = if (loginState.isPersonal) {
        TeamSettings(
            isHost = loginState.isHost,
            onOpenMembers = { backStack.add(TeamMembersRoute) },
            onOpenInvitations = { backStack.add(TeamInvitationsRoute) },
            onOpenLeave = { backStack.add(TeamLeaveRoute) },
            onOpenDelete = { backStack.add(TeamDeleteRoute) },
            onStartHostTour = { onStartTour(GuidedTour.HOST) },
            onStartAppTour = { onStartTour(GuidedTour.PLAYER) },
            onOpenTeamSettings = { backStack.add(TeamSettingsRoute) },
        )
    } else {
        null
    }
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
                WithRosterNotice(sessionViewModel) {
                    PollParticipantSelectionScreen(
                        onPollStarted = {
                            backStack.removeLastOrNull()
                            backStack.add(SurveyScreenRoute)
                        },
                        viewModel = pollViewModel,
                    )
                }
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
                    onVotingClosed = { endedByHost ->
                        // The ballot is replaced, so that going back leads home and not to it.
                        backStack.clear()
                        backStack.add(HomeScreenRoute)
                        backStack.add(VotingClosedRoute(endedByHost))
                    },
                    viewModel = surveyViewModel,
                )
            }

            entry<VotingClosedRoute> { route ->
                VotingClosedScreen(
                    endedByHost = route.endedByHost,
                    onShowResults = {
                        backStack.clear()
                        backStack.add(HomeScreenRoute)
                        onNavigateToSummary()
                    },
                    bottomInset = LocalFloatingBottomBarInset.current,
                )
            }

            entry<PotdScreenRoute> {
                PotdScreen(
                    onNavigateToVoteScreen = { backStack.add(PotdVoteRoute) },
                    viewModel = potdViewModel,
                )
            }

            entry<PotdParticipantSelectionRoute> {
                WithRosterNotice(sessionViewModel) {
                    PotdParticipantSelectionScreen(
                        onPotdStarted = { backStack.add(PotdVoteRoute) },
                        viewModel = potdViewModel,
                    )
                }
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
                    selectedThemeColorMode = profileSettingsState.themeColorMode,
                    onNavigateToAppearance = { backStack.add(AppearanceSettingsRoute) },
                    onAnalyticsChanged = { enabled ->
                        privacyConsentViewModel.onEvent(
                            if (enabled) {
                                AcceptAnalytics
                            } else {
                                DeclineAnalytics
                            },
                        )
                    },
                    onNavigateToFeedback = { backStack.add(FeedbackRoute) },
                    teamSettings = teamSettings,
                    onLogout = { sessionViewModel.onEvent(TeamSessionEvent.Logout) },
                    account = account?.let { AccountSettings(email = it.email, onOpen = { backStack.add(AccountManagementRoute) }) },
                )
            }
            entry<TeamSettingsRoute> {
                if (teamSettings != null) TeamSettingsScreen(teamSettings)
            }
            entry<AppearanceSettingsRoute> {
                AppearanceSettingsScreen(
                    selectedThemeMode = profileSettingsState.themeMode,
                    selectedThemeColorMode = profileSettingsState.themeColorMode,
                    onThemeModeChanged = { mode -> settingsScreenViewModel.onEvent(SettingsScreenEvent.SetThemeMode(mode)) },
                    onThemeColorModeChanged = { mode -> settingsScreenViewModel.onEvent(SettingsScreenEvent.SetThemeColorMode(mode)) },
                    onNavigateToExperimental = { backStack.add(ExperimentalSettingsRoute) },
                )
            }
            entry<AccountManagementRoute> {
                if (account != null) AccountManagementScreen(account)
            }
            entry<ExperimentalSettingsRoute> {
                ExperimentalSettingsScreen(
                    isLiquidGlassEnabled = profileSettingsState.isLiquidGlassEnabled,
                    onLiquidGlassEnabledChanged = { enabled ->
                        settingsScreenViewModel.onEvent(SettingsScreenEvent.SetLiquidGlassEnabled(enabled))
                    },
                )
            }
            entry<TeamMembersRoute> {
                TeamDetailsEntry(TeamDetailsSection.MEMBERS, loginState.selectedClubKey, sessionViewModel)
            }
            entry<TeamLeaveRoute> {
                TeamDetailsEntry(TeamDetailsSection.LEAVE, loginState.selectedClubKey, sessionViewModel)
            }
            entry<TeamDeleteRoute> {
                TeamDetailsEntry(TeamDetailsSection.DELETE, loginState.selectedClubKey, sessionViewModel)
            }
            entry<TeamInvitationsRoute> {
                val invitationsViewModel: TeamInvitationsViewModel = rememberKoinGet()
                RefreshSquadOnLeave(sessionViewModel)
                Box(modifier = Modifier.padding(bottom = LocalFloatingBottomBarInset.current)) {
                    TeamInvitationsRoot(
                        viewModel = invitationsViewModel,
                        teamId = loginState.selectedClubKey,
                        teamName = ActiveClub.current.displayName,
                    )
                }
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
        AppScreenContainer(
            modifier = Modifier.padding(rootPadding),
            maxContentWidth = if (backStack.lastOrNull() == HomeScreenRoute) ContentWidth.Wide else ContentWidth.Readable,
        ) {
            navigationContent()
        }
    }
}

@Composable
private fun TeamDetailsEntry(
    section: TeamDetailsSection,
    teamId: String,
    sessionViewModel: TeamSessionViewModel,
) {
    val detailsViewModel: TeamDetailsViewModel = rememberKoinGet()
    RefreshSquadOnLeave(sessionViewModel)
    Box(modifier = Modifier.padding(bottom = LocalFloatingBottomBarInset.current)) {
        TeamDetailsRoot(
            viewModel = detailsViewModel,
            teamId = teamId,
            teamName = ActiveClub.current.displayName,
            section = section,
            // Leaving or deleting clears the active team, which closes the session (see App).
            onTeamClosed = {},
        )
    }
}

/** The voting screens read players and hosts from a snapshot taken when the team was opened. */
@Composable
private fun RefreshSquadOnLeave(sessionViewModel: TeamSessionViewModel) {
    DisposableEffect(sessionViewModel) {
        onDispose { sessionViewModel.onEvent(TeamSessionEvent.RefreshSquad) }
    }
}

@Composable
fun SummaryTabNavigation(
    backStack: NavBackStack<NavKey>,
    sessionViewModel: TeamSessionViewModel,
    rootPadding: PaddingValues,
    onPlayerDetailTopBarTrendChanged: (PlayerDetailTopBarTrendUi?) -> Unit,
) {
    val loginState = sessionViewModel.state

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

    AppScreenContainer(
        modifier = Modifier.padding(rootPadding),
        maxContentWidth = if (backStack.lastOrNull() ==
            SummaryScreenRoute
        ) {
            ContentWidth.Wide
        } else {
            ContentWidth.Readable
        },
    ) {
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
                val viewModel = rememberCleared(route) {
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

    AppScreenContainer(modifier = Modifier.padding(rootPadding), maxContentWidth = ContentWidth.Wide) {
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

    AppScreenContainer(modifier = Modifier.padding(rootPadding), maxContentWidth = ContentWidth.Wide) {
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
