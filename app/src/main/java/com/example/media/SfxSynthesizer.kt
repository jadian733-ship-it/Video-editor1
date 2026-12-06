package com.example.media

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class SfxPreset(
    val displayName: String,
    val durationMs: Long,
    val badge: String,
) {
    SUB_IMPACT("Sub Bass Drop", 900L, "BASS"),
    WHOOSH_RISER("Anime Whoosh Riser", 1_100L, "RISER"),
    GLITCH_ZAP("Cyber Glitch Zap", 480L, "GLITCH"),
    AMV_SNARE("AMV Punch Snare", 380L, "HIT"),
    CRYSTAL_CHIME("Crystal Flash Chime", 750L, "CHIME"),
}

object SfxSynthesizer {

    private const val SAMPLE_RATE = 44_100

    suspend fun generateWav(
        context: Context,
        projectId: String,
        preset: SfxPreset,
    ): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "sfx/$projectId").apply { mkdirs() }
        val file = File(dir, "sfx_${preset.name.lowercase()}_${System.currentTimeMillis()}.wav")
        val pcm = synthesizePcmSamples(preset)
        writeWavFile(file, pcm, SAMPLE_RATE, channels = 1)
        Uri.fromFile(file)
    }

    fun synthesizePcmSamples(preset: SfxPreset): ShortArray {
        val sampleCount = ((SAMPLE_RATE * preset.durationMs) / 1000L).toInt().coerceAtLeast(1000)
        val out = ShortArray(sampleCount)
        val rng = Random(preset.ordinal * 997 + 42)

        for (i in 0 until sampleCount) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / sampleCount
            val env = when (preset) {
                SfxPreset.SUB_IMPACT -> exp(-progress * 3.8)
                SfxPreset.WHOOSH_RISER -> (progress * progress) * (1.0 - (progress - 0.92).coerceAtLeast(0.0) * 12.5).coerceIn(0.0, 1.0)
                SfxPreset.GLITCH_ZAP -> exp(-progress * 5.0)
                SfxPreset.AMV_SNARE -> exp(-progress * 8.5)
                SfxPreset.CRYSTAL_CHIME -> exp(-progress * 4.2) * (1.0 - exp(-t * 160.0))
            }

            val rawSample = when (preset) {
                SfxPreset.SUB_IMPACT -> {
                    val freq = 140.0 * exp(-progress * 2.4) + 34.0
                    val sub = sin(2.0 * PI * freq * t)
                    val punch = sin(2.0 * PI * 90.0 * t) * exp(-progress * 18.0) * 0.4
                    (sub * 0.8 + punch) * env
                }
                SfxPreset.WHOOSH_RISER -> {
                    val noise = (rng.nextDouble() * 2.0 - 1.0) * 0.45
                    val sweepFreq = 180.0 + (progress * progress) * 1400.0
                    val tone = sin(2.0 * PI * sweepFreq * t) * 0.55
                    (noise + tone) * env
                }
                SfxPreset.GLITCH_ZAP -> {
                    val step = (progress * 16).toInt()
                    val freq = if (step % 2 == 0) 920.0 else 310.0
                    val sq = if (sin(2.0 * PI * freq * t) >= 0.0) 0.7 else -0.7
                    val crackle = if (rng.nextDouble() > 0.85) (rng.nextDouble() * 2.0 - 1.0) * 0.5 else 0.0
                    (sq * 0.7 + crackle) * env
                }
                SfxPreset.AMV_SNARE -> {
                    val body = sin(2.0 * PI * (210.0 - progress * 90.0) * t) * exp(-progress * 14.0)
                    val snap = (rng.nextDouble() * 2.0 - 1.0) * exp(-progress * 6.0)
                    (body * 0.55 + snap * 0.65)
                }
                SfxPreset.CRYSTAL_CHIME -> {
                    val f1 = sin(2.0 * PI * 880.0 * t) * 0.45
                    val f2 = sin(2.0 * PI * 1318.5 * t) * 0.35
                    val f3 = sin(2.0 * PI * 1760.0 * t) * 0.25
                    (f1 + f2 + f3) * env
                }
            }

            out[i] = (rawSample.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun writeWavFile(file: File, samples: ShortArray, sampleRate: Int, channels: Int) {
        val byteDataLen = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + byteDataLen)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1) // PCM
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(sampleRate * channels * 2)
            putShort((channels * 2).toShort())
            putShort(16)
            put("data".toByteArray())
            putInt(byteDataLen)
        }
        FileOutputStream(file).use { out ->
            out.write(header.array())
            val pcmBuf = ByteBuffer.allocate(byteDataLen).order(ByteOrder.LITTLE_ENDIAN)
            samples.forEach { pcmBuf.putShort(it) }
            out.write(pcmBuf.array())
        }
    }
}
