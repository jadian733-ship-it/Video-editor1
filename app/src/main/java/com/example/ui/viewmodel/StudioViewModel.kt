package com.example.ui.viewmodel

import android.net.Uri
import androidx.annotation.OptIn
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import com.example.KairoAppContainer
import com.example.core.diagnostics.ProjectPortabilityReport
import com.example.core.model.AnimationBlueprintPayload
import com.example.core.model.AspectRatioPreset
import com.example.core.model.AudioMixConfig
import com.example.core.model.ClipTransform
import com.example.core.model.ColourGradeConfig
import com.example.core.model.EffectNode
import com.example.core.model.EffectType
import com.example.core.model.ExportResolution
import com.example.core.model.ExportSettings
import com.example.core.model.InterpolationMode
import com.example.core.model.KeyframePoint
import com.example.core.model.KeyframeProperty
import com.example.core.model.MaskConfig
import com.example.core.model.PreviewQualityTier
import com.example.core.model.RenderDoctorReport
import com.example.core.model.SpeedRampPoint
import com.example.core.model.StudioWorkspace
import com.example.core.model.TextLayerConfig
import com.example.core.model.TimelineClip
import com.example.core.model.TimelineHistoryEntry
import com.example.core.model.TimelineProjectDocument
import com.example.core.model.TrackHeightTier
import com.example.core.model.TrackType
import com.example.core.timeline.TimelineEngine
import com.example.data.local.MediaAssetEntity
import com.example.data.local.RestorePointEntity
import com.example.data.local.UserPresetEntity
import com.example.media.AudioAnalysisHelper
import com.example.media.SfxPreset
import com.example.media.SfxSynthesizer
import com.example.media.VoiceoverState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

data class StudioUiState(
    val isLoading: Boolean = true,
    val document: TimelineProjectDocument = TimelineProjectDocument(),
    val activeWorkspace: StudioWorkspace = StudioWorkspace.EDIT,
    val selectedClipIds: Set<String> = emptySet(),
    val selectedTrackId: String = "track_v1",
    val playheadMs: Long = 0L,
    val isPlaying: Boolean = false,
    val timelineZoom: Float = 1.0f,
    val trackHeightTier: TrackHeightTier = TrackHeightTier.COMFORTABLE,
    val showWaveforms: Boolean = true,
    val inspectorSearchQuery: String = "",
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val historyEntries: List<TimelineHistoryEntry> = emptyList(),
    val useProxyPreview: Boolean = false,
    val showSafeMargins: Boolean = false,
    val activePreviewQuality: PreviewQualityTier = PreviewQualityTier.AUTO_ADAPTIVE,
    val exportSettings: ExportSettings = ExportSettings(),
    val portabilityReport: ProjectPortabilityReport? = null,
    val renderDoctorReport: RenderDoctorReport? = null,
    val copiedKeyframes: List<KeyframePoint> = emptyList(),
    val copiedEffectStack: List<EffectNode> = emptyList(),
    val statusNotice: String? = null,
    val lastSyncedRevision: Long = 0L,
) {
    val primarySelectedClip: TimelineClip?
        get() = document.clips.firstOrNull { it.id in selectedClipIds }
            ?: document.clips.firstOrNull { playheadMs in it.startTimeMs..(it.startTimeMs + it.durationMs) }
            ?: document.clips.firstOrNull()
}

