package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class WalkthroughStepInfo(
    val title: String,
    val badge: String,
    val description: String,
    val icon: ImageVector,
    val proTip: String,
)

private val walkthroughSteps = listOf(
    WalkthroughStepInfo(
        title = "1. Live Preview Stage & Ratio",
        badge = "STAGE",
        description = "Your active video plays smoothly right here with real-time OpenGL shaders, mirror flips, cutouts, and speed ramps.",
        icon = Icons.Rounded.MovieCreation,
        proTip = "Pinch or tap Aspect Ratio (9:16 / 16:9) in Format anytime.",
    ),
    WalkthroughStepInfo(
        title = "2. Locked Cyan Playhead + Sliding Timeline",
        badge = "TIMELINE",
        description = "The crisp cyan playhead line stays locked in view while your clips and beat markers glide underneath it—never lose where you are in a cut.",
        icon = Icons.Rounded.GraphicEq,
        proTip = "Drag horizontally anywhere across the track area to scrub frame-by-frame.",
    ),
    WalkthroughStepInfo(
        title = "3. Keyframe Diamonds (◆+)",
        badge = "KEYFRAMES",
        description = "Tap Diamond+ above the timeline to pin Position, Scale, Rotation, or Opacity at the playhead and create silky smooth motion curves.",
        icon = Icons.Rounded.Diamond,
        proTip = "Switch between Normal and Advanced modes for spline velocity curves.",
    ),
    WalkthroughStepInfo(
        title = "4. Bottom Dock & Auto Remove BG",
        badge = "TOOLS",
        description = "Edit, Audio, Text, Effects (1,000+ viral presets), and Cutout live in one clean bottom dock. Auto Remove Background isolates people/subjects cleanly.",
        icon = Icons.Rounded.LayersClear,
        proTip = "Toggle Auto BG Cutout inside Edit -> Cutout / Retouch.",
    ),
    WalkthroughStepInfo(
        title = "5. AI Auto-Director + Any AI Token",
        badge = "AI",
        description = "Ask AI Auto-Director to build beat-synced AMV cuts, transitions, or captions using Kairo Cloud, Puter.js Login, or ANY OpenAI/Groq/Ollama token.",
        icon = Icons.Rounded.AutoAwesome,
        proTip = "Your tokens are AES-256-GCM encrypted in AndroidKeyStore.",
    ),
    WalkthroughStepInfo(
        title = "6. Export 4K60 & Viral Remix Codes",
        badge = "SHARE",
        description = "Export locally with zero watermarks or share a KAIRO-RMX code in Discord communities so others can remix your cut in one tap.",
        icon = Icons.Rounded.Share,
        proTip = "Optional 'Edited with KAIRO' outro helps your edits go viral.",
    ),
)

