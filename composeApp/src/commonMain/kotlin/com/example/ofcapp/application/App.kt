package com.example.ofcapp.application

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.screens.PollScreen
import com.example.ofcapp.screens.clubstats.details.OtisProClubPlayerDetailScreen
import com.example.ofcapp.screens.clubstats.details.OtisProClubPlayerDetailViewModel
import com.example.ofcapp.screens.clubstats.OtisProClubStatsScreen
import com.example.ofcapp.screens.clubstats.OtisProClubStatsViewModel
import com.example.ofcapp.screens.home.HomeScreen
import com.example.ofcapp.screens.details.PlayerRatingsDetailScreen
import com.example.ofcapp.screens.details.PlayerRatingsDetailViewModel
import com.example.ofcapp.screens.login.LoginScreen
import com.example.ofcapp.screens.login.LoginViewModel
import com.example.ofcapp.screens.poll.PollParticipantSelectionScreen
import com.example.ofcapp.screens.summary.SummaryScreen
import com.example.ofcapp.screens.summary.SummaryViewModel
import com.example.ofcapp.screens.survey.SurveyScreen
import com.example.ofcapp.screens.survey.SurveyScreenViewModel
import kotlinx.serialization.Serializable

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

@Serializable
data object LoginScreenRoute

@Composable
fun App() {
    MaterialTheme {
        val loginViewModel = remember { LoginViewModel() }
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
            return@MaterialTheme
        }

        val navController = rememberNavController()
        val pollViewModel = remember(loginState.isLoggedIn, loginState.selectedPlayer) { PollViewModel() }

        LaunchedEffect(loginState.isLoggedIn) {
            if (!loginState.isLoggedIn) {
                navController.navigate(LoginScreenRoute) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }

        NavHost(
            navController = navController,
            startDestination = if (loginState.isLoggedIn) HomeScreenRoute else LoginScreenRoute
        ) {
            composable<LoginScreenRoute> {
                LoginScreen(
                    viewModel = loginViewModel,
                    onLoginSuccess = {
                        navController.navigate(HomeScreenRoute) {
                            popUpTo(LoginScreenRoute) {
                                inclusive = true
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable<HomeScreenRoute> {
                HomeScreen(
                    playerName = loginState.selectedPlayer,
                    onNavigateToPoll = {
                        navController.navigate(PollScreenRoute)
                    },
                    onNavigateToSummary = {
                        navController.navigate(SummaryScreenRoute)
                    },
                    onNavigateToOtisStats = {
                        navController.navigate(OtisProClubStatsRoute)
                    },
                    onLogout = {
                        navController.navigate(LoginScreenRoute) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    pollViewModel = pollViewModel,
                    loginViewModel = loginViewModel
                )
            }
            composable<PollScreenRoute> {
                PollScreen(
                    onBack = {
                        navController.popBackStack()
                    },
                    onNavigateToParticipantSelection = {
                        navController.navigate(PollParticipantSelectionRoute) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToSurveyScreen = {
                        navController.navigate(SurveyScreenRoute) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToSummaryScreen = {
                        navController.navigate(SummaryScreenRoute) {
                            launchSingleTop = true
                        }
                    },
                    viewModel = pollViewModel
                )
            }
            composable<PollParticipantSelectionRoute> {
                PollParticipantSelectionScreen(
                    onBack = {
                        navController.popBackStack()
                    },
                    onPollStarted = {
                        navController.navigate(SurveyScreenRoute) {
                            popUpTo(PollParticipantSelectionRoute) {
                                inclusive = true
                            }
                            launchSingleTop = true
                        }
                    },
                    viewModel = pollViewModel
                )
            }
            composable<SurveyScreenRoute> {
                val surveyViewModel = remember { SurveyScreenViewModel() }
                SurveyScreen(
                    onBack = {
                        navController.navigate(HomeScreenRoute) {
                            popUpTo(HomeScreenRoute) {
                                inclusive = false
                            }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToPollScreen = {
                        navController.navigate(PollScreenRoute) {
                            popUpTo(SurveyScreenRoute) {
                                inclusive = true
                            }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToSummaryScreen = {
                        navController.navigate(SummaryScreenRoute) {
                            launchSingleTop = true
                        }
                    },
                    viewModel = surveyViewModel
                )
            }
            composable<SummaryScreenRoute> {
                val summaryViewModel = remember { SummaryViewModel() }
                SummaryScreen(
                    currentPlayerName = loginState.selectedPlayer,
                    onBack = {
                        navController.popBackStack()
                    },
                    onNavigateToPlayerDetails = { playerName ->
                        navController.navigate(PlayerRatingsDetailRoute(playerName))
                    },
                    viewModel = summaryViewModel
                )
            }
            composable<PlayerRatingsDetailRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<PlayerRatingsDetailRoute>()
                val detailViewModel = remember(route.playerName) {
                    PlayerRatingsDetailViewModel(playerName = route.playerName)
                }
                PlayerRatingsDetailScreen(
                    onBack = {
                        navController.popBackStack()
                    },
                    viewModel = detailViewModel
                )
            }
            composable<OtisProClubStatsRoute> {
                val otisProClubStatsViewModel = remember { OtisProClubStatsViewModel() }
                OtisProClubStatsScreen(
                    onBack = {
                        navController.popBackStack()
                    },
                    onNavigateToPlayerDetails = { playerName ->
                        navController.navigate(OtisProClubPlayerDetailRoute(playerName))
                    },
                    viewModel = otisProClubStatsViewModel
                )
            }
            composable<OtisProClubPlayerDetailRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<OtisProClubPlayerDetailRoute>()
                val detailViewModel = remember(route.playerName) {
                    OtisProClubPlayerDetailViewModel(playerName = route.playerName)
                }
                OtisProClubPlayerDetailScreen(
                    onBack = {
                        navController.popBackStack()
                    },
                    viewModel = detailViewModel
                )
            }
        }
    }
}
