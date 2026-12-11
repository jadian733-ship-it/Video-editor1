package com.example.media

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.Transformer
import com.example.core.model.TrackType
import com.example.data.local.MediaAssetDao
import com.example.data.local.MediaAssetEntity
import com.example.security.KairoSecurityScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.sqrt

data class ImportResult(
    val asset: MediaAssetEntity,
    val isDuplicate: Boolean,
    val duplicateOfName: String?,
)

class MediaAssetAnalyzer(
    private val context: Context,
    private val assetDao: MediaAssetDao,
) {
    private val json = Json

    suspend fun importMediaUri(
        projectId: String,
        uri: Uri,
        explicitType: TrackType? = null,
        folderName: String = "Imported",
    ): ImportResult = withContext(Dispatchers.IO) {
        val persistedOk = runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
            true
        }.getOrDefault(false)

        val mime = context.contentResolver.getType(uri).orEmpty()
        val resolvedType = explicitType ?: when {
            mime.startsWith("audio") -> TrackType.AUDIO
            mime.startsWith("image") -> TrackType.IMAGE
            else -> TrackType.VIDEO
        }

        val (displayName, fileSize) = queryDisplayMeta(uri)

        val securityScan = KairoSecurityScanner.scanMediaUri(context, uri, displayName, mime)
        if (!securityScan.safe) {
            throw SecurityException("Anti-Virus Shield blocked '${displayName}': ${securityScan.summary}")
        }

        // Materialize transient Photo Picker / MediaStore URIs into durable app storage so playback & seeking never lose URI access
        val effectiveUri = materializeToDurableFileIfNeeded(
            projectId = projectId,
            sourceUri = uri,
            displayName = displayName,
            mime = mime,
            resolvedType = resolvedType,
            persistedOk = persistedOk,
            fileSize = fileSize,
        )

        val sha256 = computeUriSha256(effectiveUri, displayName, fileSize)
        val existingDuplicates = if (sha256.isNotBlank()) assetDao.findDuplicates(sha256) else emptyList()

        var durationMs = if (resolvedType == TrackType.IMAGE) 4_000L else 5_000L
        var width = 1280
        var height = 720
        var codecMime = mime
        var thumbPath: String? = null

        if (resolvedType == TrackType.VIDEO || resolvedType == TrackType.AUDIO) {
            val retriever = MediaMetadataRetriever()
            runCatching {
                if (effectiveUri.scheme == "file" && !effectiveUri.path.isNullOrBlank()) {
                    retriever.setDataSource(effectiveUri.path)
                } else {
                    retriever.setDataSource(context, effectiveUri)
                }
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()?.coerceAtLeast(500L) ?: durationMs
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    ?.toIntOrNull() ?: width
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    ?.toIntOrNull() ?: height
                codecMime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                    ?: codecMime
                if (resolvedType == TrackType.VIDEO) {
                    val bmp = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    if (bmp != null) {
                        thumbPath = saveThumbnail(projectId, bmp)
                        bmp.recycle()
                    }
                }
            }.also {
                runCatching { retriever.release() }
            }
        } else if (resolvedType == TrackType.IMAGE) {
            thumbPath = effectiveUri.toString()
        }

        val (waveform, beats) = if (resolvedType == TrackType.AUDIO || resolvedType == TrackType.VIDEO) {
            analyzeAudioWaveformAndBeats(effectiveUri, durationMs)
        } else {
            emptyList<Float>() to emptyList()
        }

        val asset = MediaAssetEntity(
            id = UUID.randomUUID().toString(),
            projectId = projectId,
            folderName = folderName,
            displayName = displayName,
            uriString = effectiveUri.toString(),
            mediaType = resolvedType.name,
            durationMs = durationMs,
            width = width,
            height = height,
            codecMime = codecMime,
            sizeBytes = fileSize,
            sha256Digest = sha256,
            thumbnailPath = thumbPath,
            waveformJson = json.encodeToString(waveform),
            beatMarkersJson = json.encodeToString(beats),
            isMissing = false,
        )
        assetDao.upsert(asset)
        ImportResult(
            asset = asset,
            isDuplicate = existingDuplicates.isNotEmpty(),
            duplicateOfName = existingDuplicates.firstOrNull()?.displayName,
        )
    }

    private fun materializeToDurableFileIfNeeded(
        projectId: String,
        sourceUri: Uri,
        displayName: String,
        mime: String,
        resolvedType: TrackType,
        persistedOk: Boolean,
        fileSize: Long,
    ): Uri {
        if (sourceUri.scheme == "file") return sourceUri
        val isPickerOrMediaUri = sourceUri.authority?.contains("picker", ignoreCase = true) == true ||
            sourceUri.authority?.contains("media", ignoreCase = true) == true
        val shouldCopy = !persistedOk || isPickerOrMediaUri || fileSize in 1L..(250L * 1024L * 1024L)
        if (!shouldCopy) return sourceUri

        return runCatching {
            val extFromName = displayName.substringAfterLast('.', "").lowercase().takeIf { it.length in 2..5 }
            val extFromMime = android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
            val fallbackExt = when (resolvedType) {
                TrackType.AUDIO -> "m4a"
                TrackType.IMAGE -> "jpg"
                else -> "mp4"
            }
            val ext = extFromName ?: extFromMime ?: fallbackExt
            val mediaDir = File(context.filesDir, "imported_media/$projectId").apply { mkdirs() }
            val destFile = File(mediaDir, "${UUID.randomUUID()}.$ext")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }
            if (destFile.exists() && destFile.length() > 0L) {
                Uri.fromFile(destFile)
            } else {
                destFile.delete()
                sourceUri
            }
        }.getOrDefault(sourceUri)
    }

    suspend fun verifyMissingAssets(projectId: String): Int = withContext(Dispatchers.IO) {
        val assets = assetDao.getForProject(projectId)
        var missingCount = 0
        assets.forEach { asset ->
            val accessible = isUriAccessible(Uri.parse(asset.uriString))
            if (!accessible) missingCount++
            if (asset.isMissing != !accessible) {
                assetDao.upsert(asset.copy(isMissing = !accessible))
            }
        }
        missingCount
    }

    suspend fun extractOrGetFilmstrip(
        asset: MediaAssetEntity,
        frameCount: Int = 6,
    ): List<String> = withContext(Dispatchers.IO) {
        if (asset.mediaType == TrackType.IMAGE.name) {
            return@withContext listOf(asset.uriString)
        }
        if (asset.mediaType != TrackType.VIDEO.name) {
            return@withContext emptyList()
        }

        val stripDir = File(context.cacheDir, "filmstrips/${asset.projectId}").apply { mkdirs() }
        val existing = (0 until frameCount).map { idx -> File(stripDir, "${asset.id}_f$idx.jpg") }
        if (existing.all { it.exists() && it.length() > 128L }) {
            return@withContext existing.map { it.absolutePath }
        }

        val uri = Uri.parse(asset.uriString)
        val retriever = MediaMetadataRetriever()
        val resultPaths = mutableListOf<String>()
        try {
            retriever.setDataSource(context, uri)
            val durUs = (asset.durationMs.coerceAtLeast(500L) * 1000L)
            for (idx in 0 until frameCount) {
                val outFile = existing[idx]
                if (!outFile.exists() || outFile.length() <= 128L) {
                    val timeUs = ((durUs * (idx + 0.5)) / frameCount).toLong().coerceIn(0L, durUs)
                    val frame = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    if (frame != null) {
                        val scaled = Bitmap.createScaledBitmap(frame, 144, 82, true)
                        FileOutputStream(outFile).use { out ->
                            scaled.compress(Bitmap.CompressFormat.JPEG, 76, out)
                        }
                        if (scaled !== frame) scaled.recycle()
                        frame.recycle()
                    }
                }
                if (outFile.exists()) {
                    resultPaths.add(outFile.absolutePath)
                }
            }
        } catch (_: Exception) {
            asset.thumbnailPath?.let { resultPaths.add(it) }
        } finally {
            runCatching { retriever.release() }
        }
        if (resultPaths.isEmpty()) {
            asset.thumbnailPath?.let { listOf(it) } ?: emptyList()
        } else {
            resultPaths
        }
    }

    @OptIn(UnstableApi::class)
    suspend fun generateProxy540p(asset: MediaAssetEntity): String? = withContext(Dispatchers.Main) {
        if (asset.mediaType != TrackType.VIDEO.name) return@withContext null
        val proxyDir = File(context.cacheDir, "proxies/${asset.projectId}").apply { mkdirs() }
        val outFile = File(proxyDir, "proxy_${asset.id}.mp4")
        if (outFile.exists() && outFile.length() > 1024L) {
            return@withContext Uri.fromFile(outFile).toString()
        }

        val edited = EditedMediaItem.Builder(MediaItem.fromUri(asset.uriString))
            .setEffects(Effects(emptyList(), listOf(Presentation.createForHeight(540))))
            .build()

        suspendCancellableCoroutine { cont ->
            val transformer = Transformer.Builder(context)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: androidx.media3.transformer.ExportResult) {
                        if (cont.isActive) cont.resume(Uri.fromFile(outFile).toString())
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: androidx.media3.transformer.ExportResult,
                        exportException: androidx.media3.transformer.ExportException,
                    ) {
                        if (cont.isActive) cont.resume(null)
                    }
                })
                .build()
            runCatching {
                transformer.start(edited, outFile.absolutePath)
            }.onFailure {
                if (cont.isActive) cont.resume(null)
            }
            cont.invokeOnCancellation { runCatching { transformer.cancel() } }
        }?.also { proxyUri ->
            withContext(Dispatchers.IO) {
                assetDao.upsert(asset.copy(proxyUriString = proxyUri))
            }
        }
    }

    fun analyzeAudioWaveformAndBeats(
        uri: Uri,
        durationMs: Long,
        bucketCount: Int = 128,
    ): Pair<List<Float>, List<Long>> {
        val buckets = FloatArray(bucketCount)
        val bassBuckets = FloatArray(bucketCount)
        val bucketCounts = IntArray(bucketCount)
        val extractor = MediaExtractor()
        var decodedAny = false
        val safeDurationUs = (durationMs * 1000L).coerceAtLeast(1_000_000L)
        try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val m = f.getString(MediaFormat.KEY_MIME).orEmpty()
                if (m.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = f
                    break
                }
            }
            if (audioTrackIndex >= 0 && format != null) {
                extractor.selectTrack(audioTrackIndex)
                val mime = format.getString(MediaFormat.KEY_MIME)!!
                val codec = MediaCodec.createDecoderByType(mime)
                codec.configure(format, null, null, 0)
                codec.start()

                val info = MediaCodec.BufferInfo()
                var sawInputEos = false
                var sawOutputEos = false
                var sampleReads = 0
                val segments = if (durationMs > 8_000L) 8 else 1
                var nextSegment = 1
                var readsInSegment = 0
                var prevLowSample = 0.0

                while (!sawOutputEos && sampleReads < 260) {
                    if (segments > 1 && readsInSegment >= 28 && nextSegment < segments) {
                        val targetUs = ((safeDurationUs * nextSegment.toDouble()) / segments).toLong()
                        runCatching {
                            codec.flush()
                            extractor.seekTo(targetUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                        }
                        nextSegment++
                        readsInSegment = 0
                    }

                    if (!sawInputEos) {
                        val inIdx = codec.dequeueInputBuffer(5_000L)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx)!!
                            val size = extractor.readSampleData(inBuf, 0)
                            if (size < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                sawInputEos = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, size, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(info, 5_000L)
                    if (outIdx >= 0) {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size >= 4) {
                            decodedAny = true
                            val bucketIdx = (((info.presentationTimeUs.toDouble() / safeDurationUs) * bucketCount)
                                .toInt()).coerceIn(0, bucketCount - 1)
                            var sumSq = 0.0
                            var lowSq = 0.0
                            var samples = 0
                            outBuf.position(info.offset)
                            val limit = info.offset + info.size
                            while (outBuf.position() + 1 < limit) {
                                val s = outBuf.short / 32768.0
                                // Simple single-pole low-pass emphasizing sub/kick drums
                                prevLowSample = prevLowSample * 0.86 + s * 0.14
                                sumSq += s * s
                                lowSq += prevLowSample * prevLowSample
                                samples++
                            }
                            if (samples > 0) {
                                val rms = sqrt(sumSq / samples).toFloat()
                                val bassRms = sqrt(lowSq / samples).toFloat()
                                buckets[bucketIdx] += rms
                                bassBuckets[bucketIdx] += bassRms
                                bucketCounts[bucketIdx]++
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        sampleReads++
                        readsInSegment++
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            sawOutputEos = true
                        }
                    } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && sawInputEos) {
                        sampleReads += 10
                    }
                }
                runCatching { codec.stop() }
                runCatching { codec.release() }
            }
        } catch (_: Exception) {
            // Fall through to deterministic waveform & beat cadence guard below
        } finally {
            runCatching { extractor.release() }
        }

        val scaled = if (decodedAny) {
            val combined = (0 until bucketCount).map { i ->
                if (bucketCounts[i] > 0) {
                    val rms = buckets[i] / bucketCounts[i]
                    val bass = bassBuckets[i] / bucketCounts[i]
                    (rms * 0.45f + bass * 0.55f).coerceIn(0.05f, 1.5f)
                } else {
                    0f
                }
            }.toMutableList()
            // Interpolate unvisited buckets smoothly between sampled segments
            var lastVal = combined.firstOrNull { it > 0f } ?: 0.25f
            for (i in combined.indices) {
                if (combined[i] <= 0f) {
                    combined[i] = (lastVal * 0.78f).coerceAtLeast(0.10f)
                } else {
                    lastVal = combined[i]
                }
            }
            val maxVal = combined.maxOrNull()?.coerceAtLeast(0.02f) ?: 1f
            combined.map { (it / maxVal).coerceIn(0.06f, 1f) }
        } else {
            // Deterministic fallback curve so silent/unseekable clips still provide usable waveform bars
            List(bucketCount) { i ->
                val phase = (i % 8)
                if (phase == 0) 0.92f else if (phase == 4) 0.72f else 0.28f
            }
        }

        val beats = detectBeatsFromWaveform(scaled, durationMs, sensitivity = 0.58f)
        return scaled to beats
    }

    fun inferBpmFromWaveform(
        scaledWaveform: List<Float>,
        durationMs: Long,
        fallbackBpm: Float = 128f,
    ): Float = Companion.inferBpmFromWaveform(scaledWaveform, durationMs, fallbackBpm)

    fun detectBeatsFromWaveform(
        scaledWaveform: List<Float>,
        durationMs: Long,
        sensitivity: Float = 0.58f,
        targetBpmHint: Float = 128f,
    ): List<Long> = Companion.detectBeatsFromWaveform(scaledWaveform, durationMs, sensitivity, targetBpmHint)

    private fun isUriAccessible(uri: Uri): Boolean {
        if (uri.scheme == "file") {
            return uri.path?.let { File(it).exists() } == true
        }
        return runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true }
                ?: context.contentResolver.openInputStream(uri)?.use { true }
                ?: false
        }.getOrDefault(false)
    }

    private fun queryDisplayMeta(uri: Uri): Pair<String, Long> {
        if (uri.scheme == "file") {
            val file = uri.path?.let { File(it) }
            return (file?.name ?: "Clip") to (file?.length() ?: 0L)
        }
        var name = uri.lastPathSegment ?: "Imported Media"
        var size = 0L
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                    if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
                }
            }
        }
        return name to size
    }

    private fun computeUriSha256(uri: Uri, displayName: String = "", fileSize: Long = 0L): String = runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update("$displayName:$fileSize:".toByteArray())
        val buffer = ByteArray(16 * 1024)
        var bytesHashed = 0L
        context.contentResolver.openInputStream(uri)?.use { stream ->
            while (bytesHashed < 64L * 1024L) { // Fast 64KB leading fingerprint + size/name
                val read = stream.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
                bytesHashed += read
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrDefault("")

    private fun saveThumbnail(projectId: String, bitmap: Bitmap): String? = runCatching {
        val dir = File(context.filesDir, "thumbs/$projectId").apply { mkdirs() }
        val file = File(dir, "thumb_${System.currentTimeMillis()}.jpg")
        val scaled = Bitmap.createScaledBitmap(bitmap, 240, 135, true)
        FileOutputStream(file).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
        }
        if (scaled !== bitmap) scaled.recycle()
        file.absolutePath
    }.getOrNull()

    companion object {
        fun inferBpmFromWaveform(
            scaledWaveform: List<Float>,
            durationMs: Long,
            fallbackBpm: Float = 128f,
        ): Float {
            if (scaledWaveform.size < 16 || durationMs < 2_000L) return fallbackBpm
            val stepMs = durationMs.toFloat() / scaledWaveform.size.toFloat()
            var bestBpm = fallbackBpm
            var bestScore = -1f
            for (bpm in 84..164 step 2) {
                val beatPeriodBins = ((60_000f / bpm) / stepMs).coerceAtLeast(1f)
                var score = 0f
                var t = 0f
                var hits = 0
                while (t < scaledWaveform.size - 1 && hits < 32) {
                    val idx = t.toInt().coerceIn(0, scaledWaveform.size - 1)
                    score += scaledWaveform[idx]
                    t += beatPeriodBins
                    hits++
                }
                val avg = if (hits > 0) score / hits else 0f
                if (avg > bestScore) {
                    bestScore = avg
                    bestBpm = bpm.toFloat()
                }
            }
            return bestBpm
        }

        fun detectBeatsFromWaveform(
            scaledWaveform: List<Float>,
            durationMs: Long,
            sensitivity: Float = 0.58f,
            targetBpmHint: Float = 128f,
        ): List<Long> {
            val safeDur = durationMs.coerceAtLeast(2_000L)
            val sens = sensitivity.coerceIn(0.1f, 1.0f)
            val beats = mutableListOf<Long>()

            if (scaledWaveform.size >= 6) {
                val stepMs = (safeDur / scaledWaveform.size).coerceAtLeast(45L)
                val minSpacingMs = (460L - (sens * 220f).toLong()).coerceIn(200L, 460L)
                val thresholdBoost = (0.16f - sens * 0.11f).coerceIn(0.03f, 0.16f)

                for (i in 1 until scaledWaveform.size - 1) {
                    val winStart = (i - 4).coerceAtLeast(0)
                    val winEnd = (i + 4).coerceAtMost(scaledWaveform.size - 1)
                    var sum = 0f
                    for (j in winStart..winEnd) sum += scaledWaveform[j]
                    val localAvg = sum / (winEnd - winStart + 1)

                    val prev = scaledWaveform[i - 1]
                    val curr = scaledWaveform[i]
                    val next = scaledWaveform[i + 1]
                    val flux = curr - prev
                    if (curr > localAvg + thresholdBoost && flux > 0.04f && curr >= next * 0.96f) {
                        val ts = (i * stepMs).coerceIn(0L, safeDur - 80L)
                        if (beats.isEmpty() || ts - beats.last() >= minSpacingMs) {
                            beats.add(ts)
                        }
                    }
                }
            }

            // Guaranteed non-empty BPM cadence quantization/fallback so Auto Beat Match NEVER fails or returns empty
            val minRequired = ((safeDur / 1_600L).toInt()).coerceIn(4, 16)
            if (beats.size < minRequired) {
                val inferredBpm = inferBpmFromWaveform(scaledWaveform, safeDur, targetBpmHint)
                val basePeriodMs = (60_000.0 / inferredBpm.coerceIn(70f, 185f)).toLong()
                val cadenceMs = if (sens >= 0.72f) (basePeriodMs / 2L).coerceAtLeast(240L) else basePeriodMs.coerceIn(300L, 850L)
                // Anchor grid to strongest transient if available
                val anchorMs = if (scaledWaveform.isNotEmpty()) {
                    val peakIdx = scaledWaveform.indices.maxByOrNull { scaledWaveform[it] } ?: 0
                    val peakMs = (peakIdx * (safeDur / scaledWaveform.size.coerceAtLeast(1)))
                    peakMs % cadenceMs
                } else {
                    0L
                }
                var t = anchorMs
                while (t < safeDur - 60L && beats.size < 48) {
                    if (beats.none { abs(it - t) < (cadenceMs * 0.55f).toLong() }) {
                        beats.add(t)
                    }
                    t += cadenceMs
                }
                beats.sort()
            }

            return beats.distinct().sorted()
        }
    }
}
