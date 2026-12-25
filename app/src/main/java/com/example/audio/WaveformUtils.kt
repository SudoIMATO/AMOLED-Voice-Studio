package com.example.audio

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

object WaveformUtils {

    data class BarLayout(
        val barCount: Int,
        val gapPx: Float,
    )

    /**
     * Computes an exact dynamic bar count in [12, 34] for a 3.dp bar width
     * so evenly distributed gaps stay within [2.5.dp, 3.5.dp] and span the
     * full width without clipping or dead space on the right edge.
     */
    fun computeBarLayout(
        availableWidthPx: Float,
        barWidthPx: Float,
        minGapPx: Float,
        maxGapPx: Float,
        targetGapPx: Float,
        minBars: Int = 12,
        maxBars: Int = 34,
    ): BarLayout {
        if (availableWidthPx <= barWidthPx) {
            return BarLayout(barCount = minBars, gapPx = minGapPx)
        }
        val idealCount = ((availableWidthPx + targetGapPx) / (barWidthPx + targetGapPx))
            .roundToInt()
            .coerceIn(minBars, maxBars)

        // Pick a count in [minBars, maxBars] whose exact gap is inside [minGapPx, maxGapPx]
        var chosenCount = idealCount
        var bestGapDist = Float.MAX_VALUE
        for (count in minBars..maxBars) {
            val gap = (availableWidthPx - count * barWidthPx) / (count - 1).coerceAtLeast(1)
            if (gap in minGapPx..maxGapPx) {
                val dist = abs(gap - targetGapPx)
                if (dist < bestGapDist) {
                    bestGapDist = dist
                    chosenCount = count
                }
            }
        }
        val finalGap = ((availableWidthPx - chosenCount * barWidthPx) / (chosenCount - 1).coerceAtLeast(1))
            .coerceAtLeast(0f)
        return BarLayout(barCount = chosenCount, gapPx = finalGap)
    }

    /**
     * Resamples raw peaks to [targetCount], applies a 3-tap smoothing kernel
     * (0.2 * prev + 0.6 * curr + 0.2 * next), and normalizes amplitudes to
     * [0.12f, 1.0f] with a pow(0.78) curve so bars look organic and smooth.
     */
    fun normalizeForDisplay(rawPeaks: List<Float>, targetCount: Int): List<Float> {
        if (targetCount <= 0) return emptyList()
        if (rawPeaks.isEmpty()) return List(targetCount) { 0.22f }

        val resampled = resample(rawPeaks, targetCount)
        val smoothed = FloatArray(targetCount) { i ->
            val prev = resampled[(i - 1).coerceAtLeast(0)]
            val curr = resampled[i]
            val next = resampled[(i + 1).coerceAtMost(targetCount - 1)]
            0.2f * prev + 0.6f * curr + 0.2f * next
        }

        val maxVal = smoothed.maxOrNull()?.takeIf { it > 0.0001f } ?: 1f
        val minVal = smoothed.minOrNull() ?: 0f
        val span = (maxVal - minVal).takeIf { it > 0.0001f } ?: maxVal

        return List(targetCount) { i ->
            val linear = ((smoothed[i] - minVal) / span).coerceIn(0f, 1f)
            val curved = linear.pow(0.78f)
            (0.12f + curved * 0.88f).coerceIn(0.12f, 1f)
        }
    }

    fun resample(source: List<Float>, targetCount: Int): FloatArray {
        if (source.isEmpty()) return FloatArray(targetCount) { 0.2f }
        if (source.size == 1) return FloatArray(targetCount) { source[0].coerceAtLeast(0f) }

        return FloatArray(targetCount) { i ->
            val pos = i.toFloat() * (source.size - 1) / (targetCount - 1).coerceAtLeast(1)
            val left = pos.toInt().coerceIn(0, source.lastIndex)
            val right = (left + 1).coerceIn(0, source.lastIndex)
            val frac = pos - left
            val a = source[left].coerceAtLeast(0f)
            val b = source[right].coerceAtLeast(0f)
            a + (b - a) * frac
        }
    }

    /**
     * Extracts duration (ms) and normalized peak envelope (64 buckets) from a local audio file.
     * Supports WAV directly for fast exact reads and falls back to MediaExtractor/MediaCodec
     * for MP3, M4A, OGG, and other system-supported audio formats.
     */
    suspend fun analyzeAudioFile(file: File, buckets: Int = 64): Pair<Long, List<Float>> =
        withContext(Dispatchers.IO) {
            val durationMs = readDurationMs(file)
            val peaks = when {
                file.extension.equals("wav", ignoreCase = true) -> {
                    extractWavPeaks(file, buckets)
                        ?: extractCodecPeaks(file, buckets)
                }
                else -> extractCodecPeaks(file, buckets)
            } ?: generateFallbackContour(buckets, file.name.hashCode())

            val smoothed = normalizeForDisplay(peaks, buckets)
            val safeDuration = durationMs.coerceAtLeast(1_000L)
            Pair(safeDuration, smoothed)
        }

