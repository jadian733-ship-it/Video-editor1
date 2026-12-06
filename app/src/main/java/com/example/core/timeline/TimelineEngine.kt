package com.example.core.timeline

import com.example.core.model.AudioMixConfig
import com.example.core.model.BlendModeType
import com.example.core.model.ClipTransform
import com.example.core.model.ColourGradeConfig
import com.example.core.model.EffectNode
import com.example.core.model.EffectType
import com.example.core.model.InterpolationMode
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
            "AMV Hero" -> listOf(
                SpeedRampPoint(0f, 1.8f),
                SpeedRampPoint(0.35f, 0.35f),
                SpeedRampPoint(0.75f, 0.45f),
                SpeedRampPoint(1f, 2.2f),
            )
            "Flash Bullet" -> listOf(
                SpeedRampPoint(0f, 2.4f),
                SpeedRampPoint(0.5f, 0.25f),
                SpeedRampPoint(1f, 2.0f),
            )
            "Ramp Out" -> listOf(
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

    fun blendModeComposeHint(mode: BlendModeType): String = when (mode) {
        BlendModeType.NORMAL -> "Standard alpha over"
        BlendModeType.MULTIPLY -> "Darkens shadows & ink"
        BlendModeType.SCREEN -> "Additive light & flares"
        BlendModeType.ADD -> "Linear energy glow"
        BlendModeType.OVERLAY -> "High-contrast compositing"
    }

    private fun isTrackLocked(doc: TimelineProjectDocument, trackId: String): Boolean =
        doc.tracks.firstOrNull { it.id == trackId }?.locked == true

    private fun replaceClip(doc: TimelineProjectDocument, updated: TimelineClip): TimelineProjectDocument =
        doc.copy(
            clips = doc.clips.map { if (it.id == updated.id) updated else it },
            revision = doc.revision + 1,
        )
}
