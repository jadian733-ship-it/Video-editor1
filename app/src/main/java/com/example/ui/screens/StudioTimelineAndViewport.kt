package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.example.core.model.WorkspaceDensityMode
import com.example.data.local.MediaAssetEntity
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalKairoColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

fun formatShortTimecode(ms: Long): String {
    val safeSec = (ms.coerceAtLeast(0L) / 1000L)
    val mins = safeSec / 60L
    val secs = safeSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

@OptIn(UnstableApi::class)
@Composable
fun StudioViewport(
    composition: Composition?,
    document: TimelineProjectDocument,
    assets: List<MediaAssetEntity>,
    playheadMsFlow: StateFlow<Long>,
    isPlaying: Boolean,
    useProxyPreview: Boolean,
    showSafeMargins: Boolean,
    densityMode: WorkspaceDensityMode = WorkspaceDensityMode.STANDARD,
    onTogglePlay: () -> Unit,
    onPlayStateChanged: (Boolean) -> Unit,
    onSeekMs: (Long) -> Unit,
    onPlaybackTickMs: (Long) -> Unit = onSeekMs,
    onToggleLoop: () -> Unit,
    onToggleSideBySide: () -> Unit,
    onCompareSplitChange: (Float) -> Unit,
    onToggleProxy: () -> Unit,
    onToggleSafeMargins: () -> Unit,
    onImportVideoClick: () -> Unit,
    stageHeight: Dp = 240.dp,
    isFullscreen: Boolean = false,
    onToggleFullscreen: () -> Unit = {},
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    hasSelectedClip: Boolean = false,
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onAddKeyframeClick: () -> Unit = {},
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
                compPlayer.seekTo(playheadMsFlow.value.coerceAtLeast(0L))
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
            val pos = runCatching { player.currentPosition }.getOrDefault(playheadMsFlow.value)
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
                onPlaybackTickMs(loopStart)
            } else {
                onPlaybackTickMs(pos.coerceIn(0L, document.totalDurationMs))
                if (player.playbackState == Player.STATE_ENDED) {
                    onPlayStateChanged(false)
                    break
                }
            }
            delay(33L)
        }
    }

    // Debounced scrub-seek when paused so dragging the time ruler is silky-smooth without flooding Media3
    LaunchedEffect(compPlayer, isPlaying, composition) {
        if (!isPlaying && compPlayer != null && composition != null) {
            var lastSeeked = -1L
            playheadMsFlow.collectLatest { targetMs ->
                val clamped = targetMs.coerceAtLeast(0L)
                if (clamped != lastSeeked) {
                    if (lastSeeked >= 0L) delay(16L)
                    lastSeeked = clamped
                    runCatching { compPlayer.seekTo(clamped) }
                }
            }
        }
    }

    val aspect = (document.aspectRatio.widthRatio.toFloat() / document.aspectRatio.heightRatio.toFloat())
        .coerceIn(0.45f, 2.4f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(kairoColors.editorBg),
    ) {
        // Clean CapCut Center Video Stage (Zero clutter, crisp aspect-locked canvas)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(stageHeight)
                .background(kairoColors.editorBg),
            contentAlignment = Alignment.Center,
        ) {
            if (composition != null && compPlayer != null && playerError == null) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(aspect, matchHeightConstraintsFirst = true)
                        .background(Color.Black),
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
                                color = Color(0x8800E5FF),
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
                                    .background(kairoColors.kairoCyan),
                            )
                            Box(
                                modifier = Modifier
                                    .offset(x = lineX - 10.dp, y = (maxHeight / 2) - 14.dp)
                                    .size(width = 22.dp, height = 28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(kairoColors.kairoCyan),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("⇄", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF07090C))
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(aspect, matchHeightConstraintsFirst = true)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF131419))
                        .clickable { onImportVideoClick() }
                        .testTag("viewport_import_media_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    IsolatedViewportTextFallback(
                        playheadMsFlow = playheadMsFlow,
                        clips = document.clips,
                        fallbackLabel = playerError ?: "Tap to add clips",
                        pillBg = kairoColors.editorPill,
                        accentTint = kairoColors.kairoCyan,
                    )
                }
            }

            if (densityMode == WorkspaceDensityMode.EXPERT) {
                AdvancedViewportHud(
                    playheadMsFlow = playheadMsFlow,
                    fps = document.targetFps,
                    ratioLabel = document.aspectRatio.label,
                    useProxy = useProxyPreview,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 8.dp),
                )
            }
        }

        // Exact CapCut Transport Bar: Fullscreen (left) | Play/Pause (center) | Keyframe, Undo, Redo (right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onToggleFullscreen,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("viewport_fullscreen_button"),
            ) {
                Icon(
                    if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                    contentDescription = if (isFullscreen) "Exit fullscreen preview" else "Fullscreen preview",
                    tint = Color.White,
                    modifier = Modifier.size(21.dp),
                )
            }

            IconButton(
                onClick = { if (composition != null) onTogglePlay() },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_play_pause_button"),
            ) {
                Icon(
                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onAddKeyframeClick,
                    enabled = hasSelectedClip,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("transport_keyframe_button"),
                ) {
                    val tint = if (hasSelectedClip) Color.White else Color(0xFF52545C)
                    Canvas(modifier = Modifier.size(20.dp)) {
                        val cx = size.width * 0.44f
                        val cy = size.height * 0.54f
                        val r = size.minDimension * 0.30f
                        val diamond = Path().apply {
                            moveTo(cx, cy - r)
                            lineTo(cx + r, cy)
                            lineTo(cx, cy + r)
                            lineTo(cx - r, cy)
                            close()
                        }
                        drawPath(diamond, color = tint, style = Stroke(width = 3f))
                        // Tiny '+' in top right
                        val px = size.width * 0.78f
                        val py = size.height * 0.24f
                        val pr = 4f
                        drawLine(tint, Offset(px - pr, py), Offset(px + pr, py), strokeWidth = 2.6f)
                        drawLine(tint, Offset(px, py - pr), Offset(px, py + pr), strokeWidth = 2.6f)
                    }
                }
                IconButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_undo_button"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo",
                        tint = if (canUndo) Color.White else Color(0xFF52545C),
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = onRedo,
                    enabled = canRedo,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_redo_button"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = "Redo",
                        tint = if (canRedo) Color.White else Color(0xFF52545C),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun IsolatedViewportTextFallback(
    playheadMsFlow: StateFlow<Long>,
    clips: List<TimelineClip>,
    fallbackLabel: String,
    pillBg: Color,
    accentTint: Color,
) {
    val playheadMs by playheadMsFlow.collectAsStateWithLifecycle()
    val activeText = remember(clips, playheadMs) {
        clips.firstOrNull {
            it.mediaType == TrackType.TEXT && playheadMs in it.startTimeMs..(it.startTimeMs + it.durationMs)
        }
    }
    if (activeText != null) {
        Text(
            text = activeText.textConfig?.text ?: activeText.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
    } else {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(pillBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = accentTint)
            }
            Text(
                text = fallbackLabel,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF9CA3AF),
            )
        }
    }
}

