package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.diagnostics.DeviceCapabilitiesSnapshot
import com.example.core.model.AspectRatioPreset
import com.example.core.model.AudioMixConfig
import com.example.core.model.BlendModeType
import com.example.core.model.ClipTransform
import com.example.core.model.ColourGradeConfig
import com.example.core.model.EffectCategory
import com.example.core.model.EffectNode
import com.example.core.model.EffectType
import com.example.core.model.ExportSettings
import com.example.core.model.InterpolationMode
import com.example.core.model.KairoViralEffectsCatalog
import com.example.core.model.KeyframePoint
import com.example.core.model.KeyframeProperty
import com.example.core.model.MaskConfig
import com.example.core.model.SpeedRampPoint
import com.example.core.model.StudioWorkspace
import com.example.core.model.TextLayerConfig
import com.example.core.model.TimelineClip
import com.example.core.model.TimelineProjectDocument
import com.example.core.model.TrackType
import com.example.core.model.WorkspaceDensityMode
import com.example.core.timeline.TimelineEngine
import com.example.data.local.ExportJobEntity
import com.example.data.local.MediaAssetEntity
import com.example.data.local.UserPresetEntity
import com.example.media.SfxPreset
import com.example.media.VoiceoverState
import com.example.ui.components.KairoCollapsibleCard
import com.example.ui.components.KairoSectionCard
import com.example.ui.components.formatTimecode
import com.example.ui.theme.LocalKairoColors
import com.example.ui.viewmodel.StudioUiState
import kotlin.math.abs

