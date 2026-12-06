package com.example.ui.screens

import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.CompositionPlayer
import androidx.media3.ui.PlayerView
import com.example.core.model.TimelineClip
import com.example.core.model.TimelineProjectDocument
import com.example.core.model.TimelineTrack
import com.example.core.model.TrackType
import com.example.data.local.MediaAssetEntity
import com.example.ui.components.KairoMetricBadge
import com.example.ui.components.formatTimecode
import com.example.ui.theme.LocalKairoColors
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import kotlin.math.abs

@OptIn(UnstableApi::class)
@Composable
fun StudioViewport(
    composition: Composition?,
    document: TimelineProjectDocument,
    playheadMs: Long,
    isPlaying: Boolean,
    useProxyPreview: Boolean,
    onTogglePlay: () -> Unit,
    onPlayStateChanged: (Boolean) -> Unit,
    onSeekMs: (Long) -> Unit,
    onToggleSideBySide: () -> Unit,
    onCompareSplitChange: (Float) -> Unit,
    onToggleProxy: () -> Unit,
    onImportVideoClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val kairoColors = LocalKairoColors.current
    var playerError by remember { mutableStateOf<String?>(null) }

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

    LaunchedEffect(compPlayer, isPlaying, document.totalDurationMs) {
        val player = compPlayer ?: return@LaunchedEffect
        while (isPlaying) {
            val pos = runCatching { player.currentPosition }.getOrDefault(playheadMs)
            onSeekMs(pos.coerceIn(0L, document.totalDurationMs))
            if (player.playbackState == Player.STATE_ENDED) {
                onPlayStateChanged(false)
                break
            }
            delay(48L)
        }
    }

    val aspect = (document.aspectRatio.widthRatio.toFloat() / document.aspectRatio.heightRatio.toFloat())
        .coerceIn(0.45f, 2.4f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, kairoColors.borderSubtle, MaterialTheme.shapes.medium)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Video Render Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(MaterialTheme.shapes.small)
                .background(Color(0xFF101217)),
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

                    // Side-by-side Before/After shader split guide
                    if (document.sideBySideCompare) {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val lineX = maxWidth * document.compareSplitFraction
                            Box(
                                modifier = Modifier
                                    .offset(x = lineX)
                                    .width(2.dp)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.secondary),
                            )
                            Text(
                                text = "ORIG | FX",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .background(Color(0xAA14161B), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    Text(
                        text = playerError ?: "Timeline Canvas Ready (${document.aspectRatio.label})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (playerError != null) {
                            "Hardware player reported a stream error; timeline edits & export remain intact."
                        } else {
                            "Import video, photo, audio, or add kinetic typography to preview live Media3 OpenGL rendering."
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
                        Text("Import Clip from Photo Picker")
                    }
                }
            }

            // Live Beat Indicator Chip for AMV sync
            val nearBeat = document.markers.any { it.isBeatMarker && abs(it.timeMs - playheadMs) < 90L }
            if (nearBeat) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                ) {
                    KairoMetricBadge("BEAT HIT", accent = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // Transport Controls + Timecode + Proxy & Compare toggles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                IconButton(
                    onClick = {
                        if (composition != null) onTogglePlay()
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_play_pause_button"),
                ) {
                    Icon(
                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                        tint = MaterialTheme.colorScheme.secondary,
                    )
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

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = formatTimecode(playheadMs, document.targetFps),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    text = "/ ${formatTimecode(document.totalDurationMs, document.targetFps)} • ${document.targetFps}fps",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = useProxyPreview,
                    onClick = onToggleProxy,
                    label = { Text("540p") },
                    modifier = Modifier.testTag("toggle_proxy_preview_chip"),
                )
                IconButton(
                    onClick = onToggleSideBySide,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("toggle_side_by_side_button"),
                ) {
                    Icon(
                        Icons.Rounded.Compare,
                        contentDescription = "Side-by-side shader compare",
                        tint = if (document.sideBySideCompare) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (document.sideBySideCompare) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Wipe Split", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = document.compareSplitFraction,
                    onValueChange = onCompareSplitChange,
                    valueRange = 0.1f..0.9f,
                    modifier = Modifier.weight(1f).testTag("compare_split_slider"),
                )
            }
        }
    }
}