@OptIn(UnstableApi::class)
class StudioViewModel(
    private val container: KairoAppContainer,
    private val projectId: String,
    initialWorkspace: StudioWorkspace,
    private val amvMode: Boolean,
) : ViewModel() {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val _uiState = MutableStateFlow(StudioUiState(activeWorkspace = initialWorkspace))
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    val assets: StateFlow<List<MediaAssetEntity>> = _uiState
        .map { it.document.projectId }
        .distinctUntilChanged()
        .flatMapLatest { id -> container.localProjectRepository.observeAssets(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private val _filmstripsByUri = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    val filmstripsByUri: StateFlow<Map<String, List<String>>> = _filmstripsByUri.asStateFlow()

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    val restorePoints: StateFlow<List<RestorePointEntity>> = _uiState
        .map { it.document.projectId }
        .distinctUntilChanged()
        .flatMapLatest { id -> container.localProjectRepository.observeRestorePoints(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val voiceoverState: StateFlow<VoiceoverState> = container.voiceoverRecorder.state

    private val _composition = MutableStateFlow<Composition?>(null)
    val composition: StateFlow<Composition?> = _composition.asStateFlow()

    private val undoStack = ArrayDeque<TimelineHistoryEntry>()
    private val redoStack = ArrayDeque<TimelineHistoryEntry>()
    private var autosaveJob: Job? = null

    init {
        viewModelScope.launch {
            val loaded = container.localProjectRepository.loadOrCreateDocument(projectId.ifBlank { null }, amvDefault = amvMode)
            val missingCount = container.mediaAnalyzer.verifyMissingAssets(loaded.projectId)
            val projAssets = container.database.mediaAssetDao().getForProject(loaded.projectId)
            val caps = container.diagnosticsEngine.inspectCapabilities()
            val report = container.diagnosticsEngine.inspectPortability(loaded, projAssets)
            val doctor = container.diagnosticsEngine.inspectRenderDoctor(loaded, projAssets, _uiState.value.exportSettings, caps)
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                document = loaded,
                selectedClipIds = loaded.clips.firstOrNull()?.let { setOf(it.id) } ?: emptySet(),
                portabilityReport = report,
                renderDoctorReport = doctor,
                statusNotice = if (missingCount > 0) "$missingCount missing media file(s) detected" else null,
            )
            rebuildComposition()
        }

        // Keep multi-frame filmstrips decoded in background cache for visual NLE timeline clips
        viewModelScope.launch {
            assets.collect { currentAssets ->
                val map = _filmstripsByUri.value.toMutableMap()
                currentAssets
                    .filter { it.mediaType == TrackType.VIDEO.name || it.mediaType == TrackType.IMAGE.name }
                    .forEach { asset ->
                        if (asset.uriString !in map) {
                            val strip = container.mediaAnalyzer.extractOrGetFilmstrip(asset, frameCount = 6)
                            if (strip.isNotEmpty()) {
                                map[asset.uriString] = strip
                            }
                        }
                    }
                _filmstripsByUri.value = map
            }
        }
    }

    fun selectWorkspace(workspace: StudioWorkspace) {
        _uiState.value = _uiState.value.copy(activeWorkspace = workspace)
    }

    fun setPlayheadMs(ms: Long) {
        val maxDur = _uiState.value.document.totalDurationMs
        _uiState.value = _uiState.value.copy(playheadMs = ms.coerceIn(0L, maxDur))
    }

    fun setPlaying(playing: Boolean) {
        _uiState.value = _uiState.value.copy(isPlaying = playing)
    }

    fun toggleSafeMargins() {
        _uiState.value = _uiState.value.copy(showSafeMargins = !_uiState.value.showSafeMargins)
    }

    fun setTimelineZoom(zoom: Float) {
        _uiState.value = _uiState.value.copy(timelineZoom = zoom.coerceIn(0.4f, 4.0f))
    }

    fun selectClip(clipId: String, additive: Boolean = false) {
        val current = _uiState.value.selectedClipIds
        val next = if (additive) {
            if (clipId in current) current - clipId else current + clipId
        } else {
            setOf(clipId)
        }
        val clip = _uiState.value.document.clips.firstOrNull { it.id == clipId }
        _uiState.value = _uiState.value.copy(
            selectedClipIds = next,
            selectedTrackId = clip?.trackId ?: _uiState.value.selectedTrackId,
        )
    }

    fun selectTrack(trackId: String) {
        _uiState.value = _uiState.value.copy(selectedTrackId = trackId)
    }

    fun clearStatusNotice() {
        _uiState.value = _uiState.value.copy(statusNotice = null)
    }

    fun setTrackHeightTier(tier: TrackHeightTier) {
        _uiState.value = _uiState.value.copy(trackHeightTier = tier)
    }

    fun toggleWaveforms() {
        _uiState.value = _uiState.value.copy(showWaveforms = !_uiState.value.showWaveforms)
    }

    fun setInspectorSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(inspectorSearchQuery = query)
    }

    private fun refreshDiagnostics(doc: TimelineProjectDocument, settings: ExportSettings = _uiState.value.exportSettings) {
        val currentAssets = assets.value
        val caps = container.diagnosticsEngine.inspectCapabilities()
        val report = container.diagnosticsEngine.inspectPortability(doc, currentAssets, settings.bitrateMbps)
        val doctor = container.diagnosticsEngine.inspectRenderDoctor(doc, currentAssets, settings, caps)
        _uiState.value = _uiState.value.copy(portabilityReport = report, renderDoctorReport = doctor)
    }

    private fun commitDocument(
        next: TimelineProjectDocument,
        rebuildMedia: Boolean = true,
        actionLabel: String = "Edit r${next.revision}",
    ) {
        val current = _uiState.value.document
        if (next == current) return
        if (undoStack.size >= 40) undoStack.removeFirst()
        undoStack.addLast(TimelineHistoryEntry(label = actionLabel, document = current))
        redoStack.clear()

        val caps = container.diagnosticsEngine.inspectCapabilities()
        val report = container.diagnosticsEngine.inspectPortability(next, assets.value, _uiState.value.exportSettings.bitrateMbps)
        val doctor = container.diagnosticsEngine.inspectRenderDoctor(next, assets.value, _uiState.value.exportSettings, caps)
        _uiState.value = _uiState.value.copy(
            document = next,
            canUndo = undoStack.isNotEmpty(),
            canRedo = false,
            historyEntries = undoStack.toList().reversed(),
            portabilityReport = report,
            renderDoctorReport = doctor,
        )
        if (rebuildMedia) rebuildComposition()
        scheduleAutosave()
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(TimelineHistoryEntry(label = prev.label, document = _uiState.value.document))
        _uiState.value = _uiState.value.copy(
            document = prev.document,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            historyEntries = undoStack.toList().reversed(),
            statusNotice = "Undid: ${prev.label}",
        )
        refreshDiagnostics(prev.document)
        rebuildComposition()
        scheduleAutosave()
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(TimelineHistoryEntry(label = next.label, document = _uiState.value.document))
        _uiState.value = _uiState.value.copy(
            document = next.document,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            historyEntries = undoStack.toList().reversed(),
            statusNotice = "Redid: ${next.label}",
        )
        refreshDiagnostics(next.document)
        rebuildComposition()
        scheduleAutosave()
    }

    fun restoreHistoryEntry(entry: TimelineHistoryEntry) {
        commitDocument(
            next = entry.document.copy(revision = _uiState.value.document.revision + 1),
            actionLabel = "Jump to ${entry.label}",
        )
        _uiState.value = _uiState.value.copy(statusNotice = "Reverted to '${entry.label}'")
    }

    private fun scheduleAutosave() {
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(500L)
            container.localProjectRepository.saveDocument(_uiState.value.document)
        }
    }

    fun saveRestorePoint(label: String, reason: String = "Manual checkpoint") {
        viewModelScope.launch {
            container.localProjectRepository.createRestorePoint(_uiState.value.document, label, reason)
            _uiState.value = _uiState.value.copy(statusNotice = "Saved restore point '$label'")
        }
    }

    fun restoreFromPoint(point: RestorePointEntity) {
        val restored = container.localProjectRepository.decodeDocument(point.timelineJson) ?: return
        commitDocument(restored.copy(revision = _uiState.value.document.revision + 1))
        _uiState.value = _uiState.value.copy(statusNotice = "Restored checkpoint '${point.label}'")
    }

    // --- Media Import & Timeline Operations ---

    fun importMedia(uri: Uri, targetTrackType: TrackType? = null) {
        importMultipleMedia(listOf(uri), targetTrackType)
    }

    fun importMultipleMedia(uris: List<Uri>, targetTrackType: TrackType? = null) {
        if (uris.isEmpty()) return
        val doc = _uiState.value.document
        viewModelScope.launch {
            var workingDoc = _uiState.value.document
            var lastClipId: String? = null
            var lastAssetName = ""
            var totalBeats = 0
            var dupName: String? = null

            uris.forEach { uri ->
                val result = container.mediaAnalyzer.importMediaUri(doc.projectId, uri, targetTrackType)
                val asset = result.asset
                lastAssetName = asset.displayName
                if (result.isDuplicate && dupName == null) {
                    dupName = result.duplicateOfName
                }
                val assetType = TrackType.valueOf(asset.mediaType)
                val targetTrack = workingDoc.tracks.firstOrNull { it.type == assetType && !it.locked }?.id
                    ?: workingDoc.tracks.firstOrNull { !it.locked }?.id
                    ?: "track_v1"

                workingDoc = TimelineEngine.addClip(
                    doc = workingDoc,
                    trackId = targetTrack,
                    title = asset.displayName,
                    mediaUri = asset.uriString,
                    mediaType = assetType,
                    durationMs = asset.durationMs,
                )
                lastClipId = workingDoc.clips.lastOrNull()?.id

                val detectedBeats = runCatching { json.decodeFromString<List<Long>>(asset.beatMarkersJson) }.getOrNull().orEmpty()
                if (detectedBeats.isNotEmpty()) {
                    totalBeats += detectedBeats.size
                    detectedBeats.take(24).forEachIndexed { idx, ts ->
                        workingDoc = TimelineEngine.addMarker(workingDoc, ts, "Beat ${idx + 1}", isBeat = true)
                    }
                }
            }

            commitDocument(workingDoc)
            if (lastClipId != null) {
                _uiState.value = _uiState.value.copy(
                    selectedClipIds = setOf(lastClipId!!),
                    statusNotice = when {
                        uris.size > 1 -> "Imported ${uris.size} clips into timeline"
                        dupName != null -> "Imported '$lastAssetName' (duplicate of $dupName)"
                        totalBeats > 0 -> "Imported '$lastAssetName' + $totalBeats beat markers"
                        else -> "Imported '$lastAssetName'"
                    },
                )
            }
        }
    }

    fun insertExistingAssetToTimeline(asset: MediaAssetEntity, asOverlay: Boolean = false) {
        val doc = _uiState.value.document
        val assetType = TrackType.valueOf(asset.mediaType)
        val desiredTrackType = if (asOverlay) TrackType.OVERLAY else assetType
        val targetTrack = doc.tracks.firstOrNull { it.type == desiredTrackType && !it.locked }?.id
            ?: doc.tracks.firstOrNull { it.type == assetType && !it.locked }?.id
            ?: doc.tracks.firstOrNull { !it.locked }?.id
            ?: "track_v1"
        val next = TimelineEngine.addClip(
            doc = doc,
            trackId = targetTrack,
            title = asset.displayName,
            mediaUri = asset.uriString,
            mediaType = if (asOverlay) TrackType.OVERLAY else assetType,
            durationMs = asset.durationMs,
            atTimeMs = _uiState.value.playheadMs,
        )
        commitDocument(next)
        next.clips.lastOrNull()?.let { selectClip(it.id) }
        _uiState.value = _uiState.value.copy(statusNotice = "Inserted '${asset.displayName}' at playhead")
    }

    fun synthesizeAndInsertSfx(preset: SfxPreset) {
        val projectIdNow = _uiState.value.document.projectId
        viewModelScope.launch {
            val wavUri = SfxSynthesizer.generateWav(container.appContext, projectIdNow, preset)
            val result = container.mediaAnalyzer.importMediaUri(projectIdNow, wavUri, TrackType.AUDIO, folderName = "SFX")
            val doc = _uiState.value.document
            val audioTrack = doc.tracks.firstOrNull { it.type == TrackType.AUDIO && !it.locked }?.id ?: "track_a1"
            val next = TimelineEngine.addClip(
                doc = doc,
                trackId = audioTrack,
                title = preset.displayName,
                mediaUri = result.asset.uriString,
                mediaType = TrackType.AUDIO,
                durationMs = result.asset.durationMs,
                atTimeMs = _uiState.value.playheadMs,
            )
            commitDocument(next)
            next.clips.lastOrNull()?.let { selectClip(it.id) }
            _uiState.value = _uiState.value.copy(statusNotice = "Synthesized SFX '${preset.displayName}'")
        }
    }

    fun addTextOverlayClip(text: String, presetName: String = "Slide Up", wordByWord: Boolean = false) {
        val doc = _uiState.value.document
        val textTrack = doc.tracks.firstOrNull { it.type == TrackType.TEXT }?.id ?: "track_text"
        val cfg = TextLayerConfig(
            text = text.ifBlank { "KAIRO AMV" },
            animationPreset = presetName,
            wordByWordCaptions = wordByWord,
        )
        val next = TimelineEngine.addClip(
            doc = doc,
            trackId = textTrack,
            title = cfg.text.take(20),
            mediaUri = null,
            mediaType = TrackType.TEXT,
            durationMs = 3_000L,
            atTimeMs = _uiState.value.playheadMs,
            textConfig = cfg,
        )
        commitDocument(next)
        next.clips.lastOrNull()?.let { selectClip(it.id) }
    }

    fun updateSelectedTextConfig(cfg: TextLayerConfig) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.updateTextConfig(_uiState.value.document, clip.id, cfg))
    }

    fun splitSelectedAtPlayhead() {
        val clip = _uiState.value.primarySelectedClip ?: return
        val next = TimelineEngine.splitClipAt(_uiState.value.document, clip.id, _uiState.value.playheadMs)
        commitDocument(next)
    }

    fun trimSelected(deltaStartMs: Long, deltaEndMs: Long) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.trimClip(_uiState.value.document, clip.id, deltaStartMs, deltaEndMs))
    }

    fun trimClipById(clipId: String, deltaStartMs: Long, deltaEndMs: Long) {
        commitDocument(TimelineEngine.trimClip(_uiState.value.document, clipId, deltaStartMs, deltaEndMs))
    }

    fun slipSelected(deltaMs: Long) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.slipClip(_uiState.value.document, clip.id, deltaMs))
    }

    fun slideSelected(deltaMs: Long) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.slideClip(_uiState.value.document, clip.id, deltaMs))
    }

    fun detachAudioFromSelected() {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.detachAudioFromVideoClip(_uiState.value.document, clip.id))
    }

    fun deleteSelected(ripple: Boolean = _uiState.value.document.rippleModeEnabled) {
        val ids = _uiState.value.selectedClipIds
        if (ids.isEmpty()) return
        var next = _uiState.value.document
        ids.forEach { id -> next = TimelineEngine.deleteClip(next, id, ripple) }
        _uiState.value = _uiState.value.copy(selectedClipIds = emptySet())
        commitDocument(next)
    }

    fun duplicateSelected() {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.duplicateClip(_uiState.value.document, clip.id))
    }

    fun insertFreezeFrameSelected() {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.insertFreezeFrame(_uiState.value.document, clip.id, _uiState.value.playheadMs))
    }

    fun mergeSelectedWithNext() {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.mergeNextClip(_uiState.value.document, clip.id))
    }

    fun setSelectedSpeed(speed: Float) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.updateClipSpeed(_uiState.value.document, clip.id, speed))
    }

    fun applySpeedRamp(presetName: String) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.applySpeedRampPreset(_uiState.value.document, clip.id, presetName))
    }

    fun updateSpeedRampPoints(points: List<SpeedRampPoint>) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.updateSpeedRampPoints(_uiState.value.document, clip.id, points))
    }

    fun toggleSelectedReverse() {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.toggleReverse(_uiState.value.document, clip.id))
    }

    fun updateTransform(transform: ClipTransform) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.updateTransform(_uiState.value.document, clip.id, transform), actionLabel = "Transform ${clip.title}")
    }

    fun resetTransform() {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.updateTransform(_uiState.value.document, clip.id, ClipTransform()), actionLabel = "Reset Transform")
    }

    fun updateMask(mask: MaskConfig) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.updateMask(_uiState.value.document, clip.id, mask), actionLabel = "Mask ${clip.title}")
    }

    fun updateColourGrade(grade: ColourGradeConfig) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.updateColourGrade(_uiState.value.document, clip.id, grade), actionLabel = "Colour ${clip.title}")
    }

    fun resetColourGrade() {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.updateColourGrade(_uiState.value.document, clip.id, ColourGradeConfig()), actionLabel = "Reset Colour")
    }

    fun updateAudioMix(mix: AudioMixConfig) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.updateAudioMix(_uiState.value.document, clip.id, mix), actionLabel = "Audio Mix")
    }

    fun resetAudioMix() {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.updateAudioMix(_uiState.value.document, clip.id, AudioMixConfig()), actionLabel = "Reset Audio Mix")
    }

    fun normaliseSelectedAudio() {
        val clip = _uiState.value.primarySelectedClip ?: return
        val samples = clip.mediaUri?.let { uri ->
            assets.value.firstOrNull { it.uriString == uri }?.waveformJson
        }?.let { raw -> runCatching { json.decodeFromString<List<Float>>(raw) }.getOrNull() }.orEmpty()
        val gain = AudioAnalysisHelper.computeNormalizedGain(samples)
        commitDocument(
            TimelineEngine.updateAudioMix(
                _uiState.value.document,
                clip.id,
                clip.audioMix.copy(volume = gain, limiterEnabled = true),
            ),
            actionLabel = "Normalise Audio",
        )
        _uiState.value = _uiState.value.copy(statusNotice = "Normalized ${clip.title} to ${(gain * 100).toInt()}% (-1 dBFS peak)")
    }

    fun normaliseAllAudio() {
        var doc = _uiState.value.document
        var count = 0
        doc.clips.filter { !it.audioMix.muted && (it.mediaType == TrackType.AUDIO || it.mediaType == TrackType.VIDEO) }.forEach { clip ->
            if (clip.audioMix.volume > 1.05f || !clip.audioMix.limiterEnabled) {
                doc = TimelineEngine.updateAudioMix(doc, clip.id, clip.audioMix.copy(volume = 0.95f, limiterEnabled = true))
                count++
            }
        }
        if (count > 0) {
            commitDocument(doc, actionLabel = "Normalise All Audio")
            _uiState.value = _uiState.value.copy(statusNotice = "Normalized gain + limiter on $count clip(s)")
        }
    }

    fun addOrUpdateEffect(effect: EffectNode) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.addOrUpdateEffect(_uiState.value.document, clip.id, effect), actionLabel = "FX ${effect.type.displayName}")
    }

    fun applyEffectToSelectedClips(effect: EffectNode) {
        val ids = _uiState.value.selectedClipIds
        if (ids.isEmpty()) {
            addOrUpdateEffect(effect)
        } else {
            commitDocument(TimelineEngine.applyEffectToClips(_uiState.value.document, ids, effect), actionLabel = "Bulk FX ${effect.type.displayName}")
            _uiState.value = _uiState.value.copy(statusNotice = "Applied ${effect.type.displayName} to ${ids.size} clip(s)")
        }
    }

    fun removeEffect(effectId: String) {
        val clip = _uiState.value.primarySelectedClip ?: return
        val next = TimelineEngine.removeEffect(_uiState.value.document, clip.id, effectId)
        val clearSolo = if (next.soloEffectId == effectId) next.copy(soloEffectId = null) else next
        commitDocument(clearSolo, actionLabel = "Remove FX")
    }

    fun moveEffect(effectId: String, direction: Int) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.moveEffect(_uiState.value.document, clip.id, effectId, direction), actionLabel = "Reorder FX")
    }

    fun resetEffect(effectId: String) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.resetEffect(_uiState.value.document, clip.id, effectId), actionLabel = "Reset FX")
    }

    fun toggleSoloEffect(effectId: String) {
        val doc = _uiState.value.document
        val nextSolo = if (doc.soloEffectId == effectId) null else effectId
        commitDocument(doc.copy(soloEffectId = nextSolo, revision = doc.revision + 1), actionLabel = "Solo FX")
    }

    fun copyEffectStack() {
        val clip = _uiState.value.primarySelectedClip ?: return
        val fx = clip.effects
        _uiState.value = _uiState.value.copy(
            copiedEffectStack = fx,
            statusNotice = if (fx.isEmpty()) "No FX to copy" else "Copied ${fx.size} effect(s) from ${clip.title}",
        )
    }

    fun pasteEffectStack() {
        val clip = _uiState.value.primarySelectedClip ?: return
        val stack = _uiState.value.copiedEffectStack
        if (stack.isEmpty()) return
        commitDocument(TimelineEngine.pasteEffectStack(_uiState.value.document, clip.id, stack), actionLabel = "Paste FX Stack")
        _uiState.value = _uiState.value.copy(statusNotice = "Pasted ${stack.size} effect(s) onto ${clip.title}")
    }

    fun addAdjustmentLayerClip() {
        val next = TimelineEngine.addAdjustmentClip(_uiState.value.document, _uiState.value.playheadMs)
        commitDocument(next, actionLabel = "Add Adjustment Layer")
        next.clips.lastOrNull()?.let { selectClip(it.id) }
        _uiState.value = _uiState.value.copy(
            activeWorkspace = StudioWorkspace.EFFECTS,
            statusNotice = "Added Adjustment Layer at playhead — attach shaders to affect tracks below",
        )
    }

    fun replaceSelectedClipMedia(uri: Uri) {
        val clip = _uiState.value.primarySelectedClip ?: return
        viewModelScope.launch {
            val result = container.mediaAnalyzer.importMediaUri(_uiState.value.document.projectId, uri, clip.mediaType)
            val asset = result.asset
            val assetType = TrackType.valueOf(asset.mediaType)
            val next = TimelineEngine.replaceClipMedia(
                doc = _uiState.value.document,
                clipId = clip.id,
                newTitle = asset.displayName,
                newMediaUri = asset.uriString,
                newMediaType = assetType,
                newTotalDurationMs = asset.durationMs,
            )
            commitDocument(next, actionLabel = "Replace ${clip.title}")
            _uiState.value = _uiState.value.copy(statusNotice = "Replaced media with '${asset.displayName}' (edits preserved)")
        }
    }

    fun closeTimelineGaps() {
        commitDocument(TimelineEngine.closeTimelineGaps(_uiState.value.document), actionLabel = "Close Timeline Gaps")
        _uiState.value = _uiState.value.copy(statusNotice = "Closed gaps on primary video track")
    }

    fun toggleLoopPlayback() {
        val doc = _uiState.value.document
        val nextEnabled = !doc.loopEnabled
        val start = if (doc.loopEndMs > doc.loopStartMs) doc.loopStartMs else 0L
        val end = if (doc.loopEndMs > start + 250L) doc.loopEndMs else doc.totalDurationMs
        commitDocument(
            doc.copy(loopEnabled = nextEnabled, loopStartMs = start, loopEndMs = end, revision = doc.revision + 1),
            rebuildMedia = false,
            actionLabel = if (nextEnabled) "Enable Loop" else "Disable Loop",
        )
    }

    fun setLoopRangeToSelectedOrPlayhead(setInPoint: Boolean) {
        val doc = _uiState.value.document
        val selected = _uiState.value.primarySelectedClip
        if (selected != null && setInPoint && _uiState.value.playheadMs == doc.loopStartMs) {
            commitDocument(
                doc.copy(
                    loopEnabled = true,
                    loopStartMs = selected.startTimeMs,
                    loopEndMs = selected.startTimeMs + selected.durationMs,
                    revision = doc.revision + 1,
                ),
                rebuildMedia = false,
                actionLabel = "Loop Selected Clip",
            )
            return
        }
        val nextStart = if (setInPoint) _uiState.value.playheadMs else doc.loopStartMs
        val nextEnd = if (!setInPoint) _uiState.value.playheadMs.coerceAtLeast(nextStart + 400L)
        else doc.loopEndMs.coerceAtLeast(nextStart + 400L).coerceAtMost(doc.totalDurationMs)
        commitDocument(
            doc.copy(loopEnabled = true, loopStartMs = nextStart, loopEndMs = nextEnd, revision = doc.revision + 1),
            rebuildMedia = false,
            actionLabel = if (setInPoint) "Set Loop In" else "Set Loop Out",
        )
    }

    fun setTransition(transitionName: String, durationMs: Long = 500L) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.setTransition(_uiState.value.document, clip.id, transitionName, durationMs), actionLabel = "Transition $transitionName")
    }

    fun addKeyframeAtPlayhead(property: KeyframeProperty, value: Float, mode: InterpolationMode = InterpolationMode.BEZIER) {
        val clip = _uiState.value.primarySelectedClip ?: return
        val localOffset = (_uiState.value.playheadMs - clip.startTimeMs).coerceIn(0L, clip.durationMs)
        commitDocument(TimelineEngine.addKeyframe(_uiState.value.document, clip.id, property, localOffset, value, mode))
    }

    fun deleteKeyframe(keyframeId: String) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.deleteKeyframe(_uiState.value.document, clip.id, keyframeId))
    }

    fun updateKeyframeHandles(keyframeId: String, handleInY: Float, handleOutY: Float) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.updateKeyframeHandles(_uiState.value.document, clip.id, keyframeId, handleInY, handleOutY))
    }

    fun copyKeyframesFromSelected() {
        val clip = _uiState.value.primarySelectedClip ?: return
        val copied = TimelineEngine.copyClipKeyframes(_uiState.value.document, clip.id)
        _uiState.value = _uiState.value.copy(
            copiedKeyframes = copied,
            statusNotice = if (copied.isEmpty()) "No keyframes to copy" else "Copied ${copied.size} keyframe(s)",
        )
    }

    fun pasteKeyframesToSelected() {
        val clip = _uiState.value.primarySelectedClip ?: return
        val copied = _uiState.value.copiedKeyframes
        if (copied.isEmpty()) return
        commitDocument(TimelineEngine.pasteClipKeyframes(_uiState.value.document, clip.id, copied))
        _uiState.value = _uiState.value.copy(statusNotice = "Pasted ${copied.size} keyframe(s) to ${clip.title}")
    }

    fun applyAmvPreset(presetName: String) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.applyAmvBeatPreset(_uiState.value.document, clip.id, presetName))
    }

    fun addBeatMarkerAtPlayhead(label: String = "Beat") {
        commitDocument(TimelineEngine.addMarker(_uiState.value.document, _uiState.value.playheadMs, label, isBeat = true), rebuildMedia = false)
    }

    fun generateBpmBeatGrid(bpm: Float) {
        val doc = _uiState.value.document
        val safeBpm = bpm.coerceIn(60f, 220f)
        val stepMs = (60_000.0 / safeBpm).toLong().coerceAtLeast(250L)
        val count = ((doc.totalDurationMs / stepMs).toInt()).coerceIn(4, 32)
        var next = doc.copy(bpm = safeBpm, markers = doc.markers.filterNot { it.isBeatMarker })
        for (i in 0 until count) {
            next = TimelineEngine.addMarker(next, i * stepMs, "B${i + 1}", isBeat = true)
        }
        commitDocument(next, rebuildMedia = false)
    }

    fun toggleTrackFlag(trackId: String, flag: String) {
        commitDocument(TimelineEngine.toggleTrackFlag(_uiState.value.document, trackId, flag))
    }

    fun addTrack(type: TrackType) {
        commitDocument(TimelineEngine.addTrack(_uiState.value.document, type), rebuildMedia = false)
    }

    fun moveTrack(trackId: String, direction: Int) {
        commitDocument(TimelineEngine.moveTrack(_uiState.value.document, trackId, direction), rebuildMedia = false)
    }

    fun renameTrack(trackId: String, name: String) {
        commitDocument(TimelineEngine.renameTrack(_uiState.value.document, trackId, name), rebuildMedia = false)
    }

    fun groupSelectedIntoNestedSequence(name: String) {
        commitDocument(TimelineEngine.createNestedSequence(_uiState.value.document, _uiState.value.selectedClipIds, name), rebuildMedia = false)
    }

    fun setAspectRatio(ratio: AspectRatioPreset) {
        val (w, h) = when (ratio) {
            AspectRatioPreset.RATIO_16_9 -> 1920 to 1080
            AspectRatioPreset.RATIO_9_16 -> 1080 to 1920
            AspectRatioPreset.RATIO_1_1 -> 1080 to 1080
            AspectRatioPreset.RATIO_4_5 -> 1080 to 1350
            AspectRatioPreset.RATIO_21_9 -> 2520 to 1080
        }
        commitDocument(_uiState.value.document.copy(aspectRatio = ratio, targetWidth = w, targetHeight = h, revision = _uiState.value.document.revision + 1))
    }

    fun toggleSnap() {
        val doc = _uiState.value.document
        commitDocument(doc.copy(snapEnabled = !doc.snapEnabled), rebuildMedia = false)
    }

    fun toggleRippleMode() {
        val doc = _uiState.value.document
        commitDocument(doc.copy(rippleModeEnabled = !doc.rippleModeEnabled), rebuildMedia = false)
    }

    fun toggleSideBySideCompare() {
        val doc = _uiState.value.document
        commitDocument(doc.copy(sideBySideCompare = !doc.sideBySideCompare))
    }

    fun setCompareSplit(fraction: Float) {
        val doc = _uiState.value.document
        commitDocument(doc.copy(compareSplitFraction = fraction.coerceIn(0.1f, 0.9f)))
    }

    fun renameProject(title: String) {
        val clean = title.trim().take(60)
        if (clean.isEmpty()) return
        commitDocument(_uiState.value.document.copy(title = clean, revision = _uiState.value.document.revision + 1), rebuildMedia = false)
    }

    fun toggleProxyPreview() {
        val nextUseProxy = !_uiState.value.useProxyPreview
        _uiState.value = _uiState.value.copy(useProxyPreview = nextUseProxy)
        if (nextUseProxy) {
            viewModelScope.launch {
                assets.value.filter { it.mediaType == TrackType.VIDEO.name && it.proxyUriString == null }.forEach { asset ->
                    container.mediaAnalyzer.generateProxy540p(asset)
                }
                rebuildComposition()
            }
        } else {
            rebuildComposition()
        }
    }

    fun saveSelectedEffectsAsPreset(name: String) {
        val clip = _uiState.value.primarySelectedClip ?: return
        viewModelScope.launch {
            container.localProjectRepository.saveUserPreset(
                UserPresetEntity(
                    id = UUID.randomUUID().toString(),
                    name = name.ifBlank { "Custom Stack" },
                    category = "EFFECT_STACK",
                    tagsCsv = "custom,studio",
                    payloadJson = json.encodeToString(clip.effects),
                )
            )
            _uiState.value = _uiState.value.copy(statusNotice = "Saved preset '$name'")
        }
    }

    fun saveSelectedAnimationBlueprint(name: String) {
        val clip = _uiState.value.primarySelectedClip ?: return
        val blueprint = AnimationBlueprintPayload(
            name = name.ifBlank { "Motion Blueprint" },
            keyframes = clip.keyframes,
            transform = clip.transform,
            speedRamp = clip.speedRamp,
            sourceDurationMs = clip.durationMs,
        )
        viewModelScope.launch {
            container.localProjectRepository.saveUserPreset(
                UserPresetEntity(
                    id = UUID.randomUUID().toString(),
                    name = blueprint.name,
                    category = "ANIMATION_BLUEPRINT",
                    tagsCsv = "motion,blueprint,keyframes",
                    payloadJson = json.encodeToString(blueprint),
                )
            )
            _uiState.value = _uiState.value.copy(statusNotice = "Saved animation blueprint '${blueprint.name}'")
        }
    }

    fun applyUserPreset(preset: UserPresetEntity) {
        val clip = _uiState.value.primarySelectedClip ?: return
        if (preset.category == "ANIMATION_BLUEPRINT") {
            val bp = runCatching { json.decodeFromString<AnimationBlueprintPayload>(preset.payloadJson) }.getOrNull()
            if (bp != null) {
                commitDocument(TimelineEngine.applyAnimationBlueprint(_uiState.value.document, clip.id, bp), actionLabel = "Blueprint ${preset.name}")
                _uiState.value = _uiState.value.copy(statusNotice = "Applied animation blueprint '${preset.name}'")
                return
            }
        }
        val fxList = runCatching { json.decodeFromString<List<EffectNode>>(preset.payloadJson) }.getOrNull()
        if (fxList != null) {
            var next = _uiState.value.document
            fxList.forEach { node ->
                next = TimelineEngine.addOrUpdateEffect(next, clip.id, node.copy(id = UUID.randomUUID().toString()))
            }
            commitDocument(next, actionLabel = "Preset ${preset.name}")
            _uiState.value = _uiState.value.copy(statusNotice = "Applied preset '${preset.name}'")
            return
        }
        val grade = runCatching { json.decodeFromString<ColourGradeConfig>(preset.payloadJson) }.getOrNull()
        if (grade != null) {
            commitDocument(TimelineEngine.updateColourGrade(_uiState.value.document, clip.id, grade), actionLabel = "LUT ${preset.name}")
            _uiState.value = _uiState.value.copy(statusNotice = "Applied LUT '${preset.name}'")
        }
    }

    // --- Voiceover Capture ---

    fun startVoiceoverRecording() {
        container.voiceoverRecorder.startRecording(viewModelScope, _uiState.value.document.projectId)
    }

    fun stopVoiceoverAndInsert() {
        container.voiceoverRecorder.stopRecording()
        viewModelScope.launch {
            delay(180L)
            val path = voiceoverState.value.lastRecordedPath ?: return@launch
            val file = File(path)
            if (file.exists()) {
                importMedia(Uri.fromFile(file), targetTrackType = TrackType.AUDIO)
            }
        }
    }

    // --- Export & Render Doctor ---

    fun updateExportSettings(settings: ExportSettings) {
        _uiState.value = _uiState.value.copy(exportSettings = settings)
        refreshDiagnostics(_uiState.value.document, settings)
    }

    fun runRenderDoctorFix(actionKey: String) {
        when (actionKey) {
            "NORMALISE_AUDIO" -> normaliseAllAudio()
            "CLOSE_GAPS" -> closeTimelineGaps()
            "ENABLE_PROXY" -> if (!_uiState.value.useProxyPreview) toggleProxyPreview()
            "SET_1080P" -> updateExportSettings(_uiState.value.exportSettings.copy(resolution = ExportResolution.FHD_1080))
            "OPTIMIZE_BITRATE" -> updateExportSettings(_uiState.value.exportSettings.copy(bitrateMbps = 8f))
        }
    }

    fun startExport() {
        viewModelScope.launch {
            val doc = _uiState.value.document
            container.localProjectRepository.saveDocument(doc)
            container.exportManager.enqueueAndStartExport(
                scope = viewModelScope,
                doc = doc,
                assets = assets.value,
                settings = _uiState.value.exportSettings,
            ).onSuccess {
                _uiState.value = _uiState.value.copy(statusNotice = "Export started in background queue")
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(statusNotice = err.localizedMessage ?: "Export could not start")
            }
        }
    }

    private fun rebuildComposition() {
        val st = _uiState.value
        _composition.value = container.compositionBuilder.buildComposition(
            doc = st.document,
            assets = assets.value,
            previewQuality = st.activePreviewQuality,
            useProxyUris = st.useProxyPreview,
        )
    }
}
