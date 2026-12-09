package com.santimattius.basic.skeleton.article

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal suspend fun runCpuChunks(chunkCount: Int, cooperative: Boolean, work: (Int) -> Unit) {
    val context = currentCoroutineContext()
    repeat(chunkCount) { chunk ->
        if (cooperative) context.ensureActive()
        work(chunk)
    }
}
