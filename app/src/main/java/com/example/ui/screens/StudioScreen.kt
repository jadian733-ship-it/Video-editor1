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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Switch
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
import com.example.core.model.KairoViralEffectsCatalog
import com.example.core.model.KeyframeProperty
import com.example.core.model.RenderDoctorReport
import com.example.core.model.RenderDoctorSeverity
import com.example.core.model.StudioWorkspace
import com.example.core.model.TrackHeightTier
import com.example.core.model.TrackType
import com.example.core.model.WorkspaceDensityMode
import com.example.data.local.ArtistMusicTrack
import com.example.data.local.ExportJobEntity
import com.example.data.local.MediaAssetEntity
import com.example.data.local.UserPresetEntity
import com.example.security.AiProviderMode
import com.example.security.VaultEnvSummary
import com.example.ui.components.KairoMetricBadge
import com.example.ui.components.PaletteCommand
import com.example.ui.theme.LocalKairoColors
import com.example.ui.viewmodel.StudioViewModel

import kotlinx.serialization.json.Json

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioScreen(
    viewModel: StudioViewModel,
    allAssets: List<MediaAssetEntity> = emptyList(),
    artistTracks: List<ArtistMusicTrack> = emptyList(),
    presets: List<UserPresetEntity>,
    exportJobs: List<ExportJobEntity>,
    capabilities: DeviceCapabilitiesSnapshot,
    vaultSummary: VaultEnvSummary = VaultEnvSummary(),
    hasSeenEditorTutorial: Boolean = true,
    onMarkTutorialSeen: () -> Unit = {},
    viralOutroEnabled: Boolean = false,
    onToggleViralOutro: (Boolean) -> Unit = {},
    onSavePuterSession: (token: String, username: String, model: String) -> Unit = { _, _, _ -> },
    onClearPuterSession: () -> Unit = {},
    onSaveCustomAiConfig: (baseUrl: String, apiKey: String, model: String) -> Unit = { _, _, _ -> },
    onSwitchAiProviderMode: (AiProviderMode) -> Unit = {},
    densityMode: WorkspaceDensityMode = WorkspaceDensityMode.STANDARD,
    onSetDensityMode: (WorkspaceDensityMode) -> Unit = {},
    isExpandedWidth: Boolean,
    onRelinkAsset: (assetId: String, uri: Uri) -> Unit,
    onCancelExport: (String) -> Unit,
    onOpenCommandPalette: () -> Unit,
    onRegisterPaletteCommands: (List<PaletteCommand>) -> Unit = {},
    initialOpenAiDirector: Boolean = false,
    initialViralEffectId: String? = null,
    onNavigateBack: () -> Unit,
    onStatusToast: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val assets by viewModel.assets.collectAsStateWithLifecycle()
    val filmstripsByUri by viewModel.filmstripsByUri.collectAsStateWithLifecycle()
    val restorePoints by viewModel.restorePoints.collectAsStateWithLifecycle()
    val voiceoverState by viewModel.voiceoverState.collectAsStateWithLifecycle()
    val composition by viewModel.composition.collectAsStateWithLifecycle()
    val aiDirectorState by viewModel.aiDirectorState.collectAsStateWithLifecycle()

    var multiSelectMode by remember { mutableStateOf(false) }
    var showInspectorSheet by remember { mutableStateOf(false) }
    var showDesktopInspector by remember { mutableStateOf(true) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }
    var showTipsDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameTrackTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var relinkTargetAssetId by remember { mutableStateOf<String?>(null) }
    var replaceSelectedAudioMode by remember { mutableStateOf(false) }

    var activeToolCategory by remember { mutableStateOf(CapCutToolCategory.ROOT) }
    var showExportSheet by remember { mutableStateOf(false) }
    var aiUhdEnabled by remember { mutableStateOf(false) }
    var isFullscreenPreview by remember { mutableStateOf(false) }
    var showKairoOrbSheet by remember { mutableStateOf(false) }
    var showQuickTextDialog by remember { mutableStateOf(false) }
    var quickTextWordByWord by remember { mutableStateOf(false) }

    var customPickerRequest by remember { mutableStateOf<Pair<Int, Boolean>?>(null) }
    var showBeatHighlightSheet by remember { mutableStateOf(false) }
    var showAutoCaptionsSheet by remember { mutableStateOf(false) }
    var showVoiceFxSheet by remember { mutableStateOf(false) }
    var showRetouchSheet by remember { mutableStateOf(false) }
    var showCoverMakerSheet by remember { mutableStateOf(false) }
    var showCanvasRatioSheet by remember { mutableStateOf(false) }
    var showTeleprompterSheet by remember { mutableStateOf(false) }
    var showAiDirectorSheet by remember(initialOpenAiDirector) { mutableStateOf(initialOpenAiDirector) }
    var showEffectsLibrarySheet by remember { mutableStateOf(false) }
    var showAiTokenSheet by remember { mutableStateOf(false) }
    var showTutorialSheet by remember { mutableStateOf(false) }
    var appliedInitialViralFx by remember(initialViralEffectId) { mutableStateOf(false) }

    LaunchedEffect(initialViralEffectId, state.isLoading) {
        if (!state.isLoading && !appliedInitialViralFx && !initialViralEffectId.isNullOrBlank()) {
            appliedInitialViralFx = true
            KairoViralEffectsCatalog.findById(initialViralEffectId)?.let { preset ->
                viewModel.applyViralEffectPreset(preset, asAdjustmentLayer = state.primarySelectedClip == null)
            }
            showEffectsLibrarySheet = true
        }
    }

    BackHandler {
        when {
            showAiTokenSheet -> showAiTokenSheet = false
            showTutorialSheet -> showTutorialSheet = false
            customPickerRequest != null -> {
                customPickerRequest = null
                relinkTargetAssetId = null
                replaceSelectedAudioMode = false
            }
            showEffectsLibrarySheet -> showEffectsLibrarySheet = false
            showAiDirectorSheet -> showAiDirectorSheet = false
            showBeatHighlightSheet -> showBeatHighlightSheet = false
            showAutoCaptionsSheet -> showAutoCaptionsSheet = false
            showVoiceFxSheet -> showVoiceFxSheet = false
            showRetouchSheet -> showRetouchSheet = false
            showCoverMakerSheet -> showCoverMakerSheet = false
            showCanvasRatioSheet -> showCanvasRatioSheet = false
            showTeleprompterSheet -> showTeleprompterSheet = false
            showExportSheet -> showExportSheet = false
            showKairoOrbSheet -> showKairoOrbSheet = false
            showInspectorSheet && !isExpandedWidth -> showInspectorSheet = false
            isFullscreenPreview -> isFullscreenPreview = false
            activeToolCategory != CapCutToolCategory.ROOT -> activeToolCategory = CapCutToolCategory.ROOT
            else -> onNavigateBack()
        }
    }

    LaunchedEffect(state.statusNotice) {
        val msg = state.statusNotice ?: return@LaunchedEffect
        onStatusToast(msg)
        viewModel.clearStatusNotice()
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

    val launchVisualImport = {
        relinkTargetAssetId = null
        replaceSelectedAudioMode = false
        customPickerRequest = 0 to false
    }
    val launchAudioImport = {
        relinkTargetAssetId = null
        replaceSelectedAudioMode = false
        customPickerRequest = 2 to false
    }
    val launchRelinkForAsset: (MediaAssetEntity) -> Unit = { asset ->
        relinkTargetAssetId = asset.id
        replaceSelectedAudioMode = false
        if (asset.mediaType == TrackType.AUDIO.name) {
            customPickerRequest = 2 to false
        } else {
            singleVisualRelinkLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
        }
    }
    val launchReplaceSelectedMedia = {
        val clip = state.primarySelectedClip
        if (clip?.mediaType == TrackType.AUDIO) {
            relinkTargetAssetId = null
            replaceSelectedAudioMode = true
            customPickerRequest = 2 to false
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

    val addKeyframeForSelected: () -> Unit = {
        viewModel.toggleKeyframeAtPlayhead()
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
                PaletteCommand("studio_rename", "Rename Project", "Studio • Project", "R") {
                    showRenameDialog = true
                },
                PaletteCommand("studio_cover_maker", "Project Cover Maker", "Studio • Project", "C") {
                    showCoverMakerSheet = true
                },
                PaletteCommand("studio_beat_highlight", "Beat Highlight & Auto Match", "Studio • Audio", "Alt+M") {
                    showBeatHighlightSheet = true
                },
                PaletteCommand("studio_auto_captions", "Auto Captions & TTS", "Studio • Text", "Alt+T") {
                    showAutoCaptionsSheet = true
                },
                PaletteCommand("studio_voice_fx", "Voice FX & Noise Isolation", "Studio • Audio", "Alt+V") {
                    showVoiceFxSheet = true
                },
                PaletteCommand("studio_retouch", "Retouch, Motion Blur & Cutout", "Studio • Effects", "Alt+R") {
                    showRetouchSheet = true
                },
                PaletteCommand("studio_canvas_ratio", "Aspect Ratio & Canvas Fill", "Studio • Canvas", "Alt+A") {
                    showCanvasRatioSheet = true
                },
                PaletteCommand("studio_teleprompter", "Teleprompter & Voice Record", "Studio • Audio", "Alt+P") {
                    showTeleprompterSheet = true
                },
                PaletteCommand("studio_ai_director", "Kairo AI Auto-Director (1-Tap Viral Edits)", "Studio • AI Magic", "Ctrl+M") {
                    showAiDirectorSheet = true
                },
                PaletteCommand("studio_effects_library", "Open CapCut Effects Library (${KairoViralEffectsCatalog.totalCount} FX)", "Studio • Effects", "Alt+F") {
                    showEffectsLibrarySheet = true
                },
                PaletteCommand("studio_tutorials", "Open Video Tutorials & Guide", "Studio • Help", "F1") {
                    showTutorialSheet = true
                },
                PaletteCommand("studio_export", "Open Export Sheet", "Studio • Export", "Ctrl+E") {
                    showExportSheet = true
                },
            ),
        )
    }

    DisposableEffect(Unit) {
        onDispose { onRegisterPaletteCommands(emptyList()) }
    }

    val kairoColors = LocalKairoColors.current

    if (state.isLoading) {
        Box(
            modifier = Modifier.fillMaxSize().background(kairoColors.editorBg),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = kairoColors.kairoCyan)
        }
        return
    }

    val frameMs = (1000L / state.document.targetFps.coerceIn(24, 60)).coerceAtLeast(16L)
    val doctorReport = state.renderDoctorReport ?: RenderDoctorReport(scorePercent = 100, statusLabel = "Ready", estimatedSizeMb = 0L, issues = emptyList())

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
            .background(kairoColors.editorBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when {
                    keyEvent.key == Key.Spacebar -> {
                        viewModel.setPlaying(!state.isPlaying)
                        true
                    }
                    keyEvent.key == Key.DirectionLeft -> {
                        viewModel.setPlayheadMs((viewModel.playheadMs.value - frameMs).coerceAtLeast(0L))
                        true
                    }
                    keyEvent.key == Key.DirectionRight -> {
                        viewModel.setPlayheadMs((viewModel.playheadMs.value + frameMs).coerceAtMost(state.document.totalDurationMs))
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
        // 1-to-1 CapCut Obsidian Top Editor Bar: X, Search, History, Doctor, Mode Pill, 1080p/AI UHD v, Cyan Export
        CapCutTopEditorBar(
            resolutionLabel = state.exportSettings.resolution.label,
            aiUhdEnabled = aiUhdEnabled,
            doctorReport = doctorReport,
            densityMode = densityMode,
            onSetDensityMode = onSetDensityMode,
            onCloseClick = onNavigateBack,
            onSearchClick = onOpenCommandPalette,
            onHistoryClick = { showRestoreDialog = true },
            onDoctorClick = { showDiagnosticsDialog = true },
            onTutorialsClick = { showTutorialSheet = true },
            onResolutionPillClick = { showExportSheet = true },
            onExportButtonClick = { showExportSheet = true },
        )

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
                onOpenEffectsLibrary = { showEffectsLibrarySheet = true },
            )
        }

        if (isExpandedWidth) {
            // Tablet / Foldable Split-Pane NLE Workstation
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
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
                        playheadMsFlow = viewModel.playheadMs,
                        isPlaying = state.isPlaying,
                        useProxyPreview = state.useProxyPreview,
                        showSafeMargins = state.showSafeMargins,
                        densityMode = densityMode,
                        onTogglePlay = { viewModel.setPlaying(!state.isPlaying) },
                        onPlayStateChanged = viewModel::setPlaying,
                        onSeekMs = viewModel::setPlayheadMs,
                        onPlaybackTickMs = { viewModel.setPlayheadMs(it, fromPlaybackPoll = true) },
                        onToggleLoop = viewModel::toggleLoopPlayback,
                        onToggleSideBySide = viewModel::toggleSideBySideCompare,
                        onCompareSplitChange = viewModel::setCompareSplit,
                        onToggleProxy = viewModel::toggleProxyPreview,
                        onToggleSafeMargins = viewModel::toggleSafeMargins,
                        onImportVideoClick = launchVisualImport,
                        stageHeight = 225.dp,
                        isFullscreen = isFullscreenPreview,
                        onToggleFullscreen = { isFullscreenPreview = !isFullscreenPreview },
                        canUndo = state.canUndo,
                        canRedo = state.canRedo,
                        hasSelectedClip = state.primarySelectedClip != null,
                        onUndo = { viewModel.undo() },
                        onRedo = { viewModel.redo() },
                        onAddKeyframeClick = addKeyframeForSelected,
                    )

                    MultiTrackTimelineView(
                        document = state.document,
                        assets = assets,
                        filmstripsByUri = filmstripsByUri,
                        playheadMsFlow = viewModel.playheadMs,
                        selectedClipIds = state.selectedClipIds,
                        selectedTrackId = state.selectedTrackId,
                        zoom = state.timelineZoom,
                        trackHeightTier = state.trackHeightTier,
                        showWaveforms = state.showWaveforms,
                        multiSelectMode = multiSelectMode,
                        densityMode = densityMode,
                        useProxyPreview = state.useProxyPreview,
                        showSafeMargins = state.showSafeMargins,
                        onSeekMs = viewModel::setPlayheadMs,
                        onScrubMs = { ms ->
                            if (state.isPlaying) viewModel.setPlaying(false)
                            viewModel.setPlayheadMs(ms, fromPlaybackPoll = true)
                        },
                        onZoomChange = viewModel::setTimelineZoom,
                        onCycleTrackHeight = cycleTrackHeight,
                        onToggleWaveforms = viewModel::toggleWaveforms,
                        onToggleLoop = viewModel::toggleLoopPlayback,
                        onSetLoopInOut = viewModel::setLoopRangeToSelectedOrPlayhead,
                        onSelectClip = { id ->
                            viewModel.selectClip(id, additive = multiSelectMode)
                            val tapped = state.document.clips.firstOrNull { it.id == id }
                            activeToolCategory = when (tapped?.mediaType) {
                                TrackType.AUDIO -> CapCutToolCategory.AUDIO
                                TrackType.TEXT -> CapCutToolCategory.TEXT
                                TrackType.EFFECT -> CapCutToolCategory.EFFECTS
                                else -> CapCutToolCategory.EDIT
                            }
                        },
                        onSelectTrack = viewModel::selectTrack,
                        onClearSelection = {
                            viewModel.clearSelection()
                            activeToolCategory = CapCutToolCategory.ROOT
                        },
                        onToggleTrackFlag = viewModel::toggleTrackFlag,
                        onMoveTrack = viewModel::moveTrack,
                        onAddTrack = viewModel::addTrack,
                        onRenameTrack = { id, name -> renameTrackTarget = id to name },
                        onTrimClip = viewModel::trimClipById,
                        onToggleMultiSelect = { multiSelectMode = !multiSelectMode },
                        onToggleSnap = viewModel::toggleSnap,
                        onToggleProxy = viewModel::toggleProxyPreview,
                        onToggleSafeMargins = viewModel::toggleSafeMargins,
                        onToggleSideBySide = viewModel::toggleSideBySideCompare,
                        onZoomFit = viewModel::zoomToFitTimeline,
                        onSplitAllTracks = viewModel::splitAllAtPlayhead,
                        onJumpMarker = viewModel::jumpToMarker,
                        onSnapPlayheadBeat = viewModel::snapPlayheadToNearestBeat,
                        onDeleteMarker = viewModel::deleteMarker,
                        onDeleteTrack = viewModel::deleteTrack,
                        onClearSoloMute = viewModel::clearAllSoloAndMute,
                        onImportMediaClick = launchVisualImport,
                        onImportAudioClick = launchAudioImport,
                        onAddTextClick = {
                            quickTextWordByWord = false
                            showQuickTextDialog = true
                        },
                        onOpenCoverDialog = { showCoverMakerSheet = true },
                        onOpenKairoOrb = { showKairoOrbSheet = true },
                        onOpenTransitionForClip = { clipId ->
                            viewModel.selectClip(clipId)
                            openWorkspaceInspector(StudioWorkspace.EFFECTS)
                        },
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
                        onOpenInspector = { showDesktopInspector = !showDesktopInspector },
                    )
                }

                AnimatedVisibility(visible = showDesktopInspector) {
                    Surface(
                        modifier = Modifier.width(370.dp).fillMaxHeight(),
                        shape = MaterialTheme.shapes.medium,
                        color = kairoColors.editorSurface,
                        border = BorderStroke(1.dp, kairoColors.editorBorder),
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
                            HorizontalDivider(color = kairoColors.editorBorder)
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
            // 1-to-1 CapCut Mobile Studio: Edge-to-Edge Preview + Transport + Multi-Track + Context Rail
            StudioViewport(
                composition = composition,
                document = state.document,
                assets = assets,
                playheadMsFlow = viewModel.playheadMs,
                isPlaying = state.isPlaying,
                useProxyPreview = state.useProxyPreview,
                showSafeMargins = state.showSafeMargins,
                densityMode = densityMode,
                onTogglePlay = { viewModel.setPlaying(!state.isPlaying) },
                onPlayStateChanged = viewModel::setPlaying,
                onSeekMs = viewModel::setPlayheadMs,
                onPlaybackTickMs = { viewModel.setPlayheadMs(it, fromPlaybackPoll = true) },
                onToggleLoop = viewModel::toggleLoopPlayback,
                onToggleSideBySide = viewModel::toggleSideBySideCompare,
                onCompareSplitChange = viewModel::setCompareSplit,
                onToggleProxy = viewModel::toggleProxyPreview,
                onToggleSafeMargins = viewModel::toggleSafeMargins,
                onImportVideoClick = launchVisualImport,
                stageHeight = if (isFullscreenPreview) 430.dp else 232.dp,
                isFullscreen = isFullscreenPreview,
                onToggleFullscreen = { isFullscreenPreview = !isFullscreenPreview },
                canUndo = state.canUndo,
                canRedo = state.canRedo,
                hasSelectedClip = state.primarySelectedClip != null,
                onUndo = { viewModel.undo() },
                onRedo = { viewModel.redo() },
                onAddKeyframeClick = addKeyframeForSelected,
            )

            if (!isFullscreenPreview) {
                MultiTrackTimelineView(
                    document = state.document,
                    assets = assets,
                    filmstripsByUri = filmstripsByUri,
                    playheadMsFlow = viewModel.playheadMs,
                    selectedClipIds = state.selectedClipIds,
                    selectedTrackId = state.selectedTrackId,
                    zoom = state.timelineZoom,
                    trackHeightTier = state.trackHeightTier,
                    showWaveforms = state.showWaveforms,
                    multiSelectMode = multiSelectMode,
                    densityMode = densityMode,
                    useProxyPreview = state.useProxyPreview,
                    showSafeMargins = state.showSafeMargins,
                    onSeekMs = viewModel::setPlayheadMs,
                    onScrubMs = { ms ->
                        if (state.isPlaying) viewModel.setPlaying(false)
                        viewModel.setPlayheadMs(ms, fromPlaybackPoll = true)
                    },
                    onZoomChange = viewModel::setTimelineZoom,
                    onCycleTrackHeight = cycleTrackHeight,
                    onToggleWaveforms = viewModel::toggleWaveforms,
                    onToggleLoop = viewModel::toggleLoopPlayback,
                    onSetLoopInOut = viewModel::setLoopRangeToSelectedOrPlayhead,
                    onSelectClip = { id ->
                        viewModel.selectClip(id, additive = multiSelectMode)
                        val tapped = state.document.clips.firstOrNull { it.id == id }
                        activeToolCategory = when (tapped?.mediaType) {
                            TrackType.AUDIO -> CapCutToolCategory.AUDIO
                            TrackType.TEXT -> CapCutToolCategory.TEXT
                            TrackType.EFFECT -> CapCutToolCategory.EFFECTS
                            else -> CapCutToolCategory.EDIT
                        }
                    },
                    onSelectTrack = viewModel::selectTrack,
                    onClearSelection = {
                        viewModel.clearSelection()
                        activeToolCategory = CapCutToolCategory.ROOT
                    },
                    onToggleTrackFlag = viewModel::toggleTrackFlag,
                    onMoveTrack = viewModel::moveTrack,
                    onAddTrack = viewModel::addTrack,
                    onRenameTrack = { id, name -> renameTrackTarget = id to name },
                    onTrimClip = viewModel::trimClipById,
                    onToggleMultiSelect = { multiSelectMode = !multiSelectMode },
                    onToggleSnap = viewModel::toggleSnap,
                    onToggleProxy = viewModel::toggleProxyPreview,
                    onToggleSafeMargins = viewModel::toggleSafeMargins,
                    onToggleSideBySide = viewModel::toggleSideBySideCompare,
                    onZoomFit = viewModel::zoomToFitTimeline,
                    onSplitAllTracks = viewModel::splitAllAtPlayhead,
                    onJumpMarker = viewModel::jumpToMarker,
                    onSnapPlayheadBeat = viewModel::snapPlayheadToNearestBeat,
                    onDeleteMarker = viewModel::deleteMarker,
                    onDeleteTrack = viewModel::deleteTrack,
                    onClearSoloMute = viewModel::clearAllSoloAndMute,
                    onImportMediaClick = launchVisualImport,
                    onImportAudioClick = launchAudioImport,
                    onAddTextClick = {
                        quickTextWordByWord = false
                        showQuickTextDialog = true
                    },
                    onOpenCoverDialog = { showCoverMakerSheet = true },
                    onOpenKairoOrb = { showKairoOrbSheet = true },
                    onOpenTransitionForClip = { clipId ->
                        viewModel.selectClip(clipId)
                        openWorkspaceInspector(StudioWorkspace.EFFECTS)
                    },
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            CapCutContextBottomToolbar(
                activeCategory = activeToolCategory,
                hasSelection = state.primarySelectedClip != null,
                effectsBypassed = state.primarySelectedClip?.effectsBypassed == true,
                densityMode = densityMode,
                onCategoryChange = { nextCat ->
                    activeToolCategory = nextCat
                    if (nextCat == CapCutToolCategory.ROOT) {
                        viewModel.clearSelection()
                    }
                },
                onOpenWorkspace = openWorkspaceInspector,
                onSplit = viewModel::splitSelectedAtPlayhead,
                onBladeAll = viewModel::splitAllAtPlayhead,
                onCloseGaps = viewModel::closeTimelineGaps,
                onDelete = {
                    viewModel.deleteSelected()
                    activeToolCategory = CapCutToolCategory.ROOT
                },
                onDuplicate = viewModel::duplicateSelected,
                onFreezeFrame = viewModel::insertFreezeFrameSelected,
                onToggleReverse = viewModel::toggleSelectedReverse,
                onDetachAudio = viewModel::detachAudioFromSelected,
                onReplaceMedia = launchReplaceSelectedMedia,
                onImportVisual = {
                    relinkTargetAssetId = null
                    customPickerRequest = 0 to true
                },
                onImportAudio = launchAudioImport,
                onAddTextClick = {
                    quickTextWordByWord = false
                    showQuickTextDialog = true
                },
                onAddCaptionsClick = { showAutoCaptionsSheet = true },
                onAddAdjustmentLayer = {
                    viewModel.addAdjustmentLayerClip()
                    openWorkspaceInspector(StudioWorkspace.EFFECTS)
                },
                onToggleEffectsBypass = viewModel::toggleSelectedEffectsBypass,
                onOpenSfxSynth = {
                    relinkTargetAssetId = null
                    customPickerRequest = 2 to false
                },
                onOpenVoiceover = { showTeleprompterSheet = true },
                onAutoBeatSync = { viewModel.autoCutToBeats(addBeatFlash = true) },
                onPinBeat = { viewModel.toggleBeatAtPlayhead() },
                onOpenBeatHighlight = { showBeatHighlightSheet = true },
                onOpenVoiceFx = { showVoiceFxSheet = true },
                onOpenRetouchEnhance = { showRetouchSheet = true },
                onOpenCanvasRatio = { showCanvasRatioSheet = true },
                onOpenCoverMaker = { showCoverMakerSheet = true },
                onOpenTeleprompter = { showTeleprompterSheet = true },
                onOpenMaskCutout = { openWorkspaceInspector(StudioWorkspace.COMPOSITION) },
                onOpenAiDirector = { showAiDirectorSheet = true },
                onOpenEffectsLibrary = { showEffectsLibrarySheet = true },
            )
        }

        if (showInspectorSheet && !isExpandedWidth) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showInspectorSheet = false },
                sheetState = sheetState,
                containerColor = kairoColors.editorSurface,
                dragHandle = null,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(bottom = 12.dp),
                ) {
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
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = kairoColors.kairoCyan, modifier = Modifier.size(18.dp))
                            Text(
                                text = state.primarySelectedClip?.title ?: "Timeline Inspector",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = { showInspectorSheet = false },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("close_inspector_sheet_button"),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close inspector", tint = Color.White)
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
                    HorizontalDivider(color = kairoColors.editorBorder, modifier = Modifier.padding(top = 6.dp))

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
        if (!hasSeenEditorTutorial) {
            KairoFirstRunWalkthroughOverlay(
                onDismiss = onMarkTutorialSeen,
                onOpenVideoTutorials = {
                    onMarkTutorialSeen()
                    showTutorialSheet = true
                },
            )
        }
    }

    if (showExportSheet) {
        CapCutExportBottomSheet(
            document = state.document,
            settings = state.exportSettings,
            exportJobs = exportJobs,
            renderDoctorReport = state.renderDoctorReport,
            aiUhdEnabled = aiUhdEnabled,
            onToggleAiUhd = { aiUhdEnabled = it },
            viralOutroEnabled = viralOutroEnabled,
            onToggleViralOutro = onToggleViralOutro,
            onUpdateSettings = viewModel::updateExportSettings,
            onStartExport = viewModel::startExport,
            onCancelExport = onCancelExport,
            onRunRenderDoctorFix = viewModel::runRenderDoctorFix,
            onShowRenderDoctorDetails = {
                showExportSheet = false
                showDiagnosticsDialog = true
            },
            onToggleExampleCompare = {
                viewModel.toggleSideBySideCompare()
                showExportSheet = false
            },
            onDismiss = { showExportSheet = false },
        )
    }

    if (showKairoOrbSheet) {
        ModalBottomSheet(
            onDismissRequest = { showKairoOrbSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = kairoColors.editorSurface,
            dragHandle = null,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = kairoColors.kairoCyan)
                        Text("Kairo Studio Quick Actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    IconButton(onClick = { showKairoOrbSheet = false }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close quick actions", tint = Color.White)
                    }
                }

                Button(
                    onClick = {
                        showKairoOrbSheet = false
                        showAiDirectorSheet = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = kairoColors.kairoCyan,
                        contentColor = Color(0xFF07090C),
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("orb_open_ai_director_button"),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("AI Auto-Director & 1-Tap Viral Styles", fontWeight = FontWeight.Bold)
                }

                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = multiSelectMode,
                        onClick = { multiSelectMode = !multiSelectMode },
                        label = { Text("Multi-Select") },
                        leadingIcon = { Icon(Icons.Rounded.SelectAll, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    )
                    FilterChip(
                        selected = state.document.loopEnabled,
                        onClick = viewModel::toggleLoopPlayback,
                        label = { Text("Loop Range") },
                        leadingIcon = { Icon(Icons.Rounded.Loop, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    )
                    FilterChip(
                        selected = state.showSafeMargins,
                        onClick = viewModel::toggleSafeMargins,
                        label = { Text("Safe Grid") },
                        leadingIcon = { Icon(Icons.Rounded.GridOn, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    )
                    FilterChip(
                        selected = state.document.sideBySideCompare,
                        onClick = viewModel::toggleSideBySideCompare,
                        label = { Text("Split Compare") },
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            viewModel.autoAlignClipsToBeatGrid()
                            showKairoOrbSheet = false
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        border = BorderStroke(1.dp, kairoColors.editorBorder),
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = kairoColors.kairoCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Beat-Cut Sync", color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.autoBalanceColourGrade()
                            showKairoOrbSheet = false
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        border = BorderStroke(1.dp, kairoColors.editorBorder),
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = kairoColors.kairoCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Auto Grade", color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            viewModel.normaliseSelectedAudio()
                            showKairoOrbSheet = false
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        border = BorderStroke(1.dp, kairoColors.editorBorder),
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = kairoColors.audioTeal, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Normalise -1dB", color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.addAdjustmentLayerClip()
                            showKairoOrbSheet = false
                            openWorkspaceInspector(StudioWorkspace.EFFECTS)
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        border = BorderStroke(1.dp, kairoColors.editorBorder),
                    ) {
                        Icon(Icons.Rounded.Layers, contentDescription = null, tint = Color(0xFFA78BFA), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("+ Adj Shader", color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = false,
                        onClick = {
                            showKairoOrbSheet = false
                            showBeatHighlightSheet = true
                        },
                        label = { Text("Beat Highlight") },
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            showKairoOrbSheet = false
                            showVoiceFxSheet = true
                        },
                        label = { Text("Voice FX") },
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            showKairoOrbSheet = false
                            showRetouchSheet = true
                        },
                        label = { Text("Retouch & Cutout") },
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            showKairoOrbSheet = false
                            showAutoCaptionsSheet = true
                        },
                        label = { Text("Auto Captions") },
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            showKairoOrbSheet = false
                            showCoverMakerSheet = true
                        },
                        label = { Text("Cover Maker") },
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            showKairoOrbSheet = false
                            showDiagnosticsDialog = true
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        border = BorderStroke(1.dp, kairoColors.editorBorder),
                    ) {
                        Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, tint = kairoColors.success, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Doctor ${doctorReport.scorePercent}%", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = {
                            showKairoOrbSheet = false
                            showTutorialSheet = true
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("orb_open_tutorials_button"),
                        border = BorderStroke(1.dp, kairoColors.editorBorder),
                    ) {
                        Icon(Icons.Rounded.School, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tutorials", color = Color.White)
                    }
                    Button(
                        onClick = {
                            showKairoOrbSheet = false
                            openWorkspaceInspector(StudioWorkspace.EDIT)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = kairoColors.kairoCyan, contentColor = Color(0xFF07090C)),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("orb_open_full_inspector"),
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Inspector", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showQuickTextDialog) {
        var draftText by remember { mutableStateOf("") }
        var chosenAnim by remember { mutableStateOf("Slide Up") }
        AlertDialog(
            onDismissRequest = { showQuickTextDialog = false },
            containerColor = kairoColors.editorSurface,
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = { Text(if (quickTextWordByWord) "Add Dynamic Captions" else "Add Text Overlay") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { draftText = it },
                        label = { Text("Enter text or lyrics") },
                        placeholder = { Text("KAIRO AMV") },
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("quick_text_input"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("Slide Up", "Typewriter", "Bounce", "Neon Glow", "Karaoke").forEach { preset ->
                            FilterChip(
                                selected = chosenAnim == preset,
                                onClick = { chosenAnim = preset },
                                label = { Text(preset) },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Word-by-word captions", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = quickTextWordByWord, onCheckedChange = { quickTextWordByWord = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addTextOverlayClip(
                            text = draftText.ifBlank { "KAIRO EDIT" },
                            presetName = chosenAnim,
                            wordByWord = quickTextWordByWord,
                        )
                        showQuickTextDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = kairoColors.kairoCyan, contentColor = Color(0xFF07090C)),
                    modifier = Modifier.testTag("confirm_quick_text_button"),
                ) { Text("Add to Timeline", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showQuickTextDialog = false }) { Text("Cancel", color = Color.White) }
            },
        )
    }

    if (showRestoreDialog) {
        var activeTab by remember { mutableIntStateOf(0) }
        var checkpointLabel by remember { mutableStateOf("Cut Checkpoint") }
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            containerColor = kairoColors.editorSurface,
            titleContentColor = Color.White,
            textContentColor = Color(0xFFD1D5DF),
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
                                color = Color(0xFF9CA3AF),
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                state.historyEntries.take(8).forEach { entry ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(kairoColors.editorPill)
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(entry.label, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("rev ${entry.document.revision} • ${entry.document.clips.size} clips", style = MaterialTheme.typography.bodySmall, color = Color(0xFF9CA3AF))
                                        }
                                        TextButton(
                                            onClick = {
                                                viewModel.restoreHistoryEntry(entry)
                                                showRestoreDialog = false
                                            },
                                        ) { Text("Jump", color = kairoColors.kairoCyan) }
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
                            Button(
                                onClick = { viewModel.saveRestorePoint(checkpointLabel) },
                                colors = ButtonDefaults.buttonColors(containerColor = kairoColors.kairoCyan, contentColor = Color(0xFF07090C)),
                            ) { Text("Save", fontWeight = FontWeight.Bold) }
                        }
                        if (restorePoints.isEmpty()) {
                            Text("No manual checkpoints saved yet.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF9CA3AF))
                        } else {
                            restorePoints.take(6).forEach { pt ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(kairoColors.editorPill)
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pt.label, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                        Text("rev ${pt.revision} • ${pt.reason}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF9CA3AF))
                                    }
                                    TextButton(onClick = {
                                        viewModel.restoreFromPoint(pt)
                                        showRestoreDialog = false
                                    }) {
                                        Text("Restore", color = kairoColors.kairoCyan)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showRestoreDialog = false }) { Text("Done", color = kairoColors.kairoCyan) } },
        )
    }

    if (showDiagnosticsDialog) {
        val report = state.portabilityReport
        AlertDialog(
            onDismissRequest = { showDiagnosticsDialog = false },
            containerColor = kairoColors.editorSurface,
            titleContentColor = Color.White,
            textContentColor = Color(0xFFD1D5DF),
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
            confirmButton = { TextButton(onClick = { showDiagnosticsDialog = false }) { Text("Close", color = kairoColors.kairoCyan) } },
        )
    }

    if (showTipsDialog) {
        AlertDialog(
            onDismissRequest = { showTipsDialog = false },
            containerColor = kairoColors.editorSurface,
            titleContentColor = Color.White,
            textContentColor = Color(0xFFD1D5DF),
            title = { Text("KAIRO Studio Quick Guide") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("1. Tap Edit, Audio, Text, Effects, or AMV Beat on the bottom rail to drill into contextual tools.", style = MaterialTheme.typography.bodySmall)
                    Text("2. Drag the white trim handles on any selected clip or tap ⋈ seams between clips for transitions.", style = MaterialTheme.typography.bodySmall)
                    Text("3. Tap the floating Kairo Orb on the lower-left timeline for instant Beat-Cut Sync, Auto Grade, and Safe Grid.", style = MaterialTheme.typography.bodySmall)
                    Text("4. Shortcuts: Space (Play), ←/→ (Frame), S (Split), Del (Delete), Ctrl+Z / Ctrl+Y (Undo/Redo).", style = MaterialTheme.typography.bodySmall, color = Color(0xFF9CA3AF))
                }
            },
            confirmButton = { TextButton(onClick = { showTipsDialog = false }) { Text("Got It", color = kairoColors.kairoCyan) } },
        )
    }

    if (showRenameDialog) {
        var newTitle by remember(state.document.title) { mutableStateOf(state.document.title) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = kairoColors.editorSurface,
            titleContentColor = Color.White,
            textContentColor = Color(0xFFD1D5DF),
            title = { Text("Project & Cover Title") },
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
                Button(
                    onClick = {
                        viewModel.renameProject(newTitle)
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = kairoColors.kairoCyan, contentColor = Color(0xFF07090C)),
                ) { Text("Save", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showRenameDialog = false }) { Text("Cancel", color = Color.White) } },
        )
    }

    renameTrackTarget?.let { (trackId, currentName) ->
        var nextName by remember(trackId) { mutableStateOf(currentName) }
        AlertDialog(
            onDismissRequest = { renameTrackTarget = null },
            containerColor = kairoColors.editorSurface,
            titleContentColor = Color.White,
            textContentColor = Color(0xFFD1D5DF),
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
                Button(
                    onClick = {
                        if (nextName.isNotBlank()) viewModel.renameTrack(trackId, nextName)
                        renameTrackTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = kairoColors.kairoCyan, contentColor = Color(0xFF07090C)),
                ) { Text("Save", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { renameTrackTarget = null }) { Text("Cancel", color = Color.White) } },
        )
    }

    customPickerRequest?.let { (initialTab, asOverlay) ->
        val mergedAssets = remember(allAssets, assets) {
            (assets + allAssets).distinctBy { it.uriString }
        }
        val singleSelectMode = relinkTargetAssetId != null || replaceSelectedAudioMode
        KairoCustomMediaPickerSheet(
            title = when {
                relinkTargetAssetId != null -> "Relink Audio Clip"
                replaceSelectedAudioMode -> "Replace Audio Track"
                asOverlay -> "Add Overlay Media"
                else -> "Add Clips & Audio"
            },
            initialTab = initialTab,
            allowMultiple = !singleSelectMode,
            libraryAssets = mergedAssets,
            artistTracks = artistTracks,
            onConfirmSelection = { result ->
                val relinkId = relinkTargetAssetId
                val pickedUri = result.uris.firstOrNull()
                    ?: result.existingAssets.firstOrNull()?.let { Uri.parse(it.uriString) }
                when {
                    relinkId != null && pickedUri != null -> {
                        onRelinkAsset(relinkId, pickedUri)
                    }
                    replaceSelectedAudioMode && pickedUri != null -> {
                        viewModel.replaceSelectedClipMedia(pickedUri)
                    }
                    else -> {
                        viewModel.insertFromCustomPicker(
                            uris = result.uris,
                            existingAssets = result.existingAssets,
                            sfxPresets = result.sfxPresets,
                            asOverlay = asOverlay,
                        )
                    }
                }
                relinkTargetAssetId = null
                replaceSelectedAudioMode = false
            },
            onDismiss = {
                customPickerRequest = null
                relinkTargetAssetId = null
                replaceSelectedAudioMode = false
            },
        )
    }

    if (showBeatHighlightSheet) {
        val livePlayheadMs by viewModel.playheadMs.collectAsStateWithLifecycle()
        CapCutBeatHighlightSheet(
            document = state.document,
            assets = assets,
            playheadMs = livePlayheadMs,
            onSeekMs = viewModel::setPlayheadMs,
            onToggleBeatAtPlayhead = { viewModel.toggleBeatAtPlayhead() },
            onDetectBeats = viewModel::detectAudioBeats,
            onClearAllBeats = viewModel::clearAllBeatMarkers,
            onAutoCutToBeats = viewModel::autoCutToBeats,
            onDismiss = { showBeatHighlightSheet = false },
        )
    }

    if (showAutoCaptionsSheet) {
        CapCutAutoCaptionsSheet(
            onGenerateCaptions = viewModel::generateBatchCaptions,
            onDismiss = { showAutoCaptionsSheet = false },
        )
    }

    if (showVoiceFxSheet) {
        val targetClip = state.primarySelectedClip
            ?: state.document.clips.firstOrNull { it.mediaType == TrackType.AUDIO || it.mediaType == TrackType.VIDEO }
        val jsonParser = remember { Json { ignoreUnknownKeys = true } }
        val clipWaveform = remember(targetClip?.mediaUri, assets) {
            val raw = targetClip?.mediaUri?.let { uri -> assets.firstOrNull { it.uriString == uri }?.waveformJson }
            if (raw != null) runCatching { jsonParser.decodeFromString<List<Float>>(raw) }.getOrNull().orEmpty() else emptyList()
        }
        CapCutVoiceAndAudioFxSheet(
            clip = targetClip,
            waveform = clipWaveform,
            onUpdateAudioMix = viewModel::updateAudioMix,
            onToggleVoiceIsolation = viewModel::toggleVoiceIsolation,
            onApplyVoiceEffect = viewModel::applyVoiceEffect,
            onNormalise = viewModel::normaliseSelectedAudio,
            onOpenBeatHighlight = { showBeatHighlightSheet = true },
            onDismiss = { showVoiceFxSheet = false },
        )
    }

    if (showRetouchSheet) {
        val visualClip = state.primarySelectedClip
            ?: state.document.clips.firstOrNull { it.mediaType == TrackType.VIDEO || it.mediaType == TrackType.IMAGE || it.mediaType == TrackType.OVERLAY }
        CapCutRetouchAndEnhanceSheet(
            clip = visualClip,
            onApplyRetouch = viewModel::applyRetouchAndEnhance,
            onToggleChromaKey = viewModel::toggleChromaKeyCutout,
            onToggleAutoCutout = viewModel::toggleAutoRemoveBackground,
            onOpenMaskEditor = { openWorkspaceInspector(StudioWorkspace.COMPOSITION) },
            onDismiss = { showRetouchSheet = false },
        )
    }

    if (showCoverMakerSheet) {
        val coverThumbPath = remember(assets) {
            assets.firstOrNull { !it.thumbnailPath.isNullOrBlank() }?.thumbnailPath
        }
        CapCutCoverMakerSheet(
            projectTitle = state.document.title,
            aspectRatio = state.document.aspectRatio,
            coverThumbPath = coverThumbPath,
            onSaveCover = viewModel::saveProjectCover,
            onDismiss = { showCoverMakerSheet = false },
        )
    }

    if (showCanvasRatioSheet) {
        CapCutCanvasAndRatioSheet(
            currentRatio = state.document.aspectRatio,
            currentStyleName = state.document.canvasStyleName,
            onSelectRatio = viewModel::setAspectRatio,
            onSelectCanvasStyle = viewModel::updateCanvasBackground,
            onDismiss = { showCanvasRatioSheet = false },
        )
    }

    if (showTeleprompterSheet) {
        CapCutTeleprompterSheet(
            voiceoverState = voiceoverState,
            onStartRecord = viewModel::startVoiceoverRecording,
            onStopRecordAndInsert = viewModel::stopVoiceoverAndInsert,
            onDismiss = { showTeleprompterSheet = false },
        )
    }

    if (showAiDirectorSheet) {
        KairoAiDirectorSheet(
            document = state.document,
            aiState = aiDirectorState,
            vaultSummary = vaultSummary,
            onOpenAiProviderConfig = { showAiTokenSheet = true },
            onAskAiDirector = viewModel::askAiDirector,
            onApplyAiPlan = viewModel::applyAiDirectorPlan,
            onApplyViralStyle = viewModel::applyOneTapViralStyle,
            onImportClipsClick = launchVisualImport,
            onClearAiState = viewModel::clearAiDirectorState,
            onDismiss = { showAiDirectorSheet = false },
        )
    }

    if (showAiTokenSheet) {
        KairoAiTokenConfigSheet(
            vaultSummary = vaultSummary,
            onSelectMode = onSwitchAiProviderMode,
            onSavePuterSession = onSavePuterSession,
            onClearPuterSession = onClearPuterSession,
            onSaveCustomAi = onSaveCustomAiConfig,
            onStatusToast = onStatusToast,
            onDismiss = { showAiTokenSheet = false },
        )
    }

    if (showTutorialSheet) {
        KairoVideoTutorialSheet(
            onTryWorkflow = { lessonId ->
                showTutorialSheet = false
                when (lessonId) {
                    "KEYFRAMES" -> openWorkspaceInspector(StudioWorkspace.MOTION)
                    "BEAT_CUTS" -> showBeatHighlightSheet = true
                    "REMOVE_BG" -> showRetouchSheet = true
                    "AI_DIRECTOR" -> showAiDirectorSheet = true
                    "REMIX_EXPORT" -> showExportSheet = true
                    else -> Unit
                }
            },
            onDismiss = { showTutorialSheet = false },
        )
    }

    if (showEffectsLibrarySheet) {
        CapCutEffectsLibrarySheet(
            selectedClip = state.primarySelectedClip,
            activeViralEffectId = state.activeViralEffectId,
            favoriteEffectIds = state.favoriteViralEffectIds,
            soloEffectId = state.document.soloEffectId,
            onApplyViralEffect = viewModel::applyViralEffectPreset,
            onToggleFavoriteEffect = viewModel::toggleFavoriteViralEffect,
            onUpdateEffectNode = viewModel::addOrUpdateEffect,
            onRemoveEffectNode = viewModel::removeEffect,
            onMoveEffectNode = viewModel::moveEffect,
            onResetEffectNode = viewModel::resetEffect,
            onToggleSoloEffect = viewModel::toggleSoloEffect,
            onToggleBypass = viewModel::toggleSelectedEffectsBypass,
            onClearAllEffects = viewModel::clearSelectedEffects,
            onDismiss = { showEffectsLibrarySheet = false },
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
    val kairoColors = LocalKairoColors.current
    val bg = when {
        !enabled -> kairoColors.editorPill.copy(alpha = 0.45f)
        highlighted -> kairoColors.kairoCyan.copy(alpha = 0.18f)
        else -> kairoColors.editorPill
    }
    val tint = when {
        !enabled -> Color(0xFF6B7280)
        highlighted -> kairoColors.kairoCyan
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
