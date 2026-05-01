package com.example.ofcapp.application

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.screens.home.HomeScreen
import com.example.ofcapp.screens.PollScreen
import com.example.ofcapp.screens.survey.SurveyScreen
import kotlinx.serialization.Serializable

@Serializable
data object HomeScreenRoute

@Serializable
data object PollScreenRoute

@Serializable
data object SurveyScreenRoute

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
                    viewModel = pollViewModel
                )
            }
            composable<SurveyScreenRoute> {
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
                    viewModel = pollViewModel
                )
            }
        }
    }
}
