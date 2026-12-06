package com.example.media

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import kotlin.math.abs
import kotlin.math.max

data class VoiceoverState(
    val isRecording: Boolean = false,
    val levelNormalized: Float = 0f,
    val elapsedMs: Long = 0L,
    val lastRecordedPath: String? = null,
    val errorMessage: String? = null,
)

class VoiceoverRecorder(private val context: Context) {
    private val _state = MutableStateFlow(VoiceoverState())
    val state: StateFlow<VoiceoverState> = _state.asStateFlow()

    private var recordJob: Job? = null

    @SuppressLint("MissingPermission")
    fun startRecording(scope: CoroutineScope, projectId: String) {
        if (_state.value.isRecording) return
        val sampleRate = 44_100
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(4096)

        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf,
            )
        }.getOrNull()

        if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
            _state.value = _state.value.copy(errorMessage = "Microphone unavailable or permission denied.")
            recorder?.release()
            return
        }

        val voDir = File(context.filesDir, "voiceovers/$projectId").apply { mkdirs() }
        val outFile = File(voDir, "vo_${System.currentTimeMillis()}.wav")

        _state.value = VoiceoverState(isRecording = true, errorMessage = null)
        val startMs = System.currentTimeMillis()

        recordJob = scope.launch(Dispatchers.IO) {
            val pcmBuffer = ShortArray(minBuf / 2)
            var totalAudioBytes = 0L
            try {
                FileOutputStream(outFile).use { fos ->
                    // Reserve 44-byte WAV header
                    fos.write(ByteArray(44))
                    recorder.startRecording()
                    while (isActive && _state.value.isRecording) {
                        val read = recorder.read(pcmBuffer, 0, pcmBuffer.size)
                        if (read > 0) {
                            var peak = 0
                            val byteBuf = ByteArray(read * 2)
                            for (i in 0 until read) {
                                val s = pcmBuffer[i]
                                peak = max(peak, abs(s.toInt()))
                                byteBuf[i * 2] = (s.toInt() and 0xFF).toByte()
                                byteBuf[i * 2 + 1] = ((s.toInt() shr 8) and 0xFF).toByte()
                            }
                            fos.write(byteBuf)
                            totalAudioBytes += byteBuf.size
                            _state.value = _state.value.copy(
                                levelNormalized = (peak / 32767f).coerceIn(0f, 1f),
                                elapsedMs = System.currentTimeMillis() - startMs,
                            )
                        }
                    }
                }
                writeWavHeader(outFile, totalAudioBytes, sampleRate, channels = 1, bitsPerSample = 16)
                _state.value = VoiceoverState(
                    isRecording = false,
                    levelNormalized = 0f,
                    elapsedMs = System.currentTimeMillis() - startMs,
                    lastRecordedPath = outFile.absolutePath,
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isRecording = false,
                    errorMessage = e.localizedMessage ?: "Voiceover capture failed",
                )
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
            }
        }
    }

    fun stopRecording(): String? {
        val currentPath = _state.value.lastRecordedPath
        _state.value = _state.value.copy(isRecording = false)
        return currentPath
    }

    private fun writeWavHeader(
        file: File,
        totalAudioLen: Long,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int,
    ) {
        val totalDataLen = totalAudioLen + 36
        val byteRate = sampleRate * channels * bitsPerSample / 8L
        val header = ByteArray(44)
        header[0] = 'R'.code.toByte(); header[1] = 'I'.code.toByte(); header[2] = 'F'.code.toByte(); header[3] = 'F'.code.toByte()
        header[4] = (totalDataLen and 0xff).toByte()
        header[5] = ((totalDataLen shr 8) and 0xff).toByte()
        header[6] = ((totalDataLen shr 16) and 0xff).toByte()
        header[7] = ((totalDataLen shr 24) and 0xff).toByte()
        header[8] = 'W'.code.toByte(); header[9] = 'A'.code.toByte(); header[10] = 'V'.code.toByte(); header[11] = 'E'.code.toByte()
        header[12] = 'f'.code.toByte(); header[13] = 'm'.code.toByte(); header[14] = 't'.code.toByte(); header[15] = ' '.code.toByte()
        header[16] = 16; header[17] = 0; header[18] = 0; header[19] = 0
        header[20] = 1; header[21] = 0 // PCM
        header[22] = channels.toByte(); header[23] = 0
        header[24] = (sampleRate and 0xff).toByte()
        header[25] = ((sampleRate shr 8) and 0xff).toByte()
        header[26] = ((sampleRate shr 16) and 0xff).toByte()
        header[27] = ((sampleRate shr 24) and 0xff).toByte()
        header[28] = (byteRate and 0xff).toByte()
        header[29] = ((byteRate shr 8) and 0xff).toByte()
        header[30] = ((byteRate shr 16) and 0xff).toByte()
        header[31] = ((byteRate shr 24) and 0xff).toByte()
        header[32] = (channels * bitsPerSample / 8).toByte(); header[33] = 0
        header[34] = bitsPerSample.toByte(); header[35] = 0
        header[36] = 'd'.code.toByte(); header[37] = 'a'.code.toByte(); header[38] = 't'.code.toByte(); header[39] = 'a'.code.toByte()
        header[40] = (totalAudioLen and 0xff).toByte()
        header[41] = ((totalAudioLen shr 8) and 0xff).toByte()
        header[42] = ((totalAudioLen shr 16) and 0xff).toByte()
        header[43] = ((totalAudioLen shr 24) and 0xff).toByte()

        RandomAccessFile(file, "rw").use { raf ->
            raf.seek(0)
            raf.write(header)
        }
    }
}
