package com.santimattius.basic.skeleton.article

import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DispatcherComparisonTest {
    @Test
    fun everyModeRunsTheSameWorkloadExactlyOncePerJob() = runTest {
        for (mode in DispatcherMode.entries) {
            val calls = ConcurrentHashMap<Int, Int>()
            val result = compareDispatcher(mode) { job -> calls.merge(job, 1, Int::plus) }
            assertEquals((0 until DISPATCHER_DEMO_JOBS).associateWith { 1 }, calls)
            assertEquals(DISPATCHER_DEMO_JOBS, result.completed)
            assertTrue(result.peak in 1..DISPATCHER_DEMO_JOBS)
        }
    }

    @Test
    fun limitedIoKeepsBlockingWorkWithinItsCap() = runTest {
        val result = compareDispatcher(DispatcherMode.LIMITED_IO) { Thread.sleep(100) }

        assertEquals(DISPATCHER_DEMO_JOBS, result.completed)
        assertTrue("observed peak: ${result.peak}", result.peak in 1..DISPATCHER_DEMO_LIMIT)
    }
}
