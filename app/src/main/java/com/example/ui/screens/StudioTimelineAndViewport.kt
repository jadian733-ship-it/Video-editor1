package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.os.SystemClock
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.transformer.Composition
import androidx.media3.transformer.CompositionPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.model.EffectType
import com.example.core.model.KeyframeProperty
import com.example.core.model.TimelineClip
import com.example.core.model.TimelineProjectDocument
import com.example.core.model.TimelineTrack
import com.example.core.model.TrackHeightTier
import com.example.core.model.TrackType
import com.example.core.model.WorkspaceDensityMode
import com.example.core.timeline.TimelineEngine
import com.example.data.local.MediaAssetEntity
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalKairoColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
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
    var compPlayerError by remember { mutableStateOf<String?>(null) }

    val compPlayer = remember(context) {
        runCatching { CompositionPlayer.Builder(context).build() }.getOrNull()
    }
    val fallbackExoPlayer = remember(context) {
        runCatching { ExoPlayer.Builder(context).build() }.getOrNull()
    }

    DisposableEffect(compPlayer, fallbackExoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                compPlayerError = error.localizedMessage ?: "Preview engine switched to compatibility mode"
            }
        }
        compPlayer?.addListener(listener)
        onDispose {
            runCatching { compPlayer?.removeListener(listener) }
            runCatching { compPlayer?.release() }
            runCatching { fallbackExoPlayer?.release() }
        }
    }

    val visualPlaybackClips = remember(document.clips, document.tracks) {
        val hiddenIds = document.tracks.filter { it.hidden }.map { it.id }.toSet()
        document.clips
            .filter {
                it.trackId !in hiddenIds &&
                    (it.mediaType == TrackType.VIDEO || it.mediaType == TrackType.IMAGE || it.mediaType == TrackType.OVERLAY) &&
                    !it.mediaUri.isNullOrBlank()
            }
            .sortedBy { it.startTimeMs }
    }
    val audioPlaybackClips = remember(document.clips, document.tracks) {
        val mutedOrHidden = document.tracks.filter { it.hidden || it.muted }.map { it.id }.toSet()
        document.clips
            .filter { it.trackId !in mutedOrHidden && it.mediaType == TrackType.AUDIO && !it.mediaUri.isNullOrBlank() }
            .sortedBy { it.startTimeMs }
    }

    val useCompEngine = composition != null && compPlayer != null && compPlayerError == null
    val hasPlayableTimeline = document.clips.isNotEmpty() || composition != null

    // Bind CompositionPlayer whenever composition rebuilds
    LaunchedEffect(compPlayer, composition) {
        compPlayerError = null
        if (compPlayer != null && composition != null) {
            runCatching {
                compPlayer.stop()
                compPlayer.setComposition(composition)
                compPlayer.prepare()
                compPlayer.seekTo(playheadMsFlow.value.coerceAtLeast(0L))
                if (isPlaying) compPlayer.play()
            }.onFailure { err ->
                compPlayerError = err.localizedMessage ?: "Compatibility preview active"
            }
        }
    }

    // Track active clip transitions only when needed (no 30fps top-level recomposition!)
    var loadedFallbackUri by remember { mutableStateOf<String?>(null) }

    val playableEndMs = remember(document.clips, document.totalDurationMs) {
        if (document.clips.isNotEmpty()) {
            (document.clips.maxOfOrNull { it.startTimeMs + it.durationMs } ?: 0L).coerceAtLeast(100L)
        } else {
            document.totalDurationMs
        }
    }

    LaunchedEffect(fallbackExoPlayer, useCompEngine, visualPlaybackClips, audioPlaybackClips, useProxyPreview, assets) {
        val exo = fallbackExoPlayer ?: return@LaunchedEffect
        if (useCompEngine) {
            if (loadedFallbackUri != null) {
                runCatching { exo.pause() }
                loadedFallbackUri = null
            }
            return@LaunchedEffect
        }
        playheadMsFlow
            .map { ms ->
                val vis = visualPlaybackClips.lastOrNull { ms in it.startTimeMs..(it.startTimeMs + it.durationMs) }
                    ?: visualPlaybackClips.firstOrNull()
                val aud = audioPlaybackClips.firstOrNull { ms in it.startTimeMs..(it.startTimeMs + it.durationMs) }
                vis to aud
            }
            .distinctUntilChanged { old, new -> old.first?.id == new.first?.id && old.second?.id == new.second?.id }
            .collect { (activeVis, activeAud) ->
                val cand = when {
                    activeVis?.mediaType == TrackType.VIDEO || activeVis?.mediaType == TrackType.OVERLAY -> activeVis.mediaUri
                    activeAud != null -> activeAud.mediaUri
                    else -> null
                }
                val resolved = if (cand != null && useProxyPreview) {
                    assets.firstOrNull { it.uriString == cand }?.proxyUriString ?: cand
                } else {
                    cand
                }
                if (resolved.isNullOrBlank()) {
                    if (loadedFallbackUri != null) {
                        runCatching { exo.pause() }
                        loadedFallbackUri = null
                    }
                    return@collect
                }
                if (loadedFallbackUri != resolved) {
                    loadedFallbackUri = resolved
                    runCatching {
                        exo.setMediaItem(MediaItem.fromUri(Uri.parse(resolved)))
                        exo.prepare()
                        val targetClip = activeVis ?: activeAud
                        val clipLocalMs = if (targetClip != null) {
                            (playheadMsFlow.value - targetClip.startTimeMs + targetClip.sourceTrimStartMs).coerceAtLeast(0L)
                        } else 0L
                        exo.seekTo(clipLocalMs)
                        if (isPlaying) exo.play() else exo.pause()
                    }
                }
                val targetClip = activeVis ?: activeAud
                if (targetClip != null) {
                    val trackMuted = document.tracks.firstOrNull { it.id == targetClip.trackId }?.muted == true
                    val vol = if (targetClip.audioMix.muted || trackMuted) 0f else targetClip.audioMix.volume.coerceIn(0f, 1.5f)
                    runCatching { exo.volume = vol }
                }
            }
    }

    // Play / Pause synchronization across primary & fallback engines
    LaunchedEffect(compPlayer, fallbackExoPlayer, isPlaying, useCompEngine, loadedFallbackUri, playableEndMs) {
        if (useCompEngine) {
            runCatching { fallbackExoPlayer?.pause() }
            if (isPlaying) {
                if (playheadMsFlow.value >= playableEndMs - 40L && playableEndMs > 0L) {
                    runCatching { compPlayer?.seekTo(0L) }
                    onPlaybackTickMs(0L)
                }
                runCatching { compPlayer?.play() }
            } else {
                runCatching { compPlayer?.pause() }
            }
        } else {
            runCatching { compPlayer?.pause() }
            if (loadedFallbackUri != null) {
                if (isPlaying) runCatching { fallbackExoPlayer?.play() }
                else runCatching { fallbackExoPlayer?.pause() }
            }
        }
    }

    // Smooth 30fps Playback Ticker clamped strictly to playable clip end
    LaunchedEffect(
        compPlayer,
        fallbackExoPlayer,
        isPlaying,
        useCompEngine,
        playableEndMs,
        document.loopEnabled,
        document.loopStartMs,
        document.loopEndMs,
    ) {
        if (!isPlaying) return@LaunchedEffect
        val effectiveDur = playableEndMs
        val loopStart = document.loopStartMs.coerceIn(0L, effectiveDur)
        val loopEnd = if (document.loopEnabled && document.loopEndMs > loopStart + 250L) {
            document.loopEndMs.coerceAtMost(effectiveDur)
        } else {
            effectiveDur
        }
        if (playheadMsFlow.value >= loopEnd - 30L) {
            onPlaybackTickMs(loopStart)
            if (useCompEngine) runCatching { compPlayer?.seekTo(loopStart) }
        }

        var lastWallMs = SystemClock.elapsedRealtime()
        while (isPlaying) {
            val now = SystemClock.elapsedRealtime()
            val dt = (now - lastWallMs).coerceIn(1L, 120L)
            lastWallMs = now

            val compPos = if (useCompEngine && compPlayer != null) {
                runCatching {
                    val state = compPlayer.playbackState
                    if (state == Player.STATE_READY || state == Player.STATE_BUFFERING) {
                        compPlayer.currentPosition
                    } else null
                }.getOrNull()
            } else null

            val nextPos = if (compPos != null && compPos >= 0L && compPos <= effectiveDur) {
                if (compPos == playheadMsFlow.value && compPlayer?.isPlaying != true) {
                    playheadMsFlow.value + dt
                } else {
                    compPos
                }
            } else {
                playheadMsFlow.value + dt
            }

            if (nextPos >= loopEnd) {
                if (document.loopEnabled) {
                    onPlaybackTickMs(loopStart)
                    if (useCompEngine) {
                        runCatching {
                            compPlayer?.seekTo(loopStart)
                            if (compPlayer?.isPlaying != true) compPlayer?.play()
                        }
                    } else {
                        runCatching { fallbackExoPlayer?.seekTo(0L) }
                    }
                } else {
                    onPlaybackTickMs(effectiveDur)
                    onPlayStateChanged(false)
                    break
                }
            } else {
                onPlaybackTickMs(nextPos.coerceIn(0L, effectiveDur))
            }
            delay(33L)
        }
    }

    // Smooth debounced scrub-seek when paused (prevents MediaCodec decoder stalls on fast drags)
    LaunchedEffect(compPlayer, fallbackExoPlayer, isPlaying, useCompEngine, visualPlaybackClips, audioPlaybackClips) {
        if (!isPlaying) {
            var lastSeeked = -1L
            playheadMsFlow.collectLatest { targetMs ->
                val clamped = targetMs.coerceIn(0L, playableEndMs)
                if (clamped != lastSeeked) {
                    if (lastSeeked >= 0L) delay(42L)
                    lastSeeked = clamped
                    if (useCompEngine && compPlayer != null) {
                        runCatching { compPlayer.seekTo(clamped) }
                    } else if (fallbackExoPlayer != null && loadedFallbackUri != null) {
                        val activeVis = visualPlaybackClips.lastOrNull { clamped in it.startTimeMs..(it.startTimeMs + it.durationMs) }
                            ?: visualPlaybackClips.firstOrNull()
                        val activeAud = audioPlaybackClips.firstOrNull { clamped in it.startTimeMs..(it.startTimeMs + it.durationMs) }
                        val clip = activeVis ?: activeAud
                        val localMs = if (clip != null) {
                            (clamped - clip.startTimeMs + clip.sourceTrimStartMs).coerceAtLeast(0L)
                        } else clamped
                        runCatching { fallbackExoPlayer.seekTo(localMs) }
                    }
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
        // Clean CapCut Center Video Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(stageHeight)
                .background(kairoColors.editorBg),
            contentAlignment = Alignment.Center,
        ) {
            if (hasPlayableTimeline) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(aspect, matchHeightConstraintsFirst = true)
                        .background(Color(document.canvasColorHex))
                        .then(
                            if (!document.sideBySideCompare) {
                                Modifier.pointerInput(hasPlayableTimeline) {
                                    detectTapGestures(onTap = { onTogglePlay() })
                                }
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    if (useCompEngine) {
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
                    } else {
                        CompatibilityPreviewStage(
                            visualPlaybackClips = visualPlaybackClips,
                            allClips = document.clips,
                            playheadMsFlow = playheadMsFlow,
                            fallbackExoPlayer = fallbackExoPlayer,
                            hasLoadedVideo = loadedFallbackUri != null,
                            accentCyan = kairoColors.kairoCyan,
                        )
                    }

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
                        .background(Color(0xFF101216))
                        .clickable { onImportVideoClick() }
                        .testTag("viewport_import_media_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(kairoColors.editorPill),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = kairoColors.kairoCyan)
                        }
                        Text(
                            text = "Tap to add clips",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF9CA3AF),
                        )
                    }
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

        // Exact CapCut Transport Bar: Fullscreen (left) | Play/Pause (center) | Keyframe ◆+/◆-, Undo, Redo (right)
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
                    modifier = Modifier.size(20.dp),
                )
            }

            IconButton(
                onClick = {
                    if (hasPlayableTimeline) onTogglePlay() else onImportVideoClick()
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_play_pause_button"),
            ) {
                Icon(
                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                    tint = if (hasPlayableTimeline) Color.White else Color(0xFF6B7280),
                    modifier = Modifier.size(28.dp),
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                TransportKeyframeButton(
                    document = document,
                    playheadMsFlow = playheadMsFlow,
                    hasSelectedClip = hasSelectedClip,
                    accentCyan = kairoColors.kairoCyan,
                    onClick = onAddKeyframeClick,
                )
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
private fun TransportKeyframeButton(
    document: TimelineProjectDocument,
    playheadMsFlow: StateFlow<Long>,
    hasSelectedClip: Boolean,
    accentCyan: Color,
    onClick: () -> Unit,
) {
    val playheadMs by playheadMsFlow.collectAsStateWithLifecycle()
    val hasKeyframeHere = remember(document.clips, playheadMs, hasSelectedClip) {
        if (!hasSelectedClip) false
        else {
            val clipAtPlayhead = document.clips.firstOrNull {
                playheadMs in it.startTimeMs..(it.startTimeMs + it.durationMs) && it.keyframes.isNotEmpty()
            }
            val localMs = clipAtPlayhead?.let { playheadMs - it.startTimeMs } ?: -1L
            clipAtPlayhead?.keyframes?.any { abs(it.timeOffsetMs - localMs) <= 65L } == true
        }
    }
    IconButton(
        onClick = onClick,
        enabled = hasSelectedClip,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("transport_keyframe_button"),
    ) {
        val tint = when {
            !hasSelectedClip -> Color(0xFF52545C)
            hasKeyframeHere -> accentCyan
            else -> Color.White
        }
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
            if (hasKeyframeHere) {
                drawPath(diamond, color = accentCyan, style = Fill)
                drawPath(diamond, color = Color.White, style = Stroke(width = 1.6f))
            } else {
                drawPath(diamond, color = tint, style = Stroke(width = 3f))
            }
            val px = size.width * 0.80f
            val py = size.height * 0.24f
            val pr = 4f
            drawLine(tint, Offset(px - pr, py), Offset(px + pr, py), strokeWidth = 2.6f)
            if (!hasKeyframeHere) {
                drawLine(tint, Offset(px, py - pr), Offset(px, py + pr), strokeWidth = 2.6f)
            }
        }
    }
}

@Composable
private fun CompatibilityPreviewStage(
    visualPlaybackClips: List<TimelineClip>,
    allClips: List<TimelineClip>,
    playheadMsFlow: StateFlow<Long>,
    fallbackExoPlayer: ExoPlayer?,
    hasLoadedVideo: Boolean,
    accentCyan: Color,
) {
    val context = LocalContext.current
    val playheadMsNow by playheadMsFlow.collectAsStateWithLifecycle()
    val clip = remember(visualPlaybackClips, playheadMsNow) {
        visualPlaybackClips.lastOrNull { playheadMsNow in it.startTimeMs..(it.startTimeMs + it.durationMs) }
            ?: visualPlaybackClips.firstOrNull()
    }
    val localOffsetMs = if (clip != null) (playheadMsNow - clip.startTimeMs).coerceIn(0L, clip.durationMs) else 0L
    val liveScale = if (clip != null) {
        TimelineEngine.evaluateKeyframeValue(clip.keyframes, KeyframeProperty.SCALE, localOffsetMs, clip.transform.scaleX)
    } else 1f
    val liveRot = if (clip != null) {
        TimelineEngine.evaluateKeyframeValue(clip.keyframes, KeyframeProperty.ROTATION, localOffsetMs, clip.transform.rotationDeg)
    } else 0f
    val liveAlpha = if (clip != null) {
        TimelineEngine.evaluateKeyframeValue(clip.keyframes, KeyframeProperty.OPACITY, localOffsetMs, clip.transform.opacity)
    } else 1f
    val isVideoLike = clip != null &&
        (clip.mediaType == TrackType.VIDEO || clip.mediaType == TrackType.OVERLAY) &&
        fallbackExoPlayer != null &&
        hasLoadedVideo

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = liveScale.coerceIn(0.3f, 3.5f) * if (clip?.transform?.flipHorizontal == true) -1f else 1f
                    scaleY = liveScale.coerceIn(0.3f, 3.5f)
                    rotationZ = liveRot
                    alpha = liveAlpha.coerceIn(0.1f, 1f)
                },
        ) {
            if (isVideoLike) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            player = fallbackExoPlayer
                        }
                    },
                    update = { view ->
                        if (view.player !== fallbackExoPlayer) {
                            view.player = fallbackExoPlayer
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (clip?.mediaType == TrackType.IMAGE && !clip.mediaUri.isNullOrBlank()) {
                val dataModel: Any = if (clip.mediaUri.startsWith("content://") || clip.mediaUri.startsWith("file://")) {
                    Uri.parse(clip.mediaUri)
                } else File(clip.mediaUri)
                AsyncImage(
                    model = ImageRequest.Builder(context).data(dataModel).crossfade(false).build(),
                    contentDescription = clip.title,
                    contentScale = ContentScale.Crop,
                    colorFilter = previewColorFilterForClip(clip),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        if (clip?.effects?.any { it.enabled && it.type == EffectType.CHROMA_KEY } == true) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color(0xB307090C)),
                        ),
                    ),
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xAA07090C),
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                ) {
                    Text(
                        text = "BG Cutout Active",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentCyan,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }

        LiveTextOverlayStage(
            clips = allClips,
            playheadMs = playheadMsNow,
        )
    }
}