@Composable
private fun AdvancedViewportHud(
    playheadMsFlow: StateFlow<Long>,
    fps: Int,
    ratioLabel: String,
    useProxy: Boolean,
    modifier: Modifier = Modifier,
) {
    val playheadMs by playheadMsFlow.collectAsStateWithLifecycle()
    val sec = playheadMs / 1000L
    val msRem = (playheadMs % 1000L) / 10L
    val tc = String.format(Locale.US, "%02d:%02d.%02d", sec / 60L, sec % 60L, msRem)
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color(0xAA0A0D12),
        border = BorderStroke(1.dp, Color(0x4400E5FF)),
        modifier = modifier,
    ) {
        Text(
            text = "$ratioLabel • ${fps}fps • ${if (useProxy) "540p" else "HD"} • $tc",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.5.sp,
            ),
            color = Color(0xFF00E5FF),
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun MultiTrackTimelineView(
    document: TimelineProjectDocument,
    assets: List<MediaAssetEntity>,
    filmstripsByUri: Map<String, List<String>>,
    playheadMsFlow: StateFlow<Long>,
    selectedClipIds: Set<String>,
    selectedTrackId: String,
    zoom: Float,
    trackHeightTier: TrackHeightTier,
    showWaveforms: Boolean,
    multiSelectMode: Boolean,
    densityMode: WorkspaceDensityMode = WorkspaceDensityMode.STANDARD,
    useProxyPreview: Boolean = false,
    showSafeMargins: Boolean = false,
    onSeekMs: (Long) -> Unit,
    onScrubMs: (Long) -> Unit = onSeekMs,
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
    onToggleProxy: () -> Unit = {},
    onToggleSafeMargins: () -> Unit = {},
    onToggleSideBySide: () -> Unit = {},
    onZoomFit: () -> Unit = {},
    onSplitAllTracks: () -> Unit = {},
    onJumpMarker: (Boolean) -> Unit = {},
    onSnapPlayheadBeat: () -> Unit = {},
    onDeleteMarker: (String) -> Unit = {},
    onDeleteTrack: (String) -> Unit = {},
    onClearSoloMute: () -> Unit = {},
    onImportMediaClick: () -> Unit = {},
    onImportAudioClick: () -> Unit = {},
    onAddTextClick: () -> Unit = {},
    onOpenCoverDialog: () -> Unit = {},
    onOpenKairoOrb: () -> Unit = {},
    onOpenTransitionForClip: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val kairoColors = LocalKairoColors.current
    val density = LocalDensity.current
    val json = remember { Json { ignoreUnknownKeys = true } }
    val assetByUri = remember(assets) { assets.associateBy { it.uriString } }
    val clipsByTrack = remember(document.clips) {
        document.clips.groupBy { it.trackId }.mapValues { (_, list) -> list.sortedBy { it.startTimeMs } }
    }
    val beatMarkers = remember(document.markers) { document.markers.filter { it.isBeatMarker } }
    val pxPerSecDp: Dp = (58f * zoom).dp
    val pxPerSecPx = with(density) { pxPerSecDp.toPx() }.coerceAtLeast(12f)
    val totalSec = (document.totalDurationMs / 1000f).coerceAtLeast(10f)
    val laneWidth = (pxPerSecDp * totalSec).coerceAtLeast(360.dp) + 90.dp
    val trackHorizScroll = rememberScrollState()
    val trackVertScroll = rememberScrollState()

    // Order CapCut timeline top-to-bottom; in Easy mode hide empty Overlay/Adjustment tracks for zero clutter
    val orderedTracks = remember(document.tracks, clipsByTrack, densityMode) {
        val priority = { t: TimelineTrack ->
            when {
                t.id == "track_v1" || t.type == TrackType.VIDEO -> 0
                t.type == TrackType.OVERLAY -> 1
                t.type == TrackType.AUDIO -> 2
                t.type == TrackType.TEXT -> 3
                else -> 4
            }
        }
        val filtered = if (densityMode == WorkspaceDensityMode.BEGINNER) {
            document.tracks.filter { tr ->
                tr.id == "track_v1" || tr.id == "track_a1" || tr.id == "track_text" ||
                    clipsByTrack[tr.id].orEmpty().isNotEmpty()
            }
        } else {
            document.tracks
        }
        filtered.sortedWith(compareBy(priority, { it.orderIndex }))
    }

    val gutterWidth = if (densityMode == WorkspaceDensityMode.BEGINNER) 54.dp else 60.dp
    val trackSpacing = if (densityMode == WorkspaceDensityMode.EXPERT) 5.dp else 6.dp
    val heightScale = when {
        densityMode != WorkspaceDensityMode.EXPERT -> 1.0f
        trackHeightTier == TrackHeightTier.COMPACT -> 0.84f
        trackHeightTier == TrackHeightTier.EXPANDED -> 1.24f
        else -> 1.0f
    }
    val heightForTrack: (TimelineTrack) -> Dp = { tr ->
        val base = if (tr.id == "track_v1" || tr.type == TrackType.VIDEO) 56.dp else 40.dp
        (base.value * heightScale).dp
    }

    val coverThumb = remember(document.clips, filmstripsByUri, assetByUri) {
        val firstVisual = document.clips.firstOrNull {
            (it.mediaType == TrackType.VIDEO || it.mediaType == TrackType.IMAGE) && !it.mediaUri.isNullOrBlank()
        }
        val uri = firstVisual?.mediaUri
        uri?.let { filmstripsByUri[it]?.firstOrNull() }
            ?: uri?.let { assetByUri[it]?.thumbnailPath }
            ?: uri
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(kairoColors.editorBg),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky CapCut Timecode + Ruler Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .background(kairoColors.editorBg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .width(gutterWidth + 24.dp)
                        .padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    CapCutPlayheadTimecode(playheadMsFlow = playheadMsFlow)
                    Text(
                        text = "/ ${formatShortTimecode(document.totalDurationMs)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                        ),
                        color = Color(0xFF7D808A),
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .horizontalScroll(trackHorizScroll),
                ) {
                    CapCutTimeRuler(
                        height = 26.dp,
                        laneWidth = laneWidth,
                        totalDurationMs = document.totalDurationMs,
                        pxPerSecPx = pxPerSecPx,
                        zoom = zoom,
                        markers = document.markers,
                        onScrubMs = onScrubMs,
                    )
                }
            }

            // Advanced Editing Mode: Pro NLE Workstation Control Strip directly above tracks
            if (densityMode == WorkspaceDensityMode.EXPERT) {
                ProNleTimelineToolbarStrip(
                    snapEnabled = document.snapEnabled,
                    multiSelectMode = multiSelectMode,
                    loopEnabled = document.loopEnabled,
                    showWaveforms = showWaveforms,
                    showSafeMargins = showSafeMargins,
                    useProxyPreview = useProxyPreview,
                    sideBySideCompare = document.sideBySideCompare,
                    trackHeightLabel = trackHeightTier.label,
                    onToggleSnap = onToggleSnap,
                    onToggleMultiSelect = onToggleMultiSelect,
                    onAddTrack = { onAddTrack(TrackType.VIDEO) },
                    onSplitAll = onSplitAllTracks,
                    onToggleLoop = onToggleLoop,
                    onToggleWaveforms = onToggleWaveforms,
                    onCycleTrackHeight = onCycleTrackHeight,
                    onToggleSafeMargins = onToggleSafeMargins,
                    onToggleProxy = onToggleProxy,
                    onToggleSideBySide = onToggleSideBySide,
                    onZoomFit = onZoomFit,
                )
            }

            // Tracks Body (Synchronized Vertical Scroll + Left Gutter + Horizontally Scrollable Lanes)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(trackVertScroll)
                        .padding(top = 8.dp, bottom = 12.dp),
                ) {
                    // Fixed Left Gutter
                    Column(
                        modifier = Modifier.width(gutterWidth),
                        verticalArrangement = Arrangement.spacedBy(trackSpacing),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        orderedTracks.forEach { track ->
                            CapCutTrackGutterCell(
                                track = track,
                                height = heightForTrack(track),
                                coverThumb = coverThumb,
                                isSelected = track.id == selectedTrackId,
                                onSelectTrack = { onSelectTrack(track.id) },
                                onToggleFlag = { flag -> onToggleTrackFlag(track.id, flag) },
                                onOpenCoverDialog = onOpenCoverDialog,
                                onImportOverlay = onImportMediaClick,
                                onImportAudio = onImportAudioClick,
                                onAddTextClick = onAddTextClick,
                            )
                        }
                    }

                    // Horizontally Scrollable Lanes + GPU-Translated Playhead Needle (Zero Re-layout!)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(trackHorizScroll),
                    ) {
                        val totalTracksHeight = orderedTracks.fold(0.dp) { acc, tr -> acc + heightForTrack(tr) } +
                            (trackSpacing * (orderedTracks.size - 1).coerceAtLeast(0))

                        Box(
                            modifier = Modifier
                                .width(laneWidth)
                                .height(totalTracksHeight.coerceAtLeast(180.dp)),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(trackSpacing)) {
                                orderedTracks.forEach { track ->
                                    val trackClips = clipsByTrack[track.id].orEmpty()
                                    CapCutTrackLane(
                                        track = track,
                                        clips = trackClips,
                                        beatMarkers = beatMarkers,
                                        assetByUri = assetByUri,
                                        filmstripsByUri = filmstripsByUri,
                                        json = json,
                                        selectedClipIds = selectedClipIds,
                                        showWaveforms = showWaveforms,
                                        laneWidth = laneWidth,
                                        laneHeight = heightForTrack(track),
                                        pxPerSecDp = pxPerSecDp,
                                        pxPerSecPx = pxPerSecPx,
                                        onSelectTrack = { onSelectTrack(track.id) },
                                        onSelectClip = onSelectClip,
                                        onTrimClip = onTrimClip,
                                        onImportMediaClick = onImportMediaClick,
                                        onImportAudioClick = onImportAudioClick,
                                        onAddTextClick = onAddTextClick,
                                        onOpenTransitionForClip = onOpenTransitionForClip,
                                    )
                                }
                            }

                            CapCutPlayheadLine(
                                playheadMsFlow = playheadMsFlow,
                                pxPerSecPx = pxPerSecPx,
                            )
                        }
                    }
                }

                // Floating Cyan-Glow Kairo AI Orb anchored on lower-left gutter
                Surface(
                    onClick = onOpenKairoOrb,
                    shape = CircleShape,
                    color = Color(0xFF1A1E26),
                    border = BorderStroke(1.5.dp, kairoColors.kairoCyan.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 10.dp, bottom = 36.dp)
                        .size(42.dp)
                        .shadow(8.dp, CircleShape, ambientColor = kairoColors.kairoCyan, spotColor = kairoColors.kairoCyan)
                        .testTag("timeline_kairo_orb_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = "Kairo AI & AMV tools",
                            tint = kairoColors.kairoCyan,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CapCutPlayheadTimecode(playheadMsFlow: StateFlow<Long>) {
    val playheadMs by playheadMsFlow.collectAsStateWithLifecycle()
    Text(
        text = formatShortTimecode(playheadMs),
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        color = Color.White,
    )
}

@Composable
private fun CapCutPlayheadLine(
    playheadMsFlow: StateFlow<Long>,
    pxPerSecPx: Float,
) {
    val playheadMs by playheadMsFlow.collectAsStateWithLifecycle()
    val halfWidthPx = with(LocalDensity.current) { 1.dp.toPx() }
    Box(
        modifier = Modifier
            .graphicsLayer {
                translationX = ((playheadMs / 1000f) * pxPerSecPx - halfWidthPx).coerceAtLeast(0f)
            }
            .width(2.dp)
            .fillMaxHeight()
            .background(Color.White),
    )
}

@Composable
private fun ProNleTimelineToolbarStrip(
    snapEnabled: Boolean,
    multiSelectMode: Boolean,
    loopEnabled: Boolean,
    showWaveforms: Boolean,
    showSafeMargins: Boolean,
    useProxyPreview: Boolean,
    sideBySideCompare: Boolean,
    trackHeightLabel: String,
    onToggleSnap: () -> Unit,
    onToggleMultiSelect: () -> Unit,
    onAddTrack: () -> Unit,
    onSplitAll: () -> Unit,
    onToggleLoop: () -> Unit,
    onToggleWaveforms: () -> Unit,
    onCycleTrackHeight: () -> Unit,
    onToggleSafeMargins: () -> Unit,
    onToggleProxy: () -> Unit,
    onToggleSideBySide: () -> Unit,
    onZoomFit: () -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF14161D))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProStripChip("Snap", snapEnabled, kairoColors.kairoCyan, onToggleSnap)
        ProStripChip("Multi", multiSelectMode, kairoColors.kairoCyan, onToggleMultiSelect)
        ProStripChip("Blade All", false, kairoColors.kairoCyan, onSplitAll)
        ProStripChip("+ Track", false, kairoColors.kairoCyan, onAddTrack)
        ProStripChip("Loop", loopEnabled, kairoColors.kairoCyan, onToggleLoop)
        ProStripChip("Waves", showWaveforms, kairoColors.audioTeal, onToggleWaveforms)
        ProStripChip("H: $trackHeightLabel", false, kairoColors.kairoCyan, onCycleTrackHeight)
        ProStripChip("Grid", showSafeMargins, kairoColors.kairoCyan, onToggleSafeMargins)
        ProStripChip("540p Proxy", useProxyPreview, kairoColors.kairoCyan, onToggleProxy)
        ProStripChip("Split View", sideBySideCompare, kairoColors.kairoCyan, onToggleSideBySide)
        ProStripChip("Fit", false, kairoColors.kairoCyan, onZoomFit)
    }
}

