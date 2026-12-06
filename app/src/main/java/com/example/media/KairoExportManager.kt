package com.example.media

import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.core.model.ExportSettings
import com.example.core.model.ExportStatus
import com.example.core.model.PreviewQualityTier
import com.example.core.model.TimelineProjectDocument
import com.example.data.local.ExportJobDao
import com.example.data.local.ExportJobEntity
import com.example.data.local.LocalProjectRepository
import com.example.data.local.MediaAssetEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@OptIn(UnstableApi::class)
class KairoExportManager(
    private val context: Context,
    private val exportJobDao: ExportJobDao,
    private val projectRepo: LocalProjectRepository,
    private val compositionBuilder: KairoCompositionBuilder,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeTransformer: Transformer? = null
    private var activeJobId: String? = null

    fun hasSufficientStorage(estimatedMb: Long): Pair<Boolean, Long> {
        val stat = StatFs(context.filesDir.absolutePath)
        val freeMb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024L * 1024L)
        return (freeMb > (estimatedMb + 64L)) to freeMb
    }

    suspend fun enqueueAndStartExport(
        scope: CoroutineScope,
        doc: TimelineProjectDocument,
        assets: List<MediaAssetEntity>,
        settings: ExportSettings,
        priority: Int = 1,
    ): Result<String> = withContext(Dispatchers.Main) {
        val estimatedMb = (((doc.totalDurationMs / 1000.0) * settings.bitrateMbps) / 8.0).toLong().coerceAtLeast(2L)
        val (enoughSpace, freeMb) = hasSufficientStorage(estimatedMb)
        if (!enoughSpace) {
            return@withContext Result.failure(IllegalStateException("Insufficient storage: ${freeMb}MB free, need ~${estimatedMb + 64}MB"))
        }

        val composition = compositionBuilder.buildComposition(
            doc = doc,
            assets = assets,
            previewQuality = PreviewQualityTier.NATIVE,
            useProxyUris = false,
        ) ?: return@withContext Result.failure(IllegalStateException("Add at least one accessible video, image, text, or audio clip before exporting."))

        val jobId = UUID.randomUUID().toString()
        val exportDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir, "KAIRO_Exports").apply { mkdirs() }
        val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "kairo_cut" }
        val outFile = File(exportDir, "${safeName}_${System.currentTimeMillis()}.mp4")

        val job = ExportJobEntity(
            id = jobId,
            projectId = doc.projectId,
            projectTitle = doc.title,
            resolutionLabel = settings.resolution.label,
            codecLabel = settings.codec.label,
            fps = settings.fps,
            bitrateMbps = settings.bitrateMbps,
            status = ExportStatus.QUEUED.name,
            progressPercent = 0,
            priority = priority,
        )
        withContext(Dispatchers.IO) {
            exportJobDao.upsert(job)
            projectRepo.logAction(doc.projectId, "EXPORT", "Queue Export", "Queued ${settings.resolution.label} ${settings.codec.label} export")
        }

        startTransformerJob(scope, job, composition, outFile, settings)
        Result.success(jobId)
    }

    private fun startTransformerJob(
        scope: CoroutineScope,
        job: ExportJobEntity,
        composition: Composition,
        outFile: File,
        settings: ExportSettings,
    ) {
        activeJobId = job.id
        scope.launch(Dispatchers.IO) {
            exportJobDao.updateStatus(job.id, ExportStatus.RUNNING.name, 1)
        }

        val transformer = Transformer.Builder(context)
            .setVideoMimeType(settings.codec.mimeType)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    activeTransformer = null
                    activeJobId = null
                    scope.launch(Dispatchers.IO) {
                        val validPlayable = validateExportFile(outFile)
                        val publicUri = publishToMoviesGallery(outFile, job.projectTitle)
                        val finalUri = publicUri ?: Uri.fromFile(outFile).toString()
                        exportJobDao.upsert(
                            job.copy(
                                status = ExportStatus.COMPLETED.name,
                                progressPercent = 100,
                                outputUriString = finalUri,
                                outputSizeBytes = outFile.length(),
                                validatedPlayable = validPlayable,
                                completedAt = System.currentTimeMillis(),
                            )
                        )
                        projectRepo.logAction(
                            job.projectId,
                            "EXPORT",
                            "Export Completed",
                            "Exported ${outFile.length() / 1024}KB MP4 (validated=$validPlayable)",
                        )
                    }
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException,
                ) {
                    activeTransformer = null
                    activeJobId = null
                    scope.launch(Dispatchers.IO) {
                        val msg = exportException.localizedMessage ?: "Export failed (${exportException.errorCodeName})"
                        exportJobDao.updateStatus(job.id, ExportStatus.FAILED.name, 0, msg)
                        projectRepo.logAction(job.projectId, "EXPORT", "Export Error", msg, isWarning = true)
                    }
                }
            })
            .build()

        activeTransformer = transformer
        transformer.start(composition, outFile.absolutePath)

        val progressHolder = ProgressHolder()
        mainHandler.post(object : Runnable {
            override fun run() {
                val current = activeTransformer ?: return
                if (activeJobId != job.id) return
                val state = current.getProgress(progressHolder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    val pct = progressHolder.progress.coerceIn(0, 99)
                    scope.launch(Dispatchers.IO) {
                        exportJobDao.updateStatus(job.id, ExportStatus.RUNNING.name, pct)
                    }
                }
                if (state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                    mainHandler.postDelayed(this, 400L)
                }
            }
        })
    }

    fun cancelExport(scope: CoroutineScope, jobId: String) {
        if (activeJobId == jobId) {
            runCatching { activeTransformer?.cancel() }
            activeTransformer = null
            activeJobId = null
        }
        scope.launch(Dispatchers.IO) {
            exportJobDao.updateStatus(jobId, ExportStatus.CANCELLED.name, 0, "Cancelled by user")
        }
    }

    private fun validateExportFile(file: File): Boolean {
        if (!file.exists() || file.length() < 512L) return false
        val retriever = MediaMetadataRetriever()
        return runCatching {
            retriever.setDataSource(file.absolutePath)
            val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            dur > 0L
        }.getOrDefault(false).also {
            runCatching { retriever.release() }
        }
    }

    private fun publishToMoviesGallery(sourceFile: File, title: String): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, sourceFile.name)
                put(MediaStore.Video.Media.TITLE, title)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/KAIRO")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { inp -> inp.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri.toString()
        }.getOrNull()
    }
}
