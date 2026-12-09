package com.santimattius.basic.skeleton.article

import org.junit.Assert.assertEquals
import org.junit.Test

class TracingOverheadTest {
    @Test
    fun runsWarmupUntimedAndTimesOnlyTheMeasuredIterations() {
        var calls = 0
        var clockReadsAtFirstTimedCall = -1
        var clockReads = 0
        val clock = { (++clockReads * 1_000L) }

        val result = measureSectionOverhead(iterations = 10, warmup = 3, nanoTime = clock) {
            if (++calls == 4) clockReadsAtFirstTimedCall = clockReads
        }

        assertEquals(13, calls)
        assertEquals(1, clockReadsAtFirstTimedCall)
        assertEquals(10, result.iterations)
        assertEquals(1_000L, result.totalNanos)
        assertEquals(100.0, result.nanosPerSection, 0.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsZeroIterations() {
        measureSectionOverhead(iterations = 0, warmup = 0) { }
    }
}