@Composable
fun StudioWorkspaceInspector(
    state: StudioUiState,
    assets: List<MediaAssetEntity>,
    presets: List<UserPresetEntity>,
    exportJobs: List<ExportJobEntity>,
    voiceoverState: VoiceoverState,
    capabilities: DeviceCapabilitiesSnapshot,
    densityMode: WorkspaceDensityMode = WorkspaceDensityMode.STANDARD,
    onSearchQueryChange: (String) -> Unit,
    onSplit: () -> Unit,
    onTrim: (Long, Long) -> Unit,
    onSlip: (Long) -> Unit,
    onSlide: (Long) -> Unit,
    onDetachAudio: () -> Unit,
    onDeleteSelected: () -> Unit,
    onDuplicate: () -> Unit,
    onFreezeFrame: () -> Unit,
    onMergeNext: () -> Unit,
    onCloseGaps: () -> Unit,
    onReplaceSelectedClipMedia: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onApplySpeedRamp: (String) -> Unit,
    onUpdateSpeedRampPoints: (List<SpeedRampPoint>) -> Unit,
    onToggleReverse: () -> Unit,
    onToggleSnap: () -> Unit,
    onToggleRipple: () -> Unit,
    onSetAspectRatio: (AspectRatioPreset) -> Unit,
    onAddTextOverlay: (String, String, Boolean) -> Unit,
    onUpdateTextConfig: (TextLayerConfig) -> Unit,
    onUpdateTransform: (ClipTransform) -> Unit,
    onResetTransform: () -> Unit,
    onUpdateMask: (MaskConfig) -> Unit,
    onAddOrUpdateEffect: (EffectNode) -> Unit,
    onApplyEffectToSelectedClips: (EffectNode) -> Unit,
    onRemoveEffect: (String) -> Unit,
    onMoveEffect: (String, Int) -> Unit,
    onResetEffect: (String) -> Unit,
    onToggleSoloEffect: (String) -> Unit,
    onCopyEffectStack: () -> Unit,
    onPasteEffectStack: () -> Unit,
    onAddAdjustmentLayer: () -> Unit,
    onSetTransition: (String, Long) -> Unit,
    onSaveEffectsPreset: (String) -> Unit,
    onSaveAnimationBlueprint: (String) -> Unit,
    onApplyUserPreset: (UserPresetEntity) -> Unit,
    onAddKeyframe: (KeyframeProperty, Float, InterpolationMode) -> Unit,
    onDeleteKeyframe: (String) -> Unit,
    onUpdateKeyframeHandles: (String, Float, Float) -> Unit,
    onCopyKeyframes: () -> Unit,
    onPasteKeyframes: () -> Unit,
    onUpdateColourGrade: (ColourGradeConfig) -> Unit,
    onResetColourGrade: () -> Unit,
    onUpdateAudioMix: (AudioMixConfig) -> Unit,
    onResetAudioMix: () -> Unit,
    onNormaliseSelectedAudio: () -> Unit,
    onGenerateBeatGrid: (Float) -> Unit,
    onAddBeatPin: () -> Unit,
    onStartVoiceover: () -> Unit,
    onStopVoiceoverInsert: () -> Unit,
    onSynthesizeSfx: (SfxPreset) -> Unit,
    onGroupNestedSequence: (String) -> Unit,
    onInsertExistingAsset: (MediaAssetEntity, Boolean) -> Unit,
    onRelinkAssetClick: (MediaAssetEntity) -> Unit,
    onUpdateExportSettings: (ExportSettings) -> Unit,
    onRunRenderDoctorFix: (String) -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: (String) -> Unit,
    onImportVideo: () -> Unit,
    onImportAudio: () -> Unit,
    onNudgeSelected: (Long) -> Unit = {},
    onAlignSelectedToPlayhead: () -> Unit = {},
    onMoveSelectedToTrackDirection: (Int) -> Unit = {},
    onTrimStartToPlayhead: () -> Unit = {},
    onTrimEndToPlayhead: () -> Unit = {},
    onSplitAllAtPlayhead: () -> Unit = {},
    onExtractLoopRange: () -> Unit = {},
    onDuplicateSelectedAsOverlay: () -> Unit = {},
    onSelectAllOnTrack: () -> Unit = {},
    onSelectClipsAfterPlayhead: () -> Unit = {},
    onAutoAlignClipsToBeatGrid: () -> Unit = {},
    onToggleEffectsBypass: () -> Unit = {},
    onClearEffects: () -> Unit = {},
    onApplyShaderRecipe: (String) -> Unit = {},
    onApplyMotionPreset: (String) -> Unit = {},
    onReverseKeyframes: () -> Unit = {},
    onSeekToTimeMs: (Long) -> Unit = {},
    onCopyAudioMix: () -> Unit = {},
    onPasteAudioMix: () -> Unit = {},
    onApplyAudioMasteringPreset: (String) -> Unit = {},
    onCopyColourGrade: () -> Unit = {},
    onPasteColourGrade: () -> Unit = {},
    onAutoBalanceColourGrade: () -> Unit = {},
    onClearFinishedExports: () -> Unit = {},
    onOpenEffectsLibrary: () -> Unit = {},
) {
    val selected = state.primarySelectedClip
    val query = state.inspectorSearchQuery.trim()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Unified Searchable Inspector Bar
        OutlinedTextField(
            value = state.inspectorSearchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Filter inspector (${state.activeWorkspace.label} properties)...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (state.inspectorSearchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("inspector_search_input"),
        )

        when (state.activeWorkspace) {
            StudioWorkspace.EDIT -> EditWorkspacePanel(
                document = state.document,
                assets = assets,
                selected = selected,
                selectedCount = state.selectedClipIds.size,
                densityMode = densityMode,
                searchQuery = query,
                onImportVideo = onImportVideo,
                onImportAudio = onImportAudio,
                onInsertExistingAsset = onInsertExistingAsset,
                onRelinkAssetClick = onRelinkAssetClick,
                onReplaceSelectedClipMedia = onReplaceSelectedClipMedia,
                onSplit = onSplit,
                onTrim = onTrim,
                onSlip = onSlip,
                onSlide = onSlide,
                onDetachAudio = onDetachAudio,
                onDeleteSelected = onDeleteSelected,
                onDuplicate = onDuplicate,
                onFreezeFrame = onFreezeFrame,
                onMergeNext = onMergeNext,
                onCloseGaps = onCloseGaps,
                onAddAdjustmentLayer = onAddAdjustmentLayer,
                onSetSpeed = onSetSpeed,
                onApplySpeedRamp = onApplySpeedRamp,
                onToggleReverse = onToggleReverse,
                onToggleSnap = onToggleSnap,
                onToggleRipple = onToggleRipple,
                onSetAspectRatio = onSetAspectRatio,
                onAddTextOverlay = onAddTextOverlay,
                onUpdateTextConfig = onUpdateTextConfig,
                onGroupNestedSequence = onGroupNestedSequence,
                onNudgeSelected = onNudgeSelected,
                onAlignSelectedToPlayhead = onAlignSelectedToPlayhead,
                onMoveSelectedToTrackDirection = onMoveSelectedToTrackDirection,
                onTrimStartToPlayhead = onTrimStartToPlayhead,
                onTrimEndToPlayhead = onTrimEndToPlayhead,
                onSplitAllAtPlayhead = onSplitAllAtPlayhead,
                onExtractLoopRange = onExtractLoopRange,
                onDuplicateSelectedAsOverlay = onDuplicateSelectedAsOverlay,
                onSelectAllOnTrack = onSelectAllOnTrack,
                onSelectClipsAfterPlayhead = onSelectClipsAfterPlayhead,
                onAutoAlignClipsToBeatGrid = onAutoAlignClipsToBeatGrid,
            )

            StudioWorkspace.COMPOSITION -> CompositionWorkspacePanel(
                selected = selected,
                densityMode = densityMode,
                searchQuery = query,
                onUpdateTransform = onUpdateTransform,
                onResetTransform = onResetTransform,
                onUpdateMask = onUpdateMask,
            )

            StudioWorkspace.EFFECTS -> EffectsWorkspacePanel(
                selected = selected,
                selectedCount = state.selectedClipIds.size,
                soloEffectId = state.document.soloEffectId,
                copiedEffectStack = state.copiedEffectStack,
                presets = presets,
                densityMode = densityMode,
                searchQuery = query,
                onAddOrUpdateEffect = onAddOrUpdateEffect,
                onApplyEffectToSelectedClips = onApplyEffectToSelectedClips,
                onRemoveEffect = onRemoveEffect,
                onMoveEffect = onMoveEffect,
                onResetEffect = onResetEffect,
                onToggleSoloEffect = onToggleSoloEffect,
                onCopyEffectStack = onCopyEffectStack,
                onPasteEffectStack = onPasteEffectStack,
                onAddAdjustmentLayer = onAddAdjustmentLayer,
                onSetTransition = onSetTransition,
                onSaveEffectsPreset = onSaveEffectsPreset,
                onApplyUserPreset = onApplyUserPreset,
                onToggleEffectsBypass = onToggleEffectsBypass,
                onClearEffects = onClearEffects,
                onApplyShaderRecipe = onApplyShaderRecipe,
                onOpenEffectsLibrary = onOpenEffectsLibrary,
            )

            StudioWorkspace.MOTION -> MotionWorkspacePanel(
                selected = selected,
                playheadMs = state.playheadMs,
                copiedKeyframes = state.copiedKeyframes,
                presets = presets,
                densityMode = densityMode,
                searchQuery = query,
                onAddKeyframe = onAddKeyframe,
                onDeleteKeyframe = onDeleteKeyframe,
                onUpdateKeyframeHandles = onUpdateKeyframeHandles,
                onCopyKeyframes = onCopyKeyframes,
                onPasteKeyframes = onPasteKeyframes,
                onSaveAnimationBlueprint = onSaveAnimationBlueprint,
                onApplyUserPreset = onApplyUserPreset,
                onUpdateSpeedRampPoints = onUpdateSpeedRampPoints,
                onApplySpeedRamp = onApplySpeedRamp,
                onSetSpeed = onSetSpeed,
                onApplyMotionPreset = onApplyMotionPreset,
                onReverseKeyframes = onReverseKeyframes,
                onSeekToTimeMs = onSeekToTimeMs,
            )

            StudioWorkspace.AUDIO -> AudioWorkspacePanel(
                document = state.document,
                assets = assets,
                selected = selected,
                playheadMs = state.playheadMs,
                voiceoverState = voiceoverState,
                densityMode = densityMode,
                searchQuery = query,
                copiedAudioMix = state.copiedAudioMix,
                onUpdateAudioMix = onUpdateAudioMix,
                onResetAudioMix = onResetAudioMix,
                onNormaliseSelectedAudio = onNormaliseSelectedAudio,
                onCopyAudioMix = onCopyAudioMix,
                onPasteAudioMix = onPasteAudioMix,
                onApplyAudioMasteringPreset = onApplyAudioMasteringPreset,
                onGenerateBeatGrid = onGenerateBeatGrid,
                onAddBeatPin = onAddBeatPin,
                onStartVoiceover = onStartVoiceover,
                onStopVoiceoverInsert = onStopVoiceoverInsert,
                onSynthesizeSfx = onSynthesizeSfx,
            )

            StudioWorkspace.COLOUR -> ColourWorkspacePanel(
                selected = selected,
                densityMode = densityMode,
                copiedColourGrade = state.copiedColourGrade,
                onUpdateColourGrade = onUpdateColourGrade,
                onResetColourGrade = onResetColourGrade,
                onCopyColourGrade = onCopyColourGrade,
                onPasteColourGrade = onPasteColourGrade,
                onAutoBalanceColourGrade = onAutoBalanceColourGrade,
            )

            StudioWorkspace.EXPORT -> ExportWorkspacePanel(
                document = state.document,
                assets = assets,
                settings = state.exportSettings,
                exportJobs = exportJobs,
                capabilities = capabilities,
                renderDoctorReport = state.renderDoctorReport,
                onUpdateSettings = onUpdateExportSettings,
                onRunRenderDoctorFix = onRunRenderDoctorFix,
                onRelinkAssetClick = onRelinkAssetClick,
                onImportVideo = onImportVideo,
                onStartExport = onStartExport,
                onCancelExport = onCancelExport,
                onClearFinishedExports = onClearFinishedExports,
            )
        }
    }
}

internal fun matchesSection(query: String, vararg keywords: String): Boolean =
    query.isBlank() || keywords.any { it.contains(query, ignoreCase = true) }

