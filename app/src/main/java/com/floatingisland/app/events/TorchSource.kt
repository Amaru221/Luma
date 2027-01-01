package com.floatingisland.app.events

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log

private const val TAG = "IslandTorch"
private const val TIRAMISU = Build.VERSION_CODES.TIRAMISU
/** Window during which the internal off pulse of a strength retry must not reach the UI. */
private const val INTERNAL_OFF_SUPPRESS_MS = 400L
/** Camera service may not be ready during early process startup; retry capability detection once. */
private const val CAPABILITY_RETRY_MS = 1_500L

/**
 * Observes the real torch state through [CameraManager.registerTorchCallback]. Registering the callback
 * does not require the CAMERA permission; on devices without a flash (emulators) it reports unavailable.
 * On Android 13+ the torch strength level is used for the brightness slider when the flash supports it.
 *
 * Robustness for real phones:
 *  - Enumerates every camera with a flash and selects the one advertising the highest strength range
 *    (some devices expose several flash cameras and only one reports HAL strength levels).
 *  - Re-checks capabilities once if they were not ready during early startup.
 *  - Changing the slider while the torch is already on updates the strength in place; if the HAL
 *    rejects that call it retries with an internal off/on pulse that is hidden from the UI, and
 *    skips hardware calls when the mapped strength level has not changed.
 */
