package com.example.ofcapp.application

import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import com.example.ofcapp.application.DesktopScreenSize.DESKTOP_CONTENT_WIDTH_FRACTION
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.AppConfigViewModel
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PollAction
import com.example.ofcapp.firebase.PollEvent
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.firebase.PotdAction
import com.example.ofcapp.firebase.PotdEvent
import com.example.ofcapp.firebase.PotdViewModel
import com.example.ofcapp.isDesktop
import com.example.ofcapp.screens.availability.AvailabilityAction
import com.example.ofcapp.screens.availability.AvailabilityActionState
import com.example.ofcapp.screens.availability.AvailabilityEvent
import com.example.ofcapp.screens.availability.AvailabilityScreen
import com.example.ofcapp.screens.availability.AvailabilityViewModel
import com.example.ofcapp.screens.availability.DatePickerScreen
import com.example.ofcapp.screens.availability.SummaryScreenVoting
import com.example.ofcapp.screens.availability.TimepickerScreen
import com.example.ofcapp.screens.clubstats.ClubStatsViewModel
import com.example.ofcapp.screens.clubstats.ProClubStatsScreen
import com.example.ofcapp.screens.clubstats.details.ClubPlayerDetailScreen
import com.example.ofcapp.screens.clubstats.details.PlayerDetailViewModel
import com.example.ofcapp.screens.home.HomeScreen
import com.example.ofcapp.screens.login.LoginScreen
import com.example.ofcapp.screens.login.LoginViewModel
import com.example.ofcapp.screens.poll.PollParticipantSelectionScreen
import com.example.ofcapp.screens.poll.PollScreen
import com.example.ofcapp.screens.poll.PollVoteSubmittedWaitingScreen
import com.example.ofcapp.screens.poll.playeroftheday.PotdParticipantSelectionScreen
import com.example.ofcapp.screens.poll.playeroftheday.PotdScreen
import com.example.ofcapp.screens.poll.playeroftheday.PotdVoteScreen
import com.example.ofcapp.screens.summary.SummaryScreen
import com.example.ofcapp.screens.summary.SummaryViewModel
import com.example.ofcapp.screens.summary.details.PlayerRatingsDetailScreen
import com.example.ofcapp.screens.summary.details.PlayerRatingsDetailViewModel
import com.example.ofcapp.screens.summary.details.PlayerTrendDirection
import com.example.ofcapp.screens.survey.SurveyScreen
import com.example.ofcapp.screens.survey.SurveyScreenViewModel
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppColors.SoftGreen
import com.example.ofcapp.utils.AppColors.SoftOrange
import com.example.ofcapp.utils.AppColors.SoftRed
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.AppTheme
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.a11y_availability
import ofcapp.composeapp.generated.resources.a11y_home
import ofcapp.composeapp.generated.resources.a11y_ofc
import ofcapp.composeapp.generated.resources.a11y_summary
import ofcapp.composeapp.generated.resources.app_name_full
import ofcapp.composeapp.generated.resources.app_session_loading
import ofcapp.composeapp.generated.resources.availability_title
import ofcapp.composeapp.generated.resources.date_picker_screen_title
import ofcapp.composeapp.generated.resources.nav_tab_availability
import ofcapp.composeapp.generated.resources.nav_tab_club_stats
import ofcapp.composeapp.generated.resources.nav_tab_home
import ofcapp.composeapp.generated.resources.nav_tab_summary
import ofcapp.composeapp.generated.resources.poll_end_action
import ofcapp.composeapp.generated.resources.poll_participant_selection_title
import ofcapp.composeapp.generated.resources.poll_title
import ofcapp.composeapp.generated.resources.potd_participants_title
import ofcapp.composeapp.generated.resources.potd_title
import ofcapp.composeapp.generated.resources.summary_screen_voting_availability_title
import ofcapp.composeapp.generated.resources.summary_title
import ofcapp.composeapp.generated.resources.timepicker_screen_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf

sealed interface AppRoute : NavKey

@Serializable
data object HomeScreenRoute : AppRoute

@Serializable
data object PollScreenRoute : AppRoute

@Serializable
data object PollParticipantSelectionRoute : AppRoute

@Serializable
data object AvailabilityScreenRoute : AppRoute

@Serializable
data object AvailabilityDatePickerRoute : AppRoute

