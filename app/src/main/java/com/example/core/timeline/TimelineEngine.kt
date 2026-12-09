package com.example.core.timeline

import com.example.core.model.AiDirectorPlan
import com.example.core.model.AspectRatioPreset
import com.example.core.model.AudioMixConfig
import com.example.core.model.BlendModeType
import com.example.core.model.ClipTransform
import com.example.core.model.ColourGradeConfig
import com.example.core.model.EffectNode
import com.example.core.model.EffectType
import com.example.core.model.InterpolationMode
import com.example.core.model.KairoViralStyles
import com.example.core.model.KeyframePoint
import com.example.core.model.KeyframeProperty
import com.example.core.model.MaskConfig
import com.example.core.model.NestedSequence
import com.example.core.model.SpeedRampPoint
import com.example.core.model.TextLayerConfig
import com.example.core.model.TimelineClip
import com.example.core.model.TimelineMarker
import com.example.core.model.TimelineProjectDocument
import com.example.core.model.TimelineTrack
import com.example.core.model.TrackType
import com.example.core.model.ViralEffectPreset
import com.example.core.model.ViralStyleRecipe
import java.util.UUID
import kotlin.math.abs
import kotlin.math.pow

object TimelineEngine {

    private const val SNAP_THRESHOLD_MS = 180L
    private const val MIN_CLIP_DURATION_MS = 250L

    fun snapTime(
        doc: TimelineProjectDocument,
        targetMs: Long,
        excludeClipIds: Set<String> = emptySet(),
    ): Long {
        if (!doc.snapEnabled) return targetMs.coerceAtLeast(0L)
        val candidates = buildList {
            add(0L)
            doc.markers.forEach { add(it.timeMs) }
            doc.clips.filterNot { it.id in excludeClipIds }.forEach {
                add(it.startTimeMs)
                add(it.startTimeMs + it.durationMs)
            }
        }
        val nearest = candidates.minByOrNull { abs(it - targetMs) }
        return if (nearest != null && abs(nearest - targetMs) <= SNAP_THRESHOLD_MS) {
            nearest
        } else {
            targetMs.coerceAtLeast(0L)
        }
    }

    fun addClip(
        doc: TimelineProjectDocument,
        trackId: String,
        title: String,
        mediaUri: String?,
        mediaType: TrackType,
        durationMs: Long,
        atTimeMs: Long? = null,
        textConfig: TextLayerConfig? = null,
    ): TimelineProjectDocument {
        val track = doc.tracks.firstOrNull { it.id == trackId } ?: return doc
        if (track.locked) return doc

        val endOfTrack = doc.clips.filter { it.trackId == trackId }.maxOfOrNull { it.startTimeMs + it.durationMs } ?: 0L
        val start = snapTime(doc, atTimeMs ?: endOfTrack)
        val safeDuration = durationMs.coerceAtLeast(MIN_CLIP_DURATION_MS)
        val clip = TimelineClip(
            trackId = trackId,
            title = title,
            mediaUri = mediaUri,
            mediaType = mediaType,
            startTimeMs = start,
            durationMs = safeDuration,
            sourceTotalDurationMs = safeDuration,
            textConfig = textConfig,
        )
        return doc.copy(clips = doc.clips + clip, revision = doc.revision + 1)
    }

    fun trimClip(
        doc: TimelineProjectDocument,
        clipId: String,
        deltaStartMs: Long,
        deltaEndMs: Long,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc

        val newStart = (target.startTimeMs + deltaStartMs).coerceAtLeast(0L)
        val newTrimStart = (target.sourceTrimStartMs + deltaStartMs).coerceAtLeast(0L)
        val rawNewDuration = target.durationMs - deltaStartMs + deltaEndMs
        val newDuration = rawNewDuration.coerceAtLeast(MIN_CLIP_DURATION_MS)
        val updated = target.copy(
            startTimeMs = newStart,
            sourceTrimStartMs = newTrimStart,
            durationMs = newDuration,
        )
        return replaceClip(doc, updated)
    }

    fun slipClip(
        doc: TimelineProjectDocument,
        clipId: String,
        deltaSourceOffsetMs: Long,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        val maxTrim = (target.sourceTotalDurationMs - target.durationMs).coerceAtLeast(0L)
        val nextTrim = (target.sourceTrimStartMs + deltaSourceOffsetMs).coerceIn(0L, maxTrim)
        return replaceClip(doc, target.copy(sourceTrimStartMs = nextTrim))
    }

    fun slideClip(
        doc: TimelineProjectDocument,
        clipId: String,
        deltaTimelineMs: Long,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        val snappedStart = snapTime(doc, (target.startTimeMs + deltaTimelineMs).coerceAtLeast(0L), setOf(clipId))
        return replaceClip(doc, target.copy(startTimeMs = snappedStart))
    }

    fun splitClipAt(doc: TimelineProjectDocument, clipId: String, playheadMs: Long): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        if (playheadMs <= target.startTimeMs + MIN_CLIP_DURATION_MS ||
            playheadMs >= target.startTimeMs + target.durationMs - MIN_CLIP_DURATION_MS
        ) {
            return doc
        }
        val firstDuration = playheadMs - target.startTimeMs
        val secondDuration = target.durationMs - firstDuration

