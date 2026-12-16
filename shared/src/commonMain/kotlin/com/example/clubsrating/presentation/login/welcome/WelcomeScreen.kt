package com.example.clubsrating.presentation.login.welcome

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.login_welcome_title
import clubsrating.composeapp.generated.resources.welcome_choice_heading
import clubsrating.composeapp.generated.resources.welcome_choice_join
import clubsrating.composeapp.generated.resources.welcome_choice_join_hint
import clubsrating.composeapp.generated.resources.welcome_choice_new
import clubsrating.composeapp.generated.resources.welcome_choice_register
import clubsrating.composeapp.generated.resources.welcome_choice_register_hint
import clubsrating.composeapp.generated.resources.welcome_choice_sign_in
import clubsrating.composeapp.generated.resources.welcome_choice_sign_in_hint
import clubsrating.composeapp.generated.resources.welcome_demo
import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.AuthAnalyticsEvent
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource

@Composable
fun WelcomeScreen(
    onSignInClick: () -> Unit,
    onRegisterTeamClick: () -> Unit,
    onInvitationClick: () -> Unit,
    onDemoClick: (() -> Unit)? = null,
) {
    TrackScreenView(AnalyticsScreen.WELCOME)
    WelcomeScreenContent(
        onSignInClick = {
            AnalyticsManager.logEvent(AuthAnalyticsEvent.ACCOUNT_CLICKED)
            onSignInClick()
        },
        onRegisterTeamClick = {
            AnalyticsManager.logEvent(AuthAnalyticsEvent.REGISTER_TEAM_CLICKED)
            onRegisterTeamClick()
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

/** Three clearly separated ways in: sign in, register a new team, or join one with a code. */
@Composable
private fun WelcomeScreenContent(
    onSignInClick: () -> Unit,
    onRegisterTeamClick: () -> Unit,
    onInvitationClick: () -> Unit,
    onDemoClick: (() -> Unit)?,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(vertical = DimensionsImplementation.spacing.spacingS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
    ) {
        AppStateHeader(
            title = stringResource(Res.string.login_welcome_title),
            description = stringResource(Res.string.welcome_choice_heading),
            icon = Icons.Rounded.Groups,
            compact = true,
        )
        // Signing in is what returning users come for, so it is the one filled button on the screen.
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
        ) {
            PrimaryButton(
                text = stringResource(Res.string.welcome_choice_sign_in),
                onClick = onSignInClick,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(Res.string.welcome_choice_sign_in_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = stringResource(Res.string.welcome_choice_new),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth().padding(top = DimensionsImplementation.spacing.spacingXS),
        )
        WelcomeChoiceCard(
            icon = Icons.Rounded.AddCircle,
            title = stringResource(Res.string.welcome_choice_register),
            hint = stringResource(Res.string.welcome_choice_register_hint),
            onClick = onRegisterTeamClick,
        )
        WelcomeChoiceCard(
            icon = Icons.Rounded.Key,
            title = stringResource(Res.string.welcome_choice_join),
            hint = stringResource(Res.string.welcome_choice_join_hint),
            onClick = onInvitationClick,
        )
        if (onDemoClick != null) {
            TextButton(onClick = onDemoClick) {
                Text(stringResource(Res.string.welcome_demo))
            }
        }
    }
}

@Composable
private fun WelcomeChoiceCard(
    icon: ImageVector,
    title: String,
    hint: String,
    onClick: () -> Unit,
) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
                .padding(DimensionsImplementation.spacing.spacingS),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
        ) {
            val gloss = appDesignStyle().glossBrush
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer)
                    .drawBehind { drawRect(gloss) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@ScreenPreviews
@Composable
private fun WelcomeScreenPreview() {
    AppPreview {
        WelcomeScreenContent(
            onSignInClick = {},
            onRegisterTeamClick = {},
            onInvitationClick = {},
            onDemoClick = {},
        )
    }
}
