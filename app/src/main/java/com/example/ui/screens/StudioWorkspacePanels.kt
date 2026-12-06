package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.diagnostics.DeviceCapabilitiesSnapshot
import com.example.core.model.AspectRatioPreset
import com.example.core.model.BlendModeType
import com.example.core.model.ColourGradeConfig
import com.example.core.model.EffectCategory
import com.example.core.model.EffectNode
import com.example.core.model.EffectType
import com.example.core.model.ExportCodec
import com.example.core.model.ExportResolution
import com.example.core.model.ExportSettings
import com.example.core.model.InterpolationMode
import com.example.core.model.KeyframeProperty
import com.example.core.model.StudioWorkspace
import com.example.core.model.TextLayerConfig
import com.example.core.model.TimelineClip
import com.example.core.model.TimelineProjectDocument
import com.example.core.model.TrackType
import com.example.core.timeline.TimelineEngine
import com.example.data.local.ExportJobEntity
import com.example.data.local.UserPresetEntity
import com.example.media.VoiceoverState
import com.example.ui.components.KairoMetricBadge
import com.example.ui.components.KairoSectionCard
import com.example.ui.theme.LocalKairoColors
import com.example.ui.viewmodel.StudioUiState

@Composable
fun StudioWorkspaceInspector(
    state: StudioUiState,
    presets: List<UserPresetEntity>,
    exportJobs: List<ExportJobEntity>,
    voiceoverState: VoiceoverState,
    capabilities: DeviceCapabilitiesSnapshot,
    onSplit: () -> Unit,
    onTrim: (Long, Long) -> Unit,
    onSlip: (Long) -> Unit,
    onSlide: (Long) -> Unit,
    onDeleteSelected: () -> Unit,
    onDuplicate: () -> Unit,
    onFreezeFrame: () -> Unit,
    onMergeNext: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onApplySpeedRamp: (String) -> Unit,
    onToggleReverse: () -> Unit,
    onToggleSnap: () -> Unit,
    onToggleRipple: () -> Unit,
    onSetAspectRatio: (AspectRatioPreset) -> Unit,
    onAddTextOverlay: (String, String, Boolean) -> Unit,
    onUpdateTextConfig: (TextLayerConfig) -> Unit,
    onUpdateTransform: (com.example.core.model.ClipTransform) -> Unit,
    onUpdateMask: (com.example.core.model.MaskConfig) -> Unit,
    onAddOrUpdateEffect: (EffectNode) -> Unit,
    onRemoveEffect: (String) -> Unit,
    onSetTransition: (String, Long) -> Unit,
    onSaveEffectsPreset: (String) -> Unit,
    onApplyUserPreset: (UserPresetEntity) -> Unit,
    onAddKeyframe: (KeyframeProperty, Float, InterpolationMode) -> Unit,
    onUpdateColourGrade: (ColourGradeConfig) -> Unit,
    onUpdateAudioMix: (com.example.core.model.AudioMixConfig) -> Unit,
    onGenerateBeatGrid: (Float) -> Unit,
    onAddBeatPin: () -> Unit,
    onStartVoiceover: () -> Unit,
    onStopVoiceoverInsert: () -> Unit,
    onGroupNestedSequence: (String) -> Unit,
    onUpdateExportSettings: (ExportSettings) -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: (String) -> Unit,
    onImportVideo: () -> Unit,
    onImportAudio: () -> Unit,
) {
    val selected = state.primarySelectedClip

    when (state.activeWorkspace) {
        StudioWorkspace.EDIT -> EditWorkspacePanel(
            document = state.document,
            selected = selected,
            selectedCount = state.selectedClipIds.size,
            onImportVideo = onImportVideo,
            onImportAudio = onImportAudio,
            onSplit = onSplit,
            onTrim = onTrim,
            onSlip = onSlip,
            onSlide = onSlide,
            onDeleteSelected = onDeleteSelected,
            onDuplicate = onDuplicate,
            onFreezeFrame = onFreezeFrame,
            onMergeNext = onMergeNext,
            onSetSpeed = onSetSpeed,
            onApplySpeedRamp = onApplySpeedRamp,
            onToggleReverse = onToggleReverse,
            onToggleSnap = onToggleSnap,
            onToggleRipple = onToggleRipple,
            onSetAspectRatio = onSetAspectRatio,
            onAddTextOverlay = onAddTextOverlay,
            onUpdateTextConfig = onUpdateTextConfig,
            onGroupNestedSequence = onGroupNestedSequence,
        )

        StudioWorkspace.COMPOSITION -> CompositionWorkspacePanel(
            selected = selected,
            onUpdateTransform = onUpdateTransform,
            onUpdateMask = onUpdateMask,
        )

        StudioWorkspace.EFFECTS -> EffectsWorkspacePanel(
            selected = selected,
            presets = presets,
            onAddOrUpdateEffect = onAddOrUpdateEffect,
            onRemoveEffect = onRemoveEffect,
            onSetTransition = onSetTransition,
            onSaveEffectsPreset = onSaveEffectsPreset,
            onApplyUserPreset = onApplyUserPreset,
        )

        StudioWorkspace.MOTION -> MotionWorkspacePanel(
            selected = selected,
            playheadMs = state.playheadMs,
            onAddKeyframe = onAddKeyframe,
        )

        StudioWorkspace.AUDIO -> AudioWorkspacePanel(
            document = state.document,
            selected = selected,
            voiceoverState = voiceoverState,
            onUpdateAudioMix = onUpdateAudioMix,
            onGenerateBeatGrid = onGenerateBeatGrid,
            onAddBeatPin = onAddBeatPin,
            onStartVoiceover = onStartVoiceover,
            onStopVoiceoverInsert = onStopVoiceoverInsert,
        )

        StudioWorkspace.COLOUR -> ColourWorkspacePanel(
            selected = selected,
            onUpdateColourGrade = onUpdateColourGrade,
        )

        StudioWorkspace.EXPORT -> ExportWorkspacePanel(
            document = state.document,
            settings = state.exportSettings,
            exportJobs = exportJobs,
            capabilities = capabilities,
            onUpdateSettings = onUpdateExportSettings,
            onStartExport = onStartExport,
            onCancelExport = onCancelExport,
        )
    }
}