@Composable
private fun CompatibilityPreviewStage(
    visualPlaybackClips: List<TimelineClip>,
    allClips: List<TimelineClip>,
    playheadMsFlow: StateFlow<Long>,
    fallbackExoPlayer: ExoPlayer?,
    hasLoadedVideo: Boolean,
    accentCyan: Color,
) {
    val context = LocalContext.current
    val playheadMsNow by playheadMsFlow.collectAsStateWithLifecycle()
    val clip = remember(visualPlaybackClips, playheadMsNow) {
        visualPlaybackClips.lastOrNull { playheadMsNow in it.startTimeMs..(it.startTimeMs + it.durationMs) }
            ?: visualPlaybackClips.firstOrNull()
    }
    val localOffsetMs = if (clip != null) (playheadMsNow - clip.startTimeMs).coerceIn(0L, clip.durationMs) else 0L
    val liveScale = if (clip != null) {
        TimelineEngine.evaluateKeyframeValue(clip.keyframes, KeyframeProperty.SCALE, localOffsetMs, clip.transform.scaleX)
    } else 1f
    val liveRot = if (clip != null) {
        TimelineEngine.evaluateKeyframeValue(clip.keyframes, KeyframeProperty.ROTATION, localOffsetMs, clip.transform.rotationDeg)
    } else 0f
    val liveAlpha = if (clip != null) {
        TimelineEngine.evaluateKeyframeValue(clip.keyframes, KeyframeProperty.OPACITY, localOffsetMs, clip.transform.opacity)
    } else 1f
    val isVideoLike = clip != null &&
        (clip.mediaType == TrackType.VIDEO || clip.mediaType == TrackType.OVERLAY) &&
        fallbackExoPlayer != null &&
        hasLoadedVideo

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = liveScale.coerceIn(0.3f, 3.5f) * if (clip?.transform?.flipHorizontal == true) -1f else 1f
                    scaleY = liveScale.coerceIn(0.3f, 3.5f)
                    rotationZ = liveRot
                    alpha = liveAlpha.coerceIn(0.1f, 1f)
                },
        ) {
            if (isVideoLike) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            player = fallbackExoPlayer
                        }
                    },
                    update = { view ->
                        if (view.player !== fallbackExoPlayer) {
                            view.player = fallbackExoPlayer
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (clip?.mediaType == TrackType.IMAGE && !clip.mediaUri.isNullOrBlank()) {
                val dataModel: Any = if (clip.mediaUri.startsWith("content://") || clip.mediaUri.startsWith("file://")) {
                    Uri.parse(clip.mediaUri)
                } else File(clip.mediaUri)
                AsyncImage(
                    model = ImageRequest.Builder(context).data(dataModel).crossfade(false).build(),
                    contentDescription = clip.title,
                    contentScale = ContentScale.Crop,
                    colorFilter = previewColorFilterForClip(clip),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        if (clip?.effects?.any { it.enabled && it.type == EffectType.CHROMA_KEY } == true) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color(0xB307090C)),
                        ),
                    ),
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xAA07090C),
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                ) {
                    Text(
                        text = "BG Cutout Active",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentCyan,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }

        LiveTextOverlayStage(
            clips = allClips,
            playheadMs = playheadMsNow,
        )
    }
}

