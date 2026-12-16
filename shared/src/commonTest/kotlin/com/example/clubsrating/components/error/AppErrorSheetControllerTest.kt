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
}
