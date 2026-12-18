package com.example.clubsrating.feature.account.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.account_apple
import clubsrating.composeapp.generated.resources.account_change_email_description
import clubsrating.composeapp.generated.resources.account_change_email_in_use
import clubsrating.composeapp.generated.resources.account_change_email_link
import clubsrating.composeapp.generated.resources.account_change_email_new
import clubsrating.composeapp.generated.resources.account_change_email_sent
import clubsrating.composeapp.generated.resources.account_change_email_submit
import clubsrating.composeapp.generated.resources.account_change_email_title
import clubsrating.composeapp.generated.resources.account_change_email_unchanged
import clubsrating.composeapp.generated.resources.account_conflict
import clubsrating.composeapp.generated.resources.account_correct_email_cancel
import clubsrating.composeapp.generated.resources.account_correct_email_description
import clubsrating.composeapp.generated.resources.account_correct_email_done
import clubsrating.composeapp.generated.resources.account_correct_email_link
import clubsrating.composeapp.generated.resources.account_correct_email_submit
import clubsrating.composeapp.generated.resources.account_correct_email_title
import clubsrating.composeapp.generated.resources.account_credential_in_use
import clubsrating.composeapp.generated.resources.account_delete_error_wrong_password
import clubsrating.composeapp.generated.resources.account_delete_title
import clubsrating.composeapp.generated.resources.account_description
import clubsrating.composeapp.generated.resources.account_email
import clubsrating.composeapp.generated.resources.account_error
import clubsrating.composeapp.generated.resources.account_error_credentials
import clubsrating.composeapp.generated.resources.account_error_invalid_email
import clubsrating.composeapp.generated.resources.account_error_network
import clubsrating.composeapp.generated.resources.account_error_password
import clubsrating.composeapp.generated.resources.account_error_password_mismatch
import clubsrating.composeapp.generated.resources.account_error_password_short
import clubsrating.composeapp.generated.resources.account_error_registration_unknown
import clubsrating.composeapp.generated.resources.account_error_sign_out
import clubsrating.composeapp.generated.resources.account_error_too_many_attempts
import clubsrating.composeapp.generated.resources.account_error_weak_password
import clubsrating.composeapp.generated.resources.account_exists
import clubsrating.composeapp.generated.resources.account_forgot_password
import clubsrating.composeapp.generated.resources.account_google
import clubsrating.composeapp.generated.resources.account_link_cancel
import clubsrating.composeapp.generated.resources.account_link_confirm
import clubsrating.composeapp.generated.resources.account_link_description
import clubsrating.composeapp.generated.resources.account_link_pending
import clubsrating.composeapp.generated.resources.account_link_skip
import clubsrating.composeapp.generated.resources.account_link_title
import clubsrating.composeapp.generated.resources.account_linked
import clubsrating.composeapp.generated.resources.account_my_teams
import clubsrating.composeapp.generated.resources.account_no_account
import clubsrating.composeapp.generated.resources.account_not_verified
import clubsrating.composeapp.generated.resources.account_or_email
import clubsrating.composeapp.generated.resources.account_password
import clubsrating.composeapp.generated.resources.account_password_confirm
import clubsrating.composeapp.generated.resources.account_password_hint
import clubsrating.composeapp.generated.resources.account_password_manager_tip
import clubsrating.composeapp.generated.resources.account_password_strength
import clubsrating.composeapp.generated.resources.account_password_strength_fair
import clubsrating.composeapp.generated.resources.account_password_strength_strong
import clubsrating.composeapp.generated.resources.account_password_strength_weak
import clubsrating.composeapp.generated.resources.account_register
import clubsrating.composeapp.generated.resources.account_register_description
import clubsrating.composeapp.generated.resources.account_register_privacy
import clubsrating.composeapp.generated.resources.account_registration_recovered
import clubsrating.composeapp.generated.resources.account_reset
import clubsrating.composeapp.generated.resources.account_reset_description
import clubsrating.composeapp.generated.resources.account_reset_sent
import clubsrating.composeapp.generated.resources.account_reset_title
import clubsrating.composeapp.generated.resources.account_session_invalid
import clubsrating.composeapp.generated.resources.account_sign_in
import clubsrating.composeapp.generated.resources.account_signed_in_description
import clubsrating.composeapp.generated.resources.account_signed_in_title
import clubsrating.composeapp.generated.resources.account_title
import clubsrating.composeapp.generated.resources.account_use_existing
import clubsrating.composeapp.generated.resources.account_verify
import clubsrating.composeapp.generated.resources.account_verify_description
import clubsrating.composeapp.generated.resources.account_verify_open_mail
import clubsrating.composeapp.generated.resources.account_verify_resend
import clubsrating.composeapp.generated.resources.account_verify_resend_wait
import clubsrating.composeapp.generated.resources.account_verify_sent
import clubsrating.composeapp.generated.resources.account_verify_tip
import clubsrating.composeapp.generated.resources.account_verify_title
import clubsrating.composeapp.generated.resources.common_logout
import clubsrating.composeapp.generated.resources.common_retry
import clubsrating.composeapp.generated.resources.ic_apple_logo
import clubsrating.composeapp.generated.resources.ic_google_logo
import clubsrating.composeapp.generated.resources.login_password_hide
import clubsrating.composeapp.generated.resources.login_password_show
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.components.LoadingSpinner
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.components.buttons.SecondaryButton
import com.example.clubsrating.components.error.ReportActionError
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.feature.account.domain.PasswordPolicy
import com.example.clubsrating.feature.account.domain.PasswordStrength
import com.example.clubsrating.feature.account.domain.ProviderSignInLaunchers
import com.example.clubsrating.feature.account.domain.SignInProvider
import com.example.clubsrating.presentation.privacy.PrivacyPolicyTextLink
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal fun PersonalAccountRoot(
    viewModel: PersonalAccountViewModel,
    preferredMode: PersonalAccountMode = PersonalAccountMode.SIGN_IN,
    providers: ProviderSignInLaunchers,
    onAccountVerified: () -> Unit,
    onOpenTeams: (() -> Unit)? = null,
    onDeleteAccount: (() -> Unit)? = null,
    onSignedInChanged: (Boolean) -> Unit = {},
    /** Hands the caller the step back inside the screen (null on the first step), so its top bar arrow can take it too. */
    onBackActionChanged: ((() -> Unit)?) -> Unit = {},
    /** The step the screen is on (null once it leaves), so the host can title its top bar after it. */
    onModeChanged: (PersonalAccountMode?) -> Unit = {},
    showSessionInvalid: Boolean = false,
    onSessionInvalidShown: () -> Unit = {},
) {
    val state = viewModel.state
    state.mode.analyticsScreen?.let { TrackScreenView(it) }
    // The app already signed out a sign-in that the server no longer accepts; explain it once here.
    val currentOnSessionInvalidShown by rememberUpdatedState(onSessionInvalidShown)
    LaunchedEffect(viewModel, showSessionInvalid) {
        if (!showSessionInvalid) return@LaunchedEffect
        viewModel.onEvent(PersonalAccountEvent.ShowSessionInvalid)
        currentOnSessionInvalidShown()
    }
    LaunchedEffect(viewModel, preferredMode) { viewModel.onEvent(PersonalAccountEvent.PreferMode(preferredMode)) }
    // The caller decides where back leads: from a signed-in account that is the team overview.
    val currentOnSignedInChanged by rememberUpdatedState(onSignedInChanged)
    LaunchedEffect(state.mode) { currentOnSignedInChanged(state.mode == PersonalAccountMode.SIGNED_IN) }
    val scope = rememberCoroutineScope()
    val currentOnAccountVerified by rememberUpdatedState(onAccountVerified)
    // The platform sign-in runs in the screen scope, so consuming the request does not cancel it.
    LaunchedEffect(state.providerRequest) {
        val request = state.providerRequest ?: return@LaunchedEffect
        viewModel.onEvent(PersonalAccountEvent.ConsumeProviderRequest)
        scope.launch {
            val result = providers.launch(request.provider)
            viewModel.onEvent(PersonalAccountEvent.ProviderResultReceived(request.id, result))
        }
    }
    LaunchedEffect(state.isAccountVerified) {
        if (!state.isAccountVerified) return@LaunchedEffect
        viewModel.onEvent(PersonalAccountEvent.ConsumeAccountVerified)
        currentOnAccountVerified()
    }
    // Sub-steps (switching to the other form, password reset, email correction/change) go back one step first;
    // on the form the user came for, back leaves the screen.
    val backTarget = state.mode.backTarget(entryMode = preferredMode)
    val stepBack: (() -> Unit)? = backTarget?.let { target ->
        {
            when (state.mode) {
                PersonalAccountMode.CORRECT_EMAIL -> viewModel.onEvent(PersonalAccountEvent.CancelEmailCorrection)
                PersonalAccountMode.CHANGE_EMAIL -> viewModel.onEvent(PersonalAccountEvent.CancelEmailChange)
                else -> viewModel.onEvent(PersonalAccountEvent.ModeChanged(target))
            }
        }
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = stepBack != null,
        onBackCompleted = { stepBack?.invoke() },
    )
    val currentOnModeChanged by rememberUpdatedState(onModeChanged)
    DisposableEffect(state.mode) {
        currentOnModeChanged(state.mode)
        onDispose { currentOnModeChanged(null) }
    }
    val currentOnBackActionChanged by rememberUpdatedState(onBackActionChanged)
    DisposableEffect(state.mode, backTarget) {
        currentOnBackActionChanged(stepBack)
        onDispose { currentOnBackActionChanged(null) }
    }
    // After tapping the link in the mail app the user returns here; continue as soon as the address is verified.
    val lifecycleOwner = LocalLifecycleOwner.current
    val isAwaitingVerification = state.mode == PersonalAccountMode.VERIFY_EMAIL
    LaunchedEffect(viewModel, lifecycleOwner, isAwaitingVerification) {
        if (!isAwaitingVerification) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                viewModel.onEvent(PersonalAccountEvent.CheckVerificationSilently)
                delay(VERIFICATION_POLL_INTERVAL_MS.milliseconds)
            }
        }
    }
    PersonalAccountScreen(
        state = state,
        onEvent = viewModel::onEvent,
        isGoogleAvailable = providers.google != null,
        isAppleAvailable = providers.apple != null,
        onOpenTeams = onOpenTeams,
        onDeleteAccount = onDeleteAccount,
    )
}

