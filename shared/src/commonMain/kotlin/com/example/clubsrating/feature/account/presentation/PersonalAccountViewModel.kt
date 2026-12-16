package com.example.clubsrating.feature.account.presentation

import androidx.lifecycle.viewModelScope
import com.example.clubsrating.analytics.AnalyticsAuthMethod
import com.example.clubsrating.analytics.AnalyticsEventName
import com.example.clubsrating.analytics.AuthAnalyticsEvent
import com.example.clubsrating.analytics.trackAuthFlow
import com.example.clubsrating.base.BaseViewModel
import com.example.clubsrating.feature.account.domain.AccountCollisionException
import com.example.clubsrating.feature.account.domain.AccountDeletionRepository
import com.example.clubsrating.feature.account.domain.AccountNetworkException
import com.example.clubsrating.feature.account.domain.AccountSessionInvalidException
import com.example.clubsrating.feature.account.domain.InvalidCredentialsException
import com.example.clubsrating.feature.account.domain.InvalidEmailException
import com.example.clubsrating.feature.account.domain.PersonalAccount
import com.example.clubsrating.feature.account.domain.PersonalAccountRepository
import com.example.clubsrating.feature.account.domain.ProviderCredential
import com.example.clubsrating.feature.account.domain.ProviderResult
import com.example.clubsrating.feature.account.domain.SignInProvider
import com.example.clubsrating.feature.account.domain.TooManyAttemptsException
import com.example.clubsrating.feature.account.domain.WeakPasswordException
import com.example.clubsrating.feature.account.domain.WrongPasswordException
import com.example.clubsrating.feature.account.domain.usecase.AccountInputProblem
import com.example.clubsrating.feature.account.domain.usecase.LinkProviderOutcome
import com.example.clubsrating.feature.account.domain.usecase.LinkProviderUseCase
import com.example.clubsrating.feature.account.domain.usecase.ProviderSignInOutcome
import com.example.clubsrating.feature.account.domain.usecase.RegisterWithPasswordUseCase
import com.example.clubsrating.feature.account.domain.usecase.RegistrationOutcome
import com.example.clubsrating.feature.account.domain.usecase.RegistrationRecovery
import com.example.clubsrating.feature.account.domain.usecase.SignInWithProviderUseCase
import com.example.clubsrating.feature.account.domain.usecase.ValidateAccountInputUseCase
import com.example.clubsrating.feature.account.domain.usecase.classifyRegistrationRecovery
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

