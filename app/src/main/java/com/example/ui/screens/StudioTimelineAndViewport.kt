package com.example.ui.screens

import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.CompositionPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.model.TimelineClip
import com.example.core.model.TimelineProjectDocument
import com.example.core.model.TimelineTrack
import com.example.core.model.TrackHeightTier
import com.example.core.model.TrackType
import com.example.data.local.MediaAssetEntity
import com.example.ui.components.KairoMetricBadge
import com.example.ui.components.formatTimecode
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalKairoColors
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToLong

@OptIn(UnstableApi::class)
@Composable
fun StudioViewport(
    composition: Composition?,
    document: TimelineProjectDocument,
    assets: List<MediaAssetEntity>,
    playheadMs: Long,
    isPlaying: Boolean,
    useProxyPreview: Boolean,
    showSafeMargins: Boolean,
    onTogglePlay: () -> Unit,
    onPlayStateChanged: (Boolean) -> Unit,
    onSeekMs: (Long) -> Unit,
    onToggleLoop: () -> Unit,
    onToggleSideBySide: () -> Unit,
    onCompareSplitChange: (Float) -> Unit,
    onToggleProxy: () -> Unit,
    onToggleSafeMargins: () -> Unit,
    onImportVideoClick: () -> Unit,
    stageHeight: Dp = 192.dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val kairoColors = LocalKairoColors.current
    val json = remember { Json { ignoreUnknownKeys = true } }
    var playerError by remember { mutableStateOf<String?>(null) }
    var stageOptionsOpen by remember { mutableStateOf(false) }

    val compPlayer = remember(context) {
        runCatching { CompositionPlayer.Builder(context).build() }.getOrNull()
    }

    DisposableEffect(compPlayer) {
        onDispose {
            runCatching { compPlayer?.release() }
        }
    }

    LaunchedEffect(compPlayer, composition) {
        playerError = null
        if (compPlayer != null && composition != null) {
            runCatching {
                compPlayer.stop()
                compPlayer.setComposition(composition)
                compPlayer.prepare()
                compPlayer.seekTo(playheadMs.coerceAtLeast(0L))
                if (isPlaying) compPlayer.play()
            }.onFailure { err ->
                playerError = err.localizedMessage ?: "Preview codec fallback active"
            }
        }
    }

    LaunchedEffect(compPlayer, isPlaying) {
        val player = compPlayer ?: return@LaunchedEffect
        if (isPlaying) {
            runCatching { player.play() }
        } else {
            runCatching { player.pause() }
        }
    }

    LaunchedEffect(compPlayer, isPlaying, document.totalDurationMs, document.loopEnabled, document.loopStartMs, document.loopEndMs) {
        val player = compPlayer ?: return@LaunchedEffect
        while (isPlaying) {
            val pos = runCatching { player.currentPosition }.getOrDefault(playheadMs)
            val loopStart = document.loopStartMs.coerceIn(0L, document.totalDurationMs)
            val loopEnd = if (document.loopEndMs > loopStart + 250L) {
                document.loopEndMs.coerceAtMost(document.totalDurationMs)
            } else {
                document.totalDurationMs
            }

            if (document.loopEnabled && (pos >= loopEnd || player.playbackState == Player.STATE_ENDED)) {
                runCatching {
                    player.seekTo(loopStart)
                    if (!player.isPlaying) player.play()
                }
                onSeekMs(loopStart)
            } else {
                onSeekMs(pos.coerceIn(0L, document.totalDurationMs))
                if (player.playbackState == Player.STATE_ENDED) {
                    onPlayStateChanged(false)
                    break
                }
            }
            delay(48L)
        }
    }

    LaunchedEffect(compPlayer, playheadMs, isPlaying) {
        if (!isPlaying && compPlayer != null && composition != null) {
            runCatching { compPlayer.seekTo(playheadMs.coerceAtLeast(0L)) }
        }
    }

    val aspect = (document.aspectRatio.widthRatio.toFloat() / document.aspectRatio.heightRatio.toFloat())
        .coerceIn(0.45f, 2.4f)

    val activeClipsAtPlayhead = remember(document.clips, playheadMs) {
        document.clips.filter { playheadMs in it.startTimeMs..(it.startTimeMs + it.durationMs) }
    }
    val activeFxCount = activeClipsAtPlayhead.sumOf { it.effects.count { fx -> fx.enabled } }
    val vuLevel = remember(activeClipsAtPlayhead, assets, playheadMs, isPlaying) {
        val audioClip = activeClipsAtPlayhead.firstOrNull { it.mediaType == TrackType.AUDIO || it.mediaType == TrackType.VIDEO }
        if (audioClip == null || audioClip.audioMix.muted) {
            0.03f
        } else {
            val rawWave = audioClip.mediaUri?.let { uri -> assets.firstOrNull { it.uriString == uri }?.waveformJson }
            val samples = if (rawWave != null) runCatching { json.decodeFromString<List<Float>>(rawWave) }.getOrNull().orEmpty() else emptyList()
            if (samples.isEmpty()) {
                if (isPlaying) 0.42f else 0.1f
            } else {
                val frac = ((playheadMs - audioClip.startTimeMs).toFloat() / audioClip.durationMs.coerceAtLeast(1L)).coerceIn(0f, 0.99f)
                val idx = (frac * samples.size).toInt().coerceIn(0, samples.lastIndex)
                (samples[idx] * audioClip.audioMix.volume).coerceIn(0.04f, 1f)
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, kairoColors.borderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Calm Cinema Monitor Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(stageHeight)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0C0E14)),
                contentAlignment = Alignment.Center,
            ) {
                if (composition != null && compPlayer != null && playerError == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(aspect, matchHeightConstraintsFirst = true)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF14161B)),
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    useController = false
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                    )
                                    player = compPlayer
                                }
                            },
                            update = { view ->
                                if (view.player !== compPlayer) {
                                    view.player = compPlayer
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )

                        if (showSafeMargins) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                val gridColor = Color(0x55E2E8F0)
                                drawLine(gridColor, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = 1f)
                                drawLine(gridColor, Offset(w * 2f / 3f, 0f), Offset(w * 2f / 3f, h), strokeWidth = 1f)
                                drawLine(gridColor, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = 1f)
                                drawLine(gridColor, Offset(0f, h * 2f / 3f), Offset(w, h * 2f / 3f), strokeWidth = 1f)
                                drawRect(
                                    color = Color(0x8838BDF8),
                                    topLeft = Offset(w * 0.05f, h * 0.05f),
                                    size = Size(w * 0.9f, h * 0.9f),
                                    style = Stroke(width = 1.5f),
                                )
                            }
                        }

                        if (document.sideBySideCompare) {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(document.compareSplitFraction) {
                                        detectHorizontalDragGestures { change, _ ->
                                            change.consume()
                                            val nextFrac = (change.position.x / size.width.toFloat()).coerceIn(0.1f, 0.9f)
                                            onCompareSplitChange(nextFrac)
                                        }
                                    },
                            ) {
                                val lineX = maxWidth * document.compareSplitFraction
                                Box(
                                    modifier = Modifier
                                        .offset(x = lineX)
                                        .width(2.dp)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.secondary),
                                )
                                Box(
                                    modifier = Modifier
                                        .offset(x = lineX - 10.dp, y = (maxHeight / 2) - 14.dp)
                                        .size(width = 22.dp, height = 28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.secondary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("⇄", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0B0E14))
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Text(
                            text = playerError ?: "Monitor Ready • ${document.aspectRatio.label}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (playerError != null) {
                                "Hardware codec fallback active; timeline & export remain intact."
                            } else {
                                "Import clips or titles below to preview Media3 OpenGL rendering."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(
                            onClick = onImportVideoClick,
                            modifier = Modifier.testTag("viewport_import_media_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Import Media")
                        }
                    }
                }

                // Minimal corner status pill
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x9912151C))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = "${document.aspectRatio.label} • ${document.targetFps}fps" + if (useProxyPreview) " • 540p" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE2E8F0),
                        )
                    }
                    if (activeFxCount > 0) {
                        KairoMetricBadge("$activeFxCount FX", accent = MaterialTheme.colorScheme.primary)
                    }
                    if (document.soloEffectId != null) {
                        KairoMetricBadge("SOLO FX", accent = kairoColors.warning)
                    }
                }

                // Subtle bottom stereo audio meter hairline
                Canvas(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp),
                ) {
                    drawRect(color = Color(0xFF1A1E29), size = size)
                    drawRect(
                        brush = Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFF8B5CF6), Color(0xFFF43F5E))),
                        size = Size(size.width * vuLevel, size.height),
                    )
                }
            }

            // Spacious Uncluttered Transport Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    val frameMs = (1000L / document.targetFps.coerceIn(24, 60)).coerceAtLeast(16L)
                    IconButton(
                        onClick = {
                            val next = (playheadMs - frameMs).coerceAtLeast(0L)
                            onSeekMs(next)
                            runCatching { compPlayer?.seekTo(next) }
                        },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("step_back_frame_button"),
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Step back 1 frame")
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { if (composition != null) onTogglePlay() }
                            .testTag("studio_play_pause_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary),
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            val next = (playheadMs + frameMs).coerceAtMost(document.totalDurationMs)
                            onSeekMs(next)
                            runCatching { compPlayer?.seekTo(next) }
                        },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("step_forward_frame_button"),
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Step forward 1 frame")
                    }
                }

                // Clean Monospace Timecode Readout
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = formatTimecode(playheadMs, document.targetFps),
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        text = "/ ${formatTimecode(document.totalDurationMs, document.targetFps)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Right-side Loop + Clean Options Overflow Menu
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleLoop,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("viewport_loop_button"),
                    ) {
                        Icon(
                            Icons.Rounded.Repeat,
                            contentDescription = "Toggle loop playback",
                            tint = if (document.loopEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { stageOptionsOpen = true },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("viewport_more_options_button"),
                        ) {
                            Icon(Icons.Rounded.MoreHoriz, contentDescription = "Viewport display options")
                        }
                        DropdownMenu(expanded = stageOptionsOpen, onDismissRequest = { stageOptionsOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(if (useProxyPreview) "✓ 540p Low-RAM Proxy" else "540p Low-RAM Proxy") },
                                onClick = {
                                    stageOptionsOpen = false
                                    onToggleProxy()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(if (showSafeMargins) "✓ Safe Grid & Rule of 3rds" else "Safe Grid & Rule of 3rds") },
                                onClick = {
                                    stageOptionsOpen = false
                                    onToggleSafeMargins()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(if (document.sideBySideCompare) "✓ Split Compare (Before/After)" else "Split Compare (Before/After)") },
                                onClick = {
                                    stageOptionsOpen = false
                                    onToggleSideBySide()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MultiTrackTimelineView(
    document: TimelineProjectDocument,
    assets: List<MediaAssetEntity>,
    filmstripsByUri: Map<String, List<String>>,
    playheadMs: Long,
    selectedClipIds: Set<String>,
    selectedTrackId: String,
    zoom: Float,
    trackHeightTier: TrackHeightTier,
    showWaveforms: Boolean,
    multiSelectMode: Boolean,
    onSeekMs: (Long) -> Unit,
    onZoomChange: (Float) -> Unit,
    onCycleTrackHeight: () -> Unit,
    onToggleWaveforms: () -> Unit,
    onToggleLoop: () -> Unit,
    onSetLoopInOut: (Boolean) -> Unit,
    onSelectClip: (String) -> Unit,
    onSelectTrack: (String) -> Unit,
    onToggleTrackFlag: (trackId: String, flag: String) -> Unit,
    onMoveTrack: (trackId: String, direction: Int) -> Unit,
    onAddTrack: (TrackType) -> Unit,
    onRenameTrack: (trackId: String, currentName: String) -> Unit,
    onTrimClip: (clipId: String, deltaStartMs: Long, deltaEndMs: Long) -> Unit,
    onToggleMultiSelect: () -> Unit,
    onToggleSnap: () -> Unit,
    onZoomFit: () -> Unit = {},
    onSplitAllTracks: () -> Unit = {},
    onJumpMarker: (Boolean) -> Unit = {},
    onSnapPlayheadBeat: () -> Unit = {},
    onDeleteMarker: (String) -> Unit = {},
    onDeleteTrack: (String) -> Unit = {},
    onClearSoloMute: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val kairoColors = LocalKairoColors.current
    val density = LocalDensity.current
    val json = remember { Json { ignoreUnknownKeys = true } }
    val assetByUri = remember(assets) { assets.associateBy { it.uriString } }
    val pxPerSecDp: Dp = (68f * zoom).dp
    val pxPerSecPx = with(density) { pxPerSecDp.toPx() }.coerceAtLeast(12f)
    val totalSec = (document.totalDurationMs / 1000f).coerceAtLeast(8f)
    val laneWidth = (pxPerSecDp * totalSec).coerceAtLeast(320.dp) + 64.dp
    val trackHorizScroll = rememberScrollState()
    val trackVertScroll = rememberScrollState()
    var addTrackMenuOpen by remember { mutableStateOf(false) }

    val orderedTracks = remember(document.tracks) { document.tracks.sortedBy { it.orderIndex } }
    val rulerHeight = 32.dp
    val trackRowHeight = trackHeightTier.heightDp.dp
    val trackSpacing = 5.dp
    val railWidth = 78.dp

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = Color(0xFF12151D),
        border = BorderStroke(1.dp, kairoColors.borderSubtle),
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Calm Single-Row Timeline Toolbar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("TIMELINE", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color(0xFFE2E8F0))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            "${document.clips.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    TimelineToolToggle(
                        label = "Snap",
                        active = document.snapEnabled,
                        icon = Icons.Rounded.GpsFixed,
                        tag = "timeline_snap_chip",
                        onClick = onToggleSnap,
                    )
                    TimelineToolToggle(
                        label = if (multiSelectMode) "Multi (${selectedClipIds.size})" else "Multi",
                        active = multiSelectMode,
                        icon = null,
                        tag = "timeline_multiselect_chip",
                        onClick = onToggleMultiSelect,
                    )
                    TimelineToolToggle(
                        label = "Wave",
                        active = showWaveforms,
                        icon = Icons.Rounded.GraphicEq,
                        tag = "timeline_waveform_toggle",
                        onClick = onToggleWaveforms,
                    )
                    TimelineToolToggle(
                        label = trackHeightTier.label,
                        active = trackHeightTier != TrackHeightTier.COMFORTABLE,
                        icon = Icons.Rounded.Height,
                        tag = "timeline_height_toggle",
                        onClick = onCycleTrackHeight,
                    )
                    if (document.loopEnabled) {
                        TimelineToolToggle(
                            label = "In",
                            active = true,
                            icon = null,
                            tag = "timeline_loop_in_button",
                            onClick = { onSetLoopInOut(true) },
                        )
                        TimelineToolToggle(
                            label = "Out",
                            active = true,
                            icon = null,
                            tag = "timeline_loop_out_button",
                            onClick = { onSetLoopInOut(false) },
                        )
                    } else {
                        TimelineToolToggle(
                            label = "Loop",
                            active = false,
                            icon = Icons.Rounded.Repeat,
                            tag = "timeline_loop_toggle",
                            onClick = onToggleLoop,
                        )
                    }
                    IconButton(
                        onClick = { onZoomChange((zoom - 0.25f).coerceAtLeast(0.4f)) },
                        modifier = Modifier.size(36.dp).testTag("timeline_zoom_out_button"),
                    ) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out timeline", modifier = Modifier.size(17.dp))
                    }
                    Text(
                        text = String.format("%.1fx", zoom),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    IconButton(
                        onClick = { onZoomChange((zoom + 0.25f).coerceAtMost(3.5f)) },
                        modifier = Modifier.size(36.dp).testTag("timeline_zoom_in_button"),
                    ) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in timeline", modifier = Modifier.size(17.dp))
                    }
                    TimelineToolToggle(
                        label = "Fit",
                        active = false,
                        icon = null,
                        tag = "timeline_zoom_fit_button",
                        onClick = onZoomFit,
                    )
                    TimelineToolToggle(
                        label = "Blade All",
                        active = false,
                        icon = null,
                        tag = "timeline_blade_all_button",
                        onClick = onSplitAllTracks,
                    )
                    if (document.markers.isNotEmpty()) {
                        TimelineToolToggle(
                            label = "< M",
                            active = false,
                            icon = null,
                            tag = "timeline_prev_marker_button",
                            onClick = { onJumpMarker(false) },
                        )
                        TimelineToolToggle(
                            label = "M >",
                            active = false,
                            icon = null,
                            tag = "timeline_next_marker_button",
                            onClick = { onJumpMarker(true) },
                        )
                        TimelineToolToggle(
                            label = "Beat",
                            active = false,
                            icon = null,
                            tag = "timeline_snap_beat_button",
                            onClick = onSnapPlayheadBeat,
                        )
                    }
                    Box {
                        TimelineToolToggle(
                            label = "+ Track",
                            active = false,
                            icon = null,
                            tag = "timeline_add_track_chip",
                            onClick = { addTrackMenuOpen = true },
                        )
                        DropdownMenu(expanded = addTrackMenuOpen, onDismissRequest = { addTrackMenuOpen = false }) {
                            TrackType.entries.forEach { tt ->
                                DropdownMenuItem(
                                    text = { Text("Add ${tt.label} Track") },
                                    onClick = {
                                        addTrackMenuOpen = false
                                        onAddTrack(tt)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            if (document.markers.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    document.markers.sortedBy { it.timeMs }.forEach { marker ->
                        val accent = if (marker.isBeatMarker) Color(0xFFA855F7) else Color(0xFF38BDF8)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(accent.copy(alpha = 0.16f))
                                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                .clickable { onSeekMs(marker.timeMs) }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                .testTag("marker_pill_${marker.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = "${marker.label} ${formatTimecode(marker.timeMs, document.targetFps)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFE2E8F0),
                            )
                            Text(
                                text = "×",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.clickable { onDeleteMarker(marker.id) },
                            )
                        }
                    }
                }
            }

            // Sticky Top Ruler + Vertically Scrollable Synchronized Tracks
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0D1017))
                    .border(1.dp, kairoColors.borderSubtle, RoundedCornerShape(10.dp)),
            ) {
                // Sticky Ruler Row
                Row(modifier = Modifier.fillMaxWidth().height(rulerHeight)) {
                    Box(
                        modifier = Modifier
                            .width(railWidth)
                            .fillMaxHeight()
                            .background(Color(0xFF171B26))
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            text = formatTimecode(playheadMs, document.targetFps),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .horizontalScroll(trackHorizScroll),
                    ) {
                        TimelineTimeRuler(
                            height = rulerHeight,
                            laneWidth = laneWidth,
                            totalDurationMs = document.totalDurationMs,
                            pxPerSecPx = pxPerSecPx,
                            zoom = zoom,
                            markers = document.markers,
                            loopEnabled = document.loopEnabled,
                            loopStartMs = document.loopStartMs,
                            loopEndMs = document.loopEndMs,
                            playheadMs = playheadMs,
                            pxPerSecDp = pxPerSecDp,
                            onSeekMs = onSeekMs,
                        )
                    }
                }

                // Scrollable Tracks Body (Left Rail + Right Lanes share verticalScroll!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(trackVertScroll),
                ) {
                    Column(
                        modifier = Modifier
                            .width(railWidth)
                            .background(Color(0xFF141822)),
                        verticalArrangement = Arrangement.spacedBy(trackSpacing),
                    ) {
                        orderedTracks.forEach { track ->
                            TimelineTrackRailCell(
                                track = track,
                                isSelected = track.id == selectedTrackId,
                                height = trackRowHeight,
                                onSelectTrack = { onSelectTrack(track.id) },
                                onRenameTrack = { onRenameTrack(track.id, track.name) },
                                onToggleFlag = { flag -> onToggleTrackFlag(track.id, flag) },
                                onMoveTrack = { dir -> onMoveTrack(track.id, dir) },
                                onDeleteTrack = { onDeleteTrack(track.id) },
                                onClearSoloMute = onClearSoloMute,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(trackHorizScroll),
                    ) {
                        val totalTracksHeight = if (orderedTracks.isEmpty()) 0.dp
                        else (trackRowHeight * orderedTracks.size) + (trackSpacing * (orderedTracks.size - 1))

                        Box(modifier = Modifier.width(laneWidth).height(totalTracksHeight)) {
                            Column(verticalArrangement = Arrangement.spacedBy(trackSpacing)) {
                                orderedTracks.forEachIndexed { index, track ->
                                    val trackClips = document.clips.filter { it.trackId == track.id }.sortedBy { it.startTimeMs }
                                    TimelineTrackLane(
                                        track = track,
                                        laneIndex = index,
                                        clips = trackClips,
                                        assetByUri = assetByUri,
                                        filmstripsByUri = filmstripsByUri,
                                        json = json,
                                        markers = document.markers,
                                        selectedClipIds = selectedClipIds,
                                        isSelectedTrack = track.id == selectedTrackId,
                                        showWaveforms = showWaveforms,
                                        laneWidth = laneWidth,
                                        laneHeight = trackRowHeight,
                                        pxPerSecDp = pxPerSecDp,
                                        pxPerSecPx = pxPerSecPx,
                                        onSelectTrack = { onSelectTrack(track.id) },
                                        onSelectClip = onSelectClip,
                                        onTrimClip = onTrimClip,
                                    )
                                }
                            }

                            // Crisp Full-Height Playhead Laser Needle
                            val playheadOffsetDp = pxPerSecDp * (playheadMs / 1000f)
                            Box(
                                modifier = Modifier
                                    .offset(x = playheadOffsetDp - 1.dp)
                                    .width(2.dp)
                                    .fillMaxHeight()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0xFF38BDF8), Color(0xDD8B5CF6), Color(0xAA38BDF8)),
                                        ),
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineToolToggle(
    label: String,
    active: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else Color(0xFF1A1E2A),
        border = BorderStroke(
            1.dp,
            if (active) MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f) else Color(0xFF283044),
        ),
        modifier = Modifier.height(32.dp).testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                    tint = if (active) MaterialTheme.colorScheme.secondary else Color(0xFF94A3B8),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) Color(0xFFF1F5F9) else Color(0xFF94A3B8),
            )
        }
    }
}

@Composable
private fun TimelineTimeRuler(
    height: Dp,
    laneWidth: Dp,
    totalDurationMs: Long,
    pxPerSecPx: Float,
    zoom: Float,
    markers: List<com.example.core.model.TimelineMarker>,
    loopEnabled: Boolean,
    loopStartMs: Long,
    loopEndMs: Long,
    playheadMs: Long,
    pxPerSecDp: Dp,
    onSeekMs: (Long) -> Unit,
) {
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.sp,
            color = Color(0xFF94A3B8),
        )
    }

    Box(
        modifier = Modifier
            .width(laneWidth)
            .height(height)
            .background(Color(0xFF171B26))
            .pointerInput(pxPerSecPx, totalDurationMs) {
                detectTapGestures { offset ->
                    val ms = ((offset.x / pxPerSecPx) * 1000f).roundToLong().coerceIn(0L, totalDurationMs)
                    onSeekMs(ms)
                }
            }
            .pointerInput(pxPerSecPx, totalDurationMs) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val ms = ((change.position.x / pxPerSecPx) * 1000f).roundToLong().coerceIn(0L, totalDurationMs)
                    onSeekMs(ms)
                }
            }
            .testTag("timeline_time_ruler"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Optional Loop Range Highlight Band
            if (loopEnabled && loopEndMs > loopStartMs) {
                val lx = (loopStartMs / 1000f) * pxPerSecPx
                val rx = (loopEndMs / 1000f) * pxPerSecPx
                drawRect(
                    color = Color(0x3338BDF8),
                    topLeft = Offset(lx, 0f),
                    size = Size((rx - lx).coerceAtLeast(4f), 6f),
                )
            }

            val majorStepSec = when {
                zoom >= 2.0f -> 1
                zoom >= 1.0f -> 2
                else -> 5
            }
            val totalSeconds = (size.width / pxPerSecPx).toInt() + 1
            for (s in 0..totalSeconds) {
                val x = s * pxPerSecPx
                if (x > size.width) break
                val isMajor = s % majorStepSec == 0
                val tickH = if (isMajor) size.height * 0.4f else size.height * 0.2f
                drawLine(
                    color = if (isMajor) Color(0xFF64748B) else Color(0xFF334155),
                    start = Offset(x, size.height - tickH),
                    end = Offset(x, size.height),
                    strokeWidth = if (isMajor) 1.5f else 1f,
                )
                if (isMajor) {
                    val mins = s / 60
                    val secs = s % 60
                    drawText(
                        textMeasurer = textMeasurer,
                        text = String.format("%02d:%02d", mins, secs),
                        topLeft = Offset(x + 3f, 3f),
                        style = labelStyle,
                    )
                }
            }

            markers.forEach { marker ->
                val mx = (marker.timeMs / 1000f) * pxPerSecPx
                if (mx in 0f..size.width) {
                    val c = if (marker.isBeatMarker) Color(0xFFA855F7) else Color(0xFF38BDF8)
                    val cy = size.height - 6f
                    val r = 4.5f
                    val diamond = Path().apply {
                        moveTo(mx, cy - r)
                        lineTo(mx + r, cy)
                        lineTo(mx, cy + r)
                        lineTo(mx - r, cy)
                        close()
                    }
                    drawPath(diamond, color = c)
                }
            }

            drawLine(
                color = Color(0xFF282E3E),
                start = Offset(0f, size.height - 1f),
                end = Offset(size.width, size.height - 1f),
                strokeWidth = 1f,
            )
        }

        // Playhead Diamond Cap on Ruler
        val playheadOffsetDp = pxPerSecDp * (playheadMs / 1000f)
        Canvas(
            modifier = Modifier
                .offset(x = playheadOffsetDp - 7.dp, y = 2.dp)
                .size(14.dp),
        ) {
            val path = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width, size.height * 0.55f)
                lineTo(size.width / 2f, size.height)
                lineTo(0f, size.height * 0.55f)
                close()
            }
            drawPath(
                path = path,
                brush = Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF8B5CF6))),
            )
        }
    }
}

