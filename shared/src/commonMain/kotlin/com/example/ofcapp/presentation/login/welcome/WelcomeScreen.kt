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
import ofcapp.composeapp.generated.resources.login_welcome_existing_team
import ofcapp.composeapp.generated.resources.login_welcome_invitation
import ofcapp.composeapp.generated.resources.login_welcome_personal_account
import ofcapp.composeapp.generated.resources.login_welcome_register_team
import ofcapp.composeapp.generated.resources.login_welcome_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun WelcomeScreen(
    onRegisterTeamClick: () -> Unit,
    onExistingTeamClick: () -> Unit,
    onPersonalAccountClick: (() -> Unit)? = null,
    onInvitationClick: (() -> Unit)? = null,
) {
    TrackScreenView(AnalyticsScreen.WELCOME)
    WelcomeScreenContent(
        onRegisterTeamClick = {
            AnalyticsManager.logEvent(AuthAnalyticsEvent.REGISTER_TEAM_CLICKED)
            onRegisterTeamClick()
        },
        onExistingTeamClick = {
            AnalyticsManager.logEvent(AuthAnalyticsEvent.EXISTING_TEAM_CLICKED)
            onExistingTeamClick()
        },
        onPersonalAccountClick = onPersonalAccountClick,
        onInvitationClick = onInvitationClick,
    )
}

@Composable
private fun WelcomeScreenContent(
    onRegisterTeamClick: () -> Unit,
    onExistingTeamClick: () -> Unit,
    onPersonalAccountClick: (() -> Unit)? = null,
    onInvitationClick: (() -> Unit)? = null,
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
            text = stringResource(Res.string.login_welcome_register_team),
            onClick = onRegisterTeamClick,
            modifier = Modifier.fillMaxWidth(),
        )
        SecondaryButton(
            text = stringResource(Res.string.login_welcome_existing_team),
            onClick = onExistingTeamClick,
            modifier = Modifier.fillMaxWidth(),
        )
        if (onPersonalAccountClick != null) {
            TextButton(onClick = onPersonalAccountClick) {
                Text(stringResource(Res.string.login_welcome_personal_account))
            }
        }
        if (onInvitationClick != null) {
            TextButton(onClick = onInvitationClick) {
                Text(stringResource(Res.string.login_welcome_invitation))
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun WelcomeScreenPreview() {
    AppPreview {
        WelcomeScreenContent(
            onRegisterTeamClick = {},
            onExistingTeamClick = {},
        )
    }
}
