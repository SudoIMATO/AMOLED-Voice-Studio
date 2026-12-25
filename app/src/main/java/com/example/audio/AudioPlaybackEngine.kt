package com.example.audio

import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.model.PlaybackState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

/**
 * Single-active-player Media3 (ExoPlayer) engine.
 * Enforces one playing voice note at a time, pitch-preserving playback speed,
 * play-once-and-reset-to-start completion, and 60fps progress updates.
 */
class AudioPlaybackEngine(
    context: Context,
    private val scope: CoroutineScope,
) {
    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val player: ExoPlayer = ExoPlayer.Builder(context.applicationContext)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                .build(),
            true,
        )
        .build()

    private var positionJob: Job? = null
    private var currentSpeed: Float = 1f
    private var currentFilePath: String? = null
    private var activeDurationFallbackMs: Long = 0L

    init {
        player.addListener(
            object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    val state = _playbackState.value
                    if (state.activeKey != null) {
                        _playbackState.value = state.copy(isPlaying = isPlaying)
                    }
                    if (isPlaying) {
                        startPolling()
                    } else {
                        stopPolling()
                    }
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    when (playbackState) {
                        Player.STATE_READY -> {
                            val d = player.duration.takeIf { it > 0L && it != C.TIME_UNSET }
                                ?: activeDurationFallbackMs
                            val cur = _playbackState.value
                            if (cur.activeKey != null && d > 0L) {
                                _playbackState.value = cur.copy(
                                    durationMs = d,
                                    progress = (cur.positionMs.toFloat() / d.toFloat()).coerceIn(0f, 1f),
                                )
                            }
                        }
                        Player.STATE_ENDED -> {
                            // Confirmed preference: play once and reset to start
                            resetToIdle()
                        }
                        else -> Unit
                    }
                }
            },
        )
    }

    fun setPlaybackSpeed(speed: Float) {
        currentSpeed = speed.coerceIn(0.5f, 2.5f)
        player.playbackParameters = PlaybackParameters(currentSpeed, 1f)
    }

    fun togglePlayPause(key: String, audioPath: String, fallbackDurationMs: Long) {
        val state = _playbackState.value
        val file = File(audioPath)
        if (!file.exists()) return

        if (state.activeKey == key) {
            if (player.isPlaying) {
                player.pause()
            } else {
                if (player.playbackState == Player.STATE_ENDED) {
                    player.seekTo(0L)
                }
                player.playbackParameters = PlaybackParameters(currentSpeed, 1f)
                player.play()
            }
            return
        }

        // Switching to a different voice note automatically pauses the previous one
        prepareAndPlay(key, file, fallbackDurationMs, autoPlay = true)
    }

    fun startScrub(key: String, audioPath: String, fallbackDurationMs: Long, fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        val file = File(audioPath)
        if (_playbackState.value.activeKey != key && file.exists()) {
            prepareAndPlay(key, file, fallbackDurationMs, autoPlay = false)
        }
        val duration = (_playbackState.value.durationMs.takeIf { it > 0L } ?: fallbackDurationMs)
            .coerceAtLeast(1L)
        val targetPos = (duration * clamped).toLong()
        _playbackState.value = _playbackState.value.copy(
            activeKey = key,
            isScrubbing = true,
            positionMs = targetPos,
            durationMs = duration,
            progress = clamped,
        )
    }

    fun updateScrub(fraction: Float) {
        val cur = _playbackState.value
        if (cur.activeKey == null) return
        val clamped = fraction.coerceIn(0f, 1f)
        val duration = cur.durationMs.coerceAtLeast(1L)
        _playbackState.value = cur.copy(
            isScrubbing = true,
            positionMs = (duration * clamped).toLong(),
            progress = clamped,
        )
    }

    fun commitScrub(fraction: Float) {
        val cur = _playbackState.value
        if (cur.activeKey == null) return
        val clamped = fraction.coerceIn(0f, 1f)
        val duration = cur.durationMs.coerceAtLeast(1L)
        val targetPos = (duration * clamped).toLong()
        player.seekTo(targetPos)
        _playbackState.value = cur.copy(
            isScrubbing = false,
            positionMs = targetPos,
            progress = clamped,
        )
    }

    fun pauseIfActive(key: String? = null) {
        if (key == null || _playbackState.value.activeKey == key) {
            player.pause()
        }
    }

    fun stopAndClearIfMatches(key: String) {
        if (_playbackState.value.activeKey == key) {
            player.stop()
            currentFilePath = null
            _playbackState.value = PlaybackState()
        }
    }

    private fun prepareAndPlay(
        key: String,
        file: File,
        fallbackDurationMs: Long,
        autoPlay: Boolean,
    ) {
        stopPolling()
        player.stop()
        currentFilePath = file.absolutePath
        activeDurationFallbackMs = fallbackDurationMs

        _playbackState.value = PlaybackState(
            activeKey = key,
            isPlaying = false,
            isScrubbing = false,
            positionMs = 0L,
            durationMs = fallbackDurationMs.coerceAtLeast(1L),
            progress = 0f,
        )

        val mediaItem = MediaItem.fromUri(Uri.fromFile(file))
        player.setMediaItem(mediaItem)
        player.playbackParameters = PlaybackParameters(currentSpeed, 1f)
        player.prepare()
        if (autoPlay) {
            player.play()
        }
    }

    private fun resetToIdle() {
        stopPolling()
        player.pause()
        player.seekTo(0L)
        _playbackState.value = PlaybackState()
    }

    private fun startPolling() {
        stopPolling()
        positionJob = scope.launch(Dispatchers.Main.immediate) {
            while (isActive) {
                val cur = _playbackState.value
                if (!cur.isScrubbing && cur.activeKey != null) {
                    val duration = player.duration.takeIf { it > 0L && it != C.TIME_UNSET }
                        ?: cur.durationMs.coerceAtLeast(1L)
                    val pos = player.currentPosition.coerceIn(0L, duration)
                    val prog = (pos.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                    _playbackState.value = cur.copy(
                        positionMs = pos,
                        durationMs = duration,
                        progress = prog,
                        isPlaying = player.isPlaying,
                    )
                }
                delay(16L) // ~60fps updates for crisp waveform clipping
            }
        }
    }

    private fun stopPolling() {
        positionJob?.cancel()
        positionJob = null
    }

    fun release() {
        stopPolling()
        player.release()
    }
}
