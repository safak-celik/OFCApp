package com.example.ofcapp.application

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.ofcapp.analytics.AnalyticsInvitation
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.AnalyticsSource
import com.example.ofcapp.analytics.BannerAnalyticsEvent
import com.example.ofcapp.analytics.TrackInvitationVisibility
import com.example.ofcapp.analytics.trackInvitation
import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.AppConfigEvent
import com.example.ofcapp.config.AppConfigViewModel
import com.example.ofcapp.demo.DemoTeam
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.feature.account.domain.PersonalAccountRepository
import com.example.ofcapp.feature.account.domain.ProviderSignInLaunchers
import com.example.ofcapp.feature.account.presentation.PersonalAccountMode
import com.example.ofcapp.feature.account.presentation.PersonalAccountRoot
import com.example.ofcapp.feature.account.presentation.PersonalAccountViewModel
import com.example.ofcapp.feature.account.presentation.deletion.AccountDeletionRoot
import com.example.ofcapp.feature.account.presentation.deletion.AccountDeletionViewModel
import com.example.ofcapp.feature.poll.presentation.PollViewModel
import com.example.ofcapp.feature.poll.presentation.playeroftheday.PotdViewModel
import com.example.ofcapp.feature.team.domain.membership.ActiveTeamRepository
import com.example.ofcapp.feature.team.presentation.details.TeamDetailsRoot
import com.example.ofcapp.feature.team.presentation.details.TeamDetailsViewModel
import com.example.ofcapp.feature.team.presentation.hub.TeamHubRoot
import com.example.ofcapp.feature.team.presentation.hub.TeamHubViewModel
import com.example.ofcapp.feature.team.presentation.hub.TeamOpenError
import com.example.ofcapp.feature.team.presentation.invitation.RedeemInvitationRoot
import com.example.ofcapp.feature.team.presentation.invitation.RedeemInvitationViewModel
import com.example.ofcapp.feature.team.presentation.invitation.TeamInvitationsRoot
import com.example.ofcapp.feature.team.presentation.invitation.TeamInvitationsViewModel
import com.example.ofcapp.feature.team.presentation.registration.TeamRegistrationRoot
import com.example.ofcapp.feature.team.presentation.registration.TeamRegistrationViewModel
import com.example.ofcapp.notifications.FavoriteMatchNotificationNavigation
import com.example.ofcapp.notifications.SyncFavoriteMatchSubscriptions
import com.example.ofcapp.presentation.feedback.AnimatedFeedbackScreen
import com.example.ofcapp.presentation.feedback.FeedbackScreenEvent
import com.example.ofcapp.presentation.feedback.FeedbackScreenViewModel
import com.example.ofcapp.presentation.home.components.calendarInvitationCount
import com.example.ofcapp.presentation.home.components.pendingCalendarEventIds
import com.example.ofcapp.presentation.home.components.upcomingAcceptedCalendarEvents
import com.example.ofcapp.presentation.login.welcome.WelcomeScreen
import com.example.ofcapp.presentation.onboarding.AppTourEvent
import com.example.ofcapp.presentation.onboarding.AppTourScreen
import com.example.ofcapp.presentation.onboarding.AppTourViewModel
import com.example.ofcapp.presentation.onboarding.googleanalytics.PrivacyConsentEvent
import com.example.ofcapp.presentation.onboarding.googleanalytics.PrivacyConsentSheet
import com.example.ofcapp.presentation.onboarding.googleanalytics.PrivacyConsentViewModel
import com.example.ofcapp.presentation.settings.ProfileThemeMode
import com.example.ofcapp.presentation.settings.SettingsScreenViewModel
import com.example.ofcapp.presentation.teamcalendar.CalendarEventUiModel
import com.example.ofcapp.presentation.teamcalendar.TeamCalendarScreenViewModel
import com.example.ofcapp.presentation.whatsnew.NewInTheAppEvent
import com.example.ofcapp.presentation.whatsnew.NewInTheAppScreen
import com.example.ofcapp.presentation.whatsnew.NewInTheAppViewModel
import com.example.ofcapp.utils.AppTheme
import com.example.ofcapp.utils.SyncSystemBarAppearance
import com.example.ofcapp.utils.appScreenTransition
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ScreenPreviews
import com.example.ofcapp.utils.rememberKoinGet
import com.kashif_e.backdrop.backdrops.layerBackdrop
import com.kashif_e.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.account_delete_title
import ofcapp.composeapp.generated.resources.app_session_loading
import ofcapp.composeapp.generated.resources.auth_title_account
import ofcapp.composeapp.generated.resources.auth_title_join
import ofcapp.composeapp.generated.resources.club_search_title
import ofcapp.composeapp.generated.resources.feedback_prompt_title
import ofcapp.composeapp.generated.resources.login_welcome_personal_account
import ofcapp.composeapp.generated.resources.poll_participant_selection_title
import ofcapp.composeapp.generated.resources.poll_title
import ofcapp.composeapp.generated.resources.potd_participants_title
import ofcapp.composeapp.generated.resources.potd_title
import ofcapp.composeapp.generated.resources.register_team_back
import ofcapp.composeapp.generated.resources.settings_experimental_title
import ofcapp.composeapp.generated.resources.settings_title
import ofcapp.composeapp.generated.resources.summary_title
import ofcapp.composeapp.generated.resources.team_hub_details
import ofcapp.composeapp.generated.resources.team_hub_title
import ofcapp.composeapp.generated.resources.team_inv_title
import ofcapp.composeapp.generated.resources.team_redeem_title
import ofcapp.composeapp.generated.resources.team_reg_title
import ofcapp.composeapp.generated.resources.welcome_choice_sign_in
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun App(
    openAvailabilitySignal: Int = 0,
    signInProviders: ProviderSignInLaunchers = ProviderSignInLaunchers(),
) {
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

        Box(modifier = Modifier.fillMaxSize()) {
            AppMainContent(
                openAvailabilitySignal = openAvailabilitySignal,
                signInProviders = signInProviders,
                settingsScreenViewModel = settingsScreenViewModel,
                darkTheme = resolvedDarkTheme,
            )

            if (!appConfigState.isAppActive && !(DemoTeam.enabled && (!LoginSessionStore.isLoggedIn || DemoTeam.isSession))) {
                AppMaintenanceModeOverlay()
            }
        }
    }
}

