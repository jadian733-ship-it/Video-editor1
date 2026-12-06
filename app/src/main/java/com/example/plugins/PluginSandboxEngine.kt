package com.example.plugins

import com.example.core.model.EffectNode
import com.example.core.model.EffectType
import com.example.data.local.AuditLogDao
import com.example.data.local.AuditLogEntity
import com.example.data.local.InstalledPluginEntity
import com.example.data.local.PluginDao
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.util.UUID

@Serializable
enum class PluginCategory(val label: String) {
    EFFECT("Effects"),
    TRANSITION("Transitions"),
    ANIMATION("Animation"),
    AUDIO("Audio DSP"),
    COLOUR("Colour & LUT"),
    WORKFLOW("Workflow Macro"),
    IMPORT_EXPORT("Import / Export"),
    UI_EXT("Workspace Preset"),
    OPTIONAL_AI_SLOT("External Hook (Opt-In)"),
    DEV_UTILITY("Developer Utility"),
}

@Serializable
enum class PluginCapability(val label: String, val riskNote: String) {
    SHADER_UNIFORM("Shader Uniform Graph", "Reads clip shader uniforms only"),
    AUDIO_DSP("Audio EQ / Gain Preset", "Adjusts non-destructive PCM DSP parameters"),
    COLOUR_LUT("Colour Grade Matrix", "Applies non-destructive colour grading curve"),
    TIMELINE_MACRO("Timeline Macro Actions", "Inserts markers or applies effect stacks on selected clip"),
    EXPORT_PRESET("Export Profile Preset", "Suggests resolution/FPS/bitrate export settings"),
}

@Serializable
data class DeclarativePluginPayload(
    val effectStack: List<EffectNode> = emptyList(),
    val colourLutName: String? = null,
    val contrastBoost: Float = 0f,
    val saturationBoost: Float = 0f,
    val eqLowDb: Float = 0f,
    val eqHighDb: Float = 0f,
    val macroBeatIntervalMs: Long = 0L,
)

@Serializable
data class PluginManifest(
    val id: String,
    val name: String,
    val author: String,
    val version: String,
    val minEngineApi: Int = 1,
    val maxEngineApi: Int = 2,
    val category: PluginCategory,
    val description: String,
    val capabilities: List<PluginCapability>,
    val payload: DeclarativePluginPayload = DeclarativePluginPayload(),
)

data class PluginValidationResult(
    val valid: Boolean,
    val sha256: String,
    val errors: List<String>,
    val manifest: PluginManifest?,
)

data class PluginSdkDocEntry(
    val title: String,
    val apiVersion: String,
    val summary: String,
    val sampleJson: String,
)

