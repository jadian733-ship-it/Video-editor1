package com.example.ui.viewmodel

import android.net.Uri
import androidx.annotation.OptIn
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import com.example.KairoAppContainer
import com.example.core.diagnostics.ProjectPortabilityReport
import com.example.core.model.AspectRatioPreset
import com.example.core.model.AudioMixConfig
import com.example.core.model.ClipTransform
import com.example.core.model.ColourGradeConfig
import com.example.core.model.EffectNode
import com.example.core.model.EffectType
import com.example.core.model.ExportSettings
import com.example.core.model.InterpolationMode
import com.example.core.model.KeyframeProperty
import com.example.core.model.MaskConfig
import com.example.core.model.PreviewQualityTier
import com.example.core.model.StudioWorkspace
import com.example.core.model.TextLayerConfig
import com.example.core.model.TimelineClip
import com.example.core.model.TimelineProjectDocument
import com.example.core.model.TrackType
import com.example.core.timeline.TimelineEngine
import com.example.data.local.MediaAssetEntity
import com.example.data.local.RestorePointEntity
import com.example.data.local.UserPresetEntity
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
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val useProxyPreview: Boolean = false,
    val activePreviewQuality: PreviewQualityTier = PreviewQualityTier.AUTO_ADAPTIVE,
    val exportSettings: ExportSettings = ExportSettings(),
    val portabilityReport: ProjectPortabilityReport? = null,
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

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    val restorePoints: StateFlow<List<RestorePointEntity>> = _uiState
        .map { it.document.projectId }
        .distinctUntilChanged()
        .flatMapLatest { id -> container.localProjectRepository.observeRestorePoints(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val voiceoverState: StateFlow<VoiceoverState> = container.voiceoverRecorder.state

    private val _composition = MutableStateFlow<Composition?>(null)
    val composition: StateFlow<Composition?> = _composition.asStateFlow()

    private val undoStack = ArrayDeque<TimelineProjectDocument>()
    private val redoStack = ArrayDeque<TimelineProjectDocument>()
    private var autosaveJob: Job? = null

    init {
        viewModelScope.launch {
            val loaded = container.localProjectRepository.loadOrCreateDocument(projectId.ifBlank { null }, amvDefault = amvMode)
            val missingCount = container.mediaAnalyzer.verifyMissingAssets(loaded.projectId)
            val projAssets = container.database.mediaAssetDao().getForProject(loaded.projectId)
            val report = container.diagnosticsEngine.inspectPortability(loaded, projAssets)
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                document = loaded,
                selectedClipIds = loaded.clips.firstOrNull()?.let { setOf(it.id) } ?: emptySet(),
                portabilityReport = report,
                statusNotice = if (missingCount > 0) "$missingCount missing media file(s) detected" else null,
            )
            rebuildComposition()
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

    fun setTimelineZoom(zoom: Float) {
        _uiState.value = _uiState.value.copy(timelineZoom = zoom.coerceIn(0.4f, 3.0f))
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

    private fun commitDocument(next: TimelineProjectDocument, rebuildMedia: Boolean = true) {
        val current = _uiState.value.document
        if (next == current) return
        if (undoStack.size >= 40) undoStack.removeFirst()
        undoStack.addLast(current)
        redoStack.clear()

        val report = container.diagnosticsEngine.inspectPortability(next, assets.value, _uiState.value.exportSettings.bitrateMbps)
        _uiState.value = _uiState.value.copy(
            document = next,
            canUndo = undoStack.isNotEmpty(),
            canRedo = false,
            portabilityReport = report,
        )
        if (rebuildMedia) rebuildComposition()
        scheduleAutosave()
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(_uiState.value.document)
        _uiState.value = _uiState.value.copy(
            document = prev,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            statusNotice = "Undid edit (rev ${prev.revision})",
        )
        rebuildComposition()
        scheduleAutosave()
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(_uiState.value.document)
        _uiState.value = _uiState.value.copy(
            document = next,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            statusNotice = "Redid edit (rev ${next.revision})",
        )
        rebuildComposition()
        scheduleAutosave()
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
        val doc = _uiState.value.document
        viewModelScope.launch {
            val result = container.mediaAnalyzer.importMediaUri(doc.projectId, uri, targetTrackType)
            val asset = result.asset
            val assetType = TrackType.valueOf(asset.mediaType)
            val targetTrack = doc.tracks.firstOrNull { it.type == assetType && !it.locked }?.id
                ?: doc.tracks.firstOrNull { !it.locked }?.id
                ?: "track_v1"

            var nextDoc = TimelineEngine.addClip(
                doc = _uiState.value.document,
                trackId = targetTrack,
                title = asset.displayName,
                mediaUri = asset.uriString,
                mediaType = assetType,
                durationMs = asset.durationMs,
            )

            // Auto-import detected audio beat markers in AMV projects
            val detectedBeats = runCatching { json.decodeFromString<List<Long>>(asset.beatMarkersJson) }.getOrNull().orEmpty()
            if (detectedBeats.isNotEmpty()) {
                detectedBeats.take(24).forEachIndexed { idx, ts ->
                    nextDoc = TimelineEngine.addMarker(nextDoc, ts, "Beat ${idx + 1}", isBeat = true)
                }
            }

            commitDocument(nextDoc)
            val newClipId = nextDoc.clips.lastOrNull()?.id
            if (newClipId != null) {
                _uiState.value = _uiState.value.copy(
                    selectedClipIds = setOf(newClipId),
                    statusNotice = if (result.isDuplicate) {
                        "Imported '${asset.displayName}' (duplicate of ${result.duplicateOfName})"
                    } else if (detectedBeats.isNotEmpty()) {
                        "Imported '${asset.displayName}' + ${detectedBeats.size} detected beat markers"
                    } else {
                        "Imported '${asset.displayName}'"
                    },
                )
            }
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

    fun slipSelected(deltaMs: Long) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.slipClip(_uiState.value.document, clip.id, deltaMs))
    }

    fun slideSelected(deltaMs: Long) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.slideClip(_uiState.value.document, clip.id, deltaMs))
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

    fun toggleSelectedReverse() {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.toggleReverse(_uiState.value.document, clip.id))
    }

    fun updateTransform(transform: ClipTransform) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.updateTransform(_uiState.value.document, clip.id, transform))
    }

    fun updateMask(mask: MaskConfig) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.updateMask(_uiState.value.document, clip.id, mask))
    }

    fun updateColourGrade(grade: ColourGradeConfig) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.updateColourGrade(_uiState.value.document, clip.id, grade))
    }

    fun updateAudioMix(mix: AudioMixConfig) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.updateAudioMix(_uiState.value.document, clip.id, mix))
    }

    fun addOrUpdateEffect(effect: EffectNode) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.addOrUpdateEffect(_uiState.value.document, clip.id, effect))
    }

    fun removeEffect(effectId: String) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.removeEffect(_uiState.value.document, clip.id, effectId))
    }

    fun setTransition(transitionName: String, durationMs: Long = 500L) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.setTransition(_uiState.value.document, clip.id, transitionName, durationMs))
    }

    fun addKeyframeAtPlayhead(property: KeyframeProperty, value: Float, mode: InterpolationMode = InterpolationMode.BEZIER) {
        val clip = _uiState.value.primarySelectedClip ?: return
        val localOffset = (_uiState.value.playheadMs - clip.startTimeMs).coerceIn(0L, clip.durationMs)
        commitDocument(TimelineEngine.addKeyframe(_uiState.value.document, clip.id, property, localOffset, value, mode))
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

    fun applyUserPreset(preset: UserPresetEntity) {
        val clip = _uiState.value.primarySelectedClip ?: return
        val fxList = runCatching { json.decodeFromString<List<EffectNode>>(preset.payloadJson) }.getOrNull()
        if (fxList != null) {
            var next = _uiState.value.document
            fxList.forEach { node ->
                next = TimelineEngine.addOrUpdateEffect(next, clip.id, node.copy(id = UUID.randomUUID().toString()))
            }
            commitDocument(next)
            _uiState.value = _uiState.value.copy(statusNotice = "Applied preset '${preset.name}'")
            return
        }
        val grade = runCatching { json.decodeFromString<ColourGradeConfig>(preset.payloadJson) }.getOrNull()
        if (grade != null) {
            commitDocument(TimelineEngine.updateColourGrade(_uiState.value.document, clip.id, grade))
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

    // --- Export ---

    fun updateExportSettings(settings: ExportSettings) {
        _uiState.value = _uiState.value.copy(exportSettings = settings)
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