@Composable
private fun AppMainContent(
    openAvailabilitySignal: Int = 0,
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
    SyncFavoriteMatchSubscriptions(sessionState.isLoggedIn, sessionState.selectedClubKey, sessionState.selectedPlayer)
    var authEntryScreen by rememberSaveable { mutableStateOf(AuthEntryScreen.WELCOME) }
    val teamRegistrationViewModel: TeamRegistrationViewModel = rememberKoinGet()
    val redeemInvitationViewModel: RedeemInvitationViewModel = rememberKoinGet()

    // Invitation entered before sign-in; redeemed automatically once the account is verified.
    var pendingInvitationCode by rememberSaveable { mutableStateOf<String?>(null) }
    var redeemReturnScreen by rememberSaveable { mutableStateOf(AuthEntryScreen.WELCOME) }
    // Chosen on the welcome screen; consumed once the account is ready so revisiting the account screen does not jump.
    var authIntent by rememberSaveable { mutableStateOf<AuthIntent?>(null) }
    var invitationsTeamId by rememberSaveable { mutableStateOf("") }
    var invitationsTeamName by rememberSaveable { mutableStateOf("") }

    val personalAccountRepository: PersonalAccountRepository = rememberKoinGet()
    val activeTeamRepository: ActiveTeamRepository = rememberKoinGet()
    val personalTeamSessions: PersonalTeamSessions = rememberKoinGet()
    val activeTeam by activeTeamRepository.activeTeam.collectAsState()
    var isStartupResolved by remember { mutableStateOf(false) }
    var teamOpenError by remember { mutableStateOf<TeamOpenError?>(null) }

    // On start and after leaving a team: verified accounts go to their teams and reopen the stored team.
    LaunchedEffect(sessionState.isLoggedIn) {
        if (sessionState.isLoggedIn) return@LaunchedEffect
        val account = personalAccountRepository.currentAccount().getOrNull()
        when {
            account == null -> Unit
            !account.isEmailVerified -> authEntryScreen = AuthEntryScreen.ACCOUNT
            else -> {
                if (authEntryScreen == AuthEntryScreen.WELCOME || authEntryScreen == AuthEntryScreen.ACCOUNT) {
                    authEntryScreen = AuthEntryScreen.TEAM_HUB
                }
                activeTeamRepository.restore()
            }
        }
        isStartupResolved = true
    }

    // Selecting (or restoring) a team opens the main app in that team's context.
    LaunchedEffect(activeTeam, sessionState.isLoggedIn) {
        val team = activeTeam ?: return@LaunchedEffect
        if (sessionState.isLoggedIn) return@LaunchedEffect
        personalTeamSessions.activate(team)
            .onSuccess { session ->
                teamOpenError = null
                sessionViewModel.enter(session)
            }
            .onFailure { error ->
                teamOpenError = if (error is TeamBlockedException) TeamOpenError.BLOCKED else TeamOpenError.FAILED
                activeTeamRepository.clear()
            }
    }

    LaunchedEffect(privacyConsentState.isConsentResolved, privacyConsentState.isAnalyticsEnabled) {
        AnalyticsManager.setTrackingEnabled(privacyConsentState.isConsentResolved && privacyConsentState.isAnalyticsEnabled)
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
            Surface(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(Res.string.app_session_loading))
                }
            }
        }

        !sessionState.isLoggedIn -> {
            AuthEntryScaffold(
                currentScreen = authEntryScreen,
                intent = authIntent,
                journeyStep = when {
                    authIntent == AuthIntent.REGISTER_TEAM && authEntryScreen == AuthEntryScreen.ACCOUNT -> AuthJourney.registerAccount
                    authIntent == AuthIntent.REGISTER_TEAM && authEntryScreen == AuthEntryScreen.TEAM_REGISTRATION -> AuthJourney.registerClub
                    authIntent == AuthIntent.JOIN_WITH_CODE && authEntryScreen == AuthEntryScreen.REDEEM_INVITATION -> AuthJourney.joinCode
                    authIntent == AuthIntent.JOIN_WITH_CODE && authEntryScreen == AuthEntryScreen.ACCOUNT -> AuthJourney.joinAccount
                    else -> null
                },
                onBackToWelcome = {
                    when (authEntryScreen) {
                        AuthEntryScreen.TEAM_REGISTRATION -> if (!teamRegistrationViewModel.back()) {
                            teamRegistrationViewModel.reset()
                            authIntent = null
                            authEntryScreen = AuthEntryScreen.TEAM_HUB
                        }
                        AuthEntryScreen.TEAM_HUB -> authEntryScreen = AuthEntryScreen.ACCOUNT
                        AuthEntryScreen.TEAM_DETAILS -> authEntryScreen = AuthEntryScreen.TEAM_HUB
                        AuthEntryScreen.TEAM_INVITATIONS -> authEntryScreen = AuthEntryScreen.TEAM_DETAILS
                        AuthEntryScreen.REDEEM_INVITATION -> {
                            redeemInvitationViewModel.reset()
                            if (redeemReturnScreen == AuthEntryScreen.WELCOME) authIntent = null
                            authEntryScreen = redeemReturnScreen
                        }
                        AuthEntryScreen.ACCOUNT -> {
                            pendingInvitationCode = null
                            if (authIntent == AuthIntent.JOIN_WITH_CODE) {
                                // Back to the code step of the same journey.
                                redeemReturnScreen = AuthEntryScreen.WELCOME
                                authEntryScreen = AuthEntryScreen.REDEEM_INVITATION
                            } else {
                                authIntent = null
                                authEntryScreen = AuthEntryScreen.WELCOME
                            }
                        }
                        AuthEntryScreen.ACCOUNT_DELETION -> authEntryScreen = AuthEntryScreen.ACCOUNT
                        AuthEntryScreen.WELCOME -> Unit
                    }
                },
            ) { screen ->
                AppScreenContainer {
                    when (screen) {
                        AuthEntryScreen.WELCOME -> {
                            WelcomeScreen(
                                onSignInClick = {
                                    authIntent = AuthIntent.SIGN_IN
                                    authEntryScreen = AuthEntryScreen.ACCOUNT
                                },
                                onRegisterTeamClick = {
                                    authIntent = AuthIntent.REGISTER_TEAM
                                    authEntryScreen = AuthEntryScreen.ACCOUNT
                                },
                                onInvitationClick = {
                                    authIntent = AuthIntent.JOIN_WITH_CODE
                                    redeemReturnScreen = AuthEntryScreen.WELCOME
                                    authEntryScreen = AuthEntryScreen.REDEEM_INVITATION
                                },
                                onDemoClick = if (DemoTeam.enabled) sessionViewModel::startDemo else null,
                            )
                        }
                        AuthEntryScreen.ACCOUNT -> {
                            val personalAccountViewModel: PersonalAccountViewModel = rememberKoinGet()
                            PersonalAccountRoot(
                                viewModel = personalAccountViewModel,
                                preferredMode = if (authIntent == AuthIntent.SIGN_IN || authIntent == null) {
                                    PersonalAccountMode.SIGN_IN
                                } else {
                                    PersonalAccountMode.REGISTER
                                },
                                providers = signInProviders,
                                onAccountVerified = {
                                    val code = pendingInvitationCode
                                    when {
                                        code != null -> {
                                            pendingInvitationCode = null
                                            authIntent = null
                                            redeemReturnScreen = AuthEntryScreen.TEAM_HUB
                                            authEntryScreen = AuthEntryScreen.REDEEM_INVITATION
                                            redeemInvitationViewModel.resume(code)
                                        }
                                        // Account ready: continue straight with the club selection (step 2 of 2).
                                        authIntent == AuthIntent.REGISTER_TEAM -> authEntryScreen = AuthEntryScreen.TEAM_REGISTRATION
                                        authIntent != null -> {
                                            authIntent = null
                                            authEntryScreen = AuthEntryScreen.TEAM_HUB
                                        }
                                    }
                                },
                                onOpenTeams = { authEntryScreen = AuthEntryScreen.TEAM_HUB },
                                onDeleteAccount = { authEntryScreen = AuthEntryScreen.ACCOUNT_DELETION },
                            )
                        }
                        AuthEntryScreen.ACCOUNT_DELETION -> {
                            val accountDeletionViewModel: AccountDeletionViewModel = rememberKoinGet()
                            AccountDeletionRoot(
                                viewModel = accountDeletionViewModel,
                                providers = signInProviders,
                                onDeleted = {
                                    activeTeamRepository.clear()
                                    pendingInvitationCode = null
                                    authEntryScreen = AuthEntryScreen.WELCOME
                                },
                            )
                        }
                        AuthEntryScreen.TEAM_HUB -> {
                            val teamHubViewModel: TeamHubViewModel = rememberKoinGet()
                            TeamHubRoot(
                                viewModel = teamHubViewModel,
                                openError = teamOpenError,
                                onOpenDetails = { team ->
                                    invitationsTeamId = team.teamId
                                    invitationsTeamName = team.displayName
                                    authEntryScreen = AuthEntryScreen.TEAM_DETAILS
                                },
                                onRegisterTeam = { authEntryScreen = AuthEntryScreen.TEAM_REGISTRATION },
                                onRedeemInvitation = {
                                    redeemReturnScreen = AuthEntryScreen.TEAM_HUB
                                    authEntryScreen = AuthEntryScreen.REDEEM_INVITATION
                                },
                            )
                        }
                        AuthEntryScreen.TEAM_DETAILS -> {
                            val teamDetailsViewModel: TeamDetailsViewModel = rememberKoinGet()
                            TeamDetailsRoot(
                                viewModel = teamDetailsViewModel,
                                teamId = invitationsTeamId,
                                teamName = invitationsTeamName,
                                onManageInvitations = { authEntryScreen = AuthEntryScreen.TEAM_INVITATIONS },
                                onTeamClosed = { authEntryScreen = AuthEntryScreen.TEAM_HUB },
                            )
                        }
                        AuthEntryScreen.TEAM_INVITATIONS -> {
                            val teamInvitationsViewModel: TeamInvitationsViewModel = rememberKoinGet()
                            TeamInvitationsRoot(
                                viewModel = teamInvitationsViewModel,
                                teamId = invitationsTeamId,
                                teamName = invitationsTeamName,
                            )
                        }
                        AuthEntryScreen.REDEEM_INVITATION -> {
                            RedeemInvitationRoot(
                                viewModel = redeemInvitationViewModel,
                                onAccountRequired = { code ->
                                    pendingInvitationCode = code
                                    authEntryScreen = AuthEntryScreen.ACCOUNT
                                },
                                onFinished = {
                                    redeemInvitationViewModel.reset()
                                    authEntryScreen = AuthEntryScreen.TEAM_HUB
                                },
                            )
                        }
                        AuthEntryScreen.TEAM_REGISTRATION -> {
                            TeamRegistrationRoot(
                                viewModel = teamRegistrationViewModel,
                                onFinished = {
                                    authIntent = null
                                    teamRegistrationViewModel.reset()
                                    authEntryScreen = AuthEntryScreen.TEAM_HUB
                                },
                            )
                        }
                    }
                }
            }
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

            MainTabs(
                sessionViewModel = sessionViewModel,
                onDeleteAccount = {
                    // Leave the team first; the deletion flow runs outside the main app.
                    authEntryScreen = AuthEntryScreen.ACCOUNT_DELETION
                    sessionViewModel.logout()
                },
                openAvailabilitySignal = openAvailabilitySignal,
                privacyConsentViewModel = privacyConsentViewModel,
                settingsScreenViewModel = settingsScreenViewModel,
            )
        }
    }

    // ConsentSheet stabil nach dem Inhalts-Block – unabhängig von Login-Zustand sichtbar.
    if (!privacyConsentState.isConsentResolved) {
        PrivacyConsentSheet(
            onAccept = { privacyConsentViewModel.onEvent(PrivacyConsentEvent.AcceptAnalytics) },
            onDecline = { privacyConsentViewModel.onEvent(PrivacyConsentEvent.DeclineAnalytics) },
        )
    }
}

