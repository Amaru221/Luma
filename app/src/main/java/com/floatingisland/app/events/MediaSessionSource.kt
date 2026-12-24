package com.floatingisland.app.events

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Polls the active [android.media.session.MediaController] sessions every 500 ms (requires notification
 * listener access via [IslandNotificationListenerService]) and emits throttled [MediaSnapshot]s through
 * `onSnapshot`. Artwork bitmaps are cached in [IslandArtworkStore]; colours are derived with
 * [ArtworkPalette]. Position-only updates are throttled to one per second by [MediaChangeDetector].
 */
class MediaSessionSource(
    private val context: Context,
    private val scope: CoroutineScope,
    private val hasAccess: () -> Boolean,
    private val onSnapshot: (MediaSnapshot?) -> Unit,
) {
    private val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
    private val component = ComponentName(context, IslandNotificationListenerService::class.java)
    private val detector = MediaChangeDetector()
    private var lastSnapshot: MediaSnapshot? = null
    private var lastArtKey: String? = null
    private var lastPaletteKey: String? = null
    private var lastPalette: Pair<Long, Long>? = null
    private var job: Job? = null
    @Volatile private var activeController: MediaController? = null
    @Volatile private var shuffle = false
    @Volatile private var repeatMode = 0

    fun start() {
        if (job != null) return
        job = scope.launch(Dispatchers.Default) {
            while (isActive) {
                tick()
                delay(500L)
            }
        }
    }

    /** Re-emits the current snapshot (used when the overlay starts after the music already played). */
    fun emitCurrent() {
        lastSnapshot?.let { onSnapshot(it) }
    }

    /** Access was lost (listener disconnected) or the source stops: tell consumers music is gone. */
    fun emitGone() {
        lastSnapshot = null
        activeController = null
        detector.reset()
        onSnapshot(null)
    }

    @Synchronized
    private fun tick() {
        if (!hasAccess()) {
            activeController = null
            publish(null)
            return
        }
        val snapshot = runCatching { readCurrent() }.getOrNull()
        publish(snapshot)
    }

    // --------------------------------------------------------------------------------------------- real controls

    /** Active controller, re-polling once when the card was tapped before the first tick captured it. */
    private fun controller(): MediaController? {
        activeController?.let { return it }
        tick()
        return activeController
    }

    fun togglePlayPause() {
        val controller = controller() ?: return
        val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        runCatching {
            if (playing) controller.transportControls.pause() else controller.transportControls.play()
        }
        refreshSoon()
    }

    fun skipNext() {
        controller()?.let { controller -> runCatching { controller.transportControls.skipToNext() } }
        refreshSoon()
    }

    fun skipPrevious() {
        controller()?.let { controller -> runCatching { controller.transportControls.skipToPrevious() } }
        refreshSoon()
    }

    fun seekTo(positionMs: Long) {
        controller()?.let { controller ->
            runCatching { controller.transportControls.seekTo(positionMs.coerceAtLeast(0L)) }
        }
        refreshSoon()
    }

    @Synchronized
    fun toggleShuffle() {
        shuffle = !shuffle
        refreshSoon()
    }

    @Synchronized
    fun cycleRepeat() {
        repeatMode = (repeatMode + 1) % 3
        refreshSoon()
    }

    private fun refreshSoon() {
        scope.launch(Dispatchers.Default) {
            tick()
            // Media apps update their PlaybackState asynchronously; poll twice more so the card reflects
            // the result quickly (play/pause icon, new track title…) instead of waiting for the 500 ms loop.
            delay(300L)
            tick()
            delay(500L)
            tick()
        }
    }

    private fun publish(snapshot: MediaSnapshot?) {
        lastSnapshot = snapshot
        if (snapshot == null) {
            if (detector.shouldEmit(null)) onSnapshot(null)
        } else if (detector.shouldEmit(snapshot)) {
            onSnapshot(snapshot)
        }
    }

    private fun readCurrent(): MediaSnapshot? {
        val sessions = manager.getActiveSessions(component)
        if (sessions.isEmpty()) {
            activeController = null
            return null
        }
        val controller = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: sessions.firstOrNull {
                val state = it.playbackState?.state ?: PlaybackState.STATE_NONE
                it.metadata != null && state != PlaybackState.STATE_NONE && state != PlaybackState.STATE_STOPPED
            }
            ?: run {
                activeController = null
                return null
            }
        activeController = controller

        val state = controller.playbackState
        val stateCode = state?.state ?: PlaybackState.STATE_NONE
        if (stateCode == PlaybackState.STATE_NONE || stateCode == PlaybackState.STATE_STOPPED) {
            activeController = null
            return null
        }
        val metadata = controller.metadata ?: return null

        val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
            ?: appLabel(controller.packageName)
        val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: ""
        val album = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
        val duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L)
        val playing = stateCode == PlaybackState.STATE_PLAYING
        val basePosition = state?.position?.coerceAtLeast(0L) ?: 0L
        val elapsed = if (playing && state != null) {
            (SystemClock.elapsedRealtime() - state.lastPositionUpdateTime).coerceAtLeast(0L)
        } else 0L
        val rawPosition = basePosition + elapsed
        val position = if (duration > 0L) rawPosition.coerceIn(0L, duration) else rawPosition

        val bitmap = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        val seed = "$title|$artist"
        val artworkId: String?
        val palette: Pair<Long, Long>
        if (bitmap != null) {
            val signature = signatureOf(bitmap)
            artworkId = "media:${seed.hashCode()}:$signature"
            if (artworkId != lastArtKey) {
                IslandArtworkStore.put(artworkId, bitmap)
                lastArtKey = artworkId
            }
            palette = if (lastPaletteKey == artworkId && lastPalette != null) {
                lastPalette!!
            } else {
                ArtworkPalette.paletteFor(bitmap, seed).also {
                    lastPaletteKey = artworkId
                    lastPalette = it
                }
            }
        } else {
            artworkId = null
            val key = "fallback:$seed"
            palette = if (lastPaletteKey == key && lastPalette != null) {
                lastPalette!!
            } else {
                ArtworkPalette.paletteFor(null, seed).also {
                    lastPaletteKey = key
                    lastPalette = it
                }
            }
        }

        return MediaSnapshot(
            title = title,
            artist = artist,
            album = album,
            durationMs = duration,
            positionMs = position,
            isPlaying = playing,
            artworkId = artworkId,
            accent = palette.first,
            accentSecondary = palette.second,
            isShuffled = shuffle,
            repeatMode = repeatMode,
        )
    }

    /** Cheap content signature so a new bitmap is detected without comparing every pixel. */
    private fun signatureOf(bitmap: Bitmap): Int {
        if (bitmap.width <= 0 || bitmap.height <= 0) return 0
        var hash = bitmap.width * 31 + bitmap.height
        val xs = intArrayOf(bitmap.width / 4, bitmap.width / 2, (bitmap.width * 3) / 4)
        val ys = intArrayOf(bitmap.height / 4, bitmap.height / 2, (bitmap.height * 3) / 4)
        for (x in xs) {
            for (y in ys) {
                val px = runCatching { bitmap.getPixel(x.coerceIn(0, bitmap.width - 1), y.coerceIn(0, bitmap.height - 1)) }.getOrDefault(0)
                hash = hash * 31 + px
            }
        }
        return hash
    }

    private fun appLabel(packageName: String): String = runCatching {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    }.getOrDefault(packageName)
}
