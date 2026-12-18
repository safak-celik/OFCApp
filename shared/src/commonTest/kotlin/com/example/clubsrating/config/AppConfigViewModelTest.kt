package com.example.clubsrating.config

import androidx.lifecycle.ViewModelStore
import com.example.clubsrating.domain.repository.AppConfigRepository
import com.example.clubsrating.domain.usecase.config.CheckAppStatusUseCase
import com.example.clubsrating.domain.usecase.config.CheckForceUpdateUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class AppConfigViewModelTest {
    private val store = ViewModelStore()
    private var status: Result<Boolean> = Result.success(true)
    private var minimumVersion: Result<String> = Result.success("")
    private var checks = 0
    private var answerGate: CompletableDeferred<Unit>? = null

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        store.clear()
        Dispatchers.resetMain()
    }

    /** Monitoring never ends by itself, so it is stopped before runTest waits for idle. */
    private fun monitoringTest(block: suspend TestScope.(AppConfigViewModel) -> Unit) = runTest {
        val repository = object : AppConfigRepository {
            override suspend fun checkAppStatus(): Result<Boolean> {
                checks++
                answerGate?.await()
                return status
            }

            override suspend fun loadMinimumAppVersion(): Result<String> = minimumVersion

            override suspend fun loadDynamicClubConfig(forceRefresh: Boolean) = error("Not used")
        }
        val viewModel = AppConfigViewModel(
            CheckAppStatusUseCase(repository),
            CheckForceUpdateUseCase(repository, installedVersion = INSTALLED_VERSION),
        ).also { store.put("config", it) }
        try {
            block(viewModel)
        } finally {
            store.clear()
        }
    }

    @Test
    fun nothingIsCheckedBeforeMonitoringStarts() = monitoringTest {
        runCurrent()
        assertEquals(0, checks)
        assertTrue(it.state.isLoading)
    }

    @Test
    fun aDisabledAppIsReported() = monitoringTest {
        status = Result.success(false)
        it.onEvent(AppConfigEvent.StartMonitoring)
        runCurrent()
        assertFalse(it.state.isLoading)
        assertFalse(it.state.isAppActive)
    }

    @Test
    fun theAppStaysUsableWhenTheStatusCannotBeLoaded() = monitoringTest {
        status = Result.failure(IllegalStateException("offline"))
        it.onEvent(AppConfigEvent.StartMonitoring)
        runCurrent()
        assertFalse(it.state.isLoading)
        assertTrue(it.state.isAppActive)
    }

    @Test
    fun theStartWaitsBrieflyForTheStatus() = monitoringTest {
        answerGate = CompletableDeferred()
        it.onEvent(AppConfigEvent.StartMonitoring)
        advanceTimeBy(4.seconds)
        assertTrue(it.state.isLoading)
    }

    @Test
    fun aStatusThatDoesNotArriveDoesNotBlockTheStart() = monitoringTest {
        answerGate = CompletableDeferred()
        it.onEvent(AppConfigEvent.StartMonitoring)
        advanceTimeBy(6.seconds)
        assertFalse(it.state.isLoading)
        assertTrue(it.state.isAppActive)
    }

    @Test
    fun aLateAnswerCanStillDisableTheApp() = monitoringTest {
        answerGate = CompletableDeferred()
        status = Result.success(false)
        it.onEvent(AppConfigEvent.StartMonitoring)
        advanceTimeBy(30.seconds)

        answerGate?.complete(Unit)
        runCurrent()

        assertFalse(it.state.isAppActive)
        assertEquals(1, checks)
    }

    @Test
    fun theStatusIsCheckedAgainEveryTenMinutes() = monitoringTest {
        it.onEvent(AppConfigEvent.StartMonitoring)
        runCurrent()
        advanceTimeBy(9.minutes)
        assertEquals(1, checks)

        status = Result.success(false)
        advanceTimeBy(1.minutes + 1.seconds)
        assertEquals(2, checks)
        assertFalse(it.state.isAppActive)
    }

    @Test
    fun startingTwiceDoesNotStartASecondLoop() = monitoringTest {
        it.onEvent(AppConfigEvent.StartMonitoring)
        runCurrent()
        it.onEvent(AppConfigEvent.StartMonitoring)
        runCurrent()
        assertEquals(1, checks)
    }

    @Test
    fun aManualRefreshUpdatesTheStatus() = monitoringTest {
        status = Result.success(false)
        it.onEvent(AppConfigEvent.RefreshAppStatus)
        runCurrent()
        assertEquals(1, checks)
        assertFalse(it.state.isAppActive)
    }

    @Test
    fun noUpdateIsRequiredWithoutAMinimumVersion() = monitoringTest {
        it.onEvent(AppConfigEvent.StartMonitoring)
        runCurrent()
        assertFalse(it.state.isUpdateRequired)
    }

    @Test
    fun anOutdatedAppIsAskedToUpdate() = monitoringTest {
        minimumVersion = Result.success("2.11.0")
        it.onEvent(AppConfigEvent.StartMonitoring)
        runCurrent()
        assertTrue(it.state.isUpdateRequired)
    }

    @Test
    fun anAppWithTheMinimumVersionIsNotAskedToUpdate() = monitoringTest {
        minimumVersion = Result.success(INSTALLED_VERSION)
        it.onEvent(AppConfigEvent.StartMonitoring)
        runCurrent()
        assertFalse(it.state.isUpdateRequired)
    }

    @Test
    fun noUpdateIsForcedWhenTheMinimumVersionCannotBeLoaded() = monitoringTest {
        minimumVersion = Result.failure(IllegalStateException("offline"))
        it.onEvent(AppConfigEvent.StartMonitoring)
        runCurrent()
        assertFalse(it.state.isLoading)
        assertFalse(it.state.isUpdateRequired)
    }

    @Test
    fun theUpdateRequirementEndsWhenTheMinimumVersionIsLowered() = monitoringTest {
        minimumVersion = Result.success("2.11.0")
        it.onEvent(AppConfigEvent.StartMonitoring)
        runCurrent()
        assertTrue(it.state.isUpdateRequired)

        minimumVersion = Result.success("")
        advanceTimeBy(10.minutes + 1.seconds)
        assertFalse(it.state.isUpdateRequired)
    }

    private companion object {
        const val INSTALLED_VERSION = "2.10.0"
    }
}
