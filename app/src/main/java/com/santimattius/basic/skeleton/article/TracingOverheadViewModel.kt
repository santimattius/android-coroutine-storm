package com.santimattius.basic.skeleton.article

import android.app.Application
import android.os.Trace
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.tracing.wire.TraceDriver
import androidx.tracing.wire.TraceSink
import java.io.OutputStream
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val OVERHEAD_CATEGORY = "article.overhead"
private const val OVERHEAD_TAG = "TracingOverhead"

internal data class TracingOverheadState(
    val text: String = "Measure an empty begin/end section: $OVERHEAD_ITERATIONS iterations per mode.",
    val running: Boolean = false,
)

internal class TracingOverheadViewModel(private val app: Application) : AndroidViewModel(app) {
    private val mutableState = MutableStateFlow(TracingOverheadState())
    val state = mutableState.asStateFlow()

    fun start() {
        if (state.value.running) return
        mutableState.value = TracingOverheadState("Measuring…", running = true)
        viewModelScope.launch {
            val results = withContext(Dispatchers.Default) { measureAll(app) }
            val text = results.joinToString("\n") { (mode, result) ->
                String.format(Locale.US, "%s: %.0f ns per section", mode.label, result.nanosPerSection)
            }
            Log.i(OVERHEAD_TAG, text.replace('\n', ';'))
            mutableState.value = TracingOverheadState(text)
        }
    }
}

private fun measureAll(app: Application): List<Pair<OverheadMode, OverheadResult>> {
    val discard = object : OutputStream() {
        override fun write(b: Int) = Unit
        override fun write(b: ByteArray, off: Int, len: Int) = Unit
    }
    // The sink discards its bytes, so the Tracing 2.0 figure excludes disk I/O.
    val sink = TraceSink(outputProvider = { discard })
    return TraceDriver(app, sink, isCategoryEnabled = { it == OVERHEAD_CATEGORY }).use { driver ->
        OverheadMode.entries.map { mode ->
            mode to when (mode) {
                OverheadMode.BASELINE -> measureSectionOverhead { }
                OverheadMode.LEGACY -> measureSectionOverhead {
                    Trace.beginSection("article.overhead.legacy")
                    Trace.endSection()
                }
                OverheadMode.TRACING_2 -> measureSectionOverhead {
                    driver.tracer.trace(OVERHEAD_CATEGORY, "article.overhead.tracing2") { }
                }
            }
        }
    }
}