private enum class AuthEntryScreen {
    WELCOME,
    ACCOUNT,
    TEAM_HUB,
    TEAM_REGISTRATION,
    TEAM_DETAILS,
    TEAM_INVITATIONS,
    REDEEM_INVITATION,
    ACCOUNT_DELETION,
}

private data class CalendarHomeState(
    val pendingEventIds: Set<String> = emptySet(),
    val upcomingAcceptedEvents: List<CalendarEventUiModel> = emptyList(),
    val today: LocalDate,
)

@Composable
private fun AuthEntryScaffold(
    currentScreen: AuthEntryScreen,
    onBackToWelcome: () -> Unit,
    intent: AuthIntent? = null,
    journeyStep: JourneyStep? = null,
    content: @Composable (AuthEntryScreen) -> Unit,
) {
    val title =
        when (currentScreen) {
            AuthEntryScreen.WELCOME -> ""
            AuthEntryScreen.ACCOUNT -> stringResource(
                when (intent) {
                    AuthIntent.SIGN_IN -> Res.string.welcome_choice_sign_in
                    AuthIntent.REGISTER_TEAM -> Res.string.team_reg_title
                    AuthIntent.JOIN_WITH_CODE -> Res.string.auth_title_join
                    null -> Res.string.auth_title_account
                },
            )
            AuthEntryScreen.TEAM_REGISTRATION -> stringResource(Res.string.team_reg_title)
            AuthEntryScreen.TEAM_HUB -> stringResource(Res.string.team_hub_title)
            AuthEntryScreen.TEAM_DETAILS -> stringResource(Res.string.team_hub_details)
            AuthEntryScreen.TEAM_INVITATIONS -> stringResource(Res.string.team_inv_title)
            AuthEntryScreen.REDEEM_INVITATION -> stringResource(
                if (intent == AuthIntent.JOIN_WITH_CODE) Res.string.auth_title_join else Res.string.team_redeem_title,
            )
            AuthEntryScreen.ACCOUNT_DELETION -> stringResource(Res.string.account_delete_title)
        }

    // System back (Android gesture/button) takes the same step back as the arrow in the top bar.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = currentScreen != AuthEntryScreen.WELCOME,
        onBackCompleted = onBackToWelcome,
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (currentScreen != AuthEntryScreen.WELCOME) {
                Column {
                    CenterAlignedTopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                        title = { Text(text = title) },
                        navigationIcon = {
                            IconButton(onClick = onBackToWelcome) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(Res.string.register_team_back),
                                )
                            }
                        },
                    )
                    journeyStep?.let { JourneyStepBanner(step = it) }
                }
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            AnimatedContent(
                targetState = currentScreen,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    appScreenTransition(forward = targetState.ordinal > initialState.ordinal)
                },
                label = "AuthEntryScreenTransition",
            ) { targetScreen ->
                content(targetScreen)
            }
        }
    }
}