internal class PersonalAccountViewModel(
    private val repository: PersonalAccountRepository,
    private val deletion: AccountDeletionRepository,
    private val registerWithPassword: RegisterWithPasswordUseCase,
    private val signInWithProvider: SignInWithProviderUseCase,
    private val linkProvider: LinkProviderUseCase,
    private val validateInput: ValidateAccountInputUseCase,
) : BaseViewModel<PersonalAccountViewState, PersonalAccountEvent>(
    initialState = PersonalAccountViewState(mode = PersonalAccountMode.RESTORE, isBusy = true),
) {
    private var nextRequestId = 0L
    private var pendingRequestId: Long? = null
    private var pendingRequestIsLink = false
    private var pendingRequestProvider: SignInProvider? = null

    // Account signed in with its existing method while a provider link waits for explicit confirmation.
    private var linkAccount: PersonalAccount? = null
    private var registrationRecoveryEmail: String? = null
    private var displayedAccountId: String? = null
    private var silentCheck: Job? = null
    private var resendCooldown: Job? = null

    // Mode shown when no account is signed in; the entry point decides (sign in vs. create account).
    private var preferredMode = PersonalAccountMode.SIGN_IN

    init {
        restoreAccount()
    }

    private fun restoreAccount() {
        updateState { copy(mode = PersonalAccountMode.RESTORE, isBusy = true, message = null) }
        viewModelScope.launch {
            repository.currentAccount(refresh = true).fold(
                onSuccess = { account ->
                    val recoveryEmail = registrationRecoveryEmail
                    if (recoveryEmail != null) {
                        handleRegistrationRecovery(recoveryEmail, classifyRegistrationRecovery(recoveryEmail, account))
                    } else if (account != null && state.accountConflict) {
                        displayedAccountId = account.id
                        showMessage(PersonalAccountMessage.ACCOUNT_CONFLICT, isError = true)
                    } else if (account == null) {
                        displayedAccountId = null
                        updateState { copy(mode = preferredMode, isBusy = false, accountConflict = false) }
                    } else {
                        showAccount(account)
                    }
                },
                onFailure = { showError(it) },
            )
        }
    }

    override fun onEvent(event: PersonalAccountEvent) {
        when (event) {
            is PersonalAccountEvent.PreferMode -> preferMode(event.mode)
            is PersonalAccountEvent.ProviderResultReceived -> onProviderResult(event.requestId, event.result)
            PersonalAccountEvent.CheckVerificationSilently -> checkVerificationSilently()
            PersonalAccountEvent.ConsumeProviderRequest -> updateState { copy(providerRequest = null) }
            PersonalAccountEvent.ConsumeAccountVerified -> updateState { copy(isAccountVerified = false) }
            PersonalAccountEvent.DismissError -> updateState { copy(message = null, isError = false) }
            PersonalAccountEvent.ShowSessionInvalid -> showMessage(PersonalAccountMessage.SESSION_INVALID, isError = true)
            else -> onInput(event)
        }
    }

    private fun preferMode(mode: PersonalAccountMode) {
        if (mode != PersonalAccountMode.SIGN_IN && mode != PersonalAccountMode.REGISTER) return
        preferredMode = mode
        val current = state
        if (!current.isBusy && (current.mode == PersonalAccountMode.SIGN_IN || current.mode == PersonalAccountMode.REGISTER)) {
            updateState { copy(mode = mode, password = "", confirmPassword = "", message = null, isError = false) }
        }
    }

    /** User input; ignored while a request is running. */
    private fun onInput(event: PersonalAccountEvent) {
        if (state.isBusy) return
        when (event) {
            is PersonalAccountEvent.EmailChanged -> updateState { copy(email = event.value, message = null) }
            is PersonalAccountEvent.PasswordChanged -> updateState { copy(password = event.value, message = null) }
            is PersonalAccountEvent.ConfirmPasswordChanged -> updateState { copy(confirmPassword = event.value, message = null) }
            is PersonalAccountEvent.ModeChanged -> updateState {
                copy(mode = event.mode, password = "", confirmPassword = "", message = null, isError = false)
            }
            PersonalAccountEvent.Submit -> submit()
            PersonalAccountEvent.Google -> requestProvider(SignInProvider.GOOGLE, isLink = false)
            PersonalAccountEvent.Apple -> requestProvider(SignInProvider.APPLE, isLink = false)
            PersonalAccountEvent.ResendVerification -> sendVerification()
            PersonalAccountEvent.SignOut -> signOut()
            PersonalAccountEvent.ConfirmLink -> state.pendingLink?.let { requestProvider(it, isLink = true) }
            PersonalAccountEvent.SkipLink -> {
                trackAuthFlow(AuthAnalyticsEvent.PROVIDER_LINK_SKIPPED, method = state.pendingLink?.analyticsMethod)
                finishLink(message = null)
            }
            PersonalAccountEvent.CancelLink -> updateState { copy(pendingLink = null, message = null) }
            PersonalAccountEvent.StartEmailCorrection -> if (state.mode == PersonalAccountMode.VERIFY_EMAIL) {
                trackAuthFlow(AuthAnalyticsEvent.EMAIL_CORRECTION_STARTED)
                updateState { copy(mode = PersonalAccountMode.CORRECT_EMAIL, password = "", message = null, isError = false) }
            }
            PersonalAccountEvent.CancelEmailCorrection -> if (state.mode == PersonalAccountMode.CORRECT_EMAIL) {
                updateState { copy(mode = PersonalAccountMode.VERIFY_EMAIL, password = "", message = null, isError = false) }
            }
            PersonalAccountEvent.StartEmailChange -> if (state.canOfferEmailChange) {
                updateState { copy(mode = PersonalAccountMode.CHANGE_EMAIL, newEmail = "", password = "", message = null, isError = false) }
            }
            PersonalAccountEvent.CancelEmailChange -> if (state.mode == PersonalAccountMode.CHANGE_EMAIL) {
                updateState { copy(mode = PersonalAccountMode.SIGNED_IN, newEmail = "", password = "", message = null, isError = false) }
            }
            is PersonalAccountEvent.NewEmailChanged -> updateState { copy(newEmail = event.value, message = null) }
            is PersonalAccountEvent.PreferMode,
            is PersonalAccountEvent.ProviderResultReceived,
            PersonalAccountEvent.CheckVerificationSilently,
            PersonalAccountEvent.ConsumeProviderRequest,
            PersonalAccountEvent.ConsumeAccountVerified,
            PersonalAccountEvent.DismissError,
            PersonalAccountEvent.ShowSessionInvalid,
            -> Unit
        }
    }

    private fun onProviderResult(
        requestId: Long,
        result: ProviderResult,
    ) {
        if (pendingRequestId != requestId) return
        pendingRequestId = null
        when (result) {
            is ProviderResult.Success -> launchAction {
                if (pendingRequestIsLink) link(result.credential) else signInWithCredential(result.credential)
            }
            ProviderResult.Cancelled -> updateState { copy(isBusy = false) }
            ProviderResult.Failure -> {
                trackAuthFlow(
                    if (pendingRequestIsLink) AuthAnalyticsEvent.PROVIDER_LINK_FAILED else AuthAnalyticsEvent.LOGIN_FAILED,
                    method = pendingRequestProvider?.analyticsMethod,
                    reason = PersonalAccountMessage.ERROR,
                )
                showMessage(PersonalAccountMessage.ERROR, isError = true)
            }
        }
    }

    private suspend fun signInWithCredential(credential: ProviderCredential) {
        val method = credential.provider.analyticsMethod
        when (val outcome = signInWithProvider(credential)) {
            is ProviderSignInOutcome.SignedIn -> {
                trackAuthFlow(AuthAnalyticsEvent.LOGIN_SUCCEEDED, method = method)
                onSignedIn(outcome.account)
            }
            ProviderSignInOutcome.Cancelled -> updateState { copy(isBusy = false) }
            // Never link on a matching email alone: the user first proves the existing account.
            is ProviderSignInOutcome.ExistingAccountFound -> {
                trackAuthFlow(AuthAnalyticsEvent.LOGIN_FAILED, method = method, reason = PersonalAccountMessage.ACCOUNT_EXISTS)
                updateState {
                    copy(
                        mode = PersonalAccountMode.SIGN_IN,
                        email = outcome.email ?: email,
                        pendingLink = outcome.provider,
                        isBusy = false,
                        message = null,
                    )
                }
            }
            is ProviderSignInOutcome.Failed -> {
                trackAuthFlow(AuthAnalyticsEvent.LOGIN_FAILED, method = method, reason = outcome.cause.toMessage())
                showError(outcome.cause)
            }
        }
    }

    private suspend fun link(credential: ProviderCredential) {
        val accountId = linkAccount?.id
        if (accountId == null) {
            showMessage(PersonalAccountMessage.ERROR, isError = true)
            return
        }
        val method = credential.provider.analyticsMethod
        when (val outcome = linkProvider(accountId, credential)) {
            is LinkProviderOutcome.Linked -> {
                trackAuthFlow(AuthAnalyticsEvent.PROVIDER_LINKED, method = method)
                linkAccount = outcome.account
                finishLink(PersonalAccountMessage.LINKED)
            }
            LinkProviderOutcome.Cancelled -> updateState { copy(isBusy = false) }
            LinkProviderOutcome.CredentialInUse -> {
                trackAuthFlow(AuthAnalyticsEvent.PROVIDER_LINK_FAILED, method = method, reason = PersonalAccountMessage.CREDENTIAL_IN_USE)
                finishLink(PersonalAccountMessage.CREDENTIAL_IN_USE)
            }
            is LinkProviderOutcome.Failed -> {
                trackAuthFlow(AuthAnalyticsEvent.PROVIDER_LINK_FAILED, method = method, reason = outcome.cause.toMessage())
                showError(outcome.cause)
            }
        }
    }

    private fun onSignedIn(account: PersonalAccount) {
        if (state.pendingLink == null) {
            showAccount(account)
            return
        }
        linkAccount = account
        displayedAccountId = account.id
        updateState {
            copy(
                mode = PersonalAccountMode.CONFIRM_LINK,
                email = account.email.orEmpty(),
                password = "",
                isBusy = false,
                message = null,
                isError = false,
            )
        }
    }

    private fun finishLink(message: PersonalAccountMessage?) {
        val account = linkAccount
        linkAccount = null
        updateState { copy(pendingLink = null) }
        if (account == null) {
            showMessage(PersonalAccountMessage.ERROR, isError = true)
            return
        }
        showAccount(account)
        if (message != null) showMessage(message, isError = message == PersonalAccountMessage.CREDENTIAL_IN_USE)
    }

    private fun submit() {
        val current = state
        if (current.mode == PersonalAccountMode.SIGNED_IN || current.mode == PersonalAccountMode.CONFIRM_LINK) return
        if (current.mode == PersonalAccountMode.CHANGE_EMAIL) {
            changeEmail(current)
            return
        }
        if (current.mode == PersonalAccountMode.RESTORE) {
            restoreAccount()
            return
        }
        if (current.mode == PersonalAccountMode.VERIFY_EMAIL) {
            refreshAccount()
            return
        }
        if (current.mode == PersonalAccountMode.CORRECT_EMAIL) {
            deleteUnverifiedAccount(current.password)
            return
        }
        val tracking = current.mode.passwordFlowEvents()
        tracking?.let { trackAuthFlow(it.clicked, method = AnalyticsAuthMethod.PASSWORD) }
        val email = current.email.trim()
        val problem = when (current.mode) {
            PersonalAccountMode.REGISTER -> validateInput.forRegistration(email, current.password, current.confirmPassword)
            PersonalAccountMode.RESET_PASSWORD -> validateInput.forPasswordReset(email)
            else -> validateInput.forSignIn(email, current.password)
        }
        val validationError = problem?.toMessage()
        if (validationError != null) {
            tracking?.let { trackAuthFlow(it.failed, method = AnalyticsAuthMethod.PASSWORD, reason = validationError) }
            showMessage(validationError, isError = true)
            return
        }
        // The password stays in the field until the step succeeded, so a failed attempt can be retried as is.
        updateState { copy(isBusy = true, message = null) }
        launchAction {
            when (current.mode) {
                PersonalAccountMode.SIGN_IN -> repository.signIn(email, current.password).fold(
                    onSuccess = {
                        trackAuthFlow(AuthAnalyticsEvent.LOGIN_SUCCEEDED, method = AnalyticsAuthMethod.PASSWORD)
                        onSignedIn(it)
                    },
                    onFailure = {
                        trackAuthFlow(AuthAnalyticsEvent.LOGIN_FAILED, method = AnalyticsAuthMethod.PASSWORD, reason = it.toMessage())
                        showError(it)
                    },
                )
                PersonalAccountMode.REGISTER -> handleRegistration(email, registerWithPassword(email, current.password))
                PersonalAccountMode.RESET_PASSWORD -> repository.sendPasswordResetEmail(email).fold(
                    onSuccess = {
                        trackAuthFlow(AuthAnalyticsEvent.PASSWORD_RESET_REQUESTED)
                        showMessage(PersonalAccountMessage.RESET_SENT, isError = false)
                    },
                    onFailure = { showError(it) },
                )
                PersonalAccountMode.VERIFY_EMAIL,
                PersonalAccountMode.CORRECT_EMAIL,
                PersonalAccountMode.CHANGE_EMAIL,
                PersonalAccountMode.RESTORE,
                PersonalAccountMode.SIGNED_IN,
                PersonalAccountMode.CONFIRM_LINK,
                -> error(
                    "This mode is handled before validation.",
                )
            }
        }
    }

    private fun handleRegistration(
        email: String,
        outcome: RegistrationOutcome,
    ) {
        when (outcome) {
            is RegistrationOutcome.Created -> {
                trackAuthFlow(AuthAnalyticsEvent.ACCOUNT_REGISTER_SUCCEEDED, method = AnalyticsAuthMethod.PASSWORD)
                val verificationMail = outcome.verificationMail
                if (verificationMail == null) {
                    showAccount(outcome.account)
                } else {
                    displayedAccountId = outcome.account.id
                    updateState { copy(mode = PersonalAccountMode.VERIFY_EMAIL, password = "", confirmPassword = "") }
                    verificationMail.fold(
                        onSuccess = {
                            startResendCooldown()
                            showMessage(PersonalAccountMessage.VERIFICATION_SENT, isError = false)
                        },
                        onFailure = { showError(it) },
                    )
                }
            }
            // Keeps the password: most people then sign in with the one they just typed.
            RegistrationOutcome.EmailInUse -> {
                trackRegistrationFailed(PersonalAccountMessage.ACCOUNT_EXISTS)
                updateState { copy(mode = PersonalAccountMode.SIGN_IN) }
                showMessage(PersonalAccountMessage.ACCOUNT_EXISTS, isError = true)
            }
            // Rejected before creation: nothing to recover, the user just corrects the input.
            is RegistrationOutcome.Rejected -> {
                trackRegistrationFailed(outcome.cause.toMessage())
                showError(outcome.cause)
            }
            is RegistrationOutcome.Recovered -> {
                trackRegistrationFailed(PersonalAccountMessage.REGISTRATION_UNKNOWN)
                registrationRecoveryEmail = email
                handleRegistrationRecovery(email, outcome.recovery)
            }
            RegistrationOutcome.Unconfirmed -> {
                trackRegistrationFailed(PersonalAccountMessage.REGISTRATION_UNKNOWN)
                registrationRecoveryEmail = email
                updateState { copy(mode = PersonalAccountMode.RESTORE, password = "") }
                showMessage(PersonalAccountMessage.REGISTRATION_UNKNOWN, isError = true)
            }
        }
    }

    private fun trackRegistrationFailed(reason: PersonalAccountMessage) {
        trackAuthFlow(AuthAnalyticsEvent.ACCOUNT_REGISTER_FAILED, method = AnalyticsAuthMethod.PASSWORD, reason = reason)
    }

    private fun handleRegistrationRecovery(
        email: String,
        recovery: RegistrationRecovery,
    ) {
        when (recovery) {
            RegistrationRecovery.NotCreated -> {
                registrationRecoveryEmail = null
                updateState { copy(mode = PersonalAccountMode.SIGN_IN, accountConflict = false) }
                showMessage(PersonalAccountMessage.REGISTRATION_UNKNOWN, isError = true)
            }
            is RegistrationRecovery.OtherAccount -> {
                displayedAccountId = recovery.account.id
                updateState { copy(mode = PersonalAccountMode.RESTORE, password = "", accountConflict = true) }
                showMessage(PersonalAccountMessage.ACCOUNT_CONFLICT, isError = true)
            }
            is RegistrationRecovery.Verified -> {
                registrationRecoveryEmail = null
                showAccount(recovery.account)
            }
            is RegistrationRecovery.AwaitingVerification -> {
                registrationRecoveryEmail = null
                displayedAccountId = recovery.account.id
                updateState {
                    copy(
                        mode = PersonalAccountMode.VERIFY_EMAIL,
                        email = recovery.account.email.orEmpty(),
                        password = "",
                        accountConflict = false,
                    )
                }
                showMessage(PersonalAccountMessage.REGISTRATION_RECOVERED, isError = false)
            }
        }
    }

    /**
     * Typo in the email: the still unverified account is deleted (after confirming the password) so the
     * address is free again, and registration starts over with the old address prefilled for correcting.
     */
    private fun deleteUnverifiedAccount(password: String) {
        if (password.isEmpty()) {
            showMessage(PersonalAccountMessage.MISSING_PASSWORD, isError = true)
            return
        }
        updateState { copy(isBusy = true, message = null) }
        launchAction {
            val account = repository.currentAccount(refresh = true).getOrElse {
                showError(it)
                return@launchAction
            }
            when {
                account == null || account.id != displayedAccountId -> {
                    showMessage(PersonalAccountMessage.ERROR, isError = true)
                    return@launchAction
                }
                // Verified in the meantime: nothing to correct any more.
                account.isEmailVerified -> {
                    showAccount(account)
                    return@launchAction
                }
            }
            // An unverified account cannot have joined or registered a team, so no team is deleted with it.
            val result = deletion.reauthenticateWithPassword(password).fold(
                onSuccess = { deletion.deleteAccount(soleHostTeamIds = emptyList()) },
                onFailure = { Result.failure(it) },
            )
            result.fold(
                onSuccess = {
                    trackAuthFlow(AuthAnalyticsEvent.EMAIL_CORRECTION_COMPLETED)
                    displayedAccountId = null
                    registrationRecoveryEmail = null
                    updateState {
                        copy(
                            mode = PersonalAccountMode.REGISTER,
                            password = "",
                            confirmPassword = "",
                            isBusy = false,
                            accountConflict = false,
                            message = PersonalAccountMessage.EMAIL_CORRECTION_READY,
                            isError = false,
                        )
                    }
                },
                onFailure = { showError(it) },
            )
        }
    }

    private fun refreshAccount() {
        updateState { copy(isBusy = true, message = null) }
        viewModelScope.launch {
            repository.currentAccount(refresh = true).fold(
                onSuccess = { account ->
                    when {
                        account == null -> showMessage(PersonalAccountMessage.ERROR, isError = true)
                        account.id != displayedAccountId -> {
                            displayedAccountId = account.id
                            updateState { copy(mode = PersonalAccountMode.RESTORE, accountConflict = true) }
                            showMessage(PersonalAccountMessage.ACCOUNT_CONFLICT, isError = true)
                        }
                        account.isEmailVerified -> showAccount(account)
                        else -> showMessage(PersonalAccountMessage.NOT_VERIFIED, isError = false)
                    }
                },
                onFailure = { showError(it) },
            )
        }
    }

    /**
     * Background check while the verification screen is visible. Stays silent: no spinner, no messages;
     * it only moves on once the displayed account is verified. The button keeps the explicit check with feedback.
     */
    private fun checkVerificationSilently() {
        if (state.mode != PersonalAccountMode.VERIFY_EMAIL || state.isBusy || silentCheck?.isActive == true) return
        silentCheck = viewModelScope.launch {
            val result = repository.currentAccount(refresh = true)
            if (result.exceptionOrNull() is AccountSessionInvalidException) {
                dropInvalidSession()
                return@launch
            }
            val account = result.getOrNull() ?: return@launch
            val current = state
            if (account.isEmailVerified &&
                account.id == displayedAccountId &&
                current.mode == PersonalAccountMode.VERIFY_EMAIL &&
                !current.isBusy
            ) {
                showAccount(account)
            }
        }
    }

    private fun sendVerification() {
        if (state.resendCooldownSeconds > 0) return
        val accountId = displayedAccountId
        if (accountId == null) {
            showMessage(PersonalAccountMessage.ERROR, isError = true)
            return
        }
        updateState { copy(isBusy = true, message = null) }
        launchAction {
            repository.sendVerificationEmail(accountId).fold(
                onSuccess = {
                    startResendCooldown()
                    trackAuthFlow(AuthAnalyticsEvent.VERIFICATION_RESENT)
                    showMessage(PersonalAccountMessage.VERIFICATION_SENT, isError = false)
                },
                onFailure = { showError(it) },
            )
        }
    }

    /** A fresh mail just went out: asking for the next one right away only fills the inbox and hits the server limits. */
    private fun startResendCooldown() {
        resendCooldown?.cancel()
        updateState { copy(resendCooldownSeconds = RESEND_COOLDOWN_SECONDS) }
        resendCooldown = viewModelScope.launch {
            while (state.resendCooldownSeconds > 0) {
                delay(1_000.milliseconds)
                updateState { copy(resendCooldownSeconds = (resendCooldownSeconds - 1).coerceAtLeast(0)) }
            }
        }
    }

    private fun signOut() {
        val accountId = displayedAccountId
        if (accountId == null) {
            showMessage(PersonalAccountMessage.ERROR, isError = true)
            return
        }
        updateState { copy(isBusy = true, message = null) }
        launchAction {
            repository.signOut(accountId).fold(
                onSuccess = {
                    trackAuthFlow(AuthAnalyticsEvent.SIGNED_OUT)
                    registrationRecoveryEmail = null
                    displayedAccountId = null
                    linkAccount = null
                    updateState {
                        copy(
                            mode = PersonalAccountMode.SIGN_IN,
                            email = "",
                            password = "",
                            isBusy = false,
                            accountConflict = false,
                            pendingLink = null,
                        )
                    }
                },
                onFailure = { showMessage(PersonalAccountMessage.SIGN_OUT_FAILED, isError = true) },
            )
        }
    }

    private fun requestProvider(
        provider: SignInProvider,
        isLink: Boolean,
    ) {
        val requestId = ++nextRequestId
        pendingRequestId = requestId
        pendingRequestIsLink = isLink
        pendingRequestProvider = provider
        if (!isLink) trackAuthFlow(AuthAnalyticsEvent.LOGIN_SUBMIT_CLICKED, method = provider.analyticsMethod)
        updateState { copy(isBusy = true, password = "", message = null, providerRequest = ProviderRequest(requestId, provider)) }
    }

    private fun changeEmail(current: PersonalAccountViewState) {
        val accountId = displayedAccountId
        val newEmail = current.newEmail.trim()
        val validationError = if (accountId == null) {
            PersonalAccountMessage.ERROR
        } else {
            validateInput.forEmailChange(newEmail, current.email, current.password)?.toMessage()
        }
        if (validationError != null || accountId == null) {
            showMessage(validationError ?: PersonalAccountMessage.ERROR, isError = true)
            return
        }
        updateState { copy(isBusy = true, message = null) }
        launchAction {
            repository.changeEmail(accountId, current.password, newEmail).fold(
                onSuccess = {
                    trackAuthFlow(AuthAnalyticsEvent.EMAIL_CHANGE_REQUESTED)
                    // The address only changes after the link is opened; until then the account keeps the old one.
                    updateState {
                        copy(
                            mode = PersonalAccountMode.SIGNED_IN,
                            newEmail = "",
                            password = "",
                            isBusy = false,
                            message = PersonalAccountMessage.EMAIL_CHANGE_SENT,
                            isError = false,
                        )
                    }
                },
                onFailure = { error ->
                    val message = if (error is AccountCollisionException) PersonalAccountMessage.EMAIL_IN_USE else error.toMessage()
                    trackAuthFlow(AuthAnalyticsEvent.EMAIL_CHANGE_FAILED, reason = message)
                    if (error is AccountSessionInvalidException) showError(error) else showMessage(message, isError = true)
                },
            )
        }
    }

    /** Deleted, disabled or revoked elsewhere: forget the sign-in on this device and ask to sign in again. */
    private fun dropInvalidSession() {
        trackAuthFlow(AuthAnalyticsEvent.SESSION_INVALIDATED)
        registrationRecoveryEmail = null
        displayedAccountId = null
        linkAccount = null
        updateState { copy(isBusy = true, message = null) }
        launchAction {
            repository.forgetInvalidSession()
            updateState {
                copy(
                    mode = PersonalAccountMode.SIGN_IN,
                    password = "",
                    newEmail = "",
                    isBusy = false,
                    accountConflict = false,
                    pendingLink = null,
                    canChangeEmail = false,
                    message = PersonalAccountMessage.SESSION_INVALID,
                    isError = true,
                )
            }
        }
    }

    private fun showAccount(account: PersonalAccount) {
        if (account.isEmailVerified && state.mode == PersonalAccountMode.VERIFY_EMAIL) trackAuthFlow(AuthAnalyticsEvent.EMAIL_VERIFIED)
        displayedAccountId = account.id
        updateState {
            copy(
                mode = if (account.isEmailVerified) PersonalAccountMode.SIGNED_IN else PersonalAccountMode.VERIFY_EMAIL,
                email = account.email.orEmpty(),
                password = "",
                isBusy = false,
                accountConflict = false,
                canChangeEmail = account.hasPassword,
                message = null,
                isError = false,
            )
        }
        if (account.isEmailVerified) updateState { copy(isAccountVerified = true) }
    }

    private fun showError(error: Throwable) {
        if (error is AccountSessionInvalidException) {
            dropInvalidSession()
            return
        }
        showMessage(error.toMessage(), isError = true)
    }

    private fun showMessage(
        message: PersonalAccountMessage,
        isError: Boolean,
    ) {
        updateState { copy(isBusy = false, message = message, isError = isError, failureId = if (isError) failureId + 1 else failureId) }
    }
}