@Composable
private fun ProStripChip(
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        color = if (active) accent.copy(alpha = 0.2f) else Color(0xFF1E212B),
        border = BorderStroke(1.dp, if (active) accent else Color(0xFF2B2F3C)),
        modifier = Modifier.testTag("pro_strip_${label.lowercase().replace(" ", "_")}"),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) accent else Color(0xFFD1D5DB),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun CapCutTimeRuler(
    height: Dp,
    laneWidth: Dp,
    totalDurationMs: Long,
    pxPerSecPx: Float,
    zoom: Float,
    markers: List<com.example.core.model.TimelineMarker>,
    onScrubMs: (Long) -> Unit,
) {
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.5.sp,
            color = Color(0xFF7D808A),
        )
    }

    Box(
        modifier = Modifier
            .width(laneWidth)
            .height(height)
            .pointerInput(pxPerSecPx, totalDurationMs) {
                detectTapGestures { offset ->
                    val ms = ((offset.x / pxPerSecPx) * 1000f).roundToLong().coerceIn(0L, totalDurationMs)
                    onScrubMs(ms)
                }
            }
            .pointerInput(pxPerSecPx, totalDurationMs) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val ms = ((change.position.x / pxPerSecPx) * 1000f).roundToLong().coerceIn(0L, totalDurationMs)
                    onScrubMs(ms)
                }
            }
            .testTag("timeline_time_ruler"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val majorStepSec = when {
                zoom >= 2.0f -> 1
                zoom >= 0.9f -> 2
                else -> 4
            }
            val totalSeconds = (size.width / pxPerSecPx).toInt() + 1
            for (s in 0..totalSeconds) {
                val x = s * pxPerSecPx
                if (x > size.width) break
                val isMajor = s % majorStepSec == 0
                if (isMajor) {
                    val mins = s / 60
                    val secs = s % 60
                    drawText(
                        textMeasurer = textMeasurer,
                        text = String.format(Locale.US, "%02d:%02d", mins, secs),
                        topLeft = Offset(x + 2f, size.height * 0.25f),
                        style = labelStyle,
                    )
                } else {
                    drawCircle(
                        color = Color(0xFF4D505A),
                        radius = 2.2f,
                        center = Offset(x, size.height * 0.55f),
                    )
                }
            }

            markers.forEach { marker ->
                val mx = (marker.timeMs / 1000f) * pxPerSecPx
                if (mx in 0f..size.width) {
                    drawCircle(
                        color = if (marker.isBeatMarker) Color(0xFF00E5FF) else Color(0xFFFBBF24),
                        radius = 3.5f,
                        center = Offset(mx, size.height - 4f),
                    )
                }
            }
        }
    }
}

