package com.example.ofcapp.screens.poll

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.poll_submit_success_title
import ofcapp.composeapp.generated.resources.poll_submit_wait_button_cancel_voting
import ofcapp.composeapp.generated.resources.poll_submit_wait_desc
import ofcapp.composeapp.generated.resources.poll_title
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PollVoteSubmittedWaitingScreen(
    time: Int,
    isHostUser: Boolean,
    onBack: () -> Unit,
    onCancelVoting: () -> Unit,
    onNavigationToSummaryClick: () -> Unit
) {

    LaunchedEffect(time) {
        if (time <= 0) {
            onNavigationToSummaryClick()
        }
    }

    Scaffold(
        containerColor = Color.White,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.poll_title)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = DimensionsImplementation.spacing.spacingS),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top,
        ) {
            Text(
                text = stringResource(Res.string.poll_submit_success_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))
            Text(
                text = stringResource(Res.string.poll_submit_wait_desc, time),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.weight(1f))
            PrimaryButton(
                modifier = Modifier.fillMaxWidth(),
                text = "Umfrageergebnisse einsehen",
                onClick = { onNavigationToSummaryClick() }
            )
            if (isHostUser) {
                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))
                SecondaryButton(
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(Res.string.poll_submit_wait_button_cancel_voting),
                    onClick = { onCancelVoting() }
                )
            }
        }
    }
}
