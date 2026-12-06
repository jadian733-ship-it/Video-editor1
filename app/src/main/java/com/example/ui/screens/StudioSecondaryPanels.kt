package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.diagnostics.DeviceCapabilitiesSnapshot
import com.example.core.model.AudioMixConfig
import com.example.core.model.ColourGradeConfig
import com.example.core.model.ExportCodec
import com.example.core.model.ExportResolution
import com.example.core.model.ExportSettings
import com.example.core.model.RenderDoctorReport
import com.example.core.model.RenderDoctorSeverity
import com.example.core.model.TimelineClip
import com.example.core.model.TimelineProjectDocument
import com.example.core.model.WorkspaceDensityMode
import com.example.data.local.ExportJobEntity
import com.example.data.local.MediaAssetEntity
import com.example.media.AudioAnalysisHelper
import com.example.media.SfxPreset
import com.example.media.VoiceoverState
import com.example.ui.components.KairoCollapsibleCard
import com.example.ui.components.KairoMetricBadge
import com.example.ui.theme.LocalKairoColors
import kotlinx.serialization.json.Json

@Composable
internal fun AudioWorkspacePanel(
    document: TimelineProjectDocument,
    assets: List<MediaAssetEntity>,
    selected: TimelineClip?,
    playheadMs: Long,
    voiceoverState: VoiceoverState,
    densityMode: WorkspaceDensityMode,
    searchQuery: String,
    onUpdateAudioMix: (AudioMixConfig) -> Unit,
    onResetAudioMix: () -> Unit,
    onNormaliseSelectedAudio: () -> Unit,
    onGenerateBeatGrid: (Float) -> Unit,
    onAddBeatPin: () -> Unit,
    onStartVoiceover: () -> Unit,
    onStopVoiceoverInsert: () -> Unit,
    onSynthesizeSfx: (SfxPreset) -> Unit,
) {
    val context = LocalContext.current
    val json = remember { Json { ignoreUnknownKeys = true } }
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
        if (selected != null && matchesSection(searchQuery, "mix", "eq", "loudness", "peak", "lufs", "normalise", "delay", "reverb", "limiter", "volume", "fade")) {
            val mix = selected.audioMix
            val clipWaveform = remember(selected.mediaUri, assets) {
                val raw = selected.mediaUri?.let { uri -> assets.firstOrNull { it.uriString == uri }?.waveformJson }
                if (raw != null) runCatching { json.decodeFromString<List<Float>>(raw) }.getOrNull().orEmpty() else emptyList()
            }
            val meter = remember(clipWaveform, mix) {
                AudioAnalysisHelper.estimatePeakAndLufs(clipWaveform, mix)
            }

            KairoCollapsibleCard(
                title = "DSP Mix, Loudness & FX: ${selected.title}",
                subtitle = "Peak ${String.format("%.1f", meter.peakDbfs)} dBFS • Est. ${String.format("%.1f", meter.approxLufs)} LUFS",
                initiallyExpanded = true,
                onReset = onResetAudioMix,
            ) {
                // Loudness & Peak Meter + Normalise Action
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF10141E))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            KairoMetricBadge(
                                label = "${String.format("%.1f", meter.peakDbfs)} dBFS",
                                accent = if (meter.isClippingRisk) LocalKairoColors.current.error else MaterialTheme.colorScheme.secondary,
                            )
                            KairoMetricBadge("${String.format("%.1f", meter.approxLufs)} LUFS")
                            if (meter.isClippingRisk) {
                                KairoMetricBadge("CLIP RISK", accent = LocalKairoColors.current.warning, icon = Icons.Rounded.Warning)
                            }
                        }
                        LinearProgressIndicator(
                            progress = { meter.peakLinear.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            color = if (meter.isClippingRisk) LocalKairoColors.current.error else MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onNormaliseSelectedAudio,
                        modifier = Modifier.testTag("normalise_audio_button"),
                    ) {
                        Text("Normalise")
                    }
                }

                if (clipWaveform.isNotEmpty()) {
                    val progressFrac = ((playheadMs - selected.startTimeMs).toFloat() / selected.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(Color(0xFF0E121B))
                            .padding(6.dp),
                    ) {
                        val step = size.width / clipWaveform.size.coerceAtLeast(1)
                        val midY = size.height / 2f
                        clipWaveform.forEachIndexed { idx, amp ->
                            val x = idx * step
                            val played = (idx.toFloat() / clipWaveform.size) <= progressFrac
                            val halfH = midY * (amp * mix.volume).coerceIn(0.08f, 1f)
                            drawRect(
                                brush = if (played) {
                                    Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF8B5CF6)))
                                } else {
                                    Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF1E293B)))
                                },
                                topLeft = Offset(x, midY - halfH),
                                size = Size((step * 0.65f).coerceAtLeast(2f), halfH * 2f),
                            )
                        }
                    }
                }

                Text("Gain ${(mix.volume * 100).toInt()}% • Pan ${String.format("%.2f", mix.pan)}", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Slider(value = mix.volume, onValueChange = { onUpdateAudioMix(mix.copy(volume = it)) }, valueRange = 0f..2f, modifier = Modifier.weight(1f))
                    Slider(value = mix.pan, onValueChange = { onUpdateAudioMix(mix.copy(pan = it)) }, valueRange = -1f..1f, modifier = Modifier.weight(1f))
                }
                Text("Fade In ${mix.fadeInMs}ms / Fade Out ${mix.fadeOutMs}ms", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Slider(
                        value = mix.fadeInMs.toFloat(),
                        onValueChange = { onUpdateAudioMix(mix.copy(fadeInMs = it.toLong())) },
                        valueRange = 0f..2000f,
                        modifier = Modifier.weight(1f),
                    )
                    Slider(
                        value = mix.fadeOutMs.toFloat(),
                        onValueChange = { onUpdateAudioMix(mix.copy(fadeOutMs = it.toLong())) },
                        valueRange = 0f..2000f,
                        modifier = Modifier.weight(1f),
                    )
                }

                Text("Delay ${(mix.delayMix * 100).toInt()}% • Room Reverb ${(mix.reverbMix * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Slider(
                        value = mix.delayMix,
                        onValueChange = { onUpdateAudioMix(mix.copy(delayMix = it)) },
                        valueRange = 0f..0.7f,
                        modifier = Modifier.weight(1f),
                    )
                    Slider(
                        value = mix.reverbMix,
                        onValueChange = { onUpdateAudioMix(mix.copy(reverbMix = it)) },
                        valueRange = 0f..0.7f,
                        modifier = Modifier.weight(1f),
                    )
                }

                Text("60Hz (${mix.eq60HzDb.toInt()}dB) • 1kHz (${mix.eq1kHzDb.toInt()}dB) • 12kHz (${mix.eq12kHzDb.toInt()}dB)", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Slider(value = mix.eq60HzDb, onValueChange = { onUpdateAudioMix(mix.copy(eq60HzDb = it)) }, valueRange = -12f..12f, modifier = Modifier.weight(1f))
                    Slider(value = mix.eq1kHzDb, onValueChange = { onUpdateAudioMix(mix.copy(eq1kHzDb = it)) }, valueRange = -12f..12f, modifier = Modifier.weight(1f))
                    Slider(value = mix.eq12kHzDb, onValueChange = { onUpdateAudioMix(mix.copy(eq12kHzDb = it)) }, valueRange = -12f..12f, modifier = Modifier.weight(1f))
                }
                if (densityMode == WorkspaceDensityMode.EXPERT) {
                    Text("250Hz (${mix.eq250HzDb.toInt()}dB) • 4kHz (${mix.eq4kHzDb.toInt()}dB)", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Slider(value = mix.eq250HzDb, onValueChange = { onUpdateAudioMix(mix.copy(eq250HzDb = it)) }, valueRange = -12f..12f, modifier = Modifier.weight(1f))
                        Slider(value = mix.eq4kHzDb, onValueChange = { onUpdateAudioMix(mix.copy(eq4kHzDb = it)) }, valueRange = -12f..12f, modifier = Modifier.weight(1f))
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mix.limiterEnabled,
                        onClick = { onUpdateAudioMix(mix.copy(limiterEnabled = !mix.limiterEnabled)) },
                        label = { Text("Soft Limiter") },
                    )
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

        if (matchesSection(searchQuery, "voiceover", "mic", "record")) {
            KairoCollapsibleCard(
                title = "Voiceover Studio (AudioRecord PCM -> WAV)",
                subtitle = "Hardware mic capture with live level meter",
                initiallyExpanded = false,
            ) {
                LinearProgressIndicator(
                    progress = { voiceoverState.levelNormalized.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                )
                micDeniedMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = LocalKairoColors.current.warning) }
                voiceoverState.errorMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = LocalKairoColors.current.error) }
                if (!voiceoverState.isRecording) {
                    Button(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (granted) onStartVoiceover() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("start_voiceover_button"),
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Record Voiceover")
                    }
                } else {
                    Button(
                        onClick = onStopVoiceoverInsert,
                        colors = ButtonDefaults.buttonColors(containerColor = LocalKairoColors.current.error),
                        modifier = Modifier.fillMaxWidth().testTag("stop_voiceover_button"),
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Stop & Insert (${voiceoverState.elapsedMs / 1000}s)")
                    }
                }
            }
        }

        if (matchesSection(searchQuery, "sfx", "synth", "pcm", "riser", "hit", "glitch")) {
            KairoCollapsibleCard(
                title = "SFX Synthesizer (16-bit PCM WAV)",
                subtitle = "Synthesize real drops, risers & glitches at playhead",
                initiallyExpanded = false,
            ) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SfxPreset.entries.forEach { preset ->
                        OutlinedButton(
                            onClick = { onSynthesizeSfx(preset) },
                            modifier = Modifier.testTag("sfx_preset_${preset.name}"),
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${preset.displayName} (${preset.badge})")
                        }
                    }
                }
            }
        }

        if (matchesSection(searchQuery, "beat", "bpm", "tempo", "rhythm", "grid")) {
            KairoCollapsibleCard(
                title = "Beat Grid & Rhythm Sync",
                subtitle = "${document.markers.count { it.isBeatMarker }} beat markers",
                initiallyExpanded = false,
            ) {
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
        }
    }
}

