package com.example.ofcapp.application

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.screens.PollScreen
import com.example.ofcapp.screens.clubstats.OtisProClubStatsScreen
import com.example.ofcapp.screens.clubstats.OtisProClubStatsViewModel
import com.example.ofcapp.screens.clubstats.details.OtisProClubPlayerDetailScreen
import com.example.ofcapp.screens.clubstats.details.OtisProClubPlayerDetailViewModel
import com.example.ofcapp.screens.details.PlayerRatingsDetailScreen
import com.example.ofcapp.screens.details.PlayerRatingsDetailViewModel
import com.example.ofcapp.screens.home.HomeScreen
import com.example.ofcapp.screens.login.LoginScreen
import com.example.ofcapp.screens.login.LoginViewModel
import com.example.ofcapp.screens.poll.PollParticipantSelectionScreen
import com.example.ofcapp.screens.summary.SummaryScreen
import com.example.ofcapp.screens.summary.SummaryViewModel
import com.example.ofcapp.screens.survey.SurveyScreen
import com.example.ofcapp.screens.survey.SurveyScreenViewModel
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf

@Serializable
data object HomeScreenRoute

@Serializable
data object PollScreenRoute

@Serializable
data object PollParticipantSelectionRoute

@Serializable
data object SurveyScreenRoute

@Serializable
data object SummaryScreenRoute

@Serializable
data class PlayerRatingsDetailRoute(val playerName: String)

@Serializable
data object OtisProClubStatsRoute

@Serializable
data class OtisProClubPlayerDetailRoute(val playerName: String)

enum class AppTab(val label: String, val icon: @Composable () -> Unit) {
    HOME("Home", { Icon(Icons.Default.Home, contentDescription = "Home") }),
    SUMMARY("Summary", { Icon(Icons.Default.Assessment, contentDescription = "Summary") }),
    OTIS("Club Stats", { Icon(Icons.Default.SportsSoccer, contentDescription = "OFC") })
}

@Composable
fun App() {
    val loginViewModel: LoginViewModel = koinInject()
    val loginState = loginViewModel.state

    if (!loginState.isSessionResolved) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("Session wird geladen...")
            }
        }
        return
    }

    if (!loginState.isLoggedIn) {
        LoginScreen(
            viewModel = loginViewModel,
            onLoginSuccess = {}
        )
        return
    }

    MainTabs(loginViewModel = loginViewModel)
}

@Composable
private fun MainTabs(loginViewModel: LoginViewModel) {
    val selectedTabIndex = remember { mutableIntStateOf(0) }
    val pollViewModel: PollViewModel = koinInject()

    val homeNavController = rememberNavController()
    val summaryNavController = rememberNavController()
    val otisNavController = rememberNavController()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTabIndex.intValue == index,
                        onClick = { selectedTabIndex.intValue = index },
                        icon = tab.icon,
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) {
        when (selectedTabIndex.intValue) {
            0 -> HomeTabNavigation(
                navController = homeNavController,
                loginViewModel = loginViewModel,
                pollViewModel = pollViewModel,
            )

            1 -> SummaryTabNavigation(
                navController = summaryNavController,
                loginViewModel = loginViewModel,
            )

            2 -> ClubStatsTabNavigation(
                navController = otisNavController,
            )
        }
    }
}

@Composable
private fun HomeTabNavigation(
    navController: NavHostController,
    loginViewModel: LoginViewModel,
    pollViewModel: PollViewModel,
) {
    val loginState = loginViewModel.state

    NavHost(
        navController = navController,
        startDestination = HomeScreenRoute,
        modifier = Modifier
            .fillMaxSize()
            .padding(PaddingValues(bottom = 56.dp))
    ) {
        composable<HomeScreenRoute> {
            HomeScreen(
                playerName = loginState.selectedPlayer,
                onNavigateToPoll = { navController.navigate(PollScreenRoute) },
                onLogout = { navController.popBackStack(HomeScreenRoute, false) },
                pollViewModel = pollViewModel,
                loginViewModel = loginViewModel
            )
        }

        composable<PollScreenRoute> {
            PollScreen(
                onBack = { navController.popBackStack() },
                onNavigateToParticipantSelection = {
                    navController.navigate(PollParticipantSelectionRoute)
                },
                onNavigateToSurveyScreen = {
                    navController.navigate(SurveyScreenRoute)
                },
                onNavigateToSummaryScreen = {
                    navController.popBackStack(HomeScreenRoute, false)
                },
                viewModel = pollViewModel
            )
        }

        composable<PollParticipantSelectionRoute> {
            PollParticipantSelectionScreen(
                onBack = { navController.popBackStack() },
                onPollStarted = {
                    navController.navigate(SurveyScreenRoute) {
                        popUpTo(PollParticipantSelectionRoute) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                viewModel = pollViewModel
            )
        }

        composable<SurveyScreenRoute> {
            val surveyViewModel: SurveyScreenViewModel = koinInject()
            SurveyScreen(
                onBack = {
                    navController.navigate(HomeScreenRoute) {
                        popUpTo(HomeScreenRoute) { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onNavigateToPollScreen = {
                    navController.navigate(PollScreenRoute) {
                        popUpTo(SurveyScreenRoute) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onNavigateToSummaryScreen = {
                    navController.popBackStack(HomeScreenRoute, false)
                },
                viewModel = surveyViewModel
            )
        }
    }
}

@Composable
private fun SummaryTabNavigation(
    navController: NavHostController,
    loginViewModel: LoginViewModel,
) {
    val loginState = loginViewModel.state

    NavHost(
        navController = navController,
        startDestination = SummaryScreenRoute,
        modifier = Modifier
            .fillMaxSize()
            .padding(PaddingValues(bottom = 56.dp))
    ) {
        composable<SummaryScreenRoute> {
            val summaryViewModel: SummaryViewModel = koinInject()
            SummaryScreen(
                currentPlayerName = loginState.selectedPlayer,
                onNavigateToPlayerDetails = { playerName ->
                    navController.navigate(PlayerRatingsDetailRoute(playerName))
                },
                viewModel = summaryViewModel
            )
        }

        composable<PlayerRatingsDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<PlayerRatingsDetailRoute>()
            val detailViewModel: PlayerRatingsDetailViewModel =
                koinInject { parametersOf(route.playerName) }
            PlayerRatingsDetailScreen(
                onBack = { navController.popBackStack() },
                viewModel = detailViewModel
            )
        }
    }
}

@Composable
private fun ClubStatsTabNavigation(
    navController: NavHostController,
) {
    NavHost(
        navController = navController,
        startDestination = OtisProClubStatsRoute,
        modifier = Modifier
            .fillMaxSize()
            .padding(PaddingValues(bottom = 56.dp))
    ) {
        composable<OtisProClubStatsRoute> {
            val otisProClubStatsViewModel: OtisProClubStatsViewModel = koinInject()
            OtisProClubStatsScreen(
                onNavigateToPlayerDetails = { playerName ->
                    navController.navigate(OtisProClubPlayerDetailRoute(playerName))
                },
                viewModel = otisProClubStatsViewModel
            )
        }

        composable<OtisProClubPlayerDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<OtisProClubPlayerDetailRoute>()
            val detailViewModel: OtisProClubPlayerDetailViewModel =
                koinInject { parametersOf(route.playerName) }
            OtisProClubPlayerDetailScreen(
                onBack = { navController.popBackStack() },
                viewModel = detailViewModel
            )
        }
    }
}
