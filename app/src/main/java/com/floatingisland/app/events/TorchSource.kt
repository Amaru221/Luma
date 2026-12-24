package com.floatingisland.app.events

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log

private const val TAG = "IslandTorch"

/**
 * Observes the real torch state through [CameraManager.registerTorchCallback]. Registering the callback
 * does not require the CAMERA permission; on devices without a flash (emulators) it reports unavailable.
 * On Android 13+ the torch strength level is used for the brightness slider when the flash supports it.
 */
class TorchSource(
    private val context: Context,
    private val onChanged: (available: Boolean, on: Boolean, brightness: Float) -> Unit,
) {
    private val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private var cameraId: String? = null
    private var registered = false
    private var maxStrength = 1
    private var lastBrightness = 1f
    private var isOn = false

    private val callback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(id: String, enabled: Boolean) {
            if (id != cameraId) return
            isOn = enabled
            val brightness = if (enabled) {
                val fraction = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxStrength > 1) {
                    runCatching {
                        TorchKit.brightnessFor(manager.getTorchStrengthLevel(id), maxStrength)
                    }.getOrDefault(lastBrightness)
                } else 1f
                lastBrightness = fraction
                fraction
            } else {
                lastBrightness
            }
            onChanged(true, enabled, brightness)
        }

        override fun onTorchModeUnavailable(id: String) {
            if (id != cameraId) return
            isOn = false
            onChanged(true, false, lastBrightness)
        }

        /** API 33+: the strength changed while the torch is already on (e.g. system panel or our slider). */
        override fun onTorchStrengthLevelChanged(id: String, newStrengthLevel: Int) {
            if (id != cameraId) return
            val fraction = if (maxStrength > 1) TorchKit.brightnessFor(newStrengthLevel, maxStrength) else 1f
            lastBrightness = fraction
            Log.i(TAG, "onTorchStrengthLevelChanged level=$newStrengthLevel/$maxStrength -> $fraction")
            onChanged(true, isOn, fraction)
        }
    }

    fun start() {
        val id = runCatching {
            manager.cameraIdList.firstOrNull { candidate ->
                manager.getCameraCharacteristics(candidate).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
        cameraId = id
        if (id == null) {
            onChanged(false, false, lastBrightness)
            return
        }
        maxStrength = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                manager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
            } else 1
        }.getOrDefault(1).coerceAtLeast(1)
        registered = runCatching {
            manager.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
        }.isSuccess
        Log.i(TAG, "torch camera=$id maxStrength=$maxStrength registered=$registered sdk=${Build.VERSION.SDK_INT}")
        if (!registered) onChanged(false, false, lastBrightness)
    }

    /**
     * Turns the torch on (at [brightness] 0..1 when supported) or off. Returns false when the device has
     * no flash or the camera service rejected the request.
     */
    @Synchronized
    fun setTorch(on: Boolean, brightness: Float = lastBrightness): Boolean {
        val id = cameraId ?: return false
        lastBrightness = brightness.coerceIn(0.05f, 1f)
        var usedStrength = false
        val ok = runCatching {
            if (!on) {
                manager.setTorchMode(id, false)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxStrength > 1) {
                val level = TorchKit.strengthLevel(lastBrightness, maxStrength)
                val result = runCatching { manager.turnOnTorchWithStrengthLevel(id, level) }
                if (result.isSuccess) {
                    usedStrength = true
                    Log.i(TAG, "turnOnTorchWithStrengthLevel level=$level/$maxStrength (${(lastBrightness * 100).toInt()}%)")
                } else {
                    // Some devices reject the call (e.g. torch already on at another level or camera busy):
                    // retry once with the torch off, then fall back to the plain on/off torch.
                    Log.w(TAG, "turnOnTorchWithStrengthLevel level=$level/$maxStrength failed: ${result.exceptionOrNull()?.message}")
                    val retry = runCatching {
                        manager.setTorchMode(id, false)
                        manager.turnOnTorchWithStrengthLevel(id, level)
                    }
                    if (retry.isSuccess) {
                        usedStrength = true
                        Log.i(TAG, "turnOnTorchWithStrengthLevel retry OK level=$level/$maxStrength")
                    } else {
                        Log.w(TAG, "strength retry failed: ${retry.exceptionOrNull()?.message}; fallback setTorchMode(true)")
                        manager.setTorchMode(id, true)
                    }
                }
            } else {
                Log.i(TAG, "setTorchMode(true) (strength unsupported: maxStrength=$maxStrength)")
                manager.setTorchMode(id, true)
            }
        }
        if (ok.isSuccess) isOn = on else Log.w(TAG, "setTorch failed", ok.exceptionOrNull())
        // If the strength was accepted the HAL may only report the new level through onTorchStrengthLevelChanged;
        // emit the requested brightness right away so the UI and the hardware agree without waiting.
        if (ok.isSuccess && on && usedStrength) onChanged(true, true, lastBrightness)
        return ok.isSuccess
    }

    fun currentOn(): Boolean = isOn

    /** True when the flash HAL exposes torch strength levels (API 33+, max level > 1). */
    fun supportsBrightness(): Boolean = maxStrength > 1

    fun stop() {
        if (registered) {
            runCatching { manager.unregisterTorchCallback(callback) }
            registered = false
        }
    }
}
