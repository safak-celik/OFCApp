package com.example.clubsrating.components.error

import com.example.clubsrating.core.error.AppError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AppErrorSheetControllerTest {
    private val controller = AppErrorSheetController()
    private val offline = ScreenError(AppError.NO_INTERNET)
    private val eaDown = ScreenError(AppError.EA_UNAVAILABLE, hasData = true)

    @Test
    fun aReportedErrorIsShown() {
        controller.report("stats", offline) {}

        assertEquals(offline, controller.current?.error)
    }

    @Test
    fun severalFailuresGiveOneSheetAndOneDismissalClosesIt() {
        controller.report("stats", offline) {}
        controller.report("history", eaDown) {}

        controller.dismiss()

        assertNull(controller.current)
    }

    @Test
    fun aDismissedErrorStaysAwayWhenTheScreenIsOpenedAgain() {
        controller.report("stats", offline) {}
        controller.dismiss()

        controller.withdraw("stats")
        controller.report("stats", offline) {}

        assertNull(controller.current)
    }

    @Test
    fun aDifferentErrorOnTheSameScreenIsShown() {
        controller.report("stats", offline) {}
        controller.dismiss()

        controller.report("stats", eaDown) {}

        assertEquals(eaDown, controller.current?.error)
    }

    @Test
    fun pullingToRefreshBringsADismissedErrorBack() {
        controller.report("stats", offline) {}
        controller.dismiss()

        controller.onUserRetry("stats")

        assertEquals(offline, controller.current?.error)
    }

    @Test
    fun afterASuccessfulLoadTheSameErrorIsNewsAgain() {
        controller.report("stats", offline) {}
        controller.dismiss()

        controller.resolved("stats")
        controller.report("stats", offline) {}

        assertEquals(offline, controller.current?.error)
    }

    @Test
    fun aScreenThatIsGoneShowsNothing() {
        controller.report("stats", offline) {}

        controller.withdraw("stats")

        assertNull(controller.current)
    }

    @Test
    fun retryRunsTheRetryOfTheScreenThatIsShown() {
        val retried = mutableListOf<String>()
        controller.report("stats", offline) { retried += "stats" }
        controller.report("details", eaDown) { retried += "details" }

        controller.retry()

        assertEquals(listOf("details"), retried)
    }

    @Test
    fun aDismissalOnOneScreenDoesNotHideTheErrorsOfAnother() {
        controller.report("stats", offline) {}
        controller.dismiss()
        controller.withdraw("stats")

        controller.report("details", offline) {}

        assertEquals("details", controller.current?.key)
    }

    private val voteFailed = ScreenError(AppError.UNKNOWN)

    @Test
    fun aFailedActionIsShownBeforeALoadError() {
        controller.reportAction("vote", voteFailed, onRetry = null) {}
        controller.report("stats", offline) {}

        assertEquals("vote", controller.current?.key)
    }

    @Test
    fun theSameActionFailingAgainIsShownAgain() {
        controller.reportAction("vote", voteFailed, onRetry = null) {}
        controller.dismiss()

        controller.reportAction("vote", voteFailed, onRetry = null) {}

        assertEquals("vote", controller.current?.key)
    }

    @Test
    fun dismissingAFailedActionClearsItAtItsSource() {
        var cleared = 0
        controller.reportAction("vote", voteFailed, onRetry = null) { cleared++ }

        controller.dismiss()

        assertEquals(1, cleared)
        assertNull(controller.current)
    }

    @Test
    fun retryingAnActionClearsTheFailureBeforeItRunsAgain() {
        val calls = mutableListOf<String>()
        controller.reportAction("vote", voteFailed, onRetry = { calls += "retry" }) { calls += "clear" }

        controller.retry()

        assertEquals(listOf("clear", "retry"), calls)
        assertNull(controller.current)
    }

    @Test
    fun closingAFailedActionDoesNotBringUpALoadErrorRightAfter() {
        controller.report("stats", offline) {}
        controller.reportAction("vote", voteFailed, onRetry = null) {}

        controller.dismiss()

        assertNull(controller.current)
    }
}
