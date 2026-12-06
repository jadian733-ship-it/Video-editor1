package com.example.media

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.core.model.AudioMixConfig
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.math.tanh

data class AudioLevelEstimate(
    val peakLinear: Float,
    val peakDbfs: Float,
    val approxLufs: Float,
    val isClippingRisk: Boolean,
)

object AudioAnalysisHelper {
    fun estimatePeakAndLufs(samples: List<Float>, mix: AudioMixConfig): AudioLevelEstimate {
        if (mix.muted) {
            return AudioLevelEstimate(0f, -60f, -60f, isClippingRisk = false)
        }
        val effectiveSamples = if (samples.isEmpty()) listOf(0.45f) else samples
        val rawPeak = (effectiveSamples.maxOfOrNull { abs(it) } ?: 0.45f).coerceIn(0.01f, 1f)
        val eqBoostDb = listOf(mix.eq60HzDb, mix.eq250HzDb, mix.eq1kHzDb, mix.eq4kHzDb, mix.eq12kHzDb)
            .filter { it > 0f }
            .maxOrNull() ?: 0f
        val eqScalar = 10.0.pow((eqBoostDb * 0.35) / 20.0).toFloat()
        val scaledPeak = rawPeak * mix.volume * eqScalar
        val limitedPeak = if (mix.limiterEnabled) scaledPeak.coerceAtMost(0.96f) else scaledPeak
        val peakDbfs = (20.0 * log10(limitedPeak.coerceAtLeast(0.001f).toDouble())).toFloat()
        val rms = sqrt(effectiveSamples.sumOf { (it * mix.volume).toDouble().pow(2) } / effectiveSamples.size.coerceAtLeast(1)).toFloat()
        val approxLufs = (20.0 * log10(rms.coerceAtLeast(0.001f).toDouble())).toFloat() - 0.691f
        return AudioLevelEstimate(
            peakLinear = limitedPeak,
            peakDbfs = peakDbfs,
            approxLufs = approxLufs,
            isClippingRisk = scaledPeak > 0.98f && !mix.limiterEnabled || scaledPeak > 1.25f,
        )
    }

    fun computeNormalizedGain(samples: List<Float>, targetPeak: Float = 0.89f): Float {
        if (samples.isEmpty()) return 1.0f
        val rawPeak = (samples.maxOfOrNull { abs(it) } ?: 0.5f).coerceAtLeast(0.05f)
        return (targetPeak / rawPeak).coerceIn(0.25f, 2.0f)
    }
}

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

    // Delay & reverb circular buffers (~240ms max at 48kHz)
    private val delaySize = 12_288
    private val delayBufL = FloatArray(delaySize)
    private val delayBufR = FloatArray(delaySize)
    private var delayWriteIdx = 0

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

        val echoTapOffset = ((sampleRateHz * 0.16f).toInt()).coerceIn(64, delaySize - 1)
        val revTap1 = ((sampleRateHz * 0.029f).toInt()).coerceIn(32, delaySize - 1)
        val revTap2 = ((sampleRateHz * 0.047f).toInt()).coerceIn(32, delaySize - 1)
        val revTap3 = ((sampleRateHz * 0.073f).toInt()).coerceIn(32, delaySize - 1)
        val delayAmt = mixConfig.delayMix.coerceIn(0f, 0.8f)
        val reverbAmt = mixConfig.reverbMix.coerceIn(0f, 0.8f)

        while (inputBuffer.remaining() >= channelCount * 2) {
            val fadeEnv = computeFadeEnvelope(processedFrames, totalFrames, fadeInFrames, fadeOutFrames)
            val gain = masterGain * fadeEnv

            if (channelCount == 1) {
                val sample = inputBuffer.short / 32768f
                val gated = if (abs(sample) < mixConfig.noiseGateThreshold) sample * 0.15f else sample
                lowStateL += 0.08f * (gated - lowStateL)
                val high = gated - highPrevInL
                highPrevInL = gated
                var proc = (gated * midGain + lowStateL * lowGain + high * highGain) * gain

                val echo = delayBufL[(delayWriteIdx - echoTapOffset + delaySize) % delaySize]
                val rev = (delayBufL[(delayWriteIdx - revTap1 + delaySize) % delaySize] +
                    delayBufL[(delayWriteIdx - revTap2 + delaySize) % delaySize] +
                    delayBufL[(delayWriteIdx - revTap3 + delaySize) % delaySize]) * 0.33f
                delayBufL[delayWriteIdx] = (proc + echo * 0.25f).coerceIn(-1.5f, 1.5f)
                proc = proc + echo * delayAmt + rev * reverbAmt

                val limited = applyLimiter(proc)
                val out = (limited * 32767f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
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

                var procL = (gL * midGain + lowStateL * lowGain + highL * highGain) * gain * panL
                var procR = (gR * midGain + lowStateR * lowGain + highR * highGain) * gain * panR

                val echoL = delayBufL[(delayWriteIdx - echoTapOffset + delaySize) % delaySize]
                val echoR = delayBufR[(delayWriteIdx - echoTapOffset + delaySize) % delaySize]
                val revL = (delayBufL[(delayWriteIdx - revTap1 + delaySize) % delaySize] +
                    delayBufR[(delayWriteIdx - revTap2 + delaySize) % delaySize] +
                    delayBufL[(delayWriteIdx - revTap3 + delaySize) % delaySize]) * 0.33f
                val revR = (delayBufR[(delayWriteIdx - revTap1 + delaySize) % delaySize] +
                    delayBufL[(delayWriteIdx - revTap2 + delaySize) % delaySize] +
                    delayBufR[(delayWriteIdx - revTap3 + delaySize) % delaySize]) * 0.33f

                delayBufL[delayWriteIdx] = (procL + echoR * 0.22f).coerceIn(-1.5f, 1.5f)
                delayBufR[delayWriteIdx] = (procR + echoL * 0.22f).coerceIn(-1.5f, 1.5f)

                procL = procL + echoL * delayAmt + revL * reverbAmt
                procR = procR + echoR * delayAmt + revR * reverbAmt

                val outL = (applyLimiter(procL) * 32767f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                val outR = (applyLimiter(procR) * 32767f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                outputBuffer.putShort(outL)
                outputBuffer.putShort(outR)
            }
            delayWriteIdx = (delayWriteIdx + 1) % delaySize
            processedFrames++
        }
        inputBuffer.position(inputBuffer.limit())
        outputBuffer.flip()
    }

    private fun applyLimiter(sample: Float): Float {
        if (!mixConfig.limiterEnabled) return sample.coerceIn(-1f, 1f)
        return if (abs(sample) > 0.85f) {
            tanh(sample.toDouble()).toFloat() * 0.96f
        } else {
            sample
        }
    }

    override fun onFlush() {
        processedFrames = 0L
        lowStateL = 0f
        lowStateR = 0f
        highPrevInL = 0f
        highPrevInR = 0f
        delayBufL.fill(0f)
        delayBufR.fill(0f)
        delayWriteIdx = 0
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

