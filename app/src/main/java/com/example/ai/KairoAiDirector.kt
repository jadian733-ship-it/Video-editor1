package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.core.model.AiDirectorPlan
import com.example.core.model.EffectType
import com.example.core.model.KairoViralStyles
import com.example.core.model.TimelineProjectDocument
import com.example.core.model.TrackType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json

private const val TAG = "KairoAiDirector"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed interface AiDirectorUiState {
    data object Idle : AiDirectorUiState
    data class Loading(val stage: String = "Analyzing clips & rhythm...") : AiDirectorUiState
    data class Streaming(val streamedChars: Int, val stage: String = "Crafting your edit recipe...") : AiDirectorUiState
    data class Success(val plan: AiDirectorPlan, val modelUsed: String) : AiDirectorUiState
    data class Error(val message: String) : AiDirectorUiState
}

class KairoAiDirector {

    private val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true }

    private val planSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "editTitle" to Schema.string("Short punchy 2-4 word project title"),
                "summary" to Schema.string("1-2 plain English sentences describing how the edit will look and feel"),
                "recommendedStyleId" to Schema.enumeration(
                    values = KairoViralStyles.recipes.map { it.id },
                    description = "Closest matching base viral style recipe",
                ),
                "aspectRatio" to Schema.enumeration(
                    values = listOf("9:16", "16:9", "1:1", "4:5"),
                    description = "Best aspect ratio for the edit",
                ),
                "targetBpm" to Schema.integer("BPM tempo between 85 and 165"),
                "cutIntensity" to Schema.enumeration(
                    values = listOf("CHILL", "BALANCED", "RAPID_DROP"),
                    description = "Pace of cuts on beats",
                ),
                "useBeatCuts" to Schema.boolean("True to slice/sync clips to musical beats"),
                "addBeatFlash" to Schema.boolean("True to trigger flash/impact hits on drop cuts"),
                "alternateMirrorFlips" to Schema.boolean("True to alternate horizontal mirror flips on successive cuts like viral velocity car edits"),
                "addGhostOverlay" to Schema.boolean("True to layer a double-exposure translucent ghost overlay clip"),
                "speedRampPreset" to Schema.enumeration(
                    values = listOf("Hero", "Bullet", "Montage", "Jump Cut", "Flash In", "Flash Out"),
                    description = "Velocity speed curve preset",
                ),
                "motionPreset" to Schema.enumeration(
                    values = listOf("Ken Burns Out", "Ken Burns In", "Pop-In Bounce", "Slide In Left", "Fade In & Out"),
                    description = "Dynamic keyframe motion curve",
                ),
                "shaderEffects" to Schema.array(
                    items = Schema.enumeration(
                        values = listOf(
                            EffectType.ZOOM_BLUR.name,
                            EffectType.RADIAL_BLUR.name,
                            EffectType.MOTION_BLUR.name,
                            EffectType.CHROMATIC_ABERRATION.name,
                            EffectType.RGB_SPLIT.name,
                            EffectType.FLASH.name,
                            EffectType.ANIME_SHAKE.name,
                            EffectType.IMPACT_FRAME.name,
                            EffectType.MANGA_FLASH.name,
                            EffectType.HALATION.name,
                            EffectType.VIGNETTE.name,
                            EffectType.SHARPEN.name,
                            EffectType.GRAIN.name,
                            EffectType.DREAMY_SOFT.name,
                            EffectType.STROBE_PULSE.name,
                            EffectType.GLOW.name,
                        ),
                    ),
                    description = "2 to 4 shader enum names to stack cleanly",
                ),
                "transitionName" to Schema.enumeration(
                    values = listOf("Flash Cut", "Zoom In", "Glitch", "Whip Pan", "Dissolve"),
                    description = "Transition between cuts",
                ),
                "moodLutName" to Schema.enumeration(
                    values = listOf("Midnight", "Cyber", "Teal & Orange", "Film", "Kodak 2383", "Anime Pop", "Clean"),
                    description = "Color grade LUT preset",
                ),
                "contrast" to Schema.double("Contrast value between 0.95 and 1.35"),
                "saturation" to Schema.double("Saturation value between 0.55 and 1.20 (use 0.65-0.78 for moody street car edits)"),
                "audioPreset" to Schema.enumeration(
                    values = listOf("AMV Punch", "Deep Sub", "Vocal Clarity", "Lo-Fi Warm", "Arena Space"),
                    description = "Audio mastering EQ preset",
                ),
                "hookCaptionText" to Schema.string("Short optional 1-3 word opening hook title (empty string if clean edit without text)"),
                "captionPreset" to Schema.enumeration(
                    values = listOf("Manga Impact", "Neon Karaoke", "Bold Subtitle", "Slide Up"),
                    description = "Text style if hookCaptionText is non-empty",
                ),
                "directorTips" to Schema.array(
                    items = Schema.string(),
                    description = "3 short beginner-friendly tips explaining what this edit does and how to customize it",
                ),
            ),
            optionalProperties = listOf("hookCaptionText", "directorTips"),
        )
    }

    private val directorSystemInstruction by lazy {
        content {
            text(
                """
                You are Kairo AI Auto-Director, an expert short-form video, car-phonk velocity, and AMV editor.
                Your job is to make pro-grade edits effortless for beginners: turn any user request + timeline metadata
                into a clean, concrete, executable JSON edit plan that Kairo Studio applies automatically in 1 tap.

                Editing mastery rules:
                - For viral car / R34 / phonk / drift velocity edits: use 9:16, 130-142 BPM, RAPID_DROP, useBeatCuts=true,
                  addBeatFlash=true, alternateMirrorFlips=true, addGhostOverlay=true (for double exposure),
                  speedRampPreset="Hero" or "Bullet", motionPreset="Ken Burns Out",
                  shaderEffects=["ZOOM_BLUR","CHROMATIC_ABERRATION","SHARPEN","VIGNETTE"] (or RADIAL_BLUR for wheel spins),
                  moodLutName="Midnight", contrast ~1.26, saturation ~0.68-0.75, transitionName="Flash Cut", audioPreset="AMV Punch".
                - For anime / AMV impact edits: use RAPID_DROP, "Jump Cut" or "Bullet", IMPACT_FRAME/MANGA_FLASH/ANIME_SHAKE/RGB_SPLIT, "Whip Pan".
                - For aesthetic/chill/daylight reels: use CHILL or BALANCED, alternateMirrorFlips=false, "Ken Burns In", HALATION/GRAIN/VIGNETTE, "Kodak 2383", "Dissolve".
                - Keep hookCaptionText concise (or "" if user didn't ask for text).
                - Keep directorTips super clear, zero jargon, 1 sentence each.
                """.trimIndent(),
            )
        }
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = planSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; use LOW cleanly.
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = directorSystemInstruction,
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = directorSystemInstruction,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel, String) -> T,
    ): Pair<T, String> {
        val activeModel = runCatching { primaryModel }.getOrElse { err ->
            throw IllegalStateException(
                "Cloud AI Director is unavailable because Firebase is not configured in this APK build. Use the 1-tap Style Presets or bundle google-services.json.",
                err,
            )
        }
        try {
            val res = withTimeout(PRIMARY_TIMEOUT_MS) { block(activeModel, PRIMARY_MODEL) }
            return res to PRIMARY_MODEL
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back to $FALLBACK_MODEL", e)
        }
        val fallbackRes = withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel, FALLBACK_MODEL) }
        return fallbackRes to FALLBACK_MODEL
    }

    suspend fun generateEditPlan(
        userGoal: String,
        document: TimelineProjectDocument,
        previewBitmap: Bitmap? = null,
        onStreamProgress: (Int) -> Unit = {},
    ): Pair<AiDirectorPlan, String> {
        val visualClips = document.clips.filter {
            it.mediaType == TrackType.VIDEO || it.mediaType == TrackType.IMAGE
        }
        val audioClips = document.clips.filter { it.mediaType == TrackType.AUDIO }
        val beatCount = document.markers.count { it.isBeatMarker }

        val timelineContext = buildString {
            appendLine("User Editing Goal: ${userGoal.trim().ifBlank { "Make a viral velocity beat-synced edit like a pro R34 car reel" }}")
            appendLine("Project Title: ${document.title}")
            appendLine("Total Timeline Duration: ${document.totalDurationMs} ms")
            appendLine("Current Aspect Ratio: ${document.aspectRatio.label}, BPM: ${document.bpm.toInt()}, Beat Markers: $beatCount")
            appendLine("Visual Clips (${visualClips.size}): ${visualClips.take(8).joinToString { "${it.title} (${it.durationMs}ms)" }}")
            appendLine("Audio Clips (${audioClips.size}): ${audioClips.take(4).joinToString { "${it.title} (${it.durationMs}ms)" }}")
        }

        val scaledBitmap = previewBitmap?.let { downscaleForAi(it, maxEdgePx = 768) }
        val multimodalContent = content {
            if (scaledBitmap != null) {
                image(scaledBitmap)
                text("Attached is a frame from the user's timeline footage. Inspect subject, lighting, and energy.\n\n$timelineContext")
            } else {
                text(timelineContext)
            }
        }

        val (rawJson, usedModel) = runWithFallback { model, _ ->
            val buffer = StringBuilder()
            model.generateContentStream(multimodalContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamProgress(buffer.length)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI Director returned an empty response.")
        }

        val parsed = jsonParser.decodeFromString<AiDirectorPlan>(rawJson)
        return parsed to usedModel
    }

    private fun downscaleForAi(source: Bitmap, maxEdgePx: Int): Bitmap {
        val w = source.width
        val h = source.height
        if (w <= maxEdgePx && h <= maxEdgePx) return source
        val scale = maxEdgePx.toFloat() / maxOf(w, h).toFloat()
        val dstW = (w * scale).toInt().coerceAtLeast(64)
        val dstH = (h * scale).toInt().coerceAtLeast(64)
        return Bitmap.createScaledBitmap(source, dstW, dstH, true)
    }
}
