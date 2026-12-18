package com.example.clubsrating.application

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.app_maintenance_message
import clubsrating.composeapp.generated.resources.app_session_loading
import clubsrating.composeapp.generated.resources.calendar_notification_team_unavailable
import clubsrating.composeapp.generated.resources.club_search_title
import clubsrating.composeapp.generated.resources.feedback_prompt_title
import clubsrating.composeapp.generated.resources.nav_tab_calendar
import clubsrating.composeapp.generated.resources.poll_participant_selection_title
import clubsrating.composeapp.generated.resources.poll_title
import clubsrating.composeapp.generated.resources.potd_participants_title
import clubsrating.composeapp.generated.resources.potd_title
import clubsrating.composeapp.generated.resources.settings_account_management_title
import clubsrating.composeapp.generated.resources.settings_experimental_title
import clubsrating.composeapp.generated.resources.settings_section_appearance
import clubsrating.composeapp.generated.resources.settings_team_title
import clubsrating.composeapp.generated.resources.settings_title
import clubsrating.composeapp.generated.resources.summary_title
import clubsrating.composeapp.generated.resources.team_details_delete
import clubsrating.composeapp.generated.resources.team_details_leave
import clubsrating.composeapp.generated.resources.team_inv_title
import clubsrating.composeapp.generated.resources.team_settings_members
import com.example.clubsrating.analytics.AnalyticsInvitation
import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.AnalyticsSource
import com.example.clubsrating.analytics.AuthAnalyticsEvent
import com.example.clubsrating.analytics.BannerAnalyticsEvent
import com.example.clubsrating.analytics.TrackInvitationVisibility
import com.example.clubsrating.analytics.trackAuthFlow
import com.example.clubsrating.analytics.trackInvitation
import com.example.clubsrating.components.FullScreenController
import com.example.clubsrating.components.FullScreenHost
import com.example.clubsrating.components.LocalFullScreenController
import com.example.clubsrating.components.error.AppErrorSheetController
import com.example.clubsrating.components.error.AppErrorSheetHost
import com.example.clubsrating.components.error.LocalAppErrorSheet
import com.example.clubsrating.components.error.ReportActionError
import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.components.tour.LocalTourTargets
import com.example.clubsrating.components.tour.TourTarget
import com.example.clubsrating.components.tour.TourTargetRegistry
import com.example.clubsrating.components.tour.tourTarget
import com.example.clubsrating.config.ActiveClub
import com.example.clubsrating.config.AppConfigEvent
import com.example.clubsrating.config.AppConfigViewModel
import com.example.clubsrating.config.ForceUpdateScreen
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.toAppError
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.feature.account.domain.AccountSessionInvalidException
import com.example.clubsrating.feature.account.domain.PersonalAccount
import com.example.clubsrating.feature.account.domain.PersonalAccountRepository
import com.example.clubsrating.feature.account.domain.ProviderSignInLaunchers
import com.example.clubsrating.feature.guidedtour.domain.GuidedTour
import com.example.clubsrating.feature.guidedtour.presentation.GuidedTourEvent
import com.example.clubsrating.feature.guidedtour.presentation.GuidedTourOverlay
import com.example.clubsrating.feature.guidedtour.presentation.GuidedTourViewModel
import com.example.clubsrating.feature.guidedtour.presentation.PlayerTourStep
import com.example.clubsrating.feature.guidedtour.presentation.TourDestination
import com.example.clubsrating.feature.guidedtour.presentation.steps
import com.example.clubsrating.feature.poll.presentation.PollViewModel
import com.example.clubsrating.feature.poll.presentation.VotingErrorReports
import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdViewModel
import com.example.clubsrating.feature.team.domain.membership.ActiveTeamRepository
import com.example.clubsrating.feature.team.domain.membership.TeamMembershipRepository
import com.example.clubsrating.feature.team.domain.model.TeamRole
import com.example.clubsrating.feature.team.presentation.hub.TeamOpenError
import com.example.clubsrating.notifications.FavoriteMatchNotificationNavigation
import com.example.clubsrating.notifications.TeamCalendarNotificationNavigation
import com.example.clubsrating.presentation.feedback.AnimatedFeedbackScreen
import com.example.clubsrating.presentation.feedback.FeedbackScreenEvent
import com.example.clubsrating.presentation.feedback.FeedbackScreenViewModel
import com.example.clubsrating.presentation.home.components.calendarInvitationCount
import com.example.clubsrating.presentation.home.components.pendingCalendarEventIds
import com.example.clubsrating.presentation.home.components.upcomingAcceptedCalendarEvents
import com.example.clubsrating.presentation.onboarding.AppTourEvent
import com.example.clubsrating.presentation.onboarding.AppTourScreen
import com.example.clubsrating.presentation.onboarding.AppTourViewModel
import com.example.clubsrating.presentation.onboarding.googleanalytics.PrivacyConsentEvent
import com.example.clubsrating.presentation.onboarding.googleanalytics.PrivacyConsentSheet
import com.example.clubsrating.presentation.onboarding.googleanalytics.PrivacyConsentViewModel
import com.example.clubsrating.presentation.settings.AccountManagement
import com.example.clubsrating.presentation.settings.ProfileThemeMode
import com.example.clubsrating.presentation.settings.SettingsScreenViewModel
import com.example.clubsrating.presentation.teamcalendar.CalendarEventUiModel
import com.example.clubsrating.presentation.teamcalendar.TeamCalendarScreenEvent
import com.example.clubsrating.presentation.teamcalendar.TeamCalendarScreenViewModel
import com.example.clubsrating.presentation.whatsnew.NewInTheAppEvent
import com.example.clubsrating.presentation.whatsnew.NewInTheAppScreen
import com.example.clubsrating.presentation.whatsnew.NewInTheAppViewModel
import com.example.clubsrating.utils.AppTheme
import com.example.clubsrating.utils.SyncSystemBarAppearance
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import com.example.clubsrating.utils.rememberKoinGet
import com.kashif_e.backdrop.backdrops.layerBackdrop
import com.kashif_e.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun App(signInProviders: ProviderSignInLaunchers = ProviderSignInLaunchers()) {
    val settingsScreenViewModel: SettingsScreenViewModel = rememberKoinGet()
    val profileSettingsState = settingsScreenViewModel.state
    val resolvedDarkTheme =
        when (profileSettingsState.themeMode) {
            ProfileThemeMode.SYSTEM -> isSystemInDarkTheme()
            ProfileThemeMode.LIGHT -> false
            ProfileThemeMode.DARK -> true
        }

    AppTheme(
        themeColorMode = profileSettingsState.themeColorMode,
        darkTheme = resolvedDarkTheme,
        liquidGlassEnabled = profileSettingsState.isLiquidGlassEnabled,
    ) {
        SyncSystemBarAppearance(
            darkTheme = resolvedDarkTheme,
            backgroundColor = MaterialTheme.colorScheme.background,
        )

        val appConfigViewModel: AppConfigViewModel = rememberKoinGet()
        val appConfigState = appConfigViewModel.state

        LaunchedEffect(Unit) {
            appConfigViewModel.onEvent(AppConfigEvent.StartMonitoring)
        }

        if (appConfigState.isLoading) {
            Surface(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(Res.string.app_session_loading))
                }
            }
            return@AppTheme
        }

        // The update block comes first: nothing behind it loads, signs in or registers for push.
        if (appConfigState.isUpdateRequired) {
            ForceUpdateScreen()
            return@AppTheme
        }

        Box(modifier = Modifier.fillMaxSize()) {
            val errorSheet = remember { AppErrorSheetController() }
            CompositionLocalProvider(LocalAppErrorSheet provides errorSheet) {
                // Screen readers must not reach the app behind the maintenance message.
                Box(modifier = if (appConfigState.isAppActive) Modifier else Modifier.clearAndSetSemantics {}.focusProperties { canFocus = false }) {
                    AppMainContent(
                        signInProviders = signInProviders,
                        settingsScreenViewModel = settingsScreenViewModel,
                        darkTheme = resolvedDarkTheme,
                    )
                }
            }
            AppErrorSheetHost(errorSheet)

            if (!appConfigState.isAppActive) {
                AppMaintenanceModeOverlay()
            }
        }
    }
}

