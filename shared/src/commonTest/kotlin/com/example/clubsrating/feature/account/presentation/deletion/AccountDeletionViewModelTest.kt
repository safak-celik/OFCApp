package com.example.clubsrating.feature.account.presentation.deletion

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.ViewModelStore
import com.example.clubsrating.analytics.AnalyticsRecorder
import com.example.clubsrating.analytics.AuthAnalyticsEvent
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.AppFailureException
import com.example.clubsrating.feature.account.domain.AccountDeletionPreview
import com.example.clubsrating.feature.account.domain.ProviderCredential
import com.example.clubsrating.feature.account.domain.ProviderResult
import com.example.clubsrating.feature.account.domain.ReauthMethod
import com.example.clubsrating.feature.account.domain.RecentSignInRequiredException
import com.example.clubsrating.feature.account.domain.SignInProvider
import com.example.clubsrating.feature.account.domain.SoleHostTeam
import com.example.clubsrating.feature.account.domain.SoleHostTeamsChangedException
import com.example.clubsrating.feature.account.domain.WrongPasswordException
import com.example.clubsrating.feature.account.presentation.FakeAccountDeletionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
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
class AccountDeletionViewModelTest {
    private val store = ViewModelStore()
    private val soleHostTeam = SoleHostTeam(teamId = "pt_common-gen5_1", displayName = "Pro Clubs United", memberCount = 6)
    private val repository = FakeAccountDeletionRepository(
        previewResult = Result.success(AccountDeletionPreview(listOf(soleHostTeam), membershipCount = 2)),
        methodsResult = Result.success(listOf(ReauthMethod.PASSWORD, ReauthMethod.APPLE)),
    )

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
    fun reviewListsTeamsDeletedWithTheAccountAndTheSignInMethods() = runTest {
        val vm = viewModel()
        assertEquals(AccountDeletionStep.REVIEW, vm.state.step)
        assertFalse(vm.state.isBusy)
        assertEquals(listOf(soleHostTeam), vm.state.preview?.soleHostTeams)
        assertEquals(listOf(ReauthMethod.PASSWORD, ReauthMethod.APPLE), vm.state.methods)
    }

    @Test
    fun withoutReviewTheDeletionCannotContinue() = runTest {
        repository.previewResult = Result.failure(IllegalStateException("offline"))
        val vm = viewModel()
        vm.onEvent(AccountDeletionEvent.ContinueToReauthentication)

        assertEquals(AccountDeletionMessage.ERROR, vm.state.message)
        assertEquals(AccountDeletionStep.REVIEW, vm.state.step)
    }

    @Test
    fun aReviewThatCouldNotBeLoadedCanBeRetried() = runTest {
        repository.previewResult = Result.failure(AppFailureException(AppError.NO_INTERNET, "offline"))
        val vm = viewModel()
        assertEquals(AppError.NO_INTERNET, vm.state.failure?.error)

        repository.previewResult = Result.success(AccountDeletionPreview(listOf(soleHostTeam), membershipCount = 2))
        vm.onEvent(AccountDeletionEvent.RetryLoad)
        advanceUntilIdle()

        assertNotNull(vm.state.preview)
        assertNull(vm.state.message)
        assertNull(vm.state.failure)
    }

    @Test
    fun passwordConfirmationDeletesAccountWithItsSoleHostTeams() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            val vm = viewModel()
            vm.onEvent(AccountDeletionEvent.ContinueToReauthentication)
            assertEquals(AccountDeletionStep.REAUTHENTICATE, vm.state.step)

            vm.onEvent(AccountDeletionEvent.PasswordChanged("secret123"))
            vm.onEvent(AccountDeletionEvent.DeleteWithPassword)
            advanceUntilIdle()

            assertEquals(listOf("reauth:password", "delete"), repository.calls)
            assertEquals(listOf(listOf(soleHostTeam.teamId)), repository.deletedTeamIds)
            assertEquals(AccountDeletionStep.DONE, vm.state.step)
            assertTrue(vm.state.isDeleted)
            vm.onEvent(AccountDeletionEvent.ConsumeDeleted)
            assertFalse(vm.state.isDeleted)
            assertEquals(
                listOf<Pair<String, Map<String, Any>?>>(
                    AuthAnalyticsEvent.ACCOUNT_DELETION_CONFIRMED.value to mapOf("count" to 1),
                    AuthAnalyticsEvent.ACCOUNT_DELETED.value to mapOf("method" to "password"),
                ),
                recorder.events,
            )
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun wrongPasswordKeepsTheAccountAndIsTracked() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            repository.passwordResult = Result.failure(WrongPasswordException())
            val vm = viewModel()
            vm.onEvent(AccountDeletionEvent.ContinueToReauthentication)
            vm.onEvent(AccountDeletionEvent.PasswordChanged("wrong"))
            vm.onEvent(AccountDeletionEvent.DeleteWithPassword)
            advanceUntilIdle()

