package com.santimattius.basic.skeleton.article

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.IntState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember

@Composable
internal fun RecompositionTracingDemo() {
    val count = remember { mutableIntStateOf(0) }
    Column {
        Button(onClick = { count.intValue++ }) { Text("Increment count") }
        RecompositionCount(count)
    }
}

@Composable
private fun RecompositionCount(count: IntState) {
    Text("Recomposition count: ${count.intValue}")
}
