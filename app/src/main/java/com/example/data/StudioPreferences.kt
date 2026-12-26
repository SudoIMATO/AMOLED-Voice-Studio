package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.audio.WaveformUtils
import com.example.model.CanvasMode
import com.example.model.CreatorProfileInfo
import com.example.model.PillStylePreset
import com.example.model.StudioSettings
import com.example.model.TimerDisplay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore by preferencesDataStore(name = "studio_settings")

class StudioPreferences(private val context: Context) {

    private object Keys {
        val CANVAS_MODE = stringPreferencesKey("canvas_mode")
        val PILL_WIDTH_FRACTION = floatPreferencesKey("pill_width_fraction")
        val EDGE_WIDTH_DP = floatPreferencesKey("edge_width_dp")
        val EDGE_COLOR_ARGB = intPreferencesKey("edge_color_argb")
        val FILL_COLOR_ARGB = intPreferencesKey("fill_color_argb")
        val AMOLED_TEXT_BUBBLES = booleanPreferencesKey("amoled_text_bubbles")
        val TIMER_DISPLAY = stringPreferencesKey("timer_display")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val SOLO_AUDIO_PATH = stringPreferencesKey("solo_audio_path")
        val SOLO_DURATION_MS = longPreferencesKey("solo_duration_ms")
        val SOLO_PEAKS = stringPreferencesKey("solo_peaks")
        val HAS_COMPLETED_TUTORIAL = booleanPreferencesKey("has_completed_tutorial")
        val CREATOR_DISPLAY_NAME = stringPreferencesKey("creator_display_name")
        val CREATOR_BIO = stringPreferencesKey("creator_bio")
        val CREATOR_AVATAR_PATH = stringPreferencesKey("creator_avatar_path")
        val CREATOR_LAST_SYNCED_MS = longPreferencesKey("creator_last_synced_ms")
        val SHOW_SEEN_RECEIPT = booleanPreferencesKey("show_seen_receipt")
    }

    val hasCompletedTutorialFlow: Flow<Boolean> = context.studioDataStore.data.map { prefs ->
        prefs[Keys.HAS_COMPLETED_TUTORIAL] ?: false
    }

    val creatorProfileFlow: Flow<CreatorProfileInfo> = context.studioDataStore.data.map { prefs ->
        CreatorProfileInfo(
            username = "imato_san",
            displayName = prefs[Keys.CREATOR_DISPLAY_NAME]?.takeIf { it.isNotBlank() } ?: "IMATO",
            bio = prefs[Keys.CREATOR_BIO].orEmpty(),
            localAvatarPath = prefs[Keys.CREATOR_AVATAR_PATH]?.takeIf { it.isNotBlank() },
            lastSyncedMs = prefs[Keys.CREATOR_LAST_SYNCED_MS] ?: 0L,
        )
    }

    val settingsFlow: Flow<StudioSettings> = context.studioDataStore.data.map { prefs ->
        StudioSettings(
            canvasMode = runCatching {
                CanvasMode.valueOf(prefs[Keys.CANVAS_MODE] ?: CanvasMode.DM.name)
            }.getOrDefault(CanvasMode.DM),
            pillWidthFraction = (prefs[Keys.PILL_WIDTH_FRACTION] ?: 0.78f).coerceIn(0.55f, 0.95f),
            edgeWidthDp = (prefs[Keys.EDGE_WIDTH_DP] ?: 1f).coerceIn(0f, 3f),
            edgeColorArgb = prefs[Keys.EDGE_COLOR_ARGB] ?: 0xFF2C2C30.toInt(),
            fillColorArgb = prefs[Keys.FILL_COLOR_ARGB] ?: 0xFF000000.toInt(),
            amoledTextBubbles = prefs[Keys.AMOLED_TEXT_BUBBLES] ?: false,
            timerDisplay = runCatching {
                TimerDisplay.valueOf(prefs[Keys.TIMER_DISPLAY] ?: TimerDisplay.COUNTDOWN.name)
            }.getOrDefault(TimerDisplay.COUNTDOWN),
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1f,
            soloAudioPath = prefs[Keys.SOLO_AUDIO_PATH] ?: "",
            soloDurationMs = prefs[Keys.SOLO_DURATION_MS] ?: 20_000L,
            soloPeaks = WaveformUtils.deserializePeaks(prefs[Keys.SOLO_PEAKS] ?: ""),
            showSeenReceipt = prefs[Keys.SHOW_SEEN_RECEIPT] ?: true,
        )
    }

    suspend fun setCanvasMode(mode: CanvasMode) {
        context.studioDataStore.edit { it[Keys.CANVAS_MODE] = mode.name }
    }

    suspend fun setPillWidthFraction(fraction: Float) {
        context.studioDataStore.edit { it[Keys.PILL_WIDTH_FRACTION] = fraction.coerceIn(0.55f, 0.95f) }
    }

    suspend fun setEdgeWidthDp(widthDp: Float) {
        val snapped = (kotlin.math.round(widthDp * 2f) / 2f).coerceIn(0f, 3f)
        context.studioDataStore.edit { it[Keys.EDGE_WIDTH_DP] = snapped }
    }

    suspend fun setEdgeColor(argb: Int) {
        context.studioDataStore.edit { it[Keys.EDGE_COLOR_ARGB] = argb }
    }

    suspend fun setFillColor(argb: Int) {
        context.studioDataStore.edit { it[Keys.FILL_COLOR_ARGB] = argb }
    }

    suspend fun applyPreset(preset: PillStylePreset) {
        context.studioDataStore.edit {
            it[Keys.FILL_COLOR_ARGB] = preset.fillArgb
            it[Keys.EDGE_WIDTH_DP] = preset.edgeWidthDp
            it[Keys.EDGE_COLOR_ARGB] = preset.edgeColorArgb
        }
    }

    suspend fun setAmoledTextBubbles(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.AMOLED_TEXT_BUBBLES] = enabled }
    }

    suspend fun setShowSeenReceipt(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.SHOW_SEEN_RECEIPT] = enabled }
    }

    suspend fun setTimerDisplay(display: TimerDisplay) {
        context.studioDataStore.edit { it[Keys.TIMER_DISPLAY] = display.name }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.studioDataStore.edit { it[Keys.PLAYBACK_SPEED] = speed }
    }

    suspend fun setSoloAudio(path: String, durationMs: Long, peaks: List<Float>) {
        context.studioDataStore.edit {
            it[Keys.SOLO_AUDIO_PATH] = path
            it[Keys.SOLO_DURATION_MS] = durationMs.coerceAtLeast(1_000L)
            it[Keys.SOLO_PEAKS] = WaveformUtils.serializePeaks(peaks)
        }
    }

    suspend fun setHasCompletedTutorial(completed: Boolean) {
        context.studioDataStore.edit {
            it[Keys.HAS_COMPLETED_TUTORIAL] = completed
        }
    }

    suspend fun saveCreatorProfile(info: CreatorProfileInfo) {
        context.studioDataStore.edit {
            if (info.displayName.isNotBlank()) it[Keys.CREATOR_DISPLAY_NAME] = info.displayName
            if (info.bio.isNotBlank()) it[Keys.CREATOR_BIO] = info.bio
            if (!info.localAvatarPath.isNullOrBlank()) it[Keys.CREATOR_AVATAR_PATH] = info.localAvatarPath
            it[Keys.CREATOR_LAST_SYNCED_MS] = info.lastSyncedMs
        }
    }
}
