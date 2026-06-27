package com.example.ofcapp.application

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.rememberNavBackStack
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.config.AppConfigEvent
import com.example.ofcapp.config.AppConfigViewModel
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.firebase.PotdViewModel
import com.example.ofcapp.screens.availability.AvailabilityViewModel
import com.example.ofcapp.screens.feedback.FeedbackScreen
import com.example.ofcapp.screens.feedback.FeedbackScreenViewModel
import com.example.ofcapp.screens.login.LoginScreen
import com.example.ofcapp.screens.login.LoginViewModel
import com.example.ofcapp.screens.onboarding.AppTourEvent
import com.example.ofcapp.screens.onboarding.AppTourScreen
import com.example.ofcapp.screens.onboarding.AppTourViewModel
import com.example.ofcapp.screens.onboarding.googleanalytics.PrivacyConsentEvent
import com.example.ofcapp.screens.onboarding.googleanalytics.PrivacyConsentSheet
import com.example.ofcapp.screens.onboarding.googleanalytics.PrivacyConsentViewModel
import com.example.ofcapp.screens.settings.ProfileThemeMode
import com.example.ofcapp.screens.settings.SettingsScreenViewModel
import com.example.ofcapp.screens.survey.SurveyScreenViewModel
import com.example.ofcapp.screens.whatsnew.NewInTheAppEvent
import com.example.ofcapp.screens.whatsnew.NewInTheAppScreen
import com.example.ofcapp.screens.whatsnew.NewInTheAppViewModel
import com.example.ofcapp.utils.AppTheme
import com.example.ofcapp.utils.SyncSystemBarAppearance
import com.example.ofcapp.utils.rememberKoinGet
import com.kashif_e.backdrop.backdrops.layerBackdrop
import com.kashif_e.backdrop.backdrops.rememberLayerBackdrop
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.app_name_full
import ofcapp.composeapp.generated.resources.app_session_loading
import ofcapp.composeapp.generated.resources.availability_title
import ofcapp.composeapp.generated.resources.date_picker_screen_title
import ofcapp.composeapp.generated.resources.login_host_password_gate_title
import ofcapp.composeapp.generated.resources.poll_participant_selection_title
import ofcapp.composeapp.generated.resources.poll_title
import ofcapp.composeapp.generated.resources.potd_participants_title
import ofcapp.composeapp.generated.resources.potd_title
import ofcapp.composeapp.generated.resources.settings_title
import ofcapp.composeapp.generated.resources.summary_screen_voting_availability_title
import ofcapp.composeapp.generated.resources.summary_title
import ofcapp.composeapp.generated.resources.timepicker_screen_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun App(openAvailabilitySignal: Int = 0) {
    val settingsScreenViewModel: SettingsScreenViewModel = rememberKoinGet()
    val profileSettingsState = settingsScreenViewModel.state
    val resolvedDarkTheme =
        when (profileSettingsState.themeMode) {
            ProfileThemeMode.SYSTEM -> isSystemInDarkTheme()
            ProfileThemeMode.LIGHT -> false
            ProfileThemeMode.DARK -> true
        }

    SyncSystemBarAppearance(darkTheme = resolvedDarkTheme)

    AppTheme(darkTheme = resolvedDarkTheme) {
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
                settingsScreenViewModel = settingsScreenViewModel,
            )

            if (!appConfigState.isAppActive) {
                AppMaintenanceModeOverlay()
            }
        }
    }
}