@Composable
private fun NoClipSelectedHint(workspaceName: String) {
    KairoSectionCard(
        title = "$workspaceName Inspector",
        subtitle = "Select or import a clip on the timeline to edit its parameters.",
    ) {
        Text(
            "Tap any clip block in the multi-track timeline above, or import video/photo/audio media.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun EditWorkspacePanel(
    document: TimelineProjectDocument,
    selected: TimelineClip?,
    selectedCount: Int,
    onImportVideo: () -> Unit,
    onImportAudio: () -> Unit,
    onSplit: () -> Unit,
    onTrim: (Long, Long) -> Unit,
    onSlip: (Long) -> Unit,
    onSlide: (Long) -> Unit,
    onDeleteSelected: () -> Unit,
    onDuplicate: () -> Unit,
    onFreezeFrame: () -> Unit,
    onMergeNext: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onApplySpeedRamp: (String) -> Unit,
    onToggleReverse: () -> Unit,
    onToggleSnap: () -> Unit,
    onToggleRipple: () -> Unit,
    onSetAspectRatio: (AspectRatioPreset) -> Unit,
    onAddTextOverlay: (String, String, Boolean) -> Unit,
    onUpdateTextConfig: (TextLayerConfig) -> Unit,
    onGroupNestedSequence: (String) -> Unit,
) {
    var titleInput by remember { mutableStateOf("KAIRO AMV") }
    var textAnim by remember { mutableStateOf("Slide Up") }
    var wordCaptions by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KairoSectionCard(title = "Media & Canvas Controls", subtitle = "Aspect ${document.aspectRatio.label} • ${document.targetWidth}×${document.targetHeight}") {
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = document.snapEnabled, onClick = onToggleSnap, label = { Text("Magnet Snap") })
                FilterChip(selected = document.rippleModeEnabled, onClick = onToggleRipple, label = { Text("Ripple Mode") })
                if (selectedCount >= 2) {
                    FilterChip(
                        selected = false,
                        onClick = { onGroupNestedSequence("Nested Comp") },
                        label = { Text("Nest ($selectedCount)") },
                    )
                }
            }
        }

        if (selected == null) {
            NoClipSelectedHint("Edit")
        } else {
            KairoSectionCard(
                title = "Clip Cut & Timing: ${selected.title}",
                subtitle = "Dur ${selected.durationMs}ms • TrimStart ${selected.sourceTrimStartMs}ms • Speed ${selected.speed}x",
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
                    OutlinedButton(onClick = onFreezeFrame, modifier = Modifier.testTag("freeze_frame_button")) {
                        Text("Freeze Frame")
                    }
                    OutlinedButton(onClick = onMergeNext) { Text("Merge Next") }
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

                // Precision Trim / Slip / Slide nudge
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { onTrim(250L, 0L) }) { Text("In +250ms") }
                    TextButton(onClick = { onTrim(0L, -250L) }) { Text("Out -250ms") }
                    TextButton(onClick = { onTrim(0L, 250L) }) { Text("Out +250ms") }
                    TextButton(onClick = { onSlip(200L) }) { Text("Slip +200ms") }
                    TextButton(onClick = { onSlide(-250L) }) { Text("Slide -250ms") }
                    TextButton(onClick = { onSlide(250L) }) { Text("Slide +250ms") }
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
        }

        // Kinetic Typography & Captions
        KairoSectionCard(title = "Text, Titles & Kinetic Captions", subtitle = "Rendered into OpenGL ES OverlayEffect") {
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
                    Text("Word-by-Word Captions", style = MaterialTheme.typography.bodySmall)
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

@Composable
private fun CompositionWorkspacePanel(
    selected: TimelineClip?,
    onUpdateTransform: (com.example.core.model.ClipTransform) -> Unit,
    onUpdateMask: (com.example.core.model.MaskConfig) -> Unit,
) {
    if (selected == null) {
        NoClipSelectedHint("Composition")
        return
    }
    val tr = selected.transform
    val mask = selected.mask

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KairoSectionCard(title = "Transform, Crop & Blend", subtitle = selected.title) {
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

        KairoSectionCard(title = "Vector Mask & Planar Tracking", subtitle = "Executed on GPU fragment shader") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Enable Masking", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = mask.enabled, onCheckedChange = { onUpdateMask(mask.copy(enabled = it)) })
            }
            if (mask.enabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("RECTANGLE", "ELLIPSE", "POLYGON").forEach { shape ->
                        FilterChip(
                            selected = mask.shape == shape,
                            onClick = { onUpdateMask(mask.copy(shape = shape)) },
                            label = { Text(shape) },
                        )
                    }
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

@Composable
private fun EffectsWorkspacePanel(
    selected: TimelineClip?,
    presets: List<UserPresetEntity>,
    onAddOrUpdateEffect: (EffectNode) -> Unit,
    onRemoveEffect: (String) -> Unit,
    onSetTransition: (String, Long) -> Unit,
    onSaveEffectsPreset: (String) -> Unit,
    onApplyUserPreset: (UserPresetEntity) -> Unit,
) {
    if (selected == null) {
        NoClipSelectedHint("Effects")
        return
    }
    var selectedCategory by remember { mutableStateOf(EffectCategory.GLOW_LIGHT) }
    var presetName by remember { mutableStateOf("AMV Glow Stack") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KairoSectionCard(
            title = "Active Shader Stack (${selected.effects.size})",
            subtitle = "Real OpenGL ES GLSL shaders attached to ${selected.title}",
        ) {
            if (selected.effects.isEmpty()) {
                Text("No effects attached yet. Add a shader node below.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                selected.effects.forEach { fx ->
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
                            Text("${fx.type.displayName} (${(fx.intensity * 100).toInt()}%)", style = MaterialTheme.typography.titleSmall)
                            Row(verticalAlignment = Alignment.CenterVertically) {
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
                        Text("Save Stack")
                    }
                }
            }
        }

        KairoSectionCard(title = "Add Shader Node & Transitions", subtitle = "Media3 GlEffect pipeline") {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EffectCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) },
                    )
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EffectType.entries.filter { it.category == selectedCategory }.forEach { fxType ->
                    OutlinedButton(
                        onClick = { onAddOrUpdateEffect(EffectNode(type = fxType, intensity = fxType.defaultIntensity)) },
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

            if (presets.isNotEmpty()) {
                Text("Apply Saved Preset / LUT", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { preset ->
                        FilterChip(selected = false, onClick = { onApplyUserPreset(preset) }, label = { Text(preset.name) })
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
    onAddKeyframe: (KeyframeProperty, Float, InterpolationMode) -> Unit,
) {
    if (selected == null) {
        NoClipSelectedHint("Motion")
        return
    }
    var activeProp by remember { mutableStateOf(KeyframeProperty.SCALE) }
    var interp by remember { mutableStateOf(InterpolationMode.BEZIER) }
    var keyVal by remember { mutableStateOf(1.25f) }
    val propPoints = remember(selected.keyframes, activeProp) {
        selected.keyframes.filter { it.property == activeProp }.sortedBy { it.timeOffsetMs }
    }

    KairoSectionCard(
        title = "Keyframe & Bezier Motion Graph",
        subtitle = "${selected.keyframes.size} keyframe(s) on ${selected.title}",
    ) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            KeyframeProperty.entries.forEach { prop ->
                FilterChip(
                    selected = activeProp == prop,
                    onClick = { activeProp = prop },
                    label = { Text(prop.label) },
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            InterpolationMode.entries.forEach { mode ->
                FilterChip(selected = interp == mode, onClick = { interp = mode }, label = { Text(mode.label) })
            }
        }
        Text("Value at Playhead: ${String.format("%.2f", keyVal)} ${activeProp.unit}", style = MaterialTheme.typography.labelLarge)
        Slider(
            value = keyVal,
            onValueChange = { keyVal = it },
            valueRange = when (activeProp) {
                KeyframeProperty.ROTATION -> -180f..180f
                KeyframeProperty.SCALE -> 0.3f..3.0f
                else -> -1f..1.5f
            },
        )
        Button(
            onClick = { onAddKeyframe(activeProp, keyVal, interp) },
            modifier = Modifier.fillMaxWidth().testTag("add_keyframe_button"),
        ) {
            Text("◆ Set Keyframe at Playhead (${(playheadMs - selected.startTimeMs).coerceAtLeast(0L)}ms)")
        }

        // Bezier Curve Visualizer Canvas
        val curveColor = MaterialTheme.colorScheme.secondary
        val dotColor = MaterialTheme.colorScheme.primary
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .clip(MaterialTheme.shapes.small)
                .background(Color(0xFF12141A))
                .padding(8.dp),
        ) {
            val dur = selected.durationMs.coerceAtLeast(1L).toFloat()
            val path = Path()
            val steps = 40
            for (i in 0..steps) {
                val frac = i / steps.toFloat()
                val tMs = (frac * dur).toLong()
                val evaluated = TimelineEngine.evaluateKeyframeValue(selected.keyframes, activeProp, tMs, 1f)
                val normY = (1f - ((evaluated + 1f) / 4f).coerceIn(0.05f, 0.95f)) * size.height
                val x = frac * size.width
                if (i == 0) path.moveTo(x, normY) else path.lineTo(x, normY)
            }
            drawPath(path, color = curveColor, style = Stroke(width = 4f))
            propPoints.forEach { pt ->
                val x = (pt.timeOffsetMs / dur).coerceIn(0f, 1f) * size.width
                val y = (1f - ((pt.value + 1f) / 4f).coerceIn(0.05f, 0.95f)) * size.height
                drawCircle(color = dotColor, radius = 8f, center = Offset(x, y))
            }
        }
    }
}

@Composable
private fun AudioWorkspacePanel(
    document: TimelineProjectDocument,
    selected: TimelineClip?,
    voiceoverState: VoiceoverState,
    onUpdateAudioMix: (com.example.core.model.AudioMixConfig) -> Unit,
    onGenerateBeatGrid: (Float) -> Unit,
    onAddBeatPin: () -> Unit,
    onStartVoiceover: () -> Unit,
    onStopVoiceoverInsert: () -> Unit,
) {
    val context = LocalContext.current
    var micDeniedMessage by remember { mutableStateOf<String?>(null) }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micDeniedMessage = null
            onStartVoiceover()
        } else {
            micDeniedMessage = "Microphone permission denied. Enable RECORD_AUDIO in system settings to capture voiceover."
        }
    }
    var bpm by remember(document.bpm) { mutableStateOf(document.bpm) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KairoSectionCard(title = "Voiceover Studio (AudioRecord PCM -> WAV)", subtitle = "Hardware mic capture with live level meter") {
            LinearProgressIndicator(
                progress = { voiceoverState.levelNormalized.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            )
            micDeniedMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = LocalKairoColors.current.warning) }
            voiceoverState.errorMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = LocalKairoColors.current.error) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!voiceoverState.isRecording) {
                    Button(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (granted) onStartVoiceover() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        modifier = Modifier.weight(1f).testTag("start_voiceover_button"),
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Record Voiceover")
                    }
                } else {
                    Button(
                        onClick = onStopVoiceoverInsert,
                        colors = ButtonDefaults.buttonColors(containerColor = LocalKairoColors.current.error),
                        modifier = Modifier.weight(1f).testTag("stop_voiceover_button"),
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Stop & Insert (${voiceoverState.elapsedMs / 1000}s)")
                    }
                }
            }
        }

        KairoSectionCard(title = "Beat Grid & Rhythm Sync", subtitle = "${document.markers.count { it.isBeatMarker }} beat markers") {
            Text("Project Tempo: ${bpm.toInt()} BPM", style = MaterialTheme.typography.labelLarge)
            Slider(value = bpm, onValueChange = { bpm = it }, valueRange = 60f..200f)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onGenerateBeatGrid(bpm) }, modifier = Modifier.weight(1f).testTag("generate_beat_grid_button")) {
                    Text("Generate Beat Grid")
                }
                OutlinedButton(onClick = onAddBeatPin, modifier = Modifier.weight(1f).testTag("pin_beat_at_playhead_button")) {
                    Text("Pin Beat Here")
                }
            }
        }

        if (selected != null) {
            val mix = selected.audioMix
            KairoSectionCard(title = "5-Band DSP EQ & Gain: ${selected.title}", subtitle = "Processed via KairoDspAudioProcessor") {
                Text("Gain ${(mix.volume * 100).toInt()}% • Fade In ${mix.fadeInMs}ms / Out ${mix.fadeOutMs}ms", style = MaterialTheme.typography.labelLarge)
                Slider(value = mix.volume, onValueChange = { onUpdateAudioMix(mix.copy(volume = it)) }, valueRange = 0f..2f)
                Text("60Hz (${mix.eq60HzDb.toInt()}dB) • 1kHz (${mix.eq1kHzDb.toInt()}dB) • 12kHz (${mix.eq12kHzDb.toInt()}dB)", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Slider(value = mix.eq60HzDb, onValueChange = { onUpdateAudioMix(mix.copy(eq60HzDb = it)) }, valueRange = -12f..12f, modifier = Modifier.weight(1f))
                    Slider(value = mix.eq1kHzDb, onValueChange = { onUpdateAudioMix(mix.copy(eq1kHzDb = it)) }, valueRange = -12f..12f, modifier = Modifier.weight(1f))
                    Slider(value = mix.eq12kHzDb, onValueChange = { onUpdateAudioMix(mix.copy(eq12kHzDb = it)) }, valueRange = -12f..12f, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mix.duckingTargetTrackId != null,
                        onClick = {
                            onUpdateAudioMix(mix.copy(duckingTargetTrackId = if (mix.duckingTargetTrackId == null) "track_a1" else null))
                        },
                        label = { Text("Auto-Duck BGM") },
                    )
                    FilterChip(
                        selected = mix.noiseGateThreshold > 0.05f,
                        onClick = {
                            onUpdateAudioMix(mix.copy(noiseGateThreshold = if (mix.noiseGateThreshold > 0.05f) 0.01f else 0.08f))
                        },
                        label = { Text("Noise Gate") },
                    )
                }
            }
        }
    }
}