@Composable
private fun TimelineTrackRailCell(
    track: TimelineTrack,
    isSelected: Boolean,
    height: Dp,
    onSelectTrack: () -> Unit,
    onRenameTrack: () -> Unit,
    onToggleFlag: (String) -> Unit,
    onMoveTrack: (Int) -> Unit,
    onDeleteTrack: () -> Unit = {},
    onClearSoloMute: () -> Unit = {},
) {
    var menuOpen by remember { mutableStateOf(false) }
    val accentColor = when (track.type) {
        TrackType.VIDEO, TrackType.IMAGE -> Color(0xFF8B5CF6)
        TrackType.AUDIO -> Color(0xFF38BDF8)
        TrackType.TEXT -> Color(0xFFC084FC)
        TrackType.OVERLAY -> Color(0xFF34D399)
        TrackType.EFFECT -> Color(0xFFFBBF24)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(if (isSelected) Color(0xFF1E2331) else Color(0xFF141822))
            .clickable { onSelectTrack() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(accentColor),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 6.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = track.name,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (track.hidden) Color(0xFF64748B) else Color(0xFFE2E8F0),
                    modifier = Modifier.weight(1f),
                )
                if (track.locked) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Locked", modifier = Modifier.size(10.dp), tint = Color(0xFFF59E0B))
                } else if (track.hidden) {
                    Icon(Icons.Rounded.VisibilityOff, contentDescription = "Hidden", modifier = Modifier.size(10.dp), tint = Color(0xFF94A3B8))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    RailPill(
                        label = "M",
                        active = track.muted,
                        activeColor = Color(0xFFEF4444),
                        onClick = { onToggleFlag("MUTE") },
                    )
                    RailPill(
                        label = "S",
                        active = track.solo,
                        activeColor = accentColor,
                        onClick = { onToggleFlag("SOLO") },
                    )
                }
                Box {
                    Icon(
                        Icons.Rounded.MoreVert,
                        contentDescription = "Track options",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { menuOpen = true },
                    )
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(if (track.hidden) "Show Track" else "Hide Track") },
                            onClick = { menuOpen = false; onToggleFlag("HIDE") },
                        )
                        DropdownMenuItem(
                            text = { Text(if (track.locked) "Unlock Track" else "Lock Track") },
                            onClick = { menuOpen = false; onToggleFlag("LOCK") },
                        )
                        DropdownMenuItem(
                            text = { Text("Move Up") },
                            onClick = { menuOpen = false; onMoveTrack(-1) },
                        )
                        DropdownMenuItem(
                            text = { Text("Move Down") },
                            onClick = { menuOpen = false; onMoveTrack(1) },
                        )
                        DropdownMenuItem(
                            text = { Text("Rename Track") },
                            onClick = { menuOpen = false; onRenameTrack() },
                        )
                        DropdownMenuItem(
                            text = { Text("Clear All Solo/Mute") },
                            onClick = { menuOpen = false; onClearSoloMute() },
                        )
                        DropdownMenuItem(
                            text = { Text(if (track.id == "track_v1") "Primary Video (Locked)" else "Delete Track") },
                            enabled = track.id != "track_v1",
                            onClick = { menuOpen = false; onDeleteTrack() },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RailPill(
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(width = 20.dp, height = 18.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) activeColor.copy(alpha = 0.28f) else Color(0xFF1F2433))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            fontWeight = FontWeight.Bold,
            color = if (active) Color.White else Color(0xFF94A3B8),
        )
    }
}

