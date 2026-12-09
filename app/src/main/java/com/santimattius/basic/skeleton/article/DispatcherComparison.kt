package com.santimattius.basic.skeleton.article

import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runInterruptible

internal const val DISPATCHER_DEMO_JOBS = 12
internal const val DISPATCHER_DEMO_LIMIT = 2

internal enum class DispatcherMode(val label: String, val traceName: String) {
    DEFAULT("Default", "article.dispatcher.default"),
    IO("IO", "article.dispatcher.io"),
    LIMITED_IO("IO limited to $DISPATCHER_DEMO_LIMIT", "article.dispatcher.io.limited"),
}

internal data class DispatcherResult(val completed: Int, val peak: Int)

internal suspend fun compareDispatcher(mode: DispatcherMode, work: (Int) -> Unit): DispatcherResult = coroutineScope {
    val dispatcher = when (mode) {
        DispatcherMode.DEFAULT -> Dispatchers.Default
        DispatcherMode.IO -> Dispatchers.IO
        DispatcherMode.LIMITED_IO -> Dispatchers.IO.limitedParallelism(DISPATCHER_DEMO_LIMIT)
    }
    val active = AtomicInteger()
    val peak = AtomicInteger()
    val completed = List(DISPATCHER_DEMO_JOBS) { job ->
        async(dispatcher) {
            runInterruptible {
                val running = active.incrementAndGet()
                try {
                    peak.accumulateAndGet(running, ::maxOf)
                    work(job)
                } finally {
                    active.decrementAndGet()
                }
            }
        }
    }.awaitAll().size
    DispatcherResult(completed, peak.get())
}
