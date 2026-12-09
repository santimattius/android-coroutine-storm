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
) {
    val cpuState by cpu.run.state.collectAsStateWithLifecycle()
    val dispatcherState by dispatchers.state.collectAsStateWithLifecycle()
    val traceState by trace.state.collectAsStateWithLifecycle()
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { Text("CPU cancellation", style = MaterialTheme.typography.titleLarge) }
        item {
            val canStart = cpuState.canStart && !dispatcherState.running && !traceState.recording
            CpuControls(
                state = cpuState.copy(canStart = canStart),
                onStart = { if (!dispatchers.state.value.running && !trace.state.value.recording) cpu.run.start(it) },
                onCancel = cpu.run::cancel,
            )
        }
        item { Text("Dispatcher comparison", style = MaterialTheme.typography.titleLarge) }
        item {
            DispatcherControls(
                state = dispatcherState,
                enabled = cpuState.canStart && !traceState.recording,
                onStart = { if (cpu.run.state.value.canStart && !trace.state.value.recording) dispatchers.start(it) },
            )
        }
        item { Text("Coroutine tracing", style = MaterialTheme.typography.titleLarge) }
        item {
            TraceControls(
                state = traceState,
                enabled = cpuState.canStart && !dispatcherState.running,
                onRecord = { if (cpu.run.state.value.canStart && !dispatchers.state.value.running) trace.record() },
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