@Composable
private fun AppMainContent(
    signInProviders: ProviderSignInLaunchers,
    settingsScreenViewModel: SettingsScreenViewModel,
    darkTheme: Boolean,
) {
    val tourViewModel: AppTourViewModel = rememberKoinGet()
    val tourState = tourViewModel.state
    val privacyConsentViewModel: PrivacyConsentViewModel = rememberKoinGet()
    val privacyConsentState = privacyConsentViewModel.state
    val whatsNewViewModel: NewInTheAppViewModel = rememberKoinGet()
    val whatsNewState = whatsNewViewModel.state

    val sessionViewModel: TeamSessionViewModel = rememberKoinGet()
    val sessionState = sessionViewModel.state
    val authFlow = rememberAuthFlow()

    val personalAccountRepository: PersonalAccountRepository = rememberKoinGet()
    val activeTeamRepository: ActiveTeamRepository = rememberKoinGet()
    val teamMembershipRepository: TeamMembershipRepository = rememberKoinGet()
    val personalTeamSessions: PersonalTeamSessions = rememberKoinGet()
    val activeTeam by activeTeamRepository.activeTeam.collectAsState()
    val scope = rememberCoroutineScope()
    var personalAccount by remember { mutableStateOf<PersonalAccount?>(null) }
    // The settings show the signed-in account of the open team.
    LaunchedEffect(sessionState.isLoggedIn, sessionState.isPersonal) {
        personalAccount = if (sessionState.isLoggedIn && sessionState.isPersonal) personalAccountRepository.currentAccount().getOrNull() else null
    }
    var isStartupResolved by remember { mutableStateOf(false) }
    // Restarts whatever the start is waiting for when the user asks to try again.
    var startupAttempt by remember { mutableIntStateOf(0) }
    var teamOpenError by remember { mutableStateOf<TeamOpenError?>(null) }
    var teamOpenFailure by remember { mutableStateOf<AppError?>(null) }
    ReportActionError(
        key = "team_open",
        error = teamOpenFailure?.let { ScreenError(it) },
        onDismiss = { teamOpenFailure = null },
    )
    ReportActionError(
        key = "team_switch",
        error = sessionState.switcher.switchFailure?.let { ScreenError(it.error) },
        occurrence = sessionState.switcher.switchFailure?.id,
        onDismiss = { sessionViewModel.onEvent(TeamSessionEvent.DismissSwitchError) },
    )
    val pendingCalendarNotification by TeamCalendarNotificationNavigation.pending.collectAsStateWithLifecycle()
    var attemptedCalendarSwitch by remember { mutableStateOf<String?>(null) }
    var verifiedCalendarRequest by remember { mutableStateOf<String?>(null) }
    var calendarSwitchError by remember { mutableStateOf(false) }

    LaunchedEffect(sessionState.isLoggedIn) {
        if (!sessionState.isLoggedIn) verifiedCalendarRequest = null
    }

    // On start and after leaving a team: verified accounts go to their teams and reopen the stored team.
    LaunchedEffect(sessionState.isLoggedIn, startupAttempt) {
        if (sessionState.isLoggedIn) return@LaunchedEffect
        val account = personalAccountRepository.currentAccount().getOrNull()
        if (account != null) {
            authFlow.onStoredAccount(isVerified = account.isEmailVerified)
            if (account.isEmailVerified) activeTeamRepository.restore()
        }
        isStartupResolved = true
    }

    // The start uses the stored sign-in, so it also works offline. This server check afterwards catches accounts that
    // were deleted, disabled or revoked elsewhere: leave the team, forget the sign-in and ask to sign in again.
    LaunchedEffect(Unit) {
        val result = personalAccountRepository.currentAccount(refresh = true)
        if (result.exceptionOrNull() !is AccountSessionInvalidException) return@LaunchedEffect
        trackAuthFlow(AuthAnalyticsEvent.SESSION_INVALIDATED)
        personalAccountRepository.forgetInvalidSession()
        activeTeamRepository.clear()
        if (sessionViewModel.state.isLoggedIn) sessionViewModel.onEvent(TeamSessionEvent.Logout)
        authFlow.onSessionInvalid()
    }

    // Selecting (or restoring) a team opens the main app in that team's context.
    LaunchedEffect(activeTeam, sessionState.isLoggedIn, startupAttempt) {
        val team = activeTeam ?: return@LaunchedEffect
        if (sessionState.isLoggedIn) return@LaunchedEffect
        personalTeamSessions.activate(team)
            .onSuccess { session ->
                teamOpenError = null
                teamOpenFailure = null
                sessionViewModel.onEvent(TeamSessionEvent.Enter(session))
            }
            .onFailure { error ->
                // A blocked team is explained on the overview; anything else is a failure for the error sheet.
                teamOpenError = TeamOpenError.BLOCKED.takeIf { error is TeamBlockedException }
                teamOpenFailure = if (error is TeamBlockedException) null else error.toAppError()
                activeTeamRepository.clear()
                pendingCalendarNotification?.takeIf { it.teamId == team.teamId }?.let {
                    TeamCalendarNotificationNavigation.consume(it.requestId)
                }
            }
    }

    // The team settings can leave or delete the open team and change the own role.
    LaunchedEffect(activeTeam, sessionState.isLoggedIn) {
        if (!sessionState.isLoggedIn) return@LaunchedEffect
        sessionViewModel.onEvent(TeamSessionEvent.ActiveTeamChanged(activeTeam?.teamId, activeTeam?.role == TeamRole.HOST))
    }

    LaunchedEffect(
        pendingCalendarNotification?.requestId,
        isStartupResolved,
        sessionState.isLoggedIn,
        sessionState.selectedClubKey,
        sessionState.switcher.isSwitching,
        sessionState.switcher.hasError,
        activeTeam,
        authFlow.screen,
        authFlow.isAccountSignedIn,
        verifiedCalendarRequest,
    ) {
        val target = pendingCalendarNotification ?: return@LaunchedEffect
        if (!isStartupResolved) return@LaunchedEffect
        if (verifiedCalendarRequest != target.requestId) {
            val accountResult = personalAccountRepository.currentAccount()
            if (accountResult.isFailure) {
                println("Calendar notification account check failed: ${accountResult.exceptionOrNull()}")
                TeamCalendarNotificationNavigation.consume(target.requestId)
                calendarSwitchError = true
                return@LaunchedEffect
            }
            val account = accountResult.getOrNull() ?: return@LaunchedEffect
            if (!account.isEmailVerified) return@LaunchedEffect
            val membership = teamMembershipRepository.isActiveMember(target.teamId)
            if (membership.getOrNull() != true) {
                membership.exceptionOrNull()?.let { println("Calendar notification membership check failed: $it") }
                TeamCalendarNotificationNavigation.consume(target.requestId)
                calendarSwitchError = true
                return@LaunchedEffect
            }
            verifiedCalendarRequest = target.requestId
            return@LaunchedEffect
        }
        if (!sessionState.isLoggedIn) {
            if (activeTeam != null) return@LaunchedEffect
            val account = personalAccountRepository.currentAccount().getOrNull() ?: return@LaunchedEffect
            if (!account.isEmailVerified) return@LaunchedEffect
            activeTeamRepository.select(target.teamId).onFailure {
                TeamCalendarNotificationNavigation.consume(target.requestId)
                calendarSwitchError = true
            }
            return@LaunchedEffect
        }
        when (calendarTeamSwitchAction(target, sessionState, attemptedCalendarSwitch)) {
            CalendarTeamSwitchAction.WAIT -> Unit
            CalendarTeamSwitchAction.SWITCH -> {
                attemptedCalendarSwitch = target.requestId
                sessionViewModel.onEvent(TeamSessionEvent.SwitchTeam(target.teamId))
            }
            CalendarTeamSwitchAction.REPORT_FAILURE -> {
                TeamCalendarNotificationNavigation.consume(target.requestId)
                calendarSwitchError = true
            }
        }
    }

    LaunchedEffect(privacyConsentState.isConsentResolved, privacyConsentState.isAnalyticsEnabled) {
        AnalyticsManager.applyConsent(privacyConsentState.isConsentResolved && privacyConsentState.isAnalyticsEnabled)
    }

    // Onboarding-Tour beim ersten Start anzeigen – VOR der Session-Prüfung,
    // damit der Splash-Screen nicht stört. Hier kein Consent nötig.
    if (tourState.isFirstLaunch) {
        AppScreenContainer {
            AppTourScreen(
                onFinishTour = { tourViewModel.onEvent(AppTourEvent.MarkTourCompleted) },
                darkTheme = darkTheme,
            )
        }
        return
    }

    // Haupt-Inhalt ohne frühe returns, damit das ConsentSheet stabil darunter liegen kann.
    when {
        // A selected team is being opened: keep the loading state instead of flashing the team overview.
        !isStartupResolved || (activeTeam != null && !sessionState.isLoggedIn) -> {
            StartupLoading(attempt = startupAttempt, onRetry = { startupAttempt++ })
        }

        !sessionState.isLoggedIn -> {
            AuthEntryContent(
                flow = authFlow,
                signInProviders = signInProviders,
                teamOpenError = teamOpenError,
                onAccountDeleted = activeTeamRepository::clear,
            )
        }

        else -> {
            // "What's New" einmalig nach einem Update anzeigen – vor den MainTabs.
            if (whatsNewState.shouldShow) {
                AppScreenContainer {
                    NewInTheAppScreen(
                        onDismiss = { whatsNewViewModel.onEvent(NewInTheAppEvent.DismissWhatsNew) },
                    )
                }
                return
            }

            // Screens and view models resolve host rights once, so a role change starts them fresh.
            key(sessionState.isHost) {
                MainTabs(
                    sessionViewModel = sessionViewModel,
                    account = personalAccount?.let { current ->
                        AccountManagement(
                            email = current.email,
                            canChangeEmail = current.hasPassword,
                            onChangeEmail = {
                                // Leave the team first; the account screen runs outside the main app.
                                authFlow.requestAccountScreen()
                                sessionViewModel.onEvent(TeamSessionEvent.Logout)
                            },
                            onSignOut = {
                                scope.launch {
                                    personalAccountRepository.signOut(current.id)
                                        .onSuccess {
                                            authFlow.onSignedOut()
                                            sessionViewModel.onEvent(TeamSessionEvent.Logout)
                                        }
                                        .onFailure { teamOpenFailure = it.toAppError() }
                                }
                            },
                            onJoinTeam = {
                                // Leave the team first; the code entry runs outside the main app and returns to the team overview.
                                authFlow.openRedeemFromHub()
                                sessionViewModel.onEvent(TeamSessionEvent.Logout)
                            },
                            onRegisterTeam = {
                                // Leave the team first; the registration runs outside the main app and returns to the team overview.
                                authFlow.openTeamRegistration()
                                sessionViewModel.onEvent(TeamSessionEvent.Logout)
                            },
                            onDelete = {
                                // Leave the team first; the deletion flow runs outside the main app.
                                authFlow.openAccountDeletion()
                                sessionViewModel.onEvent(TeamSessionEvent.Logout)
                            },
                        )
                    },
                    verifiedCalendarRequest = verifiedCalendarRequest,
                    privacyConsentViewModel = privacyConsentViewModel,
                    settingsScreenViewModel = settingsScreenViewModel,
                )
            }
        }
    }

    // ConsentSheet stabil nach dem Inhalts-Block – unabhängig von Login-Zustand sichtbar.
    if (!privacyConsentState.isConsentResolved) {
        PrivacyConsentSheet(
            onAccept = { privacyConsentViewModel.onEvent(PrivacyConsentEvent.AcceptAnalytics) },
            onDecline = { privacyConsentViewModel.onEvent(PrivacyConsentEvent.DeclineAnalytics) },
        )
    }
    ReportActionError(
        key = "calendar_team_switch",
        error = if (calendarSwitchError) {
            ScreenError(AppError.NOT_FOUND, description = Res.string.calendar_notification_team_unavailable)
        } else {
            null
        },
        onDismiss = { calendarSwitchError = false },
    )
}

