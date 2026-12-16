package com.example.clubsrating.feature.account.presentation

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.ViewModelStore
import com.example.clubsrating.analytics.AnalyticsRecorder
import com.example.clubsrating.analytics.AuthAnalyticsEvent
import com.example.clubsrating.feature.account.domain.AccountCollisionException
import com.example.clubsrating.feature.account.domain.AccountNetworkException
import com.example.clubsrating.feature.account.domain.AccountSessionInvalidException
import com.example.clubsrating.feature.account.domain.InvalidCredentialsException
import com.example.clubsrating.feature.account.domain.ProviderResult
import com.example.clubsrating.feature.account.domain.SignInProvider
import com.example.clubsrating.feature.account.domain.WeakPasswordException
import com.example.clubsrating.feature.account.domain.WrongPasswordException
import com.example.clubsrating.feature.account.domain.usecase.LinkProviderUseCase
import com.example.clubsrating.feature.account.domain.usecase.RegisterWithPasswordUseCase
import com.example.clubsrating.feature.account.domain.usecase.SignInWithProviderUseCase
import com.example.clubsrating.feature.account.domain.usecase.ValidateAccountInputUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PersonalAccountViewModelTest {
    private val store = ViewModelStore()
    private val repository = FakePersonalAccountRepository()
    private val deletion = FakeAccountDeletionRepository()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        store.clear()
        Snapshot.sendApplyNotifications()
        Dispatchers.resetMain()
    }

    @Test
    fun withoutAccountTheEntryPointDecidesBetweenSignInAndRegistration() = runTest {
        val vm = viewModel()
        assertEquals(PersonalAccountMode.SIGN_IN, vm.state.mode)
        assertFalse(vm.state.isBusy)

        vm.onEvent(PersonalAccountEvent.PreferMode(PersonalAccountMode.REGISTER))
        assertEquals(PersonalAccountMode.REGISTER, vm.state.mode)
        vm.onEvent(PersonalAccountEvent.PreferMode(PersonalAccountMode.VERIFY_EMAIL))
        assertEquals(PersonalAccountMode.REGISTER, vm.state.mode)
    }

    @Test
    fun restoredVerifiedAccountIsReportedOnceUntilConsumed() = runTest {
        repository.current = verifiedAccount
        val vm = viewModel()
        assertEquals(PersonalAccountMode.SIGNED_IN, vm.state.mode)
        assertEquals(verifiedAccount.email, vm.state.email)
        assertTrue(vm.state.isAccountVerified)

        vm.onEvent(PersonalAccountEvent.ConsumeAccountVerified)
        assertFalse(vm.state.isAccountVerified)
    }

    @Test
    fun restoredUnverifiedAccountWaitsForTheConfirmationLink() = runTest {
        repository.current = unverifiedAccount
        val vm = viewModel()
        assertEquals(PersonalAccountMode.VERIFY_EMAIL, vm.state.mode)
        assertFalse(vm.state.isAccountVerified)
    }

    @Test
    fun wrongPasswordShowsANeutralMessageKeepsThePasswordAndIsTracked() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            repository.signInResult = Result.failure(InvalidCredentialsException())
            val vm = viewModel()
            vm.fill()
            vm.onEvent(PersonalAccountEvent.Submit)
            advanceUntilIdle()

            assertEquals(PersonalAccountMode.SIGN_IN, vm.state.mode)
            assertEquals(PersonalAccountMessage.INVALID_CREDENTIALS, vm.state.message)
            assertTrue(vm.state.isError)
            assertFalse(vm.state.isBusy)
            assertEquals(PASSWORD, vm.state.password)
            assertEquals(
                listOf<Pair<String, Map<String, Any>?>>(
                    AuthAnalyticsEvent.LOGIN_SUBMIT_CLICKED.value to mapOf("method" to "password"),
                    AuthAnalyticsEvent.LOGIN_FAILED.value to mapOf("method" to "password", "reason" to "invalid_credentials"),
                ),
                recorder.events,
            )
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun successfulSignInShowsTheAccountAndClearsThePassword() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            val vm = viewModel()
            vm.fill()
            vm.onEvent(PersonalAccountEvent.Submit)
            advanceUntilIdle()

            assertEquals(PersonalAccountMode.SIGNED_IN, vm.state.mode)
            assertEquals("", vm.state.password)
            assertTrue(vm.state.isAccountVerified)
            assertEquals(AuthAnalyticsEvent.LOGIN_SUCCEEDED.value to mapOf<String, Any>("method" to "password"), recorder.events.last())
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun registrationRequiresTheSamePasswordTwice() = runTest {
        val vm = viewModel()
        vm.onEvent(PersonalAccountEvent.ModeChanged(PersonalAccountMode.REGISTER))
        vm.fill()
        vm.onEvent(PersonalAccountEvent.ConfirmPasswordChanged("secret124"))
        vm.onEvent(PersonalAccountEvent.Submit)
        advanceUntilIdle()

        assertEquals(PersonalAccountMessage.PASSWORD_MISMATCH, vm.state.message)
        assertEquals(AccountField.CONFIRM_PASSWORD, vm.state.errorField)
        assertTrue(repository.calls.isEmpty())

        vm.onEvent(PersonalAccountEvent.ConfirmPasswordChanged(PASSWORD))
        vm.onEvent(PersonalAccountEvent.Submit)
        advanceUntilIdle()

        assertTrue(repository.calls.isNotEmpty())
        assertEquals("", vm.state.confirmPassword)
    }

    @Test
    fun aWrongPasswordLeadsToTheResetWithTheAddressKept() = runTest {
        repository.signInResult = Result.failure(InvalidCredentialsException())
        val vm = viewModel()
        vm.fill()
        vm.onEvent(PersonalAccountEvent.Submit)
        advanceUntilIdle()
        assertEquals(PersonalAccountMessage.INVALID_CREDENTIALS, vm.state.message)

        vm.onEvent(PersonalAccountEvent.ModeChanged(PersonalAccountMode.RESET_PASSWORD))

        assertEquals(PersonalAccountMode.RESET_PASSWORD, vm.state.mode)
        assertEquals(EMAIL, vm.state.email)
        assertEquals("", vm.state.password)
        assertNull(vm.state.message)
    }

    @Test
    fun invalidInputIsRejectedBeforeAnyRequest() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            val vm = viewModel()
            vm.fill(email = "alex")
            vm.onEvent(PersonalAccountEvent.Submit)
            assertEquals(PersonalAccountMessage.INVALID_EMAIL, vm.state.message)

            vm.onEvent(PersonalAccountEvent.ModeChanged(PersonalAccountMode.REGISTER))
            vm.fill(password = "short")
            vm.onEvent(PersonalAccountEvent.Submit)
            advanceUntilIdle()

            assertEquals(PersonalAccountMessage.PASSWORD_TOO_SHORT, vm.state.message)
            assertTrue(repository.calls.isEmpty())
            assertEquals(
                AuthAnalyticsEvent.ACCOUNT_REGISTER_FAILED.value to mapOf<String, Any>("method" to "password", "reason" to "password_too_short"),
                recorder.events.last(),
            )
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun registrationSendsTheConfirmationMailAndWaitsForTheLink() = runTest {
        val vm = viewModel()
        vm.onEvent(PersonalAccountEvent.PreferMode(PersonalAccountMode.REGISTER))
        vm.fill()
        vm.onEvent(PersonalAccountEvent.Submit)
        advanceUntilIdle()

        assertEquals(PersonalAccountMode.VERIFY_EMAIL, vm.state.mode)
        assertEquals(PersonalAccountMessage.VERIFICATION_SENT, vm.state.message)
        assertFalse(vm.state.isError)
        assertEquals("", vm.state.password)
        assertEquals(listOf("register", "verification"), repository.calls)
    }

    @Test
    fun theVerificationMailCanOnlyBeRequestedAgainAfterTheCooldown() = runTest {
        val vm = viewModel()
        vm.onEvent(PersonalAccountEvent.PreferMode(PersonalAccountMode.REGISTER))
        vm.fill()
        vm.onEvent(PersonalAccountEvent.Submit)
        runCurrent()

        assertEquals(30, vm.state.resendCooldownSeconds)
        vm.onEvent(PersonalAccountEvent.ResendVerification)
        runCurrent()
        assertEquals(listOf("register", "verification"), repository.calls)

        advanceTimeBy(10_500)
        assertEquals(20, vm.state.resendCooldownSeconds)

        advanceTimeBy(20_000)
        runCurrent()
        assertEquals(0, vm.state.resendCooldownSeconds)
        vm.onEvent(PersonalAccountEvent.ResendVerification)
        runCurrent()
        assertEquals(listOf("register", "verification", "verification"), repository.calls)
        assertEquals(30, vm.state.resendCooldownSeconds)
    }

    @Test
    fun registeringAnExistingEmailSwitchesToSignInAndKeepsThePassword() = runTest {
        repository.registerResult = Result.failure(AccountCollisionException(EMAIL))
        val vm = viewModel()
        vm.onEvent(PersonalAccountEvent.ModeChanged(PersonalAccountMode.REGISTER))
        vm.fill()
        vm.onEvent(PersonalAccountEvent.Submit)
        advanceUntilIdle()

        assertEquals(PersonalAccountMode.SIGN_IN, vm.state.mode)
        assertEquals(PersonalAccountMessage.ACCOUNT_EXISTS, vm.state.message)
        assertEquals(PASSWORD, vm.state.password)
    }

    @Test
    fun passwordRejectedByTheServerStaysOnRegistrationWithoutRecovery() = runTest {
        repository.registerResult = Result.failure(WeakPasswordException())
        val vm = viewModel()
        vm.onEvent(PersonalAccountEvent.ModeChanged(PersonalAccountMode.REGISTER))
        vm.fill()
        vm.onEvent(PersonalAccountEvent.Submit)
        advanceUntilIdle()

        assertEquals(PersonalAccountMode.REGISTER, vm.state.mode)
        assertEquals(PersonalAccountMessage.WEAK_PASSWORD, vm.state.message)
        assertEquals(listOf("register"), repository.calls)
    }

    @Test
    fun registrationCreatedDespiteALostConnectionIsRecovered() = runTest {
        repository.registerResult = Result.failure(AccountNetworkException())
        repository.accountAfterFailedRegistration = unverifiedAccount
        val vm = viewModel()
        vm.onEvent(PersonalAccountEvent.ModeChanged(PersonalAccountMode.REGISTER))
        vm.fill()
        vm.onEvent(PersonalAccountEvent.Submit)
        advanceUntilIdle()

        assertEquals(PersonalAccountMode.VERIFY_EMAIL, vm.state.mode)
        assertEquals(PersonalAccountMessage.REGISTRATION_RECOVERED, vm.state.message)
        assertFalse(vm.state.isError)
    }

    @Test
    fun providerSignInIsRunByTheScreenAndStaleResultsAreIgnored() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            val vm = viewModel()
            vm.onEvent(PersonalAccountEvent.Google)
            val request = assertNotNull(vm.state.providerRequest)
            assertEquals(SignInProvider.GOOGLE, request.provider)
            assertTrue(vm.state.isBusy)

            vm.onEvent(PersonalAccountEvent.ConsumeProviderRequest)
            assertNull(vm.state.providerRequest)
            vm.onEvent(PersonalAccountEvent.ProviderResultReceived(request.id + 1, ProviderResult.Success(googleCredential)))
            advanceUntilIdle()
            assertTrue(vm.state.isBusy)

            vm.onEvent(PersonalAccountEvent.ProviderResultReceived(request.id, ProviderResult.Success(googleCredential)))
            advanceUntilIdle()
            assertEquals(PersonalAccountMode.SIGNED_IN, vm.state.mode)
            assertTrue(vm.state.isAccountVerified)
            assertEquals(listOf("provider:GOOGLE"), repository.calls)
            assertEquals(
                listOf(AuthAnalyticsEvent.LOGIN_SUBMIT_CLICKED.value, AuthAnalyticsEvent.LOGIN_SUCCEEDED.value),
                recorder.events.map { it.first },
            )
            assertTrue(recorder.events.all { it.second == mapOf<String, Any>("method" to "google") })
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun cancelledProviderFlowReleasesTheFormWithoutMessage() = runTest {
        val vm = viewModel()
        vm.onEvent(PersonalAccountEvent.Apple)
        val request = assertNotNull(vm.state.providerRequest)
        vm.onEvent(PersonalAccountEvent.ProviderResultReceived(request.id, ProviderResult.Cancelled))

        assertFalse(vm.state.isBusy)
        assertNull(vm.state.message)
        assertEquals(PersonalAccountMode.SIGN_IN, vm.state.mode)
    }

    @Test
    fun providerForAnExistingEmailIsOnlyLinkedAfterSigningInWithTheExistingMethod() = runTest {
        repository.providerResult = Result.failure(AccountCollisionException(EMAIL))
        val vm = viewModel()
        vm.onEvent(PersonalAccountEvent.Google)
        vm.onEvent(PersonalAccountEvent.ProviderResultReceived(vm.state.providerRequest!!.id, ProviderResult.Success(googleCredential)))
        advanceUntilIdle()
        assertEquals(SignInProvider.GOOGLE, vm.state.pendingLink)
        assertEquals(EMAIL, vm.state.email)
        assertEquals(PersonalAccountMode.SIGN_IN, vm.state.mode)

        vm.onEvent(PersonalAccountEvent.PasswordChanged(PASSWORD))
        vm.onEvent(PersonalAccountEvent.Submit)
        advanceUntilIdle()
        assertEquals(PersonalAccountMode.CONFIRM_LINK, vm.state.mode)
        assertFalse(vm.state.isAccountVerified)

        vm.onEvent(PersonalAccountEvent.ConfirmLink)
        vm.onEvent(PersonalAccountEvent.ProviderResultReceived(vm.state.providerRequest!!.id, ProviderResult.Success(googleCredential)))
        advanceUntilIdle()
        assertEquals(PersonalAccountMode.SIGNED_IN, vm.state.mode)
        assertEquals(PersonalAccountMessage.LINKED, vm.state.message)
        assertNull(vm.state.pendingLink)
        assertEquals(listOf("provider:GOOGLE", "signIn", "link:GOOGLE"), repository.calls)
    }

    @Test
    fun silentCheckContinuesOnceTheAddressIsVerified() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            repository.current = unverifiedAccount
            val vm = viewModel()
            vm.onEvent(PersonalAccountEvent.CheckVerificationSilently)
            advanceUntilIdle()
            assertEquals(PersonalAccountMode.VERIFY_EMAIL, vm.state.mode)
            assertNull(vm.state.message)

            repository.current = verifiedAccount
            vm.onEvent(PersonalAccountEvent.CheckVerificationSilently)
            advanceUntilIdle()
            assertEquals(PersonalAccountMode.SIGNED_IN, vm.state.mode)
            assertTrue(vm.state.isAccountVerified)
            assertEquals(listOf(AuthAnalyticsEvent.EMAIL_VERIFIED.value), recorder.events.map { it.first })
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun mistypedEmailDeletesTheUnverifiedAccountAndRestartsRegistration() = runTest {
        repository.current = unverifiedAccount
        val vm = viewModel()
        vm.onEvent(PersonalAccountEvent.StartEmailCorrection)
        assertEquals(PersonalAccountMode.CORRECT_EMAIL, vm.state.mode)

        vm.onEvent(PersonalAccountEvent.Submit)
        assertEquals(PersonalAccountMessage.MISSING_PASSWORD, vm.state.message)

        deletion.passwordResult = Result.failure(WrongPasswordException())
        vm.onEvent(PersonalAccountEvent.PasswordChanged("wrong"))
        vm.onEvent(PersonalAccountEvent.Submit)
        advanceUntilIdle()
        assertEquals(PersonalAccountMessage.WRONG_PASSWORD, vm.state.message)
        assertEquals(listOf("reauth:password"), deletion.calls)

        deletion.passwordResult = Result.success(Unit)
        vm.onEvent(PersonalAccountEvent.PasswordChanged(PASSWORD))
        vm.onEvent(PersonalAccountEvent.Submit)
        advanceUntilIdle()
        assertEquals(PersonalAccountMode.REGISTER, vm.state.mode)
        assertEquals(EMAIL, vm.state.email)
        assertEquals("", vm.state.password)
        assertEquals(PersonalAccountMessage.EMAIL_CORRECTION_READY, vm.state.message)
        assertEquals(listOf(emptyList<String>()), deletion.deletedTeamIds)
    }

    @Test
    fun emailCorrectionCanBeCancelled() = runTest {
        repository.current = unverifiedAccount
        val vm = viewModel()
        vm.onEvent(PersonalAccountEvent.StartEmailCorrection)
        vm.onEvent(PersonalAccountEvent.CancelEmailCorrection)
        assertEquals(PersonalAccountMode.VERIFY_EMAIL, vm.state.mode)
        assertTrue(deletion.calls.isEmpty())
    }

    @Test
    fun inputIsIgnoredWhileARequestIsRunning() = runTest {
        val vm = viewModel()
        vm.onEvent(PersonalAccountEvent.Google)
        vm.onEvent(PersonalAccountEvent.EmailChanged(EMAIL))
        vm.onEvent(PersonalAccountEvent.ModeChanged(PersonalAccountMode.REGISTER))

        assertEquals("", vm.state.email)
        assertEquals(PersonalAccountMode.SIGN_IN, vm.state.mode)
    }

    @Test
    fun passwordResetConfirmsWithoutRevealingWhetherTheAccountExists() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            val vm = viewModel()
            vm.onEvent(PersonalAccountEvent.ModeChanged(PersonalAccountMode.RESET_PASSWORD))
            vm.onEvent(PersonalAccountEvent.EmailChanged(EMAIL))
            vm.onEvent(PersonalAccountEvent.Submit)
            advanceUntilIdle()

            assertEquals(PersonalAccountMessage.RESET_SENT, vm.state.message)
            assertFalse(vm.state.isError)
            assertEquals(listOf<Pair<String, Map<String, Any>?>>(AuthAnalyticsEvent.PASSWORD_RESET_REQUESTED.value to null), recorder.events)
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun signOutReturnsToAnEmptySignInForm() = runTest {
        repository.current = verifiedAccount
        val vm = viewModel()
        vm.onEvent(PersonalAccountEvent.SignOut)
        advanceUntilIdle()

        assertEquals(PersonalAccountMode.SIGN_IN, vm.state.mode)
        assertEquals("", vm.state.email)
        assertEquals(listOf("signOut"), repository.calls)
    }

    @Test
    fun failedSignOutKeepsTheAccountSignedInAndShowsAnError() = runTest {
        repository.current = verifiedAccount
        repository.signOutResult = Result.failure(AccountNetworkException())
        val vm = viewModel()
        vm.onEvent(PersonalAccountEvent.SignOut)
        advanceUntilIdle()

        assertEquals(PersonalAccountMode.SIGNED_IN, vm.state.mode)
        assertEquals(verifiedAccount, repository.current)
        assertEquals(PersonalAccountMessage.SIGN_OUT_FAILED, vm.state.message)
        assertTrue(vm.state.isError)
        assertFalse(vm.state.isBusy)
        assertEquals(listOf("signOut"), repository.calls)
    }

    @Test
    fun accountDeletedElsewhereIsSignedOutWithAnExplanation() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            repository.current = verifiedAccount
            repository.currentFailure = AccountSessionInvalidException()
            val vm = viewModel()

            assertEquals(PersonalAccountMode.SIGN_IN, vm.state.mode)
            assertEquals(PersonalAccountMessage.SESSION_INVALID, vm.state.message)
            assertTrue(vm.state.isError)
            assertFalse(vm.state.isAccountVerified)
            assertEquals(listOf("forget"), repository.calls)
            assertEquals(listOf(AuthAnalyticsEvent.SESSION_INVALIDATED.value), recorder.events.map { it.first })
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun invalidSessionIsAlsoDetectedWhileWaitingForTheConfirmation() = runTest {
        repository.current = unverifiedAccount
        val vm = viewModel()
        repository.currentFailure = AccountSessionInvalidException()
        vm.onEvent(PersonalAccountEvent.CheckVerificationSilently)
        advanceUntilIdle()

        assertEquals(PersonalAccountMode.SIGN_IN, vm.state.mode)
        assertEquals(PersonalAccountMessage.SESSION_INVALID, vm.state.message)
    }

    @Test
    fun sessionDroppedByTheAppIsExplainedOnTheSignInForm() = runTest {
        val vm = viewModel()
        vm.onEvent(PersonalAccountEvent.ShowSessionInvalid)
        assertEquals(PersonalAccountMode.SIGN_IN, vm.state.mode)
        assertEquals(PersonalAccountMessage.SESSION_INVALID, vm.state.message)
        assertTrue(vm.state.isError)
    }

    @Test
    fun emailChangeIsOnlyOfferedToPasswordAccounts() = runTest {
        repository.current = verifiedAccount
        val vm = viewModel()
        assertFalse(vm.state.canChangeEmail)
        vm.onEvent(PersonalAccountEvent.StartEmailChange)
        assertEquals(PersonalAccountMode.SIGNED_IN, vm.state.mode)
    }

    @Test
    fun newEmailIsValidatedBeforeAnyRequest() = runTest {
        repository.current = passwordAccount
        val vm = viewModel()
        vm.onEvent(PersonalAccountEvent.StartEmailChange)
        assertEquals(PersonalAccountMode.CHANGE_EMAIL, vm.state.mode)

        vm.onEvent(PersonalAccountEvent.NewEmailChanged("sam"))
        vm.onEvent(PersonalAccountEvent.Submit)
        assertEquals(PersonalAccountMessage.INVALID_EMAIL, vm.state.message)

        vm.onEvent(PersonalAccountEvent.NewEmailChanged(" ALEX@example.com "))
        vm.onEvent(PersonalAccountEvent.Submit)
        assertEquals(PersonalAccountMessage.EMAIL_UNCHANGED, vm.state.message)

        vm.onEvent(PersonalAccountEvent.NewEmailChanged(NEW_EMAIL))
        vm.onEvent(PersonalAccountEvent.Submit)
        assertEquals(PersonalAccountMessage.MISSING_PASSWORD, vm.state.message)
        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun emailChangeSendsTheLinkAndKeepsTheOldAddressUntilConfirmed() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            repository.current = passwordAccount
            val vm = viewModel()
            vm.onEvent(PersonalAccountEvent.StartEmailChange)
            vm.onEvent(PersonalAccountEvent.NewEmailChanged(" $NEW_EMAIL "))
            vm.onEvent(PersonalAccountEvent.PasswordChanged(PASSWORD))
            vm.onEvent(PersonalAccountEvent.Submit)
            advanceUntilIdle()

            assertEquals(listOf("changeEmail:$NEW_EMAIL"), repository.calls)
            assertEquals(PersonalAccountMode.SIGNED_IN, vm.state.mode)
            assertEquals(EMAIL, vm.state.email)
            assertEquals("", vm.state.newEmail)
            assertEquals("", vm.state.password)
            assertEquals(PersonalAccountMessage.EMAIL_CHANGE_SENT, vm.state.message)
            assertFalse(vm.state.isError)
            assertEquals(listOf(AuthAnalyticsEvent.EMAIL_CHANGE_REQUESTED.value), recorder.events.map { it.first })
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun rejectedEmailChangeExplainsWhy() = runTest {
        repository.current = passwordAccount
        val vm = viewModel()
        vm.onEvent(PersonalAccountEvent.StartEmailChange)
        vm.onEvent(PersonalAccountEvent.NewEmailChanged(NEW_EMAIL))
        vm.onEvent(PersonalAccountEvent.PasswordChanged("wrong"))

        repository.changeEmailResult = Result.failure(WrongPasswordException())
        vm.onEvent(PersonalAccountEvent.Submit)
        advanceUntilIdle()
        assertEquals(PersonalAccountMessage.WRONG_PASSWORD, vm.state.message)
        assertEquals(PersonalAccountMode.CHANGE_EMAIL, vm.state.mode)
        assertEquals("wrong", vm.state.password)

        repository.changeEmailResult = Result.failure(AccountCollisionException(NEW_EMAIL))
        vm.onEvent(PersonalAccountEvent.Submit)
        advanceUntilIdle()
        assertEquals(PersonalAccountMessage.EMAIL_IN_USE, vm.state.message)

        vm.onEvent(PersonalAccountEvent.CancelEmailChange)
        assertEquals(PersonalAccountMode.SIGNED_IN, vm.state.mode)
        assertEquals("", vm.state.newEmail)
    }

    private fun TestScope.viewModel(): PersonalAccountViewModel {
        val vm = PersonalAccountViewModel(
            repository,
            deletion,
            RegisterWithPasswordUseCase(repository),
            SignInWithProviderUseCase(repository),
            LinkProviderUseCase(repository),
            ValidateAccountInputUseCase(),
        ).also { store.put("account", it) }
        advanceUntilIdle()
        return vm
    }

    private fun PersonalAccountViewModel.fill(
        email: String = EMAIL,
        password: String = PASSWORD,
    ) {
        onEvent(PersonalAccountEvent.EmailChanged(email))
        onEvent(PersonalAccountEvent.PasswordChanged(password))
        // Only the registration form asks for it; the other forms ignore it.
        onEvent(PersonalAccountEvent.ConfirmPasswordChanged(password))
    }

    private companion object {
        const val EMAIL = "alex@example.com"
        const val PASSWORD = "secret123"
        const val NEW_EMAIL = "alex.new@example.com"
    }
}