@Composable
private fun ColourWorkspacePanel(
    selected: TimelineClip?,
    onUpdateColourGrade: (ColourGradeConfig) -> Unit,
) {
    if (selected == null) {
        NoClipSelectedHint("Colour")
        return
    }
    val g = selected.colourGrade
    KairoSectionCard(title = "Colour Grading & LUTs", subtitle = "OpenGL ES Matrix & Curve • Active LUT: ${g.lutName}") {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "None" to ColourGradeConfig(lutName = "None"),
                "Icy Graphite" to ColourGradeConfig(contrast = 1.18f, saturation = 0.88f, temperature = -0.35f, lutName = "Icy Graphite"),
                "Cyber Neon" to ColourGradeConfig(contrast = 1.25f, saturation = 1.4f, tint = 0.3f, vibrance = 0.4f, lutName = "Cyber Neon"),
                "Golden Film" to ColourGradeConfig(contrast = 1.12f, temperature = 0.38f, shadows = -0.1f, lutName = "Golden Film"),
                "Monochrome Ink" to ColourGradeConfig(contrast = 1.35f, saturation = 0.0f, lutName = "Monochrome Ink"),
            ).forEach { (name, preset) ->
                FilterChip(
                    selected = g.lutName == name,
                    onClick = { onUpdateColourGrade(preset) },
                    label = { Text(name) },
                )
            }
        }
        Text("Exposure (${String.format("%.2f", g.exposure)})", style = MaterialTheme.typography.labelLarge)
        Slider(value = g.exposure, onValueChange = { onUpdateColourGrade(g.copy(exposure = it)) }, valueRange = -1f..1f)
        Text("Contrast (${String.format("%.2f", g.contrast)})", style = MaterialTheme.typography.labelLarge)
        Slider(value = g.contrast, onValueChange = { onUpdateColourGrade(g.copy(contrast = it)) }, valueRange = 0.5f..1.8f)
        Text("Saturation (${String.format("%.2f", g.saturation)})", style = MaterialTheme.typography.labelLarge)
        Slider(value = g.saturation, onValueChange = { onUpdateColourGrade(g.copy(saturation = it)) }, valueRange = 0f..2f)
        Text("Temperature (${String.format("%.2f", g.temperature)})", style = MaterialTheme.typography.labelLarge)
        Slider(value = g.temperature, onValueChange = { onUpdateColourGrade(g.copy(temperature = it)) }, valueRange = -1f..1f)
    }
}