@Composable
fun MultiTrackTimelineView(
    document: TimelineProjectDocument,
    assets: List<MediaAssetEntity>,
    playheadMs: Long,
    selectedClipIds: Set<String>,
    selectedTrackId: String,
    zoom: Float,
    multiSelectMode: Boolean,
    onSeekMs: (Long) -> Unit,
    onZoomChange: (Float) -> Unit,
    onSelectClip: (String) -> Unit,
    onSelectTrack: (String) -> Unit,
    onToggleTrackFlag: (trackId: String, flag: String) -> Unit,
    onMoveTrack: (trackId: String, direction: Int) -> Unit,
    onAddTrack: (TrackType) -> Unit,
    onToggleMultiSelect: () -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    val json = remember { Json { ignoreUnknownKeys = true } }
    val assetByUri = remember(assets) { assets.associateBy { it.uriString } }
    val pxPerSecDp: Dp = (52f * zoom).dp
    val totalSec = (document.totalDurationMs / 1000f).coerceAtLeast(5f)
    val trackScroll = rememberScrollState()
    var addTrackMenuOpen by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, kairoColors.borderSubtle),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Timeline Scrubber + Zoom + Multi-Select + Add Track
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Timeline (${document.clips.size} clips)", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = multiSelectMode,
                        onClick = onToggleMultiSelect,
                        label = { Text(if (multiSelectMode) "Multi (${selectedClipIds.size})" else "Select") },
                        modifier = Modifier.testTag("timeline_multiselect_chip"),
                    )
                    Box {
                        FilterChip(
                            selected = false,
                            onClick = { addTrackMenuOpen = true },
                            label = { Text("+ Track") },
                            modifier = Modifier.testTag("timeline_add_track_chip"),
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

            // Playhead Scrubber & Zoom row
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Playhead", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                Slider(
                    value = playheadMs.toFloat().coerceIn(0f, document.totalDurationMs.toFloat()),
                    onValueChange = { onSeekMs(it.toLong()) },
                    valueRange = 0f..document.totalDurationMs.toFloat().coerceAtLeast(1000f),
                    modifier = Modifier.weight(1f).testTag("timeline_playhead_slider"),
                )
                Text("Zoom", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = zoom,
                    onValueChange = onZoomChange,
                    valueRange = 0.4f..2.6f,
                    modifier = Modifier.width(86.dp).testTag("timeline_zoom_slider"),
                )
            }

            // Beat / Timeline Markers Strip
            if (document.markers.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    document.markers.take(24).forEach { marker ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (marker.isBeatMarker) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            modifier = Modifier.clickable { onSeekMs(marker.timeMs) },
                        ) {
                            Text(
                                text = "${marker.label} ${formatTimecode(marker.timeMs, document.targetFps)}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }

            // Multi-Track Lanes
            val orderedTracks = remember(document.tracks) { document.tracks.sortedBy { it.orderIndex } }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                orderedTracks.forEach { track ->
                    val trackClips = document.clips.filter { it.trackId == track.id }.sortedBy { it.startTimeMs }
                    TimelineTrackRow(
                        track = track,
                        clips = trackClips,
                        assetByUri = assetByUri,
                        json = json,
                        selectedClipIds = selectedClipIds,
                        isSelectedTrack = track.id == selectedTrackId,
                        totalSec = totalSec,
                        pxPerSecDp = pxPerSecDp,
                        playheadMs = playheadMs,
                        scrollState = trackScroll,
                        onSelectTrack = { onSelectTrack(track.id) },
                        onSelectClip = onSelectClip,
                        onToggleFlag = { flag -> onToggleTrackFlag(track.id, flag) },
                        onMoveTrack = { dir -> onMoveTrack(track.id, dir) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineTrackRow(
    track: TimelineTrack,
    clips: List<TimelineClip>,
    assetByUri: Map<String, MediaAssetEntity>,
    json: Json,
    selectedClipIds: Set<String>,
    isSelectedTrack: Boolean,
    totalSec: Float,
    pxPerSecDp: Dp,
    playheadMs: Long,
    scrollState: androidx.compose.foundation.ScrollState,
    onSelectTrack: () -> Unit,
    onSelectClip: (String) -> Unit,
    onToggleFlag: (String) -> Unit,
    onMoveTrack: (Int) -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    val laneWidth = (pxPerSecDp * totalSec).coerceAtLeast(240.dp)
    val playheadOffsetDp = pxPerSecDp * (playheadMs / 1000f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(
                if (isSelectedTrack) MaterialTheme.colorScheme.surfaceVariant
                else MaterialTheme.colorScheme.background
            )
            .border(
                1.dp,
                if (isSelectedTrack) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else kairoColors.borderSubtle,
                MaterialTheme.shapes.small,
            )
            .clickable { onSelectTrack() }
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Track Header Controls
        Column(
            modifier = Modifier.width(108.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = track.name,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (track.hidden) kairoColors.textMuted else MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                MiniTrackIconBtn(
                    icon = if (track.locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    active = track.locked,
                    desc = "Lock track",
                    onClick = { onToggleFlag("LOCK") },
                )
                MiniTrackIconBtn(
                    icon = if (track.hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    active = track.hidden,
                    desc = "Hide track",
                    onClick = { onToggleFlag("HIDE") },
                )
                MiniTrackIconBtn(
                    icon = if (track.muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                    active = track.muted,
                    desc = "Mute track",
                    onClick = { onToggleFlag("MUTE") },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "SOLO",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (track.solo) MaterialTheme.colorScheme.secondary else kairoColors.textMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { onToggleFlag("SOLO") }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                )
                Icon(
                    Icons.Rounded.ArrowUpward,
                    contentDescription = "Move track up",
                    modifier = Modifier.size(16.dp).clickable { onMoveTrack(-1) },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    Icons.Rounded.ArrowDownward,
                    contentDescription = "Move track down",
                    modifier = Modifier.size(16.dp).clickable { onMoveTrack(1) },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Scrollable Clip Strip
        Box(
            modifier = Modifier
                .weight(1f)
                .height(56.dp)
                .horizontalScroll(scrollState)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF12141A)),
        ) {
            Box(modifier = Modifier.width(laneWidth).fillMaxHeight()) {
                clips.forEach { clip ->
                    val startDp = pxPerSecDp * (clip.startTimeMs / 1000f)
                    val clipW = (pxPerSecDp * (clip.durationMs / 1000f)).coerceAtLeast(48.dp)
                    val isSelected = clip.id in selectedClipIds
                    val waveform = remember(clip.mediaUri, assetByUri) {
                        val raw = clip.mediaUri?.let { assetByUri[it]?.waveformJson }
                        if (raw != null) runCatching { json.decodeFromString<List<Float>>(raw) }.getOrNull().orEmpty()
                        else emptyList()
                    }
                    val clipColor = when (clip.mediaType) {
                        TrackType.VIDEO -> MaterialTheme.colorScheme.primaryContainer
                        TrackType.AUDIO -> MaterialTheme.colorScheme.secondaryContainer
                        TrackType.TEXT -> Color(0xFF3E2C66)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }

                    Box(
                        modifier = Modifier
                            .offset(x = startDp)
                            .width(clipW)
                            .fillMaxHeight()
                            .padding(vertical = 3.dp, horizontal = 1.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(clipColor)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.secondary else kairoColors.borderSubtle,
                                shape = RoundedCornerShape(6.dp),
                            )
                            .clickable { onSelectClip(clip.id) }
                            .testTag("clip_${clip.id}"),
                    ) {
                        // Audio waveform visualization bars
                        if (waveform.isNotEmpty()) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 6.dp)) {
                                val step = size.width / waveform.size.coerceAtLeast(1)
                                waveform.forEachIndexed { idx, amp ->
                                    val barH = (size.height * amp.coerceIn(0.08f, 1f))
                                    drawRect(
                                        color = Color(0x8838BDF8),
                                        topLeft = Offset(idx * step, (size.height - barH) / 2f),
                                        size = Size((step * 0.65f).coerceAtLeast(1.5f), barH),
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = clip.title,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (clip.mediaType == TrackType.AUDIO) {
                                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(11.dp))
                                }
                                if (clip.speed != 1f) {
                                    Text("${clip.speed}x", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                if (clip.effects.isNotEmpty()) {
                                    Text("${clip.effects.size}FX", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                if (clip.keyframes.isNotEmpty()) {
                                    Text("◆${clip.keyframes.size}", style = MaterialTheme.typography.labelSmall, color = kairoColors.warning)
                                }
                            }
                        }
                    }
                }

                // Vertical Playhead Needle
                Box(
                    modifier = Modifier
                        .offset(x = playheadOffsetDp)
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.secondary),
                )
            }
        }
    }
}

@Composable
private fun MiniTrackIconBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    desc: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = desc,
            modifier = Modifier.size(15.dp),
            tint = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
