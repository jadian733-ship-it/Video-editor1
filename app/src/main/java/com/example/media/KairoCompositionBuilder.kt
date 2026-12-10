package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.SpeedChangeEffect
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import com.example.core.model.PreviewQualityTier
import com.example.core.model.TimelineClip
import com.example.core.model.TimelineProjectDocument
import com.example.core.model.TrackType
import com.example.data.local.MediaAssetEntity
import java.io.File
import java.io.FileOutputStream

@OptIn(UnstableApi::class)
class KairoCompositionBuilder(private val context: Context) {

    fun buildComposition(
        doc: TimelineProjectDocument,
        assets: List<MediaAssetEntity>,
        previewQuality: PreviewQualityTier = PreviewQualityTier.NATIVE,
        useProxyUris: Boolean = false,
    ): Composition? {
        val visibleTracks = doc.tracks.filterNot { it.hidden }.associateBy { it.id }
        val soloTrackIds = doc.tracks.filter { it.solo }.map { it.id }.toSet()
        val assetByUri = assets.associateBy { it.uriString }

        val targetHeight = when (previewQuality) {
            PreviewQualityTier.PROXY_540P -> 540
            PreviewQualityTier.AUTO_ADAPTIVE -> 720
            PreviewQualityTier.HD_720P -> 720
            PreviewQualityTier.NATIVE -> doc.targetHeight.coerceIn(480, 2160)
        }
        val targetWidth = ((targetHeight.toFloat() * doc.aspectRatio.widthRatio) / doc.aspectRatio.heightRatio)
            .toInt()
            .coerceAtLeast(320)

        // Separate primary visual clips (VIDEO/IMAGE/OVERLAY) and audio clips (AUDIO)
        val primaryVisualClips = doc.clips
            .filter { it.trackId in visibleTracks && (it.mediaType == TrackType.VIDEO || it.mediaType == TrackType.IMAGE) }
            .sortedBy { it.startTimeMs }
        val overlayVisualClips = doc.clips
            .filter { it.trackId in visibleTracks && it.mediaType == TrackType.OVERLAY && !it.mediaUri.isNullOrBlank() }
            .sortedBy { it.startTimeMs }
        val visualClips = if (primaryVisualClips.isNotEmpty()) primaryVisualClips else overlayVisualClips

        val textClips = doc.clips
            .filter { it.trackId in visibleTracks && it.mediaType == TrackType.TEXT && it.textConfig != null }

        val adjustmentClips = doc.clips
            .filter {
                val trk = visibleTracks[it.trackId]
                trk != null && it.mediaType == TrackType.EFFECT && (soloTrackIds.isEmpty() || trk.id in soloTrackIds)
            }

        val audioClips = doc.clips
            .filter {
                val track = visibleTracks[it.trackId]
                track != null && it.mediaType == TrackType.AUDIO && it.mediaUri != null &&
                    (!track.muted) && (soloTrackIds.isEmpty() || track.id in soloTrackIds)
            }
            .sortedBy { it.startTimeMs }

        val primaryEditedItems = mutableListOf<EditedMediaItem>()

        val uriReadableCache = HashMap<String, Boolean>()
        fun isReadableCached(uriStr: String): Boolean =
            uriReadableCache.getOrPut(uriStr) { isUriReadable(uriStr) }

        visualClips.filter { it.mediaType == TrackType.VIDEO || it.mediaType == TrackType.IMAGE || it.mediaType == TrackType.OVERLAY }.forEach { clip ->
            val rawUri = clip.mediaUri ?: return@forEach
            val resolvedUri = if (useProxyUris) assetByUri[rawUri]?.proxyUriString ?: rawUri else rawUri
            if (!isReadableCached(resolvedUri)) return@forEach

            val activeTexts = textClips.filter {
                it.startTimeMs < clip.startTimeMs + clip.durationMs &&
                    it.startTimeMs + it.durationMs > clip.startTimeMs
            }

            val overlappingAdj = adjustmentClips.filter {
                it.startTimeMs < clip.startTimeMs + clip.durationMs &&
                    it.startTimeMs + it.durationMs > clip.startTimeMs
            }

            val videoEffects = KairoVideoEffectFactory.buildEffectsForClip(
                context = context,
                clip = clip,
                targetWidth = targetWidth,
                targetHeight = targetHeight,
                sideBySideCompare = doc.sideBySideCompare,
                compareSplitFraction = doc.compareSplitFraction,
                soloEffectId = doc.soloEffectId,
                adjustmentLayers = overlappingAdj,
            ).toMutableList()

            activeTexts.forEach { txtClip ->
                txtClip.textConfig?.let { cfg ->
                    val bmp = KairoVideoEffectFactory.renderTextOverlayBitmap(context, cfg, targetWidth, targetHeight)
                    videoEffects.add(OverlayEffect(listOf(androidx.media3.effect.BitmapOverlay.createStaticBitmapOverlay(bmp))))
                }
            }

            if (clip.speed != 1f) {
                videoEffects.add(SpeedChangeEffect(clip.speed.coerceIn(0.25f, 4f)))
            }

            val track = visibleTracks[clip.trackId]
            val trackMuted = track?.muted == true || (soloTrackIds.isNotEmpty() && clip.trackId !in soloTrackIds)
            val effectiveMix = if (trackMuted) clip.audioMix.copy(muted = true) else clip.audioMix
            val audioProcessors: List<AudioProcessor> = if (clip.mediaType == TrackType.VIDEO) {
                listOf(KairoDspAudioProcessor(effectiveMix, clip.durationMs))
            } else {
                emptyList()
            }

            val mediaItemBuilder = MediaItem.Builder().setUri(resolvedUri)
            if (clip.mediaType == TrackType.IMAGE) {
                mediaItemBuilder.setImageDurationMs(clip.durationMs.coerceAtLeast(300L))
            } else {
                mediaItemBuilder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.sourceTrimStartMs.coerceAtLeast(0L))
                        .setEndPositionMs((clip.sourceTrimStartMs + clip.durationMs).coerceAtLeast(clip.sourceTrimStartMs + 250L))
                        .build()
                )
            }

