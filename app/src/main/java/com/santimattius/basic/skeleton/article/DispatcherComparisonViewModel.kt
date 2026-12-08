package com.santimattius.basic.skeleton.article

import android.os.Trace
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val BLOCKING_WORK_MS = 250L

internal data class DispatcherComparisonState(
    val text: String = "$DISPATCHER_DEMO_JOBS jobs simulate blocking I/O (${BLOCKING_WORK_MS} ms each).",
    val running: Boolean = false,
)

internal class DispatcherComparisonViewModel : ViewModel() {
    private val mutableState = MutableStateFlow(DispatcherComparisonState())
    val state = mutableState.asStateFlow()

    fun start(mode: DispatcherMode) {
        if (state.value.running) return
        mutableState.value = DispatcherComparisonState("Running ${mode.label}…", running = true)
        viewModelScope.launch {
            val result = compareDispatcher(mode) {
                Trace.beginSection(mode.traceName)
                try {
                    Thread.sleep(BLOCKING_WORK_MS)
                } finally {
                    Trace.endSection()
                }
            }
            mutableState.value = DispatcherComparisonState(
                "${mode.label}: ${result.completed}/$DISPATCHER_DEMO_JOBS jobs; peak active: ${result.peak}",
            )
        }
    }
}