internal fun Throwable.toMessage(): PersonalAccountMessage = when (this) {
    is InvalidCredentialsException -> PersonalAccountMessage.INVALID_CREDENTIALS
    is WrongPasswordException -> PersonalAccountMessage.WRONG_PASSWORD
    is InvalidEmailException -> PersonalAccountMessage.INVALID_EMAIL
    is WeakPasswordException -> PersonalAccountMessage.WEAK_PASSWORD
    is TooManyAttemptsException -> PersonalAccountMessage.TOO_MANY_ATTEMPTS
    is AccountNetworkException -> PersonalAccountMessage.NETWORK
    is AccountSessionInvalidException -> PersonalAccountMessage.SESSION_INVALID
    else -> PersonalAccountMessage.ERROR
}

private class PasswordFlowEvents(val clicked: AnalyticsEventName, val failed: AnalyticsEventName)

/** Click/failure events of the email/password forms; the password reset only tracks its success. */
private fun PersonalAccountMode.passwordFlowEvents(): PasswordFlowEvents? = when (this) {
    PersonalAccountMode.SIGN_IN -> PasswordFlowEvents(AuthAnalyticsEvent.LOGIN_SUBMIT_CLICKED, AuthAnalyticsEvent.LOGIN_FAILED)
    PersonalAccountMode.REGISTER -> PasswordFlowEvents(
        AuthAnalyticsEvent.ACCOUNT_REGISTER_CLICKED,
        AuthAnalyticsEvent.ACCOUNT_REGISTER_FAILED,
    )
    else -> null
}

internal val SignInProvider.analyticsMethod: AnalyticsAuthMethod
    get() = when (this) {
        SignInProvider.GOOGLE -> AnalyticsAuthMethod.GOOGLE
        SignInProvider.APPLE -> AnalyticsAuthMethod.APPLE
    }

private const val RESEND_COOLDOWN_SECONDS = 30

private fun AccountInputProblem.toMessage(): PersonalAccountMessage = when (this) {
    AccountInputProblem.INVALID_EMAIL -> PersonalAccountMessage.INVALID_EMAIL
    AccountInputProblem.MISSING_PASSWORD -> PersonalAccountMessage.MISSING_PASSWORD
    AccountInputProblem.PASSWORD_TOO_SHORT -> PersonalAccountMessage.PASSWORD_TOO_SHORT
    AccountInputProblem.PASSWORD_MISMATCH -> PersonalAccountMessage.PASSWORD_MISMATCH
    AccountInputProblem.EMAIL_UNCHANGED -> PersonalAccountMessage.EMAIL_UNCHANGED
}