class PluginSandboxEngine(
    private val pluginDao: PluginDao,
    private val auditLogDao: AuditLogDao,
) {
    companion object {
        const val CURRENT_ENGINE_API = 1
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun builtInCatalog(): List<PluginManifest> = listOf(
        PluginManifest(
            id = "kairo_fx_prism_halide",
            name = "Prism Halide Bloom",
            author = "KAIRO Labs",
            version = "1.2.0",
            category = PluginCategory.EFFECT,
            description = "Declarative OpenGL ES glow + subtle chromatic split tuned for anime highlights.",
            capabilities = listOf(PluginCapability.SHADER_UNIFORM),
            payload = DeclarativePluginPayload(
                effectStack = listOf(
                    EffectNode(type = EffectType.BLOOM, intensity = 0.65f),
                    EffectNode(type = EffectType.CHROMATIC_ABERRATION, intensity = 0.35f),
                )
            ),
        ),
        PluginManifest(
            id = "kairo_amv_cyber_glitch",
            name = "Cyber Slice & Speed",
            author = "KAIRO Labs",
            version = "1.1.0",
            category = PluginCategory.ANIMATION,
            description = "Sandboxed AMV impact frame, speed lines, and scanline glitch macro.",
            capabilities = listOf(PluginCapability.SHADER_UNIFORM, PluginCapability.TIMELINE_MACRO),
            payload = DeclarativePluginPayload(
                effectStack = listOf(
                    EffectNode(type = EffectType.GLITCH, intensity = 0.5f),
                    EffectNode(type = EffectType.SPEED_LINES, intensity = 0.65f),
                ),
                macroBeatIntervalMs = 440L,
            ),
        ),
        PluginManifest(
            id = "kairo_lut_arctic_chrome",
            name = "Arctic Chrome Grade",
            author = "KAIRO Colour",
            version = "1.0.4",
            category = PluginCategory.COLOUR,
            description = "Icy-blue shadow separation with crisp contrast and zero skin-tone clipping.",
            capabilities = listOf(PluginCapability.COLOUR_LUT),
            payload = DeclarativePluginPayload(
                colourLutName = "Icy Graphite",
                contrastBoost = 0.14f,
                saturationBoost = -0.06f,
            ),
        ),
        PluginManifest(
            id = "kairo_audio_punch_eq",
            name = "Sub-Bass Punch DSP",
            author = "KAIRO Audio",
            version = "1.0.2",
            category = PluginCategory.AUDIO,
            description = "Declarative PCM 60Hz sub-boost + 12kHz air shelf for AMV drops.",
            capabilities = listOf(PluginCapability.AUDIO_DSP),
            payload = DeclarativePluginPayload(
                eqLowDb = 4.5f,
                eqHighDb = 2.5f,
            ),
        ),
    )

    fun sdkDocumentation(): List<PluginSdkDocEntry> = listOf(
        PluginSdkDocEntry(
            title = "KAIRO Declarative Plugin SDK v1",
            apiVersion = "Engine API 1",
            summary = "Plugins execute strictly as validated JSON/GLSL uniform manifests inside KAIRO's sandbox. External .dex, .jar, or .so native binaries are blocked to protect user privacy, credentials, and Play integrity.",
            sampleJson = json.encodeToString(builtInCatalog().first()),
        ),
        PluginSdkDocEntry(
            title = "API Migration & Compatibility Checks",
            apiVersion = "v1.0 -> v1.2",
            summary = "Specify minEngineApi=1 and declare minimal PluginCapability scopes. Missing or incompatible capabilities trigger automatic sandbox quarantine before rendering.",
            sampleJson = """{"minEngineApi":1,"capabilities":["SHADER_UNIFORM"]}""",
        ),
    )

    fun validateManifestJson(rawJson: String): PluginValidationResult {
        val trimmed = rawJson.trim()
        val forbiddenTokens = listOf(".dex", ".jar", ".so", "Runtime.getRuntime", "ProcessBuilder", "ClassLoader")
        val foundForbidden = forbiddenTokens.filter { trimmed.contains(it, ignoreCase = true) }
        if (foundForbidden.isNotEmpty()) {
            return PluginValidationResult(
                valid = false,
                sha256 = sha256(trimmed),
                errors = listOf("Security block: forbidden native/DCL token(s): ${foundForbidden.joinToString()}"),
                manifest = null,
            )
        }

        val parsed = runCatching { json.decodeFromString<PluginManifest>(trimmed) }.getOrNull()
            ?: return PluginValidationResult(
                valid = false,
                sha256 = sha256(trimmed),
                errors = listOf("Invalid PluginManifest JSON structure."),
                manifest = null,
            )

        val errors = buildList {
            if (parsed.name.isBlank()) add("Plugin name is required.")
            if (parsed.version.isBlank()) add("Semantic version is required.")
            if (parsed.author.isBlank()) add("Author attribution is required.")
            if (parsed.minEngineApi > CURRENT_ENGINE_API) {
                add("Requires Engine API ${parsed.minEngineApi}; installed engine is API $CURRENT_ENGINE_API.")
            }
            if (parsed.capabilities.isEmpty()) add("Declare at least one sandboxed capability.")
        }
        return PluginValidationResult(
            valid = errors.isEmpty(),
            sha256 = sha256(trimmed),
            errors = errors,
            manifest = parsed,
        )
    }

    suspend fun installManifest(
        manifest: PluginManifest,
        grantedCapabilities: Set<PluginCapability> = manifest.capabilities.toSet(),
    ): Result<InstalledPluginEntity> {
        val raw = json.encodeToString(manifest)
        val validation = validateManifestJson(raw)
        if (!validation.valid) {
            return Result.failure(IllegalArgumentException(validation.errors.joinToString(" ")))
        }
        val entity = InstalledPluginEntity(
            id = manifest.id.ifBlank { UUID.randomUUID().toString() },
            name = manifest.name,
            author = manifest.author,
            version = manifest.version,
            category = manifest.category.name,
            minEngineApi = manifest.minEngineApi,
            sha256Digest = validation.sha256,
            capabilitiesCsv = manifest.capabilities.joinToString(",") { it.name },
            grantedCapabilitiesCsv = grantedCapabilities.joinToString(",") { it.name },
            enabled = true,
            emergencyKilled = false,
            manifestJson = raw,
            diagnosticMessage = "Verified SHA-256 ${validation.sha256.take(12)}...",
        )
        pluginDao.upsert(entity)
        auditLogDao.insert(
            AuditLogEntity(
                id = UUID.randomUUID().toString(),
                projectId = null,
                category = "PLUGIN",
                action = "Install Plugin",
                detail = "Installed '${manifest.name}' v${manifest.version} (${entity.sha256Digest.take(10)})",
            )
        )
        return Result.success(entity)
    }

    suspend fun setPluginEnabled(id: String, enabled: Boolean) {
        pluginDao.setEnabled(id, enabled)
        auditLogDao.insert(
            AuditLogEntity(
                id = UUID.randomUUID().toString(),
                projectId = null,
                category = "PLUGIN",
                action = if (enabled) "Enable Plugin" else "Disable Plugin",
                detail = "Plugin $id enabled=$enabled",
            )
        )
    }

    suspend fun setEmergencyKillSwitch(active: Boolean) {
        pluginDao.setGlobalKillSwitch(active)
        auditLogDao.insert(
            AuditLogEntity(
                id = UUID.randomUUID().toString(),
                projectId = null,
                category = "PLUGIN",
                action = "Emergency Kill-Switch",
                detail = "Global plugin kill-switch set to $active",
                isWarning = active,
            )
        )
    }

    suspend fun uninstallPlugin(id: String) {
        pluginDao.deleteById(id)
    }

    fun decodePayload(manifestJson: String): DeclarativePluginPayload? =
        runCatching { json.decodeFromString<PluginManifest>(manifestJson).payload }.getOrNull()

    fun sha256(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
