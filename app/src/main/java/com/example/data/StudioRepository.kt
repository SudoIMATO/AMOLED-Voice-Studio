package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.audio.DemoAudioGenerator
import com.example.audio.WaveformUtils
import com.example.model.AvatarPreset
import com.example.model.CanvasMode
import com.example.model.MessageType
import com.example.model.PillStylePreset
import com.example.model.SpeakerProfile
import com.example.model.SpeakerSide
import com.example.model.StudioMessage
import com.example.model.StudioSettings
import com.example.model.TimerDisplay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class StudioRepository(
    private val context: Context,
    private val dao: StudioDao,
    private val prefs: StudioPreferences,
) {
    val settingsFlow: Flow<StudioSettings> = prefs.settingsFlow
    val hasCompletedTutorialFlow: Flow<Boolean> = prefs.hasCompletedTutorialFlow

    val messagesFlow: Flow<List<StudioMessage>> = dao.observeMessages().map { list ->
        list.map { it.toDomain() }
    }

    val profilesFlow: Flow<Map<SpeakerSide, SpeakerProfile>> = dao.observeProfiles().map { list ->
        val map = list.associate { it.toDomain() }.toMutableMap()
        if (!map.containsKey(SpeakerSide.A)) {
            map[SpeakerSide.A] = defaultProfileA()
        }
        if (!map.containsKey(SpeakerSide.B)) {
            map[SpeakerSide.B] = defaultProfileB()
        }
        map
    }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        val demoFile = DemoAudioGenerator.ensureDemoAudioFile(context)
        val demoPeaks = DemoAudioGenerator.demoContourPeaks()
        val demoPeaksSerialized = WaveformUtils.serializePeaks(demoPeaks)

        if (dao.getProfileCount() == 0) {
            dao.upsertProfiles(
                listOf(
                    defaultProfileA().toEntity(),
                    defaultProfileB().toEntity(),
                ),
            )
        }

        if (dao.getMessageCount() == 0) {
            dao.insertMessages(
                listOf(
                    StudioMessageEntity(
                        orderIndex = 0,
                        type = MessageType.TIMESTAMP.name,
                        speaker = SpeakerSide.A.name,
                        text = "NOV 20, 12:28 PM",
                        reaction = null,
                        audioPath = null,
                        durationMs = 0L,
                        peaksSerialized = "",
                    ),
                    StudioMessageEntity(
                        orderIndex = 1,
                        type = MessageType.TEXT.name,
                        speaker = SpeakerSide.A.name,
                        text = "did you listen to the rough cut yet?",
                        reaction = null,
                        audioPath = null,
                        durationMs = 0L,
                        peaksSerialized = "",
                    ),
                    StudioMessageEntity(
                        orderIndex = 2,
                        type = MessageType.VOICE_NOTE.name,
                        speaker = SpeakerSide.A.name,
                        text = "",
                        reaction = "💗",
                        audioPath = demoFile.absolutePath,
                        durationMs = DemoAudioGenerator.DEMO_DURATION_MS,
                        peaksSerialized = demoPeaksSerialized,
                    ),
                    StudioMessageEntity(
                        orderIndex = 3,
                        type = MessageType.TEXT.name,
                        speaker = SpeakerSide.B.name,
                        text = "just played it twice. keep that pause right before the chorus.",
                        reaction = null,
                        audioPath = null,
                        durationMs = 0L,
                        peaksSerialized = "",
                    ),
                ),
            )
        }

        // Always keep solo cover seeded if empty
        prefs.setSoloAudioIfMissing(demoFile.absolutePath, DemoAudioGenerator.DEMO_DURATION_MS, demoPeaks)
    }

    private suspend fun StudioPreferences.setSoloAudioIfMissing(
        path: String,
        durationMs: Long,
        peaks: List<Float>,
    ) {
        // Only write once when soloAudioPath is empty (avoid overwriting user's solo selection)
        val current = currentSoloPath()
        if (current.isBlank() || !File(current).exists()) {
            setSoloAudio(path, durationMs, peaks)
        }
    }

    private suspend fun currentSoloPath(): String {
        return settingsFlow.map { it.soloAudioPath }.firstOrNull() ?: ""
    }

    suspend fun getDemoAudio(): Triple<String, Long, List<Float>> = withContext(Dispatchers.IO) {
        val file = DemoAudioGenerator.ensureDemoAudioFile(context)
        Triple(file.absolutePath, DemoAudioGenerator.DEMO_DURATION_MS, DemoAudioGenerator.demoContourPeaks())
    }

    suspend fun copyAudioFromUri(uri: Uri): Result<Triple<String, Long, List<Float>>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val extension = guessExtension(uri) ?: "m4a"
                val dir = File(context.filesDir, "audio").apply { mkdirs() }
                val dest = File(dir, "imp_${System.currentTimeMillis()}.$extension")

                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output ->
                        input.copyTo(output)
                    }
                } ?: error("Unable to open selected file")

                if (!dest.exists() || dest.length() < 64L) {
                    dest.delete()
                    error("Empty audio file")
                }

                val (durationMs, peaks) = WaveformUtils.analyzeAudioFile(dest, buckets = 64)
                Triple(dest.absolutePath, durationMs, peaks)
            }
        }

    suspend fun copyAvatarFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "avatars").apply { mkdirs() }
            val dest = File(dir, "avatar_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Unable to open image")
            dest.absolutePath
        }
    }

    suspend fun copyChatImageFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "photos").apply { mkdirs() }
            val ext = guessImageExtension(uri) ?: "jpg"
            val dest = File(dir, "photo_${System.currentTimeMillis()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Unable to open photo")
            if (!dest.exists() || dest.length() < 64L) {
                dest.delete()
                error("Empty photo file")
            }
            dest.absolutePath
        }
    }

    private fun guessImageExtension(uri: Uri): String? {
        val cursor = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        val name = cursor?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
        val fromName = name?.substringAfterLast('.', missingDelimiterValue = "")?.lowercase()
        if (fromName in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "bmp")) {
            return if (fromName == "jpeg") "jpg" else fromName
        }

        return when (context.contentResolver.getType(uri)?.lowercase()) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            "image/heic" -> "heic"
            "image/heif" -> "heif"
            "image/bmp", "image/x-ms-bmp" -> "bmp"
            "image/jpeg", "image/jpg" -> "jpg"
            else -> null
        }
    }

    private fun guessExtension(uri: Uri): String? {
        val cursor = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        val name = cursor?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
        val fromName = name?.substringAfterLast('.', missingDelimiterValue = "")?.lowercase()
        if (fromName in setOf("mp3", "wav", "m4a", "ogg", "aac", "flac")) return fromName

        return when (context.contentResolver.getType(uri)?.lowercase()) {
            "audio/mpeg" -> "mp3"
            "audio/wav", "audio/x-wav" -> "wav"
            "audio/mp4", "audio/m4a", "audio/x-m4a", "audio/aac" -> "m4a"
            "audio/ogg", "application/ogg" -> "ogg"
            else -> null
        }
    }

    suspend fun addTextMessage(speaker: SpeakerSide, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val nextOrder = (dao.getMaxOrderIndex() ?: -1) + 1
        dao.insertMessage(
            StudioMessageEntity(
                orderIndex = nextOrder,
                type = MessageType.TEXT.name,
                speaker = speaker.name,
                text = trimmed,
                reaction = null,
                audioPath = null,
                durationMs = 0L,
                peaksSerialized = "",
            ),
        )
    }

    suspend fun addTimestamp(label: String) {
        val trimmed = label.trim().uppercase()
        if (trimmed.isEmpty()) return
        val nextOrder = (dao.getMaxOrderIndex() ?: -1) + 1
        dao.insertMessage(
            StudioMessageEntity(
                orderIndex = nextOrder,
                type = MessageType.TIMESTAMP.name,
                speaker = SpeakerSide.A.name,
                text = trimmed,
                reaction = null,
                audioPath = null,
                durationMs = 0L,
                peaksSerialized = "",
            ),
        )
    }

    suspend fun addVoiceNote(
        speaker: SpeakerSide,
        audioPath: String,
        durationMs: Long,
        peaks: List<Float>,
    ) {
        val nextOrder = (dao.getMaxOrderIndex() ?: -1) + 1
        dao.insertMessage(
            StudioMessageEntity(
                orderIndex = nextOrder,
                type = MessageType.VOICE_NOTE.name,
                speaker = speaker.name,
                text = "",
                reaction = null,
                audioPath = audioPath,
                durationMs = durationMs.coerceAtLeast(1_000L),
                peaksSerialized = WaveformUtils.serializePeaks(peaks),
            ),
        )
    }

    suspend fun addImageMessage(
        speaker: SpeakerSide,
        imagePath: String,
    ) {
        val nextOrder = (dao.getMaxOrderIndex() ?: -1) + 1
        dao.insertMessage(
            StudioMessageEntity(
                orderIndex = nextOrder,
                type = MessageType.IMAGE.name,
                speaker = speaker.name,
                text = "",
                reaction = null,
                // Stored in audioPath column to preserve Room v1 schema compatibility
                audioPath = imagePath,
                durationMs = 0L,
                peaksSerialized = "",
            ),
        )
    }

    suspend fun updateMessageText(id: Long, newText: String, isTimestamp: Boolean) {
        val cleaned = if (isTimestamp) newText.trim().uppercase() else newText.trim()
        if (cleaned.isNotEmpty()) {
            dao.updateMessageText(id, cleaned)
        }
    }

    suspend fun updateMessageReaction(id: Long, reaction: String?) {
        dao.updateMessageReaction(id, reaction)
    }

    suspend fun moveMessage(id: Long, delta: Int) {
        val snapshot = dao.getMessagesSnapshot()
        val idx = snapshot.indexOfFirst { it.id == id }
        val targetIdx = idx + delta
        if (idx < 0 || targetIdx !in snapshot.indices) return
        val current = snapshot[idx]
        val other = snapshot[targetIdx]
        val firstOrder = other.orderIndex
        val secondOrder = if (current.orderIndex == other.orderIndex) {
            if (delta < 0) firstOrder + 1 else firstOrder - 1
        } else {
            current.orderIndex
        }
        dao.swapMessageOrders(current.id, firstOrder, other.id, secondOrder)
    }

    suspend fun deleteMessage(id: Long) {
        dao.deleteMessageById(id)
    }

    suspend fun saveProfile(profile: SpeakerProfile) {
        dao.upsertProfile(profile.toEntity())
    }

    suspend fun setCanvasMode(mode: CanvasMode) = prefs.setCanvasMode(mode)
    suspend fun setPillWidthFraction(fraction: Float) = prefs.setPillWidthFraction(fraction)
    suspend fun setEdgeWidthDp(widthDp: Float) = prefs.setEdgeWidthDp(widthDp)
    suspend fun setEdgeColor(argb: Int) = prefs.setEdgeColor(argb)
    suspend fun setFillColor(argb: Int) = prefs.setFillColor(argb)
    suspend fun applyPreset(preset: PillStylePreset) = prefs.applyPreset(preset)
    suspend fun setAmoledTextBubbles(enabled: Boolean) = prefs.setAmoledTextBubbles(enabled)
    suspend fun setShowSeenReceipt(enabled: Boolean) = prefs.setShowSeenReceipt(enabled)
    suspend fun setTimerDisplay(display: TimerDisplay) = prefs.setTimerDisplay(display)
    suspend fun setPlaybackSpeed(speed: Float) = prefs.setPlaybackSpeed(speed)
    suspend fun setSoloAudio(path: String, durationMs: Long, peaks: List<Float>) =
        prefs.setSoloAudio(path, durationMs, peaks)
    suspend fun setHasCompletedTutorial(completed: Boolean) =
        prefs.setHasCompletedTutorial(completed)

    private fun defaultProfileA() = SpeakerProfile(
        side = SpeakerSide.A,
        displayName = "maya",
        username = "@maya.wav",
        avatarPreset = AvatarPreset.ECLIPSE,
        avatarImagePath = null,
        showStoryRing = true,
        showAvatarBesideBubbles = true,
    )

    private fun defaultProfileB() = SpeakerProfile(
        side = SpeakerSide.B,
        displayName = "you",
        username = "@studio",
        avatarPreset = AvatarPreset.MONOLITH,
        avatarImagePath = null,
        showStoryRing = false,
        showAvatarBesideBubbles = false,
    )

    private fun StudioMessageEntity.toDomain(): StudioMessage = StudioMessage(
        id = id,
        orderIndex = orderIndex,
        type = runCatching { MessageType.valueOf(type) }.getOrDefault(MessageType.TEXT),
        speaker = runCatching { SpeakerSide.valueOf(speaker) }.getOrDefault(SpeakerSide.A),
        text = text,
        reaction = reaction,
        audioPath = audioPath,
        durationMs = durationMs,
        peaks = WaveformUtils.deserializePeaks(peaksSerialized),
    )

    private fun SpeakerProfileEntity.toDomain(): Pair<SpeakerSide, SpeakerProfile> {
        val speakerSide = runCatching { SpeakerSide.valueOf(side) }.getOrDefault(SpeakerSide.A)
        return speakerSide to SpeakerProfile(
            side = speakerSide,
            displayName = displayName,
            username = username,
            avatarPreset = AvatarPreset.fromId(avatarPreset),
            avatarImagePath = avatarImagePath,
            showStoryRing = showStoryRing,
            showAvatarBesideBubbles = showAvatarBesideBubbles,
        )
    }

    private fun SpeakerProfile.toEntity() = SpeakerProfileEntity(
        side = side.name,
        displayName = displayName,
        username = username,
        avatarPreset = avatarPreset.id,
        avatarImagePath = avatarImagePath,
        showStoryRing = showStoryRing,
        showAvatarBesideBubbles = showAvatarBesideBubbles,
    )
}
