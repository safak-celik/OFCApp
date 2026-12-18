package com.example.clubsrating.feature.account.presentation.deletion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.account_delete_confirm_label
import clubsrating.composeapp.generated.resources.account_delete_confirm_word
import clubsrating.composeapp.generated.resources.account_delete_continue
import clubsrating.composeapp.generated.resources.account_delete_description
import clubsrating.composeapp.generated.resources.account_delete_done_description
import clubsrating.composeapp.generated.resources.account_delete_done_title
import clubsrating.composeapp.generated.resources.account_delete_error_sign_in_again
import clubsrating.composeapp.generated.resources.account_delete_error_teams_changed
import clubsrating.composeapp.generated.resources.account_delete_error_wrong_password
import clubsrating.composeapp.generated.resources.account_delete_reauth_description
import clubsrating.composeapp.generated.resources.account_delete_submit
import clubsrating.composeapp.generated.resources.account_delete_team_entry
import clubsrating.composeapp.generated.resources.account_delete_teams_description
import clubsrating.composeapp.generated.resources.account_delete_title
import clubsrating.composeapp.generated.resources.account_delete_with_apple
import clubsrating.composeapp.generated.resources.account_delete_with_google
import clubsrating.composeapp.generated.resources.account_error
import clubsrating.composeapp.generated.resources.account_password
import clubsrating.composeapp.generated.resources.common_retry
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.components.LoadingSpinner
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.components.buttons.SecondaryButton
import com.example.clubsrating.components.error.ReportActionError
import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.feature.account.domain.ProviderSignInLaunchers
import com.example.clubsrating.feature.account.domain.ReauthMethod
import com.example.clubsrating.feature.account.domain.SignInProvider
import com.example.clubsrating.feature.account.presentation.launch
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AccountDeletionRoot(
    viewModel: AccountDeletionViewModel,
    providers: ProviderSignInLaunchers,
    onDeleted: () -> Unit,
) {
    TrackScreenView(AnalyticsScreen.ACCOUNT_DELETION)
    val state = viewModel.state
    val scope = rememberCoroutineScope()
    val currentOnDeleted by rememberUpdatedState(onDeleted)
    LaunchedEffect(viewModel, providers) {
        viewModel.onEvent(AccountDeletionEvent.AttachAppleTokenRevoker(providers.appleTokenRevoker))
    }
    // The platform sign-in runs in the screen scope, so consuming the request does not cancel it.
    LaunchedEffect(state.providerRequest) {
        val request = state.providerRequest ?: return@LaunchedEffect
        viewModel.onEvent(AccountDeletionEvent.ConsumeProviderRequest)
        scope.launch {
            val result = providers.launch(request.provider)
            viewModel.onEvent(AccountDeletionEvent.ProviderResultReceived(request.id, result))
        }
    }
    LaunchedEffect(state.isDeleted) {
        if (!state.isDeleted) return@LaunchedEffect
        viewModel.onEvent(AccountDeletionEvent.ConsumeDeleted)
        currentOnDeleted()
    }
    AccountDeletionScreen(
        state = state,
        isGoogleAvailable = providers.google != null,
        isAppleAvailable = providers.apple != null,
        onEvent = viewModel::onEvent,
        onDone = onDeleted,
    )
}