@Serializable
data object AvailabilityTimePickerRoute : AppRoute

@Serializable
data object AvailabilitySummaryRoute : AppRoute

@Serializable
data object SurveyScreenRoute : AppRoute

@Serializable
data object PotdScreenRoute : AppRoute

@Serializable
data object PotdParticipantSelectionRoute : AppRoute

@Serializable
data object PotdVoteRoute : AppRoute

@Serializable
data object SummaryScreenRoute : AppRoute

@Serializable
data object PollVoteSubmittedWaitingScreenRoute : AppRoute

@Serializable
data class PlayerRatingsDetailRoute(val playerName: String) : AppRoute

@Serializable
data object ClubStatsRoute : AppRoute

@Serializable
data class OtisProClubPlayerDetailRoute(val playerName: String) : AppRoute

private val nav3Config =
    SavedStateConfiguration {
        serializersModule =
            SerializersModule {
                polymorphic(NavKey::class) {
                    subclass(HomeScreenRoute::class, HomeScreenRoute.serializer())
                    subclass(PollScreenRoute::class, PollScreenRoute.serializer())
                    subclass(
                        PollParticipantSelectionRoute::class,
                        PollParticipantSelectionRoute.serializer(),
                    )
                    subclass(AvailabilityScreenRoute::class, AvailabilityScreenRoute.serializer())
                    subclass(AvailabilityDatePickerRoute::class, AvailabilityDatePickerRoute.serializer())
                    subclass(AvailabilityTimePickerRoute::class, AvailabilityTimePickerRoute.serializer())
                    subclass(AvailabilitySummaryRoute::class, AvailabilitySummaryRoute.serializer())
                    subclass(SurveyScreenRoute::class, SurveyScreenRoute.serializer())
                    subclass(PotdScreenRoute::class, PotdScreenRoute.serializer())
                    subclass(PotdParticipantSelectionRoute::class, PotdParticipantSelectionRoute.serializer())
                    subclass(PotdVoteRoute::class, PotdVoteRoute.serializer())
                    subclass(SummaryScreenRoute::class, SummaryScreenRoute.serializer())
                    subclass(PlayerRatingsDetailRoute::class, PlayerRatingsDetailRoute.serializer())
                    subclass(ClubStatsRoute::class, ClubStatsRoute.serializer())
                    subclass(OtisProClubPlayerDetailRoute::class, OtisProClubPlayerDetailRoute.serializer())
                }
            }
    }

private data class PlayerDetailTopBarTrendUi(val value: String, val valueColor: Color, val trend: PlayerTrendDirection?)

enum class AppTab(val labelRes: StringResource, val contentDescriptionRes: StringResource, val icon: @Composable (String) -> Unit) {
    HOME(Res.string.nav_tab_home, Res.string.a11y_home, { desc ->
        Icon(Icons.Default.Home, contentDescription = desc)
    }),
    SUMMARY(Res.string.nav_tab_summary, Res.string.a11y_summary, { desc ->
        Icon(Icons.Default.Assessment, contentDescription = desc)
    }),
    AVAILABILITY(Res.string.nav_tab_availability, Res.string.a11y_availability, { desc ->
        Icon(Icons.Default.Gamepad, contentDescription = desc)
    }),
    OTIS(Res.string.nav_tab_club_stats, Res.string.a11y_ofc, { desc ->
        Icon(Icons.Default.SportsSoccer, contentDescription = desc)
    }),
}

@Composable
private fun AppScreenContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val isDesktopTarget = remember { isDesktop() }

    Box(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier =
            if (isDesktopTarget) {
                Modifier
                    .fillMaxWidth(DESKTOP_CONTENT_WIDTH_FRACTION)
                    .fillMaxHeight()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp)
            } else {
                Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 16.dp)
            },
        ) {
            content()
        }
    }
}

@Composable
fun App(openAvailabilitySignal: Int = 0) {
    AppTheme {
        val appConfigViewModel: AppConfigViewModel = rememberKoinGet()
        val appConfigState by appConfigViewModel.uiState.collectAsState()

        LaunchedEffect(Unit) {
            appConfigViewModel.startMonitoringAppStatus()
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
            AppMainContent(openAvailabilitySignal = openAvailabilitySignal)

            if (!appConfigState.isAppActive) {
                AppDisabledOverlay()
            }
        }
    }
}