            assertEquals(AccountDeletionMessage.WRONG_PASSWORD, vm.state.message)
            assertEquals("", vm.state.password)
            assertFalse(vm.state.isDeleted)
            assertEquals(listOf("reauth:password"), repository.calls)
            assertEquals(
                AuthAnalyticsEvent.ACCOUNT_DELETION_FAILED.value to mapOf<String, Any>("method" to "password", "reason" to "wrong_password"),
                recorder.events.last(),
            )
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun emptyPasswordIsNotSent() = runTest {
        val vm = viewModel()
        vm.onEvent(AccountDeletionEvent.ContinueToReauthentication)
        vm.onEvent(AccountDeletionEvent.DeleteWithPassword)
        advanceUntilIdle()
        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun outdatedSignInAsksToSignInAgain() = runTest {
        repository.deleteResult = Result.failure(RecentSignInRequiredException())
        val vm = viewModel()
        vm.onEvent(AccountDeletionEvent.ContinueToReauthentication)
        vm.onEvent(AccountDeletionEvent.PasswordChanged("secret123"))
        vm.onEvent(AccountDeletionEvent.DeleteWithPassword)
        advanceUntilIdle()
        assertEquals(AccountDeletionMessage.SIGN_IN_AGAIN, vm.state.message)
        assertFalse(vm.state.isBusy)
    }

    @Test
    fun changedSoleHostTeamsReturnToTheReview() = runTest {
        repository.deleteResult = Result.failure(SoleHostTeamsChangedException())
        val vm = viewModel()
        vm.onEvent(AccountDeletionEvent.ConfirmTextChanged("LÖSCHEN"))
        vm.onEvent(AccountDeletionEvent.ContinueToReauthentication)
        vm.onEvent(AccountDeletionEvent.PasswordChanged("secret123"))
        vm.onEvent(AccountDeletionEvent.DeleteWithPassword)
        advanceUntilIdle()

        assertEquals(AccountDeletionStep.REVIEW, vm.state.step)
        assertEquals(AccountDeletionMessage.TEAMS_CHANGED, vm.state.message)
        assertEquals("", vm.state.confirmText)
        assertFalse(vm.state.isBusy)
    }

    @Test
    fun appleConfirmationRunsThroughTheScreenAndRevokesTheAppleToken() = runTest {
        val revokedCodes = mutableListOf<String>()
        val vm = viewModel()
        vm.onEvent(
            AccountDeletionEvent.AttachAppleTokenRevoker { code ->
                revokedCodes += code
                true
            },
        )
        vm.onEvent(AccountDeletionEvent.ContinueToReauthentication)
        vm.onEvent(AccountDeletionEvent.DeleteWithProvider(SignInProvider.APPLE))
        val request = assertNotNull(vm.state.providerRequest)
        assertEquals(SignInProvider.APPLE, request.provider)
        vm.onEvent(AccountDeletionEvent.ConsumeProviderRequest)
        assertNull(vm.state.providerRequest)

        val credential = ProviderCredential.Apple(identityToken = "token", rawNonce = "nonce", authorizationCode = "auth-code")
        vm.onEvent(AccountDeletionEvent.ProviderResultReceived(request.id, ProviderResult.Success(credential)))
        advanceUntilIdle()

        assertEquals(listOf("reauth:APPLE", "delete"), repository.calls)
        assertEquals(listOf("auth-code"), revokedCodes)
        assertTrue(vm.state.isDeleted)
    }

    @Test
    fun cancelledProviderConfirmationKeepsTheAccount() = runTest {
        val vm = viewModel()
        vm.onEvent(AccountDeletionEvent.ContinueToReauthentication)
        vm.onEvent(AccountDeletionEvent.DeleteWithProvider(SignInProvider.APPLE))
        vm.onEvent(AccountDeletionEvent.ProviderResultReceived(vm.state.providerRequest!!.id, ProviderResult.Cancelled))
        advanceUntilIdle()

        assertFalse(vm.state.isBusy)
        assertFalse(vm.state.isDeleted)
        assertTrue(repository.calls.isEmpty())
    }

    private fun TestScope.viewModel(): AccountDeletionViewModel {
        val vm = AccountDeletionViewModel(repository).also { store.put("deletion", it) }
        advanceUntilIdle()
        return vm
    }
}