private const val VERIFICATION_POLL_INTERVAL_MS = 5_000L
private val MaxFormWidth = 480.dp

@Composable
internal fun PersonalAccountScreen(
    state: PersonalAccountViewState,
    onEvent: (PersonalAccountEvent) -> Unit,
    isGoogleAvailable: Boolean = true,
    isAppleAvailable: Boolean = true,
    onOpenTeams: (() -> Unit)? = null,
    onDeleteAccount: (() -> Unit)? = null,
) {
    ReportActionError(
        key = "account",
        error = state.sheetError,
        occurrence = state.failureId,
        onDismiss = { onEvent(PersonalAccountEvent.DismissError) },
    )
    val focusManager = LocalFocusManager.current
    val errorField = state.errorField
    // Remembers which button started the running request, so the spinner appears inside that button.
    var lastAction by rememberSaveable(
        stateSaver = Saver(save = { it.name }, restore = { BusyAction.valueOf(it) }),
    ) { mutableStateOf(BusyAction.OTHER) }
    // Focus moves to the field an input error belongs to.
    val fieldFocus = remember { AccountField.entries.associateWith { FocusRequester() } }
    LaunchedEffect(errorField, state.message, state.isBusy) {
        if (state.isBusy) return@LaunchedEffect
        errorField?.let { fieldFocus.getValue(it).requestFocus() }
    }
    val emit: (PersonalAccountEvent) -> Unit = { event ->
        when (event) {
            PersonalAccountEvent.Submit -> lastAction = BusyAction.SUBMIT
            PersonalAccountEvent.Google -> lastAction = BusyAction.GOOGLE
            PersonalAccountEvent.Apple -> lastAction = BusyAction.APPLE
            is PersonalAccountEvent.EmailChanged, is PersonalAccountEvent.PasswordChanged, is PersonalAccountEvent.NewEmailChanged -> Unit
            else -> lastAction = BusyAction.OTHER
        }
        onEvent(event)
    }
    val submitFromKeyboard = {
        focusManager.clearFocus()
        if (!state.isBusy) emit(PersonalAccountEvent.Submit)
    }
    val submit = state.mode.submitLabel
    val isSubmitLoading = state.isBusy && lastAction == BusyAction.SUBMIT && submit != null

    Column(
        // The whole width scrolls, but the form itself stays centred and readable on tablets and desktop.
        modifier = Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
            .wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = MaxFormWidth).fillMaxWidth()
            .padding(vertical = DimensionsImplementation.spacing.spacingS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
    ) {
        AccountHeader(state = state)
        PendingLinkNotice(state = state, emit = emit)
        ProviderSection(
            state = state,
            isGoogleAvailable = isGoogleAvailable,
            isAppleAvailable = isAppleAvailable,
            lastAction = lastAction,
            emit = emit,
        )
        AccountFields(
            state = state,
            fieldFocus = fieldFocus,
            emit = emit,
            onNext = { focusManager.moveFocus(FocusDirection.Down) },
            onSubmit = submitFromKeyboard,
        )
        AccountStatusMessage(state = state, emit = emit)
        AccountProgress(state = state, isSubmitLoading = isSubmitLoading, lastAction = lastAction)
        if (submit != null) {
            PrimaryButton(
                text = stringResource(submit),
                enabled = !state.isBusy,
                isLoading = isSubmitLoading,
                onClick = { emit(PersonalAccountEvent.Submit) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (state.mode == PersonalAccountMode.REGISTER) RegisterPrivacyNotice()
        AccountModeActions(state = state, onOpenTeams = onOpenTeams, emit = emit)

        // Signed-in accounts, verified or not, can always delete themselves.
        if (onDeleteAccount != null && state.canOfferAccountDeletion) {
            TextButton(onClick = onDeleteAccount, enabled = !state.isBusy, modifier = Modifier.focusRing(CircleShape)) {
                Text(stringResource(Res.string.account_delete_title), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

private val PersonalAccountMode.titleLabel: StringResource
    get() = when (this) {
        PersonalAccountMode.RESET_PASSWORD -> Res.string.account_reset_title
        PersonalAccountMode.VERIFY_EMAIL -> Res.string.account_verify_title
        PersonalAccountMode.CORRECT_EMAIL -> Res.string.account_correct_email_title
        PersonalAccountMode.CHANGE_EMAIL -> Res.string.account_change_email_title
        PersonalAccountMode.SIGNED_IN -> Res.string.account_signed_in_title
        PersonalAccountMode.CONFIRM_LINK -> Res.string.account_link_title
        PersonalAccountMode.SIGN_IN -> Res.string.account_sign_in
        PersonalAccountMode.REGISTER -> Res.string.account_register
        PersonalAccountMode.RESTORE -> Res.string.account_title
    }

/** Label of the main button of the step; null for steps that bring their own buttons. */
private val PersonalAccountMode.submitLabel: StringResource?
    get() = when (this) {
        PersonalAccountMode.RESTORE -> Res.string.common_retry
        PersonalAccountMode.SIGN_IN -> Res.string.account_sign_in
        PersonalAccountMode.REGISTER -> Res.string.account_register
        PersonalAccountMode.RESET_PASSWORD -> Res.string.account_reset
        PersonalAccountMode.VERIFY_EMAIL -> Res.string.account_verify
        PersonalAccountMode.CORRECT_EMAIL -> Res.string.account_correct_email_submit
        PersonalAccountMode.CHANGE_EMAIL -> Res.string.account_change_email_submit
        PersonalAccountMode.SIGNED_IN, PersonalAccountMode.CONFIRM_LINK -> null
    }

@Composable
private fun AccountHeader(state: PersonalAccountViewState) {
    val description = when (state.mode) {
        PersonalAccountMode.RESET_PASSWORD -> stringResource(Res.string.account_reset_description)
        PersonalAccountMode.VERIFY_EMAIL -> stringResource(Res.string.account_verify_description, state.email)
        PersonalAccountMode.CORRECT_EMAIL -> stringResource(Res.string.account_correct_email_description, state.email)
        PersonalAccountMode.CHANGE_EMAIL -> stringResource(Res.string.account_change_email_description, state.email)
        PersonalAccountMode.SIGNED_IN -> stringResource(Res.string.account_signed_in_description, state.email)
        PersonalAccountMode.CONFIRM_LINK -> stringResource(
            Res.string.account_link_description,
            state.pendingLink?.displayName.orEmpty(),
            state.email,
        )
        PersonalAccountMode.SIGN_IN -> stringResource(Res.string.account_description)
        PersonalAccountMode.REGISTER -> stringResource(Res.string.account_register_description)
        PersonalAccountMode.RESTORE -> stringResource(Res.string.account_description)
    }
    // Sub-steps carry their title in the top bar of the host; the header then only explains.
    val title = if (state.mode.stepTitle != null) null else stringResource(state.mode.titleLabel)
    if (state.mode.isForm) {
        FormHeader(title = title, description = description)
    } else {
        AppStateHeader(
            title = title,
            description = description,
            icon = Icons.Rounded.AccountCircle,
            compact = true,
        )
    }
}

/** Reminder that a Google/Apple sign-in waits to be linked, shown while the user signs in the existing way. */
@Composable
private fun PendingLinkNotice(
    state: PersonalAccountViewState,
    emit: (PersonalAccountEvent) -> Unit,
) {
    val pendingLink = state.pendingLink
    if (pendingLink == null || state.mode == PersonalAccountMode.CONFIRM_LINK) return
    Text(
        text = stringResource(Res.string.account_link_pending, pendingLink.displayName),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
    )
    TextButton(onClick = { emit(PersonalAccountEvent.CancelLink) }, enabled = !state.isBusy, modifier = Modifier.focusRing(CircleShape)) {
        Text(stringResource(Res.string.account_link_cancel))
    }
}

/** Social sign-in first, as in most apps; email/password follows below. */
@Composable
private fun ProviderSection(
    state: PersonalAccountViewState,
    isGoogleAvailable: Boolean,
    isAppleAvailable: Boolean,
    lastAction: BusyAction,
    emit: (PersonalAccountEvent) -> Unit,
) {
    if (!state.showsProviderButtons(isGoogleAvailable, isAppleAvailable)) return
    if (isGoogleAvailable) {
        GoogleSignInButton(
            enabled = !state.isBusy,
            isLoading = state.isBusy && lastAction == BusyAction.GOOGLE,
            onClick = { emit(PersonalAccountEvent.Google) },
        )
    }
    if (isAppleAvailable) {
        AppleSignInButton(
            enabled = !state.isBusy,
            isLoading = state.isBusy && lastAction == BusyAction.APPLE,
            onClick = { emit(PersonalAccountEvent.Apple) },
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = DimensionsImplementation.spacing.spacingXXS),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(
            text = stringResource(Res.string.account_or_email),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

/** Email, new email and password fields; each one only in the steps that ask for it. */
@Composable
private fun AccountFields(
    state: PersonalAccountViewState,
    fieldFocus: Map<AccountField, FocusRequester>,
    emit: (PersonalAccountEvent) -> Unit,
    onNext: () -> Unit,
    onSubmit: () -> Unit,
) {
    val errorField = state.errorField
    if (state.showsEmailField) {
        AccountTextField(
            value = state.email,
            onValueChange = { emit(PersonalAccountEvent.EmailChanged(it)) },
            label = stringResource(Res.string.account_email),
            leadingIcon = Icons.Rounded.Email,
            enabled = !state.isBusy,
            error = if (errorField == AccountField.EMAIL) state.message?.text() else null,
            focusRequester = fieldFocus.getValue(AccountField.EMAIL),
            // Lets password managers (Google, iCloud Keychain) offer saved accounts.
            contentType = ContentType.Username + ContentType.EmailAddress,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                keyboardType = KeyboardType.Email,
                autoCorrectEnabled = false,
                imeAction = if (state.mode == PersonalAccountMode.RESET_PASSWORD) ImeAction.Send else ImeAction.Next,
            ),
            keyboardActions = KeyboardActions(onNext = { onNext() }, onSend = { onSubmit() }),
        )
    }

    if (state.showsNewEmailField) {
        AccountTextField(
            value = state.newEmail,
            onValueChange = { emit(PersonalAccountEvent.NewEmailChanged(it)) },
            label = stringResource(Res.string.account_change_email_new),
            leadingIcon = Icons.Rounded.Email,
            enabled = !state.isBusy,
            error = if (errorField == AccountField.NEW_EMAIL) state.message?.text() else null,
            focusRequester = fieldFocus.getValue(AccountField.NEW_EMAIL),
            contentType = ContentType.EmailAddress,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                keyboardType = KeyboardType.Email,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Next,
            ),
            keyboardActions = KeyboardActions(onNext = { onNext() }),
        )
    }

    if (state.showsPasswordField) {
        var passwordVisible by rememberSaveable { mutableStateOf(false) }
        val isRegister = state.mode == PersonalAccountMode.REGISTER
        val isLongEnough = state.password.length >= PasswordPolicy.MIN_LENGTH
        AccountTextField(
            value = state.password,
            onValueChange = { emit(PersonalAccountEvent.PasswordChanged(it)) },
            label = stringResource(Res.string.account_password),
            leadingIcon = Icons.Rounded.Lock,
            enabled = !state.isBusy,
            error = if (errorField == AccountField.PASSWORD) state.message?.text() else null,
            hint = if (isRegister) stringResource(Res.string.account_password_hint, PasswordPolicy.MIN_LENGTH) else null,
            isHintFulfilled = isRegister && isLongEnough,
            focusRequester = fieldFocus.getValue(AccountField.PASSWORD),
            // "New password" on registration makes password managers suggest and save a strong one.
            contentType = if (isRegister) ContentType.NewPassword else ContentType.Password,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                keyboardType = KeyboardType.Password,
                autoCorrectEnabled = false,
                imeAction = if (isRegister) ImeAction.Next else ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onNext = { onNext() }, onDone = { onSubmit() }),
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = { PasswordVisibilityToggle(visible = passwordVisible, onToggle = { passwordVisible = !passwordVisible }) },
        )
        if (state.mode == PersonalAccountMode.REGISTER) PasswordGuidance(state.password)
        // Creating an account: the password is typed twice, so a typo does not lock the user out.
        if (state.showsConfirmPasswordField) {
            AccountTextField(
                value = state.confirmPassword,
                onValueChange = { emit(PersonalAccountEvent.ConfirmPasswordChanged(it)) },
                label = stringResource(Res.string.account_password_confirm),
                leadingIcon = Icons.Rounded.Lock,
                enabled = !state.isBusy,
                error = if (errorField == AccountField.CONFIRM_PASSWORD) state.message?.text() else null,
                focusRequester = fieldFocus.getValue(AccountField.CONFIRM_PASSWORD),
                contentType = ContentType.NewPassword,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    keyboardType = KeyboardType.Password,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = { PasswordVisibilityToggle(visible = passwordVisible, onToggle = { passwordVisible = !passwordVisible }) },
            )
        }
        // Where people look for it: right below the password field.
        if (state.mode == PersonalAccountMode.SIGN_IN) {
            Box(
                // Pulls the link up to the field, closing the column spacing.
                modifier = Modifier.fillMaxWidth().offset(y = -DimensionsImplementation.spacing.spacingS),
                contentAlignment = Alignment.CenterEnd,
            ) {
                TextButton(
                    onClick = { emit(PersonalAccountEvent.ModeChanged(PersonalAccountMode.RESET_PASSWORD)) },
                    enabled = !state.isBusy,
                    modifier = Modifier.focusRing(CircleShape),
                ) {
                    Text(stringResource(Res.string.account_forgot_password))
                }
            }
        }
    }
}

/** Registration only: a password manager tip while the field is empty, a strength meter once the user types. */
@Composable
private fun PasswordGuidance(password: String) {
    if (password.isEmpty()) {
        Text(
            text = stringResource(Res.string.account_password_manager_tip),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val strength = PasswordPolicy.strengthOf(password)
    val (filled, color, label) = when (strength) {
        PasswordStrength.WEAK -> Triple(1, MaterialTheme.colorScheme.error, Res.string.account_password_strength_weak)
        PasswordStrength.FAIR -> Triple(2, MaterialTheme.colorScheme.tertiary, Res.string.account_password_strength_fair)
        PasswordStrength.STRONG -> Triple(3, MaterialTheme.colorScheme.primary, Res.string.account_password_strength_strong)
    }
    val text = stringResource(Res.string.account_password_strength, stringResource(label))
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            repeat(3) { index ->
                Box(
                    modifier = Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp))
                        .background(if (index < filled) color else MaterialTheme.colorScheme.surfaceVariant),
                )
            }
        }
        // Spoken only when the level changes, not on every key press.
        Text(
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = color,
        )
    }
}

@Composable
private fun PasswordVisibilityToggle(
    visible: Boolean,
    onToggle: () -> Unit,
) {
    IconButton(onClick = onToggle, modifier = Modifier.focusRing(CircleShape)) {
        Icon(
            imageVector = if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
            contentDescription = stringResource(if (visible) Res.string.login_password_hide else Res.string.login_password_show),
        )
    }
}

/** Messages that do not belong to a single field (those are shown at the field). */
@Composable
private fun AccountStatusMessage(
    state: PersonalAccountViewState,
    emit: (PersonalAccountEvent) -> Unit,
) {
    if (state.errorField != null || state.sheetError != null) return
    val message = state.message ?: return
    Text(
        // Read out by screen readers as soon as it appears (errors and confirmations alike).
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        text = message.text(),
        color = if (state.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
    )
    // A wrong password is most often a forgotten one: the way out is right here, with the address kept.
    if (message == PersonalAccountMessage.INVALID_CREDENTIALS && state.mode == PersonalAccountMode.SIGN_IN) {
        TextButton(
            onClick = { emit(PersonalAccountEvent.ModeChanged(PersonalAccountMode.RESET_PASSWORD)) },
            enabled = !state.isBusy,
            modifier = Modifier.focusRing(CircleShape),
        ) {
            Text(stringResource(Res.string.account_reset_title))
        }
    }
}

/** Spinner for requests without their own button (restoring, signing out, resending). */
@Composable
private fun AccountProgress(
    state: PersonalAccountViewState,
    isSubmitLoading: Boolean,
    lastAction: BusyAction,
) {
    val showsSpinner = state.isBusy && !isSubmitLoading && lastAction != BusyAction.GOOGLE && lastAction != BusyAction.APPLE
    if (state.mode.isForm) {
        if (showsSpinner) LoadingSpinner(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
    } else {
        // Status steps reserve the slot so the buttons below do not jump when the spinner appears.
        Box(modifier = Modifier.fillMaxWidth().heightIn(min = 24.dp), contentAlignment = Alignment.Center) {
            if (showsSpinner) LoadingSpinner(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
        }
    }
}

/** Shown where an account is created, whatever the method: how the data is handled, with the full policy one tap away. */
@Composable
private fun RegisterPrivacyNotice() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
    ) {
        Text(
            text = stringResource(Res.string.account_register_privacy),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        PrivacyPolicyTextLink()
    }
}

/** Buttons below the main one; which ones depends on the step. */
@Composable
private fun AccountModeActions(
    state: PersonalAccountViewState,
    onOpenTeams: (() -> Unit)?,
    emit: (PersonalAccountEvent) -> Unit,
) {
    when {
        state.mode == PersonalAccountMode.CONFIRM_LINK -> ConfirmLinkActions(state, emit)
        state.mode == PersonalAccountMode.SIGNED_IN -> SignedInActions(state, onOpenTeams, emit)
        state.mode == PersonalAccountMode.CHANGE_EMAIL ->
            CancelAction(state, PersonalAccountEvent.CancelEmailChange, emit)
        state.mode == PersonalAccountMode.CORRECT_EMAIL ->
            CancelAction(state, PersonalAccountEvent.CancelEmailCorrection, emit)
        state.mode == PersonalAccountMode.VERIFY_EMAIL || state.accountConflict -> VerificationActions(state, emit)
        state.mode == PersonalAccountMode.RESET_PASSWORD -> SwitchModeAction(state, PersonalAccountMode.SIGN_IN, emit)
        state.mode == PersonalAccountMode.SIGN_IN -> SwitchModeAction(state, PersonalAccountMode.REGISTER, emit)
        state.mode == PersonalAccountMode.REGISTER -> SwitchModeAction(state, PersonalAccountMode.SIGN_IN, emit)
    }
}

@Composable
private fun ConfirmLinkActions(
    state: PersonalAccountViewState,
    emit: (PersonalAccountEvent) -> Unit,
) {
    PrimaryButton(
        text = stringResource(Res.string.account_link_confirm, state.pendingLink?.displayName.orEmpty()),
        enabled = !state.isBusy,
        onClick = { emit(PersonalAccountEvent.ConfirmLink) },
        modifier = Modifier.fillMaxWidth(),
    )
    SecondaryButton(
        text = stringResource(Res.string.account_link_skip),
        enabled = !state.isBusy,
        onClick = { emit(PersonalAccountEvent.SkipLink) },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SignedInActions(
    state: PersonalAccountViewState,
    onOpenTeams: (() -> Unit)?,
    emit: (PersonalAccountEvent) -> Unit,
) {
    if (onOpenTeams != null) {
        PrimaryButton(
            text = stringResource(Res.string.account_my_teams),
            enabled = !state.isBusy,
            onClick = onOpenTeams,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    SecondaryButton(
        text = stringResource(Res.string.common_logout),
        enabled = !state.isBusy,
        onClick = { emit(PersonalAccountEvent.SignOut) },
        modifier = Modifier.fillMaxWidth(),
    )
    if (state.canOfferEmailChange) {
        TextButton(onClick = { emit(PersonalAccountEvent.StartEmailChange) }, enabled = !state.isBusy, modifier = Modifier.focusRing(CircleShape)) {
            Text(stringResource(Res.string.account_change_email_link))
        }
    }
}

@Composable
private fun VerificationActions(
    state: PersonalAccountViewState,
    emit: (PersonalAccountEvent) -> Unit,
) {
    if (state.mode == PersonalAccountMode.VERIFY_EMAIL) {
        val openMailApp = rememberMailAppOpener()
        if (openMailApp != null) {
            SecondaryButton(
                text = stringResource(Res.string.account_verify_open_mail),
                onClick = openMailApp,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        val isCoolingDown = state.resendCooldownSeconds > 0
        SecondaryButton(
            text = if (isCoolingDown) {
                stringResource(Res.string.account_verify_resend_wait, state.resendCooldownSeconds)
            } else {
                stringResource(Res.string.account_verify_resend)
            },
            enabled = !state.isBusy && !isCoolingDown,
            onClick = { emit(PersonalAccountEvent.ResendVerification) },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(Res.string.account_verify_tip),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = {
            emit(PersonalAccountEvent.StartEmailCorrection)
        }, enabled = !state.isBusy, modifier = Modifier.focusRing(CircleShape)) {
            Text(stringResource(Res.string.account_correct_email_link))
        }
    }
    TextButton(onClick = { emit(PersonalAccountEvent.SignOut) }, enabled = !state.isBusy, modifier = Modifier.focusRing(CircleShape)) {
        Text(stringResource(Res.string.common_logout))
    }
}

@Composable
private fun CancelAction(
    state: PersonalAccountViewState,
    event: PersonalAccountEvent,
    emit: (PersonalAccountEvent) -> Unit,
) {
    TextButton(onClick = { emit(event) }, enabled = !state.isBusy, modifier = Modifier.focusRing(CircleShape)) {
        Text(stringResource(Res.string.account_correct_email_cancel))
    }
}

/** Link between the sign-in and registration form (and back from the password reset). */
@Composable
private fun SwitchModeAction(
    state: PersonalAccountViewState,
    target: PersonalAccountMode,
    emit: (PersonalAccountEvent) -> Unit,
) {
    TextButton(onClick = { emit(PersonalAccountEvent.ModeChanged(target)) }, enabled = !state.isBusy, modifier = Modifier.focusRing(CircleShape)) {
        Text(
            stringResource(
                if (target == PersonalAccountMode.REGISTER) Res.string.account_no_account else Res.string.account_use_existing,
            ),
        )
    }
}

@Composable
private fun PersonalAccountMessage.text(): String = when (this) {
    PersonalAccountMessage.PASSWORD_TOO_SHORT -> stringResource(Res.string.account_error_password_short, PasswordPolicy.MIN_LENGTH)
    PersonalAccountMessage.PASSWORD_MISMATCH -> stringResource(Res.string.account_error_password_mismatch)
    PersonalAccountMessage.INVALID_EMAIL -> stringResource(Res.string.account_error_invalid_email)
    PersonalAccountMessage.MISSING_PASSWORD -> stringResource(Res.string.account_error_password)
    PersonalAccountMessage.INVALID_CREDENTIALS -> stringResource(Res.string.account_error_credentials)
    PersonalAccountMessage.WRONG_PASSWORD -> stringResource(Res.string.account_delete_error_wrong_password)
    PersonalAccountMessage.SESSION_INVALID -> stringResource(Res.string.account_session_invalid)
    PersonalAccountMessage.EMAIL_UNCHANGED -> stringResource(Res.string.account_change_email_unchanged)
    PersonalAccountMessage.EMAIL_IN_USE -> stringResource(Res.string.account_change_email_in_use)
    PersonalAccountMessage.EMAIL_CHANGE_SENT -> stringResource(Res.string.account_change_email_sent)
    PersonalAccountMessage.EMAIL_CORRECTION_READY -> stringResource(Res.string.account_correct_email_done)
    PersonalAccountMessage.WEAK_PASSWORD -> stringResource(Res.string.account_error_weak_password)
    PersonalAccountMessage.TOO_MANY_ATTEMPTS -> stringResource(Res.string.account_error_too_many_attempts)
    PersonalAccountMessage.NETWORK -> stringResource(Res.string.account_error_network)
    PersonalAccountMessage.SIGN_OUT_FAILED -> stringResource(Res.string.account_error_sign_out)
    PersonalAccountMessage.ERROR -> stringResource(Res.string.account_error)
    PersonalAccountMessage.REGISTRATION_UNKNOWN -> stringResource(Res.string.account_error_registration_unknown)
    PersonalAccountMessage.REGISTRATION_RECOVERED -> stringResource(Res.string.account_registration_recovered)
    PersonalAccountMessage.ACCOUNT_CONFLICT -> stringResource(Res.string.account_conflict)
    PersonalAccountMessage.RESET_SENT -> stringResource(Res.string.account_reset_sent)
    PersonalAccountMessage.VERIFICATION_SENT -> stringResource(Res.string.account_verify_sent)
    PersonalAccountMessage.NOT_VERIFIED -> stringResource(Res.string.account_not_verified)
    PersonalAccountMessage.ACCOUNT_EXISTS -> stringResource(Res.string.account_exists)
    PersonalAccountMessage.CREDENTIAL_IN_USE -> stringResource(Res.string.account_credential_in_use)
    PersonalAccountMessage.LINKED -> stringResource(Res.string.account_linked)
}

/** Which button started the running request (UI-only, decides where the spinner is shown). */
private enum class BusyAction { SUBMIT, GOOGLE, APPLE, OTHER }

/** Compact, start-aligned header for forms; the icon header is reserved for status steps. */
@Composable
private fun FormHeader(
    title: String?,
    description: String,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = DimensionsImplementation.spacing.spacingXXS),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
    ) {
        if (title !=
            null
        ) {
            Text(
                text = title,
                modifier = Modifier.semantics {
                    heading()
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Text(text = description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Text field of the account forms: leading icon, error shown at the field, optional requirement hint
 * that turns primary once fulfilled.
 */
@Composable
private fun AccountTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    leadingIcon: ImageVector,
    enabled: Boolean,
    error: String?,
    focusRequester: FocusRequester,
    contentType: ContentType,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    hint: String? = null,
    isHintFulfilled: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    val fieldColor = appDesignStyle().surfaceColor
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).semantics { this.contentType = contentType },
        enabled = enabled,
        label = { Text(label) },
        leadingIcon = { Icon(leadingIcon, contentDescription = null) },
        trailingIcon = trailingIcon,
        isError = error != null,
        supportingText = when {
            error != null -> {
                { Text(error) }
            }
            hint != null -> {
                {
                    Text(
                        text = hint,
                        color = if (isHintFulfilled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            else -> null
        },
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = fieldColor,
            unfocusedContainerColor = fieldColor,
            disabledContainerColor = fieldColor,
            errorContainerColor = fieldColor,
        ),
    )
}

/** Google's guidelines: neutral surface with outline, the multicolour "G" and "Continue with Google". */
@Composable
private fun GoogleSignInButton(
    enabled: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
) {
    ProviderButton(
        label = stringResource(Res.string.account_google),
        enabled = enabled,
        isLoading = isLoading,
        onClick = onClick,
        containerColor = appDesignStyle().surfaceColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Image(painter = painterResource(Res.drawable.ic_google_logo), contentDescription = null, modifier = Modifier.size(20.dp))
    }
}

/** Apple's guidelines: black button with white logo and text, white button with black content on dark backgrounds. */
@Composable
private fun AppleSignInButton(
    enabled: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
) {
    val isDarkBackground = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val container = if (isDarkBackground) Color.White else Color.Black
    val content = if (isDarkBackground) Color.Black else Color.White
    ProviderButton(
        label = stringResource(Res.string.account_apple),
        enabled = enabled,
        isLoading = isLoading,
        onClick = onClick,
        containerColor = container,
        contentColor = content,
        border = null,
    ) {
        Icon(painter = painterResource(Res.drawable.ic_apple_logo), contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun ProviderButton(
    label: String,
    enabled: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    border: BorderStroke?,
    logo: @Composable () -> Unit,
) {
    Button(
        onClick = onClick,
        // While loading the button keeps its colours; only the other actions are disabled.
        enabled = enabled || isLoading,
        shape = MaterialTheme.shapes.medium,
        border = border,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.5f),
            disabledContentColor = contentColor.copy(alpha = 0.5f),
        ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).focusRing(MaterialTheme.shapes.medium),
    ) {
        if (isLoading) {
            LoadingSpinner(color = contentColor, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
        } else {
            logo()
            Spacer(modifier = Modifier.width(DimensionsImplementation.spacing.spacingXS))
            Text(text = label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}

@ScreenPreviews
@Composable
private fun PersonalAccountScreenPreview() {
    AppPreview {
        PersonalAccountScreen(
            state = PersonalAccountViewState(email = "alex@example.com"),
            onEvent = {},
        )
    }
}

private val SignInProvider.displayName: String
    get() = when (this) {
        SignInProvider.GOOGLE -> "Google"
        SignInProvider.APPLE -> "Apple"
    }
