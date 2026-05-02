package com.example.ofcapp.application

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.screens.PollScreen
import com.example.ofcapp.screens.clubstats.OtisProClubStatsScreen
import com.example.ofcapp.screens.clubstats.OtisProClubStatsViewModel
import com.example.ofcapp.screens.home.HomeScreen
import com.example.ofcapp.screens.details.PlayerRatingsDetailScreen
import com.example.ofcapp.screens.details.PlayerRatingsDetailViewModel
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
data object SurveyScreenRoute

@Serializable
data object SummaryScreenRoute

@Serializable
data class PlayerRatingsDetailRoute(val playerName: String)

@Serializable
data object OtisProClubStatsRoute

@Composable
fun App() {
    MaterialTheme {
        val navController = rememberNavController()
        val pollViewModel = remember { PollViewModel() }

        NavHost(
            navController = navController,
            startDestination = HomeScreenRoute
        ) {
            composable<HomeScreenRoute> {
                HomeScreen(
                    onNavigateToPoll = {
                        navController.navigate(PollScreenRoute)
                    },
                    onNavigateToSummary = {
                        navController.navigate(SummaryScreenRoute)
                    },
                    onNavigateToOtisStats = {
                        navController.navigate(OtisProClubStatsRoute)
                    },
                    pollViewModel = pollViewModel
                )
            }
            composable<PollScreenRoute> {
                PollScreen(
                    onBack = {
                        navController.popBackStack()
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
            composable<SurveyScreenRoute> {
                val surveyViewModel = remember { SurveyScreenViewModel() }
                SurveyScreen(
                    onBack = {
                        navController.popBackStack()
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
                            popUpTo(SurveyScreenRoute) {
                                inclusive = true
                            }
                            launchSingleTop = true
                        }
                    },
                    viewModel = surveyViewModel
                )
            }
            composable<SummaryScreenRoute> {
                val summaryViewModel = remember { SummaryViewModel() }
                SummaryScreen(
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
                    viewModel = otisProClubStatsViewModel
                )
            }
        }
    }
}
