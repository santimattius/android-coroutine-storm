package com.santimattius.basic.skeleton.article

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.tracing.Tracer
import androidx.tracing.wire.TraceDriver
import androidx.tracing.wire.TraceSink
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TRACE_CATEGORY = "article.coroutines"
private const val TRACE_DIRECTORY = "article-traces"
private const val FETCH_DELAY_MS = 200L
private const val DEMO_PROFILE_ID = 42
private const val DEMO_PROFILE_NAME = "Ada"

internal data class CoroutineTraceState(
    val text: String = "Record a simulated fetch and parse as a Perfetto file.",
    val recording: Boolean = false,
)

internal class CoroutineTraceViewModel(private val app: Application) : AndroidViewModel(app) {
    private val mutableState = MutableStateFlow(CoroutineTraceState())
    val state = mutableState.asStateFlow()

    fun record() {
        if (state.value.recording) return
        mutableState.value = CoroutineTraceState("Recording coroutine trace…", recording = true)
        viewModelScope.launch {
            mutableState.value = try {
                val file = recordCoroutineTrace(app)
                CoroutineTraceState("Trace ready: ${file.name}")
            } catch (_: IOException) {
                CoroutineTraceState("Could not save the trace. Any previous recording is unchanged.")
            }
        }
    }
}

private suspend fun recordCoroutineTrace(app: Application): File = withContext(Dispatchers.IO) {
    writeArticleTrace(File(app.noBackupFilesDir, TRACE_DIRECTORY)) { partial ->
        partial.outputStream().use { output ->
            val sink = TraceSink(outputProvider = { output })
            TraceDriver(app, sink, isCategoryEnabled = { it == TRACE_CATEGORY }).use { driver ->
                val profile = loadSimulatedProfile(driver.tracer)
                check(profile == Profile(DEMO_PROFILE_ID, DEMO_PROFILE_NAME)) { "Unexpected simulated profile" }
            }
        }
    }
}

private suspend fun loadSimulatedProfile(tracer: Tracer): Profile =
    tracer.traceCoroutine(TRACE_CATEGORY, "article.profile.load", isRoot = true) {
        val payload = tracer.traceCoroutine(TRACE_CATEGORY, "article.profile.fetch") {
            delay(FETCH_DELAY_MS)
            "$DEMO_PROFILE_ID,$DEMO_PROFILE_NAME"
        }
        withContext(Dispatchers.Default) {
            tracer.traceCoroutine(TRACE_CATEGORY, "article.profile.parse") {
                Profile(payload.substringBefore(',').toInt(), payload.substringAfter(','))
            }
        }
    }

private data class Profile(val id: Int, val name: String)
