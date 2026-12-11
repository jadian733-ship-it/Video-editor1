package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.diagnostics.DeviceCapabilitiesSnapshot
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
import com.example.ui.components.KairoCollapsibleCard
import com.example.ui.components.KairoMetricBadge
import com.example.ui.components.PaletteCommand
import com.example.ui.theme.LocalKairoColors
import com.example.ui.viewmodel.StudioViewModel

import kotlinx.serialization.json.Json

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmvStudioScreen(
    viewModel: StudioViewModel,
    allAssets: List<MediaAssetEntity> = emptyList(),
    artistTracks: List<ArtistMusicTrack> = emptyList(),
    presets: List<UserPresetEntity>,
    exportJobs: List<ExportJobEntity>,
    capabilities: DeviceCapabilitiesSnapshot,
    vaultSummary: VaultEnvSummary = VaultEnvSummary(),
    onSavePuterSession: (token: String, username: String, model: String) -> Unit = { _, _, _ -> },
    onClearPuterSession: () -> Unit = {},
    onSaveCustomAiConfig: (baseUrl: String, apiKey: String, model: String) -> Unit = { _, _, _ -> },
    onSwitchAiProviderMode: (AiProviderMode) -> Unit = {},
    densityMode: WorkspaceDensityMode = WorkspaceDensityMode.STANDARD,
    onSetDensityMode: (WorkspaceDensityMode) -> Unit = {},
    onRelinkAsset: (assetId: String, uri: Uri) -> Unit,
    onCancelExport: (String) -> Unit,
    onOpenCommandPalette: () -> Unit = {},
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
    val aiDirectorState by viewModel.aiDirectorState.collectAsStateWithLifecycle()

    var multiSelect by remember { mutableStateOf(false) }
    var bpm by remember(state.document.bpm) { mutableFloatStateOf(state.document.bpm) }
    var showBeatDeck by remember { mutableStateOf(false) }
    var showInspectorSheet by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }
    var renameTrackTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var relinkTargetAssetId by remember { mutableStateOf<String?>(null) }
    var replaceSelectedAudioMode by remember { mutableStateOf(false) }

    var customPickerRequest by remember { mutableStateOf<Pair<Int, Boolean>?>(null) }
    var showBeatHighlightSheet by remember { mutableStateOf(false) }
    var showAutoCaptionsSheet by remember { mutableStateOf(false) }
    var showVoiceFxSheet by remember { mutableStateOf(false) }
    var showCoverMakerSheet by remember { mutableStateOf(false) }
    var showAiDirectorSheet by remember { mutableStateOf(false) }
    var showEffectsLibrarySheet by remember { mutableStateOf(false) }
    var showAiTokenSheet by remember { mutableStateOf(false) }
    var showTutorialSheet by remember { mutableStateOf(false) }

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
            showCoverMakerSheet -> showCoverMakerSheet = false
            showInspectorSheet -> showInspectorSheet = false
            else -> onNavigateBack()
        }
    }

    LaunchedEffect(state.statusNotice) {
        val msg = state.statusNotice ?: return@LaunchedEffect
        onStatusToast(msg)
        viewModel.clearStatusNotice()
    }

    val multiVisualPicker = rememberLauncherForActivityResult(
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
    val replaceVisualLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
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
            multiVisualPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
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

    val cycleTrackHeight = {
        val all = TrackHeightTier.entries
        val next = all[(all.indexOf(state.trackHeightTier) + 1) % all.size]
        viewModel.setTrackHeightTier(next)
    }

    LaunchedEffect(bpm, state.primarySelectedClip?.id, state.document.loopEnabled) {
        onRegisterPaletteCommands(
            listOf(
                PaletteCommand("amv_pin_beat", "Pin Beat Marker at Playhead", "AMV • Rhythm", "B") {
                    viewModel.addBeatMarkerAtPlayhead("Drop")
                },
                PaletteCommand("amv_sync_grid", "Generate ${bpm.toInt()} BPM Beat Grid", "AMV • Rhythm", "G") {
                    viewModel.generateBpmBeatGrid(bpm)
                },
                PaletteCommand("amv_manga_flash", "Apply Manga Flash Combo", "AMV • Effects", "1") {
                    viewModel.applyAmvPreset("Manga Flash")
                },
                PaletteCommand("amv_impact_frame", "Apply Impact Frame Combo", "AMV • Effects", "2") {
                    viewModel.applyAmvPreset("Impact Frame")
                },
                PaletteCommand("amv_adj_layer", "Add Adjustment Layer at Playhead", "AMV • Effects", "Alt+L") {
                    viewModel.addAdjustmentLayerClip()
                    showInspectorSheet = true
                },
                PaletteCommand("amv_normalise", "Normalise Clip Audio (-1 dBFS)", "AMV • Audio", "Alt+N") {
                    viewModel.normaliseSelectedAudio()
                },
                PaletteCommand("amv_ai_director", "AI Auto-Director & Viral Styles", "AMV • AI Magic", "Ctrl+M") {
                    showAiDirectorSheet = true
                },
                PaletteCommand("amv_effects_library", "Open 1,000+ Viral Effects Library", "AMV • Effects", "Alt+F") {
                    showEffectsLibrarySheet = true
                },
                PaletteCommand("amv_tutorials", "Open Video Tutorials & Guide", "AMV • Help", "F1") {
                    showTutorialSheet = true
                },
                PaletteCommand("amv_export", "Jump to Export & Render Queue", "AMV • Export", "Ctrl+E") {
                    viewModel.selectWorkspace(StudioWorkspace.EXPORT)
                    showInspectorSheet = true
                },
            ),
        )
    }

    DisposableEffect(Unit) {
        onDispose { onRegisterPaletteCommands(emptyList()) }
    }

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
            .background(kairoColors.editorBg)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        // CapCut Obsidian AMV Studio Top Bar
        Surface(
            color = kairoColors.editorBg,
            border = BorderStroke(1.dp, kairoColors.editorBorder),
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
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("amv_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "AMV BEAT WORKSTATION",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${state.document.bpm.toInt()} BPM • ${state.document.markers.count { it.isBeatMarker }} beats",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    var amvModeMenuOpen by remember { mutableStateOf(false) }
                    val modeTint = when (densityMode) {
                        WorkspaceDensityMode.BEGINNER -> Color(0xFF34D399)
                        WorkspaceDensityMode.STANDARD -> Color.White
                        WorkspaceDensityMode.EXPERT -> kairoColors.kairoCyan
                    }
                    Box {
                        Surface(
                            onClick = { amvModeMenuOpen = true },
                            shape = RoundedCornerShape(8.dp),
                            color = if (densityMode == WorkspaceDensityMode.EXPERT) kairoColors.kairoCyan.copy(alpha = 0.16f) else kairoColors.editorPill,
                            border = BorderStroke(1.dp, modeTint.copy(alpha = 0.45f)),
                            modifier = Modifier.padding(end = 4.dp).testTag("amv_editing_mode_pill"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = densityMode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = modeTint,
                                )
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Switch mode", tint = modeTint, modifier = Modifier.size(14.dp))
                            }
                        }
                        DropdownMenu(expanded = amvModeMenuOpen, onDismissRequest = { amvModeMenuOpen = false }) {
                            WorkspaceDensityMode.entries.forEach { mode ->
                                val selected = mode == densityMode
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text("${mode.label} Mode", fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                                            Text(mode.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    },
                                    trailingIcon = if (selected) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null, tint = kairoColors.kairoCyan, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    onClick = {
                                        amvModeMenuOpen = false
                                        onSetDensityMode(mode)
                                    },
                                    modifier = Modifier.testTag("amv_mode_menu_item_${mode.name}"),
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { viewModel.undo() },
                        enabled = state.canUndo,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("amv_undo_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                    }
                    IconButton(
                        onClick = { viewModel.redo() },
                        enabled = state.canRedo,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("amv_redo_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
                    }
                    IconButton(
                        onClick = { showRestoreDialog = true },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("amv_history_button"),
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = "Edit history")
                    }
                    IconButton(
                        onClick = { showDiagnosticsDialog = true },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("amv_doctor_button"),
                    ) {
                        BadgedBox(
                            badge = {
                                if (doctorIssueCount > 0) {
                                    Badge(containerColor = doctorTint) { Text("$doctorIssueCount") }
                                }
                            },
                        ) {
                            Icon(Icons.Rounded.HealthAndSafety, contentDescription = "Render Doctor", tint = doctorTint)
                        }
                    }
                    IconButton(
                        onClick = { showTutorialSheet = true },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("amv_tutorials_button"),
                    ) {
                        Icon(Icons.Rounded.School, contentDescription = "Video tutorials", tint = Color(0xFFFBBF24))
                    }
                    IconButton(
                        onClick = onOpenCommandPalette,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("amv_command_palette_button"),
                    ) {
                        Icon(Icons.Rounded.Terminal, contentDescription = "Command palette")
                    }
                }
            }
        }

        // Pinned Viewport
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
            stageHeight = 176.dp,
            canUndo = state.canUndo,
            canRedo = state.canRedo,
            hasSelectedClip = state.primarySelectedClip != null,
            onUndo = { viewModel.undo() },
            onRedo = { viewModel.redo() },
            onAddKeyframeClick = { viewModel.toggleKeyframeAtPlayhead() },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )

        // Compact Toggleable Beat & Velocity Deck
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            shape = MaterialTheme.shapes.medium,
            color = kairoColors.editorSurface,
            border = BorderStroke(1.dp, kairoColors.editorBorder),
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { showAiDirectorSheet = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = kairoColors.kairoCyan,
                                contentColor = Color(0xFF07090C),
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("amv_ai_director_button"),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("AI Magic", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { showEffectsLibrarySheet = true },
                            modifier = Modifier.testTag("amv_effects_library_button"),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = kairoColors.kairoCyan, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("1,000+ FX")
                        }
                        FilterChip(
                            selected = showBeatDeck,
                            onClick = { showBeatDeck = !showBeatDeck },
                            label = { Text(if (showBeatDeck) "Hide Beat Deck" else "Beat & Anime FX") },
                            leadingIcon = { Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            modifier = Modifier.testTag("amv_toggle_beat_deck"),
                        )
                        OutlinedButton(
                            onClick = launchAudioImport,
                            modifier = Modifier.testTag("amv_import_bgm_button"),
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Song")
                        }
                        OutlinedButton(
                            onClick = { viewModel.toggleBeatAtPlayhead() },
                            modifier = Modifier.testTag("amv_pin_beat_button"),
                        ) {
                            Text("Pin Beat")
                        }
                        OutlinedButton(
                            onClick = { showBeatHighlightSheet = true },
                            modifier = Modifier.testTag("amv_beat_highlight_button"),
                        ) {
                            Text("Beat Deck")
                        }
                        OutlinedButton(
                            onClick = { showVoiceFxSheet = true },
                            modifier = Modifier.testTag("amv_voice_fx_button"),
                        ) {
                            Text("Voice FX")
                        }
                        OutlinedButton(
                            onClick = { showAutoCaptionsSheet = true },
                            modifier = Modifier.testTag("amv_captions_button"),
                        ) {
                            Text("Captions")
                        }
                    }
                }

                AnimatedVisibility(visible = showBeatDeck) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${bpm.toInt()} BPM", style = MaterialTheme.typography.labelLarge)
                            Slider(value = bpm, onValueChange = { bpm = it }, valueRange = 70f..200f, modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = { viewModel.generateBpmBeatGrid(bpm) }) { Text("Sync Grid") }
                        }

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
                            listOf("Montage", "Hero", "Bullet", "Jump Cut", "Flash In", "Flash Out").forEach { ramp ->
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
            }
        }

        // Generous Center Multi-Track Timeline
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
            multiSelectMode = multiSelect,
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
            onSelectClip = { id -> viewModel.selectClip(id, additive = multiSelect) },
            onSelectTrack = viewModel::selectTrack,
            onClearSelection = viewModel::clearSelection,
            onToggleTrackFlag = viewModel::toggleTrackFlag,
            onMoveTrack = viewModel::moveTrack,
            onAddTrack = viewModel::addTrack,
            onRenameTrack = { id, name -> renameTrackTarget = id to name },
            onTrimClip = viewModel::trimClipById,
            onToggleMultiSelect = { multiSelect = !multiSelect },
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
            onAddTextClick = { showAutoCaptionsSheet = true },
            onOpenCoverDialog = { showCoverMakerSheet = true },
            onOpenKairoOrb = { showBeatDeck = !showBeatDeck },
            onOpenTransitionForClip = { clipId ->
                viewModel.selectClip(clipId)
                viewModel.selectWorkspace(StudioWorkspace.EFFECTS)
                showInspectorSheet = true
            },
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 6.dp),
        )

        // Pinned Bottom Workstation Dock
        Surface(
            color = kairoColors.editorBg,
            border = BorderStroke(1.dp, kairoColors.editorBorder),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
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
                            onClick = {
                                viewModel.selectWorkspace(ws)
                                showInspectorSheet = true
                            },
                            label = { Text(ws.label) },
                            modifier = Modifier.testTag("amv_workspace_tab_${ws.name}"),
                        )
                    }
                }
            }
        }
    }

    if (showInspectorSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showInspectorSheet = false },
            sheetState = sheetState,
            containerColor = kairoColors.editorSurface,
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
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = kairoColors.kairoCyan, modifier = Modifier.size(18.dp))
                        Text(
                            text = state.primarySelectedClip?.title ?: "AMV Inspector",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = { showInspectorSheet = false },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("amv_close_inspector_button"),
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
                        )
                    }
                }
                HorizontalDivider(color = kairoColors.editorBorder, modifier = Modifier.padding(top = 6.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 280.dp, max = 460.dp),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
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
                }
            }
        }
    }

    if (showRestoreDialog) {
        var activeTab by remember { mutableIntStateOf(0) }
        var checkpointLabel by remember { mutableStateOf("AMV Checkpoint") }
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            containerColor = kairoColors.editorSurface,
            titleContentColor = Color.White,
            textContentColor = Color(0xFFD1D5DF),
            title = { Text("AMV History & Restore") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            label = { Text("History (${state.historyEntries.size})") },
                        )
                        FilterChip(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            label = { Text("Snapshots (${restorePoints.size})") },
                        )
                    }
                    if (activeTab == 0) {
                        if (state.historyEntries.isEmpty()) {
                            Text("Make AMV edits to record history states.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF9CA3AF))
                        } else {
                            state.historyEntries.take(8).forEach { entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(kairoColors.editorPill)
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(entry.label, style = MaterialTheme.typography.titleSmall, color = Color.White, modifier = Modifier.weight(1f))
                                    TextButton(onClick = {
                                        viewModel.restoreHistoryEntry(entry)
                                        showRestoreDialog = false
                                    }) { Text("Jump", color = kairoColors.kairoCyan) }
                                }
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = checkpointLabel,
                                onValueChange = { checkpointLabel = it },
                                label = { Text("Label") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = { viewModel.saveRestorePoint(checkpointLabel) },
                                colors = ButtonDefaults.buttonColors(containerColor = kairoColors.kairoCyan, contentColor = Color(0xFF07090C)),
                            ) { Text("Save", fontWeight = FontWeight.Bold) }
                        }
                        restorePoints.take(5).forEach { pt ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(kairoColors.editorPill)
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(pt.label, style = MaterialTheme.typography.titleSmall, color = Color.White, modifier = Modifier.weight(1f))
                                TextButton(onClick = {
                                    viewModel.restoreFromPoint(pt)
                                    showRestoreDialog = false
                                }) { Text("Restore", color = kairoColors.kairoCyan) }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showRestoreDialog = false }) { Text("Done", color = kairoColors.kairoCyan) } },
        )
    }

    if (showDiagnosticsDialog) {
        AlertDialog(
            onDismissRequest = { showDiagnosticsDialog = false },
            containerColor = kairoColors.editorSurface,
            titleContentColor = Color.White,
            textContentColor = Color(0xFFD1D5DF),
            title = { Text("AMV Render Doctor") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        RenderDoctorCard(
                            report = doctorReport,
                            missingAssets = assets.filter { it.isMissing },
                            onFixAction = { viewModel.runRenderDoctorFix(it) },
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
                relinkTargetAssetId != null -> "Relink AMV Audio"
                replaceSelectedAudioMode -> "Replace AMV Audio"
                asOverlay -> "Add AMV Overlay"
                else -> "Add AMV Clips & Audio"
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
                    "BEAT_CUTS" -> showBeatHighlightSheet = true
                    "AI_DIRECTOR" -> showAiDirectorSheet = true
                    "REMIX_EXPORT" -> {
                        viewModel.selectWorkspace(StudioWorkspace.EXPORT)
                        showInspectorSheet = true
                    }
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
