package com.floatingisland.app.events

import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log

/**
 * Debug/demo helper for the real media controls: runs a tiny active [MediaSession] owned by this app
 * with a synthetic track. The island's [MediaSessionSource] sees it like any music app, and its
 * play/pause, skip next/previous and seek actions arrive here (logged as `IslandMedia`) so every music
 * card button can be verified on emulators without a third-party player.
 *
 * [start] with `asVideo = true` publishes the same session the way video apps (YouTube, Flow…) do:
 * no [MediaMetadata] at all, a short [PlaybackState.STATE_BUFFERING] phase before PLAYING and only a
 * subset of transport actions. It exercises the video path of [MediaSessionPolicy].
 */
object MediaTest {
    private const val LOG_TAG = "IslandMedia"
    private const val MUSIC_DURATION_MS = 180_000L
    private const val VIDEO_DURATION_MS = 600_000L
    private const val VIDEO_BUFFER_MS = 1_400L

    private data class Track(val title: String, val artist: String, val album: String)

    private val tracks = listOf(
        Track("Midnight Drive", "Lumen", "Neon Nights"),
        Track("Skyline", "Aurora", "City Lights"),
        Track("Slow Motion", "Nova", "Afterglow"),
    )

    private val videoTracks = listOf(
        Track("Video demo", "Luma", ""),
        Track("Video demo 2", "Luma", ""),
    )

    private var session: MediaSession? = null
    private var index = 0
    private var playing = false
    private var asVideo = false
    private var basePositionMs = 0L
    private var lastStateUpdateMs = 0L
    private var startedAtMs = 0L

    val isRunning: Boolean get() = session != null
    val isVideoRunning: Boolean get() = session != null && asVideo

    private fun currentTracks(): List<Track> = if (asVideo) videoTracks else tracks
    private fun currentDuration(): Long = if (asVideo) VIDEO_DURATION_MS else MUSIC_DURATION_MS

    fun start(context: Context, asVideo: Boolean = false): Boolean = runCatching {
        if (session != null) {
            if (this.asVideo == asVideo) return true
            stop()
        }
        this.asVideo = asVideo
        index = 0
        basePositionMs = if (asVideo) 0L else 42_000L
        playing = true
        startedAtMs = SystemClock.elapsedRealtime()
        val mediaSession = MediaSession(context.applicationContext, "FloatingIslandMediaTest")
        mediaSession.setCallback(object : MediaSession.Callback() {
            override fun onPlay() {
                if (!playing) {
                    basePositionMs = currentPosition()
                    playing = true
                    pushState()
                }
                Log.i(LOG_TAG, "onPlay at ${basePositionMs}ms (video=$asVideo)")
            }

            override fun onPause() {
                if (playing) {
                    basePositionMs = currentPosition()
                    playing = false
                    pushState()
                }
                Log.i(LOG_TAG, "onPause at ${basePositionMs}ms (video=$asVideo)")
            }

            override fun onStop() {
                playing = false
                pushState()
                Log.i(LOG_TAG, "onStop")
            }

            override fun onSkipToNext() {
                val list = currentTracks()
                index = (index + 1) % list.size
                basePositionMs = 0L
                lastStateUpdateMs = SystemClock.elapsedRealtime()
                if (!asVideo) pushMetadata()
                pushState()
                Log.i(LOG_TAG, "onSkipToNext -> ${list[index].title}")
            }

            override fun onSkipToPrevious() {
                val list = currentTracks()
                index = (index - 1 + list.size) % list.size
                basePositionMs = 0L
                lastStateUpdateMs = SystemClock.elapsedRealtime()
                if (!asVideo) pushMetadata()
                pushState()
                Log.i(LOG_TAG, "onSkipToPrevious -> ${list[index].title}")
            }

            override fun onSeekTo(pos: Long) {
                basePositionMs = pos.coerceIn(0L, currentDuration())
                lastStateUpdateMs = SystemClock.elapsedRealtime()
                pushState()
                Log.i(LOG_TAG, "onSeekTo $basePositionMs ms")
            }
        }, Handler(Looper.getMainLooper()))
        session = mediaSession
        lastStateUpdateMs = SystemClock.elapsedRealtime()
        if (!asVideo) pushMetadata()
        pushState()
        mediaSession.isActive = true
        Log.i(LOG_TAG, "Started test ${if (asVideo) "video" else "media"} session")
        true
    }.getOrDefault(false)

    fun stop() {
        val current = session ?: return
        playing = false
        runCatching { current.isActive = false }
        runCatching { current.release() }
        session = null
        asVideo = false
        Log.i(LOG_TAG, "Stopped test media session")
    }

    private fun currentPosition(): Long {
        val base = basePositionMs
        val elapsed = if (playing) (SystemClock.elapsedRealtime() - lastStateUpdateMs).coerceAtLeast(0L) else 0L
        return (base + elapsed).coerceIn(0L, currentDuration())
    }

    private fun pushMetadata() {
        val track = tracks[index]
        session?.setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, track.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, track.artist)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, track.album)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, MUSIC_DURATION_MS)
                .build()
        )
    }

    private fun pushState() {
        val now = SystemClock.elapsedRealtime()
        lastStateUpdateMs = now
        val actions = if (asVideo) {
            // Video-like session: play/pause advertised but skip controls are missing (fallback path).
            PlaybackState.ACTION_PLAY or
                PlaybackState.ACTION_PAUSE or
                PlaybackState.ACTION_PLAY_PAUSE
        } else {
            PlaybackState.ACTION_PLAY or
                PlaybackState.ACTION_PAUSE or
                PlaybackState.ACTION_PLAY_PAUSE or
                PlaybackState.ACTION_SKIP_TO_NEXT or
                PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                PlaybackState.ACTION_SEEK_TO or
                PlaybackState.ACTION_STOP
        }
        val state = when {
            !playing -> PlaybackState.STATE_PAUSED
            asVideo && now - startedAtMs < VIDEO_BUFFER_MS -> PlaybackState.STATE_BUFFERING
            else -> PlaybackState.STATE_PLAYING
        }
        session?.setPlaybackState(
            PlaybackState.Builder()
                .setState(state, basePositionMs, if (playing) 1f else 0f)
                .setActions(actions)
                .build()
        )
    }
}
