package com.example.ai

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.core.model.AiDirectorPlan
import com.example.core.model.EffectType
import com.example.core.model.KairoViralStyles
import com.example.core.model.TimelineProjectDocument
import com.example.core.model.TrackType
import com.example.security.AiProviderMode
import com.example.security.KairoEncryptedVault
import com.example.security.KairoSecurityScanner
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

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

class KairoAiDirector(
    private val encryptedVault: KairoEncryptedVault? = null,
) {

    private val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true }
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val systemPromptText: String = """
        You are Kairo AI Auto-Director, an expert short-form video, car-phonk velocity, and AMV editor.
        Turn any user request + timeline metadata into a clean, concrete, executable JSON edit plan that Kairo Studio applies automatically in 1 tap.

        Output strictly valid JSON matching this schema (no markdown fences):
        {
          "editTitle": "2-4 word title",
          "summary": "1-2 short sentences",
          "recommendedStyleId": one of [${KairoViralStyles.recipes.joinToString(",") { "\"${it.id}\"" }}],
          "aspectRatio": one of ["9:16","16:9","1:1","4:5"],
          "targetBpm": integer 85..165,
          "cutIntensity": one of ["CHILL","BALANCED","RAPID_DROP"],
          "useBeatCuts": boolean,
          "addBeatFlash": boolean,
          "alternateMirrorFlips": boolean,
          "addGhostOverlay": boolean,
          "speedRampPreset": one of ["Hero","Bullet","Montage","Jump Cut","Flash In","Flash Out"],
          "motionPreset": one of ["Ken Burns Out","Ken Burns In","Pop-In Bounce","Slide In Left","Fade In & Out"],
          "shaderEffects": array of 2..4 from ["ZOOM_BLUR","RADIAL_BLUR","MOTION_BLUR","CHROMATIC_ABERRATION","RGB_SPLIT","FLASH","ANIME_SHAKE","IMPACT_FRAME","MANGA_FLASH","HALATION","VIGNETTE","SHARPEN","GRAIN","DREAMY_SOFT","STROBE_PULSE","GLOW"],
          "transitionName": one of ["Flash Cut","Zoom In","Glitch","Whip Pan","Dissolve"],
          "moodLutName": one of ["Midnight","Cyber","Teal & Orange","Film","Kodak 2383","Anime Pop","Clean"],
          "contrast": number 0.95..1.35,
          "saturation": number 0.55..1.20,
          "audioPreset": one of ["AMV Punch","Deep Sub","Vocal Clarity","Lo-Fi Warm","Arena Space"],
          "hookCaptionText": "optional 1-3 word hook or empty string",
          "captionPreset": one of ["Manga Impact","Neon Karaoke","Bold Subtitle","Slide Up"],
          "directorTips": ["tip 1", "tip 2", "tip 3"]
        }

        Editing mastery rules:
        - For viral car / R34 / phonk / drift velocity edits: 9:16, 130-142 BPM, RAPID_DROP, useBeatCuts=true, addBeatFlash=true, alternateMirrorFlips=true, addGhostOverlay=true, speedRampPreset="Hero" or "Bullet", motionPreset="Ken Burns Out", shaderEffects=["ZOOM_BLUR","CHROMATIC_ABERRATION","SHARPEN","VIGNETTE"], moodLutName="Midnight", contrast ~1.26, saturation ~0.70, transitionName="Flash Cut", audioPreset="AMV Punch".
        - For anime / AMV impact edits: RAPID_DROP, "Jump Cut" or "Bullet", IMPACT_FRAME/MANGA_FLASH/ANIME_SHAKE/RGB_SPLIT, "Whip Pan".
        - For aesthetic/chill reels: CHILL/BALANCED, alternateMirrorFlips=false, "Ken Burns In", HALATION/GRAIN/VIGNETTE, "Kodak 2383", "Dissolve".
    """.trimIndent()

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
                "saturation" to Schema.double("Saturation value between 0.55 and 1.20"),
                "audioPreset" to Schema.enumeration(
                    values = listOf("AMV Punch", "Deep Sub", "Vocal Clarity", "Lo-Fi Warm", "Arena Space"),
                    description = "Audio mastering EQ preset",
                ),
                "hookCaptionText" to Schema.string("Short optional 1-3 word opening hook title"),
                "captionPreset" to Schema.enumeration(
                    values = listOf("Manga Impact", "Neon Karaoke", "Bold Subtitle", "Slide Up"),
                    description = "Text style if hookCaptionText is non-empty",
                ),
                "directorTips" to Schema.array(
                    items = Schema.string(),
                    description = "3 short beginner-friendly tips",
                ),
            ),
            optionalProperties = listOf("hookCaptionText", "directorTips"),
        )
    }

    private val directorSystemInstruction by lazy {
        content { text(systemPromptText) }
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
                "Cloud AI Director requires either Firebase AI Logic or an encrypted Puter / Custom AI token in AI Settings.",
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
        val activeProvider = encryptedVault?.getAiProviderMode() ?: AiProviderMode.KAIRO_CLOUD

        return when (activeProvider) {
            AiProviderMode.PUTER_JS -> generateViaPuter(timelineContext, scaledBitmap, onStreamProgress)
            AiProviderMode.CUSTOM_TOKEN -> generateViaCustomEndpoint(timelineContext, scaledBitmap, onStreamProgress)
            AiProviderMode.KAIRO_CLOUD -> generateViaFirebaseAiLogic(timelineContext, scaledBitmap, onStreamProgress)
        }
    }

    private suspend fun generateViaFirebaseAiLogic(
        timelineContext: String,
        scaledBitmap: Bitmap?,
        onStreamProgress: (Int) -> Unit,
    ): Pair<AiDirectorPlan, String> {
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

        val parsed = jsonParser.decodeFromString<AiDirectorPlan>(extractJsonObject(rawJson))
        return parsed to usedModel
    }

    private suspend fun generateViaPuter(
        timelineContext: String,
        scaledBitmap: Bitmap?,
        onStreamProgress: (Int) -> Unit,
    ): Pair<AiDirectorPlan, String> = withContext(Dispatchers.IO) {
        val vault = encryptedVault
            ?: throw IllegalStateException("Encrypted Vault unavailable.")
        val token = vault.getSecret(KairoEncryptedVault.KEY_PUTER_TOKEN)
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Puter Auth Token not set. Tap 'AI Accounts & Tokens' to sign in with Puter.")
        val modelName = vault.getSecret(KairoEncryptedVault.KEY_PUTER_MODEL)?.takeIf { it.isNotBlank() } ?: "gpt-4o"

        val driver = when {
            modelName.contains("claude", ignoreCase = true) -> "claude"
            modelName.contains("gemini", ignoreCase = true) -> "gemini"
            modelName.contains("deepseek", ignoreCase = true) -> "deepseek"
            else -> "openai-completion"
        }

        val userContentElement = if (scaledBitmap != null) {
            val b64 = bitmapToBase64Jpeg(scaledBitmap)
            buildJsonArray {
                add(buildJsonObject {
                    put("type", JsonPrimitive("text"))
                    put("text", JsonPrimitive(timelineContext))
                })
                add(buildJsonObject {
                    put("type", JsonPrimitive("image_url"))
                    put("image_url", buildJsonObject {
                        put("url", JsonPrimitive("data:image/jpeg;base64,$b64"))
                    })
                })
            }
        } else {
            JsonPrimitive(timelineContext)
        }

        val payload = buildJsonObject {
            put("interface", JsonPrimitive("puter-chat-completion"))
            put("driver", JsonPrimitive(driver))
            put("method", JsonPrimitive("complete"))
            put("auth_token", JsonPrimitive(token))
            put("args", buildJsonObject {
                put("model", JsonPrimitive(modelName))
                put("messages", buildJsonArray {
                    add(buildJsonObject {
                        put("role", JsonPrimitive("system"))
                        put("content", JsonPrimitive(systemPromptText))
                    })
                    add(buildJsonObject {
                        put("role", JsonPrimitive("user"))
                        put("content", userContentElement)
                    })
                })
            })
        }

        onStreamProgress(18)
        val req = Request.Builder()
            .url("https://api.puter.com/drivers/call")
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        val responseText = httpClient.newCall(req).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Puter AI error (HTTP ${resp.code}). Verify your Puter login/token.")
            }
            bodyStr
        }
        onStreamProgress(responseText.length)
        val contentText = extractCompletionText(responseText)
        val parsed = jsonParser.decodeFromString<AiDirectorPlan>(extractJsonObject(contentText))
        parsed to "Puter ($modelName)"
    }

    private suspend fun generateViaCustomEndpoint(
        timelineContext: String,
        scaledBitmap: Bitmap?,
        onStreamProgress: (Int) -> Unit,
    ): Pair<AiDirectorPlan, String> = withContext(Dispatchers.IO) {
        val vault = encryptedVault
            ?: throw IllegalStateException("Encrypted Vault unavailable.")
        val baseUrl = vault.getSecret(KairoEncryptedVault.KEY_AI_BASE_URL)
            ?.takeIf { it.isNotBlank() }
            ?: "https://api.openai.com/v1/chat/completions"
        val apiKey = vault.getSecret(KairoEncryptedVault.KEY_AI_API_KEY)
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Custom AI Token missing. Tap 'AI Accounts & Tokens' to enter your encrypted key.")
        val modelName = vault.getSecret(KairoEncryptedVault.KEY_AI_MODEL)
            ?.takeIf { it.isNotBlank() }
            ?: "gpt-4o-mini"

        val urlScan = KairoSecurityScanner.scanExternalUrl(baseUrl)
        if (!urlScan.safe) {
            throw IllegalStateException(urlScan.summary)
        }

        val userContent = if (scaledBitmap != null && !baseUrl.contains("anthropic.com", ignoreCase = true)) {
            val b64 = bitmapToBase64Jpeg(scaledBitmap)
            buildJsonArray {
                add(buildJsonObject {
                    put("type", JsonPrimitive("text"))
                    put("text", JsonPrimitive(timelineContext))
                })
                add(buildJsonObject {
                    put("type", JsonPrimitive("image_url"))
                    put("image_url", buildJsonObject {
                        put("url", JsonPrimitive("data:image/jpeg;base64,$b64"))
                    })
                })
            }
        } else {
            JsonPrimitive(timelineContext)
        }

        val payload = buildJsonObject {
            put("model", JsonPrimitive(modelName))
            put("temperature", JsonPrimitive(0.4))
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", JsonPrimitive("system"))
                    put("content", JsonPrimitive(systemPromptText))
                })
                add(buildJsonObject {
                    put("role", JsonPrimitive("user"))
                    put("content", userContent)
                })
            })
        }

        onStreamProgress(16)
        val reqBuilder = Request.Builder()
            .url(baseUrl.trim())
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
        if (baseUrl.contains("anthropic.com", ignoreCase = true)) {
            reqBuilder.addHeader("x-api-key", apiKey)
            reqBuilder.addHeader("anthropic-version", "2023-06-01")
        }
        val req = reqBuilder
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        val responseText = httpClient.newCall(req).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("AI Endpoint error (HTTP ${resp.code}). Check model name, URL & token.")
            }
            bodyStr
        }
        onStreamProgress(responseText.length)
        val contentText = extractCompletionText(responseText)
        val parsed = jsonParser.decodeFromString<AiDirectorPlan>(extractJsonObject(contentText))
        parsed to "Custom AI ($modelName)"
    }

    private fun extractCompletionText(rawBody: String): String {
        val root = runCatching { jsonParser.parseToJsonElement(rawBody).jsonObject }.getOrNull()
            ?: return rawBody

        // Puter driver format: { result: { message: { content: "..." or [{text: "..."}] } } }
        val puterMsg = root["result"]?.let { it as? JsonObject }?.get("message")?.let { it as? JsonObject }
        if (puterMsg != null) {
            val contentEl = puterMsg["content"]
            if (contentEl is JsonPrimitive) return contentEl.contentOrNull.orEmpty()
            if (contentEl is JsonArray) {
                return contentEl.mapNotNull { item ->
                    (item as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull
                }.joinToString("\n")
            }
        }

        // OpenAI / OpenRouter / Groq / Ollama format: { choices: [{ message: { content: "..." } }] }
        val choices = root["choices"] as? JsonArray
        val firstChoice = choices?.firstOrNull() as? JsonObject
        val msgContent = (firstChoice?.get("message") as? JsonObject)?.get("content")
        if (msgContent is JsonPrimitive) return msgContent.contentOrNull.orEmpty()

        // Anthropic Messages format: { content: [{ type: "text", text: "..." }] }
        val contentArr = root["content"] as? JsonArray
        if (contentArr != null) {
            return contentArr.mapNotNull { el ->
                (el as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull
            }.joinToString("\n")
        }

        return rawBody
    }

    private fun extractJsonObject(raw: String): String {
        val stripped = raw
            .replace("```json", "", ignoreCase = true)
            .replace("```", "")
            .trim()
        val start = stripped.indexOf('{')
        val end = stripped.lastIndexOf('}')
        return if (start >= 0 && end > start) {
            stripped.substring(start, end + 1)
        } else {
            stripped
        }
    }

    private fun bitmapToBase64Jpeg(bitmap: Bitmap): String {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 78, baos)
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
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