        val left = target.copy(
            durationMs = firstDuration,
            keyframes = target.keyframes.filter { it.timeOffsetMs <= firstDuration },
        )
        val right = target.copy(
            id = UUID.randomUUID().toString(),
            title = "${target.title} (2)",
            startTimeMs = playheadMs,
            durationMs = secondDuration,
            sourceTrimStartMs = target.sourceTrimStartMs + (firstDuration * target.speed).toLong(),
            keyframes = target.keyframes
                .filter { it.timeOffsetMs > firstDuration }
                .map { it.copy(id = UUID.randomUUID().toString(), timeOffsetMs = it.timeOffsetMs - firstDuration) },
        )
        val nextClips = doc.clips.flatMap { if (it.id == clipId) listOf(left, right) else listOf(it) }
        return doc.copy(clips = nextClips, revision = doc.revision + 1)
    }

    fun deleteClip(doc: TimelineProjectDocument, clipId: String, ripple: Boolean = doc.rippleModeEnabled): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        val remaining = doc.clips.filterNot { it.id == clipId }.map { clip ->
            if (ripple && clip.trackId == target.trackId && clip.startTimeMs > target.startTimeMs) {
                clip.copy(startTimeMs = (clip.startTimeMs - target.durationMs).coerceAtLeast(0L))
            } else {
                clip
            }
        }
        return doc.copy(clips = remaining, revision = doc.revision + 1)
    }

    fun duplicateClip(doc: TimelineProjectDocument, clipId: String): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        val copyClip = target.copy(
            id = UUID.randomUUID().toString(),
            title = "${target.title} Copy",
            startTimeMs = target.startTimeMs + target.durationMs,
            keyframes = target.keyframes.map { it.copy(id = UUID.randomUUID().toString()) },
            effects = target.effects.map { it.copy(id = UUID.randomUUID().toString()) },
        )
        return doc.copy(clips = doc.clips + copyClip, revision = doc.revision + 1)
    }

    fun insertFreezeFrame(doc: TimelineProjectDocument, clipId: String, atPlayheadMs: Long, freezeDurationMs: Long = 1_200L): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        val localOffset = (atPlayheadMs - target.startTimeMs).coerceIn(0L, target.durationMs)
        val freezeClip = target.copy(
            id = UUID.randomUUID().toString(),
            title = "${target.title} [Freeze]",
            startTimeMs = target.startTimeMs + target.durationMs,
            durationMs = freezeDurationMs,
            freezeFrameAtMs = target.sourceTrimStartMs + localOffset,
            speed = 1f,
            effects = listOf(EffectNode(type = EffectType.IMPACT_FRAME, intensity = 0.35f)),
        )
        return doc.copy(clips = doc.clips + freezeClip, revision = doc.revision + 1)
    }

    fun mergeNextClip(doc: TimelineProjectDocument, clipId: String): TimelineProjectDocument {
        val current = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, current.trackId)) return doc
        val next = doc.clips
            .filter { it.trackId == current.trackId && it.startTimeMs >= current.startTimeMs + current.durationMs && it.mediaUri == current.mediaUri }
            .minByOrNull { it.startTimeMs } ?: return doc
        val merged = current.copy(durationMs = (next.startTimeMs + next.durationMs) - current.startTimeMs)
        val updated = doc.clips.filterNot { it.id == next.id }.map { if (it.id == current.id) merged else it }
        return doc.copy(clips = updated, revision = doc.revision + 1)
    }

    fun updateClipSpeed(doc: TimelineProjectDocument, clipId: String, speed: Float): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        val safeSpeed = speed.coerceIn(0.2f, 4.0f)
        val ratio = target.speed / safeSpeed
        val newDuration = (target.durationMs * ratio).toLong().coerceAtLeast(MIN_CLIP_DURATION_MS)
        return replaceClip(doc, target.copy(speed = safeSpeed, durationMs = newDuration))
    }

    fun applySpeedRampPreset(doc: TimelineProjectDocument, clipId: String, presetName: String): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        val points = when (presetName) {
            "Montage", "AMV Hero" -> listOf(
                SpeedRampPoint(0f, 1.8f),
                SpeedRampPoint(0.35f, 0.35f),
                SpeedRampPoint(0.75f, 0.45f),
                SpeedRampPoint(1f, 2.2f),
            )
            "Hero" -> listOf(
                SpeedRampPoint(0f, 1.4f),
                SpeedRampPoint(0.28f, 3.0f),
                SpeedRampPoint(0.55f, 0.35f),
                SpeedRampPoint(0.85f, 0.45f),
                SpeedRampPoint(1f, 1.8f),
            )
            "Bullet", "Flash Bullet" -> listOf(
                SpeedRampPoint(0f, 2.4f),
                SpeedRampPoint(0.5f, 0.25f),
                SpeedRampPoint(1f, 2.0f),
            )
            "Jump Cut" -> listOf(
                SpeedRampPoint(0f, 1.0f),
                SpeedRampPoint(0.32f, 2.8f),
                SpeedRampPoint(0.65f, 0.55f),
                SpeedRampPoint(1f, 2.5f),
            )
            "Flash In" -> listOf(
                SpeedRampPoint(0f, 3.2f),
                SpeedRampPoint(0.35f, 1.0f),
                SpeedRampPoint(1f, 1.0f),
            )
            "Flash Out", "Ramp Out" -> listOf(
                SpeedRampPoint(0f, 1.0f),
                SpeedRampPoint(0.7f, 1.8f),
                SpeedRampPoint(1f, 0.4f),
            )
            else -> emptyList()
        }
        return replaceClip(doc, target.copy(speedRamp = points))
    }

    fun toggleReverse(doc: TimelineProjectDocument, clipId: String): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        return replaceClip(doc, target.copy(reversed = !target.reversed))
    }

    fun updateTransform(doc: TimelineProjectDocument, clipId: String, transform: ClipTransform): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        return replaceClip(doc, target.copy(transform = transform))
    }

    fun updateMask(doc: TimelineProjectDocument, clipId: String, mask: MaskConfig): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        return replaceClip(doc, target.copy(mask = mask))
    }

    fun updateColourGrade(doc: TimelineProjectDocument, clipId: String, grade: ColourGradeConfig): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        return replaceClip(doc, target.copy(colourGrade = grade))
    }

    fun updateAudioMix(doc: TimelineProjectDocument, clipId: String, mix: AudioMixConfig): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        return replaceClip(doc, target.copy(audioMix = mix))
    }

    fun updateTextConfig(doc: TimelineProjectDocument, clipId: String, textConfig: TextLayerConfig): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        return replaceClip(doc, target.copy(title = textConfig.text.take(24).ifBlank { target.title }, textConfig = textConfig))
    }

    fun addOrUpdateEffect(doc: TimelineProjectDocument, clipId: String, effect: EffectNode): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        val existingIdx = target.effects.indexOfFirst { it.id == effect.id }
        val nextEffects = if (existingIdx >= 0) {
            target.effects.toMutableList().apply { this[existingIdx] = effect }
        } else {
            target.effects + effect
        }
        return replaceClip(doc, target.copy(effects = nextEffects))
    }

    fun removeEffect(doc: TimelineProjectDocument, clipId: String, effectId: String): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        return replaceClip(doc, target.copy(effects = target.effects.filterNot { it.id == effectId }))
    }

    fun setTransition(doc: TimelineProjectDocument, clipId: String, transitionName: String, durationMs: Long): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        return replaceClip(doc, target.copy(transitionInName = transitionName, transitionInMs = durationMs.coerceIn(0L, target.durationMs / 2)))
    }

    fun addKeyframe(
        doc: TimelineProjectDocument,
        clipId: String,
        property: KeyframeProperty,
        timeOffsetMs: Long,
        value: Float,
        interpolation: InterpolationMode = InterpolationMode.BEZIER,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        val clampedTime = timeOffsetMs.coerceIn(0L, target.durationMs)
        val filtered = target.keyframes.filterNot { it.property == property && abs(it.timeOffsetMs - clampedTime) < 60L }
        val newPoint = KeyframePoint(
            property = property,
            timeOffsetMs = clampedTime,
            value = value,
            interpolation = interpolation,
        )
        val sorted = (filtered + newPoint).sortedBy { it.timeOffsetMs }
        return replaceClip(doc, target.copy(keyframes = sorted))
    }

    fun deleteKeyframe(
        doc: TimelineProjectDocument,
        clipId: String,
        keyframeId: String,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        return replaceClip(doc, target.copy(keyframes = target.keyframes.filterNot { it.id == keyframeId }))
    }

    fun updateKeyframeHandles(
        doc: TimelineProjectDocument,
        clipId: String,
        keyframeId: String,
        handleInY: Float,
        handleOutY: Float,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        val updatedKfs = target.keyframes.map {
            if (it.id == keyframeId) {
                it.copy(
                    handleInY = handleInY.coerceIn(0f, 1f),
                    handleOutY = handleOutY.coerceIn(0f, 1f),
                )
            } else {
                it
            }
        }
        return replaceClip(doc, target.copy(keyframes = updatedKfs))
    }

    fun copyClipKeyframes(doc: TimelineProjectDocument, clipId: String): List<KeyframePoint> {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return emptyList()
        return target.keyframes
    }

    fun pasteClipKeyframes(
        doc: TimelineProjectDocument,
        targetClipId: String,
        copied: List<KeyframePoint>,
    ): TimelineProjectDocument {
        if (copied.isEmpty()) return doc
        val target = doc.clips.firstOrNull { it.id == targetClipId } ?: return doc
        val pasted = copied.map {
            it.copy(
                id = UUID.randomUUID().toString(),
                timeOffsetMs = it.timeOffsetMs.coerceIn(0L, target.durationMs),
            )
        }
        val merged = (target.keyframes + pasted)
            .distinctBy { "${it.property.name}_${it.timeOffsetMs / 60L}" }
            .sortedBy { it.timeOffsetMs }
        return replaceClip(doc, target.copy(keyframes = merged))
    }

    fun applyEffectToClips(
        doc: TimelineProjectDocument,
        clipIds: Set<String>,
        effect: EffectNode,
    ): TimelineProjectDocument {
        if (clipIds.isEmpty()) return doc
        val nextClips = doc.clips.map { clip ->
            if (clip.id !in clipIds) clip
            else {
                val node = effect.copy(id = UUID.randomUUID().toString())
                val filtered = clip.effects.filterNot { it.type == effect.type }
                clip.copy(effects = filtered + node)
            }
        }
        return doc.copy(clips = nextClips, revision = doc.revision + 1)
    }

    fun updateSpeedRampPoints(
        doc: TimelineProjectDocument,
        clipId: String,
        points: List<SpeedRampPoint>,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        val normalized = points.sortedBy { it.timeFraction.coerceIn(0f, 1f) }
        return replaceClip(doc, target.copy(speedRamp = normalized))
    }

    fun detachAudioFromVideoClip(
        doc: TimelineProjectDocument,
        videoClipId: String,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == videoClipId } ?: return doc
        if (target.mediaType != TrackType.VIDEO || target.mediaUri == null) return doc
        val audioTrackId = doc.tracks.firstOrNull { it.type == TrackType.AUDIO && !it.locked }?.id ?: return doc
        val audioClip = TimelineClip(
            trackId = audioTrackId,
            title = "${target.title} (Audio)",
            mediaUri = target.mediaUri,
            mediaType = TrackType.AUDIO,
            startTimeMs = target.startTimeMs,
            durationMs = target.durationMs,
            sourceTrimStartMs = target.sourceTrimStartMs,
            sourceTotalDurationMs = target.sourceTotalDurationMs,
            audioMix = target.audioMix.copy(muted = false),
        )
        val mutedVideo = target.copy(audioMix = target.audioMix.copy(muted = true))
        val nextClips = doc.clips.map { if (it.id == target.id) mutedVideo else it } + audioClip
        return doc.copy(clips = nextClips, revision = doc.revision + 1)
    }

    fun evaluateKeyframeValue(
        keyframes: List<KeyframePoint>,
        property: KeyframeProperty,
        timeOffsetMs: Long,
        defaultValue: Float,
    ): Float {
        val points = keyframes.filter { it.property == property }.sortedBy { it.timeOffsetMs }
        if (points.isEmpty()) return defaultValue
        if (timeOffsetMs <= points.first().timeOffsetMs) return points.first().value
        if (timeOffsetMs >= points.last().timeOffsetMs) return points.last().value

        for (i in 0 until points.size - 1) {
            val a = points[i]
            val b = points[i + 1]
            if (timeOffsetMs in a.timeOffsetMs..b.timeOffsetMs) {
                if (a.interpolation == InterpolationMode.HOLD) return a.value
                val span = (b.timeOffsetMs - a.timeOffsetMs).coerceAtLeast(1L).toFloat()
                val t = ((timeOffsetMs - a.timeOffsetMs) / span).coerceIn(0f, 1f)
                val eased = when (a.interpolation) {
                    InterpolationMode.LINEAR -> t
                    InterpolationMode.HOLD -> 0f
                    InterpolationMode.BEZIER -> cubicBezierEase(t, a.handleOutY, b.handleInY)
                }
                return a.value + (b.value - a.value) * eased
            }
        }
        return defaultValue
    }

    private fun cubicBezierEase(t: Float, p1: Float, p2: Float): Float {
        val u = 1f - t
        return (3f * u * u * t * p1) + (3f * u * t * t * p2) + (t * t * t)
    }

    fun toggleTrackFlag(
        doc: TimelineProjectDocument,
        trackId: String,
        flag: String,
    ): TimelineProjectDocument {
        val tracks = doc.tracks.map { track ->
            if (track.id != trackId) track
            else when (flag) {
                "LOCK" -> track.copy(locked = !track.locked)
                "HIDE" -> track.copy(hidden = !track.hidden)
                "MUTE" -> track.copy(muted = !track.muted)
                "SOLO" -> track.copy(solo = !track.solo)
                else -> track
            }
        }
        return doc.copy(tracks = tracks, revision = doc.revision + 1)
    }

    fun renameTrack(doc: TimelineProjectDocument, trackId: String, name: String): TimelineProjectDocument {
        val clean = name.trim().take(24)
        if (clean.isEmpty()) return doc
        return doc.copy(
            tracks = doc.tracks.map { if (it.id == trackId) it.copy(name = clean) else it },
            revision = doc.revision + 1,
        )
    }

    fun moveTrack(doc: TimelineProjectDocument, trackId: String, direction: Int): TimelineProjectDocument {
        val ordered = doc.tracks.sortedBy { it.orderIndex }.toMutableList()
        val idx = ordered.indexOfFirst { it.id == trackId }
        val nextIdx = idx + direction
        if (idx < 0 || nextIdx !in ordered.indices) return doc
        val item = ordered.removeAt(idx)
        ordered.add(nextIdx, item)
        val reindexed = ordered.mapIndexed { i, t -> t.copy(orderIndex = i) }
        return doc.copy(tracks = reindexed, revision = doc.revision + 1)
    }

    fun addTrack(doc: TimelineProjectDocument, type: TrackType): TimelineProjectDocument {
        val count = doc.tracks.count { it.type == type } + 1
        val newTrack = TimelineTrack(
            name = "${type.label} $count",
            type = type,
            orderIndex = doc.tracks.size,
        )
        return doc.copy(tracks = doc.tracks + newTrack, revision = doc.revision + 1)
    }

    fun addMarker(doc: TimelineProjectDocument, timeMs: Long, label: String, isBeat: Boolean): TimelineProjectDocument {
        val marker = TimelineMarker(
            timeMs = timeMs.coerceAtLeast(0L),
            label = label.ifBlank { if (isBeat) "Beat" else "Marker" },
            isBeatMarker = isBeat,
            accentColorHex = if (isBeat) 0xFF8B5CF6 else 0xFF38BDF8,
        )
        return doc.copy(markers = (doc.markers + marker).sortedBy { it.timeMs }, revision = doc.revision + 1)
    }

    fun createNestedSequence(doc: TimelineProjectDocument, clipIds: Set<String>, name: String): TimelineProjectDocument {
        val selected = doc.clips.filter { it.id in clipIds }
        if (selected.size < 2) return doc
        val minStart = selected.minOf { it.startTimeMs }
        val maxEnd = selected.maxOf { it.startTimeMs + it.durationMs }
        val seq = NestedSequence(
            name = name.ifBlank { "Comp ${doc.nestedSequences.size + 1}" },
            clipIds = selected.map { it.id },
            durationMs = (maxEnd - minStart).coerceAtLeast(MIN_CLIP_DURATION_MS),
        )
        val groupId = seq.id
        val groupedClips = doc.clips.map { if (it.id in clipIds) it.copy(groupId = groupId) else it }
        return doc.copy(
            clips = groupedClips,
            nestedSequences = doc.nestedSequences + seq,
            revision = doc.revision + 1,
        )
    }

    fun applyAmvBeatPreset(
        doc: TimelineProjectDocument,
        clipId: String,
        presetName: String,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        val fx = when (presetName) {
            "Impact Frame" -> listOf(
                EffectNode(type = EffectType.IMPACT_FRAME, intensity = 0.8f),
                EffectNode(type = EffectType.ANIME_SHAKE, intensity = 0.65f),
            )
            "Manga Flash" -> listOf(
                EffectNode(type = EffectType.MANGA_FLASH, intensity = 0.85f),
                EffectNode(type = EffectType.SPEED_LINES, intensity = 0.6f),
            )
            "Anime RGB Shake" -> listOf(
                EffectNode(type = EffectType.ANIME_SHAKE, intensity = 0.7f),
                EffectNode(type = EffectType.RGB_SPLIT, intensity = 0.6f),
                EffectNode(type = EffectType.GLOW, intensity = 0.45f),
            )
            "Velocity Glow" -> listOf(
                EffectNode(type = EffectType.ZOOM_BLUR, intensity = 0.55f),
                EffectNode(type = EffectType.BLOOM, intensity = 0.6f),
            )
            else -> target.effects
        }
        val withFx = target.copy(effects = (target.effects + fx).distinctBy { it.type })
        return replaceClip(doc, withFx)
    }

    fun moveEffect(
        doc: TimelineProjectDocument,
        clipId: String,
        effectId: String,
        direction: Int,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        val mutable = target.effects.toMutableList()
        val idx = mutable.indexOfFirst { it.id == effectId }
        val nextIdx = idx + direction
        if (idx < 0 || nextIdx !in mutable.indices) return doc
        val item = mutable.removeAt(idx)
        mutable.add(nextIdx, item)
        return replaceClip(doc, target.copy(effects = mutable))
    }

    fun resetEffect(
        doc: TimelineProjectDocument,
        clipId: String,
        effectId: String,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        val updatedFx = target.effects.map { fx ->
            if (fx.id == effectId) fx.copy(intensity = fx.type.defaultIntensity, paramA = 0.5f, paramB = 0.5f, enabled = true) else fx
        }
        return replaceClip(doc, target.copy(effects = updatedFx))
    }

    fun pasteEffectStack(
        doc: TimelineProjectDocument,
        clipId: String,
        stack: List<EffectNode>,
    ): TimelineProjectDocument {
        if (stack.isEmpty()) return doc
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        val freshNodes = stack.map { it.copy(id = UUID.randomUUID().toString()) }
        val merged = (target.effects.filterNot { ex -> freshNodes.any { it.type == ex.type } }) + freshNodes
        return replaceClip(doc, target.copy(effects = merged))
    }

    fun replaceClipMedia(
        doc: TimelineProjectDocument,
        clipId: String,
        newTitle: String,
        newMediaUri: String,
        newMediaType: TrackType,
        newTotalDurationMs: Long,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        val updated = target.copy(
            title = newTitle.ifBlank { target.title },
            mediaUri = newMediaUri,
            mediaType = newMediaType,
            sourceTrimStartMs = 0L,
            sourceTotalDurationMs = newTotalDurationMs.coerceAtLeast(target.durationMs),
        )
        return replaceClip(doc, updated)
    }

    fun addAdjustmentClip(
        doc: TimelineProjectDocument,
        atTimeMs: Long,
        durationMs: Long = 3_000L,
        title: String = "Adjustment Layer",
    ): TimelineProjectDocument {
        val fxTrackId = doc.tracks.firstOrNull { it.type == TrackType.EFFECT && !it.locked }?.id
            ?: return addTrack(doc, TrackType.EFFECT).let { withTrk ->
                val newTrkId = withTrk.tracks.last { it.type == TrackType.EFFECT }.id
                addClip(
                    doc = withTrk,
                    trackId = newTrkId,
                    title = title,
                    mediaUri = null,
                    mediaType = TrackType.EFFECT,
                    durationMs = durationMs,
                    atTimeMs = atTimeMs,
                )
            }
        return addClip(
            doc = doc,
            trackId = fxTrackId,
            title = title,
            mediaUri = null,
            mediaType = TrackType.EFFECT,
            durationMs = durationMs,
            atTimeMs = atTimeMs,
        )
    }

    fun closeTimelineGaps(
        doc: TimelineProjectDocument,
        trackId: String = "track_v1",
    ): TimelineProjectDocument {
        if (isTrackLocked(doc, trackId)) return doc
        val laneClips = doc.clips.filter { it.trackId == trackId }.sortedBy { it.startTimeMs }
        if (laneClips.isEmpty()) return doc
        var cursor = 0L
        val packed = mutableMapOf<String, Long>()
        laneClips.forEach { clip ->
            packed[clip.id] = cursor
            cursor += clip.durationMs
        }
        val nextClips = doc.clips.map { clip ->
            val newStart = packed[clip.id]
            if (newStart != null) clip.copy(startTimeMs = newStart) else clip
        }
        return doc.copy(clips = nextClips, revision = doc.revision + 1)
    }

    fun applyAnimationBlueprint(
        doc: TimelineProjectDocument,
        clipId: String,
        blueprint: com.example.core.model.AnimationBlueprintPayload,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        val srcDur = blueprint.sourceDurationMs.coerceAtLeast(1L).toFloat()
        val scaledKfs = blueprint.keyframes.map { kf ->
            val frac = (kf.timeOffsetMs.toFloat() / srcDur).coerceIn(0f, 1f)
            kf.copy(
                id = UUID.randomUUID().toString(),
                timeOffsetMs = (target.durationMs * frac).toLong().coerceIn(0L, target.durationMs),
            )
        }
        val updated = target.copy(
            transform = blueprint.transform,
            keyframes = scaledKfs,
            speedRamp = blueprint.speedRamp,
        )
        return replaceClip(doc, updated)
    }

    fun blendModeComposeHint(mode: BlendModeType): String = when (mode) {
        BlendModeType.NORMAL -> "Standard alpha over"
        BlendModeType.MULTIPLY -> "Darkens shadows & ink"
        BlendModeType.SCREEN -> "Additive light & flares"
        BlendModeType.ADD -> "Linear energy glow"
        BlendModeType.OVERLAY -> "High-contrast compositing"
    }

    fun nudgeClip(
        doc: TimelineProjectDocument,
        clipId: String,
        deltaMs: Long,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        val nextStart = (target.startTimeMs + deltaMs).coerceAtLeast(0L)
        return replaceClip(doc, target.copy(startTimeMs = nextStart))
    }

    fun alignClipToPlayhead(
        doc: TimelineProjectDocument,
        clipId: String,
        playheadMs: Long,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        return replaceClip(doc, target.copy(startTimeMs = playheadMs.coerceAtLeast(0L)))
    }

    fun moveClipToAdjacentTrack(
        doc: TimelineProjectDocument,
        clipId: String,
        direction: Int,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        val ordered = doc.tracks.sortedBy { it.orderIndex }
        val currentIdx = ordered.indexOfFirst { it.id == target.trackId }
        if (currentIdx < 0) return doc
        fun compatible(a: TrackType, b: TrackType): Boolean =
            a == b || (a in setOf(TrackType.VIDEO, TrackType.OVERLAY, TrackType.IMAGE) && b in setOf(TrackType.VIDEO, TrackType.OVERLAY, TrackType.IMAGE))

        var cursor = currentIdx + direction
        while (cursor in ordered.indices) {
            val candidate = ordered[cursor]
            if (!candidate.locked && compatible(candidate.type, target.mediaType)) {
                return replaceClip(doc, target.copy(trackId = candidate.id))
            }
            cursor += direction
        }
        return doc
    }

    fun trimStartToPlayhead(
        doc: TimelineProjectDocument,
        clipId: String,
        playheadMs: Long,
        ripple: Boolean = false,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        val maxStart = target.startTimeMs + target.durationMs - MIN_CLIP_DURATION_MS
        val clampedPlayhead = playheadMs.coerceIn(target.startTimeMs, maxStart)
        val trimmedDelta = clampedPlayhead - target.startTimeMs
        if (trimmedDelta <= 0L) return doc

        val updated = target.copy(
            startTimeMs = if (ripple) target.startTimeMs else clampedPlayhead,
            sourceTrimStartMs = target.sourceTrimStartMs + (trimmedDelta * target.speed).toLong(),
            durationMs = (target.durationMs - trimmedDelta).coerceAtLeast(MIN_CLIP_DURATION_MS),
            keyframes = target.keyframes
                .filter { it.timeOffsetMs >= trimmedDelta }
                .map { it.copy(timeOffsetMs = it.timeOffsetMs - trimmedDelta) },
        )
        val nextClips = doc.clips.map { clip ->
            when {
                clip.id == clipId -> updated
                ripple && clip.trackId == target.trackId && clip.startTimeMs > target.startTimeMs ->
                    clip.copy(startTimeMs = (clip.startTimeMs - trimmedDelta).coerceAtLeast(0L))
                else -> clip
            }
        }
        return doc.copy(clips = nextClips, revision = doc.revision + 1)
    }

    fun trimEndToPlayhead(
        doc: TimelineProjectDocument,
        clipId: String,
        playheadMs: Long,
        ripple: Boolean = false,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        val minEnd = target.startTimeMs + MIN_CLIP_DURATION_MS
        val maxEnd = target.startTimeMs + target.durationMs
        val clampedPlayhead = playheadMs.coerceIn(minEnd, maxEnd)
        val removedMs = maxEnd - clampedPlayhead
        if (removedMs <= 0L) return doc

        val newDuration = (clampedPlayhead - target.startTimeMs).coerceAtLeast(MIN_CLIP_DURATION_MS)
        val updated = target.copy(
            durationMs = newDuration,
            keyframes = target.keyframes.filter { it.timeOffsetMs <= newDuration },
        )
        val nextClips = doc.clips.map { clip ->
            when {
                clip.id == clipId -> updated
                ripple && clip.trackId == target.trackId && clip.startTimeMs > target.startTimeMs ->
                    clip.copy(startTimeMs = (clip.startTimeMs - removedMs).coerceAtLeast(0L))
                else -> clip
            }
        }
        return doc.copy(clips = nextClips, revision = doc.revision + 1)
    }

    fun splitAllTracksAt(
        doc: TimelineProjectDocument,
        atMs: Long,
    ): TimelineProjectDocument {
        var next = doc
        val targetIds = doc.clips.filter { clip ->
            !isTrackLocked(doc, clip.trackId) &&
                atMs > clip.startTimeMs + MIN_CLIP_DURATION_MS &&
                atMs < clip.startTimeMs + clip.durationMs - MIN_CLIP_DURATION_MS
        }.map { it.id }
        targetIds.forEach { id ->
            next = splitClipAt(next, id, atMs)
        }
        return next
    }

    fun extractLoopRange(doc: TimelineProjectDocument): TimelineProjectDocument {
        if (doc.loopEndMs <= doc.loopStartMs + 50L) return doc
        val rangeStart = doc.loopStartMs
        val rangeEnd = doc.loopEndMs
        val rangeLen = rangeEnd - rangeStart
        val updatedClips = mutableListOf<TimelineClip>()

        doc.clips.forEach { clip ->
            if (isTrackLocked(doc, clip.trackId)) {
                updatedClips.add(clip)
                return@forEach
            }
            val clipEnd = clip.startTimeMs + clip.durationMs
            when {
                clipEnd <= rangeStart -> updatedClips.add(clip)
                clip.startTimeMs >= rangeEnd -> {
                    updatedClips.add(
                        if (doc.rippleModeEnabled) {
                            clip.copy(startTimeMs = (clip.startTimeMs - rangeLen).coerceAtLeast(0L))
                        } else clip
                    )
                }
                clip.startTimeMs >= rangeStart && clipEnd <= rangeEnd -> {
                    // Fully inside loop range -> removed
                }
                clip.startTimeMs < rangeStart && clipEnd > rangeEnd -> {
                    // Spans across entire loop range -> split and keep outer halves
                    val leftDur = (rangeStart - clip.startTimeMs).coerceAtLeast(MIN_CLIP_DURATION_MS)
                    val rightDur = (clipEnd - rangeEnd).coerceAtLeast(MIN_CLIP_DURATION_MS)
                    val left = clip.copy(durationMs = leftDur)
                    val rightStart = if (doc.rippleModeEnabled) rangeStart else rangeEnd
                    val right = clip.copy(
                        id = UUID.randomUUID().toString(),
                        title = "${clip.title} (2)",
                        startTimeMs = rightStart,
                        durationMs = rightDur,
                        sourceTrimStartMs = clip.sourceTrimStartMs + ((rangeEnd - clip.startTimeMs) * clip.speed).toLong(),
                    )
                    updatedClips.add(left)
                    updatedClips.add(right)
                }
                clip.startTimeMs < rangeStart -> {
                    updatedClips.add(clip.copy(durationMs = (rangeStart - clip.startTimeMs).coerceAtLeast(MIN_CLIP_DURATION_MS)))
                }
                else -> {
                    val trimHead = rangeEnd - clip.startTimeMs
                    val remain = (clipEnd - rangeEnd).coerceAtLeast(MIN_CLIP_DURATION_MS)
                    updatedClips.add(
                        clip.copy(
                            startTimeMs = if (doc.rippleModeEnabled) rangeStart else rangeEnd,
                            durationMs = remain,
                            sourceTrimStartMs = clip.sourceTrimStartMs + (trimHead * clip.speed).toLong(),
                        )
                    )
                }
            }
        }
        return doc.copy(clips = updatedClips, revision = doc.revision + 1)
    }

    fun deleteTrack(doc: TimelineProjectDocument, trackId: String): TimelineProjectDocument {
        if (doc.tracks.size <= 1 || trackId == "track_v1") return doc
        val remainingTracks = doc.tracks
            .filterNot { it.id == trackId }
            .sortedBy { it.orderIndex }
            .mapIndexed { idx, t -> t.copy(orderIndex = idx) }
        val remainingClips = doc.clips.filterNot { it.trackId == trackId }
        return doc.copy(tracks = remainingTracks, clips = remainingClips, revision = doc.revision + 1)
    }

    fun clearAllSoloAndMute(doc: TimelineProjectDocument): TimelineProjectDocument {
        return doc.copy(
            tracks = doc.tracks.map { it.copy(muted = false, solo = false) },
            revision = doc.revision + 1,
        )
    }

    fun deleteMarker(doc: TimelineProjectDocument, markerId: String): TimelineProjectDocument {
        return doc.copy(
            markers = doc.markers.filterNot { it.id == markerId },
            revision = doc.revision + 1,
        )
    }

    fun autoAlignClipsToBeatGrid(
        doc: TimelineProjectDocument,
        trackId: String = "track_v1",
    ): TimelineProjectDocument {
        if (isTrackLocked(doc, trackId)) return doc
        val beats = doc.markers.filter { it.isBeatMarker }.map { it.timeMs }.sorted()
        val laneClips = doc.clips.filter { it.trackId == trackId }.sortedBy { it.startTimeMs }
        if (laneClips.isEmpty()) return doc

        val beatStepMs = (60_000.0 / doc.bpm.coerceIn(40f, 240f)).toLong().coerceAtLeast(260L)
        val gridPoints = if (beats.size >= 2) beats else (0..64).map { it * beatStepMs }

        var cursor = gridPoints.firstOrNull() ?: 0L
        val alignedById = mutableMapOf<String, Pair<Long, Long>>()
        laneClips.forEachIndexed { idx, clip ->
            val startBeat = gridPoints.minByOrNull { abs(it - cursor) } ?: cursor
            val nextBeat = gridPoints.firstOrNull { it > startBeat + MIN_CLIP_DURATION_MS }
                ?: (startBeat + clip.durationMs.coerceAtLeast(beatStepMs))
            val dur = if (idx < laneClips.lastIndex) {
                (nextBeat - startBeat).coerceAtLeast(MIN_CLIP_DURATION_MS)
            } else {
                clip.durationMs.coerceAtLeast(MIN_CLIP_DURATION_MS)
            }
            alignedById[clip.id] = startBeat to dur
            cursor = startBeat + dur
        }
        val nextClips = doc.clips.map { clip ->
            val spec = alignedById[clip.id]
            if (spec != null) clip.copy(startTimeMs = spec.first, durationMs = spec.second) else clip
        }
        return doc.copy(clips = nextClips, revision = doc.revision + 1)
    }

    fun reverseClipKeyframes(doc: TimelineProjectDocument, clipId: String): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (target.keyframes.isEmpty()) return doc
        val reversed = target.keyframes.map { kf ->
            kf.copy(timeOffsetMs = (target.durationMs - kf.timeOffsetMs).coerceIn(0L, target.durationMs))
        }.sortedBy { it.timeOffsetMs }
        return replaceClip(doc, target.copy(keyframes = reversed))
    }

    fun applyMotionPreset(
        doc: TimelineProjectDocument,
        clipId: String,
        presetName: String,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        val dur = target.durationMs.coerceAtLeast(MIN_CLIP_DURATION_MS)
        val kfs = when (presetName) {
            "Ken Burns In" -> listOf(
                KeyframePoint(property = KeyframeProperty.SCALE, timeOffsetMs = 0L, value = 1.0f),
                KeyframePoint(property = KeyframeProperty.SCALE, timeOffsetMs = dur, value = 1.24f),
            )
            "Ken Burns Out" -> listOf(
                KeyframePoint(property = KeyframeProperty.SCALE, timeOffsetMs = 0L, value = 1.26f),
                KeyframePoint(property = KeyframeProperty.SCALE, timeOffsetMs = dur, value = 1.0f),
            )
            "Pop-In Bounce" -> listOf(
                KeyframePoint(property = KeyframeProperty.SCALE, timeOffsetMs = 0L, value = 0.65f),
                KeyframePoint(property = KeyframeProperty.SCALE, timeOffsetMs = (dur * 0.18f).toLong().coerceAtLeast(80L), value = 1.12f),
                KeyframePoint(property = KeyframeProperty.SCALE, timeOffsetMs = (dur * 0.34f).toLong().coerceAtLeast(150L), value = 1.0f),
            )
            "Slide In Left" -> listOf(
                KeyframePoint(property = KeyframeProperty.POS_X, timeOffsetMs = 0L, value = -0.75f),
                KeyframePoint(property = KeyframeProperty.POS_X, timeOffsetMs = (dur * 0.25f).toLong().coerceAtLeast(120L), value = 0f),
            )
            "Fade In & Out" -> listOf(
                KeyframePoint(property = KeyframeProperty.OPACITY, timeOffsetMs = 0L, value = 0f),
                KeyframePoint(property = KeyframeProperty.OPACITY, timeOffsetMs = (dur * 0.15f).toLong().coerceAtLeast(80L), value = 1f),
                KeyframePoint(property = KeyframeProperty.OPACITY, timeOffsetMs = (dur * 0.85f).toLong().coerceAtLeast(160L), value = 1f),
                KeyframePoint(property = KeyframeProperty.OPACITY, timeOffsetMs = dur, value = 0f),
            )
            "Continuous Spin" -> listOf(
                KeyframePoint(property = KeyframeProperty.ROTATION, timeOffsetMs = 0L, value = 0f, interpolation = InterpolationMode.LINEAR),
                KeyframePoint(property = KeyframeProperty.ROTATION, timeOffsetMs = dur, value = 360f, interpolation = InterpolationMode.LINEAR),
            )
            else -> target.keyframes
        }
        return replaceClip(doc, target.copy(keyframes = kfs))
    }

    fun duplicateClipAsOverlay(doc: TimelineProjectDocument, clipId: String): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        val overlayTrack = doc.tracks.firstOrNull { it.type == TrackType.OVERLAY && !it.locked }
            ?: return addTrack(doc, TrackType.OVERLAY).let { withTrk ->
                val trkId = withTrk.tracks.last { it.type == TrackType.OVERLAY }.id
                val overlayCopy = target.copy(
                    id = UUID.randomUUID().toString(),
                    trackId = trkId,
                    title = "${target.title} [PiP]",
                    transform = target.transform.copy(scaleX = 0.42f, scaleY = 0.42f, posX = 0.48f, posY = -0.45f),
                    keyframes = target.keyframes.map { it.copy(id = UUID.randomUUID().toString()) },
                    effects = target.effects.map { it.copy(id = UUID.randomUUID().toString()) },
                )
                withTrk.copy(clips = withTrk.clips + overlayCopy, revision = withTrk.revision + 1)
            }
        val overlayCopy = target.copy(
            id = UUID.randomUUID().toString(),
            trackId = overlayTrack.id,
            title = "${target.title} [PiP]",
            transform = target.transform.copy(scaleX = 0.42f, scaleY = 0.42f, posX = 0.48f, posY = -0.45f),
            keyframes = target.keyframes.map { it.copy(id = UUID.randomUUID().toString()) },
            effects = target.effects.map { it.copy(id = UUID.randomUUID().toString()) },
        )
        return doc.copy(clips = doc.clips + overlayCopy, revision = doc.revision + 1)
    }

    fun toggleClipEffectsBypass(doc: TimelineProjectDocument, clipId: String): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        return replaceClip(doc, target.copy(effectsBypassed = !target.effectsBypassed))
    }

    fun clearClipEffects(doc: TimelineProjectDocument, clipId: String): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        return replaceClip(doc, target.copy(effects = emptyList(), effectsBypassed = false))
    }

    fun applyShaderRecipe(
        doc: TimelineProjectDocument,
        clipId: String,
        recipeName: String,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        val nodes = when (recipeName) {
            "AMV Cyberpunk" -> listOf(
                EffectNode(type = EffectType.GLOW, intensity = 0.6f, paramA = 0.45f, paramB = 0.7f),
                EffectNode(type = EffectType.ANAMORPHIC_STREAK, intensity = 0.55f, paramA = 0.6f, paramB = 0.5f),
                EffectNode(type = EffectType.CHROMATIC_ABERRATION, intensity = 0.45f, paramA = 0.55f, paramB = 0.5f),
            )
            "Retro 90s OVA" -> listOf(
                EffectNode(type = EffectType.VHS_TAPE, intensity = 0.6f, paramA = 0.5f, paramB = 0.45f),
                EffectNode(type = EffectType.HALATION, intensity = 0.5f, paramA = 0.6f, paramB = 0.55f),
                EffectNode(type = EffectType.GRAIN, intensity = 0.38f, paramA = 0.5f, paramB = 0.5f),
            )
            "Clean Cinema" -> listOf(
                EffectNode(type = EffectType.SHARPEN, intensity = 0.35f, paramA = 0.5f, paramB = 0.45f),
                EffectNode(type = EffectType.VIGNETTE, intensity = 0.42f, paramA = 0.55f, paramB = 0.5f),
                EffectNode(type = EffectType.HALATION, intensity = 0.25f, paramA = 0.4f, paramB = 0.4f),
            )
            "Manga Ink Pro" -> listOf(
                EffectNode(type = EffectType.CROSS_HATCH, intensity = 0.6f, paramA = 0.5f, paramB = 0.65f),
                EffectNode(type = EffectType.SPEED_LINES, intensity = 0.55f, paramA = 0.6f, paramB = 0.4f),
                EffectNode(type = EffectType.MANGA_FLASH, intensity = 0.45f, paramA = 0.5f, paramB = 0.5f),
            )
            "Vaporwave Dream" -> listOf(
                EffectNode(type = EffectType.VAPORWAVE, intensity = 0.7f, paramA = 0.65f, paramB = 0.5f),
                EffectNode(type = EffectType.DREAMY_SOFT, intensity = 0.5f, paramA = 0.6f, paramB = 0.5f),
                EffectNode(type = EffectType.SCANLINES, intensity = 0.35f, paramA = 0.45f, paramB = 0.5f),
            )
            else -> target.effects
        }
        return replaceClip(doc, target.copy(effects = nodes, effectsBypassed = false))
    }

    fun toggleBeatMarkerAt(
        doc: TimelineProjectDocument,
        timeMs: Long,
        toleranceMs: Long = 220L,
        label: String = "Beat",
    ): Pair<TimelineProjectDocument, Boolean> {
        val existing = doc.markers.firstOrNull { it.isBeatMarker && abs(it.timeMs - timeMs) <= toleranceMs }
        return if (existing != null) {
            deleteMarker(doc, existing.id) to false
        } else {
            val newMarker = TimelineMarker(
                timeMs = timeMs.coerceAtLeast(0L),
                label = label,
                isBeatMarker = true,
                accentColorHex = 0xFFFACC15,
            )
            val next = doc.copy(markers = (doc.markers + newMarker).sortedBy { it.timeMs }, revision = doc.revision + 1)
            next to true
        }
    }

    fun replaceBeatMarkers(
        doc: TimelineProjectDocument,
        timestampsMs: List<Long>,
        accentColorHex: Long = 0xFFFACC15,
    ): TimelineProjectDocument {
        val nonBeat = doc.markers.filterNot { it.isBeatMarker }
        val newBeats = timestampsMs.distinct().sorted().mapIndexed { idx, ts ->
            TimelineMarker(
                timeMs = ts.coerceAtLeast(0L),
                label = "B${idx + 1}",
                isBeatMarker = true,
                accentColorHex = accentColorHex,
            )
        }
        return doc.copy(markers = (nonBeat + newBeats).sortedBy { it.timeMs }, revision = doc.revision + 1)
    }

    fun clearAllBeatMarkers(doc: TimelineProjectDocument): TimelineProjectDocument =
        doc.copy(markers = doc.markers.filterNot { it.isBeatMarker }, revision = doc.revision + 1)

    fun autoCutAndFlashToBeats(
        doc: TimelineProjectDocument,
        addBeatFlash: Boolean = true,
        trackId: String = "track_v1",
    ): TimelineProjectDocument {
        if (isTrackLocked(doc, trackId)) return doc
        val beats = doc.markers.filter { it.isBeatMarker }.map { it.timeMs }.distinct().sorted()
        var working = doc
        // First split any video clips on target track at beat timestamps so single long clips auto-cut to beats
        beats.forEach { beatMs ->
            val spanningClip = working.clips.firstOrNull { clip ->
                clip.trackId == trackId &&
                    beatMs >= clip.startTimeMs + MIN_CLIP_DURATION_MS &&
                    beatMs <= clip.startTimeMs + clip.durationMs - MIN_CLIP_DURATION_MS
            }
            if (spanningClip != null) {
                working = splitClipAt(working, spanningClip.id, beatMs)
            }
        }
        val next = autoAlignClipsToBeatGrid(working, trackId)
        if (!addBeatFlash) return next
        val nextClips = next.clips.mapIndexed { idx, clip ->
            if (clip.trackId != trackId) clip
            else {
                val hasFlash = clip.effects.any { it.type == EffectType.FLASH || it.type == EffectType.IMPACT_FRAME }
                val flashNode = if (hasFlash) clip.effects else clip.effects + EffectNode(
                    type = if (idx % 2 == 0) EffectType.FLASH else EffectType.ANIME_SHAKE,
                    intensity = 0.55f,
                )
                clip.copy(
                    effects = flashNode,
                    transitionInName = if (idx > 0 && clip.transitionInName == "None") "Flash Cut" else clip.transitionInName,
                    transitionInMs = if (idx > 0 && clip.transitionInMs == 0L) 220L else clip.transitionInMs,
                )
            }
        }
        return next.copy(clips = nextClips, revision = next.revision + 1)
    }

    fun applyVoiceIsolation(
        doc: TimelineProjectDocument,
        clipId: String,
        enabled: Boolean,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        val m = target.audioMix
        val nextMix = if (enabled) {
            m.copy(
                voiceIsolated = true,
                eq60HzDb = -12f,
                eq250HzDb = -4f,
                eq1kHzDb = 3.5f,
                eq4kHzDb = 5f,
                eq12kHzDb = 1.5f,
                noiseGateThreshold = 0.08f,
                limiterEnabled = true,
            )
        } else {
            m.copy(
                voiceIsolated = false,
                eq60HzDb = 0f,
                eq250HzDb = 0f,
                eq1kHzDb = 0f,
                eq4kHzDb = 0f,
                eq12kHzDb = 0f,
                noiseGateThreshold = 0.02f,
            )
        }
        return replaceClip(doc, target.copy(audioMix = nextMix))
    }

    fun applyVoiceEffect(
        doc: TimelineProjectDocument,
        clipId: String,
        effectName: String,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        val m = target.audioMix
        val nextMix = when (effectName) {
            "Deep" -> m.copy(voiceEffectName = effectName, eq60HzDb = 7f, eq250HzDb = 4.5f, eq1kHzDb = -1.5f, eq4kHzDb = -4f, eq12kHzDb = -5f, reverbMix = 0.12f, limiterEnabled = true)
            "High" -> m.copy(voiceEffectName = effectName, eq60HzDb = -8f, eq250HzDb = -3f, eq1kHzDb = 3f, eq4kHzDb = 6f, eq12kHzDb = 6.5f, limiterEnabled = true)
            "Robot" -> m.copy(voiceEffectName = effectName, eq60HzDb = -6f, eq250HzDb = 2f, eq1kHzDb = 6f, eq4kHzDb = 4f, eq12kHzDb = -3f, delayMix = 0.45f, reverbMix = 0.15f, limiterEnabled = true)
            "Megaphone" -> m.copy(voiceEffectName = effectName, eq60HzDb = -12f, eq250HzDb = -6f, eq1kHzDb = 7f, eq4kHzDb = 5.5f, eq12kHzDb = -6f, delayMix = 0.12f, limiterEnabled = true)
            "Echo Hall" -> m.copy(voiceEffectName = effectName, eq60HzDb = 1f, eq250HzDb = 0f, eq1kHzDb = 1.5f, eq4kHzDb = 2.5f, eq12kHzDb = 3f, delayMix = 0.48f, reverbMix = 0.65f, limiterEnabled = true)
            "Lo-Fi Radio" -> m.copy(voiceEffectName = effectName, eq60HzDb = -9f, eq250HzDb = 2.5f, eq1kHzDb = 3f, eq4kHzDb = -4f, eq12kHzDb = -8f, noiseGateThreshold = 0.04f, reverbMix = 0.18f)
            else -> m.copy(voiceEffectName = "Original", eq60HzDb = 0f, eq250HzDb = 0f, eq1kHzDb = 0f, eq4kHzDb = 0f, eq12kHzDb = 0f, delayMix = 0f, reverbMix = 0f)
        }
        val nextSpeed = if (target.mediaType == TrackType.AUDIO) {
            when (effectName) {
                "Deep" -> 0.85f
                "High" -> 1.25f
                else -> 1f
            }
        } else {
            target.speed
        }
        return replaceClip(doc, target.copy(audioMix = nextMix, speed = nextSpeed))
    }

    fun generateTimedCaptions(
        doc: TimelineProjectDocument,
        rawLines: List<String>,
        startMs: Long = 0L,
        presetName: String = "Bold Subtitle",
        wordByWord: Boolean = true,
    ): TimelineProjectDocument {
        val cleanLines = rawLines.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanLines.isEmpty()) return doc
        val textTrack = doc.tracks.firstOrNull { it.type == TrackType.TEXT && !it.locked }?.id
            ?: return doc
        var cursorMs = startMs.coerceAtLeast(0L)
        var working = doc
        cleanLines.forEach { line ->
            val wordCount = line.split(Regex("\\s+")).size.coerceAtLeast(1)
            val durMs = (900L + wordCount * 360L).coerceIn(1_200L, 4_500L)
            val cfg = TextLayerConfig(
                text = line,
                animationPreset = presetName,
                wordByWordCaptions = wordByWord,
                verticalPosition = "LOWER_THIRD",
                fontSizeSp = if (presetName == "Manga Impact") 40f else 32f,
                accentColorHex = if (presetName == "Neon Karaoke") 0xFF00E5FF else 0xFF8B5CF6,
            )
            working = addClip(
                doc = working,
                trackId = textTrack,
                title = line.take(22),
                mediaUri = null,
                mediaType = TrackType.TEXT,
                durationMs = durMs,
                atTimeMs = cursorMs,
                textConfig = cfg,
            )
            cursorMs += durMs + 80L
        }
        return working
    }

    fun applyRetouchAndEnhance(
        doc: TimelineProjectDocument,
        clipId: String,
        skinSmooth: Float,
        clarity: Float,
        warmGlow: Float,
        motionBlur: Float,
        stabilizeCrop: Float,
    ): TimelineProjectDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        val updatedFx = target.effects
            .filterNot { it.type in setOf(EffectType.DREAMY_SOFT, EffectType.SHARPEN, EffectType.SUNSET_WARM, EffectType.MOTION_BLUR) }
            .toMutableList()
        if (skinSmooth > 0.05f) updatedFx.add(EffectNode(type = EffectType.DREAMY_SOFT, intensity = skinSmooth.coerceIn(0f, 1f)))
        if (clarity > 0.05f) updatedFx.add(EffectNode(type = EffectType.SHARPEN, intensity = clarity.coerceIn(0f, 1f)))
        if (warmGlow > 0.05f) updatedFx.add(EffectNode(type = EffectType.SUNSET_WARM, intensity = warmGlow.coerceIn(0f, 1f)))
        if (motionBlur > 0.05f) updatedFx.add(EffectNode(type = EffectType.MOTION_BLUR, intensity = motionBlur.coerceIn(0f, 1f)))

        val safeStab = stabilizeCrop.coerceIn(0f, 1f)
        val scaleBoost = 1f + safeStab * 0.14f
        val nextTransform = if (safeStab > 0.02f) {
            target.transform.copy(scaleX = maxOf(target.transform.scaleX, scaleBoost), scaleY = maxOf(target.transform.scaleY, scaleBoost))
        } else {
            target.transform
        }
        val nextGrade = if (skinSmooth > 0.1f || warmGlow > 0.1f) {
            target.colourGrade.copy(
                shadows = (warmGlow * 0.16f).coerceIn(-1f, 1f),
                vibrance = (clarity * 0.18f).coerceIn(-1f, 1f),
            )
        } else {
            target.colourGrade
        }
        return replaceClip(
            doc,
            target.copy(
                effects = updatedFx,
                transform = nextTransform,
                colourGrade = nextGrade,
                effectsBypassed = false,
            ),
        )
    }

    fun applyViralStylePreset(
        doc: TimelineProjectDocument,
        styleId: String,
    ): TimelineProjectDocument {
        val recipe: ViralStyleRecipe = KairoViralStyles.findById(styleId)
        val plan = AiDirectorPlan(
            editTitle = recipe.title,
            summary = recipe.subtitle,
            recommendedStyleId = recipe.id,
            aspectRatio = recipe.aspectRatio.label,
            targetBpm = recipe.defaultBpm.toInt(),
            cutIntensity = if (recipe.cutIntervalMs <= 460L) "RAPID_DROP" else if (recipe.cutIntervalMs <= 680L) "BALANCED" else "CHILL",
            useBeatCuts = recipe.cutIntervalMs > 0L,
            addBeatFlash = recipe.addBeatFlash,
            alternateMirrorFlips = recipe.alternateMirrorFlips,
            addGhostOverlay = recipe.addGhostOverlay,
            speedRampPreset = recipe.speedRampPreset,
            motionPreset = recipe.motionPreset,
            shaderEffects = recipe.shaderEffects.map { it.name },
            transitionName = recipe.transitionName,
            moodLutName = recipe.lutName,
            contrast = recipe.contrast.toDouble(),
            saturation = recipe.saturation.toDouble(),
            audioPreset = recipe.audioPreset,
            hookCaptionText = recipe.hookCaptionText,
            captionPreset = recipe.captionPreset,
        )
        return applyAiDirectorPlan(doc, plan, shadowsOverride = recipe.shadows, updateTitle = false)
    }

    fun applyAiDirectorPlan(
        doc: TimelineProjectDocument,
        plan: AiDirectorPlan,
        shadowsOverride: Float? = null,
        updateTitle: Boolean = true,
    ): TimelineProjectDocument {
        val targetRatio = AspectRatioPreset.entries.firstOrNull {
            it.label.equals(plan.aspectRatio.trim(), ignoreCase = true)
        } ?: doc.aspectRatio
        val (targetW, targetH) = when (targetRatio) {
            AspectRatioPreset.RATIO_16_9 -> 1920 to 1080
            AspectRatioPreset.RATIO_9_16 -> 1080 to 1920
            AspectRatioPreset.RATIO_1_1 -> 1080 to 1080
            AspectRatioPreset.RATIO_4_5 -> 1080 to 1350
            AspectRatioPreset.RATIO_21_9 -> 2520 to 1080
        }
        val safeBpm = plan.targetBpm.toFloat().coerceIn(80f, 180f)

        var working = doc.copy(
            title = if (updateTitle && plan.editTitle.isNotBlank()) plan.editTitle.trim().take(48) else doc.title,
            aspectRatio = targetRatio,
            targetWidth = targetW,
            targetHeight = targetH,
            bpm = safeBpm,
            isAmvProject = plan.cutIntensity == "RAPID_DROP" || doc.isAmvProject,
            targetFps = if (plan.cutIntensity == "RAPID_DROP") 60 else doc.targetFps,
        )

        val primaryTrackId = "track_v1"
        val existingBeats = working.markers.filter { it.isBeatMarker }.map { it.timeMs }.sorted()
        val rawStepMs = (60_000.0 / safeBpm).toLong().coerceIn(320L, 900L)
        val cutStepMs = when (plan.cutIntensity.uppercase()) {
            "RAPID_DROP" -> rawStepMs.coerceAtMost(520L)
            "CHILL" -> (rawStepMs * 2L).coerceAtMost(1_400L)
            else -> rawStepMs
        }

        if (plan.useBeatCuts && !isTrackLocked(working, primaryTrackId)) {
            val beatGrid = if (existingBeats.size >= 3) {
                existingBeats
            } else {
                val maxDur = working.clips
                    .filter { it.trackId == primaryTrackId }
                    .maxOfOrNull { it.startTimeMs + it.durationMs }
                    ?: working.totalDurationMs
                val count = ((maxDur / cutStepMs).toInt()).coerceIn(3, 28)
                (1..count).map { it * cutStepMs }
            }
            if (existingBeats.size < 3) {
                working = replaceBeatMarkers(working, beatGrid)
            }
            beatGrid.forEach { beatMs ->
                val spanning = working.clips.firstOrNull { clip ->
                    clip.trackId == primaryTrackId &&
                        beatMs >= clip.startTimeMs + 350L &&
                        beatMs <= clip.startTimeMs + clip.durationMs - 350L
                }
                if (spanning != null) {
                    working = splitClipAt(working, spanning.id, beatMs)
                }
            }
        }

        val resolvedShaders = plan.shaderEffects.mapNotNull { name ->
            runCatching { EffectType.valueOf(name.trim().uppercase()) }.getOrNull()
        }.ifEmpty {
            listOf(EffectType.ZOOM_BLUR, EffectType.CHROMATIC_ABERRATION, EffectType.VIGNETTE)
        }

        val safeContrast = plan.contrast.toFloat().coerceIn(0.8f, 1.55f)
        val safeSaturation = plan.saturation.toFloat().coerceIn(0.35f, 1.45f)
        val safeShadows = (shadowsOverride ?: -0.06f).coerceIn(-0.4f, 0.4f)

        val v1IdsInOrder = working.clips
            .filter { it.trackId == primaryTrackId && (it.mediaType == TrackType.VIDEO || it.mediaType == TrackType.IMAGE) }
            .sortedBy { it.startTimeMs }
            .map { it.id }

        v1IdsInOrder.forEachIndexed { idx, clipId ->
            working = applySpeedRampPreset(working, clipId, plan.speedRampPreset)
            working = applyMotionPreset(working, clipId, plan.motionPreset)
            val currentClip = working.clips.firstOrNull { it.id == clipId } ?: return@forEachIndexed

            val fxList = resolvedShaders.mapIndexed { fxIdx, fxType ->
                val baseIntensity = when (fxType) {
                    EffectType.ZOOM_BLUR, EffectType.RADIAL_BLUR -> 0.56f
                    EffectType.CHROMATIC_ABERRATION, EffectType.RGB_SPLIT -> 0.52f
                    EffectType.VIGNETTE -> 0.48f
                    EffectType.SHARPEN -> 0.44f
                    else -> fxType.defaultIntensity
                }
                EffectNode(
                    type = fxType,
                    intensity = if (fxIdx == 0) baseIntensity else (baseIntensity * 0.9f).coerceIn(0.25f, 0.9f),
                )
            }.toMutableList()

            if (plan.addBeatFlash && fxList.none { it.type == EffectType.FLASH || it.type == EffectType.IMPACT_FRAME }) {
                fxList.add(
                    EffectNode(
                        type = if (idx % 2 == 0) EffectType.FLASH else EffectType.ANIME_SHAKE,
                        intensity = 0.52f,
                    )
                )
            }

            val updatedClip = currentClip.copy(
                transform = currentClip.transform.copy(
                    flipHorizontal = if (plan.alternateMirrorFlips) idx % 2 == 1 else false,
                ),
                colourGrade = currentClip.colourGrade.copy(
                    contrast = safeContrast,
                    saturation = safeSaturation,
                    shadows = safeShadows,
                    lutName = plan.moodLutName.ifBlank { "Midnight" },
                ),
                effects = fxList.distinctBy { it.type },
                effectsBypassed = false,
                transitionInName = if (idx > 0) plan.transitionName.ifBlank { "Flash Cut" } else "None",
                transitionInMs = if (idx > 0) 180L else 0L,
            )
            working = replaceClip(working, updatedClip)
        }

        // Remove any prior auto-generated ghost overlay before adding a fresh one
        working = working.copy(
            clips = working.clips.filterNot { it.title.endsWith("[AI Ghost]") },
        )
        if (plan.addGhostOverlay && v1IdsInOrder.isNotEmpty()) {
            val anchor = working.clips.firstOrNull { it.id == v1IdsInOrder.first() }
            val overlayTrackId = working.tracks.firstOrNull { it.type == TrackType.OVERLAY && !it.locked }?.id
            if (anchor != null && overlayTrackId != null) {
                val ghostDuration = (working.totalDurationMs.coerceAtMost(anchor.durationMs * 2L)).coerceIn(600L, 2_800L)
                val ghostClip = anchor.copy(
                    id = UUID.randomUUID().toString(),
                    trackId = overlayTrackId,
                    title = "${anchor.title.take(14)} [AI Ghost]",
                    mediaType = TrackType.OVERLAY,
                    startTimeMs = anchor.startTimeMs,
                    durationMs = ghostDuration,
                    transform = anchor.transform.copy(
                        scaleX = 1.14f,
                        scaleY = 1.14f,
                        opacity = 0.42f,
                        flipHorizontal = !anchor.transform.flipHorizontal,
                        blendMode = BlendModeType.SCREEN,
                    ),
                    effects = listOf(
                        EffectNode(type = EffectType.DREAMY_SOFT, intensity = 0.48f),
                        EffectNode(type = EffectType.CHROMATIC_ABERRATION, intensity = 0.42f),
                    ),
                    keyframes = listOf(
                        KeyframePoint(property = KeyframeProperty.OPACITY, timeOffsetMs = 0L, value = 0.46f),
                        KeyframePoint(property = KeyframeProperty.OPACITY, timeOffsetMs = ghostDuration, value = 0.08f),
                    ),
                )
                working = working.copy(clips = working.clips + ghostClip)
            }
        }

        // Master audio EQ preset across active audio / unmuted video tracks
        val masteredClips = working.clips.map { clip ->
            if ((clip.mediaType == TrackType.AUDIO || clip.mediaType == TrackType.VIDEO) && !clip.audioMix.muted) {
                val m = clip.audioMix
                val nextMix = when (plan.audioPreset) {
                    "AMV Punch" -> m.copy(eq60HzDb = 4.5f, eq250HzDb = -2f, eq1kHzDb = 1.5f, eq4kHzDb = 3.5f, eq12kHzDb = 4f, limiterEnabled = true)
                    "Deep Sub" -> m.copy(eq60HzDb = 6f, eq250HzDb = 2.5f, eq1kHzDb = -1f, eq4kHzDb = -1f, eq12kHzDb = 0f, limiterEnabled = true)
                    "Vocal Clarity" -> m.copy(eq60HzDb = -5f, eq250HzDb = -1.5f, eq1kHzDb = 2.5f, eq4kHzDb = 4.5f, eq12kHzDb = 2f, limiterEnabled = true)
                    "Lo-Fi Warm" -> m.copy(eq60HzDb = 2f, eq250HzDb = 3f, eq1kHzDb = 0f, eq4kHzDb = -3.5f, eq12kHzDb = -6f, reverbMix = 0.25f)
                    "Arena Space" -> m.copy(eq60HzDb = 3f, eq250HzDb = 0f, eq1kHzDb = 1f, eq4kHzDb = 2.5f, eq12kHzDb = 3.5f, delayMix = 0.3f, reverbMix = 0.45f, limiterEnabled = true)
                    else -> m.copy(limiterEnabled = true)
                }
                clip.copy(audioMix = nextMix)
            } else {
                clip
            }
        }
        working = working.copy(clips = masteredClips)

        // Optional opening hook title
        val hookText = plan.hookCaptionText.trim()
        if (hookText.isNotEmpty()) {
            val textTrackId = working.tracks.firstOrNull { it.type == TrackType.TEXT && !it.locked }?.id
            if (textTrackId != null) {
                working = addClip(
                    doc = working,
                    trackId = textTrackId,
                    title = hookText.take(20),
                    mediaUri = null,
                    mediaType = TrackType.TEXT,
                    durationMs = 1_600L,
                    atTimeMs = 0L,
                    textConfig = TextLayerConfig(
                        text = hookText,
                        animationPreset = plan.captionPreset.ifBlank { "Manga Impact" },
                        wordByWordCaptions = true,
                        verticalPosition = "CENTER",
                        fontSizeSp = 38f,
                        accentColorHex = 0xFF00E5FF,
                    ),
                )
            }
        }

        return working.copy(revision = working.revision + 1)
    }

    fun applyViralEffectPreset(
        doc: TimelineProjectDocument,
        clipId: String?,
        preset: ViralEffectPreset,
        asAdjustmentLayer: Boolean = false,
        atTimeMs: Long = 0L,
        stackOnExisting: Boolean = false,
    ): TimelineProjectDocument {
        val nodes = preset.toEffectNodes()
        if (asAdjustmentLayer || clipId == null) {
            var next = addAdjustmentClip(
                doc = doc,
                atTimeMs = atTimeMs.coerceAtLeast(0L),
                durationMs = 2_600L,
                title = preset.name,
            )
            val created = next.clips.lastOrNull() ?: return next
            next = replaceClip(
                next,
                created.copy(
                    effects = nodes,
                    effectsBypassed = false,
                ),
            )
            return next
        }

        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        if (isTrackLocked(doc, target.trackId)) return doc
        val mergedFx = if (stackOnExisting) {
            val nodeTypes = nodes.map { it.type }.toSet()
            (target.effects.filterNot { it.type in nodeTypes } + nodes).distinctBy { it.type }
        } else {
            nodes
        }
        return replaceClip(
            doc,
            target.copy(
                effects = mergedFx,
                effectsBypassed = false,
            ),
        )
    }

    private fun isTrackLocked(doc: TimelineProjectDocument, trackId: String): Boolean =
        doc.tracks.firstOrNull { it.id == trackId }?.locked == true

    private fun replaceClip(doc: TimelineProjectDocument, updated: TimelineClip): TimelineProjectDocument =
        doc.copy(
            clips = doc.clips.map { if (it.id == updated.id) updated else it },
            revision = doc.revision + 1,
        )
}
