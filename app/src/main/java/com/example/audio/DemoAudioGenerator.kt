package com.example.audio

import android.content.Context
import android.net.Uri
import com.example.data.DemoTracks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Generates warm, musical ambient PCM WAV tracks on first launch so the 3 built-in demo tracks
 * play real audio through AndroidX Media3 ExoPlayer with accurate seeking and lyric syncing.
 */
object DemoAudioGenerator {

    private const val SAMPLE_RATE = 22050
    private const val CHANNELS = 1
    private const val BITS_PER_SAMPLE = 16
    private const val VERSION_TAG = "v2"

    private data class SynthSpec(
        val fileName: String,
        val durationSec: Int,
        val bpm: Double,
        val chordsHz: List<DoubleArray>,
        val bassHz: DoubleArray,
        val arpeggioHz: DoubleArray,
        val shimmerRatio: Double
    )

    private val specs = mapOf(
        DemoTracks.URI_MIDNIGHT to SynthSpec(
            fileName = "demo_midnight_$VERSION_TAG.wav",
            durationSec = 64,
            bpm = 96.0,
            chordsHz = listOf(
                doubleArrayOf(293.66, 349.23, 440.00, 523.25), // Dm7
                doubleArrayOf(233.08, 293.66, 349.23, 440.00), // Bbmaj7
                doubleArrayOf(196.00, 293.66, 349.23, 466.16), // Gm7
                doubleArrayOf(220.00, 293.66, 329.63, 440.00)  // A7sus4
            ),
            bassHz = doubleArrayOf(73.42, 58.27, 49.00, 55.00),
            arpeggioHz = doubleArrayOf(587.33, 698.46, 880.00, 659.25, 523.25, 698.46, 783.99, 659.25),
            shimmerRatio = 2.003
        ),
        DemoTracks.URI_SOLSTICE to SynthSpec(
            fileName = "demo_solstice_$VERSION_TAG.wav",
            durationSec = 68,
            bpm = 88.0,
            chordsHz = listOf(
                doubleArrayOf(174.61, 220.00, 261.63, 329.63), // Fmaj7
                doubleArrayOf(146.83, 220.00, 261.63, 329.63), // Dm9
                doubleArrayOf(233.08, 293.66, 349.23, 440.00), // Bbmaj7
                doubleArrayOf(261.63, 329.63, 392.00, 466.16)  // C7
            ),
            bassHz = doubleArrayOf(87.31, 73.42, 58.27, 65.41),
            arpeggioHz = doubleArrayOf(523.25, 659.25, 587.33, 440.00, 523.25, 698.46, 659.25, 587.33),
            shimmerRatio = 1.5
        ),
        DemoTracks.URI_AURORA to SynthSpec(
            fileName = "demo_aurora_$VERSION_TAG.wav",
            durationSec = 66,
            bpm = 82.0,
            chordsHz = listOf(
                doubleArrayOf(164.81, 246.94, 293.66, 369.99), // Em9
                doubleArrayOf(130.81, 196.00, 246.94, 329.63), // Cmaj7
                doubleArrayOf(196.00, 246.94, 293.66, 369.99), // Gmaj7
                doubleArrayOf(146.83, 220.00, 293.66, 369.99)  // Dmaj
            ),
            bassHz = doubleArrayOf(82.41, 65.41, 49.00, 73.42),
            arpeggioHz = doubleArrayOf(493.88, 587.33, 739.99, 659.25, 493.88, 659.25, 783.99, 587.33),
            shimmerRatio = 2.001
        )
    )

    suspend fun resolvePlayableUri(context: Context, audioUri: String): Uri = withContext(Dispatchers.IO) {
        val spec = specs[audioUri] ?: return@withContext Uri.parse(audioUri)
        val dir = File(context.cacheDir, "sonora_demo_audio").apply { mkdirs() }
        val file = File(dir, spec.fileName)
        if (!file.exists() || file.length() < 4096L) {
            synthesizeWav(file, spec)
        }
        Uri.fromFile(file)
    }

    suspend fun prewarmAll(context: Context) = withContext(Dispatchers.IO) {
        specs.keys.forEach { key ->
            resolvePlayableUri(context, key)
        }
    }

