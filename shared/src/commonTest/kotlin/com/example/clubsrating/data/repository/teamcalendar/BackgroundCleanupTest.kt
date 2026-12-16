package com.example.clubsrating.data.repository.teamcalendar

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class BackgroundCleanupTest {
    @Test
    fun aCleanupThatNeverFinishesDoesNotHoldBackValues() = runTest {
        assertAllValuesArrive { awaitCancellation() }
    }

    @Test
    fun aCleanupThatFailsDoesNotEndTheFlow() = runTest {
        assertAllValuesArrive { error("offline") }
    }

    @Test
    fun theCleanupRunsForEveryValue() = runTest {
        val cleaned = mutableListOf<Int>()
        assertAllValuesArrive { cleaned += it }
        assertEquals(listOf(1, 2, 3), cleaned)
    }

    private fun TestScope.assertAllValuesArrive(cleanup: suspend (Int) -> Unit) {
        val source = MutableSharedFlow<Int>()
        val received = mutableListOf<Int>()
        val collecting = launch { source.withBackgroundCleanup(cleanup).collect { received += it } }
        runCurrent()
        for (value in 1..3) {
            launch { source.emit(value) }
            runCurrent()
        }

        assertEquals(listOf(1, 2, 3), received)
        collecting.cancel()
    }
}
