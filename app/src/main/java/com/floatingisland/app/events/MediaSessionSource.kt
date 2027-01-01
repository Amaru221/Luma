package com.floatingisland.app.events

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val MEDIA_SEEK_TIMEOUT_MS = 1_400L

/**
 * Event-driven [android.media.session.MediaController] source (requires notification listener access
 * via [IslandNotificationListenerService]). Instead of polling active sessions every 500 ms forever,
 * it registers an active-sessions listener and metadata/playback callbacks on every active session
 * (so an initially unusable video session such as YouTube waking into PLAYING is noticed without
 * polling). A 1-second progress ticker runs ONLY while a media session is actually playing, so
 * idle/screen-off time has no polling wakeups. It emits throttled [MediaSnapshot]s through
 * `onSnapshot`; artwork bitmaps are cached in [IslandArtworkStore] and colours derived with
 * [ArtworkPalette].
 */
class MediaSessionSource(
    private val context: Context,
    private val scope: CoroutineScope,
    private val hasAccess: () -> Boolean,
    private val onSnapshot: (MediaSnapshot?) -> Unit,
) {
    private val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val component = ComponentName(context, IslandNotificationListenerService::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var receiverRegistered = false
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) = scheduleRefresh()
    }
    private val detector = MediaChangeDetector()
    @Volatile private var lastSnapshot: MediaSnapshot? = null
    private var lastArtKey: String? = null
    private var lastPaletteKey: String? = null
    private var lastPalette: Pair<Long, Long>? = null
    private var startJob: Job? = null
    private var progressJob: Job? = null
    private var activeSessionsListener: MediaSessionManager.OnActiveSessionsChangedListener? = null
    /**
     * Callback bound to EVERY active session (keyed by session token), not only the currently
     * selected one. Video apps such as YouTube may appear as active before publishing their playing
     * state/metadata; binding all of them lets that transition wake the source without polling.
     */
    private val boundSessions = HashMap<MediaSession.Token, BoundSession>()
    @Volatile private var activeController: MediaController? = null
    private var activeControllerToken: MediaSession.Token? = null
    @Volatile private var shuffle = false
    @Volatile private var repeatMode = 0
    /** Target of an in-flight progress-bar seek; shown optimistically until the app reports it or times out. */
    @Volatile private var pendingSeekTargetMs: Long? = null
    @Volatile private var pendingSeekDeadlineMs: Long = 0L
    private var seekJob: Job? = null

    private class BoundSession(
        val controller: MediaController,
        val callback: MediaController.Callback,
    )

    fun start() {
        if (startJob != null) return
        // Register once for screen on: the 1 Hz progress ticker stops while the screen is off and is
        // restarted here as soon as the device wakes, so there are no background wakeups.
        if (!receiverRegistered) {
            receiverRegistered = runCatching {
                val filter = IntentFilter().apply {
                    addAction(Intent.ACTION_SCREEN_ON)
                    addAction(Intent.ACTION_USER_PRESENT)
                }
                ContextCompat.registerReceiver(context, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
                true
            }.getOrDefault(false)
        }
        startJob = scope.launch(Dispatchers.Default) {
            // Initial read + bind once. When notification-listener access is granted later,
            // onListenerConnected -> emitCurrent() registers the sessions listener and refreshes.
            tick()
            if (hasAccess()) ensureSessionsListener()
        }
    }

    /** Re-emits the current snapshot (used when the overlay starts after the music already played). */
    fun emitCurrent() {
        ensureSessionsListener()
        tick()
        lastSnapshot?.let { onSnapshot(it) }
    }

    /** Access was lost (listener disconnected) or the source stops: tell consumers music is gone. */
    fun emitGone() {
        lastSnapshot = null
        clearPendingSeek()
        activeSessionsListener?.let { listener ->
            runCatching { manager.removeOnActiveSessionsChangedListener(listener) }
        }
        activeSessionsListener = null
        unbindSessionCallbacks()
        setActiveController(null)
        detector.reset()
        updateProgressTicker(null)
        onSnapshot(null)
    }

    private fun clearPendingSeek(cancelJob: Boolean = true) {
        pendingSeekTargetMs = null
        pendingSeekDeadlineMs = 0L
        if (cancelJob) {
            seekJob?.cancel()
            seekJob = null
        }
    }

    @Synchronized
    private fun ensureSessionsListener(): Boolean {
        if (activeSessionsListener != null) return true
        if (!hasAccess()) return false
        return runCatching {
            val listener = MediaSessionManager.OnActiveSessionsChangedListener { _ -> scheduleRefresh() }
            manager.addOnActiveSessionsChangedListener(listener, component, mainHandler)
            activeSessionsListener = listener
            true
        }.getOrDefault(false)
    }

    private fun scheduleRefresh() {
        scope.launch(Dispatchers.Default) { tick() }
    }

    /** Binds/unbinds playback-state and metadata callbacks for all currently active sessions. */
    @Synchronized
    private fun bindSessionCallbacks(sessions: List<MediaController>) {
        val activeTokens = sessions.mapTo(HashSet()) { it.sessionToken }
        val iterator = boundSessions.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (entry.key !in activeTokens) {
                runCatching { entry.value.controller.unregisterCallback(entry.value.callback) }
                iterator.remove()
            }
        }
        for (controller in sessions) {
            val token = controller.sessionToken
            if (boundSessions.containsKey(token)) continue
            val callback = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) = scheduleRefresh()
                override fun onMetadataChanged(metadata: MediaMetadata?) = scheduleRefresh()
                override fun onSessionDestroyed() = scheduleRefresh()
            }
            if (runCatching { controller.registerCallback(callback, mainHandler) }.isSuccess) {
                boundSessions[token] = BoundSession(controller, callback)
            }
        }
    }

    @Synchronized
    private fun unbindSessionCallbacks() {
        boundSessions.values.forEach { bound ->
            runCatching { bound.controller.unregisterCallback(bound.callback) }
        }
        boundSessions.clear()
    }

    @Synchronized
    private fun setActiveController(controller: MediaController?) {
        val token = controller?.sessionToken
        if (token == activeControllerToken) {
            activeController = controller
            return
        }
        // Switching to another session (or losing it) invalidates any seek still waiting for the old one.
        clearPendingSeek()
        activeController = controller
        activeControllerToken = token
    }

    @Synchronized
    private fun tick() {
        if (!hasAccess()) {
            setActiveController(null)
            publish(null)
            return
        }
        val snapshot = runCatching { readCurrent() }.getOrNull()
        publish(snapshot)
    }

    /** Progress-only ticker: emits at 1 Hz while something is playing, otherwise stops completely. */
    private fun updateProgressTicker(snapshot: MediaSnapshot?) {
        val shouldTick = snapshot?.isPlaying == true && powerManager.isInteractive
        if (shouldTick) {
            if (progressJob?.isActive == true) return
            progressJob = scope.launch(Dispatchers.Default) {
                while (isActive) {
                    delay(1_000L)
                    if (lastSnapshot?.isPlaying == true && powerManager.isInteractive) tick() else break
                }
            }
        } else {
            progressJob?.cancel()
            progressJob = null
        }
    }

    // --------------------------------------------------------------------------------------------- real controls

    /** Active controller, re-polling once when the card was tapped before the first tick captured it. */
    private fun controller(): MediaController? {
        activeController?.let { return it }
        tick()
        return activeController
    }

    /**
     * Play/pause for any media session, music or video. Video players often sit in BUFFERING while they
     * are already running (so they must receive pause, not play) and some ignore transport controls: if
     * the state did not react, a media key event is dispatched as fallback.
     */
    fun togglePlayPause() {
        val controller = controller() ?: return
        val state = controller.playbackState
        val playing = MediaSessionPolicy.isActivePlayback(state?.state)
        val action = MediaSessionPolicy.transportAction(playing)
        val viaTransport = MediaSessionPolicy.supportsAction(state?.actions ?: 0L, action)
        val sent = viaTransport && runCatching {
            if (playing) controller.transportControls.pause() else controller.transportControls.play()
        }.isSuccess
        scope.launch(Dispatchers.Default) {
            if (sent) delay(600L)
            val after = runCatching { activeController?.playbackState?.state ?: controller.playbackState?.state }.getOrNull()
            if (!sent || !MediaSessionPolicy.stateChangedAsExpected(playing, after)) {
                dispatchMediaKey(MediaSessionPolicy.fallbackKey(playing))
            }
            tick()
            // Media apps update their PlaybackState asynchronously; poll twice more so the card reflects
            // the result quickly (play/pause icon, new track title…) instead of waiting for the 500 ms loop.
            delay(300L)
            tick()
            delay(500L)
            tick()
        }
    }

    fun skipNext() = skip(true)

    fun skipPrevious() = skip(false)

    private fun skip(next: Boolean) {
        val controller = controller() ?: return
        clearPendingSeek()
        val state = controller.playbackState
        val action: Long = if (next) PlaybackState.ACTION_SKIP_TO_NEXT else PlaybackState.ACTION_SKIP_TO_PREVIOUS
        val viaTransport = MediaSessionPolicy.supportsAction(state?.actions ?: 0L, action)
        if (viaTransport) {
            runCatching { if (next) controller.transportControls.skipToNext() else controller.transportControls.skipToPrevious() }
        }
        val before = itemKey(controller)
        scope.launch(Dispatchers.Default) {
            if (viaTransport) delay(450L)
            val after = runCatching { itemKey(activeController ?: controller) }.getOrDefault(before)
            if (!viaTransport || after == before) dispatchMediaKey(MediaSessionPolicy.skipKey(next))
            tick()
            delay(300L)
            tick()
            delay(500L)
            tick()
        }
    }

    fun seekTo(positionMs: Long) {
        val controller = controller() ?: return
        val target = positionMs.coerceAtLeast(0L)
        // Try the transport seek even when the session omits ACTION_SEEK_TO from its mask: several
        // video players (YouTube/Flow-style) accept seekTo without advertising the action bit.
        runCatching { controller.transportControls.seekTo(target) }
        pendingSeekTargetMs = target
        pendingSeekDeadlineMs = SystemClock.elapsedRealtime() + MEDIA_SEEK_TIMEOUT_MS
        seekJob?.cancel()
        seekJob = scope.launch(Dispatchers.Default) {
            // Show the optimistic position immediately and follow up while the app catches up. The
            // final tick is past the deadline so an ignored seek reverts to the real playhead.
            for (waitMs in longArrayOf(0L, 250L, 350L, 500L, 450L)) {
                if (waitMs > 0L) delay(waitMs)
                tick()
            }
        }
    }

    /** Media key fallback for video apps that publish a session but ignore its transport controls. */
    private fun dispatchMediaKey(keyCode: Int) {
        runCatching {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
    }

    /** Cheap identity of the current media item + coarse position, used to detect if a skip worked. */
    private fun itemKey(controller: MediaController): String = runCatching {
        val metadata = controller.metadata
        val state = controller.playbackState
        listOf(
            metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty(),
            metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(),
            (state?.position ?: 0L).div(700L).toString(),
        ).joinToString("|")
    }.getOrDefault("")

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
        val target = pendingSeekTargetMs
        val effective: MediaSnapshot? = if (snapshot != null && target != null) {
            val settled = MediaSessionPolicy.isSeekSettled(target, snapshot.positionMs)
            val expired = SystemClock.elapsedRealtime() >= pendingSeekDeadlineMs
            if (settled || expired) {
                pendingSeekTargetMs = null
                pendingSeekDeadlineMs = 0L
                snapshot
            } else {
                val clampedTarget = if (snapshot.durationMs > 0L) {
                    target.coerceIn(0L, snapshot.durationMs)
                } else {
                    target
                }
                snapshot.copy(positionMs = clampedTarget)
            }
        } else {
            if (snapshot == null) {
                pendingSeekTargetMs = null
                pendingSeekDeadlineMs = 0L
            }
            snapshot
        }
        lastSnapshot = effective
        updateProgressTicker(effective)
        if (effective == null) {
            if (detector.shouldEmit(null)) onSnapshot(null)
        } else if (detector.shouldEmit(effective)) {
            onSnapshot(effective)
        }
    }

    private fun readCurrent(): MediaSnapshot? {
        val sessions = manager.getActiveSessions(component)
        // Keep callbacks on all active sessions: YouTube-style sessions can be active while their
        // state is still unusable (STATE_NONE / paused without metadata) and only publish PLAYING
        // later, without an active-sessions change. Without this callback we would never notice.
        bindSessionCallbacks(sessions)
        if (sessions.isEmpty()) {
            setActiveController(null)
            return null
        }
        // Video sessions (YouTube, Flow…) may be BUFFERING or have no metadata at all while playing, so
        // the selection uses the shared MediaSessionPolicy instead of requiring STATE_PLAYING + metadata.
        val index = MediaSessionPolicy.selectSession(
            sessions.map { it.playbackState?.state },
            sessions.map { it.metadata != null },
        ) ?: run {
            setActiveController(null)
            return null
        }
        val controller = sessions[index]
        setActiveController(controller)

        val state = controller.playbackState
        val stateCode = state?.state ?: PlaybackState.STATE_NONE
        if (!MediaSessionPolicy.isUsable(stateCode, controller.metadata != null)) {
            setActiveController(null)
            return null
        }
        val metadata = controller.metadata

        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
            ?: appLabel(controller.packageName)
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: ""
        val album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val playing = MediaSessionPolicy.isActivePlayback(stateCode)
        val advancing = stateCode == PlaybackState.STATE_PLAYING
        val basePosition = state?.position?.coerceAtLeast(0L) ?: 0L
        val elapsed = if (advancing && state != null) {
            (SystemClock.elapsedRealtime() - state.lastPositionUpdateTime).coerceAtLeast(0L)
        } else 0L
        val rawPosition = basePosition + elapsed
        val position = if (duration > 0L) rawPosition.coerceIn(0L, duration) else rawPosition

        val bitmap = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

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
