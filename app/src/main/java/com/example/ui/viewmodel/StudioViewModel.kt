package com.example.ui.viewmodel

import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import com.example.KairoAppContainer
import com.example.ai.AiDirectorUiState
import com.example.core.diagnostics.ProjectPortabilityReport
import com.example.core.model.AiDirectorPlan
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
import com.example.core.model.KairoViralStyles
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
import com.example.core.model.ViralEffectPreset
import com.example.core.timeline.TimelineEngine
import com.example.data.local.MediaAssetEntity
import com.example.data.local.RestorePointEntity
import com.example.data.local.UserPresetEntity
import com.example.media.AudioAnalysisHelper
import com.example.media.SfxPreset
import com.example.media.SfxSynthesizer
import com.example.media.VoiceoverState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    val copiedColourGrade: ColourGradeConfig? = null,
    val copiedAudioMix: AudioMixConfig? = null,
    val activeViralEffectId: String? = null,
    val favoriteViralEffectIds: Set<String> = setOf("fx_diamond_zoom", "fx_r34_phonk_zoom", "fx_chrom_edge_split", "fx_manga_impact_cut"),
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

    private val _playheadMs = MutableStateFlow(0L)
    val playheadMs: StateFlow<Long> = _playheadMs.asStateFlow()

    private val _aiDirectorState = MutableStateFlow<AiDirectorUiState>(AiDirectorUiState.Idle)
    val aiDirectorState: StateFlow<AiDirectorUiState> = _aiDirectorState.asStateFlow()

    private val undoStack = ArrayDeque<TimelineHistoryEntry>()
    private val redoStack = ArrayDeque<TimelineHistoryEntry>()
    private var autosaveJob: Job? = null
    private var compositionBuildJob: Job? = null
    private var diagnosticsJob: Job? = null
    private var aiDirectorJob: Job? = null

    init {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                container.localProjectRepository.loadOrCreateDocument(projectId.ifBlank { null }, amvDefault = amvMode)
            }
            val (missingCount, projAssets, caps, report, doctor) = withContext(Dispatchers.Default) {
                val missing = container.mediaAnalyzer.verifyMissingAssets(loaded.projectId)
                val assetsList = container.database.mediaAssetDao().getForProject(loaded.projectId)
                val capabilities = container.diagnosticsEngine.inspectCapabilities()
                val portReport = container.diagnosticsEngine.inspectPortability(loaded, assetsList)
                val docReport = container.diagnosticsEngine.inspectRenderDoctor(loaded, assetsList, _uiState.value.exportSettings, capabilities)
                NleInitBundle(missing, assetsList, capabilities, portReport, docReport)
            }
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                document = loaded,
                selectedClipIds = emptySet(),
                portabilityReport = report,
                renderDoctorReport = doctor,
                statusNotice = if (missingCount > 0) "$missingCount missing media file(s) detected" else null,
            )
            rebuildComposition(debounced = false)
        }

        // Parallelize multi-frame filmstrip decoding in background cache for instant timeline thumbnails
        viewModelScope.launch {
            assets.collect { currentAssets ->
                val existingMap = _filmstripsByUri.value
                val missingAssets = currentAssets
                    .filter { (it.mediaType == TrackType.VIDEO.name || it.mediaType == TrackType.IMAGE.name) && it.uriString !in existingMap }
                if (missingAssets.isNotEmpty()) {
                    val extracted = coroutineScope {
                        missingAssets.map { asset ->
                            async(Dispatchers.IO) {
                                asset.uriString to container.mediaAnalyzer.extractOrGetFilmstrip(asset, frameCount = 6)
                            }
                        }.awaitAll()
                    }
                    val nextMap = _filmstripsByUri.value.toMutableMap()
                    var changed = false
                    extracted.forEach { (uri, strip) ->
                        if (strip.isNotEmpty()) {
                            nextMap[uri] = strip
                            changed = true
                        }
                    }
                    if (changed) _filmstripsByUri.value = nextMap
                }
            }
        }
    }

    private data class NleInitBundle(
        val missingCount: Int,
        val assetsList: List<MediaAssetEntity>,
        val caps: com.example.core.diagnostics.DeviceCapabilitiesSnapshot,
        val portability: ProjectPortabilityReport,
        val doctor: RenderDoctorReport,
    )

    fun selectWorkspace(workspace: StudioWorkspace) {
        _uiState.update { it.copy(activeWorkspace = workspace) }
    }

    fun setPlayheadMs(ms: Long, fromPlaybackPoll: Boolean = false) {
        val doc = _uiState.value.document
        val maxDur = if (doc.clips.isNotEmpty()) {
            (doc.clips.maxOfOrNull { it.startTimeMs + it.durationMs } ?: 0L).coerceAtLeast(100L)
        } else {
            doc.totalDurationMs
        }
        val clamped = ms.coerceIn(0L, maxDur)
        _playheadMs.value = clamped
        if (!fromPlaybackPoll) {
            _uiState.update { if (it.playheadMs == clamped) it else it.copy(playheadMs = clamped) }
        }
    }

    fun setPlaying(playing: Boolean) {
        _uiState.update {
            val maxDur = if (it.document.clips.isNotEmpty()) {
                (it.document.clips.maxOfOrNull { c -> c.startTimeMs + c.durationMs } ?: 0L).coerceAtLeast(100L)
            } else {
                it.document.totalDurationMs
            }
            it.copy(
                isPlaying = playing,
                playheadMs = _playheadMs.value.coerceIn(0L, maxDur),
            )
        }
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

    fun clearSelection() {
        if (_uiState.value.selectedClipIds.isNotEmpty()) {
            _uiState.value = _uiState.value.copy(selectedClipIds = emptySet())
        }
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
        diagnosticsJob?.cancel()
        diagnosticsJob = viewModelScope.launch(Dispatchers.Default) {
            delay(120L)
            val currentAssets = assets.value
            val caps = container.diagnosticsEngine.inspectCapabilities()
            val report = container.diagnosticsEngine.inspectPortability(doc, currentAssets, settings.bitrateMbps)
            val doctor = container.diagnosticsEngine.inspectRenderDoctor(doc, currentAssets, settings, caps)
            _uiState.update { it.copy(portabilityReport = report, renderDoctorReport = doctor) }
        }
    }

    private fun commitDocument(
        next: TimelineProjectDocument,
        rebuildMedia: Boolean = true,
        actionLabel: String = "Edit r${next.revision}",
        debounceMediaRebuild: Boolean = false,
    ) {
        val current = _uiState.value.document
        if (next == current) return
        if (undoStack.size >= 40) undoStack.removeFirst()
        undoStack.addLast(TimelineHistoryEntry(label = actionLabel, document = current))
        redoStack.clear()

        _uiState.update {
            it.copy(
                document = next,
                canUndo = undoStack.isNotEmpty(),
                canRedo = false,
                historyEntries = undoStack.toList().reversed(),
            )
        }
        refreshDiagnostics(next)
        if (rebuildMedia) rebuildComposition(debounced = debounceMediaRebuild)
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
                val desiredType = if (assetType == TrackType.IMAGE) TrackType.VIDEO else assetType
                val targetTrack = workingDoc.tracks.firstOrNull { it.type == desiredType && !it.locked }?.id
                    ?: workingDoc.tracks.firstOrNull { it.type == TrackType.VIDEO && !it.locked }?.id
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
            atTimeMs = _playheadMs.value,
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
                atTimeMs = _playheadMs.value,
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
            atTimeMs = _playheadMs.value,
            textConfig = cfg,
        )
        commitDocument(next)
        next.clips.lastOrNull()?.let { selectClip(it.id) }
    }

    fun updateSelectedTextConfig(cfg: TextLayerConfig) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.updateTextConfig(_uiState.value.document, clip.id, cfg), debounceMediaRebuild = true)
    }

    fun splitSelectedAtPlayhead() {
        val clip = _uiState.value.primarySelectedClip ?: return
        val next = TimelineEngine.splitClipAt(_uiState.value.document, clip.id, _playheadMs.value)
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

    fun nudgeSelected(deltaMs: Long) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.nudgeClip(_uiState.value.document, clip.id, deltaMs), actionLabel = "Nudge ${deltaMs}ms")
    }

    fun alignSelectedToPlayhead() {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(
            TimelineEngine.alignClipToPlayhead(_uiState.value.document, clip.id, _playheadMs.value),
            actionLabel = "Align to Playhead",
        )
    }

    fun moveSelectedToTrackDirection(direction: Int) {
        val clip = _uiState.value.primarySelectedClip ?: return
        val next = TimelineEngine.moveClipToAdjacentTrack(_uiState.value.document, clip.id, direction)
        if (next != _uiState.value.document) {
            val moved = next.clips.firstOrNull { it.id == clip.id }
            _uiState.value = _uiState.value.copy(selectedTrackId = moved?.trackId ?: _uiState.value.selectedTrackId)
            commitDocument(next, actionLabel = "Move Clip Track")
        } else {
            _uiState.value = _uiState.value.copy(statusNotice = "No unlocked compatible track in that direction")
        }
    }

    fun trimStartToPlayhead() {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(
            TimelineEngine.trimStartToPlayhead(
                _uiState.value.document,
                clip.id,
                _playheadMs.value,
                _uiState.value.document.rippleModeEnabled,
            ),
            actionLabel = "Trim In to Playhead",
        )
    }

    fun trimEndToPlayhead() {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(
            TimelineEngine.trimEndToPlayhead(
                _uiState.value.document,
                clip.id,
                _playheadMs.value,
                _uiState.value.document.rippleModeEnabled,
            ),
            actionLabel = "Trim Out to Playhead",
        )
    }

    fun splitAllAtPlayhead() {
        val next = TimelineEngine.splitAllTracksAt(_uiState.value.document, _playheadMs.value)
        if (next != _uiState.value.document) {
            commitDocument(next, actionLabel = "Blade All Tracks")
            _uiState.value = _uiState.value.copy(statusNotice = "Split all unlocked clips at playhead")
        } else {
            _uiState.value = _uiState.value.copy(statusNotice = "Move playhead inside clips to Blade All")
        }
    }

    fun extractLoopRange() {
        val doc = _uiState.value.document
        if (doc.loopEndMs <= doc.loopStartMs + 50L) {
            _uiState.value = _uiState.value.copy(statusNotice = "Set Loop In/Out points first to extract a range")
            return
        }
        commitDocument(TimelineEngine.extractLoopRange(doc), actionLabel = "Extract Loop Range")
        _uiState.value = _uiState.value.copy(statusNotice = "Extracted timeline range ${doc.loopStartMs}ms–${doc.loopEndMs}ms")
    }

    fun duplicateSelectedAsOverlay() {
        val clip = _uiState.value.primarySelectedClip ?: return
        val next = TimelineEngine.duplicateClipAsOverlay(_uiState.value.document, clip.id)
        commitDocument(next, actionLabel = "Duplicate as PiP Overlay")
        next.clips.lastOrNull()?.let { selectClip(it.id) }
        _uiState.value = _uiState.value.copy(statusNotice = "Created Picture-in-Picture overlay duplicate")
    }

    fun selectAllOnTrack(trackId: String = _uiState.value.selectedTrackId) {
        val ids = _uiState.value.document.clips.filter { it.trackId == trackId }.map { it.id }.toSet()
        _uiState.value = _uiState.value.copy(
            selectedClipIds = ids,
            statusNotice = "Selected ${ids.size} clip(s) on track",
        )
    }

    fun selectClipsAfterPlayhead() {
        val p = _playheadMs.value
        val ids = _uiState.value.document.clips.filter { it.startTimeMs + it.durationMs > p }.map { it.id }.toSet()
        _uiState.value = _uiState.value.copy(
            selectedClipIds = ids,
            statusNotice = "Selected ${ids.size} clip(s) from playhead forward",
        )
    }

    fun zoomToFitTimeline() {
        val durSec = (_uiState.value.document.totalDurationMs / 1000f).coerceAtLeast(3f)
        val idealZoom = (6.5f / durSec).coerceIn(0.4f, 3.2f)
        _uiState.value = _uiState.value.copy(timelineZoom = idealZoom, statusNotice = "Zoom fitted to timeline (${durSec.toInt()}s)")
    }

    fun jumpToMarker(next: Boolean) {
        val markers = _uiState.value.document.markers.sortedBy { it.timeMs }
        if (markers.isEmpty()) {
            _uiState.value = _uiState.value.copy(statusNotice = "No markers on timeline")
            return
        }
        val cur = _playheadMs.value
        val target = if (next) {
            markers.firstOrNull { it.timeMs > cur + 20L } ?: markers.first()
        } else {
            markers.lastOrNull { it.timeMs < cur - 20L } ?: markers.last()
        }
        setPlayheadMs(target.timeMs)
    }

    fun snapPlayheadToNearestBeat() {
        val beats = _uiState.value.document.markers.filter { it.isBeatMarker }
        if (beats.isEmpty()) {
            val step = (60_000.0 / _uiState.value.document.bpm.coerceIn(40f, 240f)).toLong().coerceAtLeast(250L)
            val snapped = ((_playheadMs.value + step / 2) / step) * step
            setPlayheadMs(snapped)
        } else {
            val cur = _playheadMs.value
            val nearest = beats.minByOrNull { kotlin.math.abs(it.timeMs - cur) } ?: return
            setPlayheadMs(nearest.timeMs)
        }
    }

    fun autoAlignClipsToBeatGrid() {
        val next = TimelineEngine.autoAlignClipsToBeatGrid(_uiState.value.document)
        commitDocument(next, actionLabel = "Auto Beat-Cut Sync")
        _uiState.value = _uiState.value.copy(statusNotice = "Aligned primary video cuts to beat grid")
    }

    fun deleteMarker(markerId: String) {
        commitDocument(TimelineEngine.deleteMarker(_uiState.value.document, markerId), rebuildMedia = false, actionLabel = "Delete Marker")
    }

    fun deleteTrack(trackId: String) {
        val next = TimelineEngine.deleteTrack(_uiState.value.document, trackId)
        if (next != _uiState.value.document) {
            commitDocument(next, actionLabel = "Delete Track")
        } else {
            _uiState.value = _uiState.value.copy(statusNotice = "Primary track cannot be deleted")
        }
    }

    fun clearAllSoloAndMute() {
        commitDocument(TimelineEngine.clearAllSoloAndMute(_uiState.value.document), actionLabel = "Clear Solo & Mute")
        _uiState.value = _uiState.value.copy(statusNotice = "Cleared all track mute & solo flags")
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
        commitDocument(TimelineEngine.insertFreezeFrame(_uiState.value.document, clip.id, _playheadMs.value))
    }

    fun mergeSelectedWithNext() {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.mergeNextClip(_uiState.value.document, clip.id))
    }

    fun setSelectedSpeed(speed: Float) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.updateClipSpeed(_uiState.value.document, clip.id, speed), debounceMediaRebuild = true)
    }

    fun applySpeedRamp(presetName: String) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.applySpeedRampPreset(_uiState.value.document, clip.id, presetName))
    }

    fun updateSpeedRampPoints(points: List<SpeedRampPoint>) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.updateSpeedRampPoints(_uiState.value.document, clip.id, points), debounceMediaRebuild = true)
    }

    fun toggleSelectedReverse() {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.toggleReverse(_uiState.value.document, clip.id))
    }

    fun reverseSelectedKeyframes() {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(
            TimelineEngine.reverseClipKeyframes(_uiState.value.document, clip.id),
            actionLabel = "Reverse Keyframes",
            debounceMediaRebuild = true,
        )
        _uiState.value = _uiState.value.copy(statusNotice = "Reversed keyframe timing for ${clip.title}")
    }

    fun applyMotionPreset(presetName: String) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(
            TimelineEngine.applyMotionPreset(_uiState.value.document, clip.id, presetName),
            actionLabel = "Motion $presetName",
            debounceMediaRebuild = true,
        )
        _uiState.value = _uiState.value.copy(statusNotice = "Applied '$presetName' keyframes to ${clip.title}")
    }

    fun updateTransform(transform: ClipTransform) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(
            TimelineEngine.updateTransform(_uiState.value.document, clip.id, transform),
            actionLabel = "Transform ${clip.title}",
            debounceMediaRebuild = true,
        )
    }

    fun resetTransform() {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.updateTransform(_uiState.value.document, clip.id, ClipTransform()), actionLabel = "Reset Transform")
    }

    fun updateMask(mask: MaskConfig) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(
            TimelineEngine.updateMask(_uiState.value.document, clip.id, mask),
            actionLabel = "Mask ${clip.title}",
            debounceMediaRebuild = true,
        )
    }

    fun updateColourGrade(grade: ColourGradeConfig) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(
            TimelineEngine.updateColourGrade(_uiState.value.document, clip.id, grade),
            actionLabel = "Colour ${clip.title}",
            debounceMediaRebuild = true,
        )
    }

    fun resetColourGrade() {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.updateColourGrade(_uiState.value.document, clip.id, ColourGradeConfig()), actionLabel = "Reset Colour")
    }

    fun copyColourGrade() {
        val clip = _uiState.value.primarySelectedClip ?: return
        _uiState.value = _uiState.value.copy(
            copiedColourGrade = clip.colourGrade,
            statusNotice = "Copied colour grade from ${clip.title}",
        )
    }

    fun pasteColourGrade() {
        val clip = _uiState.value.primarySelectedClip ?: return
        val grade = _uiState.value.copiedColourGrade ?: return
        commitDocument(TimelineEngine.updateColourGrade(_uiState.value.document, clip.id, grade), actionLabel = "Paste Colour Grade")
        _uiState.value = _uiState.value.copy(statusNotice = "Pasted colour grade onto ${clip.title}")
    }

    fun autoBalanceColourGrade() {
        val clip = _uiState.value.primarySelectedClip ?: return
        val balanced = clip.colourGrade.copy(
            exposure = 0.08f,
            contrast = 1.14f,
            highlights = -0.06f,
            shadows = 0.12f,
            saturation = 1.08f,
            vibrance = 0.16f,
        )
        commitDocument(TimelineEngine.updateColourGrade(_uiState.value.document, clip.id, balanced), actionLabel = "Auto-Balance Colour")
        _uiState.value = _uiState.value.copy(statusNotice = "Auto-balanced exposure, contrast, and vibrance")
    }

    fun updateAudioMix(mix: AudioMixConfig) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(
            TimelineEngine.updateAudioMix(_uiState.value.document, clip.id, mix),
            actionLabel = "Audio Mix",
            debounceMediaRebuild = true,
        )
    }

    fun resetAudioMix() {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.updateAudioMix(_uiState.value.document, clip.id, AudioMixConfig()), actionLabel = "Reset Audio Mix")
    }

    fun copyAudioMix() {
        val clip = _uiState.value.primarySelectedClip ?: return
        _uiState.value = _uiState.value.copy(
            copiedAudioMix = clip.audioMix,
            statusNotice = "Copied audio mix & 5-band EQ",
        )
    }

    fun pasteAudioMix() {
        val clip = _uiState.value.primarySelectedClip ?: return
        val mix = _uiState.value.copiedAudioMix ?: return
        commitDocument(TimelineEngine.updateAudioMix(_uiState.value.document, clip.id, mix), actionLabel = "Paste Audio Mix")
        _uiState.value = _uiState.value.copy(statusNotice = "Pasted audio mix onto ${clip.title}")
    }

    fun applyAudioMasteringPreset(presetName: String) {
        val clip = _uiState.value.primarySelectedClip ?: return
        val m = clip.audioMix
        val nextMix = when (presetName) {
            "AMV Punch" -> m.copy(eq60HzDb = 4.5f, eq250HzDb = -2f, eq1kHzDb = 1.5f, eq4kHzDb = 3.5f, eq12kHzDb = 4f, limiterEnabled = true)
            "Vocal Clarity" -> m.copy(eq60HzDb = -5f, eq250HzDb = -1.5f, eq1kHzDb = 2.5f, eq4kHzDb = 4.5f, eq12kHzDb = 2f, noiseGateThreshold = 0.04f, limiterEnabled = true)
            "Deep Sub" -> m.copy(eq60HzDb = 6f, eq250HzDb = 2.5f, eq1kHzDb = -1f, eq4kHzDb = -1f, eq12kHzDb = 0f, limiterEnabled = true)
            "Podcast Clean" -> m.copy(eq60HzDb = -6f, eq250HzDb = -1f, eq1kHzDb = 2f, eq4kHzDb = 3f, eq12kHzDb = 1f, noiseGateThreshold = 0.05f, delayMix = 0f, reverbMix = 0f, limiterEnabled = true)
            "Lo-Fi Warm" -> m.copy(eq60HzDb = 2f, eq250HzDb = 3f, eq1kHzDb = 0f, eq4kHzDb = -3.5f, eq12kHzDb = -6f, reverbMix = 0.25f)
            "Arena Space" -> m.copy(eq60HzDb = 3f, eq250HzDb = 0f, eq1kHzDb = 1f, eq4kHzDb = 2.5f, eq12kHzDb = 3.5f, delayMix = 0.3f, reverbMix = 0.45f, limiterEnabled = true)
            else -> AudioMixConfig()
        }
        commitDocument(TimelineEngine.updateAudioMix(_uiState.value.document, clip.id, nextMix), actionLabel = "Audio $presetName")
        _uiState.value = _uiState.value.copy(statusNotice = "Applied '$presetName' EQ + DSP mastering")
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
        commitDocument(
            TimelineEngine.addOrUpdateEffect(_uiState.value.document, clip.id, effect),
            actionLabel = "FX ${effect.type.displayName}",
            debounceMediaRebuild = true,
        )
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

    fun toggleSelectedEffectsBypass() {
        val clip = _uiState.value.primarySelectedClip ?: return
        val next = TimelineEngine.toggleClipEffectsBypass(_uiState.value.document, clip.id)
        commitDocument(next, actionLabel = "Toggle FX Bypass")
        val bypassed = next.clips.firstOrNull { it.id == clip.id }?.effectsBypassed == true
        _uiState.value = _uiState.value.copy(statusNotice = if (bypassed) "Shaders bypassed for ${clip.title}" else "Shaders active for ${clip.title}")
    }

    fun clearSelectedEffects() {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.clearClipEffects(_uiState.value.document, clip.id), actionLabel = "Clear All FX")
        _uiState.value = _uiState.value.copy(statusNotice = "Cleared all shaders on ${clip.title}")
    }

    fun applyShaderRecipe(recipeName: String) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.applyShaderRecipe(_uiState.value.document, clip.id, recipeName), actionLabel = "Recipe $recipeName")
        _uiState.value = _uiState.value.copy(statusNotice = "Loaded '$recipeName' shader stack")
    }

    fun applyViralEffectPreset(
        preset: ViralEffectPreset,
        asAdjustmentLayer: Boolean = false,
        stackOnExisting: Boolean = false,
    ) {
        val clip = _uiState.value.primarySelectedClip
        val useLayer = asAdjustmentLayer || clip == null
        val beforeIds = _uiState.value.document.clips.map { it.id }.toSet()
        val next = TimelineEngine.applyViralEffectPreset(
            doc = _uiState.value.document,
            clipId = clip?.id,
            preset = preset,
            asAdjustmentLayer = useLayer,
            atTimeMs = _playheadMs.value,
            stackOnExisting = stackOnExisting,
        )
        commitDocument(
            next,
            actionLabel = "Effect: ${preset.name}",
            debounceMediaRebuild = true,
        )
        if (useLayer) {
            val newLayer = next.clips.lastOrNull { it.id !in beforeIds }
            if (newLayer != null) {
                selectClip(newLayer.id)
            }
        }
        _uiState.value = _uiState.value.copy(
            activeViralEffectId = preset.id,
            statusNotice = if (useLayer) {
                "Added FX bar '${preset.name}' to timeline"
            } else {
                "Applied '${preset.name}' (${preset.tab.label})"
            },
        )
    }

    fun toggleFavoriteViralEffect(effectId: String) {
        _uiState.update { curr ->
            val nextFavs = if (effectId in curr.favoriteViralEffectIds) {
                curr.favoriteViralEffectIds - effectId
            } else {
                curr.favoriteViralEffectIds + effectId
            }
            curr.copy(favoriteViralEffectIds = nextFavs)
        }
    }

    fun addAdjustmentLayerClip() {
        val next = TimelineEngine.addAdjustmentClip(_uiState.value.document, _playheadMs.value)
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
        val playMs = _playheadMs.value
        if (selected != null && setInPoint && playMs == doc.loopStartMs) {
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
        val nextStart = if (setInPoint) playMs else doc.loopStartMs
        val nextEnd = if (!setInPoint) playMs.coerceAtLeast(nextStart + 400L)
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
        val localOffset = (_playheadMs.value - clip.startTimeMs).coerceIn(0L, clip.durationMs)
        commitDocument(
            TimelineEngine.addKeyframe(_uiState.value.document, clip.id, property, localOffset, value, mode),
            actionLabel = "Set Keyframe",
            debounceMediaRebuild = true,
        )
    }

    fun toggleKeyframeAtPlayhead() {
        val clip = _uiState.value.primarySelectedClip ?: return
        val localOffset = (_playheadMs.value - clip.startTimeMs).coerceIn(0L, clip.durationMs)
        val atPlayhead = clip.keyframes.filter { kotlin.math.abs(it.timeOffsetMs - localOffset) <= 65L }
        if (atPlayhead.isNotEmpty()) {
            var nextDoc = _uiState.value.document
            atPlayhead.forEach { kf ->
                nextDoc = TimelineEngine.deleteKeyframe(nextDoc, clip.id, kf.id)
            }
            commitDocument(nextDoc, actionLabel = "Remove Keyframe", debounceMediaRebuild = true)
            _uiState.value = _uiState.value.copy(statusNotice = "Removed keyframe at ${localOffset}ms")
        } else {
            val evaluatedScale = TimelineEngine.evaluateKeyframeValue(clip.keyframes, KeyframeProperty.SCALE, localOffset, clip.transform.scaleX)
            commitDocument(
                TimelineEngine.addKeyframe(_uiState.value.document, clip.id, KeyframeProperty.SCALE, localOffset, evaluatedScale, InterpolationMode.BEZIER),
                actionLabel = "Add Keyframe",
                debounceMediaRebuild = true,
            )
            _uiState.value = _uiState.value.copy(statusNotice = "Added keyframe at ${localOffset}ms")
        }
    }

    fun deleteKeyframe(keyframeId: String) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(
            TimelineEngine.deleteKeyframe(_uiState.value.document, clip.id, keyframeId),
            actionLabel = "Delete Keyframe",
            debounceMediaRebuild = true,
        )
    }

    fun updateKeyframeHandles(keyframeId: String, handleInY: Float, handleOutY: Float) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.updateKeyframeHandles(_uiState.value.document, clip.id, keyframeId, handleInY, handleOutY), debounceMediaRebuild = true)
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
        commitDocument(TimelineEngine.pasteClipKeyframes(_uiState.value.document, clip.id, copied), debounceMediaRebuild = true)
        _uiState.value = _uiState.value.copy(statusNotice = "Pasted ${copied.size} keyframe(s) to ${clip.title}")
    }

    fun applyAmvPreset(presetName: String) {
        val clip = _uiState.value.primarySelectedClip ?: return
        commitDocument(TimelineEngine.applyAmvBeatPreset(_uiState.value.document, clip.id, presetName))
    }

    fun addBeatMarkerAtPlayhead(label: String = "Beat") {
        commitDocument(TimelineEngine.addMarker(_uiState.value.document, _playheadMs.value, label, isBeat = true), rebuildMedia = false)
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

    fun clearFinishedExports() {
        viewModelScope.launch {
            container.localProjectRepository.clearFinishedExports()
            _uiState.value = _uiState.value.copy(statusNotice = "Cleared finished export history")
        }
    }

    // --- CapCut Signature Features (Beat Highlight, Captions, Voice FX, Retouch, Canvas, Cover) ---

    fun toggleBeatAtPlayhead(): Boolean {
        val playMs = _playheadMs.value
        val (next, added) = TimelineEngine.toggleBeatMarkerAt(_uiState.value.document, playMs)
        commitDocument(next, rebuildMedia = false, actionLabel = if (added) "Add Beat" else "Delete Beat")
        _uiState.value = _uiState.value.copy(
            statusNotice = if (added) "Beat marker added at ${playMs}ms" else "Removed beat marker at playhead",
        )
        return added
    }

    fun detectAudioBeats(sensitivity: Float = 0.58f) {
        val doc = _uiState.value.document
        viewModelScope.launch {
            val selectedAudio = doc.clips.firstOrNull {
                it.id in _uiState.value.selectedClipIds && (it.mediaType == TrackType.AUDIO || it.mediaType == TrackType.VIDEO)
            } ?: doc.clips.firstOrNull { it.mediaType == TrackType.AUDIO }
                ?: doc.clips.firstOrNull { it.mediaType == TrackType.VIDEO }
                ?: doc.clips.firstOrNull()

            val targetDur = (selectedAudio?.durationMs ?: doc.totalDurationMs).coerceAtLeast(3_000L)
            val matchedAsset = selectedAudio?.mediaUri?.let { uri -> assets.value.firstOrNull { it.uriString == uri } }
            var waveform = matchedAsset?.waveformJson?.let { raw ->
                runCatching { json.decodeFromString<List<Float>>(raw) }.getOrNull()
            }.orEmpty()

            if (waveform.size < 8 && selectedAudio?.mediaUri != null) {
                val decoded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    container.mediaAnalyzer.analyzeAudioWaveformAndBeats(
                        uri = Uri.parse(selectedAudio.mediaUri),
                        durationMs = targetDur,
                    )
                }
                waveform = decoded.first
                if (matchedAsset != null && waveform.isNotEmpty()) {
                    container.database.mediaAssetDao().upsert(
                        matchedAsset.copy(
                            waveformJson = json.encodeToString(waveform),
                            beatMarkersJson = json.encodeToString(decoded.second),
                        )
                    )
                }
            }

            val inferredBpm = if (waveform.size >= 16) {
                container.mediaAnalyzer.inferBpmFromWaveform(waveform, targetDur, doc.bpm)
            } else {
                doc.bpm.coerceIn(85f, 165f)
            }

            val rawBeats = container.mediaAnalyzer.detectBeatsFromWaveform(
                scaledWaveform = waveform,
                durationMs = targetDur,
                sensitivity = sensitivity,
                targetBpmHint = inferredBpm,
            )
            val offset = selectedAudio?.startTimeMs ?: 0L
            val shifted = rawBeats.map { (it + offset).coerceIn(0L, doc.totalDurationMs.coerceAtLeast(targetDur)) }.distinct().sorted()

            val updatedDoc = TimelineEngine.replaceBeatMarkers(doc.copy(bpm = inferredBpm), shifted)
            commitDocument(updatedDoc, rebuildMedia = false, actionLabel = "Auto Beat Match (${inferredBpm.toInt()} BPM)")
            _uiState.value = _uiState.value.copy(
                statusNotice = "Detected ${shifted.size} beats (${inferredBpm.toInt()} BPM)",
            )
        }
    }

    fun clearAllBeatMarkers() {
        commitDocument(TimelineEngine.clearAllBeatMarkers(_uiState.value.document), rebuildMedia = false, actionLabel = "Clear Beats")
        _uiState.value = _uiState.value.copy(statusNotice = "Cleared all beat markers")
    }

    fun autoCutToBeats(addBeatFlash: Boolean = true) {
        val next = TimelineEngine.autoCutAndFlashToBeats(_uiState.value.document, addBeatFlash = addBeatFlash)
        commitDocument(next, actionLabel = "Auto-Cut to Beats")
        _uiState.value = _uiState.value.copy(statusNotice = if (addBeatFlash) "Synced cuts + beat flashes to markers" else "Synced cuts to beat markers")
    }

    fun generateBatchCaptions(script: String, presetName: String, wordByWord: Boolean) {
        val lines = script.split(Regex("[\\r\\n]+|(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf("KAIRO STUDIO", "AUTO CAPTION", "BEAT SYNC") }
        val next = TimelineEngine.generateTimedCaptions(
            doc = _uiState.value.document,
            rawLines = lines,
            startMs = _playheadMs.value,
            presetName = presetName,
            wordByWord = wordByWord,
        )
        commitDocument(next, actionLabel = "Auto Captions")
        _uiState.value = _uiState.value.copy(statusNotice = "Generated ${lines.size} timed caption block(s)")
    }

    fun toggleVoiceIsolation(enabled: Boolean) {
        val clip = _uiState.value.primarySelectedClip
            ?: _uiState.value.document.clips.firstOrNull { it.mediaType == TrackType.AUDIO || it.mediaType == TrackType.VIDEO }
            ?: return
        commitDocument(TimelineEngine.applyVoiceIsolation(_uiState.value.document, clip.id, enabled), actionLabel = "Voice Isolation")
        _uiState.value = _uiState.value.copy(
            statusNotice = if (enabled) "Voice isolation active on ${clip.title}" else "Voice isolation disabled",
        )
    }

    fun applyVoiceEffect(effectName: String) {
        val clip = _uiState.value.primarySelectedClip
            ?: _uiState.value.document.clips.firstOrNull { it.mediaType == TrackType.AUDIO || it.mediaType == TrackType.VIDEO }
            ?: return
        commitDocument(TimelineEngine.applyVoiceEffect(_uiState.value.document, clip.id, effectName), actionLabel = "Voice FX $effectName")
        _uiState.value = _uiState.value.copy(statusNotice = "Applied '$effectName' voice filter to ${clip.title}")
    }

    fun applyRetouchAndEnhance(
        skinSmooth: Float,
        clarity: Float,
        warmGlow: Float,
        motionBlur: Float,
        stabilizeCrop: Float,
    ) {
        val clip = _uiState.value.primarySelectedClip
            ?: _uiState.value.document.clips.firstOrNull { it.mediaType == TrackType.VIDEO || it.mediaType == TrackType.IMAGE || it.mediaType == TrackType.OVERLAY }
            ?: return
        commitDocument(
            TimelineEngine.applyRetouchAndEnhance(_uiState.value.document, clip.id, skinSmooth, clarity, warmGlow, motionBlur, stabilizeCrop),
            actionLabel = "Retouch & Enhance",
        )
        _uiState.value = _uiState.value.copy(statusNotice = "Applied Retouch, Clarity & Stabilization to ${clip.title}")
    }

    fun toggleAutoRemoveBackground(enabled: Boolean, strength: Float = 0.62f, autoAdaptive: Boolean = true) {
        val clip = _uiState.value.primarySelectedClip
            ?: _uiState.value.document.clips.firstOrNull { it.mediaType == TrackType.VIDEO || it.mediaType == TrackType.IMAGE || it.mediaType == TrackType.OVERLAY }
            ?: return
        if (enabled) {
            selectClip(clip.id)
            addOrUpdateEffect(
                EffectNode(
                    type = EffectType.CHROMA_KEY,
                    intensity = 0.92f,
                    paramA = strength.coerceIn(0.1f, 0.95f),
                    paramB = if (autoAdaptive) 0.78f else 0.30f,
                ),
            )
            _uiState.value = _uiState.value.copy(
                statusNotice = if (autoAdaptive) "Auto Remove Background enabled on ${clip.title}" else "Chroma Key cutout enabled on ${clip.title}",
            )
        } else {
            val chromaId = clip.effects.firstOrNull { it.type == EffectType.CHROMA_KEY }?.id ?: return
            removeEffect(chromaId)
            _uiState.value = _uiState.value.copy(statusNotice = "Background cutout removed")
        }
    }

    fun toggleChromaKeyCutout(enabled: Boolean, similarity: Float = 0.62f) {
        toggleAutoRemoveBackground(enabled = enabled, strength = similarity, autoAdaptive = true)
    }

    fun updateCanvasBackground(styleName: String, colorHex: Long) {
        val doc = _uiState.value.document
        commitDocument(
            doc.copy(canvasStyleName = styleName, canvasColorHex = colorHex, revision = doc.revision + 1),
            actionLabel = "Canvas $styleName",
        )
        _uiState.value = _uiState.value.copy(statusNotice = "Canvas backdrop set to $styleName")
    }

    fun saveProjectCover(title: String, subtitle: String, tintColorHex: Long) {
        val doc = _uiState.value.document
        val cleanTitle = title.trim().ifBlank { doc.title }.take(60)
        viewModelScope.launch {
            val coverFile = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val coversDir = File(container.appContext.filesDir, "covers").apply { mkdirs() }
                val outFile = File(coversDir, "${doc.projectId}_cover.jpg")
                val bmp = android.graphics.Bitmap.createBitmap(540, 960, android.graphics.Bitmap.Config.ARGB_8888)
                val canvas = android.graphics.Canvas(bmp)
                canvas.drawColor((0xFF101319L).toInt())

                val firstThumbPath = assets.value.firstOrNull { !it.thumbnailPath.isNullOrBlank() }?.thumbnailPath
                if (firstThumbPath != null && File(firstThumbPath).exists()) {
                    val decoded = android.graphics.BitmapFactory.decodeFile(firstThumbPath)
                    if (decoded != null) {
                        val destRect = android.graphics.Rect(0, 0, bmp.width, bmp.height)
                        canvas.drawBitmap(decoded, null, destRect, null)
                        decoded.recycle()
                    }
                }

                val tintPaint = android.graphics.Paint().apply {
                    color = tintColorHex.toInt()
                    alpha = 115
                }
                canvas.drawRect(0f, 0f, bmp.width.toFloat(), bmp.height.toFloat(), tintPaint)

                val scrimPaint = android.graphics.Paint().apply {
                    shader = android.graphics.LinearGradient(
                        0f,
                        bmp.height * 0.45f,
                        0f,
                        bmp.height.toFloat(),
                        android.graphics.Color.TRANSPARENT,
                        0xEB07090C.toInt(),
                        android.graphics.Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, bmp.height * 0.4f, bmp.width.toFloat(), bmp.height.toFloat(), scrimPaint)

                val titlePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    textSize = 52f
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                }
                canvas.drawText(cleanTitle.take(18), 36f, bmp.height - 135f, titlePaint)

                if (subtitle.isNotBlank()) {
                    val subPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = 0xFF00E5FF.toInt()
                        textSize = 28f
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                    }
                    canvas.drawText(subtitle.trim().take(28), 36f, bmp.height - 86f, subPaint)
                }

                java.io.FileOutputStream(outFile).use { out ->
                    bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, out)
                }
                bmp.recycle()
                outFile
            }
            val updatedDoc = doc.copy(title = cleanTitle, revision = doc.revision + 1)
            container.localProjectRepository.saveDocument(updatedDoc)
            container.localProjectRepository.updateProjectThumbnail(doc.projectId, coverFile.absolutePath, cleanTitle)
            _uiState.value = _uiState.value.copy(
                document = updatedDoc,
                statusNotice = "Saved project cover for '$cleanTitle'",
            )
        }
    }

    fun insertFromCustomPicker(
        uris: List<Uri>,
        existingAssets: List<MediaAssetEntity>,
        sfxPresets: List<SfxPreset>,
        asOverlay: Boolean = false,
    ) {
        if (existingAssets.isNotEmpty()) {
            val docId = _uiState.value.document.projectId
            viewModelScope.launch {
                val assetDao = container.database.mediaAssetDao()
                var workingDoc = _uiState.value.document
                existingAssets.forEach { src ->
                    val targetAsset = if (src.projectId == docId) {
                        src
                    } else {
                        src.copy(
                            id = UUID.randomUUID().toString(),
                            projectId = docId,
                            importedAt = System.currentTimeMillis(),
                        ).also { assetDao.upsert(it) }
                    }
                    val assetType = runCatching { TrackType.valueOf(targetAsset.mediaType) }.getOrDefault(TrackType.VIDEO)
                    val desiredType = if (asOverlay) TrackType.OVERLAY else if (assetType == TrackType.IMAGE) TrackType.VIDEO else assetType
                    val targetTrack = workingDoc.tracks.firstOrNull { it.type == desiredType && !it.locked }?.id
                        ?: workingDoc.tracks.firstOrNull { !it.locked }?.id ?: "track_v1"
                    workingDoc = TimelineEngine.addClip(
                        doc = workingDoc,
                        trackId = targetTrack,
                        title = targetAsset.displayName,
                        mediaUri = targetAsset.uriString,
                        mediaType = if (asOverlay) TrackType.OVERLAY else assetType,
                        durationMs = targetAsset.durationMs,
                        atTimeMs = _playheadMs.value,
                    )
                }
                commitDocument(workingDoc, actionLabel = "Insert Library Clips")
                workingDoc.clips.lastOrNull()?.let { selectClip(it.id) }
                _uiState.value = _uiState.value.copy(statusNotice = "Added ${existingAssets.size} library item(s)")
            }
        }
        if (uris.isNotEmpty()) {
            importMultipleMedia(uris, if (asOverlay) TrackType.OVERLAY else null)
        }
        sfxPresets.forEach { preset ->
            synthesizeAndInsertSfx(preset)
        }
    }

    private fun rebuildComposition(debounced: Boolean = false) {
        compositionBuildJob?.cancel()
        compositionBuildJob = viewModelScope.launch {
            if (debounced) delay(180L)
            val st = _uiState.value
            val currentAssets = assets.value
            val built = withContext(Dispatchers.Default) {
                container.compositionBuilder.buildComposition(
                    doc = st.document,
                    assets = currentAssets,
                    previewQuality = st.activePreviewQuality,
                    useProxyUris = st.useProxyPreview,
                )
            }
            _composition.value = built
        }
    }

    // --- Kairo AI Auto-Director & Effortless Viral Styles ---

    fun askAiDirector(goal: String) {
        aiDirectorJob?.cancel()
        aiDirectorJob = viewModelScope.launch {
            _aiDirectorState.value = AiDirectorUiState.Loading("Inspecting your clips & beat markers...")
            try {
                val doc = _uiState.value.document
                val previewBitmap = withContext(Dispatchers.IO) {
                    val thumbPath = assets.value.firstOrNull { !it.thumbnailPath.isNullOrBlank() }?.thumbnailPath
                    if (thumbPath != null && File(thumbPath).exists()) {
                        runCatching { BitmapFactory.decodeFile(thumbPath) }.getOrNull()
                    } else null
                }
                val (plan, modelUsed) = container.aiDirector.generateEditPlan(
                    userGoal = goal,
                    document = doc,
                    previewBitmap = previewBitmap,
                    onStreamProgress = { chars ->
                        _aiDirectorState.value = AiDirectorUiState.Streaming(
                            streamedChars = chars,
                            stage = "Designing cuts, curves & shaders...",
                        )
                    },
                )
                previewBitmap?.recycle()
                _aiDirectorState.value = AiDirectorUiState.Success(plan = plan, modelUsed = modelUsed)
            } catch (e: TimeoutCancellationException) {
                Log.e("StudioViewModel", "AI Director timed out", e)
                _aiDirectorState.value = AiDirectorUiState.Error("AI Director timed out. Please try again or tap a 1-tap style below.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("StudioViewModel", "AI Director failed", e)
                _aiDirectorState.value = AiDirectorUiState.Error(
                    e.localizedMessage ?: "Could not reach AI Director. Check network and retry.",
                )
            }
        }
    }

    fun applyAiDirectorPlan(plan: AiDirectorPlan) {
        val next = TimelineEngine.applyAiDirectorPlan(_uiState.value.document, plan)
        commitDocument(next, actionLabel = "AI: ${plan.editTitle.take(20)}")
        next.clips.firstOrNull { it.trackId == "track_v1" }?.let { selectClip(it.id) }
        _uiState.value = _uiState.value.copy(
            statusNotice = "Applied AI Edit '${plan.editTitle}' (${plan.shaderEffects.size} shaders + ${plan.speedRampPreset} velocity)",
        )
    }

    fun applyOneTapViralStyle(styleId: String) {
        val recipe = KairoViralStyles.findById(styleId)
        val next = TimelineEngine.applyViralStylePreset(_uiState.value.document, recipe.id)
        commitDocument(next, actionLabel = "Style: ${recipe.title}")
        next.clips.firstOrNull { it.trackId == "track_v1" }?.let { selectClip(it.id) }
        _uiState.value = _uiState.value.copy(
            statusNotice = "Applied '${recipe.title}' (${recipe.speedRampPreset} velocity + ${recipe.shaderEffects.size} shaders) — tap Undo anytime",
        )
    }

    fun clearAiDirectorState() {
        aiDirectorJob?.cancel()
        _aiDirectorState.value = AiDirectorUiState.Idle
    }
}