@Composable
private fun AppMainContent(openAvailabilitySignal: Int = 0) {
    val loginViewModel: LoginViewModel = rememberKoinGet()
    val loginState = loginViewModel.state

    if (!loginState.isSessionResolved) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(Res.string.app_session_loading))
            }
        }
        return
    }

    if (!loginState.isLoggedIn) {
        AppScreenContainer {
            LoginScreen(
                viewModel = loginViewModel,
                onLoginSuccess = {},
            )
        }
        return
    }

    MainTabs(
        loginViewModel = loginViewModel,
        openAvailabilitySignal = openAvailabilitySignal,
    )
}

@Composable
private fun AppDisabledOverlay() {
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
            text = "Testzeitraum beendet",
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
) {
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val pollViewModel: PollViewModel = rememberKoinGet()
    val potdViewModel: PotdViewModel = rememberKoinGet()
    val availabilityViewModel: AvailabilityViewModel = rememberKoinGet()
    val availabilityState = availabilityViewModel.state
    val hasPendingAvailabilityVote = availabilityState.votingStatus.isAvailabilityActive && !availabilityState.votingStatus.hasUserVoted

    val homeBackStack = rememberNavBackStack(nav3Config, HomeScreenRoute)
    val summaryBackStack = rememberNavBackStack(nav3Config, SummaryScreenRoute)
    val clubStatsBackStack = rememberNavBackStack(nav3Config, ClubStatsRoute)
    val availabilityBackStack = rememberNavBackStack(nav3Config, AvailabilityScreenRoute)

    val selectedBackStack =
        when (selectedTabIndex) {
            0 -> homeBackStack
            1 -> summaryBackStack
            2 -> availabilityBackStack
            3 -> clubStatsBackStack
            else -> homeBackStack
        }
    val currentRoute = selectedBackStack.lastOrNull() as? AppRoute
    val showBackButton = selectedBackStack.size > 1
    val playerDetailTopBarTrendUiState = remember { mutableStateOf<PlayerDetailTopBarTrendUi?>(null) }
    val title =
        when (val route = currentRoute) {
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
            is PlayerRatingsDetailRoute -> route.playerName
            ClubStatsRoute -> ActiveClub.current.displayName
            is OtisProClubPlayerDetailRoute -> route.playerName
            AvailabilityScreenRoute -> stringResource(Res.string.availability_title)
            AvailabilityDatePickerRoute -> stringResource(Res.string.date_picker_screen_title)
            AvailabilityTimePickerRoute -> stringResource(Res.string.timepicker_screen_title)
            AvailabilitySummaryRoute -> stringResource(Res.string.summary_screen_voting_availability_title)
            null -> ""
        }

    fun navigateToTabRoot(tabIndex: Int) {
        val tabRoot =
            when (tabIndex) {
                0 -> HomeScreenRoute
                1 -> SummaryScreenRoute
                2 -> AvailabilityScreenRoute
                3 -> ClubStatsRoute
                else -> return
            }

        val targetBackStack =
            when (tabIndex) {
                0 -> homeBackStack
                1 -> summaryBackStack
                2 -> availabilityBackStack
                3 -> clubStatsBackStack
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

    Scaffold(
        containerColor = appBackgroundColor,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (currentRoute != null) {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = appBackgroundColor),
                    title = {
                        if (currentRoute is PlayerRatingsDetailRoute) {
                            Column(
                                modifier = Modifier.wrapContentWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                val trendUi = playerDetailTopBarTrendUiState.value
                                val iconColor =
                                    when (trendUi?.trend) {
                                        PlayerTrendDirection.UP -> SoftGreen
                                        PlayerTrendDirection.FLAT -> SoftOrange
                                        PlayerTrendDirection.DOWN -> SoftRed
                                        null -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }

                                Text(
                                    text = title,
                                    textAlign = TextAlign.Center,
                                )
                                Row(
                                    modifier = Modifier.wrapContentWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = trendUi?.value ?: "-",
                                        style = AppTextStyles.headlineSmallBlack(),
                                        color = trendUi?.valueColor ?: MaterialTheme.colorScheme.onSurface,
                                    )
                                    Icon(
                                        imageVector =
                                        when (trendUi?.trend) {
                                            PlayerTrendDirection.UP -> {
                                                Icons.AutoMirrored.Filled.TrendingUp
                                            }

                                            PlayerTrendDirection.DOWN -> {
                                                Icons.AutoMirrored.Filled.TrendingDown
                                            }

                                            else -> {
                                                Icons.AutoMirrored.Filled.TrendingFlat
                                            }
                                        },
                                        contentDescription = null,
                                        tint = iconColor,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .background(iconColor.copy(alpha = 0.1f), CircleShape)
                                            .padding(DimensionsImplementation.spacing.spacing3XS),
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = title,
                                textAlign = TextAlign.Center,
                            )
                        }
                    },
                    navigationIcon = {
                        if (showBackButton) {
                            IconButton(onClick = { selectedBackStack.removeLastOrNull() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                            }
                        }
                    },
                    actions = {
                        when (currentRoute) {
                            SurveyScreenRoute -> {
                                val pollState = pollViewModel.state
                                val isEndLoading =
                                    pollState.actionState is com.example.ofcapp.firebase.PollActionState.Loading &&
                                        pollState.actionState.action == PollAction.END_POLL
                                if (pollState.isCurrentUserHost && pollState.votingStatus.isVotingActive) {
                                    TextButton(
                                        onClick = { pollViewModel.onEvent(PollEvent.EndPollAsHost) },
                                        enabled = !isEndLoading,
                                    ) {
                                        Text(stringResource(Res.string.poll_end_action))
                                    }
                                }
                            }

                            PotdScreenRoute,
                            PotdVoteRoute,
                            -> {
                                val potdState = potdViewModel.state
                                val isEndLoading =
                                    potdState.actionState is com.example.ofcapp.firebase.PotdActionState.Loading &&
                                        potdState.actionState.action == PotdAction.END_POTD
                                if (potdState.isCurrentUserHost && potdState.isVotingActive) {
                                    TextButton(
                                        onClick = { potdViewModel.onEvent(PotdEvent.EndPotdAsHost) },
                                        enabled = !isEndLoading,
                                    ) {
                                        Text(stringResource(Res.string.poll_end_action))
                                    }
                                }
                            }

                            else -> Unit
                        }
                    },
                )
            }
        },
        bottomBar = {
            val isDark = androidx.compose.foundation.isSystemInDarkTheme()
            val navBarContainerColor = if (isDark) MaterialTheme.colorScheme.surface else AppColors.PrimaryGreenContainer
            NavigationBar(
                containerColor = navBarContainerColor,
                windowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Bottom),
            ) {
                AppTab.entries.forEachIndexed { index, tab ->
                    val isAvailabilityTab = tab == AppTab.AVAILABILITY
                    val emphasizeAvailabilityTab = isAvailabilityTab && hasPendingAvailabilityVote

                    NavigationBarItem(
                        selected = selectedTabIndex == index,
                        onClick = { navigateToTabRoot(index) },
                        icon = {
                            if (isAvailabilityTab) {
                                BadgedBox(
                                    badge = {
                                        if (emphasizeAvailabilityTab) {
                                            Box(
                                                modifier =
                                                Modifier
                                                    .size(10.dp)
                                                    .background(AppColors.AccentBlue, CircleShape),
                                            )
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Gamepad,
                                        contentDescription = stringResource(tab.contentDescriptionRes),
                                        tint = LocalContentColor.current,
                                    )
                                }
                            } else {
                                tab.icon(stringResource(tab.contentDescriptionRes))
                            }
                        },
                        colors =
                        NavigationBarItemDefaults.colors(
                            indicatorColor = if (isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
                            selectedIconColor = if (isDark) AppColors.PrimaryGreenLight else AppColors.PrimaryGreen,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        label = {
                            Text(
                                text = stringResource(tab.labelRes),
                                fontWeight = FontWeight.Normal,
                            )
                        },
                    )
                }
            }
        },
    ) { rootPadding ->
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
                )

            1 ->
                SummaryTabNavigation(
                    backStack = summaryBackStack,
                    loginViewModel = loginViewModel,
                    rootPadding = rootPadding,
                    onPlayerDetailTopBarTrendChanged = { trendUi -> playerDetailTopBarTrendUiState.value = trendUi },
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
}

@Composable
private fun HomeTabNavigation(
    backStack: NavBackStack<NavKey>,
    loginViewModel: LoginViewModel,
    pollViewModel: PollViewModel,
    potdViewModel: PotdViewModel,
    availabilityViewModel: AvailabilityViewModel,
    onNavigateToSummary: () -> Unit,
    rootPadding: PaddingValues,
) {
    val loginState = loginViewModel.state

    val decorators =
        listOf<NavEntryDecorator<NavKey>>(
            rememberSaveableStateHolderNavEntryDecorator(),
        )

    val entryProvider =
        entryProvider<NavKey> {
            entry<HomeScreenRoute> {
                HomeScreen(
                    playerName = loginState.selectedPlayer,
                    onNavigateToPoll = { backStack.add(PollScreenRoute) },
                    onNavigateToPotd = { backStack.add(PotdScreenRoute) },
                    onLogout = {
                        backStack.clear()
                        backStack.add(HomeScreenRoute)
                    },
                    pollViewModel = pollViewModel,
                    potdViewModel = potdViewModel,
                    loginViewModel = loginViewModel,
                    onNavigatePollVoteSubmittedWaiting = { backStack.add(PollVoteSubmittedWaitingScreenRoute) },
                )
            }
            entry<PollVoteSubmittedWaitingScreenRoute> {
                PollVoteSubmittedWaitingScreen(
                    onCancelVoting = { pollViewModel.onEvent(PollEvent.EndPollAsHost) },
                    onNavigationToSummaryClick = { onNavigateToSummary() },
                    time = pollViewModel.state.votingStatus.timeLeftSeconds,
                    isHostUser = pollViewModel.state.isCurrentUserHost,
                )
            }

            entry<AvailabilityScreenRoute> {
                AvailabilityScreen(
                    viewModel = availabilityViewModel,
                )
            }

            entry<PollScreenRoute> {
                PollScreen(
                    onNavigateToParticipantSelection = {
                        backStack.add(PollParticipantSelectionRoute)
                    },
                    onNavigateToSurveyScreen = {
                        backStack.add(SurveyScreenRoute)
                    },
                    viewModel = pollViewModel,
                )
            }

            entry<PollParticipantSelectionRoute> {
                PollParticipantSelectionScreen(
                    onPollStarted = {
                        backStack.add(SurveyScreenRoute)
                    },
                    viewModel = pollViewModel,
                )
            }

            entry<SurveyScreenRoute> {
                val surveyViewModel: SurveyScreenViewModel = rememberKoinGet()
                SurveyScreen(
                    onSubmitVoting = {
                        pollViewModel.onEvent(PollEvent.RefreshVoteStatus)
                        backStack.clear()
                        backStack.add(HomeScreenRoute)
                        onNavigateToSummary()
                    },
                    viewModel = surveyViewModel,
                )
            }

            entry<PotdScreenRoute> {
                PotdScreen(
                    onNavigateToParticipantSelection = { backStack.add(PotdParticipantSelectionRoute) },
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
private fun SummaryTabNavigation(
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
                val detailViewModel: PlayerRatingsDetailViewModel =
                    rememberKoinGet(route.playerName)
                val detailState = detailViewModel.state

                // Beim Verlassen der Detailseite TopBar-Zusatzinfo zurücksetzen.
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
                    // Während initialem Laden keine Platzhalter-Zahl (0.0) in der TopBar anzeigen.
                    if (detailState.isLoading && detailState.monthGroups.isEmpty()) {
                        onPlayerDetailTopBarTrendChanged(null)
                        return@LaunchedEffect
                    }

                    // Wenn keine Einträge existieren, ebenfalls keinen künstlichen 0.0-Wert anzeigen.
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
private fun ClubStatsTabNavigation(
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
                        backStack.add(OtisProClubPlayerDetailRoute(playerName))
                    },
                    viewModel = clubStatsViewModel,
                )
            }

            entry<OtisProClubPlayerDetailRoute> { route ->
                val detailViewModel: PlayerDetailViewModel =
                    rememberKoinGet(route.playerName)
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
private fun AvailabilityTabNavigation(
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
                )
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

@Composable
private inline fun <reified T : Any> rememberKoinGet(): T {
    val resolved: T = koinInject()
    return remember(resolved) { resolved }
}

@Composable
private inline fun <reified T : Any> rememberKoinGet(param: String): T {
    val resolved: T = koinInject { parametersOf(param) }
    return remember(param, resolved) { resolved }
}
