package com.floatingisland.benchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Cold-start time of the release-like `:app` benchmark build measured with the official
 * Macrobenchmark `StartupTimingMetric` (time to initial display + fully drawn, median/p90 over
 * iterations). Runs inside `:benchmark:connectedBenchmarkAndroidTest`.
 *
 * Two compilation modes are compared:
 *  - [CompilationMode.None]: nothing AOT-compiled for the app (worst case, JIT only).
 *  - [CompilationMode.Partial] with [BaselineProfileMode.UseIfAvailable]: applies the packaged
 *    baseline profile (`assets/dexopt/baseline.prof`) via `cmd package compile -m speed-profile`.
 *
 * Note: generating a method-level Baseline Profile with `BaselineProfileRule` needs a rooted/AOSP
 * device or a Gradle Managed Device with an AOSP image; it cannot run on user builds.
 */
@RunWith(AndroidJUnit4::class)
class StartupBenchmark {

    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun coldStartupNoCompilation() = benchmarkRule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = CompilationMode.None(),
        startupMode = StartupMode.COLD,
        iterations = ITERATIONS,
    ) {
        pressHome()
        startActivityAndWait()
    }

    @Test
    fun coldStartupBaselineProfile() = benchmarkRule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = CompilationMode.Partial(
            baselineProfileMode = BaselineProfileMode.UseIfAvailable,
            warmupIterations = 3,
        ),
        startupMode = StartupMode.COLD,
        iterations = ITERATIONS,
    ) {
        pressHome()
        startActivityAndWait()
    }

    companion object {
        const val TARGET_PACKAGE = "com.floatingisland.app"
        const val ITERATIONS = 5
    }
}
