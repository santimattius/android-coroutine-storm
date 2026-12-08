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
internal fun ArticleDemosScreen(model: CpuCancellationViewModel = viewModel()) {
    val state by model.run.state.collectAsStateWithLifecycle()
    ArticleDemosContent(state, model.run::start, model.run::cancel)
}

@Composable
private fun ArticleDemosContent(state: CpuRunState, onStart: (Boolean) -> Unit, onCancel: () -> Unit) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { Text("CPU cancellation", style = MaterialTheme.typography.titleLarge) }
        item {
            Button(onClick = { onStart(false) }, enabled = state.canStart) { Text("Without checkpoints") }
            Button(onClick = { onStart(true) }, enabled = state.canStart) { Text("With checkpoints") }
            Button(onClick = onCancel, enabled = state.canCancel) { Text("Cancel") }
            Text(state.text)
        }
    }
}