private data class CalendarHomeState(
    val pendingEventIds: Set<String> = emptySet(),
    val upcomingAcceptedEvents: List<CalendarEventUiModel> = emptyList(),
    val today: LocalDate,
)

@Composable
private fun AppMaintenanceModeOverlay() {
    Box(
        modifier =
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            // Swallows touches without announcing itself as a button.
            .pointerInput(Unit) { detectTapGestures {} }
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(Res.string.app_maintenance_message),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

@ScreenPreviews
@Composable
private fun AppMaintenanceModePreview() {
    AppPreview { AppMaintenanceModeOverlay() }
}

@Composable
private fun MainTabs(
    sessionViewModel: TeamSessionViewModel,
    verifiedCalendarRequest: String?,
    privacyConsentViewModel: PrivacyConsentViewModel,
    settingsScreenViewModel: SettingsScreenViewModel,
    account: AccountManagement?,
) {
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val pollViewModel: PollViewModel = rememberKoinGet()
    val potdViewModel: PotdViewModel = rememberKoinGet()
    val teamCalendarViewModel: TeamCalendarScreenViewModel = rememberKoinGet()
    val feedbackScreenViewModel: FeedbackScreenViewModel = rememberKoinGet()
    VotingErrorReports(pollViewModel = pollViewModel, potdViewModel = potdViewModel)
    val feedbackState = feedbackScreenViewModel.state
    val loginState = sessionViewModel.state
    var dismissedPollId by rememberSaveable { mutableStateOf<String?>(null) }
    var dismissedPotdId by rememberSaveable { mutableStateOf<String?>(null) }

    val currentUserId = loginState.selectedPlayer
    val allTeamEvents by remember(teamCalendarViewModel) { derivedStateOf { teamCalendarViewModel.state.allEvents } }
    var dismissedCalendarEventIds by remember(currentUserId, loginState.selectedClubKey) { mutableStateOf(emptySet<String>()) }
    val calendarHomeState by produceState(
        initialValue = CalendarHomeState(
            today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date,
        ),
        allTeamEvents,
        currentUserId,
    ) {
        while (true) {
            val now = Clock.System.now()
            val localNow = now.toLocalDateTime(TimeZone.currentSystemDefault())
            val nextState = CalendarHomeState(
                pendingEventIds = pendingCalendarEventIds(allTeamEvents, currentUserId, localNow),
                upcomingAcceptedEvents = upcomingAcceptedCalendarEvents(allTeamEvents, currentUserId, localNow),
                today = localNow.date,
            )
            value = nextState
            if (nextState.pendingEventIds.isEmpty() && nextState.upcomingAcceptedEvents.isEmpty()) break
            delay((60_000L - now.toEpochMilliseconds() % 60_000L).milliseconds)
        }
    }
    val hasPendingCalendarVote = calendarHomeState.pendingEventIds.isNotEmpty()

    val homeBackStack = rememberNavBackStack(appNav3Config, HomeScreenRoute)
    val summaryBackStack = rememberNavBackStack(appNav3Config, SummaryScreenRoute)
    val clubStatsBackStack = rememberNavBackStack(appNav3Config, ClubStatsRoute)
    val teamCalenderBackStack = rememberNavBackStack(appNav3Config, TeamCalenderScreenRoute)
    val profileBackStack = rememberNavBackStack(appNav3Config, ProfileRoute)

    val selectedBackStack =
        when (selectedTabIndex) {
            0 -> homeBackStack
            1 -> summaryBackStack
            2 -> teamCalenderBackStack
            3 -> clubStatsBackStack
            4 -> profileBackStack
            else -> homeBackStack
        }

    val currentRoute = selectedBackStack.lastOrNull() as? AppRoute
    val showBackButton = selectedBackStack.size > 1
    val playerDetailTopBarTrendUiState = remember { mutableStateOf<PlayerDetailTopBarTrendUi?>(null) }

    val title =
        when (currentRoute) {
            HomeScreenRoute -> ActiveClub.current.displayName
            PollScreenRoute,
            PollVoteSubmittedWaitingScreenRoute,
            SurveyScreenRoute,
            -> stringResource(Res.string.poll_title)

            PollParticipantSelectionRoute -> stringResource(Res.string.poll_participant_selection_title)
            PotdScreenRoute,
            PotdVoteRoute,
            -> stringResource(Res.string.potd_title)

            PotdParticipantSelectionRoute -> stringResource(Res.string.potd_participants_title)
            SummaryScreenRoute -> stringResource(Res.string.summary_title)
            is PlayerRatingsDetailRoute -> currentRoute.playerName
            ClubStatsRoute -> ActiveClub.current.displayName
            ClubSearchRoute -> stringResource(Res.string.club_search_title)
            is ClubDetailsRoute -> currentRoute.displayName
            TeamCalenderScreenRoute -> stringResource(Res.string.nav_tab_calendar)
            ProfileRoute -> stringResource(Res.string.settings_title)
            ExperimentalSettingsRoute -> stringResource(Res.string.settings_experimental_title)
            AccountManagementRoute -> stringResource(Res.string.settings_account_management_title)
            TeamSettingsRoute -> stringResource(Res.string.settings_team_title)
            AppearanceSettingsRoute -> stringResource(Res.string.settings_section_appearance)
            FeedbackRoute -> stringResource(Res.string.feedback_prompt_title)
            is VotingClosedRoute -> stringResource(Res.string.poll_title)
            TeamMembersRoute -> stringResource(Res.string.team_settings_members)
            TeamInvitationsRoute -> stringResource(Res.string.team_inv_title)
            TeamLeaveRoute -> stringResource(Res.string.team_details_leave)
            TeamDeleteRoute -> stringResource(Res.string.team_details_delete)
            null -> ""
        }

    fun navigateToTabRoot(tabIndex: Int) {
        val tabRoot =
            when (tabIndex) {
                0 -> HomeScreenRoute
                1 -> SummaryScreenRoute
                2 -> TeamCalenderScreenRoute
                3 -> ClubStatsRoute
                4 -> ProfileRoute
                else -> return
            }

        val targetBackStack =
            when (tabIndex) {
                0 -> homeBackStack
                1 -> summaryBackStack
                2 -> teamCalenderBackStack
                3 -> clubStatsBackStack
                4 -> profileBackStack
                else -> return
            }

        val isAtRoot = targetBackStack.size == 1 && targetBackStack.lastOrNull() == tabRoot
        if (selectedTabIndex == tabIndex && isAtRoot) return

        if (!isAtRoot) {
            targetBackStack.clear()
            targetBackStack.add(tabRoot)
        }

        selectedTabIndex = tabIndex
    }

    val pendingFavoriteMatch by FavoriteMatchNotificationNavigation.pending.collectAsStateWithLifecycle()
    val pendingCalendarNotification by TeamCalendarNotificationNavigation.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pendingCalendarNotification?.requestId, loginState, verifiedCalendarRequest) {
        pendingCalendarNotification?.takeIf { canOpenCalendarNotification(it, loginState, verifiedCalendarRequest) }?.let { target ->
            navigateToTabRoot(2)
            teamCalendarViewModel.onEvent(TeamCalendarScreenEvent.OpenNotificationEvent(target.eventId))
            TeamCalendarNotificationNavigation.consume(target.requestId)
        }
    }
    LaunchedEffect(pendingFavoriteMatch?.requestId) {
        pendingFavoriteMatch?.let { target ->
            navigateToTabRoot(3)
            clubStatsBackStack.add(ClubDetailsRoute(target.clubId, target.platform, target.displayName))
            FavoriteMatchNotificationNavigation.consume(target.requestId)
        }
    }

    val tourViewModel: GuidedTourViewModel = rememberKoinGet()
    val tourStep = tourViewModel.state.step
    val tourTargets = remember { TourTargetRegistry() }
    SideEffect {
        tourTargets.active = tourStep?.target
        tourTargets.isTourRunning = tourStep != null
    }
    // Hosts are offered their own tour; the one for players stays available to them in the settings.
    val offeredTour = if (loginState.isHost) GuidedTour.HOST else GuidedTour.PLAYER
    val isVotingActive = pollViewModel.state.votingStatus.isVotingActive || potdViewModel.state.isVotingActive
    val canOfferTour = loginState.isPersonal &&
        privacyConsentViewModel.state.isConsentResolved &&
        !feedbackState.shouldShowPrompt &&
        pendingFavoriteMatch == null &&
        pendingCalendarNotification == null &&
        selectedTabIndex == 0 &&
        currentRoute == HomeScreenRoute &&
        // A player who opens the app to vote should get to vote first.
        (offeredTour == GuidedTour.HOST || !isVotingActive)
    LaunchedEffect(canOfferTour) {
        if (canOfferTour) tourViewModel.onEvent(GuidedTourEvent.Offer(offeredTour))
    }
    var wasTourShown by remember { mutableStateOf(false) }
    var wasTourInterrupted by remember { mutableStateOf(false) }
    LaunchedEffect(tourStep) {
        val destination = tourStep?.destination
        if (destination == null) {
            // The tour ends on the home screen, unless a notification is taking the user somewhere else.
            if (wasTourShown && !wasTourInterrupted) {
                homeBackStack.showTourDestination(TourDestination.HOME)
                selectedTabIndex = 0
            }
            wasTourShown = false
            wasTourInterrupted = false
            return@LaunchedEffect
        }
        wasTourShown = true
        if (destination.tab == AppTab.HOME) {
            homeBackStack.showTourDestination(destination)
            selectedTabIndex = 0
        } else {
            navigateToTabRoot(destination.tab.ordinal)
        }
    }
    // A notification may open another tab in the middle of the tour; the tour steps aside.
    LaunchedEffect(pendingFavoriteMatch, pendingCalendarNotification) {
        if (tourStep != null && (pendingFavoriteMatch != null || pendingCalendarNotification != null)) {
            wasTourInterrupted = true
            tourViewModel.onEvent(GuidedTourEvent.Postpone)
        }
    }

    val appBackgroundColor = MaterialTheme.colorScheme.background
    val bottomBarBackdrop = rememberLayerBackdrop()

    val feedbackPromptVisibility = remember { MutableTransitionState(false) }
    feedbackPromptVisibility.targetState = feedbackState.shouldShowPrompt

    if (feedbackPromptVisibility.currentState || feedbackPromptVisibility.targetState || !feedbackPromptVisibility.isIdle) {
        AnimatedFeedbackScreen(
            visibleState = feedbackPromptVisibility,
            viewModel = feedbackScreenViewModel,
            onDismiss = { feedbackScreenViewModel.onEvent(FeedbackScreenEvent.DismissPrompt) },
        )
        return
    }

    val fullScreen = remember { FullScreenController() }
    CompositionLocalProvider(LocalTourTargets provides tourTargets, LocalFullScreenController provides fullScreen) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                // Neither screen readers nor the Tab key may reach the app below the tour or the full-screen view.
                modifier = if (tourStep != null || fullScreen.isVisible) {
                    Modifier.clearAndSetSemantics {}.focusProperties { canFocus = false }
                } else {
                    Modifier
                },
                containerColor = appBackgroundColor,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    if (currentRoute != FeedbackRoute) {
                        AppTopBar(
                            currentRoute = currentRoute,
                            title = title,
                            showBackButton = showBackButton,
                            playerDetailTopBarTrendUi = playerDetailTopBarTrendUiState.value,
                            sessionViewModel = sessionViewModel,
                            pollViewModel = pollViewModel,
                            potdViewModel = potdViewModel,
                            onNavigateBack = { selectedBackStack.removeLastOrNull() },
                            onNavigateToHomeScreen = {
                                homeBackStack.clear()
                                homeBackStack.add(HomeScreenRoute)
                            },
                            onNavigateToProfile = {
                                if (homeBackStack.lastOrNull() != ProfileRoute) {
                                    homeBackStack.add(ProfileRoute)
                                }
                            },
                            onNavigateToClubSearch = { openClubSearch(clubStatsBackStack) },
                        )
                    }
                },
            ) { rootPadding ->
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavigationRail = maxWidth >= 840.dp && maxHeight >= 600.dp

                    CompositionLocalProvider(
                        LocalFloatingBottomBarInset provides if (useNavigationRail) 0.dp else floatingBottomBarReservedSpace(),
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            if (useNavigationRail && currentRoute != FeedbackRoute) {
                                AppNavigationRail(
                                    selectedTabIndex = selectedTabIndex,
                                    hasPendingEventVote = hasPendingCalendarVote,
                                    onSelectTab = { navigateToTabRoot(it) },
                                    modifier = Modifier.padding(rootPadding),
                                )
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                Box(modifier = Modifier.fillMaxSize().layerBackdrop(bottomBarBackdrop)) {
                                    when (selectedTabIndex) {
                                        0 ->
                                            HomeTabNavigation(
                                                backStack = homeBackStack,
                                                sessionViewModel = sessionViewModel,
                                                pollViewModel = pollViewModel,
                                                potdViewModel = potdViewModel,
                                                rootPadding = rootPadding,
                                                onNavigateToSummary = { selectedTabIndex = 1 },
                                                account = account,
                                                settingsScreenViewModel = settingsScreenViewModel,
                                                privacyConsentViewModel = privacyConsentViewModel,
                                                pendingCalendarEventCount = calendarInvitationCount(
                                                    calendarHomeState.pendingEventIds,
                                                    dismissedCalendarEventIds,
                                                ),
                                                upcomingCalendarEvents = calendarHomeState.upcomingAcceptedEvents,
                                                today = calendarHomeState.today,
                                                onNavigateToTeamCalendar = { navigateToTabRoot(2) },
                                                onDismissCalendarInvitation = {
                                                    dismissedCalendarEventIds = dismissedCalendarEventIds + calendarHomeState.pendingEventIds
                                                },
                                                onStartTour = { tourViewModel.onEvent(GuidedTourEvent.Replay(it)) },
                                            )

                                        1 ->
                                            SummaryTabNavigation(
                                                backStack = summaryBackStack,
                                                sessionViewModel = sessionViewModel,
                                                rootPadding = rootPadding,
                                                onPlayerDetailTopBarTrendChanged = { trendUi ->
                                                    playerDetailTopBarTrendUiState.value = trendUi
                                                },
                                            )

                                        2 ->
                                            TeamCalenderTabNavigation(
                                                backStack = teamCalenderBackStack,
                                                rootPadding = rootPadding,
                                                teamCalendarViewModel = teamCalendarViewModel,
                                            )

                                        3 ->
                                            ClubStatsTabNavigation(
                                                backStack = clubStatsBackStack,
                                                rootPadding = rootPadding,
                                            )
                                    }
                                }

                                if (!useNavigationRail && currentRoute != FeedbackRoute) {
                                    AppBottomBar(
                                        selectedTabIndex = selectedTabIndex,
                                        hasPendingEventVote = hasPendingCalendarVote,
                                        backdrop = bottomBarBackdrop,
                                        onSelectTab = { navigateToTabRoot(it) },
                                        modifier = Modifier.align(Alignment.BottomCenter),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            FullScreenHost(fullScreen)
            // The player tour shows an example invitation in this place.
            if (currentRoute != FeedbackRoute && tourStep?.tour != GuidedTour.PLAYER) {
                VotingInvitationOverlay(
                    modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding(),
                    pollViewModel = pollViewModel,
                    potdViewModel = potdViewModel,
                    playerName = loginState.selectedPlayer,
                    selectedTabIndex = selectedTabIndex,
                    isOnPollVoteScreen = currentRoute == SurveyScreenRoute,
                    isOnPotdVoteScreen = currentRoute == PotdVoteRoute,
                    dismissedPollId = dismissedPollId,
                    dismissedPotdId = dismissedPotdId,
                    onDismiss = { type, dismissalId ->
                        when (type) {
                            VotingInvitationType.POLL -> dismissedPollId = dismissalId
                            VotingInvitationType.POTD -> dismissedPotdId = dismissalId
                        }
                    },
                    onJoin = { type, dismissalId ->
                        when (type) {
                            VotingInvitationType.POLL -> {
                                dismissedPollId = dismissalId
                                navigateToVote(homeBackStack, SurveyScreenRoute)
                            }
                            VotingInvitationType.POTD -> {
                                dismissedPotdId = dismissalId
                                navigateToVote(homeBackStack, PotdVoteRoute)
                            }
                        }
                        selectedTabIndex = 0
                    },
                )
            }
            if (tourStep == PlayerTourStep.VOTING) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .tourTarget(TourTarget.VOTING_INVITATION_EXAMPLE)
                        .clearAndSetSemantics {},
                ) {
                    VotingInvitationBanner(
                        invitation = VotingInvitation(VotingInvitationType.POLL, roundId = "tour-example", secondsRemaining = 283),
                        onJoin = {},
                        onDismiss = {},
                    )
                }
            }
            if (tourStep != null) {
                NavigationBackHandler(
                    state = rememberNavigationEventState(NavigationEventInfo.None),
                    isBackEnabled = true,
                    onBackCompleted = {
                        val isWelcome = tourStep == tourStep.tour.steps.first()
                        tourViewModel.onEvent(if (isWelcome) GuidedTourEvent.Postpone else GuidedTourEvent.Previous)
                    },
                )
                GuidedTourOverlay(
                    step = tourStep,
                    teamName = ActiveClub.current.displayName,
                    targetBounds = tourStep.target?.let(tourTargets::boundsOf),
                    onEvent = tourViewModel::onEvent,
                )
            }
        }
    }
}

