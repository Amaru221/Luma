package com.floatingisland.app.events

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.floatingisland.core.model.VolumeItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Real system media volume (N12). Reads [AudioManager] `STREAM_MUSIC` (index, max index, mute flag and
 * active output) and watches for changes made outside the app — hardware volume keys / system panel —
 * through the `VOLUME_CHANGED_ACTION` and `STREAM_MUTE_CHANGED_ACTION` broadcasts (these action names
 * are hidden from the public SDK, hence the literals) plus the `volume_music` settings entry.
 *
 * Writes made by the island go through [setLevel] / [toggleMute]; they update the state immediately and
 * are echo-suppressed by [VolumeEchoGuard] so the HUD does not pop up for our own changes. [onExternalChange]
 * is fired only for genuine external changes and drives the overlay HUD.
 */
class VolumeSource(
    private val context: Context,
    private val nowMs: () -> Long = { SystemClock.elapsedRealtime() },
    private val onExternalChange: (VolumeItem) -> Unit,
) {
    private val audio: AudioManager? = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val guard = VolumeEchoGuard()
    private val _volume = MutableStateFlow(readItem())
    val volume: StateFlow<VolumeItem> = _volume.asStateFlow()

    private var lastAudibleIndex: Int = currentIndex().coerceAtLeast(1)
    private var started = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == null) return
            val stream = intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, -1)
            // Only the media stream drives the island card (ignore ring / alarm / call changes).
            if (stream != -1 && stream != AudioManager.STREAM_MUSIC) return
            refreshFromSystem(external = true)
        }
    }

    private val settingsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            val name = uri?.lastPathSegment.orEmpty()
            if (name.startsWith("volume_music")) refreshFromSystem(external = true)
        }
    }

    fun start() {
        if (started) return
        started = true
        if (audio == null) return
        refreshFromSystem(external = false)
        val filter = IntentFilter().apply {
            addAction(ACTION_VOLUME_CHANGED)
            addAction(ACTION_STREAM_MUTE_CHANGED)
        }
        runCatching {
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        }
        runCatching {
            context.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, settingsObserver)
        }
    }

    /** Re-reads AudioManager; emits [onExternalChange] only for genuine external changes. */
    fun refreshFromSystem(external: Boolean) {
        if (audio == null) return
        val item = readItem()
        val index = currentIndex()
        if (index > 0) lastAudibleIndex = index
        if (item == _volume.value) return
        _volume.value = item
        if (!external) return
        if (!guard.shouldApplyExternal(index, nowMs())) return
        onExternalChange(item)
    }

    /** Sets the media volume from a 0..1 level and returns the resulting item. */
    fun setLevel(level: Float): VolumeItem {
        val a = audio ?: return _volume.value
        val max = streamMax(a)
        val target = VolumeKit.indexFromLevel(level, max)
        runCatching {
            val wasMuted = a.isStreamMute(AudioManager.STREAM_MUSIC)
            if (wasMuted && target > 0) a.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
            a.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
        val actual = currentIndex()
        guard.noteProgrammaticSet(actual, nowMs())
        if (actual > 0) lastAudibleIndex = actual
        val item = readItem()
        _volume.value = item
        return item
    }

    /** Toggles mute of the media stream (index 0 <-> last audible index) and returns the resulting item. */
    fun toggleMute(): VolumeItem {
        val a = audio ?: return _volume.value
        val max = streamMax(a)
        val current = currentIndex()
        val (target, lastAudible) = VolumeKit.toggleMute(current, lastAudibleIndex, max)
        lastAudibleIndex = lastAudible
        runCatching {
            if (target > 0 && a.isStreamMute(AudioManager.STREAM_MUSIC)) {
                a.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
            }
            a.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
        val actual = currentIndex()
        guard.noteProgrammaticSet(actual, nowMs())
        val item = readItem()
        _volume.value = item
        return item
    }

    private fun streamMax(a: AudioManager): Int =
        runCatching { a.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(1).coerceAtLeast(1)

    private fun currentIndex(): Int {
        val a = audio ?: return 0
        val max = streamMax(a)
        return runCatching { a.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0).coerceIn(0, max)
    }

    private fun readItem(): VolumeItem {
        val a = audio ?: return VolumeItem()
        val max = streamMax(a)
        val index = runCatching { a.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0).coerceIn(0, max)
        val systemMute = runCatching { a.isStreamMute(AudioManager.STREAM_MUSIC) }.getOrDefault(false)
        return VolumeItem(
            level = VolumeKit.levelFromIndex(index, max),
            muted = VolumeKit.isMuted(index, systemMute),
            outputLabel = outputLabel(a),
        )
    }

    private fun outputLabel(a: AudioManager): String {
        val types = runCatching {
            a.getDevices(AudioManager.GET_DEVICES_OUTPUTS).map { it.type }.toSet()
        }.getOrDefault(emptySet())
        return when {
            AudioDeviceInfo.TYPE_WIRED_HEADSET in types || AudioDeviceInfo.TYPE_WIRED_HEADPHONES in types ->
                "Wired headphones"
            AudioDeviceInfo.TYPE_USB_HEADSET in types -> "USB audio"
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP in types || AudioDeviceInfo.TYPE_BLUETOOTH_SCO in types ||
                AudioDeviceInfo.TYPE_BLE_HEADSET in types || AudioDeviceInfo.TYPE_BLE_SPEAKER in types ->
                "Bluetooth"
            else -> "Phone speaker"
        }
    }

    companion object {
        // Hidden framework constants (android.media.AudioManager) — literal values are stable API.
        private const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
        private const val ACTION_STREAM_MUTE_CHANGED = "android.media.STREAM_MUTE_CHANGED_ACTION"
        private const val EXTRA_VOLUME_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"
    }
}
