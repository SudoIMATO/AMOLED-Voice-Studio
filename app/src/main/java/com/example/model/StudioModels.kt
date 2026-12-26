package com.example.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.util.Locale

enum class CanvasMode {
    DM,
    SOLO,
}

enum class TimerDisplay {
    COUNTDOWN,
    ELAPSED,
}

enum class SpeakerSide {
    A,
    B,
}

enum class MessageType {
    TEXT,
    VOICE_NOTE,
    TIMESTAMP,
    IMAGE,
}

enum class AvatarPreset(val id: String, val label: String) {
    ECLIPSE("eclipse", "Eclipse"),
    MONOLITH("monolith", "Monolith"),
    WAVEFORM("waveform", "Waveform"),
    INITIAL("initial", "Initial");

    companion object {
        fun fromId(id: String): AvatarPreset = entries.firstOrNull { it.id == id } ?: ECLIPSE
    }
}

enum class ActiveSheet {
    NONE,
    STYLE,
    CHAT,
    AUDIO,
    PHOTO,
}

enum class PillStylePreset(
    val fillArgb: Int,
    val edgeWidthDp: Float,
    val edgeColorArgb: Int,
) {
    AMOLED_EDGE(
        fillArgb = 0xFF000000.toInt(),
        edgeWidthDp = 1f,
        edgeColorArgb = 0xFF2C2C30.toInt(),
    ),
    FLOATING_PURE(
        fillArgb = 0xFF000000.toInt(),
        edgeWidthDp = 0f,
        edgeColorArgb = 0xFF2C2C30.toInt(),
    ),
    IG_FILLED(
        fillArgb = 0xFF262628.toInt(),
        edgeWidthDp = 0f,
        edgeColorArgb = 0xFF2C2C30.toInt(),
    ),
}

data class StudioSettings(
    val canvasMode: CanvasMode = CanvasMode.DM,
    val pillWidthFraction: Float = 0.78f,
    val edgeWidthDp: Float = 1f,
    val edgeColorArgb: Int = 0xFF2C2C30.toInt(),
    val fillColorArgb: Int = 0xFF000000.toInt(),
    val amoledTextBubbles: Boolean = false,
    val timerDisplay: TimerDisplay = TimerDisplay.COUNTDOWN,
    val playbackSpeed: Float = 1f,
    val soloAudioPath: String = "",
    val soloDurationMs: Long = 20_000L,
    val soloPeaks: List<Float> = emptyList(),
    val showSeenReceipt: Boolean = true,
)

data class SpeakerProfile(
    val side: SpeakerSide,
    val displayName: String,
    val username: String,
    val avatarPreset: AvatarPreset,
    val avatarImagePath: String? = null,
    val showStoryRing: Boolean = false,
    val showAvatarBesideBubbles: Boolean = true,
)

data class StudioMessage(
    val id: Long,
    val orderIndex: Int,
    val type: MessageType,
    val speaker: SpeakerSide,
    val text: String = "",
    val reaction: String? = null,
    val audioPath: String? = null,
    val durationMs: Long = 0L,
    val peaks: List<Float> = emptyList(),
)

data class PlaybackState(
    val activeKey: String? = null,
    val isPlaying: Boolean = false,
    val isScrubbing: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val progress: Float = 0f,
)

data class RecorderState(
    val isRecording: Boolean = false,
    val hasPendingRecording: Boolean = false,
    val pendingFilePath: String? = null,
    val elapsedMs: Long = 0L,
    val livePeaks: List<Float> = emptyList(),
    val recordedPeaks: List<Float> = emptyList(),
)

object ReactionCycle {
    val emojis = listOf("💗", "💔", "😭", "🔥")

    fun next(current: String?): String? {
        if (current.isNullOrEmpty()) return emojis.first()
        val idx = emojis.indexOf(current)
        return when {
            idx < 0 -> emojis.first()
            idx + 1 < emojis.size -> emojis[idx + 1]
            else -> null
        }
    }
}

object PlaybackSpeeds {
    val values = listOf(1f, 1.5f, 2f)

    fun next(current: Float): Float {
        val idx = values.indexOfFirst { kotlin.math.abs(it - current) < 0.05f }
        return if (idx < 0 || idx + 1 >= values.size) values.first() else values[idx + 1]
    }

    fun format(speed: Float): String {
        return when {
            kotlin.math.abs(speed - 1f) < 0.05f -> "1x"
            kotlin.math.abs(speed - 1.5f) < 0.05f -> "1.5x"
            kotlin.math.abs(speed - 2f) < 0.05f -> "2x"
            else -> "${String.format(Locale.US, "%.1f", speed)}x"
        }
    }
}

fun formatTimerMs(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) + 500L) / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}

fun colorToHex(argb: Int): String {
    return String.format(Locale.US, "#%06X", 0xFFFFFF and argb)
}

fun parseHexColor(input: String): Int? {
    val cleaned = input.trim().removePrefix("#").uppercase(Locale.US)
    if (cleaned.length != 6) return null
    val rgb = cleaned.toLongOrNull(16) ?: return null
    return (0xFF000000L or rgb).toInt()
}

fun Color.toOpaqueArgb(): Int {
    return (0xFF000000L or (this.toArgb().toLong() and 0x00FFFFFFL)).toInt()
}

const val SOLO_AUDIO_KEY = "solo_cover_pill"

data class CreatorProfileInfo(
    val username: String = "imato_san",
    val displayName: String = "IMATO",
    val bio: String = "",
    val localAvatarPath: String? = null,
    val lastSyncedMs: Long = 0L,
)
