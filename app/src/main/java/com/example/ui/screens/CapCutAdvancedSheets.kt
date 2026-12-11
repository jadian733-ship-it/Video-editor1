package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.model.AspectRatioPreset
import com.example.core.model.AudioMixConfig
import com.example.core.model.EffectType
import com.example.core.model.TimelineClip
import com.example.core.model.TimelineProjectDocument
import com.example.core.model.TrackType
import com.example.data.local.MediaAssetEntity
import com.example.media.AudioAnalysisHelper
import com.example.media.VoiceoverState
import com.example.ui.theme.LocalKairoColors
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapCutBeatHighlightSheet(
    document: TimelineProjectDocument,
    assets: List<MediaAssetEntity>,
    playheadMs: Long,
    onSeekMs: (Long) -> Unit,
    onToggleBeatAtPlayhead: () -> Unit,
    onDetectBeats: (sensitivity: Float) -> Unit,
    onClearAllBeats: () -> Unit,
    onAutoCutToBeats: (addFlash: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    val json = remember { Json { ignoreUnknownKeys = true } }
    var sensitivity by remember { mutableFloatStateOf(0.58f) }
    var addFlashFx by remember { mutableStateOf(true) }

    val beatMarkers = remember(document.markers) {
        document.markers.filter { it.isBeatMarker }.sortedBy { it.timeMs }
    }
    val hasBeatNearPlayhead = remember(beatMarkers, playheadMs) {
        beatMarkers.any { abs(it.timeMs - playheadMs) <= 220L }
    }

    val audioClip = remember(document.clips) {
        document.clips.firstOrNull { it.mediaType == TrackType.AUDIO }
            ?: document.clips.firstOrNull()
    }
    val waveform = remember(audioClip, assets) {
        val raw = audioClip?.mediaUri?.let { uri -> assets.firstOrNull { it.uriString == uri }?.waveformJson }
        val decoded = if (raw != null) runCatching { json.decodeFromString<List<Float>>(raw) }.getOrNull().orEmpty() else emptyList()
        if (decoded.isNotEmpty()) decoded else List(48) { i -> 0.25f + 0.65f * abs(kotlin.math.sin(i * 0.45f)) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = kairoColors.editorSurface,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color(0xFFFACC15))
                    Column {
                        Text("Beats & Highlight Sync", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("${beatMarkers.size} beat marker(s) • ${document.bpm.toInt()} BPM", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9CA3AF))
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Check, contentDescription = "Done", tint = kairoColors.kairoCyan)
                }
            }

            // CapCut-Style Waveform + Yellow Beat Dot Strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(kairoColors.editorBg)
                    .border(1.dp, kairoColors.editorBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = size.width / waveform.size.coerceAtLeast(1)
                    waveform.forEachIndexed { idx, amp ->
                        val h = size.height * 0.72f * amp.coerceIn(0.1f, 1f)
                        drawRect(
                            color = kairoColors.audioTeal.copy(alpha = 0.75f),
                            topLeft = Offset(idx * step, size.height - 14f - h),
                            size = Size((step * 0.65f).coerceAtLeast(2f), h),
                        )
                    }

                    val maxDur = document.totalDurationMs.coerceAtLeast(1L).toFloat()
                    beatMarkers.forEach { marker ->
                        val x = ((marker.timeMs / maxDur) * size.width).coerceIn(4f, size.width - 4f)
                        drawLine(
                            color = Color(0x88FACC15),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height - 8f),
                            strokeWidth = 2f,
                        )
                        drawCircle(
                            color = Color(0xFFFACC15),
                            radius = 6f,
                            center = Offset(x, size.height - 7f),
                        )
                    }

                    val px = ((playheadMs / maxDur) * size.width).coerceIn(2f, size.width - 2f)
                    drawLine(Color.White, Offset(px, 0f), Offset(px, size.height), strokeWidth = 3.5f)
                }
            }

            // Playhead Scrubber
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Playhead ${formatShortTimecode(playheadMs)}", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    Text("Total ${formatShortTimecode(document.totalDurationMs)}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9CA3AF))
                }
                Slider(
                    value = playheadMs.toFloat(),
                    onValueChange = { onSeekMs(it.toLong()) },
                    valueRange = 0f..document.totalDurationMs.coerceAtLeast(1000L).toFloat(),
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = kairoColors.kairoCyan),
                )
            }

            // Auto Beat Match Sensitivity (Beats I <-> Beats II)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = kairoColors.editorBg,
                border = BorderStroke(1.dp, kairoColors.editorBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Auto beat match", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text("Beats I (Main drops) ↔ Beats II (High density)", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9CA3AF))
                        }
                        Button(
                            onClick = { onDetectBeats(sensitivity) },
                            colors = ButtonDefaults.buttonColors(containerColor = kairoColors.editorPill, contentColor = kairoColors.kairoCyan),
                            modifier = Modifier.testTag("beat_auto_generate_button"),
                        ) {
                            Text("Auto Match", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Slider(
                        value = sensitivity,
                        onValueChange = { sensitivity = it },
                        valueRange = 0.15f..0.95f,
                        colors = SliderDefaults.colors(thumbColor = kairoColors.kairoCyan, activeTrackColor = kairoColors.kairoCyan),
                    )
                }
            }

            // Add / Delete Beat + Clear All Row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onToggleBeatAtPlayhead,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (hasBeatNearPlayhead) Color(0xFF3F2329) else Color(0xFFFACC15),
                        contentColor = if (hasBeatNearPlayhead) Color(0xFFFCA5A5) else Color(0xFF07090C),
                    ),
                    modifier = Modifier.weight(1.4f).height(46.dp).testTag("beat_toggle_playhead_button"),
                ) {
                    Text(
                        text = if (hasBeatNearPlayhead) "Delete beat" else "+ Add beat",
                        fontWeight = FontWeight.Bold,
                    )
                }
                OutlinedButton(
                    onClick = onClearAllBeats,
                    border = BorderStroke(1.dp, kairoColors.editorBorder),
                    modifier = Modifier.weight(1f).height(46.dp).testTag("beat_clear_all_button"),
                ) {
                    Text("Clear all", color = Color.White)
                }
            }

            // Auto-Cut Video Clips + Flash FX to Beats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Switch(
                        checked = addFlashFx,
                        onCheckedChange = { addFlashFx = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = kairoColors.kairoCyan),
                    )
                    Text("+ Flash / Shake on beat cuts", style = MaterialTheme.typography.bodySmall, color = Color.White)
                }
                Button(
                    onClick = { onAutoCutToBeats(addFlashFx) },
                    colors = ButtonDefaults.buttonColors(containerColor = kairoColors.kairoCyan, contentColor = Color(0xFF07090C)),
                    modifier = Modifier.testTag("beat_sync_cuts_button"),
                ) {
                    Text("Sync Cuts", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapCutAutoCaptionsSheet(
    initialScript: String = "",
    onGenerateCaptions: (script: String, presetName: String, wordByWord: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val kairoColors = LocalKairoColors.current
    var scriptText by remember(initialScript) {
        mutableStateOf(initialScript.ifBlank { "Welcome to Kairo Studio\nSync every frame to the drop\nExport crisp 4K60 master" })
    }
    var selectedPreset by remember { mutableStateOf("Bold Subtitle") }
    var wordByWord by remember { mutableStateOf(true) }
    var ttsReady by remember { mutableStateOf(false) }

    val tts = remember(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.US
                ttsReady = true
            }
        }
        instance
    }

    DisposableEffect(tts) {
        onDispose {
            runCatching {
                tts.stop()
                tts.shutdown()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Auto Captions & Text-to-Speech", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            OutlinedTextField(
                value = scriptText,
                onValueChange = { scriptText = it },
                label = { Text("One caption line per beat or sentence", color = Color(0xFF9CA3AF)) },
                minLines = 3,
                maxLines = 6,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = kairoColors.kairoCyan,
                    unfocusedBorderColor = kairoColors.editorBorder,
                ),
                modifier = Modifier.fillMaxWidth().testTag("auto_captions_script_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("Bold Subtitle", "Neon Karaoke", "Manga Impact", "Minimal Lower-Third", "Typewriter").forEach { styleName ->
                    FilterChip(
                        selected = selectedPreset == styleName,
                        onClick = { selectedPreset = styleName },
                        label = { Text(styleName) },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Word-by-word karaoke highlight", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                Switch(
                    checked = wordByWord,
                    onCheckedChange = { wordByWord = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = kairoColors.kairoCyan),
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        if (ttsReady) {
                            tts.speak(scriptText.replace("\n", ". "), TextToSpeech.QUEUE_FLUSH, null, "kairo_tts")
                        }
                    },
                    border = BorderStroke(1.dp, kairoColors.editorBorder),
                    modifier = Modifier.weight(1f).height(46.dp),
                ) {
                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = kairoColors.kairoCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Audition TTS", color = Color.White)
                }
                Button(
                    onClick = {
                        onGenerateCaptions(scriptText, selectedPreset, wordByWord)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = kairoColors.kairoCyan, contentColor = Color(0xFF07090C)),
                    modifier = Modifier.weight(1.2f).height(46.dp).testTag("auto_captions_generate_button"),
                ) {
                    Text("Generate Captions", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapCutVoiceAndAudioFxSheet(
    clip: TimelineClip?,
    waveform: List<Float>,
    onUpdateAudioMix: (AudioMixConfig) -> Unit,
    onToggleVoiceIsolation: (Boolean) -> Unit,
    onApplyVoiceEffect: (String) -> Unit,
    onNormalise: () -> Unit,
    onOpenBeatHighlight: () -> Unit,
    onDismiss: () -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    val mix = clip?.audioMix ?: AudioMixConfig()
    val levels = remember(waveform, mix) { AudioAnalysisHelper.estimatePeakAndLufs(waveform, mix) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = kairoColors.editorSurface,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = kairoColors.kairoCyan)
                    Text("Voice FX & Audio Master", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Check, contentDescription = "Done", tint = kairoColors.kairoCyan)
                }
            }

            if (clip == null) {
                Text("Select an audio or video clip on the timeline to apply Voice FX.", color = Color(0xFF9CA3AF))
            } else {
                // LUFS & Peak Meter Readout
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = kairoColors.editorBg,
                    border = BorderStroke(1.dp, kairoColors.editorBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(clip.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                String.format(Locale.US, "Peak %.1f dBFS • ~%.1f LUFS", levels.peakDbfs, levels.approxLufs),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (levels.isClippingRisk) kairoColors.error else kairoColors.kairoCyan,
                            )
                        }
                        TextButton(onClick = onNormalise) { Text("Normalise -1 dB", color = kairoColors.kairoCyan) }
                    }
                }

                // Isolate Voice Card
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = kairoColors.editorBg,
                    border = BorderStroke(1.dp, if (mix.voiceIsolated) kairoColors.kairoCyan else kairoColors.editorBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Isolate Voice (Noise Reduction)", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text("Carves background rumble & sharpens vocal clarity", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9CA3AF))
                        }
                        Switch(
                            checked = mix.voiceIsolated,
                            onCheckedChange = onToggleVoiceIsolation,
                            colors = SwitchDefaults.colors(checkedTrackColor = kairoColors.kairoCyan),
                            modifier = Modifier.testTag("voice_isolation_switch"),
                        )
                    }
                }

                // Voice Changer Filters
                Text("Voice Effects", style = MaterialTheme.typography.labelLarge, color = Color.White)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("Original", "Deep", "High", "Robot", "Megaphone", "Echo Hall", "Lo-Fi Radio").forEach { fxName ->
                        FilterChip(
                            selected = mix.voiceEffectName == fxName,
                            onClick = { onApplyVoiceEffect(fxName) },
                            label = { Text(fxName) },
                            modifier = Modifier.testTag("voice_fx_${fxName.lowercase().replace(" ", "_")}"),
                        )
                    }
                }

                // Volume + Noise Gate
                Text("Volume ${(mix.volume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = Color.White)
                Slider(
                    value = mix.volume,
                    onValueChange = { onUpdateAudioMix(mix.copy(volume = it)) },
                    valueRange = 0f..2f,
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = kairoColors.kairoCyan),
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Fade In ${mix.fadeInMs}ms", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9CA3AF))
                        Slider(
                            value = mix.fadeInMs.toFloat(),
                            onValueChange = { onUpdateAudioMix(mix.copy(fadeInMs = it.toLong())) },
                            valueRange = 0f..3000f,
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = kairoColors.kairoCyan),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Fade Out ${mix.fadeOutMs}ms", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9CA3AF))
                        Slider(
                            value = mix.fadeOutMs.toFloat(),
                            onValueChange = { onUpdateAudioMix(mix.copy(fadeOutMs = it.toLong())) },
                            valueRange = 0f..3000f,
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = kairoColors.kairoCyan),
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenBeatHighlight()
                    },
                    border = BorderStroke(1.dp, kairoColors.kairoCyan),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Beat Highlight & Auto Match", color = Color.White)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapCutRetouchAndEnhanceSheet(
    clip: TimelineClip?,
    onApplyRetouch: (skinSmooth: Float, clarity: Float, warmGlow: Float, motionBlur: Float, stabilizeCrop: Float) -> Unit,
    onToggleChromaKey: (enabled: Boolean, similarity: Float) -> Unit,
    onToggleAutoCutout: (enabled: Boolean, strength: Float, autoAdaptive: Boolean) -> Unit = { e, s, _ -> onToggleChromaKey(e, s) },
    onOpenMaskEditor: () -> Unit,
    onDismiss: () -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    var skinSmooth by remember(clip?.id) {
        mutableFloatStateOf(clip?.effects?.firstOrNull { it.type == EffectType.DREAMY_SOFT }?.intensity ?: 0.35f)
    }
    var clarity by remember(clip?.id) {
        mutableFloatStateOf(clip?.effects?.firstOrNull { it.type == EffectType.SHARPEN }?.intensity ?: 0.45f)
    }
    var warmGlow by remember(clip?.id) {
        mutableFloatStateOf(clip?.effects?.firstOrNull { it.type == EffectType.SUNSET_WARM }?.intensity ?: 0.25f)
    }
    var motionBlur by remember(clip?.id) {
        mutableFloatStateOf(clip?.effects?.firstOrNull { it.type == EffectType.MOTION_BLUR }?.intensity ?: 0f)
    }
    var stabilizeCrop by remember(clip?.id) { mutableFloatStateOf(0.18f) }
    val chromaNode = clip?.effects?.firstOrNull { it.type == EffectType.CHROMA_KEY }
    var chromaEnabled by remember(clip?.id, chromaNode) { mutableStateOf(chromaNode != null) }
    var chromaSimilarity by remember(clip?.id, chromaNode) { mutableFloatStateOf(chromaNode?.paramA ?: 0.62f) }
    var autoAdaptiveBg by remember(clip?.id, chromaNode) { mutableStateOf((chromaNode?.paramB ?: 0.78f) >= 0.50f) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = kairoColors.editorSurface,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = kairoColors.kairoCyan)
                    Text("Retouch, Motion Blur & Auto Cutout", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            if (clip == null) {
                Text("Select a video or photo clip first to apply retouch or auto remove background.", color = Color(0xFF9CA3AF))
            } else {
                RetouchSliderRow("Skin Smooth (Orton Soft)", skinSmooth) { skinSmooth = it }
                RetouchSliderRow("AI Clarity & Sharpen", clarity) { clarity = it }
                RetouchSliderRow("Warm Skin Glow", warmGlow) { warmGlow = it }
                RetouchSliderRow("Directional Motion Blur", motionBlur) { motionBlur = it }
                RetouchSliderRow("Stabilize (Anti-Shake Crop)", stabilizeCrop) { stabilizeCrop = it }

                HorizontalDivider(color = kairoColors.editorBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto Remove Background", style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(
                            if (autoAdaptiveBg) "Smart corner-sampled subject cutout + spill removal" else "Green / Blue Screen Chroma Key matte",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF9CA3AF),
                        )
                    }
                    Switch(
                        checked = chromaEnabled,
                        onCheckedChange = { enabled ->
                            chromaEnabled = enabled
                            onToggleAutoCutout(enabled, chromaSimilarity, autoAdaptiveBg)
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = kairoColors.kairoCyan),
                        modifier = Modifier.testTag("auto_remove_bg_switch"),
                    )
                }
                if (chromaEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = autoAdaptiveBg,
                            onClick = {
                                autoAdaptiveBg = true
                                onToggleAutoCutout(true, chromaSimilarity, true)
                            },
                            label = { Text("Auto Cutout") },
                        )
                        FilterChip(
                            selected = !autoAdaptiveBg,
                            onClick = {
                                autoAdaptiveBg = false
                                onToggleAutoCutout(true, chromaSimilarity, false)
                            },
                            label = { Text("Chroma Screen") },
                        )
                    }
                    RetouchSliderRow("Cutout Sensitivity & Edge Feather", chromaSimilarity) {
                        chromaSimilarity = it
                        onToggleAutoCutout(true, it, autoAdaptiveBg)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenMaskEditor()
                        },
                        border = BorderStroke(1.dp, kairoColors.editorBorder),
                        modifier = Modifier.weight(1f).height(46.dp),
                    ) {
                        Text("Shape Mask", color = Color.White)
                    }
                    Button(
                        onClick = {
                            onApplyRetouch(skinSmooth, clarity, warmGlow, motionBlur, stabilizeCrop)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = kairoColors.kairoCyan, contentColor = Color(0xFF07090C)),
                        modifier = Modifier.weight(1.4f).height(46.dp).testTag("apply_retouch_button"),
                    ) {
                        Text("Apply Enhance", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun RetouchSliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White)
            Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = kairoColors.kairoCyan)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = kairoColors.kairoCyan),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapCutCoverMakerSheet(
    projectTitle: String,
    aspectRatio: AspectRatioPreset,
    coverThumbPath: String?,
    onSaveCover: (title: String, subtitle: String, tintColorHex: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val kairoColors = LocalKairoColors.current
    var coverTitle by remember(projectTitle) { mutableStateOf(projectTitle) }
    var coverSubtitle by remember { mutableStateOf("KAIRO EDIT") }
    val tints = listOf(0xFF00E5FFL, 0xFF8B5CF6L, 0xFFFF2A6DL, 0xFF10B981L, 0xFFFACC15L, 0xFF0F172AL)
    var selectedTint by remember { mutableLongStateOf(tints.first()) }
    val cardAspect = (aspectRatio.widthRatio.toFloat() / aspectRatio.heightRatio.toFloat()).coerceIn(0.56f, 1.6f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Project Cover Maker", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            // Live Cover Thumbnail Preview
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .height(168.dp)
                    .aspectRatio(cardAspect)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF101319))
                    .border(1.5.dp, Color(selectedTint), RoundedCornerShape(12.dp)),
            ) {
                if (!coverThumbPath.isNullOrBlank()) {
                    val model: Any = if (coverThumbPath.startsWith("content://") || coverThumbPath.startsWith("file://")) {
                        Uri.parse(coverThumbPath)
                    } else {
                        File(coverThumbPath)
                    }
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(model).build(),
                        contentDescription = "Cover background",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(selectedTint).copy(alpha = 0.25f),
                                1f to Color(0xDD07090C),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = coverTitle.ifBlank { "KAIRO" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (coverSubtitle.isNotBlank()) {
                        Text(
                            text = coverSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(selectedTint),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }

            OutlinedTextField(
                value = coverTitle,
                onValueChange = { coverTitle = it },
                label = { Text("Cover Headline", color = Color(0xFF9CA3AF)) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = kairoColors.kairoCyan,
                    unfocusedBorderColor = kairoColors.editorBorder,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = coverSubtitle,
                onValueChange = { coverSubtitle = it },
                label = { Text("Cover Tagline", color = Color(0xFF9CA3AF)) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = kairoColors.kairoCyan,
                    unfocusedBorderColor = kairoColors.editorBorder,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Accent", style = MaterialTheme.typography.labelMedium, color = Color(0xFF9CA3AF))
                tints.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(if (selectedTint == hex) 2.5.dp else 1.dp, Color.White, CircleShape)
                            .clickable { selectedTint = hex },
                    )
                }
            }

            Button(
                onClick = {
                    onSaveCover(coverTitle, coverSubtitle, selectedTint)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = kairoColors.kairoCyan, contentColor = Color(0xFF07090C)),
                modifier = Modifier.fillMaxWidth().height(46.dp).testTag("save_cover_button"),
            ) {
                Text("Save Project Cover", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapCutCanvasAndRatioSheet(
    currentRatio: AspectRatioPreset,
    currentStyleName: String,
    onSelectRatio: (AspectRatioPreset) -> Unit,
    onSelectCanvasStyle: (styleName: String, colorHex: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    val backdrops = remember {
        listOf(
            "Obsidian" to 0xFF14161BL,
            "Pure Black" to 0xFF050608L,
            "Arctic White" to 0xFFF8FAACL,
            "Deep Violet" to 0xFF2E1065L,
            "Cyan Mist" to 0xFF083344L,
            "Crimson" to 0xFF450A0AL,
            "Emerald" to 0xFF064E3BL,
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = kairoColors.editorSurface,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Aspect Ratio & Canvas Fill", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Check, contentDescription = "Done", tint = kairoColors.kairoCyan)
                }
            }

            Text("Format Ratio", style = MaterialTheme.typography.labelLarge, color = Color.White)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AspectRatioPreset.entries.forEach { preset ->
                    val selected = preset == currentRatio
                    Surface(
                        onClick = { onSelectRatio(preset) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) kairoColors.kairoCyan.copy(alpha = 0.2f) else kairoColors.editorBg,
                        border = BorderStroke(1.5.dp, if (selected) kairoColors.kairoCyan else kairoColors.editorBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = (18 * preset.widthRatio / preset.heightRatio.coerceAtLeast(1)).coerceIn(12, 32).dp, height = 18.dp)
                                    .border(1.5.dp, if (selected) kairoColors.kairoCyan else Color.White, RoundedCornerShape(2.dp)),
                            )
                            Text(preset.label, style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Text("Canvas Background Color", style = MaterialTheme.typography.labelLarge, color = Color.White)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                backdrops.forEach { (name, hex) ->
                    val selected = currentStyleName == name
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.clickable { onSelectCanvasStyle(name, hex) },
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(if (selected) 2.5.dp else 1.dp, if (selected) kairoColors.kairoCyan else kairoColors.editorBorder, CircleShape),
                        )
                        Text(name, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = if (selected) kairoColors.kairoCyan else Color(0xFF9CA3AF))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapCutTeleprompterSheet(
    voiceoverState: VoiceoverState,
    onStartRecord: () -> Unit,
    onStopRecordAndInsert: () -> Unit,
    onDismiss: () -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    var script by remember {
        mutableStateOf("Hey creators, welcome back to Kairo!\nToday we are syncing beat cuts, 4K60 HEVC renders, and live voice isolation.")
    }
    var scrolling by remember { mutableStateOf(false) }
    var scrollSpeed by remember { mutableFloatStateOf(1.2f) }
    val scrollState = rememberScrollState()

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onStartRecord()
    }

    LaunchedEffect(scrolling, scrollSpeed) {
        while (scrolling) {
            if (scrollState.value >= scrollState.maxValue) {
                scrollState.scrollTo(0)
            } else {
                scrollState.scrollTo((scrollState.value + (scrollSpeed * 3).toInt().coerceAtLeast(1)))
            }
            delay(40L)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, tint = kairoColors.kairoCyan)
                    Text("Teleprompter & Voice Record", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            // Scrolling Teleprompter Preview Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(kairoColors.editorBg)
                    .border(1.dp, kairoColors.editorBorder, RoundedCornerShape(10.dp))
                    .padding(12.dp),
            ) {
                Column(modifier = Modifier.fillMaxSize().verticalScroll(scrollState)) {
                    Text(
                        text = script,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        lineHeight = 24.sp,
                    )
                    Spacer(Modifier.height(60.dp))
                }
            }

            OutlinedTextField(
                value = script,
                onValueChange = { script = it },
                label = { Text("Edit teleprompter script", color = Color(0xFF9CA3AF)) },
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = kairoColors.kairoCyan,
                    unfocusedBorderColor = kairoColors.editorBorder,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Scroll", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9CA3AF))
                Slider(
                    value = scrollSpeed,
                    onValueChange = { scrollSpeed = it },
                    valueRange = 0.5f..4.0f,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = kairoColors.kairoCyan),
                )
                OutlinedButton(
                    onClick = { scrolling = !scrolling },
                    border = BorderStroke(1.dp, kairoColors.editorBorder),
                ) {
                    Icon(if (scrolling) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (scrolling) "Pause" else "Scroll", color = Color.White)
                }
            }

            Button(
                onClick = {
                    if (voiceoverState.isRecording) {
                        scrolling = false
                        onStopRecordAndInsert()
                        onDismiss()
                    } else {
                        scrolling = true
                        micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (voiceoverState.isRecording) Color(0xFFEF4444) else kairoColors.kairoCyan,
                    contentColor = if (voiceoverState.isRecording) Color.White else Color(0xFF07090C),
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("teleprompter_record_button"),
            ) {
                Icon(
                    if (voiceoverState.isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (voiceoverState.isRecording) {
                        "Stop & Insert (${voiceoverState.elapsedMs / 1000}s)"
                    } else {
                        "Record Voiceover to Timeline"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
