package com.example.ofcapp.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.screens.availability.AvailabilityViewModel
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.firebase.PotdViewModel
import com.example.ofcapp.screens.login.LoginEvent
import com.example.ofcapp.screens.login.LoginViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.home_join_availability
import ofcapp.composeapp.generated.resources.app_name
import ofcapp.composeapp.generated.resources.common_logout
import ofcapp.composeapp.generated.resources.home_start_availability
import ofcapp.composeapp.generated.resources.home_join_poll
import ofcapp.composeapp.generated.resources.home_join_potd
import ofcapp.composeapp.generated.resources.home_start_poll
import ofcapp.composeapp.generated.resources.home_start_potd
import ofcapp.composeapp.generated.resources.home_welcome
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    playerName: String,
    onNavigateToPoll: () -> Unit,
    onNavigateToPotd: () -> Unit,
    onNavigateToAvailability: () -> Unit,
    onLogout: () -> Unit,
    pollViewModel: PollViewModel,
    potdViewModel: PotdViewModel,
    availabilityViewModel: AvailabilityViewModel,
    loginViewModel: LoginViewModel
) {
    val pollState = pollViewModel.state
    val potdState = potdViewModel.state
    val availabilityState = availabilityViewModel.state
    val coroutineScope = rememberCoroutineScope()

    val handleLogout = {
        coroutineScope.launch {
            loginViewModel.onEvent(LoginEvent.Logout)
            delay(200)
            onLogout()
        }
        Unit
    }

    Scaffold(
        containerColor = Color.White,
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                ),
                title = { Text(stringResource(Res.string.app_name)) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = DimensionsImplementation.spacing.spacingM),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(Res.string.home_welcome, playerName),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(bottom = DimensionsImplementation.spacing.spacingL)
                )

                PrimaryButton(
                    text = if (pollState.isCurrentUserHost && !pollState.isVotingActive) {
                        stringResource(Res.string.home_start_poll)
                    } else {
                        stringResource(Res.string.home_join_poll)
                    },
                    onClick = onNavigateToPoll,
                    enabled = pollState.isCurrentUserHost || pollState.isVotingActive,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))

                PrimaryButton(
                    text = if (availabilityState.isCurrentUserHost && !availabilityState.isAvailabilityActive) {
                        stringResource(Res.string.home_start_availability)
                    } else {
                        stringResource(Res.string.home_join_availability)
                    },
                    onClick = onNavigateToAvailability,
                    enabled = availabilityState.isCurrentUserHost || availabilityState.isAvailabilityActive,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))

                PrimaryButton(
                    text = if (potdState.isCurrentUserHost && !potdState.isVotingActive) {
                        stringResource(Res.string.home_start_potd)
                    } else {
                        stringResource(Res.string.home_join_potd)
                    },
                    onClick = onNavigateToPotd,
                    enabled = potdState.isCurrentUserHost || potdState.isVotingActive,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.weight(1f))

            SecondaryButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.common_logout),
                onClick = handleLogout,
                enabled = true
            )
        }
    }
}