class TorchSource(
    private val context: Context,
    private val onChanged: (available: Boolean, on: Boolean, brightness: Float) -> Unit,
) {
    private val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var cameraId: String? = null
    private var registered = false
    private var maxStrength = 1
    private var lastBrightness = 1f
    private var isOn = false
    private var currentLevel = -1
    private var suppressOffUntilMs = 0L
    private var capabilityRetry: Runnable? = null
    private var capabilityRetryCount = 0

    private val callback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(id: String, enabled: Boolean) {
            if (id != cameraId) return
            if (!enabled && SystemClock.elapsedRealtime() < suppressOffUntilMs) {
                // Internal off/on pulse of a strength retry: keep the torch logically on.
                return
            }
            isOn = enabled
            val brightness = if (enabled) {
                val actualLevel = if (Build.VERSION.SDK_INT >= TIRAMISU && maxStrength > 1) {
                    runCatching { manager.getTorchStrengthLevel(id) }.getOrNull()
                } else null
                val fraction = when {
                    actualLevel != null -> {
                        currentLevel = actualLevel
                        TorchKit.brightnessFor(actualLevel, maxStrength)
                    }
                    maxStrength > 1 -> lastBrightness
                    else -> 1f
                }
                lastBrightness = fraction
                fraction
            } else {
                currentLevel = -1
                lastBrightness
            }
            onChanged(true, enabled, brightness)
        }

        override fun onTorchModeUnavailable(id: String) {
            if (id != cameraId) return
            isOn = false
            currentLevel = -1
            onChanged(true, false, lastBrightness)
        }

        /** API 33+: the strength changed while the torch is already on (e.g. system panel or our slider). */
        override fun onTorchStrengthLevelChanged(id: String, newStrengthLevel: Int) {
            if (id != cameraId) return
            isOn = true
            currentLevel = newStrengthLevel
            val fraction = if (maxStrength > 1) TorchKit.brightnessFor(newStrengthLevel, maxStrength) else 1f
            lastBrightness = fraction
            Log.i(TAG, "onTorchStrengthLevelChanged level=$newStrengthLevel/$maxStrength -> $fraction")
            onChanged(true, true, fraction)
        }
    }

    fun start() {
        refreshCapabilities(allowSwitch = true)
        val id = cameraId
        if (id == null) {
            onChanged(false, false, lastBrightness)
            return
        }
        registered = runCatching {
            manager.registerTorchCallback(callback, mainHandler)
        }.isSuccess
        Log.i(TAG, "torch camera=$id maxStrength=$maxStrength registered=$registered sdk=${Build.VERSION.SDK_INT}")
        if (!registered) onChanged(false, false, lastBrightness)
        if (Build.VERSION.SDK_INT >= TIRAMISU && maxStrength <= 1) scheduleCapabilityRetry()
    }

    /**
     * Reads flash cameras and keeps the best one. When [allowSwitch] is true (torch off) a different
     * camera with a stronger HAL can replace the current selection; while the torch is on only a
     * better strength range on the same camera is adopted.
     */
    private fun refreshCapabilities(allowSwitch: Boolean): Boolean {
        val candidates = runCatching {
            manager.cameraIdList.mapNotNull { candidate ->
                val chars = runCatching { manager.getCameraCharacteristics(candidate) }.getOrNull()
                    ?: return@mapNotNull null
                if (chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) != true) return@mapNotNull null
                val maxLevel = if (Build.VERSION.SDK_INT >= TIRAMISU) {
                    val maximum = chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
                    val default = chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_DEFAULT_LEVEL) ?: 1
                    maxOf(maximum, default, 1)
                } else 1
                val rear = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                Log.i(TAG, "flash camera=$candidate rear=$rear maxStrength=$maxLevel")
                TorchKit.CameraCandidate(candidate, maxLevel, rear)
            }
        }.getOrDefault(emptyList())
        val best = TorchKit.bestCamera(candidates) ?: return false
        val previousId = cameraId
        val previousMax = maxStrength
        if (previousId == null || (allowSwitch && !isOn)) {
            cameraId = best.id
            maxStrength = best.maxStrength
        } else if (previousId == best.id && best.maxStrength > maxStrength) {
            maxStrength = best.maxStrength
        }
        return cameraId != previousId || maxStrength != previousMax
    }

    private fun scheduleCapabilityRetry() {
        if (capabilityRetry != null || capabilityRetryCount >= 2) return
        val task = Runnable {
            capabilityRetry = null
            capabilityRetryCount++
            val changed = refreshCapabilities(allowSwitch = !isOn)
            if (changed && maxStrength > 1) {
                Log.i(TAG, "torch capability ready camera=$cameraId maxStrength=$maxStrength")
                onChanged(true, isOn, lastBrightness)
            } else if (maxStrength <= 1 && capabilityRetryCount < 2) {
                scheduleCapabilityRetry()
            }
        }
        capabilityRetry = task
        mainHandler.postDelayed(task, CAPABILITY_RETRY_MS)
    }

    /**
     * Reads back the torch strength level when supported. Null means the HAL did not report it (or the
     * call failed), in which case the send itself is trusted.
     */
    private fun readTorchStrength(id: String): Int? {
        if (Build.VERSION.SDK_INT < TIRAMISU) return null
        return runCatching { manager.getTorchStrengthLevel(id) }.getOrNull()
    }

    /**
     * Sends [level] and verifies it when the HAL exposes the current level. Some OEMs accept the call
     * but keep the default brightness when the torch was off, so callers retry with pre-activation.
     */
    private fun tryStrength(id: String, level: Int): Boolean {
        val call = runCatching { manager.turnOnTorchWithStrengthLevel(id, level) }
        if (call.isFailure) {
            Log.w(TAG, "turnOnTorchWithStrengthLevel level=$level/$maxStrength failed: ${call.exceptionOrNull()?.message}")
            return false
        }
        val actual = readTorchStrength(id)
        if (actual != null && actual != level) {
            Log.w(TAG, "turnOnTorchWithStrengthLevel applied=$actual instead of $level/$maxStrength")
            return false
        }
        return true
    }

    /**
     * Turns the torch on (at [brightness] 0..1 when supported) or off. Returns false when the device has
     * no flash or the camera service rejected the request.
     */
    @Synchronized
    fun setTorch(on: Boolean, brightness: Float = lastBrightness): Boolean {
        var id = cameraId ?: return false
        lastBrightness = brightness.coerceIn(0.05f, 1f)
        if (Build.VERSION.SDK_INT >= TIRAMISU && maxStrength <= 1) {
            if (refreshCapabilities(allowSwitch = !isOn)) id = cameraId ?: return false
        }
        val supportsStrength = Build.VERSION.SDK_INT >= TIRAMISU && maxStrength > 1
        var usedStrength = false
        val result = runCatching {
            when {
                !on -> {
                    manager.setTorchMode(id, false)
                    currentLevel = -1
                }
                supportsStrength -> {
                    val level = TorchKit.strengthLevel(lastBrightness, maxStrength)
                    if (isOn && level == currentLevel) {
                        // Same hardware level: avoid flooding the camera HAL while dragging the slider.
                        usedStrength = true
                    } else {
                        var applied = tryStrength(id, level)
                        if (!applied) {
                            // Pre-activate the torch before applying the strength: some HALs ignore the
                            // level when switching from off (or reject updates while on), so pulse it on
                            // (with a hidden internal off first) and apply the level again.
                            suppressOffUntilMs = SystemClock.elapsedRealtime() + INTERNAL_OFF_SUPPRESS_MS
                            val retry = runCatching {
                                if (isOn) manager.setTorchMode(id, false)
                                manager.setTorchMode(id, true)
                                manager.turnOnTorchWithStrengthLevel(id, level)
                            }
                            val retryActual = if (retry.isSuccess) readTorchStrength(id) else null
                            applied = retry.isSuccess && (retryActual == null || retryActual == level)
                            if (applied) {
                                Log.i(TAG, "turnOnTorchWithStrengthLevel retry OK level=$level/$maxStrength")
                            } else {
                                Log.w(TAG, "strength retry failed: ${retry.exceptionOrNull()?.message}; keeping torch on at default level")
                                runCatching { manager.setTorchMode(id, true) }
                            }
                        } else {
                            Log.i(TAG, "turnOnTorchWithStrengthLevel level=$level/$maxStrength (${(lastBrightness * 100).toInt()}%)")
                        }
                        usedStrength = applied
                        currentLevel = if (applied) level else -1
                    }
                }
                else -> {
                    Log.i(TAG, "setTorchMode(true) (strength unsupported: maxStrength=$maxStrength)")
                    manager.setTorchMode(id, true)
                    currentLevel = -1
                }
            }
        }
        if (result.isSuccess) isOn = on else Log.w(TAG, "setTorch failed", result.exceptionOrNull())
        // If the strength was accepted the HAL may only report the new level through onTorchStrengthLevelChanged;
        // emit the requested brightness right away so the UI and the hardware agree without waiting.
        if (result.isSuccess && on && usedStrength) onChanged(true, true, lastBrightness)
        return result.isSuccess
    }

    fun currentOn(): Boolean = isOn

    /** True when the flash HAL exposes torch strength levels (API 33+, max level > 1). */
    fun supportsBrightness(): Boolean = maxStrength > 1

    fun stop() {
        capabilityRetry?.let { mainHandler.removeCallbacks(it) }
        capabilityRetry = null
        if (registered) {
            runCatching { manager.unregisterTorchCallback(callback) }
            registered = false
        }
    }
}
