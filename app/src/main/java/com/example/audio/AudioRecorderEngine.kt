package com.example.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import com.example.model.RecorderState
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
import kotlin.math.pow

/**
 * Local microphone recorder writing AAC (.m4a) into app-private storage,
 * with live scrolling amplitude polling for the preview waveform.
 */
class AudioRecorderEngine(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private val _recorderState = MutableStateFlow(RecorderState())
    val recorderState: StateFlow<RecorderState> = _recorderState.asStateFlow()

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var pollJob: Job? = null
    private var startTimeMs: Long = 0L
    private val capturedPeaks = ArrayList<Float>(512)

    fun startRecording(): Result<Unit> {
        if (_recorderState.value.isRecording) return Result.success(Unit)
        cleanupTempFile()
        capturedPeaks.clear()

        return try {
            val dir = File(context.filesDir, "audio").apply { mkdirs() }
            val file = File(dir, "rec_${System.currentTimeMillis()}.m4a")
            outputFile = file

            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mr
            startTimeMs = System.currentTimeMillis()
            _recorderState.value = RecorderState(
                isRecording = true,
                hasPendingRecording = false,
                pendingFilePath = file.absolutePath,
                elapsedMs = 0L,
                livePeaks = emptyList(),
                recordedPeaks = emptyList(),
            )
            startAmplitudePolling()
            Result.success(Unit)
        } catch (e: Exception) {
            releaseRecorderSafely()
            cleanupTempFile()
            _recorderState.value = RecorderState()
            Result.failure(e)
        }
    }

    fun stopRecording() {
        if (!_recorderState.value.isRecording) return
        stopPolling()
        val elapsed = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(1_000L)
        val file = outputFile
        try {
            recorder?.stop()
        } catch (_: Exception) {
            // Short tap stop can throw RuntimeException; handle gracefully
            cleanupTempFile()
            releaseRecorderSafely()
            _recorderState.value = RecorderState()
            return
        }
        releaseRecorderSafely()

        val validFile = file?.takeIf { it.exists() && it.length() > 128L }
        if (validFile == null) {
            _recorderState.value = RecorderState()
            return
        }

        val rawEnvelope = if (capturedPeaks.isEmpty()) {
            listOf(0f, 0.25f, 0.65f, 0.3f, 0f, 0.8f)
        } else {
            val peakMax = (capturedPeaks.maxOrNull() ?: 0f).coerceAtLeast(0.001f)
            val resampled = WaveformUtils.resample(capturedPeaks, 64)
            resampled.map { (it / peakMax).coerceIn(0f, 1f) }
        }
        val durationMs = WaveformUtils.readDurationMs(validFile).takeIf { it > 0L } ?: elapsed
        _recorderState.value = RecorderState(
            isRecording = false,
            hasPendingRecording = true,
            pendingFilePath = validFile.absolutePath,
            elapsedMs = durationMs,
            livePeaks = WaveformUtils.normalizeForDisplay(rawEnvelope, 48),
            recordedPeaks = rawEnvelope,
        )

        // Refine waveform from actual encoded audio bytes for true RMS loudness & silence dots
        scope.launch {
            val (exactDuration, exactPeaks) = WaveformUtils.analyzeAudioFile(validFile, buckets = 64)
            if (_recorderState.value.pendingFilePath == validFile.absolutePath &&
                _recorderState.value.hasPendingRecording
            ) {
                _recorderState.value = _recorderState.value.copy(
                    elapsedMs = exactDuration,
                    livePeaks = WaveformUtils.normalizeForDisplay(exactPeaks, 48),
                    recordedPeaks = exactPeaks,
                )
            }
        }
    }

    /**
     * Finalizes the pending recording (stopping first if still active)
     * and returns (filePath, durationMs, peaks).
     */
    fun consumePendingRecording(): Triple<String, Long, List<Float>>? {
        if (_recorderState.value.isRecording) {
            stopRecording()
        }
        val state = _recorderState.value
        val path = state.pendingFilePath ?: return null
        val file = File(path)
        if (!file.exists()) {
            _recorderState.value = RecorderState()
            return null
        }
        val result = Triple(
            file.absolutePath,
            state.elapsedMs.coerceAtLeast(1_000L),
            state.recordedPeaks.ifEmpty { WaveformUtils.normalizeForDisplay(state.livePeaks, 48) },
        )
        outputFile = null
        capturedPeaks.clear()
        _recorderState.value = RecorderState()
        return result
    }

    fun cancelRecording() {
        stopPolling()
        try {
            if (_recorderState.value.isRecording) {
                recorder?.stop()
            }
        } catch (_: Exception) {
        }
        releaseRecorderSafely()
        cleanupTempFile()
        capturedPeaks.clear()
        _recorderState.value = RecorderState()
    }

    private fun startAmplitudePolling() {
        stopPolling()
        pollJob = scope.launch(Dispatchers.Main.immediate) {
            while (isActive) {
                val rawAmp = try {
                    recorder?.maxAmplitude ?: 0
                } catch (_: Exception) {
                    0
                }
                val rawNorm = (rawAmp / 32767f).coerceIn(0f, 1f)
                // Gate true silence to 0f (dot), keep soft vs loud speech clearly separated
                val norm = if (rawNorm < 0.03f) {
                    0f
                } else {
                    ((rawNorm - 0.03f) / 0.97f).pow(0.85f).coerceIn(0f, 1f)
                }
                capturedPeaks.add(norm)
                val preview = if (capturedPeaks.size > 48) {
                    capturedPeaks.takeLast(48)
                } else {
                    capturedPeaks.toList()
                }
                _recorderState.value = _recorderState.value.copy(
                    elapsedMs = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(0L),
                    livePeaks = preview,
                )
                delay(45L)
            }
        }
    }

    private fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    private fun releaseRecorderSafely() {
        try {
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
    }

    private fun cleanupTempFile() {
        try {
            outputFile?.delete()
        } catch (_: Exception) {
        }
        outputFile = null
    }

    fun release() {
        stopPolling()
        releaseRecorderSafely()
    }
}
