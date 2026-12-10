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
        bucketCount: Int = 64,
    ): Pair<List<Float>, List<Long>> {
        val buckets = FloatArray(bucketCount)
        val bucketCounts = IntArray(bucketCount)
        val extractor = MediaExtractor()
        var decodedAny = false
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
                val safeDurationUs = (durationMs * 1000L).coerceAtLeast(1_000_000L)

                while (!sawOutputEos && sampleReads < 140) {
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
                            var samples = 0
                            outBuf.position(info.offset)
                            val limit = info.offset + info.size
                            while (outBuf.position() + 1 < limit) {
                                val s = outBuf.short / 32768.0
                                sumSq += s * s
                                samples++
                            }
                            if (samples > 0) {
                                val rms = sqrt(sumSq / samples).toFloat()
                                buckets[bucketIdx] += rms
                                bucketCounts[bucketIdx]++
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        sampleReads++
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
            // Fall through to metadata/default waveform guard below
        } finally {
            runCatching { extractor.release() }
        }

        if (!decodedAny) {
            return emptyList<Float>() to emptyList()
        }

        val normalized = (0 until bucketCount).map { i ->
            if (bucketCounts[i] > 0) (buckets[i] / bucketCounts[i]).coerceIn(0.05f, 1f) else 0.08f
        }
        val maxVal = normalized.maxOrNull()?.coerceAtLeast(0.01f) ?: 1f
        val scaled = normalized.map { (it / maxVal).coerceIn(0.05f, 1f) }

        // Detect energy-flux beat onsets above adaptive local threshold
        val beats = detectBeatsFromWaveform(scaled, durationMs, sensitivity = 0.55f)
        return scaled to beats
    }

    fun detectBeatsFromWaveform(
        scaledWaveform: List<Float>,
        durationMs: Long,
        sensitivity: Float = 0.55f,
    ): List<Long> {
        if (scaledWaveform.size < 3 || durationMs <= 0L) return emptyList()
        val beats = mutableListOf<Long>()
        val stepMs = (durationMs / scaledWaveform.size).coerceAtLeast(80L)
        val sens = sensitivity.coerceIn(0.1f, 1.0f)
        val peakFloor = (0.72f - sens * 0.36f).coerceIn(0.28f, 0.72f)
        val fluxDelta = (0.24f - sens * 0.16f).coerceIn(0.05f, 0.24f)
        val minSpacingMs = (480L - (sens * 220f).toLong()).coerceIn(220L, 480L)
        for (i in 1 until scaledWaveform.size - 1) {
            val prev = scaledWaveform[i - 1]
            val curr = scaledWaveform[i]
            val next = scaledWaveform[i + 1]
            if (curr > peakFloor && curr - prev > fluxDelta && curr >= next) {
                val ts = i * stepMs
                if (beats.isEmpty() || ts - beats.last() >= minSpacingMs) {
                    beats.add(ts)
                }
            }
        }
        return beats
    }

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
}