@Composable
private fun AppMaintenanceModeOverlay() {
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier =
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {},
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Aktuell finden Wartungsarbeiten statt. Bitte versuche es später erneut",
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

@ScreenPreviews
@Composable
private fun AuthEntryScaffoldPreview() {
    AppPreview {
        AuthEntryScaffold(currentScreen = AuthEntryScreen.ACCOUNT, onBackToWelcome = {}) {
            AppScreenContainer {
                Text(text = stringResource(Res.string.login_welcome_personal_account), style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

@Composable
private fun MainTabs(
    sessionViewModel: TeamSessionViewModel,
    openAvailabilitySignal: Int = 0,
    privacyConsentViewModel: PrivacyConsentViewModel,
    settingsScreenViewModel: SettingsScreenViewModel,
    onDeleteAccount: () -> Unit,
) {
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val pollViewModel: PollViewModel = rememberKoinGet()
    val potdViewModel: PotdViewModel = rememberKoinGet()
    val teamCalendarViewModel: TeamCalendarScreenViewModel = rememberKoinGet()
    val feedbackScreenViewModel: FeedbackScreenViewModel = rememberKoinGet()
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
    val hasPendingAvailabilityVote = calendarHomeState.pendingEventIds.isNotEmpty()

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
            TeamCalenderScreenRoute -> "Team-Calender"
            ProfileRoute -> stringResource(Res.string.settings_title)
            ExperimentalSettingsRoute -> stringResource(Res.string.settings_experimental_title)
            FeedbackRoute -> stringResource(Res.string.feedback_prompt_title)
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

    LaunchedEffect(openAvailabilitySignal) {
        if (openAvailabilitySignal > 0) {
            navigateToTabRoot(2)
        }
    }

    val pendingFavoriteMatch by FavoriteMatchNotificationNavigation.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pendingFavoriteMatch?.requestId) {
        pendingFavoriteMatch?.let { target ->
            if (!DemoTeam.isSession) {
                navigateToTabRoot(3)
                clubStatsBackStack.add(ClubDetailsRoute(target.clubId, target.platform, target.displayName))
                FavoriteMatchNotificationNavigation.consume(target.requestId)
            }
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

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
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
                                hasPendingEventVote = hasPendingAvailabilityVote,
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
                                            onDeleteAccount = onDeleteAccount,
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
                                    hasPendingEventVote = hasPendingAvailabilityVote,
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
        if (currentRoute != FeedbackRoute) {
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
