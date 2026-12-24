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
 */
object MediaTest {
    private const val LOG_TAG = "IslandMedia"
    private const val DURATION_MS = 180_000L

    private data class Track(val title: String, val artist: String, val album: String)

    private val tracks = listOf(
        Track("Midnight Drive", "Lumen", "Neon Nights"),
        Track("Skyline", "Aurora", "City Lights"),
        Track("Slow Motion", "Nova", "Afterglow"),
    )

    private var session: MediaSession? = null
    private var index = 0
    private var playing = false
    private var basePositionMs = 0L
    private var lastStateUpdateMs = 0L

    val isRunning: Boolean get() = session != null

    fun start(context: Context): Boolean = runCatching {
        if (session != null) return true
        index = 0
        basePositionMs = 42_000L
        playing = true
        val mediaSession = MediaSession(context.applicationContext, "FloatingIslandMediaTest")
        mediaSession.setCallback(object : MediaSession.Callback() {
            override fun onPlay() {
                if (!playing) {
                    basePositionMs = currentPosition()
                    playing = true
                    pushState()
                }
                Log.i(LOG_TAG, "onPlay at ${basePositionMs}ms")
            }

            override fun onPause() {
                if (playing) {
                    basePositionMs = currentPosition()
                    playing = false
                    pushState()
                }
                Log.i(LOG_TAG, "onPause at ${basePositionMs}ms")
            }

            override fun onStop() {
                playing = false
                pushState()
                Log.i(LOG_TAG, "onStop")
            }

            override fun onSkipToNext() {
                index = (index + 1) % tracks.size
                basePositionMs = 0L
                lastStateUpdateMs = SystemClock.elapsedRealtime()
                pushMetadata()
                pushState()
                Log.i(LOG_TAG, "onSkipToNext -> ${tracks[index].title}")
            }

            override fun onSkipToPrevious() {
                index = (index - 1 + tracks.size) % tracks.size
                basePositionMs = 0L
                lastStateUpdateMs = SystemClock.elapsedRealtime()
                pushMetadata()
                pushState()
                Log.i(LOG_TAG, "onSkipToPrevious -> ${tracks[index].title}")
            }

            override fun onSeekTo(pos: Long) {
                basePositionMs = pos.coerceIn(0L, DURATION_MS)
                lastStateUpdateMs = SystemClock.elapsedRealtime()
                pushState()
                Log.i(LOG_TAG, "onSeekTo $basePositionMs ms")
            }
        }, Handler(Looper.getMainLooper()))
        session = mediaSession
        lastStateUpdateMs = SystemClock.elapsedRealtime()
        pushMetadata()
        pushState()
        mediaSession.isActive = true
        Log.i(LOG_TAG, "Started test media session")
        true
    }.getOrDefault(false)

    fun stop() {
        val current = session ?: return
        playing = false
        runCatching { current.isActive = false }
        runCatching { current.release() }
        session = null
        Log.i(LOG_TAG, "Stopped test media session")
    }

    private fun currentPosition(): Long {
        val base = basePositionMs
        val elapsed = if (playing) (SystemClock.elapsedRealtime() - lastStateUpdateMs).coerceAtLeast(0L) else 0L
        return (base + elapsed).coerceIn(0L, DURATION_MS)
    }

    private fun pushMetadata() {
        val track = tracks[index]
        session?.setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, track.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, track.artist)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, track.album)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, DURATION_MS)
                .build()
        )
    }

    private fun pushState() {
        val now = SystemClock.elapsedRealtime()
        lastStateUpdateMs = now
        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SEEK_TO or
            PlaybackState.ACTION_STOP
        session?.setPlaybackState(
            PlaybackState.Builder()
                .setState(
                    if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                    basePositionMs,
                    if (playing) 1f else 0f,
                )
                .setActions(actions)
                .build()
        )
    }
}
