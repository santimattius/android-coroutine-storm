package com.santimattius.basic.skeleton.article

internal const val OVERHEAD_WARMUP = 2_000
internal const val OVERHEAD_ITERATIONS = 20_000

internal enum class OverheadMode(val label: String) {
    BASELINE("No tracing"),
    LEGACY("android.os.Trace"),
    TRACING_2("AndroidX Tracing 2.0"),
}

internal data class OverheadResult(val iterations: Int, val totalNanos: Long) {
    val nanosPerSection: Double get() = totalNanos.toDouble() / iterations
}

/** Runs [section] [warmup] times untimed, then [iterations] times between one pair of clock reads. */
internal fun measureSectionOverhead(
    iterations: Int = OVERHEAD_ITERATIONS,
    warmup: Int = OVERHEAD_WARMUP,
    nanoTime: () -> Long = System::nanoTime,
    section: () -> Unit,
): OverheadResult {
    require(iterations > 0 && warmup >= 0)
    repeat(warmup) { section() }
    val start = nanoTime()
    repeat(iterations) { section() }
    return OverheadResult(iterations, nanoTime() - start)
}
