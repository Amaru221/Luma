package com.floatingisland.benchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Optimization plan (Fase 0) scenarios measured with the official Macrobenchmark
 * [FrameTimingMetric]:
 *
 *  - [demoIdleFrameTiming]: Demo screen at rest with the Apricot Dusk wallpaper drifting (no touch).
 *    Verifies the static wallpaper layers are not redrawn per frame and the blobs are throttled.
 *  - [animatedCardFrameTiming]: expanded Music card (live waveform/position tick) followed by a
 *    collapse transition, covering the decorative card animations plus the interactive morph.
 */
@RunWith(AndroidJUnit4::class)
class DemoPerformanceBenchmark {

    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun demoIdleFrameTiming() = benchmarkRule.measureRepeated(
        packageName = StartupBenchmark.TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(
            baselineProfileMode = BaselineProfileMode.UseIfAvailable,
            warmupIterations = 0,
        ),
        startupMode = StartupMode.WARM,
        iterations = IDLE_ITERATIONS,
        setupBlock = {
            pressHome()
            startActivityAndWait()
            val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
            checkNotNull(device.wait(Until.findObject(By.text(EXPAND)), 10_000)) {
                "Demo dock button '$EXPAND' not found (is the app on the Demo tab?)"
            }
            Thread.sleep(900)
        },
    ) {
        // Demo at rest: only the wallpaper/animated pill move; no user input.
        Thread.sleep(IDLE_MS)
    }

    @Test
    fun animatedCardFrameTiming() = benchmarkRule.measureRepeated(
        packageName = StartupBenchmark.TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(
            baselineProfileMode = BaselineProfileMode.UseIfAvailable,
            warmupIterations = 0,
        ),
        startupMode = StartupMode.WARM,
        iterations = CARD_ITERATIONS,
        setupBlock = {
            pressHome()
            startActivityAndWait()
            val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
            checkNotNull(device.wait(Until.findObject(By.text(EXPAND)), 10_000)) {
                "Demo dock button '$EXPAND' not found (is the app on the Demo tab?)"
            }
            click(device, EXPAND)
            checkNotNull(device.wait(Until.findObject(By.text(COLLAPSE)), 5_000)) {
                "Expanded card did not show '$COLLAPSE'"
            }
            Thread.sleep(900)
        },
    ) {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        // Animated expanded card (Music waveform / EQ / progress) at rest.
        Thread.sleep(CARD_MS)
        // Interactive collapse morph (full refresh, must not be throttled).
        click(device, COLLAPSE)
        Thread.sleep(900)
    }

    private fun click(device: UiDevice, text: String) {
        val node = device.wait(Until.findObject(By.text(text)), 5_000)
        checkNotNull(node) { "UI node '$text' not found" }
        val bounds = node.visibleBounds
        device.click(bounds.centerX(), bounds.centerY())
    }

    companion object {
        private const val EXPAND = "Expand"
        private const val COLLAPSE = "Collapse"
        private const val IDLE_ITERATIONS = 3
        private const val CARD_ITERATIONS = 3
        private const val IDLE_MS = 4_000L
        private const val CARD_MS = 2_500L
    }
}