    private fun synthesizeWav(targetFile: File, spec: SynthSpec) {
        val totalSamples = SAMPLE_RATE * spec.durationSec
        val dataSize = totalSamples * CHANNELS * (BITS_PER_SAMPLE / 8)
        val beatDuration = 60.0 / spec.bpm
        val barDuration = beatDuration * 4.0
        val twoPi = 2.0 * PI

        val tmpFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
        BufferedOutputStream(FileOutputStream(tmpFile), 32_768).use { out ->
            writeWavHeader(out, dataSize, SAMPLE_RATE, CHANNELS, BITS_PER_SAMPLE)

            val pcmChunk = ByteArray(4096)
            var chunkPos = 0

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val barIndex = (t / barDuration).toInt() % spec.chordsHz.size
                val barProgress = (t % barDuration) / barDuration
                val beatProgress = (t % beatDuration) / beatDuration

                // Smooth chord pad envelope
                val chordEnv = sin(PI * barProgress).coerceIn(0.18, 1.0)
                val chord = spec.chordsHz[barIndex]
                var padSample = 0.0
                for (n in chord.indices) {
                    val freq = chord[n]
                    val detune = 1.0 + (n - 1.5) * 0.0018
                    padSample += sin(twoPi * freq * t) * 0.65 +
                        sin(twoPi * freq * detune * t) * 0.35
                }
                padSample = (padSample / chord.size) * chordEnv * 0.36

                // Warm sub bass with gentle sidechain-like swell
                val bassFreq = spec.bassHz[barIndex]
                val bassEnv = (0.45 + 0.55 * sin(PI * beatProgress)) * (1.0 - 0.12 * barProgress)
                val bassSample = (sin(twoPi * bassFreq * t) * 0.8 + sin(twoPi * bassFreq * 2.0 * t) * 0.2) * bassEnv * 0.30

                // Soft Rhodes/bell melodic arpeggio every half-beat
                val stepDuration = beatDuration * 0.5
                val stepIndex = (t / stepDuration).toInt() % spec.arpeggioHz.size
                val stepLocalT = t % stepDuration
                val arpFreq = spec.arpeggioHz[stepIndex]
                val arpEnv = exp(-stepLocalT * 6.5) * (1.0 - exp(-stepLocalT * 140.0))
                val arpSample = (
                    sin(twoPi * arpFreq * t) * 0.72 +
                        sin(twoPi * arpFreq * spec.shimmerRatio * t) * 0.28
                    ) * arpEnv * 0.22

                // Subtle warm low pulse on beats 1 and 3
                val kickLocalT = t % (beatDuration * 2.0)
                val kickEnv = exp(-kickLocalT * 18.0)
                val kickFreq = 52.0 + 75.0 * exp(-kickLocalT * 28.0)
                val kickSample = sin(twoPi * kickFreq * kickLocalT) * kickEnv * 0.14

                // Fade in / fade out
                val globalFadeIn = (t / 1.8).coerceIn(0.0, 1.0)
                val globalFadeOut = ((spec.durationSec - t) / 2.5).coerceIn(0.0, 1.0)
                val mix = (padSample + bassSample + arpSample + kickSample) * globalFadeIn * globalFadeOut

                val clamped = mix.coerceIn(-0.95, 0.95)
                val pcm16 = (clamped * 32767.0).toInt().toShort()
                pcmChunk[chunkPos++] = (pcm16.toInt() and 0xFF).toByte()
                pcmChunk[chunkPos++] = ((pcm16.toInt() shr 8) and 0xFF).toByte()

                if (chunkPos == pcmChunk.size) {
                    out.write(pcmChunk, 0, chunkPos)
                    chunkPos = 0
                }
            }
            if (chunkPos > 0) {
                out.write(pcmChunk, 0, chunkPos)
            }
        }
        tmpFile.renameTo(targetFile)
    }

    private fun writeWavHeader(
        out: BufferedOutputStream,
        dataSize: Int,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ) {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val chunkSize = 36 + dataSize

        fun writeIntLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
            out.write((v shr 16) and 0xFF)
            out.write((v shr 24) and 0xFF)
        }

        fun writeShortLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
        }

        out.write("RIFF".toByteArray())
        writeIntLE(chunkSize)
        out.write("WAVE".toByteArray())
        out.write("fmt ".toByteArray())
        writeIntLE(16) // PCM chunk size
        writeShortLE(1) // PCM format
        writeShortLE(channels)
        writeIntLE(sampleRate)
        writeIntLE(byteRate)
        writeShortLE(blockAlign)
        writeShortLE(bitsPerSample)
        out.write("data".toByteArray())
        writeIntLE(dataSize)
    }
}
