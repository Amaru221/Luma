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
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Frame timing of the island expand/collapse morph in the Demo tab, measured with the official
 * Macrobenchmark `FrameTimingMetric` (frameDurationCpuMs + frameOverrunMs per percentile).
 *
 * The launch happens in `setupBlock` (not measured); the measured block only exercises three
 * expand/collapse cycles through the dock's `Expand` / `Collapse` button located by text with
 * UiAutomator (works on any screen density/size).
 */
@RunWith(AndroidJUnit4::class)
class IslandAnimationBenchmark {

    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun expandCollapseFrameTiming() = benchmarkRule.measureRepeated(
        packageName = StartupBenchmark.TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        // The benchmark app is profileable; do not recompile it during the loop so the app under
        // test is the same artifact users get (baseline profile applied on install/launch).
        compilationMode = CompilationMode.Partial(
            baselineProfileMode = BaselineProfileMode.UseIfAvailable,
            warmupIterations = 0,
        ),
        startupMode = StartupMode.WARM,
        iterations = ITERATIONS,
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
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        repeat(3) {
            clickText(device, EXPAND)
            Thread.sleep(650)
            clickText(device, COLLAPSE)
            Thread.sleep(650)
        }
    }

    private fun clickText(device: UiDevice, text: String) {
        val node: UiObject2? = device.wait(Until.findObject(By.text(text)), 5_000)
        checkNotNull(node) { "UI node '$text' not found" }
        // Tap the node bounds like a real touch so Compose's pointer-input path is exercised.
        val bounds = node.visibleBounds
        device.click(bounds.centerX(), bounds.centerY())
    }

    companion object {
        private const val EXPAND = "Expand"
        private const val COLLAPSE = "Collapse"
        private const val ITERATIONS = 5
    }
}
