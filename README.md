# Android Coroutine Storm

[![Codecov](https://codecov.io/gh/santimattius/android-coroutine-storm/branch/master/graph/badge.svg?token=HNW9TXKMQU)](https://codecov.io/gh/santimattius/android-coroutine-storm)
[![Quality Checks](https://github.com/santimattius/android-coroutine-storm/actions/workflows/main.yml/badge.svg)](https://github.com/santimattius/android-coroutine-storm/actions)
[![AGP 9.2.1](https://img.shields.io/badge/AGP-9.2.1-blue.svg)](https://developer.android.com/build/releases/gradle-plugin)
[![Kotlin 2.4.0](https://img.shields.io/badge/Kotlin-2.4.0-purple.svg)](https://kotlinlang.org/docs/whatsnew20.html)

A hands-on lab for the article *Debugging Android performance with Perfetto and Coroutines: Start with the trace*. It lets you investigate whether a burst of CPU-bound coroutines competes with the main thread for CPU. Start with the [Perfetto walkthrough](#perfetto-walkthrough) to capture the workload and test that hypothesis.

## 📱 What's in the app

The app has three tabs, each backed by its own package:

| Tab | Package | What it shows |
| :--- | :--- | :--- |
| **Storm** | `storm/` | Unbounded vs. bounded fan-out with live `queueDelay`, peak concurrency and JankStats metrics. See [Coroutine Storm Lab](#-coroutine-storm-lab). |
| **Runtime** | `runtime/` | A validation suite for the `structured-coroutines` runtime `0.1.0-RC01`. **Run all validations** executes every case and reports PASS / FAIL / TOTAL. |
| **Article demos** | `article/` | Small, focused Perfetto experiments: [CPU cancellation](#cpu-cancellation), [dispatcher comparison](#dispatcher-comparison), [coroutine tracing and export](#coroutine-tracing-and-export), [tracing overhead](#tracing-overhead) and [Compose recomposition tracing](#compose-recomposition-tracing). |

The **Runtime** tab groups its cases by area: interop, cancellation, parallelism, server patterns, dispatchers, tracing, tracing diagnostics, state and lifecycle. All dispatching goes through an injected `DispatcherProvider`, so the same logic runs on a device and in JVM unit tests with virtual time.

## 🎯 What you can see and measure

1. **Potential jank**: a spinning Compose animation gives you a visual reference while comparing unbounded fan-out and bounded concurrency. Whether frames are missed depends on the device and run.
2. **Live instrumentation**: `queueDelay` (time a coroutine sits ready-but-unscheduled) and peak concurrency for both `Dispatchers.Default` and `Dispatchers.IO`, plus a running JankStats frame counter — all in `StormScreen`'s metrics panel.
3. **Reproducible measurement**: a dedicated `:macrobenchmark` module comparing cold-start TTID and frame timings between the `calm` and `storm` product flavors.
4. **Trace-driven investigation**: the Article demos produce Perfetto slices you can inspect for cancellation latency, dispatcher behavior, suspension flows, tracing cost and recomposition causes.

## 🚀 Key Features

- **Modern Tech Stack**: Jetpack Compose, Hilt, Coroutines, and Flow.
- **Coroutine Storm Lab**: `InstrumentedDispatcher`, `StormLab` (unbounded vs. bounded fan-out), and a live `StormMetrics` panel — see [Coroutine Storm Lab](#-coroutine-storm-lab) below.
- **Structured Runtime Validation**: a **Runtime** tab that runs the `structured-coroutines-runtime` validation suite on device, with the same cases covered by JVM unit tests.
- **Perfetto Article Demos**: an **Article demos** tab with cancellation, dispatcher, coroutine-tracing, overhead and recomposition experiments — see the [Perfetto walkthrough](#perfetto-walkthrough).
- **System + In-process Tracing**: dispatch slices go to the system trace through `AndroidTraceSink` and, optionally, to an in-process Perfetto file through `PerfettoTraceSink` (`androidx.tracing`).
- **App Startup Integration**: an `androidx.startup` `Initializer` reproduces the storm before the first frame, gated by build flavor for reproducible benchmarking.
- **Macrobenchmark Suite**: `StartupTimingMetric`/`FrameTimingMetric` comparisons between `calm` and `storm` builds.
- **Built-in Quality Control**: Detekt for static analysis (zero-issues gate) and Jacoco for code coverage.
- **AGP 9.0+ Ready**: built-in Kotlin support and the new DSL interfaces.
- **CI/CD Integrated**: pre-configured GitHub Actions for automated testing and secret management.

## 🏗 Architecture & Design

- **Dependency Injection**: Hilt for compile-time safe DI, including a qualified `@AppScope CoroutineScope` singleton shared by the app and the App Startup `Initializer` (via `EntryPointAccessors`, not a manual singleton — see the storm lab's `di` package).
- **UI Framework**: 100% Jetpack Compose for a reactive UI.
- **Asynchronous Programming**: Kotlin Coroutines and Flow for seamless data handling.
- **Image Loading**: Coil for efficient image loading in Compose.

## 🛠 Project Structure

```text
├── app/
│   ├── src/main/java/com/santimattius/basic/skeleton/
│   │   ├── storm/
│   │   │   ├── instrumentation/  # InstrumentedDispatcher, JankReporter, StormMetrics, StormTracing (trace sinks)
│   │   │   ├── lab/              # StormLab: unbounded (❌) vs. bounded (✅) fan-out
│   │   │   ├── startup/          # StormInitializer (androidx.startup)
│   │   │   ├── di/               # AppScope qualifier, StormModule, StormEntryPoint
│   │   │   └── ui/               # StormScreen, StormViewModel
│   │   ├── runtime/
│   │   │   ├── validation/       # ValidationSuite + cancellation, parallelism, dispatcher, tracing, state, lifecycle cases
│   │   │   ├── model/            # ValidationCase / ValidationRow / ValidationStatus
│   │   │   ├── di/               # RuntimeModule (DispatcherProvider)
│   │   │   └── ui/               # RuntimeValidationScreen, RuntimeValidationViewModel
│   │   ├── article/              # Perfetto demos: CPU cancellation, dispatcher comparison, trace export,
│   │   │                         #   tracing overhead, recomposition tracing, ArticleDemosScreen
│   │   └── MainActivity.kt       # Hosts the Storm / Runtime / Article demos tabs + JankStats tracking
│   ├── src/test/                 # Unit tests: storm instrumentation, runtime validations, article demos
│   ├── src/androidTest/          # Hilt EntryPoint and recomposition-tracing androidTest
│   └── build.gradle.kts          # calm/storm flavors, benchmark build type
├── macrobenchmark/                # com.android.test module: StartupBenchmark, FrameTimingBenchmark
├── config/                        # Detekt configuration
├── docs/                          # poc-coroutine-storm.md (original PoC write-up)
├── gradle/
│   └── libs.versions.toml         # Centralized dependency management
└── plugins/                        # Custom build plugins
```

## 🧪 Coroutine Storm Lab

Two product flavors control whether the storm fires automatically before the first frame:

| Flavor | `STORM_AT_STARTUP` | Use for |
| :--- | :--- | :--- |
| `calm` | `false` | Baseline — no fan-out at startup. |
| `storm` | `true` | `StormInitializer` fans out 2,000 coroutines onto `Dispatchers.Default` before `Application.onCreate()`. |

The **Storm** tab provides three manual workloads:

- **Unleash storm (unbounded)** — launches 2,000 coroutines on `Dispatchers.Default`.
- **Run structured (bounded concurrency)** — processes the same items on `Dispatchers.IO` with a fixed number of worker coroutines.
- **Run runtime parallel(concurrency = n)** — processes the items on `Dispatchers.IO` using the structured runtime's bounded `parallel` API.

## Perfetto walkthrough

**Question:** When an animation frame is late, was the main thread waiting for CPU while the workers were running?

1. Install `calmDebug` with `./gradlew :app:installCalmDebug` and open the **Storm** tab. Use the debug build to explore the trace, not to report production timings.
2. In [Perfetto UI](https://ui.perfetto.dev), follow the [Android recording guide](https://perfetto.dev/docs/getting-started/system-tracing). Enable CPU scheduling details, graphics and view Atrace categories, and app annotations for `com.santimattius.basic.skeleton` (the `calm` application ID).
3. Record a few seconds of the idle animation, then tap **Unleash storm (unbounded)**. Capture **Run structured (bounded concurrency)** separately on the same device with the same settings. Wait for the previous workload to finish before starting another capture.
4. If you find a late frame, inspect the main thread and `RenderThread` around it before looking at app markers. Check whether each thread was running, runnable but waiting for CPU, or blocked. Then correlate that interval with worker tracks and `structured.default.*` / `structured.io.*` slices. No late frame or no runnable wait means the capture does not show the proposed frame delay due to CPU contention.

For a quick inventory of the longest recorded workload slices, run this in **Query (SQL)**:

```sql
SELECT name, dur / 1e6 AS duration_ms
FROM slice
WHERE dur > 0 AND name GLOB 'structured.*'
ORDER BY dur DESC
LIMIT 20;
```

Slice duration is elapsed time, not CPU time. If the query returns no rows, check that app annotations were captured and that the workload ran during the recording.

This comparison changes both the dispatcher and the concurrency strategy; it does not isolate either. The Storm tab emits system-trace markers through the structured runtime's `AndroidTraceSink`; `StormPerfettoTracing` can additionally write the same events to an in-process Perfetto file through `PerfettoTraceSink`.

### CPU cancellation

In the **Article demos** tab, start **Without checkpoints** and tap **Cancel** while the worker is running. Repeat with **With checkpoints**. Both runs use the same finite CPU workload on `Dispatchers.Default`. If the worker finishes before you tap, repeat; a completed run without a cancellation request is not a cancellation result.

Use the same Perfetto system-trace settings as above. Find `article.cancel.request` on the main thread and the `article.cancel.unchecked` or `article.cancel.cooperative` slice on the worker. Record long enough for the unchecked worker to finish. Only compare complete worker slices that overlap the request. Check how much of the worker slice remains after the request and whether the app reports that the worker finished all chunks. The unchecked loop can keep working despite the request; the cooperative loop checks `ensureActive()` before each chunk. A checkpoint does not interrupt a chunk that is already executing.

### Dispatcher comparison

In **Article demos**, run **Default**, **IO**, and **IO limited to 2**, one at a time. Each mode submits 12 identical blocking jobs (`Thread.sleep(250)` simulates blocking I/O; it is not a suspending `delay`). Compare Default with IO to change only the dispatcher, then compare IO with its limited view to change only the cap. Default handles the blocking work here only as a contrast, not as a recommendation.

Capture all three modes with the same system-trace settings. Find `article.dispatcher.default`, `article.dispatcher.io`, and `article.dispatcher.io.limited`; count how many slices overlap and check the reported peak. The limited view admits at most two blocking jobs at once. The other peaks vary by device and load. Both dispatchers can use `DefaultDispatcher-worker-*` threads: the label identifies the selected dispatcher, not the thread name, and the limited view is not an isolated thread pool.

### Coroutine tracing and export

1. Install `calmDebug`, open **Article demos**, and tap **Record fetch and parse**. The fake fetch suspends for 200 ms without network access, then parses a fixed payload on `Dispatchers.Default`. Wait for **Trace ready**; the file is available after the recording closes.
2. Export the recording from the connected device:

   ```bash
   adb exec-out run-as com.santimattius.basic.skeleton cat no_backup/article-traces/article-coroutines.perfetto-trace > article-coroutines.perfetto-trace
   ```

   For `stormDebug`, use `com.santimattius.basic.skeleton.storm`. `run-as` requires a debuggable build. The app keeps only the latest completed recording at this path.
3. Open the file at [ui.perfetto.dev](https://ui.perfetto.dev/). Search for `article.profile.load`, `article.profile.fetch`, and `article.profile.parse`. Follow the flow arrows across suspension and resumption; one coroutine can appear as several slices. Thread names alone don't identify the dispatcher.

This is a standalone AndroidX in-process capture. It does not require starting a system trace, and does not include the scheduler tracks used in the first two demos.

### Tracing overhead

In **Article demos → Tracing overhead**, tap **Measure section overhead**. The app times 20,000 empty `begin`/`end` sections (after 2,000 warm-up sections) in three modes: no tracing, `android.os.Trace`, and AndroidX Tracing 2.0 (`Tracer.trace`). The result appears on screen and in logcat under the `TracingOverhead` tag.

The Tracing 2.0 sink discards its bytes, so its figure excludes disk I/O. `android.os.Trace` is cheap while no system trace is recording, so repeat the measurement with a Perfetto session that enables app annotations for `com.santimattius.basic.skeleton`; otherwise you compare a disabled tracer with an enabled one. Run it several times: the first runs include JIT warm-up. The loop is a tight micro-benchmark on a debug build, so read it as a relative comparison on one device, not as production cost. A much larger iteration count made Tracing 2.0 run out of memory in this loop, which is why the count is modest.

### Compose recomposition tracing

The counter in **Article demos → Recomposition tracing** makes one state write per tap. `RecompositionCount` reads that same state during composition so the trace can link the write to the invalidated reader.

1. Use a device with Android 10 (API 29) or newer. Install the opt-in debug build and open the counter:

   ```bash
   ./gradlew :app:installCalmDebug -ParticleRecompositionTracing=true
   ```

2. Download Google's [`record_recomposition_trace.py`](https://github.com/android/performance-samples/blob/main/RecompositionTracing/record_recomposition_trace.py) and run it with Python 3.10+ and `adb` on your PATH:

   ```bash
   python3 record_recomposition_trace.py -p com.santimattius.basic.skeleton -t 15 -o recomposition.zip
   ```

   If using `stormDebug`, use `com.santimattius.basic.skeleton.storm`. Wait for **Trace started**, then tap **Increment count** a few times.
3. Open `recomposition.zip` in [Perfetto](https://ui.perfetto.dev), including the in-process track. Look for `RecompositionCount`, then select a state write to inspect its call stack and follow the flow arrow to the recomposition it caused. A system-only ZIP is not enough to see the state events.

The flag adds Compose Runtime Tracing 1.13.1 to debug only. Its AAR requires API 24, so the flag raises the **debug build** minimum; recording still requires API 29. Install without the flag to return to regular debug. Release and benchmark keep their original Compose dependencies and have no profiler broadcast entry points. Recomposition traces add overhead; use them to investigate state changes, not to benchmark frame timing.

## 🚦 Getting Started

### Prerequisites
- Android Studio Ladybug | 2024.2.1 or newer
- JDK 17 (configured in Gradle settings)

### Run the app
```bash
./gradlew :app:installCalmDebug   # baseline, no startup storm
./gradlew :app:installStormDebug  # fan-out fires before the first frame
```
Or just pick the `calmDebug`/`stormDebug` variant in Android Studio's **Build Variants** panel and hit Run.

### Verification & Testing

Run project-wide quality checks:
```bash
./gradlew check
```

Execute unit tests (covers `InstrumentedDispatcher`, `StormLab.structured`'s concurrency bound, `StormMetrics`, `JankReporter`, the runtime `ValidationSuite`, and the Article demos' cancellation, dispatcher, trace-export and overhead logic):
```bash
./gradlew test
```

Run static analysis (Detekt — zero issues allowed, no baseline):
```bash
./gradlew :app:detekt :macrobenchmark:detekt
```

### Macrobenchmark (requires a physical device or emulator)

Macrobenchmark uses its own build type/module and needs the target app installed explicitly before running:
```bash
./gradlew :app:installCalmBenchmark :macrobenchmark:connectedCalmBenchmarkAndroidTest
./gradlew :app:installStormBenchmark :macrobenchmark:connectedStormBenchmarkAndroidTest
```
> ⚠️ Don't run `connected*DebugAndroidTest` for benchmarking — AGP always keeps an implicit `debug` build type around, and a debuggable target makes Macrobenchmark fail with a `DEBUGGABLE` error. Use the `*Benchmark` variants above.

Compare `timeToInitialDisplayMs` between the two `StartupBenchmark` runs, then check `FrameTimingBenchmark`'s frame-duration histogram while the storm competes for CPU cores during the animation.

### Code Coverage Reports

Generate Jacoco coverage for debug builds:
```bash
./gradlew :app:testDebugUnitTestCoverage
```
*Reports are generated at: `app/build/reports/jacoco/`*

## 🔐 Configuration & Secrets

### Local Secret Management
The project uses the `secrets-gradle-plugin`. To define API keys or sensitive data:

1. Add your key to `local.properties`:
   ```properties
   apiKey="your_api_key_here"
   ```
2. Access it in code:
   ```kotlin
   val apiKey = BuildConfig.apiKey
   ```

### AGP 9.0 Note
`buildConfig` is explicitly enabled in `app/build.gradle.kts` to maintain compatibility with modern plugin standards, and is also required for the `STORM_AT_STARTUP`/`TARGET_APP_ID` fields used by the storm lab and the Macrobenchmark module.

## 📦 Dependencies

| Category | Libraries |
| :--- | :--- |
| **UI** | Jetpack Compose (BOM), Material 3, Coil |
| **DI** | Hilt |
| **Async** | Coroutines, Flow |
| **Structured runtime** | `io.github.santimattius:structured-coroutines-runtime` (`0.1.0-RC01`), `-runtime-tracing`, `-runtime-test` |
| **Tracing** | `androidx.tracing` (`tracing`, `tracing-wire`); Compose Runtime Tracing for the opt-in recomposition demo |
| **Networking** | Retrofit, Gson, OkHttp |
| **Coroutine Storm Lab** | `androidx.metrics:metrics-performance` (JankStats), `androidx.startup:startup-runtime`, `androidx.profileinstaller:profileinstaller` |
| **Benchmarking** | `androidx.benchmark:benchmark-macro-junit4`, `androidx.test.uiautomator` |
| **Testing** | JUnit 4, kotlinx-coroutines-test, MockWebServer, Compose Test, Hilt Android Testing |

---
Maintainer: [Santiago Mattiauda](https://github.com/santimattius)
