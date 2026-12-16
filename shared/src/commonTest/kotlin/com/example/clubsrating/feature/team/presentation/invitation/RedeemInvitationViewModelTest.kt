package com.example.clubsrating.feature.team.presentation.invitation

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.ViewModelStore
import com.example.clubsrating.analytics.AnalyticsRecorder
import com.example.clubsrating.analytics.TeamAnalyticsEvent
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.AppFailureException
import com.example.clubsrating.feature.team.domain.invitation.JoinedTeam
import com.example.clubsrating.feature.team.domain.invitation.TeamInvitationException
import com.example.clubsrating.feature.team.domain.membership.VerifiedAccountCheck
import com.example.clubsrating.feature.team.presentation.FakeActiveTeamRepository
import com.example.clubsrating.feature.team.presentation.FakeInvitationRepository
import com.example.clubsrating.feature.team.presentation.TEAM_ID
import com.example.clubsrating.feature.team.presentation.TEAM_NAME
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class RedeemInvitationViewModelTest {
    private val store = ViewModelStore()
    private val repository = FakeInvitationRepository()
    private val activeTeam = FakeActiveTeamRepository()
    private var hasVerifiedAccount = true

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
    fun redeemingWithoutConnectionIsReportedWithThatReason() = runTest {
        repository.redeemResult = Result.failure(AppFailureException(AppError.NO_INTERNET, "offline"))
        val vm = viewModel()
        vm.onEvent(RedeemInvitationEvent.CodeChanged(CODE_INPUT))
        vm.onEvent(RedeemInvitationEvent.Submit)
        advanceUntilIdle()
        assertEquals(RedeemMessage.ERROR, vm.state.message)
        assertEquals(AppError.NO_INTERNET, vm.state.failure?.error)
    }

    @Test
    fun theSameFailureTwiceIsTwoDifferentReports() = runTest {
        repository.redeemResult = Result.failure(AppFailureException(AppError.NO_INTERNET, "offline"))
        val vm = viewModel()
        vm.onEvent(RedeemInvitationEvent.CodeChanged(CODE_INPUT))
        vm.onEvent(RedeemInvitationEvent.Submit)
        advanceUntilIdle()
        val first = vm.state.failure

        vm.onEvent(RedeemInvitationEvent.Submit)
        advanceUntilIdle()

        assertNotEquals(first, vm.state.failure)
    }

    @Test
    fun dismissingTheErrorKeepsTheTypedCode() = runTest {
        repository.redeemResult = Result.failure(IllegalStateException("broken"))
        val vm = viewModel()
        vm.onEvent(RedeemInvitationEvent.CodeChanged(CODE_INPUT))
        vm.onEvent(RedeemInvitationEvent.Submit)
        advanceUntilIdle()
        val code = vm.state.code

        vm.onEvent(RedeemInvitationEvent.DismissError)

        assertNull(vm.state.message)
        assertNull(vm.state.failure)
        assertEquals(code, vm.state.code)
    }

    @Test
    fun typedCodeIsUppercasedAndLimited() {
        val vm = viewModel()
        vm.onEvent(RedeemInvitationEvent.CodeChanged("abcde-23456xyz"))
        assertEquals("ABCDE-23456X", vm.state.code)
    }

    @Test
    fun malformedCodeIsRejectedWithoutAServerRequest() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            val vm = viewModel()
            vm.onEvent(RedeemInvitationEvent.CodeChanged("ABC"))
            vm.onEvent(RedeemInvitationEvent.Submit)
            advanceUntilIdle()

            assertEquals(RedeemMessage.INVALID_FORMAT, vm.state.message)
            assertTrue(repository.redeemed.isEmpty())
            assertEquals(
                listOf<Pair<String, Map<String, Any>?>>(
                    TeamAnalyticsEvent.INVITATION_REDEEM_CLICKED.value to null,
                    TeamAnalyticsEvent.INVITATION_REDEEM_FAILED.value to mapOf("reason" to "invalid_format"),
                ),
                recorder.events,
            )
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun withoutVerifiedAccountTheCodeWaitsForTheAccount() = runTest {
        hasVerifiedAccount = false
        val vm = viewModel()
        vm.onEvent(RedeemInvitationEvent.CodeChanged(CODE_INPUT))
        vm.onEvent(RedeemInvitationEvent.Submit)
        advanceUntilIdle()

        assertEquals(CODE, vm.state.accountRequiredCode)
        assertEquals(TEAM_NAME, vm.state.accountRequiredTeamName)
        assertEquals(listOf(CODE), repository.previewed)
        assertTrue(repository.redeemed.isEmpty())
        vm.onEvent(RedeemInvitationEvent.ConsumeAccountRequired)
        assertNull(vm.state.accountRequiredCode)
        assertNull(vm.state.accountRequiredTeamName)
    }

    @Test
    fun aWrongCodeIsRejectedBeforeAnyoneCreatesAnAccount() = runTest {
        hasVerifiedAccount = false
        repository.previewResult = Result.failure(TeamInvitationException.InvalidCode())
        val vm = viewModel()
        vm.onEvent(RedeemInvitationEvent.CodeChanged(CODE_INPUT))
        vm.onEvent(RedeemInvitationEvent.Submit)
        advanceUntilIdle()

        assertEquals(RedeemMessage.INVALID, vm.state.message)
        assertNull(vm.state.accountRequiredCode)
        assertFalse(vm.state.isBusy)

        repository.previewResult = Result.failure(TeamInvitationException.Expired())
        vm.onEvent(RedeemInvitationEvent.Submit)
        advanceUntilIdle()
        assertEquals(RedeemMessage.EXPIRED, vm.state.message)
    }

    @Test
    fun validCodeJoinsTheTeamOnlyOnce() = runTest {
        val vm = viewModel()
        vm.onEvent(RedeemInvitationEvent.CodeChanged(CODE_INPUT))
        vm.onEvent(RedeemInvitationEvent.Submit)
        advanceUntilIdle()
        vm.onEvent(RedeemInvitationEvent.Submit)
        advanceUntilIdle()

        assertEquals(JoinedTeam(TEAM_ID, TEAM_NAME, "Sam"), vm.state.joinedTeam)
        assertEquals(listOf(CODE), repository.redeemed)
    }

    @Test
    fun serverRejectionsAreExplained() = runTest {
        val vm = viewModel()
        repository.redeemResult = Result.failure(TeamInvitationException.Expired())
        vm.onEvent(RedeemInvitationEvent.CodeChanged(CODE_INPUT))
        vm.onEvent(RedeemInvitationEvent.Submit)
        advanceUntilIdle()
        assertEquals(RedeemMessage.EXPIRED, vm.state.message)

        repository.redeemResult = Result.failure(TeamInvitationException.AccountNotVerified())
        vm.onEvent(RedeemInvitationEvent.Submit)
        advanceUntilIdle()
        assertEquals(CODE, vm.state.accountRequiredCode)
    }

    @Test
    fun interruptedRedemptionResumesAfterSignIn() = runTest {
        val vm = viewModel()
        vm.onEvent(RedeemInvitationEvent.Resume(CODE))
        assertEquals(CODE_INPUT, vm.state.code)
        advanceUntilIdle()
        assertEquals(listOf(CODE), repository.redeemed)
        assertEquals(TEAM_NAME, vm.state.joinedTeam?.displayName)

        vm.onEvent(RedeemInvitationEvent.Reset)
        assertEquals(RedeemInvitationViewState(), vm.state)
    }

    @Test
    fun openingTheJoinedTeamSelectsItAndFinishesTheCodeStep() = runTest {
        val vm = viewModel()
        vm.onEvent(RedeemInvitationEvent.Resume(CODE))
        advanceUntilIdle()

        vm.onEvent(RedeemInvitationEvent.OpenTeam)
        advanceUntilIdle()

        assertEquals(listOf(TEAM_ID), activeTeam.selected)
        assertTrue(vm.state.isFinishRequested)

        vm.onEvent(RedeemInvitationEvent.ConsumeFinish)
        assertTrue(!vm.state.isFinishRequested)
    }

    private fun viewModel(): RedeemInvitationViewModel =
        RedeemInvitationViewModel(repository, VerifiedAccountCheck { hasVerifiedAccount }, activeTeam).also { store.put("redeem", it) }

    private companion object {
        const val CODE = "ABCDE23456"
        const val CODE_INPUT = "ABCDE-23456"
    }
}