    fun readDurationMs(file: File): Long {
        if (!file.exists()) return 0L
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun extractWavPeaks(file: File, buckets: Int): List<Float>? {
        return try {
            RandomAccessFile(file, "r").use { raf ->
                if (raf.length() < 44L) return null
                val header = ByteArray(44)
                raf.readFully(header)
                val riff = String(header, 0, 4, Charsets.US_ASCII)
                val wave = String(header, 8, 4, Charsets.US_ASCII)
                if (riff != "RIFF" || wave != "WAVE") return null

                val dataBytes = raf.length() - 44L
                val totalSamples = (dataBytes / 2L).coerceAtLeast(1L)
                val samplesPerBucket = max(1L, totalSamples / buckets)
                val buffer = ByteArray(4096)
                val peaks = FloatArray(buckets)
                var sampleIndex = 0L

                while (true) {
                    val read = raf.read(buffer)
                    if (read <= 1) break
                    var offset = 0
                    while (offset + 1 < read) {
                        val lo = buffer[offset].toInt() and 0xFF
                        val hi = buffer[offset + 1].toInt()
                        val sample = (hi shl 8) or lo
                        val amp = abs(sample) / 32768f
                        val bucket = (sampleIndex / samplesPerBucket).toInt().coerceIn(0, buckets - 1)
                        if (amp > peaks[bucket]) peaks[bucket] = amp
                        sampleIndex++
                        offset += 2
                    }
                }
                peaks.toList()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractCodecPeaks(file: File, buckets: Int): List<Float>? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            extractor.setDataSource(file.absolutePath)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val trackFormat = extractor.getTrackFormat(i)
                val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = trackFormat
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) return null

            extractor.selectTrack(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(1L)
            } else {
                0L
            }

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            val peaks = FloatArray(buckets)
            var sawInputEOS = false
            var sawOutputEOS = false
            var iterations = 0
            val maxIterations = 8000 // Safety bound for very long audio files

            while (!sawOutputEOS && iterations < maxIterations) {
                iterations++
                if (!sawInputEOS) {
                    val inIndex = codec.dequeueInputBuffer(5_000L)
                    if (inIndex >= 0) {
                        val inBuffer = codec.getInputBuffer(inIndex)
                        if (inBuffer != null) {
                            val sampleSize = extractor.readSampleData(inBuffer, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(
                                    inIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                sawInputEOS = true
                            } else {
                                codec.queueInputBuffer(
                                    inIndex, 0, sampleSize, extractor.sampleTime, 0
                                )
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIndex = codec.dequeueOutputBuffer(bufferInfo, 5_000L)
                if (outIndex >= 0) {
                    val outBuffer = codec.getOutputBuffer(outIndex)
                    if (outBuffer != null && bufferInfo.size >= 2) {
                        outBuffer.position(bufferInfo.offset)
                        outBuffer.limit(bufferInfo.offset + bufferInfo.size)
                        outBuffer.order(ByteOrder.LITTLE_ENDIAN)
                        var localMax = 0f
                        // Step by 4 samples for fast peak scanning on long tracks
                        while (outBuffer.remaining() >= 2) {
                            val sample = outBuffer.short
                            val amp = abs(sample.toInt()) / 32768f
                            if (amp > localMax) localMax = amp
                            if (outBuffer.remaining() >= 6) {
                                outBuffer.position(outBuffer.position() + 6)
                            }
                        }
                        val bucket = if (durationUs > 0L) {
                            ((bufferInfo.presentationTimeUs.toDouble() / durationUs.toDouble()) * (buckets - 1))
                                .toInt()
                                .coerceIn(0, buckets - 1)
                        } else {
                            (iterations % buckets)
                        }
                        if (localMax > peaks[bucket]) peaks[bucket] = localMax
                    }
                    codec.releaseOutputBuffer(outIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        sawOutputEOS = true
                    }
                }
            }

            if (peaks.any { it > 0.005f }) peaks.toList() else null
        } catch (_: Exception) {
            null
        } finally {
            try {
                codec?.stop()
                codec?.release()
            } catch (_: Exception) {
            }
            try {
                extractor.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun generateFallbackContour(buckets: Int, seed: Int): List<Float> {
        val phase = abs(seed % 17) * 0.45f
        return List(buckets) { i ->
            val t = i.toFloat() / (buckets - 1).coerceAtLeast(1)
            val env = sin(t * Math.PI).toFloat().coerceAtLeast(0.18f)
            val mod = 0.55f + 0.45f * sin(t * 14f + phase).toFloat() * 0.5f +
                0.25f * sin(t * 29f + phase * 1.7f).toFloat()
            (env * mod).coerceIn(0.12f, 1f)
        }
    }

    fun serializePeaks(peaks: List<Float>): String =
        peaks.joinToString(",") { String.format(java.util.Locale.US, "%.4f", it.coerceIn(0f, 1f)) }

    fun deserializePeaks(serialized: String): List<Float> {
        if (serialized.isBlank()) return emptyList()
        return serialized.split(",").mapNotNull { it.trim().toFloatOrNull() }
    }
}
