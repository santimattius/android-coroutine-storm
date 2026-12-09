package com.santimattius.basic.skeleton.article

import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CpuCancellationTest {
    @Test
    fun checkpointStopsBeforeNextChunk() = runTest {
        val executed = mutableListOf<Int>()
        val job = launch {
            val context = currentCoroutineContext()
            runCpuChunks(chunkCount = 4, cooperative = true) { chunk ->
                executed += chunk
                context.cancel()
            }
        }
        job.join()

        assertTrue(job.isCancelled)
        assertEquals(listOf(0), executed)
    }

    @Test
    fun withoutCheckpointsAllChunksFinishDespiteCancellation() = runTest {
        val executed = mutableListOf<Int>()
        val job = launch {
            val context = currentCoroutineContext()
            runCpuChunks(chunkCount = 4, cooperative = false) { chunk ->
                executed += chunk
                if (chunk == 0) context.cancel()
            }
        }
        job.join()

        assertTrue(job.isCancelled)
        assertEquals(listOf(0, 1, 2, 3), executed)
    }
}
