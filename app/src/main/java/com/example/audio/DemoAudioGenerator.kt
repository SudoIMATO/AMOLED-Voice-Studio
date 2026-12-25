package com.example.audio

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Generates a click-free 20-second mono 16-bit PCM WAV at 44,100 Hz
 * using warm chord pads, 0.65s smoothstep crossfades, and soft tanh limiting.
 */
object DemoAudioGenerator {

    private const val FILE_NAME = "demo_voice_studio_20s.wav"
    private const val SAMPLE_RATE = 44_100
    private const val DURATION_SECONDS = 20
    private const val TOTAL_SAMPLES = SAMPLE_RATE * DURATION_SECONDS
    private const val CROSSFADE_SECONDS = 0.65

    // Warm neo-soul / lo-fi chord progression (4 chords × 5s each)
    private val chords = listOf(
        doubleArrayOf(174.61, 220.00, 261.63, 329.63, 392.00), // Fmaj9
        doubleArrayOf(146.83, 174.61, 220.00, 261.63, 329.63), // Dm9
        doubleArrayOf(196.00, 246.94, 293.66, 349.23, 440.00), // G9
        doubleArrayOf(130.81, 164.81, 196.00, 246.94, 293.66), // Cmaj9
    )

    suspend fun ensureDemoAudioFile(context: Context): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "audio").apply { mkdirs() }
        val file = File(dir, FILE_NAME)
        val expectedBytes = 44L + TOTAL_SAMPLES * 2L
        if (file.exists() && file.length() == expectedBytes) {
            return@withContext file
        }
        writeWarmChordPadWav(file)
        file
    }

    private fun writeWarmChordPadWav(file: File) {
        val dataByteSize = TOTAL_SAMPLES * 2
        val samplesPerChord = TOTAL_SAMPLES / chords.size
        val fadeSamples = (CROSSFADE_SECONDS * SAMPLE_RATE).toInt()
        val masterFadeInSamples = (0.45 * SAMPLE_RATE).toInt()
        val masterFadeOutSamples = (0.85 * SAMPLE_RATE).toInt()
        val twoPi = 2.0 * PI

        BufferedOutputStream(FileOutputStream(file), 65_536).use { out ->
            out.write(buildWavHeader(dataByteSize, SAMPLE_RATE, channels = 1, bitsPerSample = 16))

            val chunk = ByteArray(4096)
            var chunkPos = 0

            for (i in 0 until TOTAL_SAMPLES) {
                val t = i.toDouble() / SAMPLE_RATE.toDouble()
                val chordIdx = (i / samplesPerChord).coerceIn(0, chords.lastIndex)
                val localPos = i - chordIdx * samplesPerChord

                var sample = renderChord(chords[chordIdx], t, twoPi)

                // Smooth 0.65s smoothstep crossfade from previous chord
                if (chordIdx > 0 && localPos < fadeSamples) {
                    val x = (localPos.toDouble() / fadeSamples.toDouble()).coerceIn(0.0, 1.0)
                    val smooth = x * x * (3.0 - 2.0 * x)
                    val prevSample = renderChord(chords[chordIdx - 1], t, twoPi)
                    sample = prevSample * (1.0 - smooth) + sample * smooth
                }

                // Gentle breathing swell so the pad feels alive and musical
                val breath = 0.80 + 0.20 * sin(twoPi * 0.22 * t)
                sample *= breath

                // Master fade-in & fade-out with smoothstep
                var masterEnv = 1.0
                if (i < masterFadeInSamples) {
                    val x = i.toDouble() / masterFadeInSamples.toDouble()
                    masterEnv = x * x * (3.0 - 2.0 * x)
                } else if (i > TOTAL_SAMPLES - masterFadeOutSamples) {
                    val x = ((TOTAL_SAMPLES - i).toDouble() / masterFadeOutSamples.toDouble())
                        .coerceIn(0.0, 1.0)
                    masterEnv = x * x * (3.0 - 2.0 * x)
                }

                // Soft tanh limiting (zero clipping, zero clicks)
                val limited = tanh(sample * masterEnv * 1.15) * 0.72
                val pcm = (limited * 32767.0).toInt().coerceIn(-32768, 32767)

                chunk[chunkPos++] = (pcm and 0xFF).toByte()
                chunk[chunkPos++] = ((pcm shr 8) and 0xFF).toByte()

                if (chunkPos == chunk.size) {
                    out.write(chunk)
                    chunkPos = 0
                }
            }
            if (chunkPos > 0) {
                out.write(chunk, 0, chunkPos)
            }
        }
    }

    private fun renderChord(freqs: DoubleArray, t: Double, twoPi: Double): Double {
        var acc = 0.0
        for (idx in freqs.indices) {
            val base = freqs[idx]
            val detune = if (idx % 2 == 0) 0.9988 else 1.0012
            val slowVibrato = 1.0 + 0.0012 * sin(twoPi * (0.35 + idx * 0.07) * t)
            val fund = sin(twoPi * base * slowVibrato * t)
            val warmPair = sin(twoPi * base * detune * t + idx * 0.8) * 0.55
            val softHarmonic = sin(twoPi * base * 2.0 * t + idx * 1.3) * 0.14
            // Slightly roll off higher notes for warm analog tone
            val weight = exp(-idx * 0.22)
            acc += (fund + warmPair + softHarmonic) * weight
        }
        return acc / (freqs.size * 0.88)
    }

    private fun buildWavHeader(
        dataSize: Int,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int,
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val totalDataLen = dataSize + 36
        return ByteArray(44).also { h ->
            h[0] = 'R'.code.toByte(); h[1] = 'I'.code.toByte()
            h[2] = 'F'.code.toByte(); h[3] = 'F'.code.toByte()
            writeIntLE(h, 4, totalDataLen)
            h[8] = 'W'.code.toByte(); h[9] = 'A'.code.toByte()
            h[10] = 'V'.code.toByte(); h[11] = 'E'.code.toByte()
            h[12] = 'f'.code.toByte(); h[13] = 'm'.code.toByte()
            h[14] = 't'.code.toByte(); h[15] = ' '.code.toByte()
            writeIntLE(h, 16, 16)
            writeShortLE(h, 20, 1) // PCM
            writeShortLE(h, 22, channels)
            writeIntLE(h, 24, sampleRate)
            writeIntLE(h, 28, byteRate)
            writeShortLE(h, 32, blockAlign)
            writeShortLE(h, 34, bitsPerSample)
            h[36] = 'd'.code.toByte(); h[37] = 'a'.code.toByte()
            h[38] = 't'.code.toByte(); h[39] = 'a'.code.toByte()
            writeIntLE(h, 40, dataSize)
        }
    }

    private fun writeIntLE(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = (value and 0xFF).toByte()
        buf[offset + 1] = ((value shr 8) and 0xFF).toByte()
        buf[offset + 2] = ((value shr 16) and 0xFF).toByte()
        buf[offset + 3] = ((value shr 24) and 0xFF).toByte()
    }

    private fun writeShortLE(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = (value and 0xFF).toByte()
        buf[offset + 1] = ((value shr 8) and 0xFF).toByte()
    }

    /**
     * Multi-phrase organic vocal-contour peaks matching natural speaking cadences
     * with subtle pauses before the chorus.
     */
    fun demoContourPeaks(): List<Float> {
        val raw = listOf(
            0.18f, 0.34f, 0.56f, 0.72f, 0.48f, 0.65f, 0.88f, 0.62f,
            0.40f, 0.24f, 0.16f, 0.28f, 0.52f, 0.79f, 0.94f, 0.71f,
            0.58f, 0.84f, 0.66f, 0.44f, 0.31f, 0.19f, 0.14f, 0.13f,
            0.26f, 0.54f, 0.82f, 0.98f, 0.76f, 0.60f, 0.78f, 0.91f,
            0.69f, 0.51f, 0.74f, 0.61f, 0.42f, 0.29f, 0.22f, 0.15f,
            0.21f, 0.46f, 0.72f, 0.86f, 0.63f, 0.49f, 0.35f, 0.18f,
        )
        return WaveformUtils.normalizeForDisplay(raw, 48)
    }

    const val DEMO_DURATION_MS: Long = DURATION_SECONDS * 1000L
}