@Composable
private fun LiveTextOverlayStage(
    clips: List<TimelineClip>,
    playheadMs: Long,
) {
    val activeTexts = remember(clips, playheadMs) {
        clips.filter {
            it.mediaType == TrackType.TEXT &&
                it.textConfig != null &&
                playheadMs in it.startTimeMs..(it.startTimeMs + it.durationMs)
        }
    }
    if (activeTexts.isEmpty()) return
    Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        activeTexts.forEach { txtClip ->
            val cfg = txtClip.textConfig ?: return@forEach
            val align = when (cfg.verticalPosition) {
                "TOP" -> Alignment.TopCenter
                "CENTER" -> Alignment.Center
                else -> Alignment.BottomCenter
            }
            Box(
                modifier = Modifier
                    .align(align)
                    .padding(bottom = if (cfg.verticalPosition == "BOTTOM") 14.dp else 0.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0x66000000))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = cfg.text,
                    color = Color(cfg.textColorHex),
                    fontSize = (cfg.fontSizeSp * 0.56f).coerceIn(13f, 34f).sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private fun previewColorFilterForClip(clip: TimelineClip): ColorFilter? {
    val fx = clip.effects.firstOrNull { it.enabled && !clip.effectsBypassed }?.type
    val matrix = ColorMatrix()
    when (fx) {
        EffectType.HALFTONE_MANGA, EffectType.OLD_CINEMA, EffectType.CROSS_HATCH -> matrix.setToSaturation(0.08f)
        EffectType.SUNSET_WARM -> matrix.setToScale(1.18f, 1.02f, 0.85f, 1f)
        EffectType.CYBER_GRID, EffectType.VAPORWAVE -> matrix.setToScale(0.95f, 1.08f, 1.24f, 1f)
        EffectType.THERMAL -> matrix.setToScale(1.3f, 0.8f, 1.15f, 1f)
        else -> {
            if (kotlin.math.abs(clip.colourGrade.saturation - 1f) < 0.02f &&
                kotlin.math.abs(clip.colourGrade.exposure) < 0.02f
            ) return null
            matrix.setToSaturation(clip.colourGrade.saturation.coerceIn(0f, 2f))
        }
    }
    return ColorFilter.colorMatrix(matrix)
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
    onClearSelection: () -> Unit = {},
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
    val context = LocalContext.current
    val json = remember { Json { ignoreUnknownKeys = true } }
    val assetByUri = remember(assets) { assets.associateBy { it.uriString } }
    val clipsByTrack = remember(document.clips) {
        document.clips.groupBy { it.trackId }.mapValues { (_, list) -> list.sortedBy { it.startTimeMs } }
    }
    val beatMarkers = remember(document.markers) { document.markers.filter { it.isBeatMarker } }
    val trackHorizScroll = rememberScrollState()
    val trackVertScroll = rememberScrollState()
    var isProgrammaticScroll by remember { mutableStateOf(false) }
    var proToolsMenuOpen by remember { mutableStateOf(false) }

    // Order CapCut timeline top-to-bottom; keep clean minimal tracks by default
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

    val trackSpacing = if (densityMode == WorkspaceDensityMode.EXPERT) 5.dp else 6.dp
    val heightScale = when {
        densityMode != WorkspaceDensityMode.EXPERT -> 1.0f
        trackHeightTier == TrackHeightTier.COMPACT -> 0.84f
        trackHeightTier == TrackHeightTier.EXPANDED -> 1.22f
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

    val primaryAudioTrack = remember(document.tracks) {
        document.tracks.firstOrNull { it.type == TrackType.AUDIO }
    }
    val primaryVideoTrack = remember(document.tracks) {
        document.tracks.firstOrNull { it.id == "track_v1" || it.type == TrackType.VIDEO }
    }
    val isTimelineAudioMuted = (primaryAudioTrack?.muted == true) && (primaryVideoTrack?.muted == true)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(kairoColors.editorBg),
    ) {
        val viewportWidthDp = maxWidth.coerceAtLeast(240.dp)
        val halfViewportWidthDp = viewportWidthDp / 2f
        val halfViewportPx = with(density) { halfViewportWidthDp.toPx() }.coerceAtLeast(1f)

        val playableEndMs = remember(document.clips) {
            document.clips.maxOfOrNull { it.startTimeMs + it.durationMs } ?: 0L
        }
        val maxScrubMs = if (document.clips.isNotEmpty()) playableEndMs.coerceAtLeast(100L) else document.totalDurationMs

        val pxPerSecDp: Dp = (60f * zoom).dp
        val pxPerSecPx = with(density) { pxPerSecDp.toPx() }.coerceAtLeast(12f)
        val totalSec = (maxScrubMs / 1000f)
        // Strict width matching clip end so horizontalScroll stops at playableEndMs BEFORE the white end bar!
        val contentWidthDp = (pxPerSecDp * totalSec).coerceAtLeast(if (document.clips.isEmpty()) 180.dp else 8.dp)
        val fullScrollWidthDp = halfViewportWidthDp + contentWidthDp + halfViewportWidthDp

        // Playback / External Seek / Zoom -> Scroll timeline smoothly underneath center-locked needle
        LaunchedEffect(playheadMsFlow, pxPerSecPx, maxScrubMs) {
            combine(
                playheadMsFlow,
                snapshotFlow { trackHorizScroll.maxValue },
                snapshotFlow { trackHorizScroll.isScrollInProgress },
            ) { ms, maxVal, inProgress ->
                Triple(ms, maxVal, inProgress)
            }.collect { (ms, maxVal, inProgress) ->
                if (!inProgress && maxVal > 0) {
                    val targetPx = ((ms.coerceIn(0L, maxScrubMs) / 1000f) * pxPerSecPx)
                        .roundToInt()
                        .coerceIn(0, maxVal)
                    if (abs(trackHorizScroll.value - targetPx) >= 2) {
                        isProgrammaticScroll = true
                        try {
                            trackHorizScroll.scrollTo(targetPx)
                        } finally {
                            isProgrammaticScroll = false
                        }
                    }
                }
            }
        }

        // User Drag / Fling -> Scrub video playback frame & playheadMs live under center-locked needle (never past clip end)
        LaunchedEffect(trackHorizScroll, pxPerSecPx, maxScrubMs) {
            snapshotFlow {
                Triple(trackHorizScroll.value, trackHorizScroll.isScrollInProgress, isProgrammaticScroll)
            }.collect { (scrollPx, inProgress, programmatic) ->
                if (inProgress && !programmatic) {
                    val scrubMs = ((scrollPx / pxPerSecPx) * 1000f)
                        .roundToLong()
                        .coerceIn(0L, maxScrubMs)
                    onScrubMs(scrubMs)
                }
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky CapCut Timecode Overlay + Center-Anchored Scrollable Time Ruler
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .background(kairoColors.editorBg),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalScroll(trackHorizScroll),
                ) {
                    CapCutTimeRuler(
                        height = 26.dp,
                        totalScrollWidth = fullScrollWidthDp,
                        leadingPadPx = halfViewportPx,
                        totalDurationMs = maxScrubMs,
                        pxPerSecPx = pxPerSecPx,
                        zoom = zoom,
                        markers = document.markers,
                        onSeekMs = onSeekMs,
                    )
                }

                // Crisp left-edge Timecode readout (+ sleek Pro Tools menu pill in Advanced mode)
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    kairoColors.editorBg,
                                    kairoColors.editorBg.copy(alpha = 0.94f),
                                    Color.Transparent,
                                ),
                            ),
                        )
                        .padding(start = 10.dp, end = 16.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    CapCutPlayheadTimecode(playheadMsFlow = playheadMsFlow)
                    Text(
                        text = "/ ${formatShortTimecode(maxScrubMs)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                        ),
                        color = Color(0xFF7D808A),
                    )
                    if (densityMode == WorkspaceDensityMode.EXPERT) {
                        Box {
                            Surface(
                                onClick = { proToolsMenuOpen = true },
                                shape = RoundedCornerShape(6.dp),
                                color = kairoColors.kairoCyan.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, kairoColors.kairoCyan.copy(alpha = 0.45f)),
                                modifier = Modifier.testTag("expert_pro_tools_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Icon(Icons.Rounded.Tune, contentDescription = "Pro timeline options", tint = kairoColors.kairoCyan, modifier = Modifier.size(11.dp))
                                    Text("Pro", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), fontWeight = FontWeight.Bold, color = kairoColors.kairoCyan)
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = kairoColors.kairoCyan, modifier = Modifier.size(12.dp))
                                }
                            }
                            ExpertProTimelineMenu(
                                expanded = proToolsMenuOpen,
                                onDismiss = { proToolsMenuOpen = false },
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
                    }
                }
            }

            // CapCut Multi-Track Body (Pinch-Zoomable + Center-Synced Horizontal Scroll)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(zoom) {
                        awaitEachGesture {
                            var prevDist = -1f
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) break
                                if (pressed.size >= 2) {
                                    val dist = (pressed[0].position - pressed[1].position).getDistance()
                                    if (prevDist > 0f && dist > 10f) {
                                        val factor = dist / prevDist
                                        if (abs(factor - 1f) > 0.015f) {
                                            onZoomChange((zoom * factor).coerceIn(0.4f, 4.0f))
                                            prevDist = dist
                                        }
                                    } else {
                                        prevDist = dist
                                    }
                                    pressed.forEach { it.consume() }
                                } else {
                                    prevDist = -1f
                                }
                            }
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        onClearSelection()
                    },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalScroll(trackHorizScroll)
                        .verticalScroll(trackVertScroll)
                        .padding(top = 8.dp, bottom = 14.dp),
                ) {
                    val totalTracksHeight = orderedTracks.fold(0.dp) { acc, tr -> acc + heightForTrack(tr) } +
                        (trackSpacing * (orderedTracks.size - 1).coerceAtLeast(0))

                    Box(
                        modifier = Modifier
                            .width(fullScrollWidthDp)
                            .height(totalTracksHeight.coerceAtLeast(180.dp)),
                    ) {
                        // CapCut Cover Thumbnail Tile placed right to the left of Clip 1 (00:00)
                        Box(
                            modifier = Modifier
                                .offset(x = (halfViewportWidthDp - 50.dp).coerceAtLeast(2.dp), y = 2.dp)
                                .size(width = 42.dp, height = 52.dp)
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
                                    .background(Color(0x66000000)),
                            )
                            Column(
                                modifier = Modifier.fillMaxSize().padding(2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                Text(
                                    text = "Cover",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                    color = Color.White,
                                    maxLines = 1,
                                )
                            }
                        }

                        // Centered Tracks Stack (t = 0ms aligns directly with halfViewportWidthDp)
                        Column(
                            modifier = Modifier.padding(start = halfViewportWidthDp, end = halfViewportWidthDp),
                            verticalArrangement = Arrangement.spacedBy(trackSpacing),
                        ) {
                            orderedTracks.forEach { track ->
                                val trackClips = clipsByTrack[track.id].orEmpty()
                                CapCutTrackLane(
                                    track = track,
                                    clips = trackClips,
                                    beatMarkers = beatMarkers,
                                    assetByUri = assetByUri,
                                    filmstripsByUri = filmstripsByUri,
                                    playheadMsFlow = playheadMsFlow,
                                    json = json,
                                    selectedClipIds = selectedClipIds,
                                    showWaveforms = showWaveforms,
                                    laneWidth = contentWidthDp,
                                    laneHeight = heightForTrack(track),
                                    pxPerSecDp = pxPerSecDp,
                                    pxPerSecPx = pxPerSecPx,
                                    onSelectTrack = {
                                        onSelectTrack(track.id)
                                        onClearSelection()
                                    },
                                    onSelectClip = onSelectClip,
                                    onTrimClip = onTrimClip,
                                    onImportMediaClick = onImportMediaClick,
                                    onImportAudioClick = onImportAudioClick,
                                    onAddTextClick = onAddTextClick,
                                    onOpenTransitionForClip = onOpenTransitionForClip,
                                )
                            }
                        }
                    }
                }

                // Minimal Left Floating Controls (Mute clip/track + Kairo AI Orb) matching CapCut Screenshots
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 8.dp, top = 74.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        onClick = {
                            primaryAudioTrack?.let { onToggleTrackFlag(it.id, "MUTE") }
                            primaryVideoTrack?.let { onToggleTrackFlag(it.id, "MUTE") }
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xCC18191F),
                        modifier = Modifier.size(34.dp).testTag("timeline_mute_audio_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (isTimelineAudioMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = if (isTimelineAudioMuted) "Unmute timeline audio" else "Mute timeline audio",
                                tint = if (isTimelineAudioMuted) Color(0xFFF87171) else Color(0xFFE5E7EB),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                Surface(
                    onClick = onOpenKairoOrb,
                    shape = CircleShape,
                    color = Color(0xFF1A1E26),
                    border = BorderStroke(1.5.dp, kairoColors.kairoCyan.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 8.dp, bottom = 16.dp)
                        .size(40.dp)
                        .shadow(8.dp, CircleShape, ambientColor = kairoColors.kairoCyan, spotColor = kairoColors.kairoCyan)
                        .testTag("timeline_kairo_orb_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = "Kairo AI & AMV tools",
                            tint = kairoColors.kairoCyan,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }

        // CENTER-LOCKED CAPCUT PLAYHEAD NEEDLE: Always pinned dead-center horizontally, never scrolls off-screen!
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 18.dp)
                .fillMaxHeight()
                .width(8.dp)
                .testTag("center_locked_playhead"),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(Color(0x45000000)),
            )
            Column(
                modifier = Modifier.fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 6.dp, height = 6.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                )
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(Color.White),
                )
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
private fun ExpertProTimelineMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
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
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
    ) {
        @Composable
        fun toggleItem(label: String, active: Boolean, onClick: () -> Unit) {
            DropdownMenuItem(
                text = { Text(label) },
                trailingIcon = if (active) {
                    { Icon(Icons.Rounded.Check, contentDescription = null, tint = kairoColors.kairoCyan, modifier = Modifier.size(16.dp)) }
                } else null,
                onClick = {
                    onClick()
                    onDismiss()
                },
            )
        }
        toggleItem("Magnetic Snap", snapEnabled, onToggleSnap)
        toggleItem("Multi-Select Clips", multiSelectMode, onToggleMultiSelect)
        toggleItem("Loop Playback", loopEnabled, onToggleLoop)
        toggleItem("Audio Waveforms", showWaveforms, onToggleWaveforms)
        toggleItem("Safe Margin Grid", showSafeMargins, onToggleSafeMargins)
        toggleItem("540p Proxy Preview", useProxyPreview, onToggleProxy)
        toggleItem("Split-Screen Compare", sideBySideCompare, onToggleSideBySide)
        HorizontalDivider()
        DropdownMenuItem(text = { Text("Blade All Tracks") }, onClick = { onSplitAll(); onDismiss() })
        DropdownMenuItem(text = { Text("+ Add Video Track") }, onClick = { onAddTrack(); onDismiss() })
        DropdownMenuItem(text = { Text("Track Height: $trackHeightLabel") }, onClick = { onCycleTrackHeight(); onDismiss() })
        DropdownMenuItem(text = { Text("Zoom to Fit Timeline") }, onClick = { onZoomFit(); onDismiss() })
    }
}

