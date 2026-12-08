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
) {
    val cpuState by cpu.run.state.collectAsStateWithLifecycle()
    val dispatcherState by dispatchers.state.collectAsStateWithLifecycle()
    ArticleDemosContent(
        cpuState = cpuState,
        dispatcherState = dispatcherState,
        onStartCpu = { if (!dispatchers.state.value.running) cpu.run.start(it) },
        onCancelCpu = cpu.run::cancel,
        onStartDispatcher = { if (cpu.run.state.value.canStart) dispatchers.start(it) },
    )
}

@Composable
private fun ArticleDemosContent(
    cpuState: CpuRunState,
    dispatcherState: DispatcherComparisonState,
    onStartCpu: (Boolean) -> Unit,
    onCancelCpu: () -> Unit,
    onStartDispatcher: (DispatcherMode) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { Text("CPU cancellation", style = MaterialTheme.typography.titleLarge) }
        item {
            val canStart = cpuState.canStart && !dispatcherState.running
            Button(onClick = { onStartCpu(false) }, enabled = canStart) { Text("Without checkpoints") }
            Button(onClick = { onStartCpu(true) }, enabled = canStart) { Text("With checkpoints") }
            Button(onClick = onCancelCpu, enabled = cpuState.canCancel) { Text("Cancel") }
            Text(cpuState.text)
        }
        item { Text("Dispatcher comparison", style = MaterialTheme.typography.titleLarge) }
        item {
            DispatcherMode.entries.forEach { mode ->
                Button(
                    onClick = { onStartDispatcher(mode) },
                    enabled = !dispatcherState.running && cpuState.canStart,
                ) { Text(mode.label) }
            }
            Text(dispatcherState.text)
        }
    }
}