@Composable
private fun TimelineTrackLane(
    track: TimelineTrack,
    laneIndex: Int,
    clips: List<TimelineClip>,
    assetByUri: Map<String, MediaAssetEntity>,
    filmstripsByUri: Map<String, List<String>>,
    json: Json,
    markers: List<com.example.core.model.TimelineMarker>,
    selectedClipIds: Set<String>,
    isSelectedTrack: Boolean,
    showWaveforms: Boolean,
    laneWidth: Dp,
    laneHeight: Dp,
    pxPerSecDp: Dp,
    pxPerSecPx: Float,
    onSelectTrack: () -> Unit,
    onSelectClip: (String) -> Unit,
    onTrimClip: (clipId: String, deltaStartMs: Long, deltaEndMs: Long) -> Unit,
) {
    val context = LocalContext.current
    val kairoColors = LocalKairoColors.current
    val laneBg = when {
        isSelectedTrack -> Color(0xFF161A26)
        laneIndex % 2 == 0 -> Color(0xFF10131B)
        else -> Color(0xFF12161F)
    }

    Box(
        modifier = Modifier
            .width(laneWidth)
            .height(laneHeight)
            .background(laneBg)
            .clickable { onSelectTrack() },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            markers.filter { it.isBeatMarker }.forEach { marker ->
                val x = (marker.timeMs / 1000f) * pxPerSecPx
                if (x in 0f..size.width) {
                    drawLine(
                        color = Color(0x228B5CF6),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1f,
                    )
                }
            }
        }

        clips.forEach { clip ->
            var dragStartPx by remember(clip.id, clip.startTimeMs) { mutableFloatStateOf(0f) }
            var dragEndPx by remember(clip.id, clip.durationMs) { mutableFloatStateOf(0f) }
            val startDeltaDp = with(LocalDensity.current) { dragStartPx.toDp() }
            val endDeltaDp = with(LocalDensity.current) { dragEndPx.toDp() }

            val startDp = (pxPerSecDp * (clip.startTimeMs / 1000f)) + startDeltaDp
            val baseW = (pxPerSecDp * (clip.durationMs / 1000f)).coerceAtLeast(48.dp)
            val clipW = (baseW - startDeltaDp + endDeltaDp).coerceAtLeast(44.dp)
            val isSelected = clip.id in selectedClipIds

            val waveform = remember(clip.mediaUri, assetByUri, showWaveforms) {
                if (!showWaveforms) emptyList()
                else {
                    val raw = clip.mediaUri?.let { assetByUri[it]?.waveformJson }
                    if (raw != null) runCatching { json.decodeFromString<List<Float>>(raw) }.getOrNull().orEmpty()
                    else emptyList()
                }
            }
            val filmstripFrames = clip.mediaUri?.let { filmstripsByUri[it] }.orEmpty()

            val baseColor = when (clip.mediaType) {
                TrackType.VIDEO -> Color(0xFF281F44)
                TrackType.IMAGE -> Color(0xFF232946)
                TrackType.OVERLAY -> Color(0xFF16352E)
                TrackType.AUDIO -> Color(0xFF11293B)
                TrackType.TEXT -> Color(0xFF392359)
                TrackType.EFFECT -> Color(0xFF3E2D13)
            }

            Box(
                modifier = Modifier
                    .offset(x = startDp.coerceAtLeast(0.dp))
                    .width(clipW)
                    .fillMaxHeight()
                    .padding(vertical = 3.dp, horizontal = 1.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(baseColor)
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = when {
                            isSelected -> MaterialTheme.colorScheme.secondary
                            clip.mediaType == TrackType.EFFECT -> Color(0x99FBBF24)
                            else -> Color(0x38CBD5E1)
                        },
                        shape = RoundedCornerShape(8.dp),
                    )
                    .clickable { onSelectClip(clip.id) }
                    .testTag("clip_${clip.id}"),
            ) {
                if (filmstripFrames.isNotEmpty() && clip.mediaType != TrackType.AUDIO && clip.mediaType != TrackType.TEXT && clip.mediaType != TrackType.EFFECT) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        filmstripFrames.forEach { framePath ->
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(File(framePath))
                                    .crossfade(false)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xA60D1017), Color(0x180D1017), Color(0xA60D1017)),
                                ),
                            ),
                    )
                }

                if (waveform.isNotEmpty()) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 6.dp)) {
                        val step = size.width / waveform.size.coerceAtLeast(1)
                        val midY = size.height / 2f
                        waveform.forEachIndexed { idx, amp ->
                            val halfH = (midY * amp.coerceIn(0.08f, 1f))
                            drawRect(
                                brush = Brush.verticalGradient(
                                    listOf(Color(0xFF7DD3FC), Color(0xFF38BDF8), Color(0xFF0284C7)),
                                ),
                                topLeft = Offset(idx * step, midY - halfH),
                                size = Size((step * 0.68f).coerceAtLeast(1.5f), halfH * 2f),
                            )
                        }
                    }
                }

                if (clip.keyframes.isNotEmpty() && clip.durationMs > 0L) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        clip.keyframes.forEach { kf ->
                            val frac = (kf.timeOffsetMs.toFloat() / clip.durationMs.toFloat()).coerceIn(0.04f, 0.96f)
                            val kx = size.width * frac
                            val ky = size.height - 7f
                            val r = 3.5f
                            val diamond = Path().apply {
                                moveTo(kx, ky - r)
                                lineTo(kx + r, ky)
                                lineTo(kx, ky + r)
                                lineTo(kx - r, ky)
                                close()
                            }
                            drawPath(diamond, color = Color(0xFFFBBF24))
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (isSelected) 16.dp else 8.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (clip.mediaType == TrackType.EFFECT) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xCCFBBF24))
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                            ) {
                                Text("ADJ", style = MaterialTheme.typography.labelSmall, color = Color(0xFF0B0E14), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            }
                        } else if (clip.transitionInName != "None") {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xCC8B5CF6))
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                            ) {
                                Text("⋈", style = MaterialTheme.typography.labelSmall, color = Color.White, fontSize = 9.sp)
                            }
                        }
                        Text(
                            text = clip.title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        when (clip.mediaType) {
                            TrackType.AUDIO -> Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(11.dp), tint = Color(0xFF7DD3FC))
                            TrackType.TEXT -> Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(11.dp), tint = Color(0xFFD8B4FE))
                            else -> Unit
                        }
                        if (clip.speed != 1f) {
                            Text("${clip.speed}x", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        if (clip.effects.isNotEmpty()) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(10.dp), tint = Color(0xFFC084FC))
                            Text("${clip.effects.size}FX", style = MaterialTheme.typography.labelSmall, color = Color(0xFFE9D5FF))
                        }
                        if (clip.keyframes.isNotEmpty()) {
                            Text("◆${clip.keyframes.size}", style = MaterialTheme.typography.labelSmall, color = kairoColors.warning)
                        }
                    }
                }

                if (isSelected && !track.locked) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(14.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.secondary)
                            .pointerInput(clip.id, pxPerSecPx) {
                                detectHorizontalDragGestures(
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        dragStartPx = (dragStartPx + dragAmount).coerceIn(-160f, 160f)
                                    },
                                    onDragEnd = {
                                        val deltaMs = ((dragStartPx / pxPerSecPx) * 1000f).roundToLong()
                                        dragStartPx = 0f
                                        if (abs(deltaMs) >= 40L) onTrimClip(clip.id, deltaMs, 0L)
                                    },
                                    onDragCancel = { dragStartPx = 0f },
                                )
                            }
                            .testTag("clip_trim_left_${clip.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(modifier = Modifier.width(2.dp).height(16.dp).background(Color(0xFF0B0E14), RoundedCornerShape(1.dp)))
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(14.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.secondary)
                            .pointerInput(clip.id, pxPerSecPx) {
                                detectHorizontalDragGestures(
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        dragEndPx = (dragEndPx + dragAmount).coerceIn(-160f, 160f)
                                    },
                                    onDragEnd = {
                                        val deltaMs = ((dragEndPx / pxPerSecPx) * 1000f).roundToLong()
                                        dragEndPx = 0f
                                        if (abs(deltaMs) >= 40L) onTrimClip(clip.id, 0L, deltaMs)
                                    },
                                    onDragCancel = { dragEndPx = 0f },
                                )
                            }
                            .testTag("clip_trim_right_${clip.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(modifier = Modifier.width(2.dp).height(16.dp).background(Color(0xFF0B0E14), RoundedCornerShape(1.dp)))
                    }
                }
            }
        }
    }
}
