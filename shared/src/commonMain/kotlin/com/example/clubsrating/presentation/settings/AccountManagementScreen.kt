package com.example.clubsrating.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.account_change_email_link
import clubsrating.composeapp.generated.resources.account_delete_description
import clubsrating.composeapp.generated.resources.account_delete_title
import clubsrating.composeapp.generated.resources.button_cancel
import clubsrating.composeapp.generated.resources.common_logout
import clubsrating.composeapp.generated.resources.settings_account_change_email_description
import clubsrating.composeapp.generated.resources.settings_account_join_team_description
import clubsrating.composeapp.generated.resources.settings_account_join_team_title
import clubsrating.composeapp.generated.resources.settings_account_register_team_description
import clubsrating.composeapp.generated.resources.settings_account_register_team_title
import clubsrating.composeapp.generated.resources.settings_account_section_teams
import clubsrating.composeapp.generated.resources.settings_account_sign_out_description
import clubsrating.composeapp.generated.resources.settings_account_signed_in_as
import clubsrating.composeapp.generated.resources.settings_section_account
import clubsrating.composeapp.generated.resources.settings_sign_out_confirm_text
import clubsrating.composeapp.generated.resources.settings_sign_out_confirm_title
import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.SettingsAnalyticsEvent
import com.example.clubsrating.application.LocalFloatingBottomBarInset
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource

/** Everything about the signed-in account in one place: sign out, email, teams to join or register, and deleting the account. */
@Composable
fun AccountManagementScreen(management: AccountManagement) {
    var showSignOutConfirmation by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = DimensionsImplementation.spacing.spacingS,
            bottom = LocalFloatingBottomBarInset.current,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
    ) {
        item { SettingsSectionHeader(stringResource(Res.string.settings_section_account)) }
        item {
            ActionCard(
                title = stringResource(Res.string.common_logout),
                description = management.email?.let { stringResource(Res.string.settings_account_signed_in_as, it) }
                    ?: stringResource(Res.string.settings_account_sign_out_description),
                onClick = { showSignOutConfirmation = true },
            )
        }
        if (management.canChangeEmail) {
            item {
                ActionCard(
                    title = stringResource(Res.string.account_change_email_link),
                    description = stringResource(Res.string.settings_account_change_email_description),
                    onClick = management.onChangeEmail,
                )
            }
        }

        item { SettingsSectionHeader(stringResource(Res.string.settings_account_section_teams)) }
        item {
            ActionCard(
                title = stringResource(Res.string.settings_account_join_team_title),
                description = stringResource(Res.string.settings_account_join_team_description),
                onClick = management.onJoinTeam,
            )
        }
        item {
            ActionCard(
                title = stringResource(Res.string.settings_account_register_team_title),
                description = stringResource(Res.string.settings_account_register_team_description),
                onClick = management.onRegisterTeam,
            )
        }

        // The most destructive action comes last, away from the everyday entries.
        item {
            ActionCard(
                title = stringResource(Res.string.account_delete_title),
                description = stringResource(Res.string.account_delete_description),
                onClick = management.onDelete,
                titleColor = MaterialTheme.colorScheme.error,
            )
        }
    }

    if (showSignOutConfirmation) {
        SignOutConfirmationDialog(
            onConfirm = {
                showSignOutConfirmation = false
                AnalyticsManager.logEvent(SettingsAnalyticsEvent.LOGOUT_CLICKED)
                management.onSignOut()
            },
            onDismiss = { showSignOutConfirmation = false },
        )
    }
}

@Composable
private fun SignOutConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.settings_sign_out_confirm_title), modifier = Modifier.semantics { heading() }) },
        text = { Text(stringResource(Res.string.settings_sign_out_confirm_text)) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.focusRing(CircleShape)) { Text(stringResource(Res.string.common_logout)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.focusRing(CircleShape)) { Text(stringResource(Res.string.button_cancel)) }
        },
    )
}

@ScreenPreviews
@Composable
private fun AccountManagementPreview() {
    AppPreview {
        AccountManagementScreen(
            AccountManagement(
                email = "spieler@example.com",
                canChangeEmail = true,
                onChangeEmail = {},
                onSignOut = {},
                onJoinTeam = {},
                onRegisterTeam = {},
                onDelete = {},
            ),
        )
    }
}
