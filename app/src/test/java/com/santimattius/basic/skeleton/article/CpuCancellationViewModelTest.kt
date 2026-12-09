package com.santimattius.basic.skeleton.article

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CpuCancellationViewModelTest {
    @Test
    fun cancellationDoesNotFreeTheSlotUntilTheWorkerExits() = runTest {
        val release = CompletableDeferred<Unit>()
        var entries = 0
        val runner = CpuCancellationRun(backgroundScope) { _, onEntered, onExited ->
            withContext(NonCancellable) {
                entries++
                onEntered()
                release.await()
            }
            onExited("Worker exited")
        }
        runner.start(false)
        runCurrent()
        assertTrue(runner.state.value.canCancel)
        runner.cancel()
        runner.start(true)
        runCurrent()
        assertFalse(runner.state.value.canStart)
        assertEquals(1, entries)
        release.complete(Unit)
        runCurrent()
        assertTrue(runner.state.value.canStart)
        assertFalse(runner.state.value.canCancel)
        assertEquals("Worker exited", runner.state.value.text)
        runner.start(true)
        runCurrent()
        assertEquals(2, entries)
    }
}