@Composable
private fun VotingInvitationOverlay(
    modifier: Modifier,
    pollViewModel: PollViewModel,
    potdViewModel: PotdViewModel,
    playerName: String,
    selectedTabIndex: Int,
    isOnPollVoteScreen: Boolean,
    isOnPotdVoteScreen: Boolean,
    dismissedPollId: String?,
    dismissedPotdId: String?,
    onDismiss: (VotingInvitationType, String) -> Unit,
    onJoin: (VotingInvitationType, String) -> Unit,
) {
    val pollState = pollViewModel.state
    val potdState = potdViewModel.state
    var nowMs by remember { mutableLongStateOf(Clock.System.now().toEpochMilliseconds()) }
    val invitations = activeVotingInvitations(pollState, potdState, playerName, nowMs)
    val nextDeadlineMs = listOfNotNull(
        pollState.pollEndTimeMs.takeIf { pollState.votingStatus.isVotingActive && it > 0L },
        potdState.potdEndTimeMs.takeIf { potdState.isVotingActive && it > 0L },
    ).minOrNull()
    val hasTimedInvitation = invitations.any { it.secondsRemaining != null }

    LaunchedEffect(nextDeadlineMs, hasTimedInvitation) {
        if (nextDeadlineMs == null || !hasTimedInvitation) return@LaunchedEffect

        while (true) {
            val currentTimeMs = Clock.System.now().toEpochMilliseconds()
            nowMs = currentTimeMs
            val remainingMs = nextDeadlineMs - currentTimeMs
            if (remainingMs <= 0L) break

            val millisUntilNextSecond = 1000L - currentTimeMs % 1000L
            delay(minOf(remainingMs, millisUntilNextSecond).milliseconds)
        }
    }

    Column(modifier = modifier) {
        invitations.forEach { invitation ->
            key(ActiveClub.current.key, invitation.type, invitation.roundId) {
                val dismissalId = "${ActiveClub.current.key}:${invitation.roundId}"
                val dismissed = when (invitation.type) {
                    VotingInvitationType.POLL -> dismissedPollId == dismissalId
                    VotingInvitationType.POTD -> dismissedPotdId == dismissalId
                }
                val alreadyVoting = selectedTabIndex == 0 &&
                    when (invitation.type) {
                        VotingInvitationType.POLL -> isOnPollVoteScreen
                        VotingInvitationType.POTD -> isOnPotdVoteScreen
                    }
                val analyticsKind = when (invitation.type) {
                    VotingInvitationType.POLL -> AnalyticsInvitation.POLL
                    VotingInvitationType.POTD -> AnalyticsInvitation.POTD
                }
                TrackInvitationVisibility(!dismissed && !alreadyVoting, analyticsKind, AnalyticsSource.NAVIGATION)
                AnimatedVisibility(
                    visible = !dismissed && !alreadyVoting,
                    enter = slideInVertically(animationSpec = tween(350), initialOffsetY = { -it }) +
                        expandVertically(animationSpec = tween(350), expandFrom = Alignment.Top),
                    exit = slideOutVertically(animationSpec = tween(250), targetOffsetY = { -it }) +
                        shrinkVertically(animationSpec = tween(250), shrinkTowards = Alignment.Top),
                ) {
                    Box(modifier = Modifier.padding(bottom = DimensionsImplementation.spacing.spacingXXS)) {
                        VotingInvitationBanner(
                            invitation = invitation,
                            onDismiss = {
                                trackInvitation(BannerAnalyticsEvent.DISMISSED, analyticsKind, AnalyticsSource.NAVIGATION)
                                onDismiss(invitation.type, dismissalId)
                            },
                            onJoin = {
                                trackInvitation(BannerAnalyticsEvent.JOIN_CLICKED, analyticsKind, AnalyticsSource.NAVIGATION)
                                onJoin(invitation.type, dismissalId)
                            },
                        )
                    }
                }
            }
        }
    }
}

internal fun navigateToVote(
    backStack: MutableList<NavKey>,
    route: NavKey,
) {
    val existingIndex = backStack.indexOf(route)
    if (existingIndex < 0) {
        backStack.add(route)
    } else {
        while (backStack.lastIndex > existingIndex) backStack.removeAt(backStack.lastIndex)
    }
}

internal fun openClubSearch(backStack: MutableList<NavKey>) {
    when (backStack.lastOrNull()) {
        ClubStatsRoute -> backStack.add(ClubSearchRoute)
        is ClubDetailsRoute -> {
            val existingSearchIndex = backStack.indexOf(ClubSearchRoute)
            if (existingSearchIndex < 0) {
                backStack.add(ClubSearchRoute)
            } else {
                while (backStack.lastIndex > existingSearchIndex) backStack.removeAt(backStack.lastIndex)
            }
        }
        else -> Unit
    }
}