@Composable
private fun CapCutTrackGutterCell(
    track: TimelineTrack,
    height: Dp,
    coverThumb: String?,
    isSelected: Boolean,
    onSelectTrack: () -> Unit,
    onToggleFlag: (String) -> Unit,
    onOpenCoverDialog: () -> Unit,
    onImportOverlay: () -> Unit,
    onImportAudio: () -> Unit,
    onAddTextClick: () -> Unit,
) {
    val context = LocalContext.current
    var menuOpen by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height),
        contentAlignment = Alignment.Center,
    ) {
        if (track.id == "track_v1" || track.type == TrackType.VIDEO) {
            // CapCut Cover Thumbnail Tile
            Box(
                modifier = Modifier
                    .size(width = 44.dp, height = 52.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0xFF1F222A))
                    .clickable { onOpenCoverDialog() }
                    .testTag("timeline_cover_button"),
            ) {
                if (!coverThumb.isNullOrBlank()) {
                    val dataModel: Any = if (coverThumb.startsWith("content://") || coverThumb.startsWith("file://")) {
                        Uri.parse(coverThumb)
                    } else {
                        File(coverThumb)
                    }
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(dataModel).build(),
                        contentDescription = "Cover",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x77000000)),
                )
                Column(
                    modifier = Modifier.fillMaxSize().padding(3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                    Text(
                        text = "Cover",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                        color = Color.White,
                        maxLines = 1,
                    )
                }
            }
        } else {
            val iconTileBg = if (isSelected) Color(0xFF282B34) else Color(0xFF18191F)
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(iconTileBg)
                    .clickable {
                        onSelectTrack()
                        when (track.type) {
                            TrackType.OVERLAY -> onImportOverlay()
                            TrackType.AUDIO -> onToggleFlag("MUTE")
                            TrackType.TEXT -> onAddTextClick()
                            else -> menuOpen = true
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                when (track.type) {
                    TrackType.OVERLAY -> Icon(Icons.Rounded.Layers, contentDescription = "Overlay track", tint = Color(0xFF9CA3AF), modifier = Modifier.size(16.dp))
                    TrackType.AUDIO -> Icon(
                        if (track.muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Toggle audio track mute",
                        tint = if (track.muted) Color(0xFFF87171) else Color(0xFF9CA3AF),
                        modifier = Modifier.size(16.dp),
                    )
                    TrackType.TEXT -> Text("T", color = Color(0xFF9CA3AF), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    else -> Icon(Icons.Rounded.AutoAwesome, contentDescription = track.name, tint = Color(0xFFFBBF24), modifier = Modifier.size(15.dp))
                }
                if (track.locked) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.align(Alignment.TopEnd).size(9.dp))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text(if (track.muted) "Unmute Track" else "Mute Track") }, onClick = { menuOpen = false; onToggleFlag("MUTE") })
                    DropdownMenuItem(text = { Text(if (track.locked) "Unlock Track" else "Lock Track") }, onClick = { menuOpen = false; onToggleFlag("LOCK") })
                    if (track.type == TrackType.AUDIO) {
                        DropdownMenuItem(text = { Text("Add Audio Clip") }, onClick = { menuOpen = false; onImportAudio() })
                    }
                }
            }
        }
    }
}

