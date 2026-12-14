package com.example.ofcapp.feature.account.presentation.deletion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ofcapp.components.AppCard
import com.example.ofcapp.components.AppStateHeader
import com.example.ofcapp.components.appDesignStyle
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.feature.account.domain.ProviderResult
import com.example.ofcapp.feature.account.domain.ProviderSignInLaunchers
import com.example.ofcapp.feature.account.domain.ReauthMethod
import com.example.ofcapp.feature.account.domain.SignInProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.account_delete_confirm_label
import ofcapp.composeapp.generated.resources.account_delete_confirm_word
import ofcapp.composeapp.generated.resources.account_delete_continue
import ofcapp.composeapp.generated.resources.account_delete_description
import ofcapp.composeapp.generated.resources.account_delete_done_description
import ofcapp.composeapp.generated.resources.account_delete_done_title
import ofcapp.composeapp.generated.resources.account_delete_error_sign_in_again
import ofcapp.composeapp.generated.resources.account_delete_error_teams_changed
import ofcapp.composeapp.generated.resources.account_delete_error_wrong_password
import ofcapp.composeapp.generated.resources.account_delete_reauth_description
import ofcapp.composeapp.generated.resources.account_delete_submit
import ofcapp.composeapp.generated.resources.account_delete_team_entry
import ofcapp.composeapp.generated.resources.account_delete_teams_description
import ofcapp.composeapp.generated.resources.account_delete_title
import ofcapp.composeapp.generated.resources.account_delete_with_apple
import ofcapp.composeapp.generated.resources.account_delete_with_google
import ofcapp.composeapp.generated.resources.account_error
import ofcapp.composeapp.generated.resources.account_password
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AccountDeletionRoot(
    viewModel: AccountDeletionViewModel,
    providers: ProviderSignInLaunchers,
    onDeleted: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val currentOnDeleted by rememberUpdatedState(onDeleted)
    LaunchedEffect(viewModel, providers) {
        viewModel.attachAppleTokenRevoker(providers.appleTokenRevoker)
        viewModel.events.collect { event ->
            when (event) {
                is AccountDeletionEvent.RequestProvider -> scope.launch {
                    val launcher = if (event.provider == SignInProvider.GOOGLE) providers.google else providers.apple
                    val result = try {
                        launcher?.signIn() ?: ProviderResult.Failure
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        ProviderResult.Failure
                    }
                    viewModel.onProviderResult(event.requestId, result)
                }
                AccountDeletionEvent.Deleted -> currentOnDeleted()
            }
        }
    }
    AccountDeletionScreen(
        state = state,
        isGoogleAvailable = providers.google != null,
        isAppleAvailable = providers.apple != null,
        onConfirmTextChanged = viewModel::onConfirmTextChanged,
        onContinue = viewModel::continueToReauthentication,
        onPasswordChanged = viewModel::onPasswordChanged,
        onDeleteWithPassword = viewModel::deleteWithPassword,
        onDeleteWithProvider = viewModel::requestProvider,
        onDone = onDeleted,
    )
}

@Composable
internal fun AccountDeletionScreen(
    state: AccountDeletionState,
    isGoogleAvailable: Boolean,
    isAppleAvailable: Boolean,
    onConfirmTextChanged: (String) -> Unit,
    onContinue: () -> Unit,
    onPasswordChanged: (String) -> Unit,
    onDeleteWithPassword: () -> Unit,
    onDeleteWithProvider: (SignInProvider) -> Unit,
    onDone: () -> Unit,
) {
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

        state.message?.let { message ->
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
        if (state.isBusy) CircularProgressIndicator()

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
                onValueChange = onConfirmTextChanged,
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isBusy,
                label = { Text(stringResource(Res.string.account_delete_confirm_label, confirmWord)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
            )
            PrimaryButton(
                text = stringResource(Res.string.account_delete_continue),
                enabled = !state.isBusy && state.preview != null && state.confirmText.trim().equals(confirmWord, ignoreCase = true),
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth(),
            )
            return@Column
        }

        if (ReauthMethod.PASSWORD in state.methods) {
            OutlinedTextField(
                value = state.password,
                onValueChange = onPasswordChanged,
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isBusy,
                label = { Text(stringResource(Res.string.account_password)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
            )
            PrimaryButton(
                text = stringResource(Res.string.account_delete_submit),
                enabled = !state.isBusy && state.password.isNotEmpty(),
                onClick = onDeleteWithPassword,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (ReauthMethod.GOOGLE in state.methods && isGoogleAvailable) {
            SecondaryButton(
                text = stringResource(Res.string.account_delete_with_google),
                enabled = !state.isBusy,
                onClick = { onDeleteWithProvider(SignInProvider.GOOGLE) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (ReauthMethod.APPLE in state.methods && isAppleAvailable) {
            SecondaryButton(
                text = stringResource(Res.string.account_delete_with_apple),
                enabled = !state.isBusy,
                onClick = { onDeleteWithProvider(SignInProvider.APPLE) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