@Composable
private fun CapCutTimeRuler(
    height: Dp,
    totalScrollWidth: Dp,
    leadingPadPx: Float,
    totalDurationMs: Long,
    pxPerSecPx: Float,
    zoom: Float,
    markers: List<com.example.core.model.TimelineMarker>,
    onSeekMs: (Long) -> Unit,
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
            .width(totalScrollWidth)
            .height(height)
            .pointerInput(pxPerSecPx, leadingPadPx, totalDurationMs) {
                detectTapGestures { offset ->
                    val timePx = (offset.x - leadingPadPx).coerceAtLeast(0f)
                    val ms = ((timePx / pxPerSecPx) * 1000f).roundToLong().coerceIn(0L, totalDurationMs)
                    onSeekMs(ms)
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
            val contentWidthPx = (size.width - leadingPadPx * 2f).coerceAtLeast(pxPerSecPx * 4f)
            val totalSeconds = (contentWidthPx / pxPerSecPx).toInt() + 1
            for (s in 0..totalSeconds) {
                val x = leadingPadPx + s * pxPerSecPx
                if (x > size.width - leadingPadPx) break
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
                        radius = 2.0f,
                        center = Offset(x, size.height * 0.56f),
                    )
                }
            }

            markers.forEach { marker ->
                val mx = leadingPadPx + (marker.timeMs / 1000f) * pxPerSecPx
                if (mx in leadingPadPx..(size.width - leadingPadPx)) {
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
private fun CapCutTrackLane(
    track: TimelineTrack,
    clips: List<TimelineClip>,
    beatMarkers: List<com.example.core.model.TimelineMarker>,
    assetByUri: Map<String, MediaAssetEntity>,
    filmstripsByUri: Map<String, List<String>>,
    playheadMsFlow: StateFlow<Long>,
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
            .width(laneWidth + 84.dp)
            .height(laneHeight),
    ) {
        Box(
            modifier = Modifier
                .width(laneWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(if (isPrimaryVideo) Color(0xFF121318) else Color(0xFF18191F))
                .clickable { onSelectTrack() },
        )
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
                TrackType.AUDIO -> Color(0xFF006B78)
                TrackType.TEXT -> Color(0xFFD14B3A)
                TrackType.EFFECT -> Color(0xFF7C3AED)
                TrackType.OVERLAY -> Color(0xFF1D4E89)
                else -> Color(0xFF1E212B)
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
                // Edge-to-Edge Filmstrip Frames for Video/Image/Overlay Clips (RGB_565 cached for 60fps scrolling)
                if (filmstripFrames.isNotEmpty() && clip.mediaType != TrackType.AUDIO && clip.mediaType != TrackType.TEXT && clip.mediaType != TrackType.EFFECT) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        filmstripFrames.forEach { framePath ->
                            val req = remember(framePath, context) {
                                ImageRequest.Builder(context)
                                    .data(File(framePath))
                                    .size(120, 72)
                                    .bitmapConfig(Bitmap.Config.RGB_565)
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
                            .size(160, 100)
                            .bitmapConfig(Bitmap.Config.RGB_565)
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

                // CapCut Teal Audio Track Symmetric Waveform + Beat Highlight Dots
                if (clip.mediaType == TrackType.AUDIO) {
                    val assetBeatOffsets = remember(clip.mediaUri, assetByUri) {
                        val raw = clip.mediaUri?.let { assetByUri[it]?.beatMarkersJson }
                        if (raw != null) runCatching { json.decodeFromString<List<Long>>(raw) }.getOrNull().orEmpty()
                        else emptyList()
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val bars = if (waveform.isNotEmpty()) waveform else List(40) { i ->
                            0.25f + 0.65f * kotlin.math.abs(kotlin.math.sin(i * 0.55f))
                        }
                        val step = size.width / bars.size.coerceAtLeast(1)
                        val midY = size.height * 0.54f
                        bars.forEachIndexed { idx, amp ->
                            val barH = size.height * 0.68f * amp.coerceIn(0.14f, 0.94f)
                            drawRect(
                                color = Color(0xAA9CECF5),
                                topLeft = Offset(idx * step + 0.5f, (midY - barH * 0.5f).coerceAtLeast(2f)),
                                size = Size((step * 0.62f).coerceAtLeast(2f), barH),
                            )
                        }

                        val clipDur = clip.durationMs.coerceAtLeast(1L).toFloat()
                        assetBeatOffsets.forEach { localMs ->
                            if (localMs in 0L..clip.durationMs) {
                                val bx = (localMs / clipDur) * size.width
                                drawCircle(Color(0xFF00E5FF), radius = 3.2f, center = Offset(bx, size.height - 5f))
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

                // CapCut Diamond Keyframe Markers directly along clip center
                if (clip.keyframes.isNotEmpty()) {
                    ClipKeyframeDiamondTrackOverlay(
                        clip = clip,
                        playheadMsFlow = playheadMsFlow,
                        accentCyan = kairoColors.kairoCyan,
                    )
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

                // Left trim handle inside clip left edge when selected
                if (isSelected && !track.locked) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(12.dp)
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
                }
            }

            // White End-of-Clip Bar placed strictly OUTSIDE the clip's right edge so playhead cannot enter it
            val clipEndX = (startDp.coerceAtLeast(0.dp) + clipW)
            if (isSelected && !track.locked) {
                Box(
                    modifier = Modifier
                        .offset(x = clipEndX + 2.5.dp)
                        .width(12.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topEnd = 7.dp, bottomEnd = 7.dp))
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
            } else if (index == clips.lastIndex) {
                // Always show the crisp white line at the very end of the last clip (outside playhead reach)
                Box(
                    modifier = Modifier
                        .offset(x = clipEndX + 2.5.dp)
                        .width(3.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.92f))
                        .testTag("clip_end_white_line_${clip.id}"),
                )
            }

            // CapCut Crisp Vector Transition Connector between adjacent primary video clips
            if (isPrimaryVideo && index < clips.lastIndex) {
                val seamDp = clipEndX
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
                    Canvas(modifier = Modifier.size(11.dp)) {
                        val leftTri = Path().apply {
                            moveTo(0f, 1f)
                            lineTo(size.width * 0.48f, size.height * 0.5f)
                            lineTo(0f, size.height - 1f)
                            close()
                        }
                        val rightTri = Path().apply {
                            moveTo(size.width, 1f)
                            lineTo(size.width * 0.52f, size.height * 0.5f)
                            lineTo(size.width, size.height - 1f)
                            close()
                        }
                        drawPath(leftTri, Color(0xFF14161A))
                        drawPath(rightTri, Color(0xFF14161A))
                    }
                }
            }
        }

        // White Rounded '+' Append Media Button placed cleanly beyond the clip-end white bar
        if (isPrimaryVideo && clips.isNotEmpty()) {
            val lastClip = clips.last()
            val endOffsetDp = pxPerSecDp * ((lastClip.startTimeMs + lastClip.durationMs) / 1000f) + 20.dp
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

@Composable
private fun ClipKeyframeDiamondTrackOverlay(
    clip: TimelineClip,
    playheadMsFlow: StateFlow<Long>,
    accentCyan: Color,
) {
    val playheadMs by playheadMsFlow.collectAsStateWithLifecycle()
    val distinctOffsets = remember(clip.keyframes) {
        val sorted = clip.keyframes.map { it.timeOffsetMs }.sorted()
        val deduped = mutableListOf<Long>()
        for (t in sorted) {
            if (deduped.isEmpty() || abs(deduped.last() - t) > 25L) deduped.add(t)
        }
        deduped
    }
    val localPlayhead = playheadMs - clip.startTimeMs
    Canvas(modifier = Modifier.fillMaxSize()) {
        val dur = clip.durationMs.coerceAtLeast(1L).toFloat()
        val cy = size.height * 0.5f
        val r = 6.5f
        distinctOffsets.forEach { offsetMs ->
            val frac = (offsetMs / dur).coerceIn(0.02f, 0.98f)
            val cx = frac * size.width
            val isActive = abs(offsetMs - localPlayhead) <= 65L
            val diamond = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r, cy)
                lineTo(cx, cy + r)
                lineTo(cx - r, cy)
                close()
            }
            drawPath(
                path = diamond,
                color = if (isActive) accentCyan else Color.White,
                style = Fill,
            )
            drawPath(
                path = diamond,
                color = Color(0xFF0A0C10),
                style = Stroke(width = 1.8f),
            )
        }
    }
}
