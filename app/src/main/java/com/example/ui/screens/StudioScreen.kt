package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.diagnostics.DeviceCapabilitiesSnapshot
import com.example.core.model.StudioWorkspace
import com.example.core.model.TrackType
import com.example.data.local.ExportJobEntity
import com.example.data.local.UserPresetEntity
import com.example.ui.components.KairoMetricBadge
import com.example.ui.components.KairoSectionCard
import com.example.ui.theme.LocalKairoColors
import com.example.ui.viewmodel.StudioViewModel

@Composable
fun StudioScreen(
    viewModel: StudioViewModel,
    presets: List<UserPresetEntity>,
    exportJobs: List<ExportJobEntity>,
    capabilities: DeviceCapabilitiesSnapshot,
    isExpandedWidth: Boolean,
    onRelinkAsset: (assetId: String, uri: android.net.Uri) -> Unit,
    onCancelExport: (String) -> Unit,
    onOpenCommandPalette: () -> Unit,
    onNavigateBack: () -> Unit,
    onStatusToast: (String) -> Unit,
) {
    BackHandler { onNavigateBack() }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val assets by viewModel.assets.collectAsStateWithLifecycle()
    val restorePoints by viewModel.restorePoints.collectAsStateWithLifecycle()
    val voiceoverState by viewModel.voiceoverState.collectAsStateWithLifecycle()
    val composition by viewModel.composition.collectAsStateWithLifecycle()

    var multiSelectMode by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }
    var showTipsDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var relinkTargetAssetId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.statusNotice) {
        val msg = state.statusNotice ?: return@LaunchedEffect
        onStatusToast(msg)
        viewModel.clearStatusNotice()
    }

    val visualPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val targetRelink = relinkTargetAssetId
            if (targetRelink != null) {
                onRelinkAsset(targetRelink, uri)
                relinkTargetAssetId = null
            } else {
                viewModel.importMedia(uri)
            }
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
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

    if (state.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Studio Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 8.dp, vertical = 4.dp),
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
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = state.document.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                        )
                        IconButton(
                            onClick = { showRenameDialog = true },
                            modifier = Modifier.size(28.dp).testTag("studio_rename_button"),
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Rename project", modifier = Modifier.size(14.dp))
                        }
                    }
                    Text(
                        text = "${state.document.aspectRatio.label} • rev ${state.document.revision} • Portability ${state.portabilityReport?.scorePercent ?: 100}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    Icon(Icons.Rounded.History, contentDescription = "Restore points")
                }
                IconButton(
                    onClick = { showDiagnosticsDialog = true },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_diagnostics_button"),
                ) {
                    Icon(
                        Icons.Rounded.HealthAndSafety,
                        contentDescription = "Portability diagnostics",
                        tint = if ((state.portabilityReport?.missingMediaCount ?: 0) > 0) LocalKairoColors.current.warning else MaterialTheme.colorScheme.secondary,
                    )
                }
                IconButton(
                    onClick = { showTipsDialog = true },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_tips_button"),
                ) {
                    Icon(Icons.Rounded.HelpOutline, contentDescription = "Guided Studio tips")
                }
                IconButton(
                    onClick = onOpenCommandPalette,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_command_palette_button"),
                ) {
                    Icon(Icons.Rounded.Terminal, contentDescription = "Command palette")
                }
            }
        }

        // Workspace Switcher Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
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

        if (isExpandedWidth) {
            // Canonical Tablet / Foldable Split-Pane Layout: Viewport + Timeline Left, Inspector Right
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LazyColumn(
                    modifier = Modifier.weight(1.25f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    item {
                        StudioViewport(
                            composition = composition,
                            document = state.document,
                            playheadMs = state.playheadMs,
                            isPlaying = state.isPlaying,
                            useProxyPreview = state.useProxyPreview,
                            onTogglePlay = { viewModel.setPlaying(!state.isPlaying) },
                            onPlayStateChanged = viewModel::setPlaying,
                            onSeekMs = viewModel::setPlayheadMs,
                            onToggleSideBySide = viewModel::toggleSideBySideCompare,
                            onCompareSplitChange = viewModel::setCompareSplit,
                            onToggleProxy = viewModel::toggleProxyPreview,
                            onImportVideoClick = {
                                visualPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                            },
                        )
                    }
                    item {
                        MultiTrackTimelineView(
                            document = state.document,
                            assets = assets,
                            playheadMs = state.playheadMs,
                            selectedClipIds = state.selectedClipIds,
                            selectedTrackId = state.selectedTrackId,
                            zoom = state.timelineZoom,
                            multiSelectMode = multiSelectMode,
                            onSeekMs = viewModel::setPlayheadMs,
                            onZoomChange = viewModel::setTimelineZoom,
                            onSelectClip = { id -> viewModel.selectClip(id, additive = multiSelectMode) },
                            onSelectTrack = viewModel::selectTrack,
                            onToggleTrackFlag = viewModel::toggleTrackFlag,
                            onMoveTrack = viewModel::moveTrack,
                            onAddTrack = viewModel::addTrack,
                            onToggleMultiSelect = { multiSelectMode = !multiSelectMode },
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    item {
                        StudioWorkspaceInspector(
                            state = state,
                            presets = presets,
                            exportJobs = exportJobs,
                            voiceoverState = voiceoverState,
                            capabilities = capabilities,
                            onSplit = viewModel::splitSelectedAtPlayhead,
                            onTrim = viewModel::trimSelected,
                            onSlip = viewModel::slipSelected,
                            onSlide = viewModel::slideSelected,
                            onDeleteSelected = { viewModel.deleteSelected() },
                            onDuplicate = viewModel::duplicateSelected,
                            onFreezeFrame = viewModel::insertFreezeFrameSelected,
                            onMergeNext = viewModel::mergeSelectedWithNext,
                            onSetSpeed = viewModel::setSelectedSpeed,
                            onApplySpeedRamp = viewModel::applySpeedRamp,
                            onToggleReverse = viewModel::toggleSelectedReverse,
                            onToggleSnap = viewModel::toggleSnap,
                            onToggleRipple = viewModel::toggleRippleMode,
                            onSetAspectRatio = viewModel::setAspectRatio,
                            onAddTextOverlay = viewModel::addTextOverlayClip,
                            onUpdateTextConfig = viewModel::updateSelectedTextConfig,
                            onUpdateTransform = viewModel::updateTransform,
                            onUpdateMask = viewModel::updateMask,
                            onAddOrUpdateEffect = viewModel::addOrUpdateEffect,
                            onRemoveEffect = viewModel::removeEffect,
                            onSetTransition = viewModel::setTransition,
                            onSaveEffectsPreset = viewModel::saveSelectedEffectsAsPreset,
                            onApplyUserPreset = viewModel::applyUserPreset,
                            onAddKeyframe = viewModel::addKeyframeAtPlayhead,
                            onUpdateColourGrade = viewModel::updateColourGrade,
                            onUpdateAudioMix = viewModel::updateAudioMix,
                            onGenerateBeatGrid = viewModel::generateBpmBeatGrid,
                            onAddBeatPin = { viewModel.addBeatMarkerAtPlayhead() },
                            onStartVoiceover = viewModel::startVoiceoverRecording,
                            onStopVoiceoverInsert = viewModel::stopVoiceoverAndInsert,
                            onGroupNestedSequence = viewModel::groupSelectedIntoNestedSequence,
                            onUpdateExportSettings = viewModel::updateExportSettings,
                            onStartExport = viewModel::startExport,
                            onCancelExport = onCancelExport,
                            onImportVideo = {
                                visualPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                            },
                            onImportAudio = {
                                audioPickerLauncher.launch(arrayOf("audio/*"))
                            },
                        )
                    }
                }
            }
        } else {
            // Compact Vertical Mobile Layout
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    StudioViewport(
                        composition = composition,
                        document = state.document,
                        playheadMs = state.playheadMs,
                        isPlaying = state.isPlaying,
                        useProxyPreview = state.useProxyPreview,
                        onTogglePlay = { viewModel.setPlaying(!state.isPlaying) },
                        onPlayStateChanged = viewModel::setPlaying,
                        onSeekMs = viewModel::setPlayheadMs,
                        onToggleSideBySide = viewModel::toggleSideBySideCompare,
                        onCompareSplitChange = viewModel::setCompareSplit,
                        onToggleProxy = viewModel::toggleProxyPreview,
                        onImportVideoClick = {
                            visualPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        },
                    )
                }
                item {
                    MultiTrackTimelineView(
                        document = state.document,
                        assets = assets,
                        playheadMs = state.playheadMs,
                        selectedClipIds = state.selectedClipIds,
                        selectedTrackId = state.selectedTrackId,
                        zoom = state.timelineZoom,
                        multiSelectMode = multiSelectMode,
                        onSeekMs = viewModel::setPlayheadMs,
                        onZoomChange = viewModel::setTimelineZoom,
                        onSelectClip = { id -> viewModel.selectClip(id, additive = multiSelectMode) },
                        onSelectTrack = viewModel::selectTrack,
                        onToggleTrackFlag = viewModel::toggleTrackFlag,
                        onMoveTrack = viewModel::moveTrack,
                        onAddTrack = viewModel::addTrack,
                        onToggleMultiSelect = { multiSelectMode = !multiSelectMode },
                    )
                }
                item {
                    StudioWorkspaceInspector(
                        state = state,
                        presets = presets,
                        exportJobs = exportJobs,
                        voiceoverState = voiceoverState,
                        capabilities = capabilities,
                        onSplit = viewModel::splitSelectedAtPlayhead,
                        onTrim = viewModel::trimSelected,
                        onSlip = viewModel::slipSelected,
                        onSlide = viewModel::slideSelected,
                        onDeleteSelected = { viewModel.deleteSelected() },
                        onDuplicate = viewModel::duplicateSelected,
                        onFreezeFrame = viewModel::insertFreezeFrameSelected,
                        onMergeNext = viewModel::mergeSelectedWithNext,
                        onSetSpeed = viewModel::setSelectedSpeed,
                        onApplySpeedRamp = viewModel::applySpeedRamp,
                        onToggleReverse = viewModel::toggleSelectedReverse,
                        onToggleSnap = viewModel::toggleSnap,
                        onToggleRipple = viewModel::toggleRippleMode,
                        onSetAspectRatio = viewModel::setAspectRatio,
                        onAddTextOverlay = viewModel::addTextOverlayClip,
                        onUpdateTextConfig = viewModel::updateSelectedTextConfig,
                        onUpdateTransform = viewModel::updateTransform,
                        onUpdateMask = viewModel::updateMask,
                        onAddOrUpdateEffect = viewModel::addOrUpdateEffect,
                        onRemoveEffect = viewModel::removeEffect,
                        onSetTransition = viewModel::setTransition,
                        onSaveEffectsPreset = viewModel::saveSelectedEffectsAsPreset,
                        onApplyUserPreset = viewModel::applyUserPreset,
                        onAddKeyframe = viewModel::addKeyframeAtPlayhead,
                        onUpdateColourGrade = viewModel::updateColourGrade,
                        onUpdateAudioMix = viewModel::updateAudioMix,
                        onGenerateBeatGrid = viewModel::generateBpmBeatGrid,
                        onAddBeatPin = { viewModel.addBeatMarkerAtPlayhead() },
                        onStartVoiceover = viewModel::startVoiceoverRecording,
                        onStopVoiceoverInsert = viewModel::stopVoiceoverAndInsert,
                        onGroupNestedSequence = viewModel::groupSelectedIntoNestedSequence,
                        onUpdateExportSettings = viewModel::updateExportSettings,
                        onStartExport = viewModel::startExport,
                        onCancelExport = onCancelExport,
                        onImportVideo = {
                            visualPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        },
                        onImportAudio = {
                            audioPickerLauncher.launch(arrayOf("audio/*"))
                        },
                    )
                }
            }
        }
    }

    if (showRestoreDialog) {
        var checkpointLabel by remember { mutableStateOf("Cut Checkpoint") }
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text("Timeline Restore Points") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = checkpointLabel,
                            onValueChange = { checkpointLabel = it },
                            label = { Text("Label") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(onClick = { viewModel.saveRestorePoint(checkpointLabel) }) { Text("Save") }
                    }
                    if (restorePoints.isEmpty()) {
                        Text("No checkpoints saved yet.", style = MaterialTheme.typography.bodySmall)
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
            },
            confirmButton = { TextButton(onClick = { showRestoreDialog = false }) { Text("Done") } },
        )
    }

    if (showDiagnosticsDialog) {
        val report = state.portabilityReport
        AlertDialog(
            onDismissRequest = { showDiagnosticsDialog = false },
            title = { Text("Project Health & Portability") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KairoMetricBadge("Portability Score: ${report?.scorePercent ?: 100}%")
                    Text(
                        "Assets: ${assets.size} • Missing: ${report?.missingMediaCount ?: 0} • Duplicates: ${report?.duplicateMediaCount ?: 0} • Active FX: ${report?.heavyEffectCount ?: 0}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    report?.warnings?.forEach { warn ->
                        Text("• $warn", style = MaterialTheme.typography.bodySmall, color = LocalKairoColors.current.warning)
                    }
                    assets.filter { it.isMissing }.forEach { missing ->
                        OutlinedButton(
                            onClick = {
                                relinkTargetAssetId = missing.id
                                if (missing.mediaType == TrackType.AUDIO.name) {
                                    audioPickerLauncher.launch(arrayOf("audio/*"))
                                } else {
                                    visualPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Relink '${missing.displayName}'")
                        }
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
                    Text("1. Import video/photos via Photo Picker (zero storage permission) or audio tracks from Audio / BGM.", style = MaterialTheme.typography.bodySmall)
                    Text("2. Tap any clip block to inspect Transform, OpenGL ES Effects, Motion Keyframes, Audio 5-Band EQ, Colour LUTs, and MP4 Export.", style = MaterialTheme.typography.bodySmall)
                    Text("3. Use 540p Proxy mode on lower-RAM devices and Undo/Restore Points before heavy shader stacking.", style = MaterialTheme.typography.bodySmall)
                    Text("4. Note: Media3 Composition plays sequential & multi-track audio; overlapping video crossfades render sequentially.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
}