@Composable
internal fun NoClipSelectedHint(workspaceName: String) {
    KairoSectionCard(
        title = "$workspaceName Inspector",
        subtitle = "Select or import a clip on the timeline to edit its parameters.",
    ) {
        Text(
            "Tap any clip block in the multi-track timeline, or import video/photo/audio media.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun EditWorkspacePanel(
    document: TimelineProjectDocument,
    assets: List<MediaAssetEntity>,
    selected: TimelineClip?,
    selectedCount: Int,
    densityMode: WorkspaceDensityMode,
    searchQuery: String,
    onImportVideo: () -> Unit,
    onImportAudio: () -> Unit,
    onInsertExistingAsset: (MediaAssetEntity, Boolean) -> Unit,
    onRelinkAssetClick: (MediaAssetEntity) -> Unit,
    onReplaceSelectedClipMedia: () -> Unit,
    onSplit: () -> Unit,
    onTrim: (Long, Long) -> Unit,
    onSlip: (Long) -> Unit,
    onSlide: (Long) -> Unit,
    onDetachAudio: () -> Unit,
    onDeleteSelected: () -> Unit,
    onDuplicate: () -> Unit,
    onFreezeFrame: () -> Unit,
    onMergeNext: () -> Unit,
    onCloseGaps: () -> Unit,
    onAddAdjustmentLayer: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onApplySpeedRamp: (String) -> Unit,
    onToggleReverse: () -> Unit,
    onToggleSnap: () -> Unit,
    onToggleRipple: () -> Unit,
    onSetAspectRatio: (AspectRatioPreset) -> Unit,
    onAddTextOverlay: (String, String, Boolean) -> Unit,
    onUpdateTextConfig: (TextLayerConfig) -> Unit,
    onGroupNestedSequence: (String) -> Unit,
    onNudgeSelected: (Long) -> Unit = {},
    onAlignSelectedToPlayhead: () -> Unit = {},
    onMoveSelectedToTrackDirection: (Int) -> Unit = {},
    onTrimStartToPlayhead: () -> Unit = {},
    onTrimEndToPlayhead: () -> Unit = {},
    onSplitAllAtPlayhead: () -> Unit = {},
    onExtractLoopRange: () -> Unit = {},
    onDuplicateSelectedAsOverlay: () -> Unit = {},
    onSelectAllOnTrack: () -> Unit = {},
    onSelectClipsAfterPlayhead: () -> Unit = {},
    onAutoAlignClipsToBeatGrid: () -> Unit = {},
) {
    var titleInput by remember { mutableStateOf("KAIRO AMV") }
    var textAnim by remember { mutableStateOf("Slide Up") }
    var wordCaptions by remember { mutableStateOf(false) }

    var binQuery by remember { mutableStateOf("") }
    var binFolder by remember { mutableStateOf("All") }
    var binSort by remember { mutableStateOf("Newest") }

    val folders = remember(assets) { listOf("All") + assets.map { it.folderName }.distinct().sorted() }
    val filteredAssets = remember(assets, binQuery, binFolder, binSort) {
        val base = assets.filter { a ->
            (binFolder == "All" || a.folderName == binFolder) &&
                (binQuery.isBlank() || a.displayName.contains(binQuery, ignoreCase = true) || a.codecMime.contains(binQuery, ignoreCase = true))
        }
        when (binSort) {
            "Name" -> base.sortedBy { it.displayName.lowercase() }
            "Duration" -> base.sortedByDescending { it.durationMs }
            else -> base.sortedByDescending { it.importedAt }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (matchesSection(searchQuery, "media", "import", "aspect", "ratio", "canvas", "snap", "ripple", "adjustment", "gap")) {
            KairoCollapsibleCard(
                title = "Media & Sequence Setup",
                subtitle = "Aspect ${document.aspectRatio.label} • ${document.targetWidth}×${document.targetHeight}",
                initiallyExpanded = true,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onImportVideo,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("import_visual_media_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Video / Photo")
                    }
                    OutlinedButton(
                        onClick = onImportAudio,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("import_audio_media_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Audio / BGM")
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AspectRatioPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = document.aspectRatio == preset,
                            onClick = { onSetAspectRatio(preset) },
                            label = { Text(preset.label) },
                        )
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = document.snapEnabled, onClick = onToggleSnap, label = { Text("Magnet Snap") })
                    FilterChip(selected = document.rippleModeEnabled, onClick = onToggleRipple, label = { Text("Ripple Mode") })
                    FilterChip(
                        selected = false,
                        onClick = onAddAdjustmentLayer,
                        leadingIcon = { Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text("+ Adjustment Layer") },
                    )
                    FilterChip(selected = false, onClick = onCloseGaps, label = { Text("Close Gaps") })
                    FilterChip(selected = false, onClick = onSplitAllAtPlayhead, label = { Text("Blade All") })
                    FilterChip(selected = false, onClick = onExtractLoopRange, label = { Text("Extract Loop") })
                    FilterChip(selected = false, onClick = onAutoAlignClipsToBeatGrid, label = { Text("Auto Beat-Cut Sync") })
                    if (selectedCount >= 2 && densityMode != WorkspaceDensityMode.BEGINNER) {
                        FilterChip(
                            selected = false,
                            onClick = { onGroupNestedSequence("Nested Comp") },
                            label = { Text("Nest ($selectedCount)") },
                        )
                    }
                }
            }
        }

        if (selected != null && matchesSection(searchQuery, "cut", "split", "trim", "slip", "slide", "speed", "reverse", "replace", "freeze", "detach")) {
            KairoCollapsibleCard(
                title = "Clip Cut & Timing: ${selected.title}",
                subtitle = "Dur ${selected.durationMs}ms • Speed ${String.format("%.2f", selected.speed)}x",
                initiallyExpanded = true,
            ) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onSplit, modifier = Modifier.testTag("split_clip_button")) {
                        Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Split")
                    }
                    OutlinedButton(onClick = onDuplicate, modifier = Modifier.testTag("duplicate_clip_button")) {
                        Icon(Icons.Rounded.FileCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Duplicate")
                    }
                    if (selected.mediaType == TrackType.VIDEO || selected.mediaType == TrackType.IMAGE) {
                        OutlinedButton(onClick = onReplaceSelectedClipMedia, modifier = Modifier.testTag("replace_clip_media_button")) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Replace Media")
                        }
                    }
                    if (selected.mediaType == TrackType.VIDEO) {
                        OutlinedButton(onClick = onDetachAudio, modifier = Modifier.testTag("detach_audio_button")) {
                            Icon(Icons.Rounded.CallSplit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Detach Audio")
                        }
                    }
                    OutlinedButton(onClick = onFreezeFrame, modifier = Modifier.testTag("freeze_frame_button")) {
                        Text("Freeze Frame")
                    }
                    OutlinedButton(onClick = onMergeNext) { Text("Merge Next") }
                    OutlinedButton(onClick = onDuplicateSelectedAsOverlay, modifier = Modifier.testTag("dup_overlay_button")) {
                        Text("+PiP Overlay")
                    }
                    OutlinedButton(
                        onClick = onDeleteSelected,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = LocalKairoColors.current.error),
                        modifier = Modifier.testTag("delete_clip_button"),
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Delete")
                    }
                }

                if (densityMode != WorkspaceDensityMode.BEGINNER) {
                    val frameStepMs = (1000L / document.targetFps.coerceIn(24, 60)).coerceAtLeast(16L)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = onAlignSelectedToPlayhead) { Text("Align Playhead") }
                        TextButton(onClick = onTrimStartToPlayhead) { Text("Trim In") }
                        TextButton(onClick = onTrimEndToPlayhead) { Text("Trim Out") }
                        TextButton(onClick = { onMoveSelectedToTrackDirection(-1) }) { Text("Track Up") }
                        TextButton(onClick = { onMoveSelectedToTrackDirection(1) }) { Text("Track Down") }
                        TextButton(onClick = onSelectAllOnTrack) { Text("Select Track") }
                        TextButton(onClick = onSelectClipsAfterPlayhead) { Text("Select Forward") }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { onNudgeSelected(-frameStepMs) }) { Text("-1f") }
                        TextButton(onClick = { onNudgeSelected(frameStepMs) }) { Text("+1f") }
                        TextButton(onClick = { onNudgeSelected(-100L) }) { Text("-100ms") }
                        TextButton(onClick = { onNudgeSelected(100L) }) { Text("+100ms") }
                        TextButton(onClick = { onTrim(250L, 0L) }) { Text("In +250ms") }
                        TextButton(onClick = { onTrim(-250L, 0L) }) { Text("In -250ms") }
                        TextButton(onClick = { onTrim(0L, -250L) }) { Text("Out -250ms") }
                        TextButton(onClick = { onTrim(0L, 250L) }) { Text("Out +250ms") }
                        TextButton(onClick = { onSlip(200L) }) { Text("Slip +200ms") }
                        TextButton(onClick = { onSlide(-250L) }) { Text("Slide -250ms") }
                        TextButton(onClick = { onSlide(250L) }) { Text("Slide +250ms") }
                    }
                }

                Text("Playback Speed (${String.format("%.2f", selected.speed)}x)", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = selected.speed,
                    onValueChange = onSetSpeed,
                    valueRange = 0.25f..4.0f,
                    modifier = Modifier.testTag("clip_speed_slider"),
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = selected.reversed, onClick = onToggleReverse, label = { Text("Reverse") })
                    listOf("AMV Hero", "Flash Bullet", "Ramp Out").forEach { ramp ->
                        FilterChip(selected = false, onClick = { onApplySpeedRamp(ramp) }, label = { Text(ramp) })
                    }
                }
            }
        } else if (selected == null) {
            NoClipSelectedHint("Edit")
        }

        if (matchesSection(searchQuery, "bin", "assets", "library", "relink", "sha")) {
            KairoCollapsibleCard(
                title = "Project Media Bin (${assets.size})",
                subtitle = "Search, insert, or relink imported media",
                initiallyExpanded = assets.isNotEmpty() && selected == null,
            ) {
                if (assets.isEmpty()) {
                    Text("No imported assets yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    OutlinedTextField(
                        value = binQuery,
                        onValueChange = { binQuery = it },
                        placeholder = { Text("Search bin by filename or codec...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("media_bin_search_input"),
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        folders.forEach { folder ->
                            FilterChip(selected = binFolder == folder, onClick = { binFolder = folder }, label = { Text(folder) })
                        }
                        listOf("Newest", "Name", "Duration").forEach { sortKey ->
                            FilterChip(selected = binSort == sortKey, onClick = { binSort = sortKey }, label = { Text("Sort: $sortKey") })
                        }
                    }
                    filteredAssets.take(10).forEach { asset ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(asset.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val sizeMb = String.format("%.1f MB", asset.sizeBytes / (1024f * 1024f))
                                val dims = if (asset.width > 0) "${asset.width}×${asset.height} • " else ""
                                Text(
                                    "${asset.mediaType} • ${formatTimecode(asset.durationMs, document.targetFps)} • $dims$sizeMb",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (asset.isMissing) LocalKairoColors.current.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (asset.isMissing) {
                                OutlinedButton(onClick = { onRelinkAssetClick(asset) }) {
                                    Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Relink")
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = { onInsertExistingAsset(asset, false) }) { Text("Insert") }
                                    if (asset.mediaType != TrackType.AUDIO.name) {
                                        TextButton(onClick = { onInsertExistingAsset(asset, true) }) { Text("+Overlay") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (matchesSection(searchQuery, "text", "title", "caption", "font", "typography", "3d")) {
            KairoCollapsibleCard(
                title = "Text, Titles & Kinetic Captions",
                subtitle = "Rendered into OpenGL ES OverlayEffect",
                initiallyExpanded = selected?.textConfig != null,
            ) {
                OutlinedTextField(
                    value = selected?.textConfig?.text ?: titleInput,
                    onValueChange = { txt ->
                        titleInput = txt
                        selected?.textConfig?.let { onUpdateTextConfig(it.copy(text = txt)) }
                    },
                    label = { Text("Title / Caption Copy") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("text_overlay_input"),
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Slide Up", "Glitch Pop", "Glow Pulse", "Static").forEach { preset ->
                        FilterChip(
                            selected = (selected?.textConfig?.animationPreset ?: textAnim) == preset,
                            onClick = {
                                textAnim = preset
                                selected?.textConfig?.let { onUpdateTextConfig(it.copy(animationPreset = preset)) }
                            },
                            label = { Text(preset) },
                        )
                    }
                }
                if (selected?.textConfig != null) {
                    val tc = selected.textConfig
                    Text("Typeface: ${tc.fontName}", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Space Grotesk", "Inter", "JetBrains Mono").forEach { fName ->
                            FilterChip(
                                selected = tc.fontName == fName,
                                onClick = { onUpdateTextConfig(tc.copy(fontName = fName)) },
                                label = { Text(fName) },
                            )
                        }
                    }
                    Text("Pseudo-3D Extrusion Depth: ${(tc.pseudo3dDepth * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = tc.pseudo3dDepth,
                        onValueChange = { onUpdateTextConfig(tc.copy(pseudo3dDepth = it)) },
                        valueRange = 0f..1f,
                    )
                    Text("Size ${tc.fontSizeSp.toInt()}sp • Tracking ${String.format("%.2f", tc.letterSpacingEm)}em", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Slider(
                            value = tc.fontSizeSp,
                            onValueChange = { onUpdateTextConfig(tc.copy(fontSizeSp = it)) },
                            valueRange = 24f..96f,
                            modifier = Modifier.weight(1f),
                        )
                        Slider(
                            value = tc.letterSpacingEm,
                            onValueChange = { onUpdateTextConfig(tc.copy(letterSpacingEm = it)) },
                            valueRange = -0.05f..0.4f,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text("Outline ${tc.outlineWidth.toInt()}px • Shadow ${tc.shadowRadius.toInt()}px", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Slider(
                            value = tc.outlineWidth,
                            onValueChange = { onUpdateTextConfig(tc.copy(outlineWidth = it)) },
                            valueRange = 0f..10f,
                            modifier = Modifier.weight(1f),
                        )
                        Slider(
                            value = tc.shadowRadius,
                            onValueChange = { onUpdateTextConfig(tc.copy(shadowRadius = it)) },
                            valueRange = 0f..14f,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text("Vertical Position (${tc.verticalPosition}) & Alignment (${tc.alignment})", style = MaterialTheme.typography.labelSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("TOP", "CENTER", "LOWER_THIRD", "BOTTOM").forEach { vp ->
                            FilterChip(
                                selected = tc.verticalPosition == vp,
                                onClick = { onUpdateTextConfig(tc.copy(verticalPosition = vp)) },
                                label = { Text(vp.replace("_", " ")) },
                            )
                        }
                        listOf("LEFT", "CENTER", "RIGHT").forEach { align ->
                            FilterChip(
                                selected = tc.alignment == align,
                                onClick = { onUpdateTextConfig(tc.copy(alignment = align)) },
                                label = { Text(align) },
                            )
                        }
                    }
                    Text("Text Palette", style = MaterialTheme.typography.labelSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            Triple("Ice Violet", 0xFFF1F5F9L, 0xFF8B5CF6L),
                            Triple("Cyan Neon", 0xFF38BDF8L, 0xFF8B5CF6L),
                            Triple("Crimson Gold", 0xFFFCA5A5L, 0xFFF59E0BL),
                            Triple("Clean White", 0xFFFFFFFFL, 0xFFCBD5E1L),
                            Triple("Manga Ink", 0xFF0F172AL, 0xFF38BDF8L),
                            Triple("Emerald Pulse", 0xFF6EE7B7L, 0xFF0EA5E9L),
                        ).forEach { (label, fg, accent) ->
                            FilterChip(
                                selected = tc.textColorHex == fg && tc.accentColorHex == accent,
                                onClick = { onUpdateTextConfig(tc.copy(textColorHex = fg, accentColorHex = accent)) },
                                label = { Text(label) },
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Switch(
                            checked = selected?.textConfig?.wordByWordCaptions ?: wordCaptions,
                            onCheckedChange = { checked ->
                                wordCaptions = checked
                                selected?.textConfig?.let { onUpdateTextConfig(it.copy(wordByWordCaptions = checked)) }
                            },
                        )
                        Text("Word-by-Word", style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = { onAddTextOverlay(titleInput, textAnim, wordCaptions) },
                        modifier = Modifier.testTag("add_text_overlay_button"),
                    ) {
                        Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Title")
                    }
                }
            }
        }
    }
}

@Composable
private fun CompositionWorkspacePanel(
    selected: TimelineClip?,
    densityMode: WorkspaceDensityMode,
    searchQuery: String,
    onUpdateTransform: (ClipTransform) -> Unit,
    onResetTransform: () -> Unit,
    onUpdateMask: (MaskConfig) -> Unit,
) {
    if (selected == null) {
        NoClipSelectedHint("Composition")
        return
    }
    val tr = selected.transform
    val mask = selected.mask

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (matchesSection(searchQuery, "transform", "position", "scale", "rotation", "opacity", "blend", "crop", "flip")) {
            KairoCollapsibleCard(
                title = "Transform, Crop & Blend",
                subtitle = selected.title,
                initiallyExpanded = true,
                onReset = onResetTransform,
            ) {
                Text("Quick Framing & PiP Presets", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "Full 1.0x" to tr.copy(posX = 0f, posY = 0f, scaleX = 1f, scaleY = 1f, rotationDeg = 0f),
                        "Top-Right PiP" to tr.copy(posX = 0.28f, posY = -0.28f, scaleX = 0.42f, scaleY = 0.42f),
                        "Bottom-Left PiP" to tr.copy(posX = -0.28f, posY = 0.28f, scaleX = 0.42f, scaleY = 0.42f),
                        "Zoom Punch 1.35x" to tr.copy(scaleX = 1.35f, scaleY = 1.35f),
                        "Tilt Left -6°" to tr.copy(rotationDeg = -6f, scaleX = 1.12f, scaleY = 1.12f),
                        "Tilt Right +6°" to tr.copy(rotationDeg = 6f, scaleX = 1.12f, scaleY = 1.12f),
                        "Ultra-Wide 1.15x" to tr.copy(scaleX = 1.15f, scaleY = 1.15f, cropTop = 0.12f, cropBottom = 0.12f),
                        "Reset" to ClipTransform(),
                    ).forEach { (label, presetTr) ->
                        FilterChip(
                            selected = false,
                            onClick = { onUpdateTransform(presetTr) },
                            label = { Text(label) },
                        )
                    }
                }

                Text("Position X (${String.format("%.2f", tr.posX)}) / Y (${String.format("%.2f", tr.posY)})", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Slider(value = tr.posX, onValueChange = { onUpdateTransform(tr.copy(posX = it)) }, valueRange = -1f..1f, modifier = Modifier.weight(1f))
                    Slider(value = tr.posY, onValueChange = { onUpdateTransform(tr.copy(posY = it)) }, valueRange = -1f..1f, modifier = Modifier.weight(1f))
                }
                Text("Scale (${String.format("%.2f", tr.scaleX)}x) • Rotation (${tr.rotationDeg.toInt()}°)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Slider(
                        value = tr.scaleX,
                        onValueChange = { onUpdateTransform(tr.copy(scaleX = it, scaleY = it)) },
                        valueRange = 0.2f..3.0f,
                        modifier = Modifier.weight(1f),
                    )
                    Slider(
                        value = tr.rotationDeg,
                        onValueChange = { onUpdateTransform(tr.copy(rotationDeg = it)) },
                        valueRange = -180f..180f,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text("Opacity ${(tr.opacity * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                Slider(value = tr.opacity, onValueChange = { onUpdateTransform(tr.copy(opacity = it)) }, valueRange = 0.05f..1f)

                if (densityMode != WorkspaceDensityMode.BEGINNER) {
                    Text(
                        "Edge Crop • L ${(tr.cropLeft * 100).toInt()}% R ${(tr.cropRight * 100).toInt()}% T ${(tr.cropTop * 100).toInt()}% B ${(tr.cropBottom * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Slider(value = tr.cropLeft, onValueChange = { onUpdateTransform(tr.copy(cropLeft = it)) }, valueRange = 0f..0.45f, modifier = Modifier.weight(1f))
                        Slider(value = tr.cropRight, onValueChange = { onUpdateTransform(tr.copy(cropRight = it)) }, valueRange = 0f..0.45f, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Slider(value = tr.cropTop, onValueChange = { onUpdateTransform(tr.copy(cropTop = it)) }, valueRange = 0f..0.45f, modifier = Modifier.weight(1f))
                        Slider(value = tr.cropBottom, onValueChange = { onUpdateTransform(tr.copy(cropBottom = it)) }, valueRange = 0f..0.45f, modifier = Modifier.weight(1f))
                    }
                }

                Text("Blend Mode: ${TimelineEngine.blendModeComposeHint(tr.blendMode)}", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BlendModeType.entries.forEach { mode ->
                        FilterChip(
                            selected = tr.blendMode == mode,
                            onClick = { onUpdateTransform(tr.copy(blendMode = mode)) },
                            label = { Text(mode.label) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = tr.flipHorizontal,
                        onClick = { onUpdateTransform(tr.copy(flipHorizontal = !tr.flipHorizontal)) },
                        label = { Text("Flip H") },
                    )
                    FilterChip(
                        selected = tr.cropLeft > 0f,
                        onClick = {
                            val c = if (tr.cropLeft > 0f) 0f else 0.1f
                            onUpdateTransform(tr.copy(cropLeft = c, cropRight = c, cropTop = c, cropBottom = c))
                        },
                        label = { Text("Letterbox Crop") },
                    )
                }
            }
        }

        if ((densityMode != WorkspaceDensityMode.BEGINNER || mask.enabled) && matchesSection(searchQuery, "mask", "feather", "track", "matte")) {
            KairoCollapsibleCard(
                title = "Vector Mask & Planar Tracking",
                subtitle = "Executed on GPU fragment shader",
                initiallyExpanded = mask.enabled,
                onReset = { onUpdateMask(MaskConfig()) },
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Enable Masking", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = mask.enabled, onCheckedChange = { onUpdateMask(mask.copy(enabled = it)) })
                }
                if (mask.enabled) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("RECTANGLE", "ELLIPSE", "POLYGON").forEach { shape ->
                            FilterChip(
                                selected = mask.shape == shape,
                                onClick = { onUpdateMask(mask.copy(shape = shape)) },
                                label = { Text(shape) },
                            )
                        }
                        FilterChip(
                            selected = false,
                            onClick = {
                                onUpdateMask(
                                    mask.copy(
                                        enabled = true,
                                        shape = "ELLIPSE",
                                        centerX = 0.5f,
                                        centerY = 0.5f,
                                        width = 0.85f,
                                        height = 0.85f,
                                        feather = 0.28f,
                                        inverted = false,
                                    ),
                                )
                            },
                            label = { Text("Radial Vignette") },
                        )
                    }
                    Text(
                        "Mask Center (${String.format("%.2f", mask.centerX)}, ${String.format("%.2f", mask.centerY)}) • Size (${String.format("%.2f", mask.width)}×${String.format("%.2f", mask.height)})",
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Slider(value = mask.centerX, onValueChange = { onUpdateMask(mask.copy(centerX = it)) }, valueRange = 0.05f..0.95f, modifier = Modifier.weight(1f))
                        Slider(value = mask.centerY, onValueChange = { onUpdateMask(mask.copy(centerY = it)) }, valueRange = 0.05f..0.95f, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Slider(value = mask.width, onValueChange = { onUpdateMask(mask.copy(width = it)) }, valueRange = 0.1f..1.0f, modifier = Modifier.weight(1f))
                        Slider(value = mask.height, onValueChange = { onUpdateMask(mask.copy(height = it)) }, valueRange = 0.1f..1.0f, modifier = Modifier.weight(1f))
                    }
                    Text("Mask Feather ${(mask.feather * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                    Slider(value = mask.feather, onValueChange = { onUpdateMask(mask.copy(feather = it)) }, valueRange = 0.01f..0.4f)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = mask.inverted,
                            onClick = { onUpdateMask(mask.copy(inverted = !mask.inverted)) },
                            label = { Text("Invert Mask") },
                        )
                        FilterChip(
                            selected = mask.trackMotionPlanar,
                            onClick = { onUpdateMask(mask.copy(trackMotionPlanar = !mask.trackMotionPlanar)) },
                            label = { Text("Planar Track Assist") },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EffectsWorkspacePanel(
    selected: TimelineClip?,
    selectedCount: Int,
    soloEffectId: String?,
    copiedEffectStack: List<EffectNode>,
    presets: List<UserPresetEntity>,
    densityMode: WorkspaceDensityMode,
    searchQuery: String,
    onAddOrUpdateEffect: (EffectNode) -> Unit,
    onApplyEffectToSelectedClips: (EffectNode) -> Unit,
    onRemoveEffect: (String) -> Unit,
    onMoveEffect: (String, Int) -> Unit,
    onResetEffect: (String) -> Unit,
    onToggleSoloEffect: (String) -> Unit,
    onCopyEffectStack: () -> Unit,
    onPasteEffectStack: () -> Unit,
    onAddAdjustmentLayer: () -> Unit,
    onSetTransition: (String, Long) -> Unit,
    onSaveEffectsPreset: (String) -> Unit,
    onApplyUserPreset: (UserPresetEntity) -> Unit,
    onToggleEffectsBypass: () -> Unit = {},
    onClearEffects: () -> Unit = {},
    onApplyShaderRecipe: (String) -> Unit = {},
    onOpenEffectsLibrary: () -> Unit = {},
) {
    if (selected == null) {
        NoClipSelectedHint("Effects")
        return
    }
    var selectedCategory by remember { mutableStateOf(EffectCategory.GLOW_LIGHT) }
    var shaderSearch by remember { mutableStateOf("") }
    var presetName by remember { mutableStateOf("AMV Glow Stack") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = onOpenEffectsLibrary,
            modifier = Modifier.fillMaxWidth().testTag("inspector_open_effects_library"),
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Open CapCut Effects Library (${KairoViralEffectsCatalog.totalCount} Viral FX)")
        }
        if (matchesSection(searchQuery, "stack", "shader", "effect", "solo", "reorder", "preset", "adjustment")) {
            KairoCollapsibleCard(
                title = "Active Shader Stack (${selected.effects.size})",
                subtitle = if (selected.effectsBypassed) "BYPASSED — Raw Footage" else if (selected.mediaType == TrackType.EFFECT) "Adjustment Layer — applies globally below" else "OpenGL ES GLSL stack on ${selected.title}",
                initiallyExpanded = true,
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Bypass Clip FX Stack", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = selected.effectsBypassed,
                        onCheckedChange = { onToggleEffectsBypass() },
                        modifier = Modifier.testTag("fx_bypass_switch"),
                    )
                }
                Text("One-Tap Shader Recipes", style = MaterialTheme.typography.labelSmall)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("AMV Cyberpunk", "Retro 90s OVA", "Clean Cinema", "Manga Ink Pro", "Vaporwave Dream").forEach { recipe ->
                        FilterChip(
                            selected = false,
                            onClick = { onApplyShaderRecipe(recipe) },
                            label = { Text(recipe) },
                        )
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onAddAdjustmentLayer, modifier = Modifier.testTag("add_adjustment_layer_button")) {
                        Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("+ Adjustment")
                    }
                    OutlinedButton(onClick = onCopyEffectStack, enabled = selected.effects.isNotEmpty()) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy FX")
                    }
                    OutlinedButton(onClick = onPasteEffectStack, enabled = copiedEffectStack.isNotEmpty()) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Paste (${copiedEffectStack.size})")
                    }
                    OutlinedButton(onClick = onClearEffects, enabled = selected.effects.isNotEmpty()) {
                        Text("Clear All FX")
                    }
                }

                if (selected.effects.isEmpty()) {
                    Text("No shaders attached yet. Browse the Shader Library below.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    selected.effects.forEachIndexed { idx, fx ->
                        val isSolo = soloEffectId == fx.id
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "${fx.type.displayName} (${(fx.intensity * 100).toInt()}%)",
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f),
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    FilterChip(
                                        selected = isSolo,
                                        onClick = { onToggleSoloEffect(fx.id) },
                                        label = { Text("Solo") },
                                    )
                                    IconButton(onClick = { onMoveEffect(fx.id, -1) }, enabled = idx > 0) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move shader up", modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(onClick = { onMoveEffect(fx.id, 1) }, enabled = idx < selected.effects.lastIndex) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move shader down", modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(onClick = { onResetEffect(fx.id) }) {
                                        Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset shader", modifier = Modifier.size(17.dp))
                                    }
                                    Switch(
                                        checked = fx.enabled,
                                        onCheckedChange = { onAddOrUpdateEffect(fx.copy(enabled = it)) },
                                    )
                                    IconButton(onClick = { onRemoveEffect(fx.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove effect")
                                    }
                                }
                            }
                            Slider(
                                value = fx.intensity,
                                onValueChange = { onAddOrUpdateEffect(fx.copy(intensity = it)) },
                                valueRange = 0f..1f,
                            )
                            if (densityMode != WorkspaceDensityMode.BEGINNER) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${fx.type.paramALabel}: ${(fx.paramA * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                                        Slider(
                                            value = fx.paramA,
                                            onValueChange = { onAddOrUpdateEffect(fx.copy(paramA = it)) },
                                            valueRange = 0f..1f,
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${fx.type.paramBLabel}: ${(fx.paramB * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                                        Slider(
                                            value = fx.paramB,
                                            onValueChange = { onAddOrUpdateEffect(fx.copy(paramB = it)) },
                                            valueRange = 0f..1f,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (selectedCount > 1 && selected.effects.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { onApplyEffectToSelectedClips(selected.effects.first()) },
                            modifier = Modifier.fillMaxWidth().testTag("bulk_apply_fx_button"),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Apply '${selected.effects.first().type.displayName}' to All $selectedCount Clips")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = presetName,
                            onValueChange = { presetName = it },
                            label = { Text("Save Preset Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(onClick = { onSaveEffectsPreset(presetName) }) {
                            Text("Save")
                        }
                    }
                }
            }
        }

        if (matchesSection(searchQuery, "add", "library", "shader", "transition", "flare", "halation", "scanlines", "pixel", "halftone", "ripple", "echo")) {
            KairoCollapsibleCard(
                title = "Shader Browser & Transitions (${EffectType.entries.size} Shaders)",
                subtitle = "Media3 OpenGL ES fragment pipeline",
                initiallyExpanded = true,
            ) {
                OutlinedTextField(
                    value = shaderSearch,
                    onValueChange = { shaderSearch = it },
                    placeholder = { Text("Search shaders (Lens Flare, Halation, Pixel Sort, Manga)...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EffectCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) },
                        )
                    }
                }
                val effectiveQuery = shaderSearch.ifBlank { if (searchQuery in listOf("flare", "halation", "scanlines", "pixel", "halftone", "ripple", "echo")) searchQuery else "" }
                val matchingFx = EffectType.entries.filter { fx ->
                    if (effectiveQuery.isNotBlank()) fx.displayName.contains(effectiveQuery, ignoreCase = true)
                    else fx.category == selectedCategory
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    matchingFx.forEach { fxType ->
                        OutlinedButton(
                            onClick = {
                                val node = EffectNode(type = fxType, intensity = fxType.defaultIntensity)
                                if (selectedCount > 1) onApplyEffectToSelectedClips(node) else onAddOrUpdateEffect(node)
                            },
                            modifier = Modifier.testTag("add_fx_${fxType.name}"),
                        ) {
                            Text("+ ${fxType.displayName}")
                        }
                    }
                }

                Text("Entry Transition (${selected.transitionInName})", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("None", "Flash White", "Whip Zoom", "Glitch Cut", "Luma Wipe").forEach { tr ->
                        FilterChip(
                            selected = selected.transitionInName == tr,
                            onClick = { onSetTransition(tr, 450L) },
                            label = { Text(tr) },
                        )
                    }
                }

                val fxPresets = presets.filter { it.category != "ANIMATION_BLUEPRINT" }
                if (fxPresets.isNotEmpty()) {
                    Text("Saved Presets & LUTs", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        fxPresets.forEach { preset ->
                            FilterChip(selected = false, onClick = { onApplyUserPreset(preset) }, label = { Text(preset.name) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MotionWorkspacePanel(
    selected: TimelineClip?,
    playheadMs: Long,
    copiedKeyframes: List<KeyframePoint>,
    presets: List<UserPresetEntity>,
    densityMode: WorkspaceDensityMode,
    searchQuery: String,
    onAddKeyframe: (KeyframeProperty, Float, InterpolationMode) -> Unit,
    onDeleteKeyframe: (String) -> Unit,
    onUpdateKeyframeHandles: (String, Float, Float) -> Unit,
    onCopyKeyframes: () -> Unit,
    onPasteKeyframes: () -> Unit,
    onSaveAnimationBlueprint: (String) -> Unit,
    onApplyUserPreset: (UserPresetEntity) -> Unit,
    onUpdateSpeedRampPoints: (List<SpeedRampPoint>) -> Unit,
    onApplySpeedRamp: (String) -> Unit,
    onSetSpeed: (Float) -> Unit = {},
    onApplyMotionPreset: (String) -> Unit = {},
    onReverseKeyframes: () -> Unit = {},
    onSeekToTimeMs: (Long) -> Unit = {},
) {
    if (selected == null) {
        NoClipSelectedHint("Motion")
        return
    }
    var activeProp by remember { mutableStateOf(KeyframeProperty.SCALE) }
    var interp by remember { mutableStateOf(InterpolationMode.BEZIER) }
    var graphMode by remember { mutableStateOf("Value") }
    var showAdvancedKeyframes by remember { mutableStateOf(false) }
    var blueprintName by remember { mutableStateOf("Hero Pop Motion") }

    val localOffsetMs = (playheadMs - selected.startTimeMs).coerceIn(0L, selected.durationMs)
    val defaultForProp = when (activeProp) {
        KeyframeProperty.SCALE, KeyframeProperty.OPACITY -> 1.0f
        else -> 0f
    }
    var keyVal by remember(activeProp, selected.id, localOffsetMs / 50L) {
        mutableStateOf(
            TimelineEngine.evaluateKeyframeValue(selected.keyframes, activeProp, localOffsetMs, defaultForProp),
        )
    }
    val propPoints = remember(selected.keyframes, activeProp) {
        selected.keyframes.filter { it.property == activeProp }.sortedBy { it.timeOffsetMs }
    }
    val kfAtPlayhead = remember(propPoints, localOffsetMs) {
        propPoints.firstOrNull { abs(it.timeOffsetMs - localOffsetMs) <= 75L }
    }
    val prevKf = remember(propPoints, localOffsetMs) {
        propPoints.lastOrNull { it.timeOffsetMs < localOffsetMs - 75L }
    }
    val nextKf = remember(propPoints, localOffsetMs) {
        propPoints.firstOrNull { it.timeOffsetMs > localOffsetMs + 75L }
    }
    val animationBlueprints = remember(presets) { presets.filter { it.category == "ANIMATION_BLUEPRINT" } }

    val essentialProps = remember {
        listOf(
            KeyframeProperty.SCALE to "Zoom",
            KeyframeProperty.POS_X to "Move X",
            KeyframeProperty.POS_Y to "Move Y",
            KeyframeProperty.ROTATION to "Rotate",
            KeyframeProperty.OPACITY to "Opacity",
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (matchesSection(searchQuery, "keyframe", "bezier", "graph", "value", "speed", "motion", "ease")) {
            KairoCollapsibleCard(
                title = "Keyframes",
                subtitle = "${selected.keyframes.size} active on ${selected.title}",
                initiallyExpanded = true,
            ) {
                // 1. Clean essential property pills
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    essentialProps.forEach { (prop, label) ->
                        FilterChip(
                            selected = activeProp == prop,
                            onClick = { activeProp = prop },
                            label = { Text(label) },
                        )
                    }
                }

                // 2. Prev / Add-Remove Keyframe / Next bar (1-tap simple workflow)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { prevKf?.let { onSeekToTimeMs(selected.startTimeMs + it.timeOffsetMs) } },
                        enabled = prevKf != null,
                    ) {
                        Text("◀")
                    }
                    Button(
                        onClick = {
                            if (kfAtPlayhead != null && abs(kfAtPlayhead.value - keyVal) < 0.015f) {
                                onDeleteKeyframe(kfAtPlayhead.id)
                            } else {
                                onAddKeyframe(activeProp, keyVal, interp)
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("add_keyframe_button"),
                    ) {
                        Text(
                            when {
                                kfAtPlayhead == null -> "◆ Add Keyframe (${String.format("%.1fs", localOffsetMs / 1000f)})"
                                abs(kfAtPlayhead.value - keyVal) < 0.015f -> "◆ Remove Keyframe"
                                else -> "◆ Update Keyframe"
                            },
                        )
                    }
                    OutlinedButton(
                        onClick = { nextKf?.let { onSeekToTimeMs(selected.startTimeMs + it.timeOffsetMs) } },
                        enabled = nextKf != null,
                    ) {
                        Text("▶")
                    }
                }

                // 3. Value slider + simple Smooth / Linear easing toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${essentialProps.firstOrNull { it.first == activeProp }?.second ?: activeProp.label}: ${String.format("%.2f", keyVal)}${activeProp.unit}",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = interp == InterpolationMode.BEZIER,
                            onClick = { interp = InterpolationMode.BEZIER },
                            label = { Text("Smooth") },
                        )
                        FilterChip(
                            selected = interp == InterpolationMode.LINEAR,
                            onClick = { interp = InterpolationMode.LINEAR },
                            label = { Text("Linear") },
                        )
                    }
                }
                Slider(
                    value = keyVal,
                    onValueChange = { nextV ->
                        keyVal = nextV
                        if (kfAtPlayhead != null) {
                            onAddKeyframe(activeProp, nextV, interp)
                        }
                    },
                    valueRange = when (activeProp) {
                        KeyframeProperty.ROTATION -> -180f..180f
                        KeyframeProperty.SCALE -> 0.3f..3.0f
                        KeyframeProperty.OPACITY, KeyframeProperty.EFFECT_INTENSITY -> 0f..1f
                        KeyframeProperty.VOLUME -> 0f..2f
                        else -> -1f..1f
                    },
                )

                // 4. Compact horizontal chips for existing keyframes (tap to jump, X to remove)
                if (propPoints.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        propPoints.forEach { pt ->
                            FilterChip(
                                selected = kfAtPlayhead?.id == pt.id,
                                onClick = { onSeekToTimeMs(selected.startTimeMs + pt.timeOffsetMs) },
                                label = { Text("◆ ${String.format("%.1fs", pt.timeOffsetMs / 1000f)} (${String.format("%.2f", pt.value)})") },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { onDeleteKeyframe(pt.id) },
                                        modifier = Modifier.size(18.dp),
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Delete keyframe", modifier = Modifier.size(13.dp))
                                    }
                                },
                            )
                        }
                    }
                }

                // 5. 1-Tap Animation Presets
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Ken Burns In", "Ken Burns Out", "Pop-In Bounce", "Slide In Left", "Fade In & Out", "Continuous Spin").forEach { mp ->
                        FilterChip(
                            selected = false,
                            onClick = { onApplyMotionPreset(mp) },
                            label = { Text(mp) },
                        )
                    }
                }

                // 6. Optional collapsed Pro Curve & Copy/Paste (hidden by default so keyframes stay effortless)
                TextButton(
                    onClick = { showAdvancedKeyframes = !showAdvancedKeyframes },
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text(if (showAdvancedKeyframes) "Hide Curve & Copy Tools" else "Curve & Copy Tools ▾")
                }

                if (showAdvancedKeyframes) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onCopyKeyframes,
                            enabled = selected.keyframes.isNotEmpty(),
                            modifier = Modifier.testTag("copy_keyframes_button"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy (${selected.keyframes.size})")
                        }
                        OutlinedButton(
                            onClick = onPasteKeyframes,
                            enabled = copiedKeyframes.isNotEmpty(),
                            modifier = Modifier.testTag("paste_keyframes_button"),
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Paste (${copiedKeyframes.size})")
                        }
                        OutlinedButton(
                            onClick = onReverseKeyframes,
                            enabled = selected.keyframes.size >= 2,
                            modifier = Modifier.testTag("reverse_keyframes_button"),
                        ) {
                            Text("Reverse")
                        }
                        listOf("Value", "Speed").forEach { gm ->
                            FilterChip(
                                selected = graphMode == gm,
                                onClick = { graphMode = gm },
                                label = { Text(gm) },
                                modifier = Modifier.testTag("motion_graph_mode_$gm"),
                            )
                        }
                    }

                    val curveColor = MaterialTheme.colorScheme.secondary
                    val dotColor = MaterialTheme.colorScheme.primary
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(Color(0xFF12141A))
                            .padding(8.dp),
                    ) {
                        val dur = selected.durationMs.coerceAtLeast(1L).toFloat()
                        val path = Path()
                        val steps = 40
                        var prevVal = TimelineEngine.evaluateKeyframeValue(selected.keyframes, activeProp, 0L, 1f)
                        for (i in 0..steps) {
                            val frac = i / steps.toFloat()
                            val tMs = (frac * dur).toLong()
                            val evaluated = TimelineEngine.evaluateKeyframeValue(selected.keyframes, activeProp, tMs, 1f)
                            val plotted = if (graphMode == "Value") {
                                ((evaluated + 1f) / 4f).coerceIn(0.05f, 0.95f)
                            } else {
                                (abs(evaluated - prevVal) * 6f).coerceIn(0.06f, 0.94f)
                            }
                            prevVal = evaluated
                            val y = (1f - plotted) * size.height
                            val x = frac * size.width
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(path, color = curveColor, style = Stroke(width = 4f))
                        if (graphMode == "Value") {
                            propPoints.forEach { pt ->
                                val x = (pt.timeOffsetMs / dur).coerceIn(0f, 1f) * size.width
                                val y = (1f - ((pt.value + 1f) / 4f).coerceIn(0.05f, 0.95f)) * size.height
                                drawCircle(color = dotColor, radius = 8f, center = Offset(x, y))
                            }
                        }
                    }
                }
            }
        }

        // Animation Blueprints (collapsed by default)
        if (matchesSection(searchQuery, "blueprint", "motion", "template", "save", "apply")) {
            KairoCollapsibleCard(
                title = "Motion Blueprints (${animationBlueprints.size})",
                subtitle = "Save & reuse motion presets across clips",
                initiallyExpanded = false,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = blueprintName,
                        onValueChange = { blueprintName = it },
                        label = { Text("Blueprint Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = { onSaveAnimationBlueprint(blueprintName) },
                        modifier = Modifier.testTag("save_animation_blueprint_button"),
                    ) {
                        Text("Save")
                    }
                }
                if (animationBlueprints.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        animationBlueprints.forEach { bp ->
                            FilterChip(
                                selected = false,
                                onClick = { onApplyUserPreset(bp) },
                                label = { Text("Apply: ${bp.name}") },
                            )
                        }
                    }
                }
            }
        }

        if (matchesSection(searchQuery, "speed", "ramp", "velocity")) {
            val rampPoints = remember(selected.speedRamp) {
                selected.speedRamp.ifEmpty {
                    listOf(
                        SpeedRampPoint(0f, selected.speed),
                        SpeedRampPoint(0.5f, selected.speed),
                        SpeedRampPoint(1f, selected.speed),
                    )
                }
            }
            KairoCollapsibleCard(
                title = "Speed Ramp Velocity Graph",
                subtitle = "Custom non-linear speed curve (${rampPoints.size} control points)",
                initiallyExpanded = selected.speedRamp.isNotEmpty(),
            ) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("AMV Hero", "Flash Bullet", "Ramp Out").forEach { preset ->
                        FilterChip(selected = false, onClick = { onApplySpeedRamp(preset) }, label = { Text(preset) })
                    }
                    FilterChip(
                        selected = selected.speedRamp.isEmpty() && selected.speed == 1f,
                        onClick = { onUpdateSpeedRampPoints(listOf(SpeedRampPoint(0f, 1f), SpeedRampPoint(0.5f, 1f), SpeedRampPoint(1f, 1f))) },
                        label = { Text("Flat 1.0x") },
                    )
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0.25f, 0.5f, 1.0f, 1.5f, 2.0f, 3.0f).forEach { spd ->
                        FilterChip(
                            selected = abs(selected.speed - spd) < 0.01f && selected.speedRamp.isEmpty(),
                            onClick = { onSetSpeed(spd) },
                            label = { Text("${spd}x") },
                        )
                    }
                }

                val rampLineColor = MaterialTheme.colorScheme.primary
                val rampDotColor = MaterialTheme.colorScheme.secondary
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(Color(0xFF12141A))
                        .padding(8.dp),
                ) {
                    val sorted = rampPoints.sortedBy { it.timeFraction }
                    val path = Path()
                    sorted.forEachIndexed { idx, pt ->
                        val x = pt.timeFraction.coerceIn(0f, 1f) * size.width
                        val y = (1f - ((pt.speedMultiplier - 0.2f) / 3.8f).coerceIn(0.05f, 0.95f)) * size.height
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, color = rampLineColor, style = Stroke(width = 4f))
                    sorted.forEach { pt ->
                        val x = pt.timeFraction.coerceIn(0f, 1f) * size.width
                        val y = (1f - ((pt.speedMultiplier - 0.2f) / 3.8f).coerceIn(0.05f, 0.95f)) * size.height
                        drawCircle(color = rampDotColor, radius = 7f, center = Offset(x, y))
                    }
                }

                rampPoints.take(4).forEachIndexed { idx, pt ->
                    Text(
                        "Node ${idx + 1} @ ${(pt.timeFraction * 100).toInt()}%: ${String.format("%.2fx", pt.speedMultiplier)}",
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Slider(
                        value = pt.speedMultiplier,
                        onValueChange = { nextMul ->
                            val updated = rampPoints.toMutableList()
                            updated[idx] = pt.copy(speedMultiplier = nextMul)
                            onUpdateSpeedRampPoints(updated)
                        },
                        valueRange = 0.25f..3.5f,
                    )
                }
            }
        }
    }
}
