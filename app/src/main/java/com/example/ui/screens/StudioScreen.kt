package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.diagnostics.DeviceCapabilitiesSnapshot
import com.example.core.model.RenderDoctorReport
import com.example.core.model.RenderDoctorSeverity
import com.example.core.model.StudioWorkspace
import com.example.core.model.TrackHeightTier
import com.example.core.model.TrackType
import com.example.core.model.WorkspaceDensityMode
import com.example.data.local.ExportJobEntity
import com.example.data.local.MediaAssetEntity
import com.example.data.local.UserPresetEntity
import com.example.ui.components.KairoMetricBadge
import com.example.ui.components.PaletteCommand
import com.example.ui.theme.LocalKairoColors
import com.example.ui.viewmodel.StudioViewModel

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioScreen(
    viewModel: StudioViewModel,
    presets: List<UserPresetEntity>,
    exportJobs: List<ExportJobEntity>,
    capabilities: DeviceCapabilitiesSnapshot,
    densityMode: WorkspaceDensityMode = WorkspaceDensityMode.STANDARD,
    isExpandedWidth: Boolean,
    onRelinkAsset: (assetId: String, uri: Uri) -> Unit,
    onCancelExport: (String) -> Unit,
    onOpenCommandPalette: () -> Unit,
    onRegisterPaletteCommands: (List<PaletteCommand>) -> Unit = {},
    onNavigateBack: () -> Unit,
    onStatusToast: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val assets by viewModel.assets.collectAsStateWithLifecycle()
    val filmstripsByUri by viewModel.filmstripsByUri.collectAsStateWithLifecycle()
    val restorePoints by viewModel.restorePoints.collectAsStateWithLifecycle()
    val voiceoverState by viewModel.voiceoverState.collectAsStateWithLifecycle()
    val composition by viewModel.composition.collectAsStateWithLifecycle()

    var multiSelectMode by remember { mutableStateOf(false) }
    var showInspectorSheet by remember { mutableStateOf(false) }
    var showDesktopInspector by remember { mutableStateOf(true) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }
    var showTipsDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameTrackTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var relinkTargetAssetId by remember { mutableStateOf<String?>(null) }

    BackHandler {
        if (showInspectorSheet && !isExpandedWidth) {
            showInspectorSheet = false
        } else {
            onNavigateBack()
        }
    }

    LaunchedEffect(state.statusNotice) {
        val msg = state.statusNotice ?: return@LaunchedEffect
        onStatusToast(msg)
        viewModel.clearStatusNotice()
    }

    val multiVisualPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8),
    ) { uris ->
        if (uris.isNotEmpty()) {
            val targetRelink = relinkTargetAssetId
            if (targetRelink != null) {
                onRelinkAsset(targetRelink, uris.first())
                relinkTargetAssetId = null
            } else {
                viewModel.importMultipleMedia(uris)
            }
        }
    }

    val singleVisualRelinkLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val targetRelink = relinkTargetAssetId
        if (uri != null && targetRelink != null) {
            onRelinkAsset(targetRelink, uri)
            relinkTargetAssetId = null
        }
    }

    val replaceVisualLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) viewModel.replaceSelectedClipMedia(uri)
    }

    val replaceAudioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.replaceSelectedClipMedia(uri)
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val targetRelink = relinkTargetAssetId
            if (targetRelink != null) {
                onRelinkAsset(targetRelink, uri)
                relinkTargetAssetId = null
            } else {
                viewModel.importMedia(uri, targetTrackType = TrackType.AUDIO)
            }
        }
    }

    val launchVisualImport = {
        relinkTargetAssetId = null
        multiVisualPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
    }
    val launchAudioImport = {
        relinkTargetAssetId = null
        audioPickerLauncher.launch(arrayOf("audio/*"))
    }
    val launchRelinkForAsset: (MediaAssetEntity) -> Unit = { asset ->
        relinkTargetAssetId = asset.id
        if (asset.mediaType == TrackType.AUDIO.name) {
            audioPickerLauncher.launch(arrayOf("audio/*"))
        } else {
            singleVisualRelinkLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
        }
    }
    val launchReplaceSelectedMedia = {
        val clip = state.primarySelectedClip
        if (clip?.mediaType == TrackType.AUDIO) {
            replaceAudioLauncher.launch(arrayOf("audio/*"))
        } else {
            replaceVisualLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
        }
    }

    val openWorkspaceInspector: (StudioWorkspace) -> Unit = { ws ->
        viewModel.selectWorkspace(ws)
        if (isExpandedWidth) {
            showDesktopInspector = true
        } else {
            showInspectorSheet = true
        }
    }

    val cycleTrackHeight = {
        val all = TrackHeightTier.entries
        val next = all[(all.indexOf(state.trackHeightTier) + 1) % all.size]
        viewModel.setTrackHeightTier(next)
    }

    LaunchedEffect(
        state.primarySelectedClip?.id,
        state.document.loopEnabled,
        state.showWaveforms,
        state.trackHeightTier,
        state.renderDoctorReport?.issues?.size,
        isExpandedWidth,
    ) {
        onRegisterPaletteCommands(
            listOf(
                PaletteCommand("studio_split", "Split Clip at Playhead", "Studio • Edit", "S") {
                    viewModel.splitSelectedAtPlayhead()
                },
                PaletteCommand("studio_adj_layer", "Add Adjustment Layer at Playhead", "Studio • Effects", "Alt+L") {
                    viewModel.addAdjustmentLayerClip()
                    if (!isExpandedWidth) showInspectorSheet = true
                },
                PaletteCommand("studio_normalise", "Normalise Clip Audio (-1 dBFS)", "Studio • Audio", "Alt+N") {
                    viewModel.normaliseSelectedAudio()
                },
                PaletteCommand(
                    "studio_loop",
                    if (state.document.loopEnabled) "Disable Loop Playback" else "Enable Loop Playback",
                    "Studio • Transport",
                    "L",
                ) {
                    viewModel.toggleLoopPlayback()
                },
                PaletteCommand("studio_close_gaps", "Close Gaps on Primary Track", "Studio • Timeline", "Alt+G") {
                    viewModel.closeTimelineGaps()
                },
                PaletteCommand("studio_waveforms", "Toggle Audio Waveforms", "Studio • Timeline", "W") {
                    viewModel.toggleWaveforms()
                },
                PaletteCommand("studio_track_height", "Cycle Track Height (${state.trackHeightTier.label})", "Studio • Timeline", "H") {
                    cycleTrackHeight()
                },
                PaletteCommand("studio_doctor", "Open Render Doctor & Diagnostics", "Studio • Health", "Alt+D") {
                    showDiagnosticsDialog = true
                },
                PaletteCommand("studio_blade_all", "Blade All Tracks at Playhead", "Studio • Timeline", "Shift+S") {
                    viewModel.splitAllAtPlayhead()
                },
                PaletteCommand("studio_beat_cut_sync", "Auto Beat-Cut Sync Clips", "Studio • AMV", "Alt+B") {
                    viewModel.autoAlignClipsToBeatGrid()
                },
                PaletteCommand("studio_fx_bypass", "Toggle Clip FX Bypass", "Studio • Effects", "B") {
                    viewModel.toggleSelectedEffectsBypass()
                },
                PaletteCommand("studio_zoom_fit", "Zoom-to-Fit Timeline", "Studio • Timeline", "Z") {
                    viewModel.zoomToFitTimeline()
                },
                PaletteCommand("studio_auto_balance", "Auto-Balance Clip Colour", "Studio • Colour", "Alt+C") {
                    viewModel.autoBalanceColourGrade()
                },
                PaletteCommand("studio_export", "Jump to Export & Render Queue", "Studio • Export", "Ctrl+E") {
                    openWorkspaceInspector(StudioWorkspace.EXPORT)
                },
            ),
        )
    }

    DisposableEffect(Unit) {
        onDispose { onRegisterPaletteCommands(emptyList()) }
    }

    if (state.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val frameMs = (1000L / state.document.targetFps.coerceIn(24, 60)).coerceAtLeast(16L)
    val kairoColors = LocalKairoColors.current
    val doctorReport = state.renderDoctorReport ?: RenderDoctorReport(scorePercent = 100, statusLabel = "Ready", estimatedSizeMb = 0L, issues = emptyList())
    val doctorIssueCount = doctorReport.issues.size
    val doctorTint = when {
        doctorReport.issues.any { it.severity == RenderDoctorSeverity.CRITICAL } -> kairoColors.error
        doctorReport.issues.any { it.severity == RenderDoctorSeverity.WARNING } -> kairoColors.warning
        else -> MaterialTheme.colorScheme.secondary
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when {
                    keyEvent.key == Key.Spacebar -> {
                        viewModel.setPlaying(!state.isPlaying)
                        true
                    }
                    keyEvent.key == Key.DirectionLeft -> {
                        viewModel.setPlayheadMs((state.playheadMs - frameMs).coerceAtLeast(0L))
                        true
                    }
                    keyEvent.key == Key.DirectionRight -> {
                        viewModel.setPlayheadMs((state.playheadMs + frameMs).coerceAtMost(state.document.totalDurationMs))
                        true
                    }
                    keyEvent.key == Key.S && !keyEvent.isCtrlPressed -> {
                        viewModel.splitSelectedAtPlayhead()
                        true
                    }
                    keyEvent.key == Key.Delete || keyEvent.key == Key.Backspace -> {
                        viewModel.deleteSelected()
                        true
                    }
                    keyEvent.isCtrlPressed && keyEvent.key == Key.Z -> {
                        viewModel.undo()
                        true
                    }
                    keyEvent.isCtrlPressed && keyEvent.key == Key.Y -> {
                        viewModel.redo()
                        true
                    }
                    else -> false
                }
            },
    ) {
        // Calm Studio Top Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, kairoColors.borderSubtle),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Home")
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showRenameDialog = true }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("studio_rename_button"),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = state.document.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Rename project",
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "${state.document.aspectRatio.label} • r${state.document.revision} • Doctor ${doctorReport.scorePercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.undo() },
                        enabled = state.canUndo,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_undo_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                    }
                    IconButton(
                        onClick = { viewModel.redo() },
                        enabled = state.canRedo,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_redo_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
                    }
                    IconButton(
                        onClick = { showRestoreDialog = true },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_restore_points_button"),
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = "Timeline edit history & restore points")
                    }
                    IconButton(
                        onClick = { showDiagnosticsDialog = true },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_diagnostics_button"),
                    ) {
                        BadgedBox(
                            badge = {
                                if (doctorIssueCount > 0) {
                                    Badge(containerColor = doctorTint) {
                                        Text("$doctorIssueCount")
                                    }
                                }
                            },
                        ) {
                            Icon(
                                Icons.Rounded.HealthAndSafety,
                                contentDescription = "Render Doctor diagnostics",
                                tint = doctorTint,
                            )
                        }
                    }
                    if (isExpandedWidth) {
                        IconButton(
                            onClick = { showDesktopInspector = !showDesktopInspector },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_toggle_inspector_button"),
                        ) {
                            Icon(
                                Icons.Rounded.VerticalSplit,
                                contentDescription = "Toggle inspector panel",
                                tint = if (showDesktopInspector) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        IconButton(
                            onClick = { showTipsDialog = true },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_tips_button"),
                        ) {
                            Icon(Icons.Rounded.HelpOutline, contentDescription = "Studio quick guide")
                        }
                    }
                    IconButton(
                        onClick = onOpenCommandPalette,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_command_palette_button"),
                    ) {
                        Icon(Icons.Rounded.Terminal, contentDescription = "Command palette")
                    }
                }
            }
        }

        val renderInspector: @Composable () -> Unit = {
            StudioWorkspaceInspector(
                state = state,
                assets = assets,
                presets = presets,
                exportJobs = exportJobs,
                voiceoverState = voiceoverState,
                capabilities = capabilities,
                densityMode = densityMode,
                onSearchQueryChange = viewModel::setInspectorSearchQuery,
                onSplit = viewModel::splitSelectedAtPlayhead,
                onTrim = viewModel::trimSelected,
                onSlip = viewModel::slipSelected,
                onSlide = viewModel::slideSelected,
                onDetachAudio = viewModel::detachAudioFromSelected,
                onDeleteSelected = { viewModel.deleteSelected() },
                onDuplicate = viewModel::duplicateSelected,
                onFreezeFrame = viewModel::insertFreezeFrameSelected,
                onMergeNext = viewModel::mergeSelectedWithNext,
                onCloseGaps = viewModel::closeTimelineGaps,
                onReplaceSelectedClipMedia = launchReplaceSelectedMedia,
                onSetSpeed = viewModel::setSelectedSpeed,
                onApplySpeedRamp = viewModel::applySpeedRamp,
                onUpdateSpeedRampPoints = viewModel::updateSpeedRampPoints,
                onToggleReverse = viewModel::toggleSelectedReverse,
                onToggleSnap = viewModel::toggleSnap,
                onToggleRipple = viewModel::toggleRippleMode,
                onSetAspectRatio = viewModel::setAspectRatio,
                onAddTextOverlay = viewModel::addTextOverlayClip,
                onUpdateTextConfig = viewModel::updateSelectedTextConfig,
                onUpdateTransform = viewModel::updateTransform,
                onResetTransform = viewModel::resetTransform,
                onUpdateMask = viewModel::updateMask,
                onAddOrUpdateEffect = viewModel::addOrUpdateEffect,
                onApplyEffectToSelectedClips = viewModel::applyEffectToSelectedClips,
                onRemoveEffect = viewModel::removeEffect,
                onMoveEffect = viewModel::moveEffect,
                onResetEffect = viewModel::resetEffect,
                onToggleSoloEffect = viewModel::toggleSoloEffect,
                onCopyEffectStack = viewModel::copyEffectStack,
                onPasteEffectStack = viewModel::pasteEffectStack,
                onAddAdjustmentLayer = viewModel::addAdjustmentLayerClip,
                onSetTransition = viewModel::setTransition,
                onSaveEffectsPreset = viewModel::saveSelectedEffectsAsPreset,
                onSaveAnimationBlueprint = viewModel::saveSelectedAnimationBlueprint,
                onApplyUserPreset = viewModel::applyUserPreset,
                onAddKeyframe = viewModel::addKeyframeAtPlayhead,
                onDeleteKeyframe = viewModel::deleteKeyframe,
                onUpdateKeyframeHandles = viewModel::updateKeyframeHandles,
                onCopyKeyframes = viewModel::copyKeyframesFromSelected,
                onPasteKeyframes = viewModel::pasteKeyframesToSelected,
                onUpdateColourGrade = viewModel::updateColourGrade,
                onResetColourGrade = viewModel::resetColourGrade,
                onUpdateAudioMix = viewModel::updateAudioMix,
                onResetAudioMix = viewModel::resetAudioMix,
                onNormaliseSelectedAudio = viewModel::normaliseSelectedAudio,
                onGenerateBeatGrid = viewModel::generateBpmBeatGrid,
                onAddBeatPin = { viewModel.addBeatMarkerAtPlayhead() },
                onStartVoiceover = viewModel::startVoiceoverRecording,
                onStopVoiceoverInsert = viewModel::stopVoiceoverAndInsert,
                onSynthesizeSfx = viewModel::synthesizeAndInsertSfx,
                onGroupNestedSequence = viewModel::groupSelectedIntoNestedSequence,
                onInsertExistingAsset = viewModel::insertExistingAssetToTimeline,
                onRelinkAssetClick = launchRelinkForAsset,
                onUpdateExportSettings = viewModel::updateExportSettings,
                onRunRenderDoctorFix = viewModel::runRenderDoctorFix,
                onStartExport = viewModel::startExport,
                onCancelExport = onCancelExport,
                onImportVideo = launchVisualImport,
                onImportAudio = launchAudioImport,
                onNudgeSelected = viewModel::nudgeSelected,
                onAlignSelectedToPlayhead = viewModel::alignSelectedToPlayhead,
                onMoveSelectedToTrackDirection = viewModel::moveSelectedToTrackDirection,
                onTrimStartToPlayhead = viewModel::trimStartToPlayhead,
                onTrimEndToPlayhead = viewModel::trimEndToPlayhead,
                onSplitAllAtPlayhead = viewModel::splitAllAtPlayhead,
                onExtractLoopRange = viewModel::extractLoopRange,
                onDuplicateSelectedAsOverlay = viewModel::duplicateSelectedAsOverlay,
                onSelectAllOnTrack = { viewModel.selectAllOnTrack() },
                onSelectClipsAfterPlayhead = viewModel::selectClipsAfterPlayhead,
                onAutoAlignClipsToBeatGrid = viewModel::autoAlignClipsToBeatGrid,
                onToggleEffectsBypass = viewModel::toggleSelectedEffectsBypass,
                onClearEffects = viewModel::clearSelectedEffects,
                onApplyShaderRecipe = viewModel::applyShaderRecipe,
                onApplyMotionPreset = viewModel::applyMotionPreset,
                onReverseKeyframes = viewModel::reverseSelectedKeyframes,
                onSeekToTimeMs = viewModel::setPlayheadMs,
                onCopyAudioMix = viewModel::copyAudioMix,
                onPasteAudioMix = viewModel::pasteAudioMix,
                onApplyAudioMasteringPreset = viewModel::applyAudioMasteringPreset,
                onCopyColourGrade = viewModel::copyColourGrade,
                onPasteColourGrade = viewModel::pasteColourGrade,
                onAutoBalanceColourGrade = viewModel::autoBalanceColourGrade,
                onClearFinishedExports = viewModel::clearFinishedExports,
            )
        }

        if (isExpandedWidth) {
            // Spacious Tablet / Foldable Split-Pane NLE Workstation
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1.35f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudioViewport(
                        composition = composition,
                        document = state.document,
                        assets = assets,
                        playheadMs = state.playheadMs,
                        isPlaying = state.isPlaying,
                        useProxyPreview = state.useProxyPreview,
                        showSafeMargins = state.showSafeMargins,
                        onTogglePlay = { viewModel.setPlaying(!state.isPlaying) },
                        onPlayStateChanged = viewModel::setPlaying,
                        onSeekMs = viewModel::setPlayheadMs,
                        onToggleLoop = viewModel::toggleLoopPlayback,
                        onToggleSideBySide = viewModel::toggleSideBySideCompare,
                        onCompareSplitChange = viewModel::setCompareSplit,
                        onToggleProxy = viewModel::toggleProxyPreview,
                        onToggleSafeMargins = viewModel::toggleSafeMargins,
                        onImportVideoClick = launchVisualImport,
                        stageHeight = 220.dp,
                    )

                    MultiTrackTimelineView(
                        document = state.document,
                        assets = assets,
                        filmstripsByUri = filmstripsByUri,
                        playheadMs = state.playheadMs,
                        selectedClipIds = state.selectedClipIds,
                        selectedTrackId = state.selectedTrackId,
                        zoom = state.timelineZoom,
                        trackHeightTier = state.trackHeightTier,
                        showWaveforms = state.showWaveforms,
                        multiSelectMode = multiSelectMode,
                        onSeekMs = viewModel::setPlayheadMs,
                        onZoomChange = viewModel::setTimelineZoom,
                        onCycleTrackHeight = cycleTrackHeight,
                        onToggleWaveforms = viewModel::toggleWaveforms,
                        onToggleLoop = viewModel::toggleLoopPlayback,
                        onSetLoopInOut = viewModel::setLoopRangeToSelectedOrPlayhead,
                        onSelectClip = { id -> viewModel.selectClip(id, additive = multiSelectMode) },
                        onSelectTrack = viewModel::selectTrack,
                        onToggleTrackFlag = viewModel::toggleTrackFlag,
                        onMoveTrack = viewModel::moveTrack,
                        onAddTrack = viewModel::addTrack,
                        onRenameTrack = { id, name -> renameTrackTarget = id to name },
                        onTrimClip = viewModel::trimClipById,
                        onToggleMultiSelect = { multiSelectMode = !multiSelectMode },
                        onToggleSnap = viewModel::toggleSnap,
                        onZoomFit = viewModel::zoomToFitTimeline,
                        onSplitAllTracks = viewModel::splitAllAtPlayhead,
                        onJumpMarker = viewModel::jumpToMarker,
                        onSnapPlayheadBeat = viewModel::snapPlayheadToNearestBeat,
                        onDeleteMarker = viewModel::deleteMarker,
                        onDeleteTrack = viewModel::deleteTrack,
                        onClearSoloMute = viewModel::clearAllSoloAndMute,
                        modifier = Modifier.weight(1f),
                    )

                    StudioQuickActionBar(
                        hasSelection = state.primarySelectedClip != null,
                        onImportMedia = launchVisualImport,
                        onSplit = viewModel::splitSelectedAtPlayhead,
                        onDuplicate = viewModel::duplicateSelected,
                        onDelete = { viewModel.deleteSelected() },
                        onAddAdjustmentLayer = {
                            viewModel.addAdjustmentLayerClip()
                            showDesktopInspector = true
                        },
                        onOpenInspector = { showDesktopInspector = true },
                    )
                }

                AnimatedVisibility(visible = showDesktopInspector) {
                    Surface(
                        modifier = Modifier.width(370.dp).fillMaxHeight(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, kairoColors.borderSubtle),
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                StudioWorkspace.entries.forEach { ws ->
                                    FilterChip(
                                        selected = state.activeWorkspace == ws,
                                        onClick = { viewModel.selectWorkspace(ws) },
                                        label = { Text(ws.label) },
                                        modifier = Modifier.testTag("workspace_tab_${ws.name}"),
                                    )
                                }
                            }
                            HorizontalDivider(color = kairoColors.borderSubtle)
                            LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentPadding = PaddingValues(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                item { renderInspector() }
                            }
                        }
                    }
                }
            }
        } else {
            // Spacious Mobile NLE Layout: Pinned Stage + Generous Multi-Track Center + Pinned Bottom Dock
            StudioViewport(
                composition = composition,
                document = state.document,
                assets = assets,
                playheadMs = state.playheadMs,
                isPlaying = state.isPlaying,
                useProxyPreview = state.useProxyPreview,
                showSafeMargins = state.showSafeMargins,
                onTogglePlay = { viewModel.setPlaying(!state.isPlaying) },
                onPlayStateChanged = viewModel::setPlaying,
                onSeekMs = viewModel::setPlayheadMs,
                onToggleLoop = viewModel::toggleLoopPlayback,
                onToggleSideBySide = viewModel::toggleSideBySideCompare,
                onCompareSplitChange = viewModel::setCompareSplit,
                onToggleProxy = viewModel::toggleProxyPreview,
                onToggleSafeMargins = viewModel::toggleSafeMargins,
                onImportVideoClick = launchVisualImport,
                stageHeight = 186.dp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )

            MultiTrackTimelineView(
                document = state.document,
                assets = assets,
                filmstripsByUri = filmstripsByUri,
                playheadMs = state.playheadMs,
                selectedClipIds = state.selectedClipIds,
                selectedTrackId = state.selectedTrackId,
                zoom = state.timelineZoom,
                trackHeightTier = state.trackHeightTier,
                showWaveforms = state.showWaveforms,
                multiSelectMode = multiSelectMode,
                onSeekMs = viewModel::setPlayheadMs,
                onZoomChange = viewModel::setTimelineZoom,
                onCycleTrackHeight = cycleTrackHeight,
                onToggleWaveforms = viewModel::toggleWaveforms,
                onToggleLoop = viewModel::toggleLoopPlayback,
                onSetLoopInOut = viewModel::setLoopRangeToSelectedOrPlayhead,
                onSelectClip = { id -> viewModel.selectClip(id, additive = multiSelectMode) },
                onSelectTrack = viewModel::selectTrack,
                onToggleTrackFlag = viewModel::toggleTrackFlag,
                onMoveTrack = viewModel::moveTrack,
                onAddTrack = viewModel::addTrack,
                onRenameTrack = { id, name -> renameTrackTarget = id to name },
                onTrimClip = viewModel::trimClipById,
                onToggleMultiSelect = { multiSelectMode = !multiSelectMode },
                onToggleSnap = viewModel::toggleSnap,
                onZoomFit = viewModel::zoomToFitTimeline,
                onSplitAllTracks = viewModel::splitAllAtPlayhead,
                onJumpMarker = viewModel::jumpToMarker,
                onSnapPlayheadBeat = viewModel::snapPlayheadToNearestBeat,
                onDeleteMarker = viewModel::deleteMarker,
                onDeleteTrack = viewModel::deleteTrack,
                onClearSoloMute = viewModel::clearAllSoloAndMute,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 4.dp),
            )

            // Pinned Bottom Studio Workstation Dock
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, kairoColors.borderSubtle),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StudioQuickActionBar(
                        hasSelection = state.primarySelectedClip != null,
                        onImportMedia = launchVisualImport,
                        onSplit = viewModel::splitSelectedAtPlayhead,
                        onDuplicate = viewModel::duplicateSelected,
                        onDelete = { viewModel.deleteSelected() },
                        onAddAdjustmentLayer = {
                            viewModel.addAdjustmentLayerClip()
                            showInspectorSheet = true
                        },
                        onOpenInspector = { showInspectorSheet = true },
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StudioWorkspace.entries.forEach { ws ->
                            FilterChip(
                                selected = state.activeWorkspace == ws && showInspectorSheet,
                                onClick = { openWorkspaceInspector(ws) },
                                label = { Text(ws.label) },
                                modifier = Modifier.testTag("workspace_tab_${ws.name}"),
                            )
                        }
                    }
                }
            }
        }

        if (showInspectorSheet && !isExpandedWidth) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showInspectorSheet = false },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surface,
                dragHandle = null,
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                            Text(
                                text = state.primarySelectedClip?.title ?: "Timeline Inspector",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = { showInspectorSheet = false },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("close_inspector_sheet_button"),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close inspector")
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StudioWorkspace.entries.forEach { ws ->
                            FilterChip(
                                selected = state.activeWorkspace == ws,
                                onClick = { viewModel.selectWorkspace(ws) },
                                label = { Text(ws.label) },
                                modifier = Modifier.testTag("sheet_workspace_tab_${ws.name}"),
                            )
                        }
                    }
                    HorizontalDivider(color = kairoColors.borderSubtle, modifier = Modifier.padding(top = 6.dp))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 280.dp, max = 470.dp),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item { renderInspector() }
                    }
                }
            }
        }
    }

    if (showRestoreDialog) {
        var activeTab by remember { mutableIntStateOf(0) }
        var checkpointLabel by remember { mutableStateOf("Cut Checkpoint") }
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text("Timeline History & Restore") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            label = { Text("History (${state.historyEntries.size})") },
                            modifier = Modifier.testTag("history_tab_edits"),
                        )
                        FilterChip(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            label = { Text("Snapshots (${restorePoints.size})") },
                            modifier = Modifier.testTag("history_tab_snapshots"),
                        )
                    }

                    if (activeTab == 0) {
                        if (state.historyEntries.isEmpty()) {
                            Text(
                                "Perform timeline edits to record one-tap undo states here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                state.historyEntries.take(8).forEach { entry ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(entry.label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("rev ${entry.document.revision} • ${entry.document.clips.size} clips", style = MaterialTheme.typography.bodySmall)
                                        }
                                        TextButton(
                                            onClick = {
                                                viewModel.restoreHistoryEntry(entry)
                                                showRestoreDialog = false
                                            },
                                        ) { Text("Jump") }
                                    }
                                }
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = checkpointLabel,
                                onValueChange = { checkpointLabel = it },
                                label = { Text("Checkpoint") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Button(onClick = { viewModel.saveRestorePoint(checkpointLabel) }) { Text("Save") }
                        }
                        if (restorePoints.isEmpty()) {
                            Text("No manual checkpoints saved yet.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            restorePoints.take(6).forEach { pt ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pt.label, style = MaterialTheme.typography.titleSmall)
                                        Text("rev ${pt.revision} • ${pt.reason}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    TextButton(onClick = {
                                        viewModel.restoreFromPoint(pt)
                                        showRestoreDialog = false
                                    }) {
                                        Text("Restore")
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showRestoreDialog = false }) { Text("Done") } },
        )
    }

    if (showDiagnosticsDialog) {
        val report = state.portabilityReport
        AlertDialog(
            onDismissRequest = { showDiagnosticsDialog = false },
            title = { Text("Render Doctor & Health") },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        KairoMetricBadge("Portability ${report?.scorePercent ?: 100}% • ${assets.size} Assets")
                    }
                    item {
                        RenderDoctorCard(
                            report = doctorReport,
                            missingAssets = assets.filter { it.isMissing },
                            onFixAction = { key ->
                                viewModel.runRenderDoctorFix(key)
                            },
                            onRelinkAssetClick = { missing ->
                                showDiagnosticsDialog = false
                                launchRelinkForAsset(missing)
                            },
                            onImportVideo = {
                                showDiagnosticsDialog = false
                                launchVisualImport()
                            },
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showDiagnosticsDialog = false }) { Text("Close") } },
        )
    }

    if (showTipsDialog) {
        AlertDialog(
            onDismissRequest = { showTipsDialog = false },
            title = { Text("KAIRO Studio Quick Guide") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("1. Tap any workspace pill (Edit, FX, Motion, Audio, Colour, Export) along the bottom dock to open the spacious inspector sheet.", style = MaterialTheme.typography.bodySmall)
                    Text("2. Scrub directly on the sticky timecode ruler, set Loop In/Out points, or drag the icy-blue trim handles on any selected clip.", style = MaterialTheme.typography.bodySmall)
                    Text("3. Add an Adjustment Layer in FX to grade or stack OpenGL shaders across every video clip underneath it.", style = MaterialTheme.typography.bodySmall)
                    Text("4. Shortcuts: Space (Play), ←/→ (Frame), S (Split), Del (Delete), Ctrl+Z / Ctrl+Y (Undo/Redo).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = { TextButton(onClick = { showTipsDialog = false }) { Text("Got It") } },
        )
    }

    if (showRenameDialog) {
        var newTitle by remember(state.document.title) { mutableStateOf(state.document.title) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename Project") },
            text = {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    singleLine = true,
                    label = { Text("Project Title") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.renameProject(newTitle)
                    showRenameDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") } },
        )
    }

    renameTrackTarget?.let { (trackId, currentName) ->
        var nextName by remember(trackId) { mutableStateOf(currentName) }
        AlertDialog(
            onDismissRequest = { renameTrackTarget = null },
            title = { Text("Rename Track") },
            text = {
                OutlinedTextField(
                    value = nextName,
                    onValueChange = { nextName = it },
                    singleLine = true,
                    label = { Text("Track Name") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (nextName.isNotBlank()) viewModel.renameTrack(trackId, nextName)
                    renameTrackTarget = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTrackTarget = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun StudioQuickActionBar(
    hasSelection: Boolean,
    onImportMedia: () -> Unit,
    onSplit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onAddAdjustmentLayer: () -> Unit,
    onOpenInspector: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QuickDockActionButton(
            label = "Media",
            icon = Icons.Rounded.AddPhotoAlternate,
            highlighted = true,
            tag = "studio_quick_import_button",
            onClick = onImportMedia,
        )
        QuickDockActionButton(
            label = "Split",
            icon = Icons.Rounded.CallSplit,
            enabled = hasSelection,
            tag = "studio_quick_split_button",
            onClick = onSplit,
        )
        QuickDockActionButton(
            label = "Dup",
            icon = Icons.Rounded.ContentCopy,
            enabled = hasSelection,
            tag = "studio_quick_dup_button",
            onClick = onDuplicate,
        )
        QuickDockActionButton(
            label = "Delete",
            icon = Icons.Rounded.DeleteOutline,
            enabled = hasSelection,
            tag = "studio_quick_delete_button",
            onClick = onDelete,
        )
        QuickDockActionButton(
            label = "+ Adj FX",
            icon = Icons.Rounded.Layers,
            tag = "studio_quick_adj_button",
            onClick = onAddAdjustmentLayer,
        )
        QuickDockActionButton(
            label = "Inspector",
            icon = Icons.Rounded.Tune,
            highlighted = true,
            tag = "studio_open_inspector_button",
            onClick = onOpenInspector,
        )
    }
}

@Composable
private fun QuickDockActionButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean = true,
    highlighted: Boolean = false,
    tag: String,
    onClick: () -> Unit,
) {
    val bg = when {
        !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        highlighted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val tint = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        highlighted -> MaterialTheme.colorScheme.secondary
        else -> Color(0xFFE2E8F0)
    }
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium, color = tint)
    }
}