            val itemBuilder = EditedMediaItem.Builder(mediaItemBuilder.build())
                .setEffects(Effects(audioProcessors, videoEffects))

            if (clip.mediaType == TrackType.IMAGE) {
                itemBuilder.setFrameRate(doc.targetFps.coerceIn(24, 60))
            } else if (trackMuted) {
                itemBuilder.setRemoveAudio(true)
            }

            primaryEditedItems.add(itemBuilder.build())
        }

        // If user only has text clips or audio without video, synthesize a crisp canvas image matching project Canvas styling
        if (primaryEditedItems.isEmpty() && (textClips.isNotEmpty() || audioClips.isNotEmpty())) {
            val blankUri = ensureGraphiteCanvasImage(doc.projectId, targetWidth, targetHeight, doc.canvasColorHex)
            val durationMs = doc.totalDurationMs.coerceIn(1_000L, 60_000L)
            val canvasEffects = mutableListOf<androidx.media3.common.Effect>()
            textClips.firstOrNull()?.textConfig?.let { cfg ->
                val bmp = KairoVideoEffectFactory.renderTextOverlayBitmap(context, cfg, targetWidth, targetHeight)
                canvasEffects.add(OverlayEffect(listOf(androidx.media3.effect.BitmapOverlay.createStaticBitmapOverlay(bmp))))
            }
            canvasEffects.add(Presentation.createForHeight(targetHeight))

            val canvasItem = EditedMediaItem.Builder(
                MediaItem.Builder()
                    .setUri(blankUri)
                    .setImageDurationMs(durationMs)
                    .build()
            )
                .setFrameRate(doc.targetFps.coerceIn(24, 60))
                .setEffects(Effects(emptyList(), canvasEffects))
                .build()
            primaryEditedItems.add(canvasItem)
        }

        if (primaryEditedItems.isEmpty() && audioClips.isEmpty()) {
            return null
        }

        val sequences = mutableListOf<EditedMediaItemSequence>()
        if (primaryEditedItems.isNotEmpty()) {
            sequences.add(EditedMediaItemSequence.withAudioAndVideoFrom(primaryEditedItems))
        }

        if (audioClips.isNotEmpty()) {
            val audioEditedItems = audioClips.mapNotNull { clip ->
                val uriStr = clip.mediaUri ?: return@mapNotNull null
                if (!isReadableCached(uriStr)) return@mapNotNull null
                val item = MediaItem.Builder()
                    .setUri(uriStr)
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(clip.sourceTrimStartMs.coerceAtLeast(0L))
                            .setEndPositionMs((clip.sourceTrimStartMs + clip.durationMs).coerceAtLeast(clip.sourceTrimStartMs + 250L))
                            .build()
                    )
                    .build()
                EditedMediaItem.Builder(item)
                    .setEffects(Effects(listOf(KairoDspAudioProcessor(clip.audioMix, clip.durationMs)), emptyList()))
                    .build()
            }
            if (audioEditedItems.isNotEmpty()) {
                sequences.add(EditedMediaItemSequence.withAudioFrom(audioEditedItems))
            }
        }

        if (sequences.isEmpty()) return null
        return Composition.Builder(sequences).build()
    }

    private fun isUriReadable(uriString: String): Boolean {
        val uri = Uri.parse(uriString)
        if (uri.scheme == "file") return uri.path?.let { File(it).exists() } == true
        return runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true }
                ?: context.contentResolver.openInputStream(uri)?.use { true }
                ?: false
        }.getOrDefault(false)
    }

    private fun ensureGraphiteCanvasImage(projectId: String, width: Int, height: Int, colorHex: Long): String {
        val dir = File(context.cacheDir, "canvas").apply { mkdirs() }
        val file = File(dir, "canvas_${projectId}_${width}x${height}_${colorHex.toString(16)}.png")
        if (!file.exists()) {
            val bmp = Bitmap.createBitmap(width.coerceIn(320, 1280), height.coerceIn(180, 720), Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(colorHex.toInt())
            FileOutputStream(file).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            bmp.recycle()
        }
        return Uri.fromFile(file).toString()
    }
}
