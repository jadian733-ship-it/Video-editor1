package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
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
fun AmvStudioScreen(
    viewModel: StudioViewModel,
    presets: List<UserPresetEntity>,
    exportJobs: List<ExportJobEntity>,
    capabilities: DeviceCapabilitiesSnapshot,
    onCancelExport: (String) -> Unit,
    onNavigateBack: () -> Unit,
    onStatusToast: (String) -> Unit,
) {
    BackHandler { onNavigateBack() }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val assets by viewModel.assets.collectAsStateWithLifecycle()
    val voiceoverState by viewModel.voiceoverState.collectAsStateWithLifecycle()
    val composition by viewModel.composition.collectAsStateWithLifecycle()

    var multiSelect by remember { mutableStateOf(false) }
    var bpm by remember(state.document.bpm) { mutableStateOf(state.document.bpm) }

    LaunchedEffect(state.statusNotice) {
        val msg = state.statusNotice ?: return@LaunchedEffect
        onStatusToast(msg)
        viewModel.clearStatusNotice()
    }

    val visualPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.importMedia(uri)
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importMedia(uri, TrackType.AUDIO)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("amv_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("AMV BEAT WORKSTATION", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${state.document.bpm.toInt()} BPM • ${state.document.markers.count { it.isBeatMarker }} beat pins",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
            KairoMetricBadge("ANIME FX", accent = MaterialTheme.colorScheme.primary, icon = Icons.Rounded.Bolt)
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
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
                        visualPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    },
                )
            }

            // AMV Beat & Quick Anime FX Bar
            item {
                KairoSectionCard(
                    title = "AMV Rhythm & Velocity Deck",
                    subtitle = "Auto beat markers extracted via MediaCodec PCM flux on audio import",
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { audioPicker.launch(arrayOf("audio/*")) },
                            modifier = Modifier.weight(1f).testTag("amv_import_bgm_button"),
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import Song & Auto-Beat")
                        }
                        OutlinedButton(
                            onClick = { viewModel.addBeatMarkerAtPlayhead("Drop") },
                            modifier = Modifier.testTag("amv_pin_beat_button"),
                        ) {
                            Text("Pin Beat")
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${bpm.toInt()} BPM", style = MaterialTheme.typography.labelLarge)
                        Slider(value = bpm, onValueChange = { bpm = it }, valueRange = 70f..200f, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { viewModel.generateBpmBeatGrid(bpm) }) { Text("Sync Grid") }
                    }

                    Text("One-Tap AMV Combos (Applies to Selected Clip)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Impact Frame", "Manga Flash", "Anime RGB Shake", "Velocity Glow").forEach { combo ->
                            Button(
                                onClick = { viewModel.applyAmvPreset(combo) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                modifier = Modifier.testTag("amv_combo_${combo.replace(" ", "_")}"),
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(combo, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }

                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("AMV Hero", "Flash Bullet", "Ramp Out").forEach { ramp ->
                            FilterChip(
                                selected = false,
                                onClick = { viewModel.applySpeedRamp(ramp) },
                                label = { Text("Velocity: $ramp") },
                                leadingIcon = { Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            )
                        }
                    }
                }
            }

            item {
                MultiTrackTimelineView(
                    document = state.document,
                    assets = assets,
                    playheadMs = state.playheadMs,
                    selectedClipIds = state.selectedClipIds,
                    selectedTrackId = state.selectedTrackId,
                    zoom = state.timelineZoom,
                    multiSelectMode = multiSelect,
                    onSeekMs = viewModel::setPlayheadMs,
                    onZoomChange = viewModel::setTimelineZoom,
                    onSelectClip = { id -> viewModel.selectClip(id, additive = multiSelect) },
                    onSelectTrack = viewModel::selectTrack,
                    onToggleTrackFlag = viewModel::toggleTrackFlag,
                    onMoveTrack = viewModel::moveTrack,
                    onAddTrack = viewModel::addTrack,
                    onToggleMultiSelect = { multiSelect = !multiSelect },
                )
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StudioWorkspace.entries.forEach { ws ->
                        FilterChip(
                            selected = state.activeWorkspace == ws,
                            onClick = { viewModel.selectWorkspace(ws) },
                            label = { Text(ws.label) },
                        )
                    }
                }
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
                        visualPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    },
                    onImportAudio = { audioPicker.launch(arrayOf("audio/*")) },
                )
            }
        }
    }
}
