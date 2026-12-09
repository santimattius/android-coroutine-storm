package com.santimattius.basic.skeleton.article

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
internal fun ArticleDemosScreen(
    cpu: CpuCancellationViewModel = viewModel(),
    dispatchers: DispatcherComparisonViewModel = viewModel(),
    trace: CoroutineTraceViewModel = viewModel(),
    overhead: TracingOverheadViewModel = viewModel(),
) {
    val cpuState by cpu.run.state.collectAsStateWithLifecycle()
    val dispatcherState by dispatchers.state.collectAsStateWithLifecycle()
    val traceState by trace.state.collectAsStateWithLifecycle()
    val overheadState by overhead.state.collectAsStateWithLifecycle()
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { Text("CPU cancellation", style = MaterialTheme.typography.titleLarge) }
        item {
            val canStart = cpuState.canStart &&
                !dispatcherState.running &&
                !traceState.recording &&
                !overheadState.running
            CpuControls(
                state = cpuState.copy(canStart = canStart),
                onStart = {
                    if (!dispatchers.state.value.running &&
                        !trace.state.value.recording &&
                        !overhead.state.value.running
                    ) {
                        cpu.run.start(it)
                    }
                },
                onCancel = cpu.run::cancel,
            )
        }
        item { Text("Dispatcher comparison", style = MaterialTheme.typography.titleLarge) }
        item {
            DispatcherControls(
                state = dispatcherState,
                enabled = cpuState.canStart && !traceState.recording && !overheadState.running,
                onStart = {
                    if (cpu.run.state.value.canStart && !trace.state.value.recording && !overhead.state.value.running) {
                        dispatchers.start(it)
                    }
                },
            )
        }
        item { Text("Coroutine tracing", style = MaterialTheme.typography.titleLarge) }
        item {
            TraceControls(
                state = traceState,
                enabled = cpuState.canStart && !dispatcherState.running && !overheadState.running,
                onRecord = {
                    if (cpu.run.state.value.canStart &&
                        !dispatchers.state.value.running &&
                        !overhead.state.value.running
                    ) {
                        trace.record()
                    }
                },
            )
        }
        item { Text("Tracing overhead", style = MaterialTheme.typography.titleLarge) }
        item {
            OverheadControls(
                state = overheadState,
                enabled = cpuState.canStart && !dispatcherState.running && !traceState.recording,
                onStart = {
                    if (cpu.run.state.value.canStart &&
                        !dispatchers.state.value.running &&
                        !trace.state.value.recording
                    ) {
                        overhead.start()
                    }
                },
            )
        }
        item { Text("Recomposition tracing", style = MaterialTheme.typography.titleLarge) }
        item { RecompositionTracingDemo() }
    }
}

@Composable
private fun CpuControls(state: CpuRunState, onStart: (Boolean) -> Unit, onCancel: () -> Unit) {
    Button(onClick = { onStart(false) }, enabled = state.canStart) { Text("Without checkpoints") }
    Button(onClick = { onStart(true) }, enabled = state.canStart) { Text("With checkpoints") }
    Button(onClick = onCancel, enabled = state.canCancel) { Text("Cancel") }
    Text(state.text)
}

@Composable
private fun DispatcherControls(
    state: DispatcherComparisonState,
    enabled: Boolean,
    onStart: (DispatcherMode) -> Unit,
) {
    DispatcherMode.entries.forEach { mode ->
        Button(onClick = { onStart(mode) }, enabled = enabled && !state.running) { Text(mode.label) }
    }
    Text(state.text)
}

@Composable
private fun TraceControls(state: CoroutineTraceState, enabled: Boolean, onRecord: () -> Unit) {
    Button(onClick = onRecord, enabled = enabled && !state.recording) { Text("Record fetch and parse") }
    Text(state.text)
}

@Composable
private fun OverheadControls(state: TracingOverheadState, enabled: Boolean, onStart: () -> Unit) {
    Button(onClick = onStart, enabled = enabled && !state.running) { Text("Measure section overhead") }
    Text(state.text)
}