@Composable
private fun CapCutTrackLane(
    track: TimelineTrack,
    clips: List<TimelineClip>,
    beatMarkers: List<com.example.core.model.TimelineMarker>,
    assetByUri: Map<String, MediaAssetEntity>,
    filmstripsByUri: Map<String, List<String>>,
    json: Json,
    selectedClipIds: Set<String>,
    showWaveforms: Boolean,
    laneWidth: Dp,
    laneHeight: Dp,
    pxPerSecDp: Dp,
    pxPerSecPx: Float,
    onSelectTrack: () -> Unit,
    onSelectClip: (String) -> Unit,
    onTrimClip: (clipId: String, deltaStartMs: Long, deltaEndMs: Long) -> Unit,
    onImportMediaClick: () -> Unit,
    onImportAudioClick: () -> Unit,
    onAddTextClick: () -> Unit,
    onOpenTransitionForClip: (String) -> Unit,
) {
    val context = LocalContext.current
    val kairoColors = LocalKairoColors.current
    val isPrimaryVideo = track.id == "track_v1" || track.type == TrackType.VIDEO

    Box(
        modifier = Modifier
            .width(laneWidth)
            .height(laneHeight)
            .clip(RoundedCornerShape(6.dp))
            .background(if (isPrimaryVideo) Color(0xFF121318) else Color(0xFF18191F))
            .clickable { onSelectTrack() },
    ) {
        if (clips.isEmpty() && track.type == TrackType.TEXT) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .clickable { onAddTextClick() }
                    .padding(horizontal = 12.dp)
                    .testTag("timeline_inline_add_text"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF7D808A), modifier = Modifier.size(15.dp))
                Text("Add text", style = MaterialTheme.typography.labelMedium, color = Color(0xFF7D808A))
            }
        }

        if (clips.isEmpty() && track.id == "track_a1") {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .clickable { onImportAudioClick() }
                    .padding(horizontal = 12.dp)
                    .testTag("timeline_inline_add_audio"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = kairoColors.kairoCyan, modifier = Modifier.size(14.dp))
                Text("Add audio", style = MaterialTheme.typography.labelMedium, color = Color(0xFF9CA3AF))
            }
        }

        if (clips.isEmpty() && isPrimaryVideo) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .clickable { onImportMediaClick() }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add video or photo", tint = Color(0xFF111216), modifier = Modifier.size(20.dp))
                }
                Text("Add video or photo", style = MaterialTheme.typography.labelMedium, color = Color(0xFF9CA3AF))
            }
        }

        clips.forEachIndexed { index, clip ->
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

            val clipBg = when (clip.mediaType) {
                TrackType.AUDIO -> kairoColors.audioTeal
                TrackType.TEXT -> Color(0xFF6D4AFF)
                TrackType.EFFECT -> Color(0xFFB45309)
                TrackType.OVERLAY -> Color(0xFF1E3A5F)
                else -> Color(0xFF232632)
            }

            Box(
                modifier = Modifier
                    .offset(x = startDp.coerceAtLeast(0.dp))
                    .width(clipW)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(if (isSelected) 8.dp else 5.dp))
                    .background(clipBg)
                    .border(
                        width = if (isSelected) 2.5.dp else 0.dp,
                        color = if (isSelected) Color.White else Color.Transparent,
                        shape = RoundedCornerShape(if (isSelected) 8.dp else 5.dp),
                    )
                    .clickable { onSelectClip(clip.id) }
                    .testTag("clip_${clip.id}"),
            ) {
                // Edge-to-Edge Filmstrip Frames for Video/Image/Overlay Clips
                if (filmstripFrames.isNotEmpty() && clip.mediaType != TrackType.AUDIO && clip.mediaType != TrackType.TEXT && clip.mediaType != TrackType.EFFECT) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        filmstripFrames.forEach { framePath ->
                            val req = remember(framePath, context) {
                                ImageRequest.Builder(context)
                                    .data(File(framePath))
                                    .size(144, 82)
                                    .crossfade(false)
                                    .build()
                            }
                            AsyncImage(
                                model = req,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                    }
                } else if (clip.mediaType != TrackType.AUDIO && clip.mediaUri != null && (clip.mediaType == TrackType.IMAGE || clip.mediaType == TrackType.OVERLAY || clip.mediaType == TrackType.VIDEO)) {
                    val req = remember(clip.mediaUri, context) {
                        ImageRequest.Builder(context)
                            .data(Uri.parse(clip.mediaUri))
                            .size(180, 120)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = req,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // CapCut Teal Audio Track Waveform + Beat Highlight Dots
                if (clip.mediaType == TrackType.AUDIO) {
                    val assetBeatOffsets = remember(clip.mediaUri, assetByUri) {
                        val raw = clip.mediaUri?.let { assetByUri[it]?.beatMarkersJson }
                        if (raw != null) runCatching { json.decodeFromString<List<Long>>(raw) }.getOrNull().orEmpty()
                        else emptyList()
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val bars = if (waveform.isNotEmpty()) waveform else List(36) { i ->
                            0.25f + 0.65f * kotlin.math.abs(kotlin.math.sin(i * 0.55f))
                        }
                        val step = size.width / bars.size.coerceAtLeast(1)
                        bars.forEachIndexed { idx, amp ->
                            val barH = size.height * amp.coerceIn(0.12f, 0.92f)
                            drawRect(
                                color = Color(0x66003A44),
                                topLeft = Offset(idx * step, size.height - barH),
                                size = Size((step * 0.72f).coerceAtLeast(2f), barH),
                            )
                        }

                        val clipDur = clip.durationMs.coerceAtLeast(1L).toFloat()
                        assetBeatOffsets.forEach { localMs ->
                            if (localMs in 0L..clip.durationMs) {
                                val bx = (localMs / clipDur) * size.width
                                drawCircle(Color(0xAA00E5FF), radius = 3.2f, center = Offset(bx, size.height - 5f))
                            }
                        }
                        beatMarkers.forEach { marker ->
                            val rel = marker.timeMs - clip.startTimeMs
                            if (rel in 0L..clip.durationMs) {
                                val bx = (rel / clipDur) * size.width
                                drawCircle(Color(0xFFFACC15), radius = 4.5f, center = Offset(bx, size.height - 6f))
                            }
                        }
                    }
                }

                // Clean Minimal Overlay Badges matching CapCut Screenshot 4
                if (isPrimaryVideo) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = if (isSelected) 16.dp else 5.dp, top = 4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0x99000000))
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1fs", clip.durationMs / 1000f),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = Color.White,
                        )
                        if (clip.audioMix.muted || track.muted) {
                            Icon(
                                Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(9.dp),
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(horizontal = if (isSelected) 16.dp else 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (clip.mediaType == TrackType.AUDIO) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                        }
                        Text(
                            text = clip.textConfig?.text ?: clip.title,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (clip.mediaType == TrackType.AUDIO && (clip.audioMix.voiceIsolated || clip.audioMix.voiceEffectName != "Original")) {
                            Text(
                                text = if (clip.audioMix.voiceEffectName != "Original") clip.audioMix.voiceEffectName else "VO",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                color = Color(0xFF07090C),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFFFACC15))
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                            )
                        }
                    }
                }

                // Pure White CapCut Left/Right Trim Handles when selected
                if (isSelected && !track.locked) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(13.dp)
                            .fillMaxHeight()
                            .background(Color.White)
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
                        Box(modifier = Modifier.width(2.5.dp).height(18.dp).background(Color(0xFF14161A), RoundedCornerShape(2.dp)))
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(13.dp)
                            .fillMaxHeight()
                            .background(Color.White)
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
                        Box(modifier = Modifier.width(2.5.dp).height(18.dp).background(Color(0xFF14161A), RoundedCornerShape(2.dp)))
                    }
                }
            }

            // CapCut White Transition Connector Square between adjacent primary video clips
            if (isPrimaryVideo && index < clips.lastIndex) {
                val seamDp = startDp + clipW
                Box(
                    modifier = Modifier
                        .offset(x = seamDp - 10.dp, y = (laneHeight - 20.dp) / 2)
                        .size(20.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFF14161A), RoundedCornerShape(4.dp))
                        .clickable { onOpenTransitionForClip(clips[index + 1].id) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("⋈", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF14161A))
                }
            }
        }

        // White Rounded '+' Append Media Button at the end of Primary Video Track (Screenshot 4 & 5)
        if (isPrimaryVideo && clips.isNotEmpty()) {
            val lastClip = clips.last()
            val endOffsetDp = pxPerSecDp * ((lastClip.startTimeMs + lastClip.durationMs) / 1000f) + 8.dp
            Box(
                modifier = Modifier
                    .offset(x = endOffsetDp, y = (laneHeight - 34.dp) / 2)
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White)
                    .clickable { onImportMediaClick() }
                    .testTag("timeline_end_plus_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Append video or photo", tint = Color(0xFF14161A), modifier = Modifier.size(20.dp))
            }
        }
    }
}
