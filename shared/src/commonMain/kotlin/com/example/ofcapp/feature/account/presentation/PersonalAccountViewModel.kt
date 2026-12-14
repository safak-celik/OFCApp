package com.example.ofcapp.feature.account.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ofcapp.feature.account.domain.AccountCollisionException
import com.example.ofcapp.feature.account.domain.AccountDeletionRepository
import com.example.ofcapp.feature.account.domain.AccountNetworkException
import com.example.ofcapp.feature.account.domain.CredentialInUseException
import com.example.ofcapp.feature.account.domain.InvalidCredentialsException
import com.example.ofcapp.feature.account.domain.InvalidEmailException
import com.example.ofcapp.feature.account.domain.PasswordPolicy
import com.example.ofcapp.feature.account.domain.PersonalAccount
import com.example.ofcapp.feature.account.domain.PersonalAccountRepository
import com.example.ofcapp.feature.account.domain.ProviderCredential
import com.example.ofcapp.feature.account.domain.ProviderFlowCancelledException
import com.example.ofcapp.feature.account.domain.ProviderResult
import com.example.ofcapp.feature.account.domain.SignInProvider
import com.example.ofcapp.feature.account.domain.TooManyAttemptsException
import com.example.ofcapp.feature.account.domain.WeakPasswordException
import com.example.ofcapp.feature.account.domain.WrongPasswordException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal sealed interface PersonalAccountEvent {
    data class RequestProvider(val requestId: Long, val provider: SignInProvider) : PersonalAccountEvent
    data object AccountVerified : PersonalAccountEvent
}