@Composable
private fun AppMainContent(
    openAvailabilitySignal: Int = 0,
    settingsScreenViewModel: SettingsScreenViewModel,
) {
    val tourViewModel: AppTourViewModel = rememberKoinGet()
    val tourState = tourViewModel.state
    val privacyConsentViewModel: PrivacyConsentViewModel = rememberKoinGet()
    val privacyConsentState = privacyConsentViewModel.state
    val whatsNewViewModel: NewInTheAppViewModel = rememberKoinGet()
    val whatsNewState = whatsNewViewModel.state

    val loginViewModel: LoginViewModel = rememberKoinGet()
    val loginState = loginViewModel.state

    LaunchedEffect(privacyConsentState.isConsentResolved, privacyConsentState.isAnalyticsEnabled) {
        AnalyticsManager.setTrackingEnabled(privacyConsentState.isConsentResolved && privacyConsentState.isAnalyticsEnabled)
    }

    // Onboarding-Tour beim ersten Start anzeigen – VOR der Session-Prüfung,
    // damit der Splash-Screen nicht stört. Hier kein Consent nötig.
    if (tourState.isFirstLaunch) {
        AppScreenContainer {
            AppTourScreen(
                onFinishTour = { tourViewModel.onEvent(AppTourEvent.MarkTourCompleted) },
            )
        }
        return
    }

    // Haupt-Inhalt ohne frühe returns, damit das ConsentSheet stabil darunter liegen kann.
    when {
        !loginState.isSessionResolved -> {
            Surface(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(Res.string.app_session_loading))
                }
            }
        }

        !loginState.isLoggedIn -> {
            AppScreenContainer {
                LoginScreen(
                    viewModel = loginViewModel,
                    onLoginSuccess = {},
                )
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
                loginViewModel = loginViewModel,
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
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun MainTabs(
    loginViewModel: LoginViewModel,
    openAvailabilitySignal: Int = 0,
    privacyConsentViewModel: PrivacyConsentViewModel,
    settingsScreenViewModel: SettingsScreenViewModel,
) {
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val pollViewModel: PollViewModel = rememberKoinGet()
    val potdViewModel: PotdViewModel = rememberKoinGet()
    val surveyScreenViewModel: SurveyScreenViewModel = rememberKoinGet()
    val availabilityViewModel: AvailabilityViewModel = rememberKoinGet()
    val feedbackScreenViewModel: FeedbackScreenViewModel = rememberKoinGet()
    val feedbackState = feedbackScreenViewModel.state

    val availabilityState = availabilityViewModel.state
    val hasPendingAvailabilityVote =
        availabilityState.votingStatus.isAvailabilityActive && !availabilityState.votingStatus.hasUserVoted

    val homeBackStack = rememberNavBackStack(appNav3Config, HomeScreenRoute)
    val summaryBackStack = rememberNavBackStack(appNav3Config, SummaryScreenRoute)
    val clubStatsBackStack = rememberNavBackStack(appNav3Config, ClubStatsRoute)
    val availabilityBackStack = rememberNavBackStack(appNav3Config, AvailabilityScreenRoute)
    val profileBackStack = rememberNavBackStack(appNav3Config, ProfileRoute)

    val selectedBackStack =
        when (selectedTabIndex) {
            0 -> homeBackStack
            1 -> summaryBackStack
            2 -> availabilityBackStack
            3 -> clubStatsBackStack
            4 -> profileBackStack
            else -> homeBackStack
        }

    val currentRoute = selectedBackStack.lastOrNull() as? AppRoute
    val showBackButton = selectedBackStack.size > 1
    val playerDetailTopBarTrendUiState = remember { mutableStateOf<PlayerDetailTopBarTrendUi?>(null) }

    val title =
        when (currentRoute) {
            HomeScreenRoute -> stringResource(Res.string.app_name_full)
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
            ClubStatsRoute -> LoginSessionStore.currentClubDisplayName
            is ProClubPlayerDetailRoute -> currentRoute.playerName
            AvailabilityScreenRoute -> stringResource(Res.string.availability_title)
            AvailabilityDatePickerRoute -> stringResource(Res.string.date_picker_screen_title)
            AvailabilityTimePickerRoute -> stringResource(Res.string.timepicker_screen_title)
            AvailabilitySummaryRoute -> stringResource(Res.string.summary_screen_voting_availability_title)
            TeamCalendarRoute -> "Team Kalender"
            HostPasswordOverviewRoute -> stringResource(Res.string.login_host_password_gate_title)
            ProfileRoute -> stringResource(Res.string.settings_title)
            null -> ""
        }

    fun navigateToTabRoot(tabIndex: Int) {
        val tabRoot =
            when (tabIndex) {
                0 -> HomeScreenRoute
                1 -> SummaryScreenRoute
                2 -> AvailabilityScreenRoute
                3 -> ClubStatsRoute
                4 -> ProfileRoute
                else -> return
            }

        val targetBackStack =
            when (tabIndex) {
                0 -> homeBackStack
                1 -> summaryBackStack
                2 -> availabilityBackStack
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

    val appBackgroundColor = MaterialTheme.colorScheme.background
    val bottomBarBackdrop = rememberLayerBackdrop()

    if (feedbackState.shouldShowPrompt) {
        FeedbackScreen(
            viewModel = feedbackScreenViewModel,
        )
        return
    }

    Scaffold(
        containerColor = appBackgroundColor,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            AppTopBar(
                currentRoute = currentRoute,
                title = title,
                showBackButton = showBackButton,
                appBackgroundColor = appBackgroundColor,
                playerDetailTopBarTrendUi = playerDetailTopBarTrendUiState.value,
                loginViewModel = loginViewModel,
                pollViewModel = pollViewModel,
                potdViewModel = potdViewModel,
                surveyScreenViewModel = surveyScreenViewModel,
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
            )
        },
    ) { rootPadding ->
        CompositionLocalProvider(LocalFloatingBottomBarInset provides FloatingBottomBarReservedSpace) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxSize().layerBackdrop(bottomBarBackdrop)) {
                    when (selectedTabIndex) {
                        0 ->
                            HomeTabNavigation(
                                backStack = homeBackStack,
                                loginViewModel = loginViewModel,
                                pollViewModel = pollViewModel,
                                potdViewModel = potdViewModel,
                                availabilityViewModel = availabilityViewModel,
                                rootPadding = rootPadding,
                                onNavigateToSummary = { selectedTabIndex = 1 },
                                settingsScreenViewModel = settingsScreenViewModel,
                                privacyConsentViewModel = privacyConsentViewModel,
                            )

                        1 ->
                            SummaryTabNavigation(
                                backStack = summaryBackStack,
                                loginViewModel = loginViewModel,
                                rootPadding = rootPadding,
                                onPlayerDetailTopBarTrendChanged = { trendUi ->
                                    playerDetailTopBarTrendUiState.value = trendUi
                                },
                            )

                        2 ->
                            AvailabilityTabNavigation(
                                backStack = availabilityBackStack,
                                availabilityViewModel = availabilityViewModel,
                                rootPadding = rootPadding,
                            )

                        3 ->
                            ClubStatsTabNavigation(
                                backStack = clubStatsBackStack,
                                rootPadding = rootPadding,
                            )
                    }
                }

                AppBottomBar(
                    selectedTabIndex = selectedTabIndex,
                    hasPendingAvailabilityVote = hasPendingAvailabilityVote,
                    backdrop = bottomBarBackdrop,
                    onSelectTab = { navigateToTabRoot(it) },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}