@Composable
fun KairoFirstRunWalkthroughOverlay(
    onDismiss: () -> Unit,
    onOpenVideoTutorials: () -> Unit,
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    val step = walkthroughSteps[stepIndex]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .clickable(enabled = true) { /* modal scrim */ }
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF141820),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth().testTag("first_run_walkthrough_card"),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF00E5FF).copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(step.icon, contentDescription = null, tint = Color(0xFF00E5FF), modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text(
                                "QUICK EDITOR TOUR • ${stepIndex + 1}/${walkthroughSteps.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF00E5FF),
                                fontWeight = FontWeight.Bold,
                            )
                            Text(step.badge, style = MaterialTheme.typography.labelMedium, color = Color(0xFF9AA3B5))
                        }
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("walkthrough_skip_button"),
                    ) {
                        Text("Skip", color = Color(0xFF9AA3B5))
                    }
                }

                LinearProgressIndicator(
                    progress = { (stepIndex + 1).toFloat() / walkthroughSteps.size.toFloat() },
                    color = Color(0xFF00E5FF),
                    trackColor = Color(0xFF232A38),
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                )

                Text(step.title, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                Text(step.description, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD5DCE8))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1B2230))
                        .padding(10.dp),
                ) {
                    Text(
                        "Pro Tip: ${step.proTip}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF00E5FF),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (stepIndex > 0) {
                        OutlinedButton(
                            onClick = { stepIndex-- },
                            modifier = Modifier.weight(0.75f),
                        ) {
                            Text("Back")
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenVideoTutorials()
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Video Guides")
                        }
                    }
                    Button(
                        onClick = {
                            if (stepIndex < walkthroughSteps.lastIndex) {
                                stepIndex++
                            } else {
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF00E5FF),
                            contentColor = Color(0xFF061018),
                        ),
                        modifier = Modifier.weight(1f).testTag("walkthrough_next_button"),
                    ) {
                        Text(
                            if (stepIndex < walkthroughSteps.lastIndex) "Next" else "Start Editing",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

data class VideoTutorialLesson(
    val id: String,
    val title: String,
    val durationLabel: String,
    val summary: String,
    val steps: List<String>,
)

val kairoVideoTutorialCatalog = listOf(
    VideoTutorialLesson(
        id = "PLAYHEAD_TIMELINE",
        title = "Fixed Playhead & Multi-Track Scrub",
        durationLabel = "0:45 Lesson",
        summary = "Understand why the cyan playhead stays locked in view while tracks glide underneath for razor-accurate CapCut-style cuts.",
        steps = listOf(
            "1. Notice the glowing cyan vertical needle centered in the timeline.",
            "2. Drag the clips left/right smoothly to land exactly on a frame.",
            "3. Tap Split right above the dock to slice cleanly at the cyan line.",
        ),
    ),
    VideoTutorialLesson(
        id = "KEYFRAMES",
        title = "Keyframe Diamonds & Velocity Curves",
        durationLabel = "1:10 Lesson",
        summary = "Create viral R34 drift zooms and smooth ease-in/out slams using Diamond+ pins.",
        steps = listOf(
            "1. Select a clip and scrub to the start frame.",
            "2. Tap ◆+ to add your start keyframe, scrub ahead 12 frames, zoom/pan, and ◆+ locks automatically.",
            "3. Open Speed -> Curve (Hero / Montage / Bullet) for whip velocity.",
        ),
    ),
    VideoTutorialLesson(
        id = "BEAT_CUTS",
        title = "Auto Beat Markers & 1-Tap Drop Cuts",
        durationLabel = "0:55 Lesson",
        summary = "Detect bass drops accurately with multi-segment energy detection and snap cuts onto cyan beat dots.",
        steps = listOf(
            "1. Import a song from Artists Music Directory or Audio.",
            "2. Open Audio -> Auto Beat Markers (always generates clean BPM-aligned cyan/gold dots).",
            "3. Enable Beat Snap or tap Auto-Cut on Beat in AI Auto-Director.",
        ),
    ),
    VideoTutorialLesson(
        id = "REMOVE_BG",
        title = "Auto Remove Background & Chroma Matte",
        durationLabel = "0:50 Lesson",
        summary = "Isolate subjects, cars, or anime characters with edge-preserving alpha cutout.",
        steps = listOf(
            "1. Select your foreground overlay or main clip.",
            "2. Tap Edit -> Cutout & Retouch -> Auto Remove BG.",
            "3. Adjust Threshold & Spill Suppression to lock crisp silhouettes.",
        ),
    ),
    VideoTutorialLesson(
        id = "AI_DIRECTOR",
        title = "AI Director + Puter.js / Any Token",
        durationLabel = "1:05 Lesson",
        summary = "Use Kairo Cloud, Puter.js login, or your own OpenAI/OpenRouter/Groq/Ollama token stored with AES-256-GCM encryption.",
        steps = listOf(
            "1. Tap the glowing AI Orb in Studio or open Settings -> AI Vault.",
            "2. Sign in with Puter or paste any API token securely.",
            "3. Ask AI to build AMV edits, speed curves, or apply from 1,000+ viral effects.",
        ),
    ),
    VideoTutorialLesson(
        id = "REMIX_EXPORT",
        title = "4K60 Export & Viral Remix Codes",
        durationLabel = "0:40 Lesson",
        summary = "Export crisp edits and share portable KAIRO-RMX codes into Discord communities.",
        steps = listOf(
            "1. Tap Export at top-right -> pick 1080p/4K and 60fps.",
            "2. Toggle 'Edited with KAIRO Viral Card' if desired.",
            "3. Share your KAIRO-RMX code from Home or Discord channels.",
        ),
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KairoVideoTutorialSheet(
    onTryWorkflow: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedLesson by remember { mutableStateOf(kairoVideoTutorialCatalog.first()) }
    var isPlaying by remember { mutableStateOf(true) }

    val infiniteTransition = rememberInfiniteTransition(label = "tutorial_video_anim")
    val animProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "lesson_progress",
    )
    val playProgress = if (isPlaying) animProgress else 0.42f

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF141820),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = Color(0xFF00E5FF))
                    Column {
                        Text("KAIRO Interactive Video Academy", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                        Text("Live visual demonstrations right inside your editor", style = MaterialTheme.typography.bodySmall, color = Color(0xFF9AA3B5))
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close tutorials", tint = Color.White)
                }
            }

            // Lesson Selector Chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                kairoVideoTutorialCatalog.forEach { lesson ->
                    FilterChip(
                        selected = selectedLesson.id == lesson.id,
                        onClick = { selectedLesson = lesson },
                        label = { Text(lesson.title.substringBefore(" &")) },
                    )
                }
            }

            // Animated Video Lesson Canvas Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF0A0F18), Color(0xFF111927)),
                        ),
                    )
                    .border(1.dp, Color(0xFF283449), RoundedCornerShape(16.dp)),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    when (selectedLesson.id) {
                        "PLAYHEAD_TIMELINE" -> {
                            // Moving timeline clips beneath fixed cyan playhead at w/2
                            val shift = (playProgress - 0.5f) * w * 0.45f
                            val trackY = h * 0.42f
                            drawRoundRect(
                                color = Color(0xFF1F6FEB),
                                topLeft = Offset(w * 0.12f - shift, trackY),
                                size = Size(w * 0.34f, 36.dp.toPx()),
                                cornerRadius = CornerRadius(8.dp.toPx()),
                            )
                            drawRoundRect(
                                color = Color(0xFF7C3AED),
                                topLeft = Offset(w * 0.48f - shift, trackY),
                                size = Size(w * 0.38f, 36.dp.toPx()),
                                cornerRadius = CornerRadius(8.dp.toPx()),
                            )
                            drawRoundRect(
                                color = Color(0xFF0EA5E9).copy(alpha = 0.45f),
                                topLeft = Offset(w * 0.16f - shift, trackY + 46.dp.toPx()),
                                size = Size(w * 0.68f, 22.dp.toPx()),
                                cornerRadius = CornerRadius(6.dp.toPx()),
                            )
                            // Locked Center Cyan Playhead
                            drawLine(
                                color = Color(0xFF00E5FF),
                                start = Offset(w * 0.5f, 16.dp.toPx()),
                                end = Offset(w * 0.5f, h - 18.dp.toPx()),
                                strokeWidth = 3.dp.toPx(),
                            )
                            drawCircle(color = Color(0xFF00E5FF), radius = 5.dp.toPx(), center = Offset(w * 0.5f, 16.dp.toPx()))
                        }

                        "KEYFRAMES" -> {
                            // Velocity curve + moving keyframe diamond
                            val curvePath = Path().apply {
                                moveTo(w * 0.12f, h * 0.72f)
                                cubicTo(w * 0.36f, h * 0.70f, w * 0.45f, h * 0.22f, w * 0.88f, h * 0.24f)
                            }
                            drawPath(curvePath, color = Color(0xFF00E5FF), style = Stroke(width = 3.dp.toPx()))
                            val kx = w * (0.12f + 0.76f * playProgress)
                            val ky = h * (0.72f - 0.48f * kotlin.math.sin(playProgress * kotlin.math.PI / 2f).toFloat())
                            val d = 8.dp.toPx()
                            val diamond = Path().apply {
                                moveTo(kx, ky - d)
                                lineTo(kx + d, ky)
                                lineTo(kx, ky + d)
                                lineTo(kx - d, ky)
                                close()
                            }
                            drawPath(diamond, color = Color(0xFFFFD166))
                        }

                        "BEAT_CUTS" -> {
                            // Audio waveform bars + pulsing cyan/gold beat markers
                            val bars = 28
                            val step = (w * 0.84f) / bars
                            for (i in 0 until bars) {
                                val x = w * 0.08f + i * step
                                val active = (i.toFloat() / bars) <= playProgress
                                val isBeat = i % 5 == 0
                                val bh = if (isBeat) h * 0.48f else h * (0.16f + (i % 3) * 0.08f)
                                drawRoundRect(
                                    color = when {
                                        isBeat && active -> Color(0xFFFFD166)
                                        active -> Color(0xFF00E5FF)
                                        else -> Color(0xFF2B3548)
                                    },
                                    topLeft = Offset(x, h * 0.52f - bh / 2f),
                                    size = Size(step * 0.62f, bh),
                                    cornerRadius = CornerRadius(3.dp.toPx()),
                                )
                            }
                        }

                        "REMOVE_BG" -> {
                            // Background fading out -> subject glowing silhouette
                            val alphaFade = (1f - playProgress).coerceIn(0.08f, 0.85f)
                            drawRect(
                                color = Color(0xFF334155).copy(alpha = alphaFade),
                                topLeft = Offset(w * 0.15f, h * 0.16f),
                                size = Size(w * 0.7f, h * 0.68f),
                            )
                            drawCircle(
                                color = Color(0xFF00E5FF).copy(alpha = 0.25f),
                                radius = 44.dp.toPx(),
                                center = Offset(w * 0.5f, h * 0.5f),
                            )
                            drawCircle(
                                color = Color(0xFF00E5FF),
                                radius = 22.dp.toPx(),
                                center = Offset(w * 0.5f, h * 0.36f),
                            )
                            drawRoundRect(
                                color = Color(0xFF00E5FF),
                                topLeft = Offset(w * 0.5f - 28.dp.toPx(), h * 0.50f),
                                size = Size(56.dp.toPx(), 48.dp.toPx()),
                                cornerRadius = CornerRadius(18.dp.toPx()),
                            )
                        }

                        else -> {
                            // AI node graph / Export pulse
                            val c1 = Offset(w * 0.22f, h * 0.5f)
                            val c2 = Offset(w * 0.5f, h * 0.35f)
                            val c3 = Offset(w * 0.78f, h * 0.55f)
                            drawLine(Color(0xFF00E5FF), c1, c2, strokeWidth = 3.dp.toPx())
                            drawLine(Color(0xFF8B5CF6), c2, c3, strokeWidth = 3.dp.toPx())
                            drawCircle(Color(0xFF00E5FF), radius = 14.dp.toPx() + 4f * playProgress, center = c1)
                            drawCircle(Color(0xFF8B5CF6), radius = 18.dp.toPx(), center = c2)
                            drawCircle(Color(0xFF10B981), radius = 14.dp.toPx(), center = c3)
                        }
                    }

                    // Bottom simulated video progress scrub bar
                    drawRoundRect(
                        color = Color(0xFF263042),
                        topLeft = Offset(12.dp.toPx(), h - 10.dp.toPx()),
                        size = Size(w - 24.dp.toPx(), 4.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                    )
                    drawRoundRect(
                        color = Color(0xFF00E5FF),
                        topLeft = Offset(12.dp.toPx(), h - 10.dp.toPx()),
                        size = Size((w - 24.dp.toPx()) * playProgress, 4.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(selectedLesson.durationLabel, style = MaterialTheme.typography.labelSmall, color = Color(0xFF00E5FF))
                }

                IconButton(
                    onClick = { isPlaying = !isPlaying },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause lesson" else "Play lesson",
                        tint = Color.White,
                    )
                }
            }

            Text(selectedLesson.title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
            Text(selectedLesson.summary, style = MaterialTheme.typography.bodySmall, color = Color(0xFF9AA3B5))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF1B202C),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    selectedLesson.steps.forEach { line ->
                        Text(line, style = MaterialTheme.typography.bodySmall, color = Color(0xFFE2E8F0))
                    }
                }
            }

            Button(
                onClick = {
                    onTryWorkflow(selectedLesson.id)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF00E5FF),
                    contentColor = Color(0xFF061018),
                ),
                modifier = Modifier.fillMaxWidth().testTag("tutorial_try_in_editor_button"),
            ) {
                Text("Try This Workflow in Editor", fontWeight = FontWeight.Bold)
            }

            val context = LocalContext.current
            OutlinedButton(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(com.example.data.local.KAIRO_VELVET_MIDNIGHT_DISCORD_URL)),
                        )
                    }
                },
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFA78BFA)),
                modifier = Modifier.fillMaxWidth().testTag("tutorial_velvet_midnight_discord_button"),
            ) {
                Icon(Icons.Rounded.Forum, contentDescription = null, tint = Color(0xFFA78BFA), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Tutorials & Friends — Join Velvet & Midnight Discord", color = Color.White)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = Color(0xFF00E5FF), modifier = Modifier.size(14.dp))
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
