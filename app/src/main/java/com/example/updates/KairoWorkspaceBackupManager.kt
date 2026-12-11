package com.example.updates

import android.content.Context
import android.content.Intent
import android.os.Environment
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.core.model.TimelineProjectDocument
import com.example.data.local.KairoDatabase
import com.example.data.local.ProjectEntity
import com.example.data.local.ShortPostEntity
import com.example.data.local.UserAccountStateEntity
import com.example.data.local.UserPresetEntity
import com.example.security.KairoSecurityScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

@Serializable
data class BackupProjectRecord(
    val id: String,
    val title: String,
    val folderName: String = "Default",
    val aspectRatioName: String = "RATIO_16_9",
    val targetFps: Int = 30,
    val isAmvProject: Boolean = false,
    val durationMs: Long = 5_000L,
    val clipCount: Int = 0,
    val thumbnailPath: String? = null,
    val timelineJson: String,
    val revision: Long = 1L,
    val localOnlyMode: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
data class BackupPresetRecord(
    val id: String,
    val name: String,
    val category: String,
    val tagsCsv: String = "",
    val rating: Float = 5.0f,
    val favorite: Boolean = false,
    val payloadJson: String,
    val compatibilityMinEngine: Int = 1,
)

@Serializable
data class KairoWorkspaceBackupPayload(
    val schemaVersion: Int = 2,
    val appVersion: String = BuildConfig.VERSION_NAME,
    val exportedAtMs: Long = System.currentTimeMillis(),
    val projects: List<BackupProjectRecord> = emptyList(),
    val presets: List<BackupPresetRecord> = emptyList(),
    val artistMusicCatalogJson: String = "[]",
    val discordMessagesJson: String = "[]",
    val shortsFeedStateJson: String = "",
)

data class BackupFileSummary(
    val fileName: String,
    val absolutePath: String,
    val sizeKb: Long,
    val createdAtMs: Long,
    val projectCount: Int,
)

data class BackupRestoreSummary(
    val restoredProjects: Int,
    val restoredPresets: Int,
    val backupPath: String,
)

/**
 * Portable zero-loss workspace backup & remix code engine.
 * Protects user edits, presets, artist tracks & community threads across APK updates, reinstalls, or fork switches.
 */
class KairoWorkspaceBackupManager(
    private val context: Context,
    private val database: KairoDatabase,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val internalBackupDir: File
        get() = File(context.filesDir, "kairo_backups").apply { mkdirs() }

    private val externalBackupDir: File?
        get() = runCatching {
            File(
                context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir,
                "KAIRO_Backups",
            ).apply { mkdirs() }
        }.getOrNull()

    suspend fun createFullBackup(label: String = "manual"): BackupFileSummary = withContext(Dispatchers.IO) {
        val projects = database.projectDao().observeAll().first().map { p ->
            BackupProjectRecord(
                id = p.id,
                title = p.title,
                folderName = p.folderName,
                aspectRatioName = p.aspectRatioName,
                targetFps = p.targetFps,
                isAmvProject = p.isAmvProject,
                durationMs = p.durationMs,
                clipCount = p.clipCount,
                thumbnailPath = p.thumbnailPath,
                timelineJson = p.timelineJson,
                revision = p.revision,
                localOnlyMode = p.localOnlyMode,
                createdAt = p.createdAt,
                updatedAt = p.updatedAt,
            )
        }
        val presets = database.presetDao().observeAll().first().map { pr ->
            BackupPresetRecord(
                id = pr.id,
                name = pr.name,
                category = pr.category,
                tagsCsv = pr.tagsCsv,
                rating = pr.rating,
                favorite = pr.favorite,
                payloadJson = pr.payloadJson,
                compatibilityMinEngine = pr.compatibilityMinEngine,
            )
        }
        val artistFile = File(context.filesDir, "artist_music/catalog.json")
        val discordFile = File(context.filesDir, "discord_community/messages.json")
        val shortsFile = File(context.filesDir, "shorts_feed/shorts_state.json")
        val payload = KairoWorkspaceBackupPayload(
            projects = projects,
            presets = presets,
            artistMusicCatalogJson = if (artistFile.exists()) artistFile.readText() else "[]",
            discordMessagesJson = if (discordFile.exists()) discordFile.readText() else "[]",
            shortsFeedStateJson = if (shortsFile.exists()) shortsFile.readText() else "",
        )
        val encoded = json.encodeToString(payload)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safeLabel = label.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(16).ifBlank { "backup" }
        val fileName = "kairo_${safeLabel}_$stamp.kairobackup"

        val primaryFile = File(internalBackupDir, fileName)
        primaryFile.writeText(encoded)
        externalBackupDir?.let { extDir ->
            runCatching { File(extDir, fileName).writeText(encoded) }
        }

        BackupFileSummary(
            fileName = fileName,
            absolutePath = primaryFile.absolutePath,
            sizeKb = (primaryFile.length() / 1024L).coerceAtLeast(1L),
            createdAtMs = primaryFile.lastModified(),
            projectCount = projects.size,
        )
    }

    suspend fun listBackups(): List<BackupFileSummary> = withContext(Dispatchers.IO) {
        val allFiles = buildList {
            addAll(internalBackupDir.listFiles()?.toList().orEmpty())
            externalBackupDir?.listFiles()?.let { addAll(it.toList()) }
        }
            .filter { it.isFile && it.name.endsWith(".kairobackup") }
            .distinctBy { it.name }
            .sortedByDescending { it.lastModified() }

        allFiles.map { file ->
            val projCount = runCatching {
                val parsed = json.decodeFromString<KairoWorkspaceBackupPayload>(file.readText())
                parsed.projects.size
            }.getOrDefault(0)
            BackupFileSummary(
                fileName = file.name,
                absolutePath = file.absolutePath,
                sizeKb = (file.length() / 1024L).coerceAtLeast(1L),
                createdAtMs = file.lastModified(),
                projectCount = projCount,
            )
        }
    }

    suspend fun restoreFromFile(filePath: String): Result<BackupRestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(filePath)
            require(file.exists()) { "Backup file not found." }
            restoreFromRawJson(file.readText(), file.absolutePath).getOrThrow()
        }
    }

    suspend fun restoreFromRawJson(rawJson: String, sourceLabel: String = "Imported JSON"): Result<BackupRestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val scan = KairoSecurityScanner.scanPluginManifestText(rawJson)
            require(scan.safe) { "Security shield blocked unsafe backup payload: ${scan.summary}" }

            val payload = json.decodeFromString<KairoWorkspaceBackupPayload>(rawJson.trim())
            var projectCount = 0
            var presetCount = 0

            payload.projects.forEach { rec ->
                val validDoc = runCatching { json.decodeFromString<TimelineProjectDocument>(rec.timelineJson) }.getOrNull()
                if (validDoc != null) {
                    database.projectDao().upsert(
                        ProjectEntity(
                            id = rec.id.ifBlank { UUID.randomUUID().toString() },
                            title = rec.title.ifBlank { validDoc.title },
                            folderName = rec.folderName,
                            aspectRatioName = rec.aspectRatioName,
                            targetFps = rec.targetFps,
                            isAmvProject = rec.isAmvProject,
                            durationMs = rec.durationMs,
                            clipCount = rec.clipCount,
                            thumbnailPath = rec.thumbnailPath,
                            timelineJson = rec.timelineJson,
                            revision = rec.revision,
                            localOnlyMode = rec.localOnlyMode,
                            createdAt = rec.createdAt,
                            updatedAt = System.currentTimeMillis(),
                        ),
                    )
                    projectCount++
                }
            }

            payload.presets.forEach { pr ->
                database.presetDao().upsert(
                    UserPresetEntity(
                        id = pr.id.ifBlank { UUID.randomUUID().toString() },
                        name = pr.name,
                        category = pr.category,
                        tagsCsv = pr.tagsCsv,
                        rating = pr.rating,
                        favorite = pr.favorite,
                        payloadJson = pr.payloadJson,
                        compatibilityMinEngine = pr.compatibilityMinEngine,
                    ),
                )
                presetCount++
            }

            if (payload.artistMusicCatalogJson.length > 4 && payload.artistMusicCatalogJson != "[]") {
                val dir = File(context.filesDir, "artist_music").apply { mkdirs() }
                File(dir, "catalog.json").writeText(payload.artistMusicCatalogJson)
            }
            if (payload.discordMessagesJson.length > 4 && payload.discordMessagesJson != "[]") {
                val dir = File(context.filesDir, "discord_community").apply { mkdirs() }
                File(dir, "messages.json").writeText(payload.discordMessagesJson)
            }
            if (payload.shortsFeedStateJson.isNotBlank()) {
                val dir = File(context.filesDir, "shorts_feed").apply { mkdirs() }
                File(dir, "shorts_state.json").writeText(payload.shortsFeedStateJson)
            }

            BackupRestoreSummary(
                restoredProjects = projectCount,
                restoredPresets = presetCount,
                backupPath = sourceLabel,
            )
        }
    }

    fun buildShareBackupIntent(filePath: String): Intent? {
        val file = File(filePath)
        if (!file.exists()) return null
        val uri = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_SUBJECT, "KAIRO Studio Workspace Backup (${file.name})")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun encodeProjectRemixCode(project: ProjectEntity): String {
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).use { gz ->
            gz.write(project.timelineJson.toByteArray(Charsets.UTF_8))
        }
        val b64 = Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP or Base64.URL_SAFE)
        return "KAIRO-RMX:$b64"
    }

    fun decodeProjectRemixCode(rawCode: String): Result<TimelineProjectDocument> = runCatching {
        val clean = rawCode.trim()
        require(clean.startsWith("KAIRO-RMX:")) { "Invalid remix code. Must start with KAIRO-RMX:" }
        val payload = clean.removePrefix("KAIRO-RMX:").trim()
        val compressed = Base64.decode(payload, Base64.URL_SAFE)
        val rawJson = GZIPInputStream(ByteArrayInputStream(compressed)).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val scan = KairoSecurityScanner.scanPluginManifestText(rawJson)
        require(scan.safe) { "Security shield blocked unsafe remix payload." }
        val decoded = json.decodeFromString<TimelineProjectDocument>(rawJson)
        decoded.copy(
            projectId = UUID.randomUUID().toString(),
            title = "${decoded.title} (Remix)",
            revision = 1L,
        )
    }
}
