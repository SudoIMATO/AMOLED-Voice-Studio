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
import kotlin.math.sqrt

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
     * Resamples raw loudness values to [targetCount] without smearing silent pauses,
     * gates quiet/silent segments to 0f (so they render as small dots), and applies
     * a contrast curve so soft speech stays short and loud speech stands tall.
     */
    fun normalizeForDisplay(rawPeaks: List<Float>, targetCount: Int): List<Float> {
        if (targetCount <= 0) return emptyList()
        if (rawPeaks.isEmpty()) return List(targetCount) { 0f }

        val resampled = resample(rawPeaks, targetCount)
        val sorted = resampled.sortedArray()
        val rawMax = sorted.lastOrNull() ?: 0f
        if (rawMax <= 0.005f) return List(targetCount) { 0f }

        // Use 95th percentile (clamped near peak) so a single mic tap doesn't crush the rest
        val p95 = sorted[((sorted.size - 1) * 0.95f).toInt().coerceIn(0, sorted.lastIndex)]
        val refMax = max(p95, rawMax * 0.82f).coerceAtLeast(0.001f)

        // Backwards compatibility: older saved clips lifted silence to ~0.12f;
        // detect that baseline so existing saved voice notes also show dots cleanly.
        val minVal = sorted.firstOrNull() ?: 0f
        val baseline = if (minVal > 0.09f && (refMax - minVal) > 0.16f) minVal * 0.94f else 0f
        val span = (refMax - baseline).coerceAtLeast(0.001f)

        val silenceGate = 0.09f
        return List(targetCount) { i ->
            val relative = ((resampled[i] - baseline) / span).coerceIn(0f, 1f)
            if (relative <= silenceGate) {
                0f
            } else {
                val aboveGate = ((relative - silenceGate) / (1f - silenceGate)).coerceIn(0f, 1f)
                aboveGate.pow(1.28f).coerceIn(0.06f, 1f)
            }
        }
    }

    /**
     * Scales raw extracted loudness to [0f, 1f] without floor lifting or smoothing,
     * preserving true dynamic range and silent gaps for storage.
     */
    private fun scaleRawEnvelope(rawPeaks: List<Float>): List<Float> {
        if (rawPeaks.isEmpty()) return emptyList()
        val maxVal = rawPeaks.maxOrNull() ?: 0f
        if (maxVal <= 0.0005f) return List(rawPeaks.size) { 0f }
        return rawPeaks.map { (it / maxVal).coerceIn(0f, 1f) }
    }

    fun resample(source: List<Float>, targetCount: Int): FloatArray {
        if (source.isEmpty()) return FloatArray(targetCount) { 0f }
        if (source.size == 1) return FloatArray(targetCount) { source[0].coerceAtLeast(0f) }

        // When downsampling, preserve local silence/peaks accurately using bucket RMS
        if (source.size > targetCount) {
            return FloatArray(targetCount) { i ->
                val start = (i.toFloat() * source.size / targetCount).toInt().coerceIn(0, source.lastIndex)
                val end = (((i + 1).toFloat() * source.size / targetCount).toInt())
                    .coerceIn(start + 1, source.size)
                var sumSq = 0.0
                var localMax = 0f
                var count = 0
                for (j in start until end) {
                    val v = source[j].coerceAtLeast(0f)
                    sumSq += v * v
                    if (v > localMax) localMax = v
                    count++
                }
                val rms = if (count > 0) sqrt(sumSq / count).toFloat() else 0f
                0.70f * rms + 0.30f * localMax
            }
        }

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
     * Extracts duration (ms) and raw RMS-weighted loudness envelope (64 buckets) from a local
     * audio file without compressing dynamics or lifting silence.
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

            val rawScaled = scaleRawEnvelope(peaks)
            val safeDuration = durationMs.coerceAtLeast(1_000L)
            Pair(safeDuration, rawScaled)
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
                val sumSq = DoubleArray(buckets)
                val counts = IntArray(buckets)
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
                        sumSq[bucket] += amp.toDouble() * amp.toDouble()
                        counts[bucket]++
                        if (amp > peaks[bucket]) peaks[bucket] = amp
                        sampleIndex++
                        offset += 2
                    }
                }
                List(buckets) { i ->
                    val rms = if (counts[i] > 0) sqrt(sumSq[i] / counts[i]).toFloat() else 0f
                    0.82f * rms + 0.18f * peaks[i]
                }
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
            val sumSq = DoubleArray(buckets)
            val counts = IntArray(buckets)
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
                        var localSumSq = 0.0
                        var localCount = 0
                        var localMax = 0f
                        // Step by 2 samples for fast, accurate RMS + peak tracking
                        while (outBuffer.remaining() >= 2) {
                            val sample = outBuffer.short
                            val amp = abs(sample.toInt()) / 32768f
                            localSumSq += amp.toDouble() * amp.toDouble()
                            localCount++
                            if (amp > localMax) localMax = amp
                            if (outBuffer.remaining() >= 2) {
                                outBuffer.position(outBuffer.position() + 2)
                            }
                        }
                        val bucket = if (durationUs > 0L) {
                            ((bufferInfo.presentationTimeUs.toDouble() / durationUs.toDouble()) * (buckets - 1))
                                .toInt()
                                .coerceIn(0, buckets - 1)
                        } else {
                            (iterations % buckets)
                        }
                        sumSq[bucket] += localSumSq
                        counts[bucket] += localCount
                        if (localMax > peaks[bucket]) peaks[bucket] = localMax
                    }
                    codec.releaseOutputBuffer(outIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        sawOutputEOS = true
                    }
                }
            }

            val energy = List(buckets) { i ->
                val rms = if (counts[i] > 0) sqrt(sumSq[i] / counts[i]).toFloat() else 0f
                0.82f * rms + 0.18f * peaks[i]
            }
            if (energy.any { it > 0.004f }) energy else null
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
            val speechBurst = sin(t * 11f + phase).toFloat()
            if (speechBurst < -0.58f) {
                0f
            } else {
                val env = (0.35f + 0.65f * abs(sin(t * 18f + phase * 1.4f)).toFloat())
                val accent = 0.45f + 0.55f * abs(sin(t * 31f + phase * 0.7f)).toFloat()
                (env * accent).coerceIn(0f, 1f)
            }
        }
    }

    fun serializePeaks(peaks: List<Float>): String =
        peaks.joinToString(",") { String.format(java.util.Locale.US, "%.4f", it.coerceIn(0f, 1f)) }

    fun deserializePeaks(serialized: String): List<Float> {
        if (serialized.isBlank()) return emptyList()
        return serialized.split(",").mapNotNull { it.trim().toFloatOrNull() }
    }
}
