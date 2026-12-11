package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.AspectRatioPreset
import com.example.data.local.ShortsFeedSnapshot
import com.example.media.SfxPreset
import com.example.media.SfxSynthesizer
import com.example.ui.components.KairoMetricBadge
import com.example.ui.theme.KairoHotPink
import com.example.ui.theme.KairoNeonGreen
import com.example.ui.theme.KairoPureWhite
import com.example.ui.theme.KairoVibrantBlue
import com.example.ui.theme.KairoVibrantPurple
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.random.Random

data class ChaosChallengePrompt(
    val title: String,
    val prompt: String,
    val bpm: Int,
    val ratio: AspectRatioPreset,
    val accentColor: Color,
)

@Composable
fun KairoChaosScreen(
    shortsState: ShortsFeedSnapshot,
    onAddAura: (delta: Int, badge: String?, streakIncrement: Boolean) -> Unit,
    onLaunchChallengeStudio: (title: String, ratio: AspectRatioPreset, bpm: Int) -> Unit,
    onOpenForYouFeed: () -> Unit,
    onStatusToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val fortunes = remember {
        listOf(
            "Your next 142 BPM Phonk cut is about to go stupidly viral no cap 🔥",
            "Aura forecast: +5000 when you drop that mirror flip on beat 4 ⚡",
            "Locked in at 2am? Don't forget to hit Save Backup or regret it 😭",
            "Hot take: Green + Pink + Purple edits automatically hit harder 💯",
            "POV: you added 3 layers of RGB Split and somehow it looks goated 💀",
            "Mystery buff active: every tap on the soundboard gives +15 Aura today!",
        )
    }

    val challenges = remember {
        listOf(
            ChaosChallengePrompt(
                title = "Midnight R34 Phonk",
                prompt = "12-sec drift cut @ 144 BPM • Halation + Alternating Mirror Flips + Bass Shake",
                bpm = 144,
                ratio = AspectRatioPreset.RATIO_9_16,
                accentColor = KairoVibrantBlue,
            ),
            ChaosChallengePrompt(
                title = "Unhinged Meme Speedrun",
                prompt = "9-sec chaotic montage • Glitch Zap SFX every 0.8s + Zoom Blur + Giant Bold Captions",
                bpm = 128,
                ratio = AspectRatioPreset.RATIO_9_16,
                accentColor = KairoHotPink,
            ),
            ChaosChallengePrompt(
                title = "Anime Villain Monologue",
                prompt = "16-sec dark sakuga cut @ 150 BPM • Manga Flash + Chromatic Aberration + Tape Stop",
                bpm = 150,
                ratio = AspectRatioPreset.RATIO_16_9,
                accentColor = KairoVibrantPurple,
            ),
            ChaosChallengePrompt(
                title = "Neon Toxic Drift",
                prompt = "15-sec hyper-saturated Night City reel @ 136 BPM • Emerald + Electric Blue Grade",
                bpm = 136,
                ratio = AspectRatioPreset.RATIO_9_16,
                accentColor = KairoNeonGreen,
            ),
            ChaosChallengePrompt(
                title = "Crisp White Minimalist Beat",
                prompt = "Clean flash-frame cut • Pure White Strobe + Smooth Ease-Out Diamond Keyframes",
                bpm = 124,
                ratio = AspectRatioPreset.RATIO_4_5,
                accentColor = KairoPureWhite,
            ),
        )
    }

    val captionTemplates = remember {
        listOf(
            "locked in for 4 hours on this transition rate 1-10 🔥⚡ #kairo #phonk #velocity #viral",
            "wait until the beat switches at 0:04 💀😭 #edit #amv #fyp #kairo",
            "no cap this preset carried my whole timeline 💯🚗 #r34 #car #reels",
            "3am editing brainrot goes crazy 😭⚡ #meme #random #kairo #editor",
            "aura +99999 after hitting that Auto Beat Match ✨🔥 #amv #anime #sakuga",
        )
    }

    var fortuneIndex by remember { mutableIntStateOf(0) }
    var challengeIndex by remember { mutableIntStateOf(0) }
    var captionIndex by remember { mutableIntStateOf(0) }
    var lastTapResult by remember { mutableStateOf("Tap the pulsing ring right when it turns NEON!") }
    var tapCombo by remember { mutableIntStateOf(0) }

    val auraRank = remember(shortsState.auraScore) {
        when {
            shortsState.auraScore >= 10_000 -> "KAIRO Mythic"
            shortsState.auraScore >= 4_000 -> "Edit Demon"
            shortsState.auraScore >= 2_000 -> "Main Character"
            shortsState.auraScore >= 1_000 -> "Locked In"
            else -> "Rookie Editor"
        }
    }

    val activeChallenge = challenges[challengeIndex % challenges.size]

    val inf = rememberInfiniteTransition(label = "chaos_beat")
    val pulse by inf.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(430, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse",
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0B10)),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Vibrant Multi-Color Hero Card (Green + Purple + Pink + Blue + White)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF1A0F36),
                                Color(0xFF3E0F30),
                                Color(0xFF0B2F4A),
                                Color(0xFF0E3323),
                            ),
                        ),
                    )
                    .border(1.5.dp, KairoHotPink.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                    .padding(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        KairoMetricBadge("VIBE & CHAOS LAB", accent = KairoNeonGreen, icon = Icons.Rounded.Casino)
                        KairoMetricBadge("AURA: ${shortsState.auraScore}", accent = KairoHotPink, icon = Icons.Rounded.Bolt)
                    }
                    Text(
                        text = "Random Fun, Soundboard & Aura Grinder",
                        style = MaterialTheme.typography.headlineMedium,
                        color = KairoPureWhite,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Rank: $auraRank • Streak: ${shortsState.chaosStreak}x • Badges: ${shortsState.unlockedBadges.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = KairoVibrantBlue,
                    )
                    Surface(
                        onClick = {
                            fortuneIndex = (fortuneIndex + 1 + Random.nextInt(1, fortunes.size)) % fortunes.size
                            onAddAura(10, "Fortune Teller", false)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0x880B0D14),
                        border = BorderStroke(1.dp, KairoVibrantPurple.copy(alpha = 0.65f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = KairoVibrantPurple)
                            Text(
                                text = fortunes[fortuneIndex],
                                style = MaterialTheme.typography.bodyMedium,
                                color = KairoPureWhite,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // 2. 140 BPM Rhythm / Aura Tapper Mini-Game
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF131621),
                border = BorderStroke(1.5.dp, KairoVibrantBlue.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("140 BPM Aura Beat Tapper", style = MaterialTheme.typography.titleMedium, color = KairoPureWhite, fontWeight = FontWeight.Bold)
                        KairoMetricBadge("COMBO ${tapCombo}x", accent = KairoNeonGreen)
                    }
                    Box(
                        modifier = Modifier
                            .size(126.dp)
                            .clip(CircleShape)
                            .clickable {
                                val dist = abs(pulse - 0.9f)
                                if (dist <= 0.22f) {
                                    tapCombo += 1
                                    val bonus = 50 + tapCombo * 15
                                    lastTapResult = "PERFECT HIT!! +$bonus Aura (${tapCombo}x combo) ⚡"
                                    onAddAura(bonus, if (tapCombo >= 5) "Rhythm Demon" else null, tapCombo == 3)
                                    scope.launch(Dispatchers.IO) { playSfxQuick(SfxPreset.CRYSTAL_CHIME) }
                                } else {
                                    tapCombo = 0
                                    lastTapResult = "A tiny bit early/late (+5 Aura) — watch the pink peak!"
                                    onAddAura(5, null, false)
                                    scope.launch(Dispatchers.IO) { playSfxQuick(SfxPreset.AMV_SNARE) }
                                }
                            }
                            .testTag("chaos_beat_tapper_circle"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val ringColor = when {
                                pulse >= 0.78f -> KairoNeonGreen
                                pulse >= 0.52f -> KairoHotPink
                                else -> KairoVibrantPurple
                            }
                            drawCircle(
                                color = ringColor.copy(alpha = 0.22f),
                                radius = (size.minDimension * 0.48f),
                            )
                            drawCircle(
                                color = ringColor,
                                radius = (size.minDimension * 0.22f + size.minDimension * 0.24f * pulse),
                                style = Stroke(width = 7f),
                            )
                        }
                        Text("TAP!", style = MaterialTheme.typography.titleLarge, color = KairoPureWhite, fontWeight = FontWeight.ExtraBold)
                    }
                    Text(
                        text = lastTapResult,
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoNeonGreen,
                    )
                }
            }
        }

        // 3. Instant Meme & AMV Soundboard (Multi-Color Pads!)
        item {
            val sfxItems = remember {
                listOf(
                    Triple(SfxPreset.SUB_IMPACT, "Vine Boom / Drop", KairoHotPink),
                    Triple(SfxPreset.ANIME_SHING, "Anime Shing", KairoVibrantBlue),
                    Triple(SfxPreset.GLITCH_ZAP, "Glitch Zap", KairoNeonGreen),
                    Triple(SfxPreset.TAPE_STOP, "Tape Stop", KairoVibrantPurple),
                    Triple(SfxPreset.WHOOSH_RISER, "Whoosh Riser", KairoPureWhite),
                    Triple(SfxPreset.SUB_BOOM, "808 Boom", KairoHotPink),
                    Triple(SfxPreset.AMV_SNARE, "AMV Snare", KairoNeonGreen),
                    Triple(SfxPreset.CRYSTAL_CHIME, "Crystal Ping", KairoVibrantBlue),
                )
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF131621),
                border = BorderStroke(1.5.dp, KairoNeonGreen.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = KairoNeonGreen)
                            Text("Meme & AMV Soundboard", style = MaterialTheme.typography.titleMedium, color = KairoPureWhite, fontWeight = FontWeight.Bold)
                        }
                        KairoMetricBadge("TAP TO PLAY", accent = KairoVibrantPurple)
                    }

                    sfxItems.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { (preset, label, accent) ->
                                Surface(
                                    onClick = {
                                        onAddAura(15, "Soundboard DJ", false)
                                        onStatusToast("Playing $label (+15 Aura)")
                                        scope.launch(Dispatchers.IO) { playSfxQuick(preset) }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = accent.copy(alpha = 0.16f),
                                    border = BorderStroke(1.2.dp, accent.copy(alpha = 0.75f)),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = KairoPureWhite,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Edit Prompt Roulette (Spins a random edit idea & launches Studio)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF131621),
                border = BorderStroke(1.5.dp, activeChallenge.accentColor.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Edit Prompt Roulette", style = MaterialTheme.typography.titleMedium, color = KairoPureWhite, fontWeight = FontWeight.Bold)
                        KairoMetricBadge("${activeChallenge.bpm} BPM", accent = activeChallenge.accentColor)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = activeChallenge.accentColor.copy(alpha = 0.13f),
                        border = BorderStroke(1.dp, activeChallenge.accentColor.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(activeChallenge.title, style = MaterialTheme.typography.titleSmall, color = activeChallenge.accentColor, fontWeight = FontWeight.ExtraBold)
                            Text(activeChallenge.prompt, style = MaterialTheme.typography.bodySmall, color = KairoPureWhite)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                challengeIndex = (challengeIndex + 1 + Random.nextInt(1, challenges.size)) % challenges.size
                                onAddAura(20, null, false)
                            },
                            border = BorderStroke(1.dp, KairoVibrantPurple),
                            modifier = Modifier.weight(1f).testTag("chaos_spin_roulette"),
                        ) {
                            Icon(Icons.Rounded.Casino, contentDescription = null, tint = KairoVibrantPurple, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Spin Again", color = KairoPureWhite)
                        }
                        Button(
                            onClick = {
                                onAddAura(60, "Challenge Accepted", true)
                                onLaunchChallengeStudio(activeChallenge.title, activeChallenge.ratio, activeChallenge.bpm)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = activeChallenge.accentColor, contentColor = Color(0xFF061018)),
                            modifier = Modifier.weight(1f).testTag("chaos_accept_challenge"),
                        ) {
                            Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Accept & Edit", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 5. Random TikTok Caption & Hashtag Generator
        item {
            val currentCaption = captionTemplates[captionIndex % captionTemplates.size]
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF131621),
                border = BorderStroke(1.5.dp, KairoHotPink.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("TikTok Caption & Tag Generator", style = MaterialTheme.typography.titleMedium, color = KairoPureWhite, fontWeight = FontWeight.Bold)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF1A1E2B),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = currentCaption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = KairoPureWhite,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { captionIndex = (captionIndex + 1) % captionTemplates.size },
                            border = BorderStroke(1.dp, KairoHotPink),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("New Caption", color = KairoPureWhite)
                        }
                        Button(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("KAIRO Caption", currentCaption))
                                onAddAura(15, null, false)
                                onStatusToast("Copied viral caption! (+15 Aura)")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = KairoHotPink, contentColor = KairoPureWhite),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 6. Unlocked Badges & Jump Back to For You
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF131621),
                border = BorderStroke(1.dp, KairoVibrantPurple.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Your Unlocked Badges (${shortsState.unlockedBadges.size})", style = MaterialTheme.typography.titleSmall, color = KairoPureWhite, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val badgeColors = listOf(KairoNeonGreen, KairoVibrantPurple, KairoHotPink, KairoVibrantBlue, KairoPureWhite)
                        shortsState.unlockedBadges.forEachIndexed { idx, badge ->
                            KairoMetricBadge(badge, accent = badgeColors[idx % badgeColors.size], icon = Icons.Rounded.Star)
                        }
                    }
                    Button(
                        onClick = onOpenForYouFeed,
                        colors = ButtonDefaults.buttonColors(containerColor = KairoNeonGreen, contentColor = Color(0xFF061018)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Watch For You TikTok Feed", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun playSfxQuick(preset: SfxPreset) {
    runCatching {
        val pcm = SfxSynthesizer.synthesizePcmSamples(preset)
        val bufferSize = (pcm.size * 2).coerceAtLeast(4096)
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(44_100)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(pcm, 0, pcm.size)
        track.play()
        Thread.sleep(preset.durationMs.coerceIn(300L, 1_500L))
        track.stop()
        track.release()
    }
}