internal class PersonalAccountViewModel(private val repository: PersonalAccountRepository, private val deletion: AccountDeletionRepository) :
    ViewModel() {
    private val mutableState = MutableStateFlow(PersonalAccountScreenState(mode = PersonalAccountMode.RESTORE, isBusy = true))
    val state = mutableState.asStateFlow()
    private val eventChannel = Channel<PersonalAccountEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()
    private var nextRequestId = 0L
    private var pendingRequestId: Long? = null
    private var pendingRequestIsLink = false

    // Account signed in with its existing method while a provider link waits for explicit confirmation.
    private var linkAccount: PersonalAccount? = null
    private var registrationRecoveryEmail: String? = null
    private var displayedAccountId: String? = null
    private var silentCheck: Job? = null

    // Mode shown when no account is signed in; the entry point decides (sign in vs. create account).
    private var preferredMode = PersonalAccountMode.SIGN_IN

    init {
        restoreAccount()
    }

    private fun restoreAccount() {
        mutableState.update { it.copy(mode = PersonalAccountMode.RESTORE, isBusy = true, message = null) }
        viewModelScope.launch {
            repository.currentAccount(refresh = true).fold(
                onSuccess = { account ->
                    val recoveryEmail = registrationRecoveryEmail
                    if (recoveryEmail != null) {
                        handleRegistrationRecovery(recoveryEmail, account)
                    } else if (account != null && state.value.accountConflict) {
                        displayedAccountId = account.id
                        showMessage(PersonalAccountMessage.ACCOUNT_CONFLICT, isError = true)
                    } else if (account == null) {
                        displayedAccountId = null
                        mutableState.update { it.copy(mode = preferredMode, isBusy = false, accountConflict = false) }
                    } else {
                        showAccount(account)
                    }
                },
                onFailure = { showError(it) },
            )
        }
    }

    /** Opens with "create account" or "sign in" depending on where the user came from. */
    fun preferMode(mode: PersonalAccountMode) {
        if (mode != PersonalAccountMode.SIGN_IN && mode != PersonalAccountMode.REGISTER) return
        preferredMode = mode
        val current = state.value
        if (!current.isBusy && (current.mode == PersonalAccountMode.SIGN_IN || current.mode == PersonalAccountMode.REGISTER)) {
            mutableState.update { it.copy(mode = mode, password = "", message = null, isError = false) }
        }
    }

    fun onAction(action: PersonalAccountAction) {
        if (state.value.isBusy) return
        when (action) {
            is PersonalAccountAction.EmailChanged -> mutableState.update { it.copy(email = action.value, message = null) }
            is PersonalAccountAction.PasswordChanged -> mutableState.update { it.copy(password = action.value, message = null) }
            is PersonalAccountAction.ModeChanged -> mutableState.update {
                it.copy(mode = action.mode, password = "", message = null, isError = false)
            }
            PersonalAccountAction.Submit -> submit()
            PersonalAccountAction.Google -> requestProvider(SignInProvider.GOOGLE, isLink = false)
            PersonalAccountAction.Apple -> requestProvider(SignInProvider.APPLE, isLink = false)
            PersonalAccountAction.ResendVerification -> sendVerification()
            PersonalAccountAction.SignOut -> signOut()
            PersonalAccountAction.ConfirmLink -> state.value.pendingLink?.let { requestProvider(it, isLink = true) }
            PersonalAccountAction.SkipLink -> finishLink(message = null)
            PersonalAccountAction.CancelLink -> mutableState.update { it.copy(pendingLink = null, message = null) }
            PersonalAccountAction.StartEmailCorrection -> if (state.value.mode == PersonalAccountMode.VERIFY_EMAIL) {
                mutableState.update { it.copy(mode = PersonalAccountMode.CORRECT_EMAIL, password = "", message = null, isError = false) }
            }
            PersonalAccountAction.CancelEmailCorrection -> if (state.value.mode == PersonalAccountMode.CORRECT_EMAIL) {
                mutableState.update { it.copy(mode = PersonalAccountMode.VERIFY_EMAIL, password = "", message = null, isError = false) }
            }
        }
    }

    fun onProviderResult(
        requestId: Long,
        result: ProviderResult,
    ) {
        if (pendingRequestId != requestId) return
        pendingRequestId = null
        when (result) {
            is ProviderResult.Success -> viewModelScope.launch {
                if (pendingRequestIsLink) link(result.credential) else signInWithProvider(result.credential)
            }
            ProviderResult.Cancelled -> mutableState.update { it.copy(isBusy = false) }
            ProviderResult.Failure -> showMessage(PersonalAccountMessage.ERROR, isError = true)
        }
    }

    private suspend fun signInWithProvider(credential: ProviderCredential) {
        repository.signInWithProvider(credential).fold(
            onSuccess = { onSignedIn(it) },
            onFailure = { error ->
                when (error) {
                    // Never link on a matching email alone: the user first proves the existing account.
                    is AccountCollisionException -> mutableState.update {
                        it.copy(
                            mode = PersonalAccountMode.SIGN_IN,
                            email = error.email ?: it.email,
                            pendingLink = credential.provider,
                            isBusy = false,
                            message = null,
                        )
                    }
                    is ProviderFlowCancelledException -> mutableState.update { it.copy(isBusy = false) }
                    else -> showError(error)
                }
            },
        )
    }

    private suspend fun link(credential: ProviderCredential) {
        val accountId = linkAccount?.id
        if (accountId == null) {
            showMessage(PersonalAccountMessage.ERROR, isError = true)
            return
        }
        repository.linkProvider(accountId, credential).fold(
            onSuccess = { account ->
                linkAccount = account
                finishLink(PersonalAccountMessage.LINKED)
            },
            onFailure = { error ->
                when (error) {
                    is ProviderFlowCancelledException -> mutableState.update { it.copy(isBusy = false) }
                    is CredentialInUseException -> finishLink(PersonalAccountMessage.CREDENTIAL_IN_USE)
                    else -> showError(error)
                }
            },
        )
    }

    private fun onSignedIn(account: PersonalAccount) {
        if (state.value.pendingLink == null) {
            showAccount(account)
            return
        }
        linkAccount = account
        displayedAccountId = account.id
        mutableState.update {
            it.copy(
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
        mutableState.update { it.copy(pendingLink = null) }
        if (account == null) {
            showMessage(PersonalAccountMessage.ERROR, isError = true)
            return
        }
        showAccount(account)
        if (message != null) showMessage(message, isError = message == PersonalAccountMessage.CREDENTIAL_IN_USE)
    }

    private fun submit() {
        val current = state.value
        if (current.mode == PersonalAccountMode.SIGNED_IN || current.mode == PersonalAccountMode.CONFIRM_LINK) return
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
        val email = current.email.trim()
        if (email.isBlank() || '@' !in email) {
            showMessage(PersonalAccountMessage.INVALID_EMAIL, isError = true)
            return
        }
        if (current.mode != PersonalAccountMode.RESET_PASSWORD && current.password.isEmpty()) {
            showMessage(PersonalAccountMessage.MISSING_PASSWORD, isError = true)
            return
        }
        if (current.mode == PersonalAccountMode.REGISTER && current.password.length < PasswordPolicy.MIN_LENGTH) {
            showMessage(PersonalAccountMessage.PASSWORD_TOO_SHORT, isError = true)
            return
        }
        // The password stays in the field until the step succeeded, so a failed attempt can be retried as is.
        mutableState.update { it.copy(isBusy = true, message = null) }
        viewModelScope.launch {
            when (current.mode) {
                PersonalAccountMode.SIGN_IN -> repository.signIn(email, current.password).fold(
                    onSuccess = { onSignedIn(it) },
                    onFailure = { showError(it) },
                )
                PersonalAccountMode.REGISTER -> repository.register(email, current.password).fold(
                    onSuccess = { account ->
                        if (account.isEmailVerified) {
                            showAccount(account)
                        } else {
                            displayedAccountId = account.id
                            mutableState.update { it.copy(mode = PersonalAccountMode.VERIFY_EMAIL, password = "") }
                            repository.sendVerificationEmail(account.id).fold(
                                onSuccess = { showMessage(PersonalAccountMessage.VERIFICATION_SENT, isError = false) },
                                onFailure = { showError(it) },
                            )
                        }
                    },
                    onFailure = { error ->
                        when (error) {
                            // Keeps the password: most people then sign in with the one they just typed.
                            is AccountCollisionException -> {
                                mutableState.update { it.copy(mode = PersonalAccountMode.SIGN_IN) }
                                showMessage(PersonalAccountMessage.ACCOUNT_EXISTS, isError = true)
                            }
                            // Rejected before creation: nothing to recover, the user just corrects the input.
                            is InvalidEmailException, is WeakPasswordException, is TooManyAttemptsException -> showError(error)
                            // The account may have been created despite the error (e.g. connection lost).
                            else -> recoverRegistration(email)
                        }
                    },
                )
                PersonalAccountMode.RESET_PASSWORD -> repository.sendPasswordResetEmail(email).fold(
                    onSuccess = { showMessage(PersonalAccountMessage.RESET_SENT, isError = false) },
                    onFailure = { showError(it) },
                )
                PersonalAccountMode.VERIFY_EMAIL,
                PersonalAccountMode.CORRECT_EMAIL,
                PersonalAccountMode.RESTORE,
                PersonalAccountMode.SIGNED_IN,
                PersonalAccountMode.CONFIRM_LINK,
                -> error(
                    "This mode is handled before validation.",
                )
            }
        }
    }

    private suspend fun recoverRegistration(email: String) {
        registrationRecoveryEmail = email
        repository.currentAccount(refresh = false).fold(
            onSuccess = { account -> handleRegistrationRecovery(email, account) },
            onFailure = {
                mutableState.update { it.copy(mode = PersonalAccountMode.RESTORE, password = "") }
                showMessage(PersonalAccountMessage.REGISTRATION_UNKNOWN, isError = true)
            },
        )
    }

    private fun handleRegistrationRecovery(
        email: String,
        account: PersonalAccount?,
    ) {
        when {
            account == null -> {
                registrationRecoveryEmail = null
                mutableState.update { it.copy(mode = PersonalAccountMode.SIGN_IN, accountConflict = false) }
                showMessage(PersonalAccountMessage.REGISTRATION_UNKNOWN, isError = true)
            }
            !account.email.equals(email, ignoreCase = true) -> {
                displayedAccountId = account.id
                mutableState.update { it.copy(mode = PersonalAccountMode.RESTORE, password = "", accountConflict = true) }
                showMessage(PersonalAccountMessage.ACCOUNT_CONFLICT, isError = true)
            }
            account.isEmailVerified -> {
                registrationRecoveryEmail = null
                showAccount(account)
            }
            else -> {
                registrationRecoveryEmail = null
                displayedAccountId = account.id
                mutableState.update {
                    it.copy(
                        mode = PersonalAccountMode.VERIFY_EMAIL,
                        email = account.email.orEmpty(),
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
        mutableState.update { it.copy(isBusy = true, message = null) }
        viewModelScope.launch {
            val account = repository.currentAccount(refresh = true).getOrElse {
                showError(it)
                return@launch
            }
            when {
                account == null || account.id != displayedAccountId -> {
                    showMessage(PersonalAccountMessage.ERROR, isError = true)
                    return@launch
                }
                // Verified in the meantime: nothing to correct any more.
                account.isEmailVerified -> {
                    showAccount(account)
                    return@launch
                }
            }
            // An unverified account cannot have joined or registered a team, so no team is deleted with it.
            val result = deletion.reauthenticateWithPassword(password).fold(
                onSuccess = { deletion.deleteAccount(soleHostTeamIds = emptyList()) },
                onFailure = { Result.failure(it) },
            )
            result.fold(
                onSuccess = {
                    displayedAccountId = null
                    registrationRecoveryEmail = null
                    mutableState.update {
                        it.copy(
                            mode = PersonalAccountMode.REGISTER,
                            password = "",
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
        mutableState.update { it.copy(isBusy = true, message = null) }
        viewModelScope.launch {
            repository.currentAccount(refresh = true).fold(
                onSuccess = { account ->
                    when {
                        account == null -> showMessage(PersonalAccountMessage.ERROR, isError = true)
                        account.id != displayedAccountId -> {
                            displayedAccountId = account.id
                            mutableState.update { it.copy(mode = PersonalAccountMode.RESTORE, accountConflict = true) }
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
    fun checkVerificationSilently() {
        if (state.value.mode != PersonalAccountMode.VERIFY_EMAIL || state.value.isBusy || silentCheck?.isActive == true) return
        silentCheck = viewModelScope.launch {
            val account = repository.currentAccount(refresh = true).getOrNull() ?: return@launch
            val current = state.value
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
        val accountId = displayedAccountId
        if (accountId == null) {
            showMessage(PersonalAccountMessage.ERROR, isError = true)
            return
        }
        mutableState.update { it.copy(isBusy = true, message = null) }
        viewModelScope.launch {
            repository.sendVerificationEmail(accountId).fold(
                onSuccess = { showMessage(PersonalAccountMessage.VERIFICATION_SENT, isError = false) },
                onFailure = { showError(it) },
            )
        }
    }

    private fun signOut() {
        val accountId = displayedAccountId
        if (accountId == null) {
            showMessage(PersonalAccountMessage.ERROR, isError = true)
            return
        }
        mutableState.update { it.copy(isBusy = true, message = null) }
        viewModelScope.launch {
            repository.signOut(accountId).fold(
                onSuccess = {
                    registrationRecoveryEmail = null
                    displayedAccountId = null
                    linkAccount = null
                    mutableState.update {
                        it.copy(
                            mode = PersonalAccountMode.SIGN_IN,
                            email = "",
                            password = "",
                            isBusy = false,
                            accountConflict = false,
                            pendingLink = null,
                        )
                    }
                },
                onFailure = { showMessage(PersonalAccountMessage.ERROR, isError = true) },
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
        mutableState.update { it.copy(isBusy = true, password = "", message = null) }
        viewModelScope.launch { eventChannel.send(PersonalAccountEvent.RequestProvider(requestId, provider)) }
    }

    private fun showAccount(account: PersonalAccount) {
        displayedAccountId = account.id
        mutableState.update {
            it.copy(
                mode = if (account.isEmailVerified) PersonalAccountMode.SIGNED_IN else PersonalAccountMode.VERIFY_EMAIL,
                email = account.email.orEmpty(),
                password = "",
                isBusy = false,
                accountConflict = false,
                message = null,
                isError = false,
            )
        }
        if (account.isEmailVerified) {
            viewModelScope.launch { eventChannel.send(PersonalAccountEvent.AccountVerified) }
        }
    }

    private fun showError(error: Throwable) {
        val message = when (error) {
            is InvalidCredentialsException -> PersonalAccountMessage.INVALID_CREDENTIALS
            is WrongPasswordException -> PersonalAccountMessage.WRONG_PASSWORD
            is InvalidEmailException -> PersonalAccountMessage.INVALID_EMAIL
            is WeakPasswordException -> PersonalAccountMessage.WEAK_PASSWORD
            is TooManyAttemptsException -> PersonalAccountMessage.TOO_MANY_ATTEMPTS
            is AccountNetworkException -> PersonalAccountMessage.NETWORK
            else -> PersonalAccountMessage.ERROR
        }
        showMessage(message, isError = true)
    }

    private fun showMessage(
        message: PersonalAccountMessage,
        isError: Boolean,
    ) {
        mutableState.update { it.copy(isBusy = false, message = message, isError = isError) }
    }
}
