package com.example.ofcapp.presentation.login.welcome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.AuthAnalyticsEvent
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.components.AppStateHeader
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ScreenPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.login_welcome_description
import ofcapp.composeapp.generated.resources.login_welcome_invitation
import ofcapp.composeapp.generated.resources.login_welcome_title
import ofcapp.composeapp.generated.resources.welcome_account
import ofcapp.composeapp.generated.resources.welcome_demo
import org.jetbrains.compose.resources.stringResource

@Composable
fun WelcomeScreen(
    onAccountClick: () -> Unit,
    onInvitationClick: () -> Unit,
    onDemoClick: (() -> Unit)? = null,
) {
    TrackScreenView(AnalyticsScreen.WELCOME)
    WelcomeScreenContent(
        onAccountClick = {
            AnalyticsManager.logEvent(AuthAnalyticsEvent.ACCOUNT_CLICKED)
            onAccountClick()
        },
        onInvitationClick = {
            AnalyticsManager.logEvent(AuthAnalyticsEvent.INVITATION_CLICKED)
            onInvitationClick()
        },
        onDemoClick = onDemoClick?.let { demo ->
            {
                AnalyticsManager.logEvent(AuthAnalyticsEvent.DEMO_CLICKED)
                demo()
            }
        },
    )
}

@Composable
private fun WelcomeScreenContent(
    onAccountClick: () -> Unit,
    onInvitationClick: () -> Unit,
    onDemoClick: (() -> Unit)?,
) {
    Column(
        modifier =
        Modifier
            .fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS, Alignment.Top),
    ) {
        Box(
            modifier = Modifier.weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(top = DimensionsImplementation.spacing.spacingS),
            contentAlignment = Alignment.Center,
        ) {
            AppStateHeader(
                title = stringResource(Res.string.login_welcome_title),
                description = stringResource(Res.string.login_welcome_description),
                icon = Icons.Rounded.Groups,
            )
        }

        PrimaryButton(
            enabled = true,
            text = stringResource(Res.string.welcome_account),
            onClick = onAccountClick,
            modifier = Modifier.fillMaxWidth(),
        )
        SecondaryButton(
            text = stringResource(Res.string.login_welcome_invitation),
            onClick = onInvitationClick,
            modifier = Modifier.fillMaxWidth(),
        )
        if (onDemoClick != null) {
            TextButton(onClick = onDemoClick) {
                Text(stringResource(Res.string.welcome_demo))
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun WelcomeScreenPreview() {
    AppPreview {
        WelcomeScreenContent(
            onAccountClick = {},
            onInvitationClick = {},
            onDemoClick = {},
        )
    }
}
