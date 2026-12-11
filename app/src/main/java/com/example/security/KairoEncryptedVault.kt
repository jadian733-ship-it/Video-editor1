package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class AiProviderMode(val label: String, val subtitle: String) {
    KAIRO_CLOUD("Kairo Cloud AI", "Built-in Gemini AI Logic — zero setup"),
    PUTER_JS("Puter.js AI", "Sign in with Puter (encrypted auth token) for GPT / Claude / Gemini / DeepSeek"),
    CUSTOM_TOKEN("Any AI Token", "Connect OpenAI, OpenRouter, Groq, Anthropic-proxy, or Ollama with encrypted token"),
}

data class VaultEnvSummary(
    val aiProviderMode: AiProviderMode = AiProviderMode.KAIRO_CLOUD,
    val aiBaseUrl: String = "https://api.openai.com/v1/chat/completions",
    val aiModel: String = "gpt-4o-mini",
    val puterModel: String = "gpt-4o",
    val hasPuterToken: Boolean = false,
    val puterUsername: String = "",
    val hasCustomAiKey: Boolean = false,
    val hasGoogleWebClientId: Boolean = false,
    val hasFirebaseOverride: Boolean = false,
    val customEnvKeys: List<String> = emptyList(),
    val lastUpdatedMs: Long = 0L,
)

/**
 * Hardware-backed AES-256-GCM token & runtime environment variable vault using AndroidKeyStore.
 * Never logs raw tokens, never writes plaintext secrets to disk, and masks values in UI previews.
 */
class KairoEncryptedVault(context: Context) {

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "kairo_token_vault_key_v1"
        private const val PREFS_NAME = "kairo_encrypted_vault_prefs"
        private const val CIPHER_TRANSFORM = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128

        const val KEY_AI_PROVIDER_MODE = "AI_PROVIDER_MODE"
        const val KEY_PUTER_TOKEN = "PUTER_AUTH_TOKEN"
        const val KEY_PUTER_USER = "PUTER_USERNAME"
        const val KEY_PUTER_MODEL = "PUTER_MODEL"
        const val KEY_AI_BASE_URL = "AI_BASE_URL"
        const val KEY_AI_API_KEY = "AI_API_KEY"
        const val KEY_AI_MODEL = "AI_MODEL"
        const val KEY_GOOGLE_WEB_CLIENT_ID = "GOOGLE_WEB_CLIENT_ID"
        const val KEY_FIREBASE_API_KEY = "FIREBASE_API_KEY"
        const val KEY_FIREBASE_APP_ID = "FIREBASE_APP_ID"
        const val KEY_FIREBASE_PROJECT_ID = "FIREBASE_PROJECT_ID"
        const val KEY_FIREBASE_DATABASE_ID = "FIREBASE_DATABASE_ID"
        private const val KEY_CUSTOM_LIST = "__CUSTOM_KEYS_CSV"

        val KNOWN_ENV_KEYS = listOf(
            KEY_GOOGLE_WEB_CLIENT_ID,
            KEY_FIREBASE_API_KEY,
            KEY_FIREBASE_APP_ID,
            KEY_FIREBASE_PROJECT_ID,
            KEY_FIREBASE_DATABASE_ID,
            KEY_PUTER_TOKEN,
            KEY_PUTER_MODEL,
            KEY_AI_BASE_URL,
            KEY_AI_API_KEY,
            KEY_AI_MODEL,
        )

        fun maskSecret(raw: String?): String {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return "Not set"
            if (trimmed.length <= 8) return "••••••••"
            return "${trimmed.take(4)}••••${trimmed.takeLast(4)}"
        }