@Composable
internal fun AccountDeletionScreen(
    state: AccountDeletionViewState,
    isGoogleAvailable: Boolean,
    isAppleAvailable: Boolean,
    onEvent: (AccountDeletionEvent) -> Unit,
    onDone: () -> Unit,
) {
    ReportActionError(
        key = "account_deletion",
        error = state.failure?.takeIf { state.message == AccountDeletionMessage.ERROR }?.let { ScreenError(it.error) },
        occurrence = state.failure?.id,
        onDismiss = { onEvent(AccountDeletionEvent.DismissError) },
        onRetry = if (state.preview == null) ({ onEvent(AccountDeletionEvent.RetryLoad) }) else null,
    )
    val focusManager = LocalFocusManager.current
    val fieldColor = appDesignStyle().surfaceColor
    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = fieldColor,
        unfocusedContainerColor = fieldColor,
        disabledContainerColor = fieldColor,
    )
    Column(
        modifier = Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
            .padding(vertical = DimensionsImplementation.spacing.spacingS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
    ) {
        if (state.step == AccountDeletionStep.DONE) {
            AppStateHeader(
                title = stringResource(Res.string.account_delete_done_title),
                description = stringResource(Res.string.account_delete_done_description),
                icon = Icons.Rounded.Check,
            )
            PrimaryButton(text = stringResource(Res.string.account_delete_continue), onClick = onDone, modifier = Modifier.fillMaxWidth())
            return@Column
        }

        AppStateHeader(
            title = stringResource(Res.string.account_delete_title),
            description = stringResource(
                if (state.step == AccountDeletionStep.REVIEW) Res.string.account_delete_description else Res.string.account_delete_reauth_description,
            ),
            icon = Icons.Rounded.DeleteForever,
            compact = true,
        )

        state.message?.takeUnless { it == AccountDeletionMessage.ERROR }?.let { message ->
            Text(
                text = stringResource(
                    when (message) {
                        AccountDeletionMessage.WRONG_PASSWORD -> Res.string.account_delete_error_wrong_password
                        AccountDeletionMessage.SIGN_IN_AGAIN -> Res.string.account_delete_error_sign_in_again
                        AccountDeletionMessage.TEAMS_CHANGED -> Res.string.account_delete_error_teams_changed
                        AccountDeletionMessage.ERROR -> Res.string.account_error
                    },
                ),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
        if (state.isBusy) LoadingSpinner()
        if (!state.isBusy && state.step == AccountDeletionStep.REVIEW && state.preview == null) {
            SecondaryButton(
                text = stringResource(Res.string.common_retry),
                onClick = { onEvent(AccountDeletionEvent.RetryLoad) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (state.step == AccountDeletionStep.REVIEW) {
            val teams = state.preview?.soleHostTeams.orEmpty()
            if (teams.isNotEmpty()) {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingS),
                        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                    ) {
                        Text(
                            stringResource(Res.string.account_delete_teams_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                        teams.forEach { team ->
                            Text(
                                stringResource(Res.string.account_delete_team_entry, team.displayName, team.memberCount),
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }
                }
            }
            val confirmWord = stringResource(Res.string.account_delete_confirm_word)
            OutlinedTextField(
                value = state.confirmText,
                onValueChange = { onEvent(AccountDeletionEvent.ConfirmTextChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isBusy,
                label = { Text(stringResource(Res.string.account_delete_confirm_label, confirmWord)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        if (state.canContinue(confirmWord)) onEvent(AccountDeletionEvent.ContinueToReauthentication)
                    },
                ),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
            )
            PrimaryButton(
                text = stringResource(Res.string.account_delete_continue),
                enabled = state.canContinue(confirmWord),
                onClick = { onEvent(AccountDeletionEvent.ContinueToReauthentication) },
                modifier = Modifier.fillMaxWidth(),
            )
            return@Column
        }

        if (state.offersPassword) {
            OutlinedTextField(
                value = state.password,
                onValueChange = { onEvent(AccountDeletionEvent.PasswordChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isBusy,
                label = { Text(stringResource(Res.string.account_password)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        if (state.canDeleteWithPassword) onEvent(AccountDeletionEvent.DeleteWithPassword)
                    },
                ),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
            )
            PrimaryButton(
                text = stringResource(Res.string.account_delete_submit),
                enabled = state.canDeleteWithPassword,
                onClick = { onEvent(AccountDeletionEvent.DeleteWithPassword) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (state.offersProvider(ReauthMethod.GOOGLE, isGoogleAvailable)) {
            SecondaryButton(
                text = stringResource(Res.string.account_delete_with_google),
                enabled = !state.isBusy,
                onClick = { onEvent(AccountDeletionEvent.DeleteWithProvider(SignInProvider.GOOGLE)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (state.offersProvider(ReauthMethod.APPLE, isAppleAvailable)) {
            SecondaryButton(
                text = stringResource(Res.string.account_delete_with_apple),
                enabled = !state.isBusy,
                onClick = { onEvent(AccountDeletionEvent.DeleteWithProvider(SignInProvider.APPLE)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
