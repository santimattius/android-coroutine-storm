package com.santimattius.basic.skeleton.article

import android.os.Trace
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val CPU_CHUNKS = 512
private const val ITERATIONS_PER_CHUNK = 1_000_000
private const val MIX_MULTIPLIER = 31L
private const val MIX_INCREMENT = 17L
private const val MIX_ROTATION = 7

internal class CpuCancellationViewModel : ViewModel() {
    val run = CpuCancellationRun(viewModelScope, ::traceCancellation, ::recordCpuWork)
}

internal data class CpuRunState(val text: String, val canStart: Boolean = false, val canCancel: Boolean = false)

// UI-thread commands own the slot. The worker only publishes its one entry signal and final result.
internal class CpuCancellationRun(
    private val scope: CoroutineScope,
    private val requestCancellation: (Job) -> Unit = { it.cancel() },
    private val work: suspend (Boolean, () -> Unit, (String) -> Unit) -> Unit,
) {
    private var job: Job? = null
    private val mutableState = MutableStateFlow(
        CpuRunState("Start either run, then cancel while the worker is active.", canStart = true),
    )
    val state = mutableState.asStateFlow()

    fun start(cooperative: Boolean) {
        if (job != null) return
        mutableState.value = CpuRunState("Starting worker…")
        val next = scope.launch(start = CoroutineStart.LAZY) {
            var result = "Worker exited"
            try {
                work(cooperative, { mutableState.value = CpuRunState("Worker running", canCancel = true) }) {
                    result = it
                }
            } finally {
                job = null
                mutableState.value = CpuRunState(result, canStart = true)
            }
        }
        job = next
        next.start()
    }

    fun cancel() {
        if (!state.value.canCancel) return
        val runningJob = job ?: return
        mutableState.value = CpuRunState("Cancellation requested; waiting for worker to exit")
        requestCancellation(runningJob)
    }
}

private fun traceCancellation(job: Job) {
    Trace.beginSection("article.cancel.request")
    try {
        job.cancel()
    } finally {
        Trace.endSection()
    }
}

private suspend fun recordCpuWork(cooperative: Boolean, onEntered: () -> Unit, onExited: (String) -> Unit) {
    withContext(Dispatchers.Default) {
        var completed = 0
        var checksum = 1L
        Trace.beginSection(if (cooperative) "article.cancel.cooperative" else "article.cancel.unchecked")
        try {
            onEntered()
            runCpuChunks(CPU_CHUNKS, cooperative) { chunk ->
                checksum = burnChunk(checksum xor chunk.toLong())
                completed++
            }
        } finally {
            Trace.endSection()
            onExited("Worker exited after $completed/$CPU_CHUNKS chunks (checksum: $checksum)")
        }
    }
}

private fun burnChunk(seed: Long): Long {
    var value = seed
    repeat(ITERATIONS_PER_CHUNK) {
        value = java.lang.Long.rotateLeft(value * MIX_MULTIPLIER + MIX_INCREMENT, MIX_ROTATION)
    }
    return value
}
