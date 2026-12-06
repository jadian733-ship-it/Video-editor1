package com.example.media

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.core.model.AudioMixConfig
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.pow

@OptIn(UnstableApi::class)
class KairoDspAudioProcessor(
    private val mixConfig: AudioMixConfig,
    private val clipDurationMs: Long,
) : BaseAudioProcessor() {

    private var sampleRateHz: Int = 44_100
    private var channelCount: Int = 2
    private var processedFrames: Long = 0L

    // Simple 1-pole state variables per channel for low-shelf & high-shelf EQ
    private var lowStateL = 0f
    private var lowStateR = 0f
    private var highPrevInL = 0f
    private var highPrevInR = 0f

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        sampleRateHz = inputAudioFormat.sampleRate.coerceAtLeast(8_000)
        channelCount = inputAudioFormat.channelCount.coerceIn(1, 2)
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        val totalFrames = ((clipDurationMs / 1000.0) * sampleRateHz).toLong().coerceAtLeast(1L)
        val fadeInFrames = ((mixConfig.fadeInMs / 1000.0) * sampleRateHz).toLong()
        val fadeOutFrames = ((mixConfig.fadeOutMs / 1000.0) * sampleRateHz).toLong()
        val duckGain = if (mixConfig.duckingTargetTrackId != null) {
            10.0.pow(mixConfig.duckingAttenuationDb / 20.0).toFloat()
        } else {
            1f
        }
        val lowGain = dbToLinear(mixConfig.eq60HzDb * 0.5f + mixConfig.eq250HzDb * 0.5f) - 1f
        val midGain = dbToLinear(mixConfig.eq1kHzDb)
        val highGain = dbToLinear(mixConfig.eq4kHzDb * 0.5f + mixConfig.eq12kHzDb * 0.5f) - 1f

        val panL = (1f - mixConfig.pan).coerceIn(0f, 1.5f)
        val panR = (1f + mixConfig.pan).coerceIn(0f, 1.5f)
        val masterGain = if (mixConfig.muted) 0f else mixConfig.volume * duckGain

        while (inputBuffer.remaining() >= channelCount * 2) {
            val fadeEnv = computeFadeEnvelope(processedFrames, totalFrames, fadeInFrames, fadeOutFrames)
            val gain = masterGain * fadeEnv

            if (channelCount == 1) {
                val sample = inputBuffer.short / 32768f
                val gated = if (abs(sample) < mixConfig.noiseGateThreshold) sample * 0.15f else sample
                lowStateL += 0.08f * (gated - lowStateL)
                val high = gated - highPrevInL
                highPrevInL = gated
                val eq = gated * midGain + lowStateL * lowGain + high * highGain
                val out = (eq * gain * 32767f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                outputBuffer.putShort(out)
            } else {
                val sL = inputBuffer.short / 32768f
                val sR = inputBuffer.short / 32768f
                val gL = if (abs(sL) < mixConfig.noiseGateThreshold) sL * 0.15f else sL
                val gR = if (abs(sR) < mixConfig.noiseGateThreshold) sR * 0.15f else sR

                lowStateL += 0.08f * (gL - lowStateL)
                lowStateR += 0.08f * (gR - lowStateR)
                val highL = gL - highPrevInL
                val highR = gR - highPrevInR
                highPrevInL = gL
                highPrevInR = gR

                val eqL = gL * midGain + lowStateL * lowGain + highL * highGain
                val eqR = gR * midGain + lowStateR * lowGain + highR * highGain

                val outL = (eqL * gain * panL * 32767f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                val outR = (eqR * gain * panR * 32767f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                outputBuffer.putShort(outL)
                outputBuffer.putShort(outR)
            }
            processedFrames++
        }
        inputBuffer.position(inputBuffer.limit())
        outputBuffer.flip()
    }

    override fun onFlush() {
        processedFrames = 0L
        lowStateL = 0f
        lowStateR = 0f
        highPrevInL = 0f
        highPrevInR = 0f
    }

    private fun computeFadeEnvelope(frame: Long, total: Long, fadeIn: Long, fadeOut: Long): Float {
        var env = 1f
        if (fadeIn > 0 && frame < fadeIn) {
            env *= (frame.toFloat() / fadeIn.toFloat()).coerceIn(0f, 1f)
        }
        val rem = total - frame
        if (fadeOut > 0 && rem < fadeOut) {
            env *= (rem.toFloat() / fadeOut.toFloat()).coerceIn(0f, 1f)
        }
        return env
    }

    private fun dbToLinear(db: Float): Float = 10.0.pow(db / 20.0).toFloat()
}
