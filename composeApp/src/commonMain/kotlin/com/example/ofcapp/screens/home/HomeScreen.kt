package com.example.ofcapp.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PollEvent
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.firebase.PotdViewModel
import com.example.ofcapp.screens.login.LoginEvent
import com.example.ofcapp.screens.login.LoginViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.app_name_full
import ofcapp.composeapp.generated.resources.common_logout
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
    onLogout: () -> Unit,
    onNavigatePollVoteSubmittedWaiting: () -> Unit,
    pollViewModel: PollViewModel,
    potdViewModel: PotdViewModel,
    loginViewModel: LoginViewModel,
) {
    val pollState = pollViewModel.state
    val potdState = potdViewModel.state
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(pollState.currentPollId, pollState.isVotingActive) {
        pollViewModel.onEvent(PollEvent.RefreshVoteStatus)
    }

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
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.White,
                    ),
                title = { Text(stringResource(Res.string.app_name_full)) },
            )
        },
    ) { padding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(DimensionsImplementation.spacing.spacingS),
            shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
            color = Color.White,
            shadowElevation = DimensionsImplementation.spacing.spacing3XS,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(DimensionsImplementation.spacing.spacingS),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingM, Alignment.CenterVertically),
            ) {
                Text(
                    text = stringResource(Res.string.home_welcome, playerName),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(bottom = DimensionsImplementation.spacing.spacingL),
                )
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingM, Alignment.CenterVertically),
                ) {
                    PrimaryButton(
                        text =
                            if (pollState.isCurrentUserHost && !pollState.isVotingActive) {
                                stringResource(Res.string.home_start_poll)
                            } else {
                                stringResource(Res.string.home_join_poll)
                            },
                        onClick = {
                            if (pollState.isVotingActive && pollState.hasUserVoted) {
                                onNavigatePollVoteSubmittedWaiting()
                            } else {
                                onNavigateToPoll()
                            }
                        },
                        enabled = pollState.isCurrentUserHost || pollState.isVotingActive,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    PrimaryButton(
                        text =
                            if (potdState.isCurrentUserHost && !potdState.isVotingActive) {
                                stringResource(Res.string.home_start_potd)
                            } else {
                                stringResource(Res.string.home_join_potd)
                            },
                        onClick = onNavigateToPotd,
                        enabled = potdState.isCurrentUserHost || potdState.isVotingActive,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                SecondaryButton(
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(Res.string.common_logout),
                    onClick = handleLogout,
                    enabled = true,
                )
            }
        }
    }
}