@Composable
internal fun ColourWorkspacePanel(
    selected: TimelineClip?,
    densityMode: WorkspaceDensityMode,
    onUpdateColourGrade: (ColourGradeConfig) -> Unit,
    onResetColourGrade: () -> Unit,
) {
    if (selected == null) {
        NoClipSelectedHint("Colour")
        return
    }
    val g = selected.colourGrade
    KairoCollapsibleCard(
        title = "Colour Grading & LUTs",
        subtitle = "Active LUT: ${g.lutName} • OpenGL ES Matrix",
        initiallyExpanded = true,
        onReset = onResetColourGrade,
    ) {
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
        if (densityMode != WorkspaceDensityMode.BEGINNER) {
            Text("Tint (${String.format("%.2f", g.tint)}) • Vibrance (${String.format("%.2f", g.vibrance)})", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Slider(value = g.tint, onValueChange = { onUpdateColourGrade(g.copy(tint = it)) }, valueRange = -1f..1f, modifier = Modifier.weight(1f))
                Slider(value = g.vibrance, onValueChange = { onUpdateColourGrade(g.copy(vibrance = it)) }, valueRange = -1f..1f, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun ExportWorkspacePanel(
    document: TimelineProjectDocument,
    assets: List<MediaAssetEntity>,
    settings: ExportSettings,
    exportJobs: List<ExportJobEntity>,
    capabilities: DeviceCapabilitiesSnapshot,
    renderDoctorReport: RenderDoctorReport?,
    onUpdateSettings: (ExportSettings) -> Unit,
    onRunRenderDoctorFix: (String) -> Unit,
    onRelinkAssetClick: (MediaAssetEntity) -> Unit,
    onImportVideo: () -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: (String) -> Unit,
) {
    val estMb = renderDoctorReport?.estimatedSizeMb
        ?: (((document.totalDurationMs / 1000.0) * settings.bitrateMbps) / 8.0).toLong().coerceAtLeast(2L)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Render Doctor Pre-Export Flight Check Card
        if (renderDoctorReport != null) {
            RenderDoctorCard(
                report = renderDoctorReport,
                missingAssets = assets.filter { it.isMissing },
                onFixAction = onRunRenderDoctorFix,
                onRelinkAssetClick = onRelinkAssetClick,
                onImportVideo = onImportVideo,
            )
        }

        KairoCollapsibleCard(
            title = "Media3 Transformer Export",
            subtitle = "Est. ~${estMb} MB • Free Disk ${capabilities.freeStorageMb} MB",
            initiallyExpanded = true,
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
            KairoCollapsibleCard(title = "Export Queue", subtitle = "${exportJobs.size} job(s)", initiallyExpanded = true) {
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

@Composable
fun RenderDoctorCard(
    report: RenderDoctorReport,
    missingAssets: List<MediaAssetEntity>,
    onFixAction: (String) -> Unit,
    onRelinkAssetClick: (MediaAssetEntity) -> Unit,
    onImportVideo: () -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    val badgeAccent = when {
        report.issues.any { it.severity == RenderDoctorSeverity.CRITICAL } -> kairoColors.error
        report.issues.any { it.severity == RenderDoctorSeverity.WARNING } -> kairoColors.warning
        else -> kairoColors.success
    }
    KairoCollapsibleCard(
        title = "Render Doctor • ${report.scorePercent}%",
        subtitle = "${report.statusLabel} • ${report.issues.size} check(s)",
        initiallyExpanded = true,
    ) {
        if (report.issues.isEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, tint = kairoColors.success, modifier = Modifier.size(18.dp))
                Text(
                    "All pre-export checks passed: media linked, audio safe, and timeline clean.",
                    style = MaterialTheme.typography.bodySmall,
                    color = kairoColors.success,
                )
            }
        } else {
            report.issues.forEach { issue ->
                val sevColor = when (issue.severity) {
                    RenderDoctorSeverity.CRITICAL -> kairoColors.error
                    RenderDoctorSeverity.WARNING -> kairoColors.warning
                    RenderDoctorSeverity.INFO -> MaterialTheme.colorScheme.secondary
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(issue.title, style = MaterialTheme.typography.titleSmall, color = sevColor, modifier = Modifier.weight(1f))
                        KairoMetricBadge(issue.severity.label, accent = sevColor)
                    }
                    Text(issue.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    Text("Impact: ${issue.impact}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (issue.actionLabel != null && issue.actionKey != null) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            OutlinedButton(
                                onClick = {
                                    when (issue.actionKey) {
                                        "RELINK_MISSING" -> missingAssets.firstOrNull()?.let(onRelinkAssetClick)
                                        "IMPORT_MEDIA" -> onImportVideo()
                                        else -> onFixAction(issue.actionKey)
                                    }
                                },
                                modifier = Modifier.testTag("doctor_fix_${issue.actionKey}"),
                            ) {
                                Text(issue.actionLabel)
                            }
                        }
                    }
                }
            }
        }
    }
}