        fun parseEnvLines(rawEnvText: String): Map<String, String> {
            val out = LinkedHashMap<String, String>()
            rawEnvText.lineSequence().forEach { line ->
                val clean = line.trim()
                if (clean.isEmpty() || clean.startsWith("#")) return@forEach
                val withoutExport = if (clean.startsWith("export ")) clean.removePrefix("export ").trim() else clean
                val eqIdx = withoutExport.indexOf('=')
                if (eqIdx <= 0) return@forEach
                val k = withoutExport.substring(0, eqIdx).trim()
                val v = withoutExport.substring(eqIdx + 1).trim()
                    .removeSurrounding("\"")
                    .removeSurrounding("'")
                if (k.matches(Regex("[A-Za-z0-9_.-]{1,64}")) && v.isNotEmpty()) {
                    out[k] = v
                }
            }
            return out
        }
    }

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _summary = MutableStateFlow(buildSummary())
    val summary: StateFlow<VaultEnvSummary> = _summary.asStateFlow()

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = (ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encryptString(plain: String): String {
        val cipher = Cipher.getInstance(CIPHER_TRANSFORM)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plain.toByteArray(StandardCharsets.UTF_8))
        val packed = ByteArray(1 + iv.size + ciphertext.size)
        packed[0] = iv.size.toByte()
        System.arraycopy(iv, 0, packed, 1, iv.size)
        System.arraycopy(ciphertext, 0, packed, 1 + iv.size, ciphertext.size)
        return Base64.encodeToString(packed, Base64.NO_WRAP)
    }

    private fun decryptString(encoded: String): String? = runCatching {
        val packed = Base64.decode(encoded, Base64.NO_WRAP)
        val ivLen = packed[0].toInt() and 0xFF
        if (ivLen <= 0 || packed.size <= 1 + ivLen) return@runCatching null
        val iv = packed.copyOfRange(1, 1 + ivLen)
        val ciphertext = packed.copyOfRange(1 + ivLen, packed.size)
        val cipher = Cipher.getInstance(CIPHER_TRANSFORM)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        val plain = cipher.doFinal(ciphertext)
        String(plain, StandardCharsets.UTF_8)
    }.getOrNull()

    fun setSecret(key: String, value: String) {
        val cleanKey = key.trim()
        if (cleanKey.isEmpty()) return
        val trimmedVal = value.trim()
        prefs.edit().apply {
            if (trimmedVal.isEmpty()) {
                remove("enc_$cleanKey")
            } else {
                putString("enc_$cleanKey", encryptString(trimmedVal))
                if (cleanKey !in KNOWN_ENV_KEYS && cleanKey != KEY_AI_PROVIDER_MODE && cleanKey != KEY_PUTER_USER) {
                    val existing = getCustomKeys().toMutableSet()
                    existing.add(cleanKey)
                    putString(KEY_CUSTOM_LIST, existing.joinToString(","))
                }
            }
            putLong("__updated_at", System.currentTimeMillis())
        }.apply()
        _summary.value = buildSummary()
    }

    fun removeSecret(key: String) {
        val cleanKey = key.trim()
        val existing = getCustomKeys().toMutableSet().apply { remove(cleanKey) }
        prefs.edit()
            .remove("enc_$cleanKey")
            .putString(KEY_CUSTOM_LIST, existing.joinToString(","))
            .putLong("__updated_at", System.currentTimeMillis())
            .apply()
        _summary.value = buildSummary()
    }

    fun getSecret(key: String): String? {
        val encoded = prefs.getString("enc_${key.trim()}", null) ?: return null
        return decryptString(encoded)
    }

    fun hasSecret(key: String): Boolean = !getSecret(key).isNullOrBlank()

    fun getAiProviderMode(): AiProviderMode {
        val raw = getSecret(KEY_AI_PROVIDER_MODE)
        return AiProviderMode.entries.firstOrNull { it.name == raw } ?: AiProviderMode.KAIRO_CLOUD
    }

    fun setAiProviderMode(mode: AiProviderMode) {
        setSecret(KEY_AI_PROVIDER_MODE, mode.name)
    }

    fun savePuterSession(token: String, username: String = "", model: String = "") {
        setSecret(KEY_PUTER_TOKEN, token)
        if (username.isNotBlank()) setSecret(KEY_PUTER_USER, username)
        if (model.isNotBlank()) setSecret(KEY_PUTER_MODEL, model)
        setAiProviderMode(AiProviderMode.PUTER_JS)
    }

    fun clearPuterSession() {
        removeSecret(KEY_PUTER_TOKEN)
        removeSecret(KEY_PUTER_USER)
        if (getAiProviderMode() == AiProviderMode.PUTER_JS) {
            setAiProviderMode(AiProviderMode.KAIRO_CLOUD)
        }
    }

    fun saveCustomAiConfig(baseUrl: String, apiKey: String, model: String) {
        if (baseUrl.isNotBlank()) setSecret(KEY_AI_BASE_URL, baseUrl)
        if (apiKey.isNotBlank()) setSecret(KEY_AI_API_KEY, apiKey)
        if (model.isNotBlank()) setSecret(KEY_AI_MODEL, model)
        setAiProviderMode(AiProviderMode.CUSTOM_TOKEN)
    }

    fun getRuntimeWebClientId(): String? = getSecret(KEY_GOOGLE_WEB_CLIENT_ID)?.takeIf { it.isNotBlank() }

    fun importEnvBlock(rawEnvText: String): Int {
        val parsed = parseEnvLines(rawEnvText)
        parsed.forEach { (k, v) -> setSecret(k, v) }
        return parsed.size
    }

    fun getAllKeysSorted(): List<String> {
        val custom = getCustomKeys()
        return (KNOWN_ENV_KEYS + custom).distinct().filter { hasSecret(it) }
    }

    private fun getCustomKeys(): List<String> =
        prefs.getString(KEY_CUSTOM_LIST, "")
            .orEmpty()
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    private fun buildSummary(): VaultEnvSummary {
        val provider = runCatching {
            val raw = getSecret(KEY_AI_PROVIDER_MODE)
            AiProviderMode.entries.firstOrNull { it.name == raw } ?: AiProviderMode.KAIRO_CLOUD
        }.getOrDefault(AiProviderMode.KAIRO_CLOUD)

        return VaultEnvSummary(
            aiProviderMode = provider,
            aiBaseUrl = getSecret(KEY_AI_BASE_URL) ?: "https://api.openai.com/v1/chat/completions",
            aiModel = getSecret(KEY_AI_MODEL) ?: "gpt-4o-mini",
            puterModel = getSecret(KEY_PUTER_MODEL) ?: "gpt-4o",
            hasPuterToken = !getSecret(KEY_PUTER_TOKEN).isNullOrBlank(),
            puterUsername = getSecret(KEY_PUTER_USER) ?: "",
            hasCustomAiKey = !getSecret(KEY_AI_API_KEY).isNullOrBlank(),
            hasGoogleWebClientId = !getSecret(KEY_GOOGLE_WEB_CLIENT_ID).isNullOrBlank(),
            hasFirebaseOverride = !getSecret(KEY_FIREBASE_API_KEY).isNullOrBlank() && !getSecret(KEY_FIREBASE_APP_ID).isNullOrBlank(),
            customEnvKeys = getAllKeysSorted(),
            lastUpdatedMs = prefs.getLong("__updated_at", 0L),
        )
    }
}