@Composable
private fun ExportWorkspacePanel(
    document: TimelineProjectDocument,
    settings: ExportSettings,
    exportJobs: List<ExportJobEntity>,
    capabilities: DeviceCapabilitiesSnapshot,
    onUpdateSettings: (ExportSettings) -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: (String) -> Unit,
) {
    val estMb = (((document.totalDurationMs / 1000.0) * settings.bitrateMbps) / 8.0).toLong().coerceAtLeast(2L)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KairoSectionCard(
            title = "Media3 Transformer Export",
            subtitle = "Est. ~${estMb} MB • Free Disk ${capabilities.freeStorageMb} MB",
        ) {
            Text("Resolution", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ExportResolution.entries.forEach { res ->
                    FilterChip(
                        selected = settings.resolution == res,
                        onClick = { onUpdateSettings(settings.copy(resolution = res)) },
                        label = { Text(res.label) },
                    )
                }
            }
            Text("Codec & Frame Rate", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ExportCodec.entries.forEach { codec ->
                    FilterChip(
                        selected = settings.codec == codec,
                        onClick = { onUpdateSettings(settings.copy(codec = codec)) },
                        label = { Text(codec.label) },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(24, 30, 60).forEach { fps ->
                    FilterChip(
                        selected = settings.fps == fps,
                        onClick = { onUpdateSettings(settings.copy(fps = fps)) },
                        label = { Text("${fps}fps") },
                    )
                }
            }
            Text("Bitrate: ${settings.bitrateMbps.toInt()} Mbps", style = MaterialTheme.typography.labelLarge)
            Slider(
                value = settings.bitrateMbps,
                onValueChange = { onUpdateSettings(settings.copy(bitrateMbps = it)) },
                valueRange = 4f..35f,
            )
            Button(
                onClick = onStartExport,
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("start_export_button"),
            ) {
                Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Render & Save MP4 to Movies/KAIRO")
            }
        }

        if (exportJobs.isNotEmpty()) {
            KairoSectionCard(title = "Export Queue", subtitle = "${exportJobs.size} job(s)") {
                exportJobs.take(5).forEach { job ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${job.projectTitle} (${job.resolutionLabel})", style = MaterialTheme.typography.titleSmall)
                            if (job.status == "RUNNING" || job.status == "QUEUED") {
                                TextButton(onClick = { onCancelExport(job.id) }) { Text("Cancel") }
                            } else {
                                KairoMetricBadge(
                                    label = if (job.validatedPlayable) "VERIFIED MP4" else job.status,
                                    accent = if (job.status == "COMPLETED") LocalKairoColors.current.success else LocalKairoColors.current.warning,
                                )
                            }
                        }
                        if (job.status == "RUNNING") {
                            LinearProgressIndicator(progress = { (job.progressPercent / 100f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                        }
                        job.errorMessage?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = LocalKairoColors.current.error)
                        }
                    }
                }
            }
        }
    }
}
